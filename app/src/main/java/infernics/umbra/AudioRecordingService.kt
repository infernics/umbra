package infernics.umbra

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean

/** Foreground microphone capture. Audio bytes are streamed directly into the vault encryptor. */
class AudioRecordingService : Service() {
    private var recorder: MediaRecorder? = null
    private var pipeWriter: ParcelFileDescriptor? = null
    @Volatile private var pipeReader: ParcelFileDescriptor? = null
    private var readerThread: Thread? = null
    private var activeCrypto: Crypto? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var directoryName: String = "file_vault"
    private val stopping = AtomicBoolean(false)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopCapture()
            return START_NOT_STICKY
        }
        if (isRecording.value) return START_STICKY
        val config = pendingConfig ?: run { stopSelf(); return START_NOT_STICKY }
        activeCrypto = config.crypto
        directoryName = config.directoryName
        try {
            createNotificationChannel()
            val notification = buildNotification()
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            startCapture()
            return START_NOT_STICKY
        } catch (_: Exception) {
            lastError.value = "Не удалось запустить диктофон. Проверьте разрешение на микрофон."
            stopCapture()
            return START_NOT_STICKY
        }
    }

    private fun startCapture() {
        val crypto = activeCrypto ?: error("Vault key unavailable")
        val powerManager = getSystemService(PowerManager::class.java)
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Umbra:AudioRecording").apply {
            setReferenceCounted(false)
            acquire()
        }
        val (readEnd, writeEnd) = ParcelFileDescriptor.createPipe()
        pipeWriter = writeEnd
        pipeReader = readEnd
        val repo = FileVaultRepository(this, crypto, directoryName)
        readerThread = Thread({
            var saved = false
            try {
                ParcelFileDescriptor.AutoCloseInputStream(readEnd).use { input ->
                    repo.saveAudioRecording(input)
                }
                saved = true
            } catch (_: Exception) {
                runCatching { readEnd.close() }
            } finally {
                pipeReader = null
                Handler(Looper.getMainLooper()).post {
                    val manager = getSystemService(NotificationManager::class.java)
                    manager.cancel(NOTIFICATION_ID)
                    if (!saved) lastError.value = "Не удалось сохранить аудиозапись в хранилище."
                    activeCrypto = null
                    pendingConfig = null
                    releaseWakeLock()
                    isRecording.value = false
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }, "Umbra-AudioVault-Encryptor").apply { start() }

        @Suppress("DEPRECATION")
        val media = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(this) else MediaRecorder()
        recorder = media
        media.setAudioSource(MediaRecorder.AudioSource.MIC)
        media.setOutputFormat(MediaRecorder.OutputFormat.AAC_ADTS)
        media.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        media.setAudioEncodingBitRate(128_000)
        media.setAudioSamplingRate(44_100)
        media.setOutputFile(writeEnd.fileDescriptor)
        media.prepare()
        media.start()
        isRecording.value = true
        lastError.value = null
    }

    private fun stopCapture() {
        if (!stopping.compareAndSet(false, true)) return
        val stopResult = runCatching { recorder?.stop() }
        if (stopResult.isFailure) {
            lastError.value = "Запись не удалось корректно завершить. Повреждённый файл не будет сохранён."
            try { pipeReader?.close() } catch (_: Exception) { }
        }
        try { recorder?.reset() } catch (_: Exception) { }
        try { recorder?.release() } catch (_: Exception) { }
        recorder = null
        try { pipeWriter?.close() } catch (_: Exception) { }
        pipeWriter = null
        if (readerThread == null) {
            try { pipeReader?.close() } catch (_: Exception) { }
            pipeReader = null
        }
        if (readerThread == null) {
            isRecording.value = false
            activeCrypto = null
            pendingConfig = null
            releaseWakeLock()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun releaseWakeLock() {
        runCatching { wakeLock?.takeIf { it.isHeld }?.release() }
        wakeLock = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "Аудиозапись Umbra", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val stopIntent = PendingIntent.getService(
            this, 1, Intent(this, AudioRecordingService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Umbra записывает аудио")
            .setContentText("Запись сохраняется в зашифрованное хранилище")
            .setOngoing(true)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(android.R.drawable.ic_media_pause, "Остановить", stopIntent)
            .build()
    }

    override fun onDestroy() {
        if (isRecording.value) stopCapture()
        super.onDestroy()
    }

    data class Config(val crypto: Crypto, val directoryName: String)

    companion object {
        private const val CHANNEL_ID = "umbra_audio_recording"
        private const val NOTIFICATION_ID = 7401
        private const val ACTION_STOP = "infernics.umbra.action.STOP_AUDIO_RECORDING"
        @Volatile private var pendingConfig: Config? = null
        val isRecording = MutableStateFlow(false)
        val lastError = MutableStateFlow<String?>(null)

        fun start(context: Context, crypto: Crypto, directoryName: String) {
            check(!isRecording.value) { "Запись уже выполняется" }
            lastError.value = null
            pendingConfig = Config(crypto, directoryName)
            val intent = Intent(context, AudioRecordingService::class.java)
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (error: Exception) {
                pendingConfig = null
                throw error
            }
        }

        fun stop(context: Context) {
            context.startService(Intent(context, AudioRecordingService::class.java).setAction(ACTION_STOP))
        }
    }
}
