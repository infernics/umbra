package infernics.umbra

import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import android.os.SystemClock
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.material3.FilterChip
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import android.app.Activity
import android.Manifest
import android.content.pm.PackageManager
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import android.media.MediaPlayer
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : FragmentActivity() {
    
    @Volatile var allowTemporarySystemUi: Boolean = false
    @Volatile var stoppedDuringTemporarySystemUi: Boolean = false
    
    
    @Volatile var preserveSessionOnTemporaryUiReturn: Boolean = false
    @Volatile var backupOperationInProgress: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        check(HiddenVault.recoverInterruptedWipe(this)) {
            "Не удалось завершить защищённую очистку отдельного файлового пространства."
        }
        
        check(BackupManager.recoverInterruptedRestore(this)) {
            "Не удалось восстановить прежнее состояние после прерванного импорта резервной копии."
        }
        
        runCatching { FileVaultRepository.cleanupAbandonedTemporaryFiles(this) }
        if (AppPreferences.isScreenshotBlockingEnabled(this)) {
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
        setContent { UmbraApp(this) }
    }
}

@Composable
private fun UmbraApp(activity: MainActivity) {
    val context = LocalContext.current
    val appScope = rememberCoroutineScope()
    var crypto by remember { mutableStateOf<Crypto?>(null) }
    var needsSetup by remember { mutableStateOf(!Vault.isSetup(context)) }
    var themeMode by remember { mutableStateOf(AppPreferences.getThemeMode(context)) }
    val systemDarkTheme = isSystemInDarkTheme()
    val darkTheme = resolveDarkTheme(themeMode, systemDarkTheme)
    var biometricEnabled by remember { mutableStateOf(BiometricVault.isEnabled(context)) }
    var biometricOfferPending by remember { mutableStateOf(AppPreferences.isInitialBiometricOfferPending(context)) }
    var biometricOfferBusy by remember { mutableStateOf(false) }
    var biometricOfferError by remember { mutableStateOf<String?>(null) }
    var panicPasswordConfigured by remember { mutableStateOf(PanicCredential.isConfigured(context)) }
    var hiddenVaultConfigured by remember { mutableStateOf(HiddenVault.isConfigured(context)) }
    var screenshotBlockingEnabled by remember {
        mutableStateOf(AppPreferences.isScreenshotBlockingEnabled(context))
    }
    var autoLockMinutes by remember { mutableStateOf(AppPreferences.getAutoLockMinutes(context)) }
    var wipePending by remember { mutableStateOf(EmergencyWipe.isPending(context)) }
    var wipeFailed by remember { mutableStateOf(false) }
    var wipeAttempt by remember { mutableStateOf(0) }
    var lockCleanupPending by remember { mutableStateOf(false) }
    val lockMainVault: () -> Unit = {
        if (AudioRecordingService.isRecording.value) {
            Toast.makeText(activity, "Остановите диктофон перед блокировкой Umbra.", Toast.LENGTH_LONG).show()
        } else if (crypto != null && !lockCleanupPending) {
            lockCleanupPending = true
            appScope.launch {
                
                delay(75)
                val storageBlocked = withContext(Dispatchers.IO) {
                    
                    
                    runCatching { NoteSaveQueue.awaitIdle() }
                    val blocked = runCatching { StorageGate.blockAndDrain() }.isSuccess
                    if (blocked) Crypto.destroyAll()
                    blocked
                }
                if (!storageBlocked) {
                    
                    Crypto.destroyAll()
                }
                crypto = null
                lockCleanupPending = false
            }
        }
    }

    
    LaunchedEffect(wipePending, wipeAttempt) {
        if (wipePending) {
            val completed = withContext(Dispatchers.IO) {
                runCatching { EmergencyWipe.complete(context) }.getOrDefault(false)
            }
            if (completed) {
                crypto = null
                needsSetup = true
                biometricEnabled = false
                panicPasswordConfigured = false
                hiddenVaultConfigured = false
                themeMode = AppThemeMode.SYSTEM
                screenshotBlockingEnabled = false
                autoLockMinutes = 0
                wipeFailed = false
                wipePending = false
            } else {
                wipeFailed = true
            }
        }
    }

    
    
    val lifecycleOwner = LocalLifecycleOwner.current
    var backgroundAtElapsed by remember { mutableStateOf(0L) }
    var recordingWasActive by remember { mutableStateOf(AudioRecordingService.isRecording.value) }
    val audioRecording by AudioRecordingService.isRecording.collectAsState()
    LaunchedEffect(audioRecording) {
        if (recordingWasActive && !audioRecording && backgroundAtElapsed != 0L && !activity.backupOperationInProgress) {
            val elapsed = SystemClock.elapsedRealtime() - backgroundAtElapsed
            if (AutoLockPolicy.shouldLockImmediately(autoLockMinutes) ||
                AutoLockPolicy.shouldLockAfterBackground(autoLockMinutes, elapsed)) {
                lockMainVault()
            }
        }
        recordingWasActive = audioRecording
    }
    DisposableEffect(lifecycleOwner, autoLockMinutes) {
        var pendingLockJob: Job? = null
        val timeoutMs = AutoLockPolicy.timeoutMillis(autoLockMinutes)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    if (activity.allowTemporarySystemUi) {
                        activity.stoppedDuringTemporarySystemUi = true
                    } else {
                        backgroundAtElapsed = SystemClock.elapsedRealtime()
                        pendingLockJob?.cancel()
                        when {
                            AutoLockPolicy.shouldLockImmediately(autoLockMinutes) && !activity.backupOperationInProgress && !AudioRecordingService.isRecording.value -> lockMainVault()
                            autoLockMinutes > 0 -> {
                                pendingLockJob = appScope.launch {
                                    delay(timeoutMs)
                                    if (backgroundAtElapsed != 0L && !activity.allowTemporarySystemUi &&
                                        !activity.backupOperationInProgress && !AudioRecordingService.isRecording.value) {
                                        lockMainVault()
                                    }
                                }
                            }
                            
                            
                            else -> Unit
                        }
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (activity.stoppedDuringTemporarySystemUi) {
                        
                        
                        
                        val preserveSession = activity.preserveSessionOnTemporaryUiReturn
                        activity.stoppedDuringTemporarySystemUi = false
                        activity.allowTemporarySystemUi = false
                        activity.preserveSessionOnTemporaryUiReturn = false
                        backgroundAtElapsed = 0L
                        pendingLockJob?.cancel()
                        if (!preserveSession && !activity.backupOperationInProgress && !AudioRecordingService.isRecording.value) lockMainVault()
                    } else if (backgroundAtElapsed != 0L) {
                        pendingLockJob?.cancel()
                        val elapsed = SystemClock.elapsedRealtime() - backgroundAtElapsed
                        if (!activity.backupOperationInProgress && !AudioRecordingService.isRecording.value &&
                            AutoLockPolicy.shouldLockAfterBackground(autoLockMinutes, elapsed)) lockMainVault()
                        backgroundAtElapsed = 0L
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            pendingLockJob?.cancel()
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val scheme = if (darkTheme) secNoteDarkColors() else secNoteLightColors()
    SideEffect {
        val barColor = scheme.background.toArgb()
        activity.window.statusBarColor = barColor
        activity.window.navigationBarColor = barColor
        WindowCompat.getInsetsController(activity.window, activity.window.decorView).apply {
            isAppearanceLightStatusBars = !darkTheme
            isAppearanceLightNavigationBars = !darkTheme
        }
        if (screenshotBlockingEnabled) {
            activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            activity.window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = Typography(
            titleLarge = TextStyle(fontSize = 22.sp, fontFamily = FontFamily.SansSerif),
            titleMedium = TextStyle(fontSize = 17.sp, fontFamily = FontFamily.SansSerif)
        )
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            when {
                wipePending -> EmergencyWipeScreen(
                    failed = wipeFailed,
                    onRetry = { wipeFailed = false; wipeAttempt++ }
                )
                lockCleanupPending -> LockingScreen()
                crypto == null && needsSetup -> SetupScreen(onCreated = {
                    crypto = it
                    needsSetup = false
                    AppPreferences.setInitialBiometricOfferPending(context, true)
                    biometricOfferPending = true
                    biometricOfferError = null
                })
                crypto == null -> LockScreen(
                    biometricEnabled = biometricEnabled,
                    onUnlocked = {
                        StorageGate.resumeAfterUnlock()
                        panicPasswordConfigured = PanicCredential.isConfigured(context)
                        hiddenVaultConfigured = HiddenVault.isConfigured(context)
                        crypto = it
                    },
                    onEmergencyWipe = { wipePending = true },
                    onBiometricUnlock = { report ->
                        BiometricVault.unlock(
                            activity,
                            onUnlocked = { unlocked ->
                                appScope.launch {
                                    val vaultReady = withContext(Dispatchers.IO) {
                                        Vault.ensureSaltWrapped(context, unlocked)
                                    }
                                    if (vaultReady) {
                                        StorageGate.resumeAfterUnlock()
                                        panicPasswordConfigured = PanicCredential.isConfigured(context)
                                        hiddenVaultConfigured = HiddenVault.isConfigured(context)
                                        crypto = unlocked
                                    } else {
                                        unlocked.destroy()
                                        report("Не удалось проверить ключ защищённого хранилища. Войдите по основному паролю.")
                                    }
                                }
                            },
                            onError = { message ->
                                biometricEnabled = BiometricVault.isEnabled(context)
                                report(message)
                            }
                        )
                    }
                )
                else -> MainScreen(
                    activity = activity,
                    crypto = crypto!!,
                    darkTheme = darkTheme,
                    themeMode = themeMode,
                    biometricEnabled = biometricEnabled,
                    panicPasswordConfigured = panicPasswordConfigured,
                    hiddenVaultConfigured = hiddenVaultConfigured,
                    lockCleanupPending = lockCleanupPending,
                    screenshotBlockingEnabled = screenshotBlockingEnabled,
                    autoLockMinutes = autoLockMinutes,
                    onLock = lockMainVault,
                    onThemeModeChange = { mode ->
                        themeMode = mode
                        AppPreferences.setThemeMode(context, mode)
                    },
                    onScreenshotBlockingChange = { enabled ->
                        screenshotBlockingEnabled = enabled
                        AppPreferences.setScreenshotBlockingEnabled(context, enabled)
                    },
                    onAutoLockChange = { minutes ->
                        autoLockMinutes = minutes
                        AppPreferences.setAutoLockMinutes(context, minutes)
                    },
                    onPanicPasswordConfiguredChange = { panicPasswordConfigured = it },
                    onHiddenVaultConfiguredChange = { hiddenVaultConfigured = it },
                    onBackupRestored = { restored ->
                        crypto = restored.crypto
                        themeMode = restored.settings.themeMode
                        screenshotBlockingEnabled = restored.settings.screenshotBlocking
                        autoLockMinutes = restored.settings.autoLockMinutes
                        hiddenVaultConfigured = restored.hiddenVaultConfigured
                        panicPasswordConfigured = restored.panicPasswordConfigured
                        biometricEnabled = false
                    },
                    onBackupSessionRecovered = { recovered -> crypto = recovered },
                    onBiometricChange = { enabled, report ->
                        if (enabled) {
                            BiometricVault.enable(
                                activity,
                                crypto!!,
                                onEnabled = {
                                    biometricEnabled = true
                                    report("Вход по биометрии включён.")
                                },
                                onError = { message ->
                                    val lockAfterPrompt = activity.stoppedDuringTemporarySystemUi
                                    activity.stoppedDuringTemporarySystemUi = false
                                    if (lockAfterPrompt) lockMainVault()
                                    report(message)
                                }
                            )
                        } else {
                            BiometricVault.disable(context)
                            biometricEnabled = false
                            report("Вход по биометрии отключён. Основной пароль продолжает работать.")
                        }
                    }
                )
            }

            if (crypto != null && biometricOfferPending && !biometricEnabled && !wipePending) {
                val availability = BiometricVault.canAuthenticate(context)
                val available = availability == androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS
                AlertDialog(
                    onDismissRequest = {
                        if (!biometricOfferBusy) {
                            AppPreferences.setInitialBiometricOfferPending(context, false)
                            biometricOfferPending = false
                            biometricOfferError = null
                        }
                    },
                    title = { Text("Включить биометрический вход?") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                if (available) "Можно разблокировать основное хранилище отпечатком или другой сильной биометрией Android. Основной пароль останется доступен. Скрытое хранилище биометрией не открывается."
                                else "На устройстве пока недоступна сильная биометрия. Можно настроить её в Android и включить позднее в настройках Umbra."
                            )
                            biometricOfferError?.let {
                                Text(it, color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    },
                    confirmButton = {
                        if (available) {
                            TextButton(
                                enabled = !biometricOfferBusy,
                                onClick = {
                                    val activeCrypto = crypto ?: return@TextButton
                                    biometricOfferBusy = true
                                    biometricOfferError = null
                                    BiometricVault.enable(
                                        activity,
                                        activeCrypto,
                                        onEnabled = {
                                            biometricEnabled = true
                                            biometricOfferBusy = false
                                            biometricOfferPending = false
                                            AppPreferences.setInitialBiometricOfferPending(context, false)
                                        },
                                        onError = { error ->
                                            val lockAfterPrompt = activity.stoppedDuringTemporarySystemUi
                                            activity.stoppedDuringTemporarySystemUi = false
                                            activity.preserveSessionOnTemporaryUiReturn = false
                                            if (lockAfterPrompt) lockMainVault()
                                            biometricOfferBusy = false
                                            biometricOfferError = error
                                        }
                                    )
                                }
                            ) { Text(if (biometricOfferBusy) "Ожидание…" else "Включить") }
                        }
                    },
                    dismissButton = {
                        TextButton(
                            enabled = !biometricOfferBusy,
                            onClick = {
                                AppPreferences.setInitialBiometricOfferPending(context, false)
                                biometricOfferPending = false
                                biometricOfferError = null
                            }
                        ) { Text("Позже") }
                    }
                )
            }
        }
    }
}

@Composable
private fun LockingScreen() {
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator()
        Spacer(Modifier.height(14.dp))
        Text("Блокировка защищённого хранилища")
    }
}

@Composable
private fun EmergencyWipeScreen(failed: Boolean, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(38.dp))
        Spacer(Modifier.height(18.dp))
        Text("Попытки исчерпаны", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(10.dp))
        if (failed) {
            Text(
                "Очистка ещё не завершена. Umbra заблокирован и продолжит её после повтора.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(18.dp))
            Button(onClick = onRetry) { Text("Повторить очистку") }
        } else {
            CircularProgressIndicator()
            Spacer(Modifier.height(10.dp))
            Text("Выполняется очистка хранилища…", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun secNoteDarkColors() = darkColorScheme(
    primary = Color(0xFFC5C8CC),
    onPrimary = Color(0xFF17191B),
    primaryContainer = Color(0xFF303438),
    onPrimaryContainer = Color(0xFFE5E7E9),
    secondary = Color(0xFFB8BDC1),
    onSecondary = Color(0xFF1B1D1F),
    secondaryContainer = Color(0xFF292D31),
    onSecondaryContainer = Color(0xFFE0E3E5),
    tertiary = Color(0xFFADB3B8),
    onTertiary = Color(0xFF191B1D),
    background = Color(0xFF101112),
    onBackground = Color(0xFFF1F1F1),
    surface = Color(0xFF151719),
    onSurface = Color(0xFFF1F1F1),
    surfaceVariant = Color(0xFF202326),
    onSurfaceVariant = Color(0xFFB5B9BD),
    outline = Color(0xFF42474B),
    outlineVariant = Color(0xFF303438),
    error = Color(0xFFD6A09B),
    onError = Color(0xFF351F1D)
)

private fun secNoteLightColors() = lightColorScheme(
    primary = Color(0xFF51585E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E3E5),
    onPrimaryContainer = Color(0xFF252A2E),
    secondary = Color(0xFF62696F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8EAEC),
    onSecondaryContainer = Color(0xFF292E32),
    tertiary = Color(0xFF686E73),
    onTertiary = Color.White,
    background = Color(0xFFF2F3F3),
    onBackground = Color(0xFF202326),
    surface = Color(0xFFFAFAFA),
    onSurface = Color(0xFF202326),
    surfaceVariant = Color(0xFFE6E8E9),
    onSurfaceVariant = Color(0xFF565D62),
    outline = Color(0xFF8D9499),
    outlineVariant = Color(0xFFD1D5D8),
    error = Color(0xFF8A3A34),
    onError = Color.White
)

@Composable
private fun SetupScreen(onCreated: (Crypto) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var repeatedPassword by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxSize().padding(28.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Umbra", style = MaterialTheme.typography.headlineMedium)
        Text("infernics.ru", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(30.dp))
        Text("Создайте основной пароль", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            "Он защищает заметки и файлы. После создания пароля можно сразу включить биометрический вход или отказаться.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(22.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it; errorMessage = null },
            label = { Text("Пароль") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = repeatedPassword,
            onValueChange = { repeatedPassword = it; errorMessage = null },
            label = { Text("Повторите пароль") },
            singleLine = true,
            isError = repeatedPassword.isNotEmpty() && password != repeatedPassword,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )
        if (errorMessage != null) {
            Spacer(Modifier.height(8.dp))
            Text(errorMessage!!, color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = {
                busy = true
                scope.launch {
                    val result = withContext(Dispatchers.Default) {
                        runCatching { Vault.create(context, password) }
                    }
                    busy = false
                    result.onSuccess { createdCrypto ->
                        
                        StorageGate.resumeAfterNewVault()
                        onCreated(createdCrypto)
                    }.onFailure {
                        errorMessage = it.message ?: "Не удалось создать хранилище"
                    }
                }
            },
            enabled = !busy && password.isNotEmpty() && password == repeatedPassword,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            else Text("Создать защищённое хранилище")
        }
        Spacer(Modifier.height(14.dp))
        Text(
            "Пароль не сохраняется. Если вы его забудете, восстановить данные будет невозможно.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LockScreen(
    biometricEnabled: Boolean,
    onUnlocked: (Crypto) -> Unit,
    onEmergencyWipe: () -> Unit,
    onBiometricUnlock: ((String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().padding(28.dp),
        verticalArrangement = Arrangement.Center
    ) {
        IconButton(
            onClick = { if (biometricEnabled) onBiometricUnlock { errorMessage = it } },
            enabled = biometricEnabled && !busy,
            modifier = Modifier.size(54.dp)
        ) {
            Icon(
                Icons.Default.Lock,
                contentDescription = if (biometricEnabled) "Разблокировать Umbra по биометрии" else "Umbra заблокирован",
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text("Umbra", style = MaterialTheme.typography.headlineMedium)
        Text("infernics.ru", color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (biometricEnabled) {
            Spacer(Modifier.height(4.dp))
            Text(
                "Нажмите на замок для входа по биометрии",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(Modifier.height(28.dp))
        Text("Введите пароль", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it; errorMessage = null },
            label = { Text("Пароль") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )
        if (errorMessage != null) {
            Spacer(Modifier.height(8.dp))
            Text(errorMessage!!, color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                busy = true
                errorMessage = null
                scope.launch {
                    val isPanicPassword = withContext(Dispatchers.Default) {
                        PanicCredential.verify(context, password)
                    }
                    if (isPanicPassword) {
                        val markerWritten = withContext(Dispatchers.IO) {
                            runCatching { EmergencyWipe.markPending(context) }.isSuccess
                        }
                        if (!markerWritten) {
                            errorMessage = "Не удалось начать защищённую очистку. Повторите попытку."
                            busy = false
                        } else {
                            
                            errorMessage = "Попытки исчерпаны"
                            password = ""
                            delay(4_000)
                            onEmergencyWipe()
                        }
                    } else {
                        val unlocked = withContext(Dispatchers.Default) {
                            Vault.unlock(context, password)
                        }
                        busy = false
                        if (unlocked == null) {
                            errorMessage = "Неверный пароль или повреждённое хранилище."
                        } else {
                            password = ""
                            onUnlocked(unlocked)
                        }
                    }
                }
            },
            enabled = !busy && password.isNotEmpty(),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            else Text("Разблокировать")
        }
    }
}

private enum class MainPage { NOTES, CONTACTS, FILES, SETTINGS }

@Composable
private fun MainScreen(
    activity: MainActivity,
    crypto: Crypto,
    darkTheme: Boolean,
    themeMode: AppThemeMode,
    biometricEnabled: Boolean,
    panicPasswordConfigured: Boolean,
    hiddenVaultConfigured: Boolean,
    lockCleanupPending: Boolean,
    screenshotBlockingEnabled: Boolean,
    autoLockMinutes: Int,
    onLock: () -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onScreenshotBlockingChange: (Boolean) -> Unit,
    onAutoLockChange: (Int) -> Unit,
    onPanicPasswordConfiguredChange: (Boolean) -> Unit,
    onHiddenVaultConfiguredChange: (Boolean) -> Unit,
    onBackupRestored: (BackupRestoreResult) -> Unit,
    onBackupSessionRecovered: (Crypto) -> Unit,
    onBiometricChange: (Boolean, (String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var page by remember { mutableStateOf(MainPage.NOTES) }
    var cameraVisible by remember { mutableStateOf(false) }
    var hiddenCrypto by remember { mutableStateOf<Crypto?>(null) }
    var showHiddenUnlock by remember { mutableStateOf(false) }
    var hiddenPassword by remember { mutableStateOf("") }
    var hiddenPasswordError by remember { mutableStateOf<String?>(null) }
    var hiddenUnlockBusy by remember { mutableStateOf(false) }

    
    DisposableEffect(hiddenCrypto) {
        
        
        val sessionKey = hiddenCrypto
        onDispose { sessionKey?.destroy() }
    }

    if (showHiddenUnlock) {
        AlertDialog(
            onDismissRequest = {
                if (!hiddenUnlockBusy) {
                    showHiddenUnlock = false
                    hiddenPassword = ""
                    hiddenPasswordError = null
                }
            },
            title = { Text("Введите пароль") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hiddenPassword,
                        onValueChange = { hiddenPassword = it; hiddenPasswordError = null },
                        label = { Text("Пароль") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        enabled = !hiddenUnlockBusy
                    )
                    if (hiddenPasswordError != null) {
                        Text(hiddenPasswordError!!, color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !hiddenUnlockBusy && hiddenPassword.isNotEmpty(),
                    onClick = {
                        hiddenUnlockBusy = true
                        val suppliedPassword = hiddenPassword
                        hiddenPassword = ""
                        scope.launch {
                            val isEmergencySecret = withContext(Dispatchers.Default) {
                                PanicCredential.verify(context, suppliedPassword)
                            }
                            if (isEmergencySecret) {
                                val erased = withContext(Dispatchers.IO) {
                                    runCatching { HiddenVault.destroy(context) }.isSuccess
                                }
                                if (erased) onHiddenVaultConfiguredChange(false)
                                hiddenUnlockBusy = false
                                
                                
                                hiddenPasswordError = "Неверный пароль или хранилище повреждено."
                            } else {
                                val result = withContext(Dispatchers.Default) {
                                    HiddenVault.unlock(context, suppliedPassword)
                                }
                                hiddenUnlockBusy = false
                                if (result == null) {
                                    hiddenPasswordError = "Неверный пароль или хранилище повреждено."
                                } else if (lockCleanupPending || StorageGate.isBlocked()) {
                                    result.destroy()
                                } else {
                                    hiddenCrypto = result
                                    showHiddenUnlock = false
                                    hiddenPasswordError = null
                                }
                            }
                            suppliedPassword.toCharArray().fill('\u0000')
                        }
                    }
                ) { if (hiddenUnlockBusy) Text("Проверка…") else Text("Открыть") }
            },
            dismissButton = {
                TextButton(enabled = !hiddenUnlockBusy, onClick = {
                    showHiddenUnlock = false
                    hiddenPassword = ""
                    hiddenPasswordError = null
                }) { Text("Отмена") }
            }
        )
    }

    BackHandler(enabled = cameraVisible || page != MainPage.NOTES) {
        if (cameraVisible) cameraVisible = false else page = MainPage.NOTES
    }

    if (hiddenCrypto != null) {
        val sessionCrypto = hiddenCrypto!!
        if (cameraVisible) {
            CameraCaptureScreen(
                activity = activity,
                crypto = sessionCrypto,
                storageDirectoryName = HiddenVault.DIRECTORY_NAME,
                onClose = { cameraVisible = false }
            )
        } else {
            FileVaultScreen(
                activity = activity,
                crypto = sessionCrypto,
                onBack = {
                    if (AudioRecordingService.isRecording.value) {
                        Toast.makeText(activity, "Остановите диктофон перед выходом из секретного хранилища.", Toast.LENGTH_LONG).show()
                    } else hiddenCrypto = null
                },
                onLock = onLock,
                onOpenCamera = { cameraVisible = true },
                storageDirectoryName = HiddenVault.DIRECTORY_NAME,
                mainCrypto = crypto
            )
        }
        return
    }

    if (cameraVisible) {
        CameraCaptureScreen(
            activity = activity,
            crypto = crypto,
            storageDirectoryName = "file_vault",
            onClose = { cameraVisible = false }
        )
    } else when (page) {
        MainPage.NOTES -> NotesHomeScreen(
            crypto = crypto,
            onOpenContacts = { page = MainPage.CONTACTS },
            onOpenFiles = { page = MainPage.FILES },
            onOpenSettings = { page = MainPage.SETTINGS },
            onOpenCamera = { cameraVisible = true },
            onLock = onLock
        )
        MainPage.CONTACTS -> FileVaultScreen(
            activity = activity,
            crypto = crypto,
            onBack = { page = MainPage.NOTES },
            onLock = onLock,
            onOpenCamera = { cameraVisible = true },
            initialTab = 2
        )
        MainPage.FILES -> FileVaultScreen(
            activity = activity,
            crypto = crypto,
            onBack = { page = MainPage.NOTES },
            onLock = onLock,
            onOpenCamera = { cameraVisible = true }
        )
        MainPage.SETTINGS -> SettingsScreen(
            activity = activity,
            crypto = crypto,
            onBackupRestored = onBackupRestored,
            onBackupSessionRecovered = onBackupSessionRecovered,
            darkTheme = darkTheme,
            themeMode = themeMode,
            biometricEnabled = biometricEnabled,
            panicPasswordConfigured = panicPasswordConfigured,
            hiddenVaultConfigured = hiddenVaultConfigured,
            screenshotBlockingEnabled = screenshotBlockingEnabled,
            autoLockMinutes = autoLockMinutes,
            onThemeModeChange = onThemeModeChange,
            onScreenshotBlockingChange = onScreenshotBlockingChange,
            onAutoLockChange = onAutoLockChange,
            onPanicPasswordConfiguredChange = onPanicPasswordConfiguredChange,
            onHiddenVaultConfiguredChange = onHiddenVaultConfiguredChange,
            onBiometricChange = onBiometricChange,
            onHiddenVaultRequest = {
                if (hiddenVaultConfigured) {
                    hiddenPassword = ""
                    hiddenPasswordError = null
                    showHiddenUnlock = true
                }
            },
            onBack = { page = MainPage.NOTES }
        )
    }
}

@Composable
private fun NotesHomeScreen(
    crypto: Crypto,
    onOpenContacts: () -> Unit,
    onOpenFiles: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCamera: () -> Unit,
    onLock: () -> Unit
) {
    val context = LocalContext.current
    val repository = remember(crypto) { NoteRepository(context, crypto) }
    val scope = rememberCoroutineScope()
    var notes by remember { mutableStateOf<List<Note>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Note?>(null) }
    var editingIsNew by remember { mutableStateOf(true) }

    suspend fun reload() {
        notes = withContext(Dispatchers.IO) { repository.loadAll() }
        loaded = true
    }
    LaunchedEffect(crypto) { reload() }

    val current = editing
    if (current != null) {
        NoteEditorScreen(
            note = current,
            isNew = editingIsNew,
            onAutoSave = { changed, complete -> NoteSaveQueue.save(repository, changed, complete) },
            onFinish = { finalNote, complete ->
                if (finalNote == null) {
                    editing = null
                    complete(Result.success(Unit))
                } else {
                    NoteSaveQueue.save(repository, finalNote) { result ->
                        if (result.isSuccess) {
                            scope.launch {
                                reload()
                                complete(result)
                                editing = null
                            }
                        } else {
                            complete(result)
                        }
                    }
                }
            },
            onDiscard = { editing = null }
        )
    } else {
        NotesListScreen(
            crypto = crypto,
            notes = notes,
            loaded = loaded,
            onNew = {
                editing = Note(
                    kind = NoteKind.NOTE,
                    checklist = emptyList(),
                    blocks = listOf(DocumentBlock())
                )
                editingIsNew = true
            },
            onOpen = { editing = it; editingIsNew = false },
            onReorder = { fromId, toId ->
                val reordered = swapNotePositions(notes, fromId, toId)
                if (reordered !== notes) {
                    notes = reordered
                    NoteSaveQueue.reorder(repository, reordered) { result ->
                        if (result.isFailure) {
                            scope.launch { reload() }
                            Toast.makeText(
                                context,
                                "Не удалось сохранить новый порядок заметок.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            },
            onDeleteSelected = { ids, complete ->
                NoteSaveQueue.deleteAll(repository, ids.toList()) { result ->
                    scope.launch {
                        reload()
                        complete(result)
                    }
                }
            },
            onOpenContacts = onOpenContacts,
            onOpenFiles = onOpenFiles,
            onOpenSettings = onOpenSettings,
            onOpenCamera = onOpenCamera,
            onLock = onLock
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun NotesListScreen(
    crypto: Crypto,
    notes: List<Note>,
    loaded: Boolean,
    onNew: () -> Unit,
    onOpen: (Note) -> Unit,
    onReorder: (String, String) -> Unit,
    onDeleteSelected: (Set<String>, (Result<Unit>) -> Unit) -> Unit,
    onOpenContacts: () -> Unit,
    onOpenFiles: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCamera: () -> Unit,
    onLock: () -> Unit
) {
    val context = LocalContext.current
    var hideNotePreviews by remember { mutableStateOf(AppPreferences.areNotePreviewsHidden(context)) }
    val audioRecording by AudioRecordingService.isRecording.collectAsState()
    val listState = rememberLazyListState()
    var draggedId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(0f) }
    var selectedNoteIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var confirmDeleteSelection by remember { mutableStateOf(false) }
    val selectionMode = selectedNoteIds.isNotEmpty()
    val reorderCallback by rememberUpdatedState(onReorder)
    val lockCallback by rememberUpdatedState(onLock)

    if (confirmDeleteSelection) {
        AlertDialog(
            onDismissRequest = { confirmDeleteSelection = false },
            title = { Text("Удалить выбранные заметки?") },
            text = { Text("Будет удалено заметок: ${selectedNoteIds.size}. Это действие нельзя отменить.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteSelection = false
                    val ids = selectedNoteIds
                    onDeleteSelected(ids) { result ->
                        if (result.isSuccess) selectedNoteIds = emptySet()
                        else Toast.makeText(
                            context,
                            "Не удалось удалить выбранные заметки.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteSelection = false }) { Text("Отмена") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (selectionMode) {
                        IconButton(onClick = { selectedNoteIds = emptySet() }) {
                            Icon(Icons.Default.Close, contentDescription = "Отменить выбор")
                        }
                    }
                },
                title = {
                    if (selectionMode) Text("Выбрано: ${selectedNoteIds.size}")
                    else Column {
                        Text("Umbra")
                        Text("infernics.ru", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                actions = {
                    if (selectionMode) {
                        IconButton(onClick = { confirmDeleteSelection = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Удалить выбранные заметки")
                        }
                    } else {
                        IconButton(onClick = {
                            hideNotePreviews = !hideNotePreviews
                            AppPreferences.setNotePreviewsHidden(context, hideNotePreviews)
                        }) {
                            Icon(
                                if (hideNotePreviews) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = if (hideNotePreviews) "Показать текст заметок" else "Скрыть текст заметок"
                            )
                        }
                        IconButton(onClick = onOpenContacts) {
                            Icon(Icons.Default.Phone, contentDescription = "Контакты", modifier = Modifier.size(24.dp))
                        }
                        IconButton(onClick = onOpenFiles) {
                            Icon(Icons.Default.FolderOpen, contentDescription = "Зашифрованные файлы")
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(Icons.Default.Settings, contentDescription = "Настройки", modifier = Modifier.size(24.dp))
                        }
                        IconButton(onClick = { lockCallback() }) {
                            Icon(Icons.Default.Lock, contentDescription = "Заблокировать")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (!selectionMode) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SmallFloatingActionButton(onClick = onOpenCamera) {
                        Icon(
                            Icons.Default.PhotoCamera,
                            contentDescription = "Снять фото в зашифрованное хранилище"
                        )
                    }
                    if (!selectionMode || audioRecording) {
                        AudioRecordingControl(crypto = crypto, storageDirectoryName = "file_vault")
                    }
                    FloatingActionButton(onClick = onNew) {
                        Icon(Icons.Default.Add, contentDescription = "Создать")
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                !loaded -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                notes.isEmpty() -> Column(
                    Modifier.align(Alignment.Center).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.CheckBox, contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(38.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("Пока нет записей", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Нажмите +, чтобы создать заметку.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall)
                }
                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    items(notes, key = { it.id }) { note ->
                        Card(
                            modifier = Modifier
                                .animateItem()
                                .fillMaxWidth()
                                .zIndex(if (draggedId == note.id) 1f else 0f)
                                .graphicsLayer {
                                    translationY = if (draggedId == note.id) dragOffset else 0f
                                    shadowElevation = if (draggedId == note.id) 12.dp.toPx() else 0f
                                },
                            colors = androidx.compose.material3.CardDefaults.cardColors(
                                containerColor = note.colorArgb?.let { Color(it).copy(alpha = 0.16f) }
                                    ?: MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                            ),
                            border = BorderStroke(
                                if (note.id in selectedNoteIds) 1.5.dp else 1.dp,
                                if (note.id in selectedNoteIds) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (selectionMode) {
                                    Checkbox(
                                        checked = note.id in selectedNoteIds,
                                        onCheckedChange = { checked ->
                                            selectedNoteIds = if (checked) selectedNoteIds + note.id
                                                else selectedNoteIds - note.id
                                        }
                                    )
                                }
                                Column(
                                    Modifier.weight(1f)
                                        .combinedClickable(
                                            onClick = {
                                                if (selectionMode) {
                                                    selectedNoteIds = if (note.id in selectedNoteIds)
                                                        selectedNoteIds - note.id else selectedNoteIds + note.id
                                                } else onOpen(note)
                                            },
                                            onLongClick = {
                                                selectedNoteIds = selectedNoteIds + note.id
                                            }
                                        )
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                ) {
                                    Text(
                                        note.title.ifBlank { "Без названия" },
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    val preview = note.blocks
                                        .asSequence()
                                        .filter { it.type == DocumentBlockType.PARAGRAPH }
                                        .map { it.text.trim() }
                                        .filter { it.isNotBlank() }
                                        .joinToString(" · ")
                                        .ifBlank { note.body.trim() }
                                    if (preview.isNotBlank() && !hideNotePreviews) {
                                        Spacer(Modifier.height(5.dp))
                                        Text(preview, maxLines = 2,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        SimpleDateFormat("d MMM yyyy · HH:mm", Locale("ru")).format(Date(note.updatedAt)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!selectionMode) Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .pointerInput(note.id) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    draggedId = note.id
                                                    dragOffset = 0f
                                                },
                                                onDrag = { change, amount ->
                                                    change.consume()
                                                    if (draggedId == note.id) {
                                                        dragOffset += amount.y
                                                        val visible = listState.layoutInfo.visibleItemsInfo
                                                        val draggedInfo = visible.firstOrNull { it.key == note.id }
                                                        if (draggedInfo != null && amount.y != 0f) {
                                                            val draggedCenter = draggedInfo.offset + draggedInfo.size / 2f + dragOffset
                                                            val target = if (amount.y > 0f) {
                                                                visible.firstOrNull { it.index == draggedInfo.index + 1 }
                                                            } else {
                                                                visible.firstOrNull { it.index == draggedInfo.index - 1 }
                                                            }
                                                            if (target != null) {
                                                                val targetCenter = target.offset + target.size / 2f
                                                                val crossed = if (amount.y > 0f) draggedCenter > targetCenter
                                                                    else draggedCenter < targetCenter
                                                                if (crossed) {
                                                                    reorderCallback(note.id, target.key.toString())
                                                                    
                                                                    
                                                                    dragOffset -= (target.offset - draggedInfo.offset).toFloat()
                                                                }
                                                            }
                                                        }
                                                    }
                                                },
                                                onDragEnd = {
                                                    draggedId = null
                                                    dragOffset = 0f
                                                },
                                                onDragCancel = {
                                                    draggedId = null
                                                    dragOffset = 0f
                                                }
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.DragHandle,
                                        contentDescription = "Перетащить заметку",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun russianCharacterCount(count: Int): String {
    val lastTwo = count % 100
    val last = count % 10
    val word = when {
        lastTwo in 11..14 -> "символов"
        last == 1 -> "символ"
        last in 2..4 -> "символа"
        else -> "символов"
    }
    return "$count $word"
}

@Composable
private fun CompactChecklistCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(5.dp)
    val accent = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    Box(
        modifier = modifier
            .size(36.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(19.dp)
                .clip(shape)
                .background(if (checked) accent else Color.Transparent)
                .border(1.25.dp, if (checked) accent else outline, shape),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Text(
                    "✓",
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 13.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// Each checklist row starts with a zero-width state marker and three em spaces.
// The spaces reserve the checkbox column on the first line; paragraph indentation
// reserves the same column on every wrapped continuation line.
internal const val NOTE_CHECKBOX_EMPTY = "\u200B\u2003\u2003\u2003"
internal const val NOTE_CHECKBOX_DONE = "\u200C\u2003\u2003\u2003"
internal const val NOTE_CHECKBOX_MARKER_LENGTH = 4

internal data class EditorTypingFormat(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strikethrough: Boolean = false
)

internal data class EditorTextChange(
    val start: Int,
    val oldEnd: Int,
    val newEnd: Int
)

/**
 * Changes the persistent typing style independently from the style already
 * present at the caret. This state remains active until the same toolbar
 * button is pressed again.
 */
internal fun toggleEditorTypingFormat(
    current: EditorTypingFormat,
    formatName: String
): EditorTypingFormat = when (formatName) {
    "bold" -> current.copy(bold = !current.bold)
    "italic" -> current.copy(italic = !current.italic)
    "underline" -> current.copy(underline = !current.underline)
    "strike" -> current.copy(strikethrough = !current.strikethrough)
    else -> current
}

internal fun setEditorTypingFormat(
    current: EditorTypingFormat,
    formatName: String,
    enabled: Boolean
): EditorTypingFormat = when (formatName) {
    "bold" -> current.copy(bold = enabled)
    "italic" -> current.copy(italic = enabled)
    "underline" -> current.copy(underline = enabled)
    "strike" -> current.copy(strikethrough = enabled)
    else -> current
}

private fun editorLineStartAt(text: String, offset: Int): Int {
    if (offset <= 0 || text.isEmpty()) return 0
    return text.lastIndexOf('\n', (offset - 1).coerceAtMost(text.length - 1)) + 1
}

internal fun checklistMarkerLineStarts(text: String): List<Pair<Int, Boolean>> = buildList {
    var lineStart = 0
    while (lineStart <= text.length) {
        val checked = text.startsWith(NOTE_CHECKBOX_DONE, lineStart)
        val unchecked = text.startsWith(NOTE_CHECKBOX_EMPTY, lineStart)
        if (checked || unchecked) add(lineStart to checked)
        val newline = text.indexOf('\n', lineStart)
        if (newline < 0) break
        lineStart = newline + 1
    }
}

private fun findEditorTextChange(oldText: String, newText: String): EditorTextChange {
    var prefix = 0
    val prefixLimit = minOf(oldText.length, newText.length)
    while (prefix < prefixLimit && oldText[prefix] == newText[prefix]) prefix++

    var suffix = 0
    while (suffix < oldText.length - prefix && suffix < newText.length - prefix &&
        oldText[oldText.length - 1 - suffix] == newText[newText.length - 1 - suffix]
    ) suffix++

    return EditorTextChange(prefix, oldText.length - suffix, newText.length - suffix)
}

/**
 * BasicTextField/IME updates may return the changed text without the old rich
 * spans. Re-map the previous spans around the edited range, then the active
 * typing mode is applied to the newly inserted characters separately.
 */
internal fun mergeEditorSpanStyles(
    previous: AnnotatedString,
    newText: String,
    change: EditorTextChange
): AnnotatedString = buildAnnotatedString {
    append(newText)
    val start = change.start.coerceIn(0, previous.length)
    val oldEnd = change.oldEnd.coerceIn(start, previous.length)
    val delta = change.newEnd - change.oldEnd

    previous.spanStyles.forEach { range ->
        // Portion which stays to the left of the edit.
        val leftStart = range.start.coerceIn(0, start)
        val leftEnd = minOf(range.end, start)
        if (leftEnd > leftStart) addStyle(range.item, leftStart, leftEnd)

        // Portion which stays to the right of the edit shifts by the text delta.
        val rightStart = maxOf(range.start, oldEnd)
        val rightEnd = range.end
        if (rightEnd > rightStart) {
            val mappedStart = (rightStart + delta).coerceIn(0, newText.length)
            val mappedEnd = (rightEnd + delta).coerceIn(mappedStart, newText.length)
            if (mappedEnd > mappedStart) addStyle(range.item, mappedStart, mappedEnd)
        }
    }
}

private fun formatAt(annotated: AnnotatedString, requestedOffset: Int): EditorTypingFormat {
    if (annotated.text.isEmpty()) return EditorTypingFormat()
    val offset = requestedOffset.coerceIn(0, annotated.text.length)
    val probe = if (offset == annotated.text.length) (offset - 1).coerceAtLeast(0) else offset
    var bold = false
    var italic = false
    var underline = false
    var strikethrough = false
    annotated.spanStyles.forEach { range ->
        if (probe >= range.start && probe < range.end) {
            range.item.fontWeight?.let { bold = it == FontWeight.Bold }
            range.item.fontStyle?.let {
                italic = it == androidx.compose.ui.text.font.FontStyle.Italic
            }
            range.item.textDecoration?.let { decoration ->
                underline = decoration.contains(TextDecoration.Underline)
                strikethrough = decoration.contains(TextDecoration.LineThrough)
            }
        }
    }
    return EditorTypingFormat(bold, italic, underline, strikethrough)
}

private fun editorFormatAtSelection(
    annotated: AnnotatedString,
    selection: TextRange
): EditorTypingFormat {
    if (selection.min == selection.max) return formatAt(annotated, selection.end)
    val selectedFormats = (selection.min until selection.max).map { offset ->
        formatAt(annotated, offset)
    }
    return EditorTypingFormat(
        bold = selectedFormats.all { it.bold },
        italic = selectedFormats.all { it.italic },
        underline = selectedFormats.all { it.underline },
        strikethrough = selectedFormats.all { it.strikethrough }
    )
}

private fun stylesFromAnnotatedString(
    annotated: AnnotatedString,
    textStart: Int,
    textEnd: Int
): List<NoteTextStyle> {
    val start = textStart.coerceIn(0, annotated.text.length)
    val end = textEnd.coerceIn(start, annotated.text.length)
    if (end <= start) return emptyList()
    val relevant = annotated.spanStyles.filter { range ->
        range.start < end && range.end > start && (
            range.item.fontWeight != null || range.item.fontStyle != null || range.item.textDecoration != null
        )
    }
    if (relevant.isEmpty()) return emptyList()

    fun formatAtIndex(index: Int): EditorTypingFormat {
        var bold = false
        var italic = false
        var underline = false
        var strikethrough = false
        relevant.forEach { range ->
            if (index >= range.start && index < range.end) {
                range.item.fontWeight?.let { bold = it == FontWeight.Bold }
                range.item.fontStyle?.let {
                    italic = it == androidx.compose.ui.text.font.FontStyle.Italic
                }
                range.item.textDecoration?.let { decoration ->
                    underline = decoration.contains(TextDecoration.Underline)
                    strikethrough = decoration.contains(TextDecoration.LineThrough)
                }
            }
        }
        return EditorTypingFormat(bold, italic, underline, strikethrough)
    }

    val result = mutableListOf<NoteTextStyle>()
    var runStart = start
    var previous = formatAtIndex(start)
    for (index in start + 1 until end) {
        val current = formatAtIndex(index)
        if (current != previous) {
            result += NoteTextStyle(
                runStart - start, index - start,
                previous.bold, previous.italic, previous.underline, previous.strikethrough
            )
            runStart = index
            previous = current
        }
    }
    result += NoteTextStyle(
        runStart - start, end - start,
        previous.bold, previous.italic, previous.underline, previous.strikethrough
    )
    return result
}

internal fun buildEditorBody(
    blocks: List<DocumentBlock>,
    markerColor: Color,
    checkedTextColor: Color
): AnnotatedString = buildAnnotatedString {
    blocks.forEachIndexed { index, block ->
        val paragraphStart = length
        if (block.type == DocumentBlockType.CHECKLIST) {
            val markerStart = length
            append(if (block.checked) NOTE_CHECKBOX_DONE else NOTE_CHECKBOX_EMPTY)
            addStyle(SpanStyle(fontSize = 18.sp, color = markerColor.copy(alpha = 0f)), markerStart, length)
        }
        val textStart = length
        append(block.text)
        if (block.checked && length > textStart) {
            addStyle(SpanStyle(color = checkedTextColor), textStart, length)
            // Base decoration covers text runs without an explicit user style.
            addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough), textStart, length)
        }
        block.textStyles.forEach { style ->
            val start = (textStart + style.start).coerceIn(textStart, length)
            val end = (textStart + style.end).coerceIn(start, length)
            if (end > start) {
                val decorations = buildList {
                    if (style.underline) add(TextDecoration.Underline)
                    if (style.strikethrough || block.checked) add(TextDecoration.LineThrough)
                }
                addStyle(
                    SpanStyle(
                        fontWeight = if (style.bold) FontWeight.Bold else FontWeight.Normal,
                        fontStyle = if (style.italic) androidx.compose.ui.text.font.FontStyle.Italic
                            else androidx.compose.ui.text.font.FontStyle.Normal,
                        textDecoration = if (decorations.isEmpty()) TextDecoration.None
                            else TextDecoration.combine(decorations)
                    ),
                    start,
                    end
                )
            }
        }
        if (index < blocks.lastIndex) append('\n')
        if (length > paragraphStart) {
            addStyle(
                ParagraphStyle(
                    lineHeight = 24.sp,
                    textIndent = if (block.type == DocumentBlockType.CHECKLIST) {
                        TextIndent(firstLine = 0.sp, restLine = 54.sp)
                    } else {
                        TextIndent(firstLine = 0.sp, restLine = 0.sp)
                    }
                ),
                paragraphStart,
                length
            )
        }
    }
}

internal fun editorBlocksFromValue(
    value: AnnotatedString,
    previousBlocks: List<DocumentBlock>
): List<DocumentBlock> {
    val text = value.text
    val result = mutableListOf<DocumentBlock>()
    var lineStart = 0
    var lineIndex = 0
    while (lineStart <= text.length) {
        val newline = text.indexOf('\n', lineStart)
        val lineEnd = if (newline >= 0) newline else text.length
        val line = text.substring(lineStart, lineEnd)
        val checked = line.startsWith(NOTE_CHECKBOX_DONE)
        val checklist = checked || line.startsWith(NOTE_CHECKBOX_EMPTY)
        val markerLength = if (checklist) NOTE_CHECKBOX_MARKER_LENGTH else 0
        val contentStart = lineStart + markerLength
        val content = text.substring(contentStart, lineEnd)
        val previous = previousBlocks.getOrNull(lineIndex)
        // If a checked row has just been unchecked, the incoming AnnotatedString
        // still carries the old checkbox-derived strike-through. Strip it on both
        // sides of the state transition so the text returns to its saved formatting.
        val stripCheckboxDerivedStrike = checked || previous?.checked == true
        result += DocumentBlock(
            id = previous?.id ?: DocumentBlock().id,
            type = if (checklist) DocumentBlockType.CHECKLIST else DocumentBlockType.PARAGRAPH,
            text = content,
            checked = checked,
            // Checked rows get a visual-only line-through in buildEditorBody.
            // Do not save that derived decoration as a user-applied style, or it
            // would remain after the checkbox is unchecked.
            textStyles = stylesFromAnnotatedString(value, contentStart, lineEnd).map { style ->
                if (stripCheckboxDerivedStrike) style.copy(strikethrough = false) else style
            }.filter { style ->
                style.bold || style.italic || style.underline || style.strikethrough
            }
        )
        lineIndex++
        if (newline < 0) break
        lineStart = newline + 1
    }
    return result.ifEmpty { listOf(DocumentBlock()) }
}

internal fun applyTypingFormat(
    source: AnnotatedString,
    start: Int,
    end: Int,
    format: EditorTypingFormat
): AnnotatedString {
    if (end <= start) return source
    return buildAnnotatedString {
        append(source)
        val decorations = buildList {
            if (format.underline) add(TextDecoration.Underline)
            if (format.strikethrough) add(TextDecoration.LineThrough)
        }
        addStyle(
            SpanStyle(
                fontWeight = if (format.bold) FontWeight.Bold else FontWeight.Normal,
                fontStyle = if (format.italic) androidx.compose.ui.text.font.FontStyle.Italic
                    else androidx.compose.ui.text.font.FontStyle.Normal,
                textDecoration = if (decorations.isEmpty()) TextDecoration.None
                    else TextDecoration.combine(decorations)
            ),
            start.coerceIn(0, source.length),
            end.coerceIn(start, source.length)
        )
    }
}

internal fun mapEditorCaretOffsetAfterChecklistPrefixes(offset: Int, insertedPositions: List<Int>): Int =
    offset + insertedPositions.count { it <= offset } * NOTE_CHECKBOX_MARKER_LENGTH

internal fun addChecklistPrefixesToNewLines(
    source: AnnotatedString,
    insertionStart: Int,
    insertionEnd: Int
): Pair<AnnotatedString, List<Int>> {
    val safeStart = insertionStart.coerceIn(0, source.text.length)
    val safeEnd = insertionEnd.coerceIn(safeStart, source.text.length)
    if (safeEnd <= safeStart) return source to emptyList()

    // Only prefix genuinely new lines created by this edit. Existing checklist
    // lines already have a marker and must never receive a duplicate one.
    val insertedLineStarts = linkedSetOf<Int>()
    val insertAfter = buildList {
        for (index in safeStart until safeEnd) {
            if (source.text[index] != '\n') continue
            val newLineStart = index + 1
            val alreadyHasMarker = source.text.startsWith(NOTE_CHECKBOX_EMPTY, newLineStart) ||
                source.text.startsWith(NOTE_CHECKBOX_DONE, newLineStart)
            if (alreadyHasMarker) continue
            val previousLineStart = source.text.lastIndexOf('\n', index - 1).let { it + 1 }
            val previousMarkerLength = when {
                source.text.startsWith(NOTE_CHECKBOX_EMPTY, previousLineStart) -> NOTE_CHECKBOX_MARKER_LENGTH
                source.text.startsWith(NOTE_CHECKBOX_DONE, previousLineStart) -> NOTE_CHECKBOX_MARKER_LENGTH
                previousLineStart in insertedLineStarts -> NOTE_CHECKBOX_MARKER_LENGTH
                else -> 0
            }
            if (previousMarkerLength == 0) continue
            val contentStart = if (previousLineStart in insertedLineStarts) previousLineStart else previousLineStart + previousMarkerLength
            val previousContent = source.text.substring(contentStart, index)
            if (previousContent.isNotBlank()) {
                add(newLineStart)
                insertedLineStarts += newLineStart
            }
        }
    }.distinct()
    if (insertAfter.isEmpty()) return source to emptyList()

    val finalText = buildString(source.text.length + insertAfter.size * NOTE_CHECKBOX_MARKER_LENGTH) {
        source.text.forEachIndexed { index, char ->
            append(char)
            if (index + 1 in insertAfter) append(NOTE_CHECKBOX_EMPTY)
        }
    }

    // A caret at the start of the new line must land after its inserted marker.
    fun mapCaretOffset(offset: Int): Int =
        offset + insertAfter.count { it <= offset } * NOTE_CHECKBOX_MARKER_LENGTH

    // A style range ending exactly at the insertion point must remain before the marker.
    fun mapRangeStart(offset: Int): Int = mapCaretOffset(offset)
    fun mapRangeEnd(offset: Int): Int =
        offset + insertAfter.count { it < offset } * NOTE_CHECKBOX_MARKER_LENGTH

    val builder = AnnotatedString.Builder()
    builder.append(finalText)
    source.spanStyles.forEach { range ->
        val mappedStart = mapRangeStart(range.start).coerceIn(0, finalText.length)
        val mappedEnd = mapRangeEnd(range.end).coerceIn(mappedStart, finalText.length)
        if (mappedEnd > mappedStart) builder.addStyle(range.item, mappedStart, mappedEnd)
    }
    // Paragraph styles are rebuilt from DocumentBlock data by buildEditorBody.
    // Copying IME-provided paragraph ranges across inserted markers can leave
    // ranges partially overlapping a paragraph boundary and crash text layout.
    return builder.toAnnotatedString() to insertAfter
}

private fun replaceAnnotatedRange(
    source: AnnotatedString,
    start: Int,
    end: Int,
    replacement: String
): AnnotatedString {
    val safeStart = start.coerceIn(0, source.length)
    val safeEnd = end.coerceIn(safeStart, source.length)
    val newText = source.text.replaceRange(safeStart, safeEnd, replacement)
    val delta = replacement.length - (safeEnd - safeStart)
    fun mapOffset(offset: Int): Int = when {
        offset < safeStart -> offset
        offset >= safeEnd -> offset + delta
        else -> safeStart
    }
    val builder = AnnotatedString.Builder()
    builder.append(newText)
    source.spanStyles.forEach { range ->
        val mappedStart = mapOffset(range.start).coerceIn(0, newText.length)
        val mappedEnd = mapOffset(range.end).coerceIn(mappedStart, newText.length)
        if (mappedEnd > mappedStart) builder.addStyle(range.item, mappedStart, mappedEnd)
    }
    source.paragraphStyles.forEach { range ->
        val mappedStart = mapOffset(range.start).coerceIn(0, newText.length)
        val mappedEnd = mapOffset(range.end).coerceIn(mappedStart, newText.length)
        if (mappedEnd > mappedStart) builder.addStyle(range.item, mappedStart, mappedEnd)
    }
    return builder.toAnnotatedString()
}

// A checkbox marker is an atomic editor token. If Backspace/Delete removes
// only part of its invisible sentinel/spacing characters, remove the remainder
// as well so no fragment can become a visible square or a malformed indent.
internal fun normalizeChecklistMarkerDeletion(
    previousText: String,
    incoming: TextFieldValue
): TextFieldValue {
    if (incoming.text.length >= previousText.length) return incoming

    val change = findEditorTextChange(previousText, incoming.text)
    if (change.oldEnd <= change.start) return incoming

    val oldLineStart = editorLineStartAt(previousText, change.start)
    val marker = when {
        previousText.startsWith(NOTE_CHECKBOX_EMPTY, oldLineStart) -> NOTE_CHECKBOX_EMPTY
        previousText.startsWith(NOTE_CHECKBOX_DONE, oldLineStart) -> NOTE_CHECKBOX_DONE
        else -> return incoming
    }
    val markerEnd = oldLineStart + marker.length
    // A normal Backspace in the task text must not remove the marker. Only
    // normalize when the actual deleted range intersects the marker token.
    if (change.start >= markerEnd || change.oldEnd <= oldLineStart) return incoming
    val overlapStart = maxOf(change.start, oldLineStart)
    val overlapEnd = minOf(change.oldEnd, markerEnd)
    if (overlapEnd <= overlapStart) return incoming
    val removedFromMarker = overlapEnd - overlapStart
    val remainingMarkerCharacters = marker.length - removedFromMarker
    if (remainingMarkerCharacters <= 0) return incoming

    val newLineStart = editorLineStartAt(
        incoming.text,
        change.start.coerceIn(0, incoming.text.length)
    )
    var removeStart = newLineStart
    var removeEnd = (newLineStart + remainingMarkerCharacters).coerceAtMost(incoming.text.length)
    if (removeEnd <= newLineStart) return incoming

    // If the checklist row had no text, Backspace removes the whole row and
    // joins the cursor to the previous row instead of leaving an empty line.
    val oldLineEnd = previousText.indexOf('\n', markerEnd).let { if (it < 0) previousText.length else it }
    val wasEmptyChecklistRow = oldLineEnd == markerEnd
    if (wasEmptyChecklistRow) {
        if (newLineStart > 0 && incoming.text.getOrNull(newLineStart - 1) == '\n') {
            removeStart = newLineStart - 1
        } else if (removeEnd < incoming.text.length && incoming.text[removeEnd] == '\n') {
            removeEnd += 1
        }
    }
    val removedRangeLength = removeEnd - removeStart
    val normalized = replaceAnnotatedRange(
        incoming.annotatedString,
        removeStart,
        removeEnd,
        ""
    )
    fun remap(offset: Int): Int = when {
        offset <= removeStart -> offset.coerceIn(0, normalized.length)
        offset < removeEnd -> removeStart.coerceIn(0, normalized.length)
        else -> (offset - removedRangeLength).coerceIn(0, normalized.length)
    }
    return TextFieldValue(
        normalized,
        selection = TextRange(remap(incoming.selection.start), remap(incoming.selection.end)),
        composition = null
    )
}

internal fun normalizeEmptyChecklistEnter(
    previousText: String,
    incoming: TextFieldValue
): TextFieldValue {
    val change = findEditorTextChange(previousText, incoming.text)
    if (change.newEnd <= change.start || incoming.text.substring(change.start, change.newEnd) != "\n") {
        return incoming
    }
    val lineStart = editorLineStartAt(previousText, change.start)
    val markerLength = when {
        previousText.startsWith(NOTE_CHECKBOX_EMPTY, lineStart) -> NOTE_CHECKBOX_MARKER_LENGTH
        previousText.startsWith(NOTE_CHECKBOX_DONE, lineStart) -> NOTE_CHECKBOX_MARKER_LENGTH
        else -> return incoming
    }
    val markerEnd = lineStart + markerLength
    val lineEnd = previousText.indexOf('\n', lineStart).let { if (it < 0) previousText.length else it }
    if (lineEnd != markerEnd || change.start != markerEnd) return incoming

    val removeEnd = markerEnd + 1
    if (removeEnd > incoming.text.length || incoming.text[markerEnd] != '\n') return incoming
    val normalized = replaceAnnotatedRange(incoming.annotatedString, lineStart, removeEnd, "")
    val removedLength = removeEnd - lineStart
    fun remap(offset: Int): Int = when {
        offset <= lineStart -> offset.coerceIn(0, normalized.length)
        offset < removeEnd -> lineStart.coerceIn(0, normalized.length)
        else -> (offset - removedLength).coerceIn(0, normalized.length)
    }
    return TextFieldValue(
        normalized,
        selection = TextRange(remap(incoming.selection.start), remap(incoming.selection.end)),
        composition = null
    )
}

// The IME can emit a selection/composition-only update with the same plain
// text but without the editor's custom span/paragraph annotations. Always
// rebuild from canonical blocks rather than accepting that stripped value.
internal fun restoreEditorTextFieldValue(
    blocks: List<DocumentBlock>,
    incoming: TextFieldValue,
    markerColor: Color,
    checkedTextColor: Color
): TextFieldValue {
    val rendered = buildEditorBody(blocks, markerColor, checkedTextColor)
    fun clamp(offset: Int) = offset.coerceIn(0, rendered.length)
    val composition = incoming.composition?.let {
        TextRange(clamp(it.start), clamp(it.end))
    }
    return TextFieldValue(
        rendered,
        selection = TextRange(clamp(incoming.selection.start), clamp(incoming.selection.end)),
        composition = composition
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteEditorScreen(
    note: Note,
    isNew: Boolean,
    onAutoSave: (Note, (Result<Unit>) -> Unit) -> Unit,
    onFinish: (Note?, (Result<Unit>) -> Unit) -> Unit,
    onDiscard: () -> Unit
) {
    var title by remember(note.id) { mutableStateOf(note.title) }
    var noteColorArgb by remember(note.id) { mutableStateOf(note.colorArgb) }
    val checkboxMarkerColor = MaterialTheme.colorScheme.primary
    val checkedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    var blocks by remember(note.id) {
        mutableStateOf(
            note.blocks.ifEmpty { migrateLegacyDocument(note.kind, note.body, note.textStyles, note.checklist) }
                .filter { it.text.isNotBlank() }
                .ifEmpty { listOf(DocumentBlock()) }
        )
    }
    var bodyValue by remember(note.id) {
        mutableStateOf(buildEditorBody(blocks, checkboxMarkerColor, checkedTextColor).let { body ->
            TextFieldValue(body, selection = TextRange(body.length))
        })
    }
    var checklistMode by remember(note.id) {
        mutableStateOf(blocks.firstOrNull()?.type == DocumentBlockType.CHECKLIST)
    }
    var typingFormat by remember(note.id) {
        val initialBody = buildEditorBody(blocks, checkboxMarkerColor, checkedTextColor)
        mutableStateOf(formatAt(initialBody, initialBody.length))
    }
    var dirty by remember(note.id) { mutableStateOf(false) }
    var hasBeenEdited by remember(note.id) { mutableStateOf(false) }
    var saveStatus by remember(note.id) { mutableStateOf("") }
    var editRevision by remember(note.id) { mutableStateOf(0) }
    var editedAt by remember(note.id) { mutableStateOf(note.updatedAt) }
    var bodyTextLayout by remember(note.id) { mutableStateOf<TextLayoutResult?>(null) }
    val bodyFocusRequester = remember(note.id) { FocusRequester() }
    val bodyAreaInteractionSource = remember(note.id) { MutableInteractionSource() }

    LaunchedEffect(note.id, checkboxMarkerColor, checkedTextColor) {
        val parsed = editorBlocksFromValue(bodyValue.annotatedString, blocks)
        blocks = parsed
        val refreshed = buildEditorBody(parsed, checkboxMarkerColor, checkedTextColor)
        bodyValue = TextFieldValue(refreshed, selection = bodyValue.selection, composition = bodyValue.composition)
    }

    fun markDirty() {
        dirty = true
        hasBeenEdited = true
        editedAt = System.currentTimeMillis()
        editRevision++
        saveStatus = "Есть несохранённые изменения"
    }

    fun setBodyValue(value: TextFieldValue, markAsDirty: Boolean = true) {
        val parsed = editorBlocksFromValue(value.annotatedString, blocks)
        blocks = parsed
        val rendered = buildEditorBody(parsed, checkboxMarkerColor, checkedTextColor)
        bodyValue = TextFieldValue(rendered, selection = value.selection)
        val lineStart = editorLineStartAt(value.text, value.selection.end)
        checklistMode = value.text.startsWith(NOTE_CHECKBOX_EMPTY, lineStart) ||
            value.text.startsWith(NOTE_CHECKBOX_DONE, lineStart)
        if (markAsDirty) markDirty()
    }

    fun toggleChecklistMode() {
        val cursor = bodyValue.selection.end.coerceIn(0, bodyValue.text.length)
        val lineStart = editorLineStartAt(bodyValue.text, cursor)
        val isChecklist = bodyValue.text.startsWith(NOTE_CHECKBOX_EMPTY, lineStart) ||
            bodyValue.text.startsWith(NOTE_CHECKBOX_DONE, lineStart)
        val replacement = if (isChecklist) "" else NOTE_CHECKBOX_EMPTY
        val editStart = if (isChecklist) lineStart else lineStart
        val editEnd = if (isChecklist) lineStart + NOTE_CHECKBOX_MARKER_LENGTH else lineStart
        val annotated = replaceAnnotatedRange(bodyValue.annotatedString, editStart, editEnd, replacement)
        val delta = replacement.length - (editEnd - editStart)
        fun remap(offset: Int): Int = when {
            offset < editStart -> offset
            offset >= editEnd -> (offset + delta).coerceIn(0, annotated.length)
            else -> (editStart + replacement.length).coerceIn(0, annotated.length)
        }
        val selection = TextRange(remap(bodyValue.selection.start), remap(bodyValue.selection.end))
        setBodyValue(TextFieldValue(annotated, selection = selection), markAsDirty = true)
        bodyFocusRequester.requestFocus()
    }

    fun styleSpan(formatName: String, enabled: Boolean, current: EditorTypingFormat): SpanStyle = when (formatName) {
        "bold" -> SpanStyle(fontWeight = if (enabled) FontWeight.Bold else FontWeight.Normal)
        "italic" -> SpanStyle(
            fontStyle = if (enabled) androidx.compose.ui.text.font.FontStyle.Italic
                else androidx.compose.ui.text.font.FontStyle.Normal
        )
        else -> {
            val underline = if (formatName == "underline") enabled else current.underline
            val strike = if (formatName == "strike") enabled else current.strikethrough
            val decorations = buildList {
                if (underline) add(TextDecoration.Underline)
                if (strike) add(TextDecoration.LineThrough)
            }
            SpanStyle(textDecoration = if (decorations.isEmpty()) TextDecoration.None else TextDecoration.combine(decorations))
        }
    }

    fun toggleTextFormat(formatName: String) {
        val selection = bodyValue.selection
        if (selection.min == selection.max) {
            // With a caret only, this toggles the persistent input mode. The
            // mode is consumed by every subsequent inserted range until toggled
            // off, instead of formatting the character immediately before caret.
            typingFormat = toggleEditorTypingFormat(typingFormat, formatName)
            bodyFocusRequester.requestFocus()
            return
        }

        val currentAtStart = formatAt(bodyValue.annotatedString, selection.min)
        val currentSelection = editorFormatAtSelection(bodyValue.annotatedString, selection)
        val currentlyEnabled = when (formatName) {
            "bold" -> currentSelection.bold
            "italic" -> currentSelection.italic
            "underline" -> currentSelection.underline
            else -> currentSelection.strikethrough
        }
        val updated = buildAnnotatedString {
            append(bodyValue.annotatedString)
            addStyle(styleSpan(formatName, !currentlyEnabled, currentAtStart), selection.min, selection.max)
        }
        val parsed = editorBlocksFromValue(updated, blocks)
        blocks = parsed
        val rendered = buildEditorBody(parsed, checkboxMarkerColor, checkedTextColor)
        bodyValue = TextFieldValue(rendered, selection = selection)
        // Keep the toggled mode active for text typed immediately after the
        // selected range. A second press switches that mode back off.
        typingFormat = setEditorTypingFormat(currentAtStart, formatName, !currentlyEnabled)
        bodyFocusRequester.requestFocus()
        markDirty()
    }

    fun toggleCheckboxAtLine(lineStart: Int) {
        bodyFocusRequester.requestFocus()
        val oldMarker = bodyValue.text.substring(lineStart, (lineStart + NOTE_CHECKBOX_MARKER_LENGTH).coerceAtMost(bodyValue.text.length))
        val replacement = when {
            oldMarker.startsWith(NOTE_CHECKBOX_EMPTY.trimEnd()) -> NOTE_CHECKBOX_DONE.take(1)
            oldMarker.startsWith(NOTE_CHECKBOX_DONE.trimEnd()) -> NOTE_CHECKBOX_EMPTY.take(1)
            else -> return
        }
        val annotated = replaceAnnotatedRange(bodyValue.annotatedString, lineStart, lineStart + 1, replacement)
        val cursor = (lineStart + NOTE_CHECKBOX_MARKER_LENGTH).coerceAtMost(annotated.length)
        setBodyValue(TextFieldValue(annotated, selection = TextRange(cursor)), markAsDirty = true)
    }

    fun currentNote(): Note {
        val meaningfulBlocks = blocks.filter { it.text.isNotBlank() }
        val bodyBlocks = meaningfulBlocks.filter { it.type == DocumentBlockType.PARAGRAPH }
        val legacyBody = bodyBlocks.joinToString("\n") { it.text }
        val legacyStyles = bodyBlocks.firstOrNull()?.textStyles.orEmpty()
        val legacyChecklist = meaningfulBlocks.filter { it.type == DocumentBlockType.CHECKLIST }
            .map { ChecklistItem(id = it.id, text = it.text, checked = it.checked) }
        return note.copy(
            title = title.trim(), body = legacyBody, textStyles = legacyStyles,
            checklist = legacyChecklist, blocks = meaningfulBlocks, kind = NoteKind.NOTE,
            updatedAt = if (hasBeenEdited) editedAt else note.updatedAt,
            colorArgb = noteColorArgb
        )
    }

    fun finishEditing() {
        val current = currentNote()
        val hasContent = current.blocks.any { it.text.isNotBlank() } || current.title.isNotBlank()
        if (isNew && !hasContent) onDiscard() else {
            saveStatus = "Сохранение…"
            onFinish(current) { result ->
                if (result.isFailure) saveStatus = "Не удалось сохранить. Изменения остались в редакторе; попробуйте ещё раз."
            }
        }
    }

    LaunchedEffect(title, blocks, dirty, editRevision) {
        if (!dirty) return@LaunchedEffect
        val candidate = currentNote()
        if (isNew && candidate.title.isBlank() && candidate.blocks.none { it.text.isNotBlank() }) return@LaunchedEffect
        saveStatus = "Сохранение…"
        val revision = editRevision
        delay(400)
        onAutoSave(candidate) { result ->
            if (revision == editRevision) {
                if (result.isSuccess) { dirty = false; saveStatus = "Сохранено" }
                else { dirty = true; saveStatus = "Не удалось сохранить. Изменения остаются в редакторе; измените текст или повторите попытку." }
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val latestCandidate by rememberUpdatedState(currentNote())
    val latestDirty by rememberUpdatedState(dirty)
    val latestHasBeenEdited by rememberUpdatedState(hasBeenEdited)
    val latestRevision by rememberUpdatedState(editRevision)
    val latestAutoSave by rememberUpdatedState(onAutoSave)
    DisposableEffect(lifecycleOwner, note.id) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && (latestDirty || latestHasBeenEdited)) {
                val revision = latestRevision
                latestAutoSave(latestCandidate) { result ->
                    if (revision == latestRevision) {
                        if (result.isSuccess) { dirty = false; saveStatus = "Сохранено" }
                        else { dirty = true; saveStatus = "Не удалось сохранить изменения перед сворачиванием приложения." }
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler { finishEditing() }
    val characterCount = blocks.sumOf { it.text.length }
    val context = LocalContext.current
    fun copyWholeNote() {
        val copiedText = buildString {
            if (title.isNotBlank()) append(title.trim())
            blocks.filter { it.text.isNotBlank() }.forEach { block ->
                if (isNotEmpty()) append('\n')
                if (block.type == DocumentBlockType.CHECKLIST) append("- ")
                append(block.text)
            }
        }
        val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Заметка", copiedText))
        Toast.makeText(context, "Заметка скопирована", Toast.LENGTH_SHORT).show()
    }
    val dateLabel = remember(editedAt) {
        SimpleDateFormat("d MMMM HH:mm", Locale("ru")).format(Date(editedAt))
    }

    val toolbarFormat = if (bodyValue.selection.min == bodyValue.selection.max) {
        typingFormat
    } else {
        editorFormatAtSelection(bodyValue.annotatedString, bodyValue.selection)
    }

    Scaffold(
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth().imePadding().navigationBarsPadding(),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start
                ) {
                    IconButton(
                        onClick = { toggleTextFormat("bold") },
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (toolbarFormat.bold) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    ) {
                        Text("B", color = if (toolbarFormat.bold) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    }
                    IconButton(
                        onClick = { toggleTextFormat("italic") },
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (toolbarFormat.italic) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    ) {
                        Text("I", color = if (toolbarFormat.italic) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, fontSize = 17.sp)
                    }
                    IconButton(
                        onClick = { toggleTextFormat("strike") },
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (toolbarFormat.strikethrough) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    ) {
                        Text("S", color = if (toolbarFormat.strikethrough) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            textDecoration = TextDecoration.LineThrough, fontSize = 17.sp)
                    }
                    IconButton(
                        onClick = { toggleTextFormat("underline") },
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (toolbarFormat.underline) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    ) {
                        Text("U", color = if (toolbarFormat.underline) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            textDecoration = TextDecoration.Underline, fontSize = 17.sp)
                    }
                    IconButton(
                        onClick = ::toggleChecklistMode,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (checklistMode) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    ) {
                        Icon(
                            Icons.Default.CheckBoxOutlineBlank,
                            contentDescription = "Переключить строку чек-листа",
                            tint = if (checklistMode) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    listOf(0xFFE57373, 0xFFFFB74D, 0xFFFFD54F, 0xFF81C784, 0xFF64B5F6, 0xFF9575CD, 0xFF90A4AE).forEach { argb ->
                        Box(
                            Modifier.size(25.dp).padding(4.dp).clip(RoundedCornerShape(50))
                                .background(Color(argb.toInt()))
                                .border(if (noteColorArgb == argb.toInt()) 2.dp else 0.dp, MaterialTheme.colorScheme.onSurfaceVariant, RoundedCornerShape(50))
                                .clickable { noteColorArgb = if (noteColorArgb == argb.toInt()) null else argb.toInt(); markDirty() }
                        )
                    }
                    IconButton(onClick = ::copyWholeNote) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Копировать всю заметку")
                    }
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            BasicTextField(
                value = title,
                onValueChange = { title = it; markDirty() },
                singleLine = true,
                textStyle = MaterialTheme.typography.headlineMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Normal,
                    lineHeight = 38.sp
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
                decorationBox = { inner ->
                    Box {
                        if (title.isEmpty()) Text(
                            "Заголовок",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .65f),
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Normal
                            )
                        )
                        inner()
                    }
                }
            )

            Row(
                Modifier.fillMaxWidth().padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    dateLabel,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "  |  ${russianCharacterCount(characterCount)}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Box(
                modifier = Modifier.fillMaxWidth().heightIn(min = 420.dp)
                    .clickable(
                        interactionSource = bodyAreaInteractionSource,
                        indication = null
                    ) {
                        bodyFocusRequester.requestFocus()
                        val end = bodyValue.text.length
                        bodyValue = bodyValue.copy(selection = TextRange(end))
                        val lineStart = editorLineStartAt(bodyValue.text, end)
                        checklistMode = bodyValue.text.startsWith(NOTE_CHECKBOX_EMPTY, lineStart) ||
                            bodyValue.text.startsWith(NOTE_CHECKBOX_DONE, lineStart)
                        typingFormat = editorFormatAtSelection(bodyValue.annotatedString, TextRange(end))
                    }
            ) {
                BasicTextField(
                    value = bodyValue,
                    onValueChange = { rawNext ->
                        val deletionNormalized = normalizeChecklistMarkerDeletion(bodyValue.text, rawNext)
                        val next = normalizeEmptyChecklistEnter(bodyValue.text, deletionNormalized)
                        if (next.text == bodyValue.text) {
                            // IME dismissal can send the same characters with styles stripped.
                            // Rebuild paragraph/marker styles from the canonical block model.
                            val parsedBlocks = editorBlocksFromValue(bodyValue.annotatedString, blocks)
                            blocks = parsedBlocks
                            bodyValue = restoreEditorTextFieldValue(
                                parsedBlocks, next, checkboxMarkerColor, checkedTextColor
                            )
                            val cursor = next.selection.end.coerceIn(0, bodyValue.text.length)
                            val lineStart = editorLineStartAt(bodyValue.text, cursor)
                            checklistMode = bodyValue.text.startsWith(NOTE_CHECKBOX_EMPTY, lineStart) ||
                                bodyValue.text.startsWith(NOTE_CHECKBOX_DONE, lineStart)
                            typingFormat = editorFormatAtSelection(bodyValue.annotatedString, next.selection)
                        } else {
                            val change = findEditorTextChange(bodyValue.text, next.text)
                            // Preserve styles on unchanged text even when the IME
                            // returns a plain AnnotatedString with old spans stripped.
                            // Then style the entire newly inserted range with the
                            // persistent B/I/U/S input mode.
                            val preservedStyles = mergeEditorSpanStyles(
                                bodyValue.annotatedString,
                                next.text,
                                change
                            )
                            val formatted = applyTypingFormat(
                                preservedStyles,
                                change.start,
                                change.newEnd,
                                typingFormat
                            )
                            val (withChecklistPrefixes, insertedPositions) =
                                if (checklistMode) addChecklistPrefixesToNewLines(formatted, change.start, change.newEnd)
                                else formatted to emptyList()
                            fun mapOffset(offset: Int): Int =
                                mapEditorCaretOffsetAfterChecklistPrefixes(offset, insertedPositions)
                            val mappedSelection = TextRange(
                                mapOffset(next.selection.start).coerceIn(0, withChecklistPrefixes.length),
                                mapOffset(next.selection.end).coerceIn(0, withChecklistPrefixes.length)
                            )
                            val insertedLineBreak = next.text.count { it == '\n' } > bodyValue.text.count { it == '\n' }
                            val markerWasNormalized = next.text != rawNext.text
                            val mappedComposition = if (insertedLineBreak || insertedPositions.isNotEmpty() || markerWasNormalized) {
                                // Structural edits must not retain a composing range into a marker
                                // token that has just been inserted or atomically removed.
                                null
                            } else {
                                next.composition?.let { composition ->
                                    TextRange(
                                        mapOffset(composition.start).coerceIn(0, withChecklistPrefixes.length),
                                        mapOffset(composition.end).coerceIn(0, withChecklistPrefixes.length)
                                    )
                                }
                            }
                            val parsedBlocks = editorBlocksFromValue(withChecklistPrefixes, blocks)
                            blocks = parsedBlocks
                            val renderedBody = buildEditorBody(parsedBlocks, checkboxMarkerColor, checkedTextColor)
                            bodyValue = TextFieldValue(renderedBody, selection = mappedSelection, composition = mappedComposition)
                            val lineStart = editorLineStartAt(renderedBody.text, mappedSelection.end)
                            checklistMode = renderedBody.text.startsWith(NOTE_CHECKBOX_EMPTY, lineStart) ||
                                renderedBody.text.startsWith(NOTE_CHECKBOX_DONE, lineStart)
                            markDirty()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                        .focusRequester(bodyFocusRequester)
                        .onFocusChanged { state ->
                            if (state.isFocused && bodyValue.text.isEmpty()) checklistMode = false
                            if (!state.isFocused) {
                                // Hiding the IME or moving focus can cause a final value
                                // callback that omits custom paragraph and marker styles.
                                val parsedBlocks = editorBlocksFromValue(bodyValue.annotatedString, blocks)
                                blocks = parsedBlocks
                                bodyValue = restoreEditorTextFieldValue(
                                    parsedBlocks,
                                    bodyValue.copy(composition = null),
                                    checkboxMarkerColor,
                                    checkedTextColor
                                )
                            }
                        },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 18.sp,
                        lineHeight = 24.sp
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    onTextLayout = { bodyTextLayout = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Default),
                    decorationBox = { inner -> inner() }
                )

                // Render the same rounded 19dp checkbox used by the previous editor version.
                // The marker text reserves its column but is transparent, allowing full text selection.
                val checklistLineStarts = remember(bodyValue.text) {
                    checklistMarkerLineStarts(bodyValue.text)
                }
                val layout = bodyTextLayout
                val density = androidx.compose.ui.platform.LocalDensity.current
                // Keep drawing existing checkboxes from the last completed layout while
                // Compose measures the new text. Clearing/hiding all overlays on each key
                // press caused visible checkbox flicker. New rows appear as soon as the
                // corresponding onTextLayout callback arrives. Geometry is read only from
                // offsets belonging to that retained layout; current checked state and
                // click targets are resolved against the newest block list by row order.
                if (layout != null) {
                    val layoutMarkers = checklistMarkerLineStarts(layout.layoutInput.text.text)
                    val visibleCount = minOf(layoutMarkers.size, checklistLineStarts.size)
                    for (markerIndex in 0 until visibleCount) {
                        val layoutLineStart = layoutMarkers[markerIndex].first
                        val currentMarker = checklistLineStarts[markerIndex]
                        if (layoutLineStart in 0 until layout.layoutInput.text.length) {
                            val cursorRect = layout.getCursorRect(layoutLineStart)
                            val offsetX = 0.dp
                            val offsetY = with(density) { cursorRect.center.y.toDp() - 18.dp }
                            CompactChecklistCheckbox(
                                checked = currentMarker.second,
                                onCheckedChange = { toggleCheckboxAtLine(currentMarker.first) },
                                modifier = Modifier.offset(x = offsetX, y = offsetY)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            if (saveStatus.startsWith("Не удалось")) {
                Text(
                    saveStatus,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun ContactsScreen(
    crypto: Crypto,
    onBack: () -> Unit,
    directoryName: String = ContactRepository.DIRECTORY_NAME,
    vaultContext: String = ContactRepository.MAIN_VAULT_CONTEXT,
    embedded: Boolean = false,
    onContactsCountChanged: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember(crypto, directoryName, vaultContext) {
        ContactRepository(context, crypto, directoryName, vaultContext)
    }
    var contacts by remember(crypto, directoryName, vaultContext) { mutableStateOf<List<PrivateContact>>(emptyList()) }
    var loaded by remember(crypto, directoryName, vaultContext) { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var contactName by remember { mutableStateOf("") }
    var contactPhone by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    val selectionMode = selectedIds.isNotEmpty()
    LaunchedEffect(contacts.size) { onContactsCountChanged(contacts.size) }

    BackHandler(enabled = embedded && selectionMode) {
        selectedIds = emptySet()
    }

    suspend fun reload() {
        contacts = withContext(Dispatchers.IO) { repository.loadAll() }
        loaded = true
    }

    LaunchedEffect(crypto, directoryName, vaultContext) {
        try {
            reload()
        } catch (_: Exception) {
            loaded = true
            loadError = "Не удалось открыть зашифрованные контакты. Данные не изменены."
        }
    }

    fun openNewContact() {
        editingId = null
        contactName = ""
        contactPhone = ""
        errorMessage = null
        showEditor = true
    }

    fun openContact(contact: PrivateContact) {
        editingId = contact.id
        contactName = contact.name
        contactPhone = contact.phone
        errorMessage = null
        showEditor = true
    }

    fun persistContacts(updated: List<PrivateContact>, onSuccess: () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) { repository.saveAll(updated) }
            }
            busy = false
            result.onSuccess {
                contacts = sortPrivateContacts(updated)
                onSuccess()
            }.onFailure {
                Toast.makeText(context, "Не удалось сохранить контакты.", Toast.LENGTH_LONG).show()
            }
        }
    }

    if (showEditor) {
        AlertDialog(
            onDismissRequest = { if (!busy) showEditor = false },
            title = { Text(if (editingId == null) "Новый контакт" else "Изменить контакт") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = contactName,
                        onValueChange = { contactName = it; errorMessage = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Имя") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = contactPhone,
                        onValueChange = { contactPhone = it; errorMessage = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Номер телефона") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                    errorMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = !busy, onClick = {
                    val normalized = runCatching { validatePrivateContact(contactName, contactPhone) }
                    if (normalized.isFailure) {
                        errorMessage = normalized.exceptionOrNull()?.message ?: "Проверьте имя и номер телефона."
                    } else {
                        val (name, phone) = normalized.getOrThrow()
                        val updated = contacts.filterNot { it.id == editingId } +
                            PrivateContact(id = editingId ?: java.util.UUID.randomUUID().toString(), name = name, phone = phone)
                        persistContacts(updated) { showEditor = false }
                    }
                }) { Text(if (busy) "Сохранение…" else "Сохранить") }
            },
            dismissButton = {
                TextButton(enabled = !busy, onClick = { showEditor = false }) { Text("Отмена") }
            }
        )
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Удалить выбранные контакты?") },
            text = { Text("Будет удалено контактов: ${selectedIds.size}. Это действие нельзя отменить.") },
            confirmButton = {
                TextButton(enabled = !busy, onClick = {
                    val updated = contacts.filterNot { it.id in selectedIds }
                    showDeleteConfirmation = false
                    persistContacts(updated) { selectedIds = emptySet() }
                }) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) { Text("Отмена") }
            }
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            if (!embedded) TopAppBar(
                navigationIcon = {
                    IconButton(onClick = {
                        if (selectionMode) selectedIds = emptySet() else onBack()
                    }) {
                        Icon(
                            if (selectionMode) Icons.Default.Close else Icons.Default.ArrowBack,
                            contentDescription = if (selectionMode) "Отменить выбор" else "Назад"
                        )
                    }
                },
                title = {
                    Text(if (selectionMode) "Выбрано: ${selectedIds.size}" else "Контакты")
                },
                actions = {
                    if (selectionMode) {
                        IconButton(onClick = { showDeleteConfirmation = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Удалить выбранные контакты")
                        }
                    } else {
                        IconButton(onClick = ::openNewContact, enabled = loaded && loadError == null) {
                            Icon(Icons.Default.Add, contentDescription = "Добавить контакт")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (embedded && !selectionMode) {
                FloatingActionButton(onClick = { if (loaded && loadError == null) openNewContact() }) {
                    Icon(Icons.Default.Add, contentDescription = "Добавить контакт")
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
        if (embedded && selectionMode) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text("Выбрано: ${selectedIds.size}", modifier = Modifier.weight(1f))
                IconButton(onClick = { showDeleteConfirmation = true }) {
                    Icon(Icons.Default.Delete, contentDescription = "Удалить выбранные контакты")
                }
                IconButton(onClick = { selectedIds = emptySet() }) {
                    Icon(Icons.Default.Close, contentDescription = "Отменить выбор")
                }
            }
        }
        when {
            !loaded -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            contacts.isEmpty() -> Column(
                Modifier.fillMaxSize().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(42.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Text(
                    if (loadError == null) "Здесь пока нет контактов" else "Не удалось открыть контакты",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(6.dp))
                if (loadError != null) {
                    Text(loadError!!, color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium)
                }
                if (loadError == null && !embedded) {
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = ::openNewContact) { Text("Добавить контакт") }
                }
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(contacts, key = { it.id }) { contact ->
                    val selected = contact.id in selectedIds
                    Card(
                        modifier = Modifier.fillMaxWidth().combinedClickable(
                            onClick = {
                                if (selectionMode) {
                                    selectedIds = if (selected) selectedIds - contact.id else selectedIds + contact.id
                                } else {
                                    openContact(contact)
                                }
                            },
                            onLongClick = { selectedIds = selectedIds + contact.id }
                        ),
                        colors = if (selected) androidx.compose.material3.CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        ) else androidx.compose.material3.CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (selectionMode) {
                                Checkbox(
                                    checked = selected,
                                    onCheckedChange = { checked ->
                                        selectedIds = if (checked) selectedIds + contact.id else selectedIds - contact.id
                                    }
                                )
                            }
                            Column(Modifier.weight(1f).padding(start = if (selectionMode) 4.dp else 0.dp)) {
                                Text(contact.name, style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold)
                                Text(contact.phone, style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", contact.phone, null)))
                                }.onFailure {
                                    Toast.makeText(context, "Не удалось открыть набор номера.", Toast.LENGTH_SHORT).show()
                                }
                            }) {
                                Icon(Icons.Default.Phone, contentDescription = "Позвонить: ${contact.name}")
                            }
                            IconButton(onClick = {
                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                                    as android.content.ClipboardManager
                                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Телефон", contact.phone))
                                Toast.makeText(context, "Номер скопирован", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Скопировать номер")
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SettingsScreen(
    activity: MainActivity,
    crypto: Crypto,
    onBackupRestored: (BackupRestoreResult) -> Unit,
    onBackupSessionRecovered: (Crypto) -> Unit,
    darkTheme: Boolean,
    themeMode: AppThemeMode,
    biometricEnabled: Boolean,
    panicPasswordConfigured: Boolean,
    hiddenVaultConfigured: Boolean,
    screenshotBlockingEnabled: Boolean,
    autoLockMinutes: Int,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onScreenshotBlockingChange: (Boolean) -> Unit,
    onAutoLockChange: (Int) -> Unit,
    onPanicPasswordConfiguredChange: (Boolean) -> Unit,
    onHiddenVaultConfiguredChange: (Boolean) -> Unit,
    onBiometricChange: (Boolean, (String) -> Unit) -> Unit,
    onHiddenVaultRequest: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var versionTapCount by remember { mutableStateOf(0) }
    var lastVersionTapAt by remember { mutableStateOf(0L) }
    val hiddenVaultRequest by rememberUpdatedState(onHiddenVaultRequest)
    val biometricStatus = remember { BiometricVault.canAuthenticate(context) }
    var message by remember { mutableStateOf<String?>(null) }
    var panicConfigured by remember(panicPasswordConfigured) { mutableStateOf(panicPasswordConfigured) }
    var showPanicDialog by remember { mutableStateOf(false) }
    var showRemovePanicDialog by remember { mutableStateOf(false) }
    var panicPassword by remember { mutableStateOf("") }
    var repeatedPanicPassword by remember { mutableStateOf("") }
    var panicBusy by remember { mutableStateOf(false) }
    var panicError by remember { mutableStateOf<String?>(null) }
    var showHiddenSetupDialog by remember { mutableStateOf(false) }
    var hiddenPassword by remember { mutableStateOf("") }
    var repeatedHiddenPassword by remember { mutableStateOf("") }
    var hiddenSetupBusy by remember { mutableStateOf(false) }
    var hiddenSetupError by remember { mutableStateOf<String?>(null) }
    var showBackupExportDialog by remember { mutableStateOf(false) }
    var showBackupImportDialog by remember { mutableStateOf(false) }
    var backupExportPassword by remember { mutableStateOf("") }
    var backupExportRepeat by remember { mutableStateOf("") }
    var backupImportPassword by remember { mutableStateOf("") }
    var backupSourceMainPassword by remember { mutableStateOf("") }
    var backupImportError by remember { mutableStateOf<String?>(null) }
    var backupImportProgress by remember { mutableStateOf<String?>(null) }
    var backupStatus by remember { mutableStateOf<String?>(null) }
    var pendingExportPassword by remember { mutableStateOf<String?>(null) }
    var pendingBackupUri by remember { mutableStateOf<Uri?>(null) }
    var backupBusy by remember { mutableStateOf(false) }
    val currentCrypto by rememberUpdatedState(crypto)

    
    
    BackHandler(enabled = backupBusy) { }

    val backupExportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        activity.allowTemporarySystemUi = false
        activity.preserveSessionOnTemporaryUiReturn = false
        activity.stoppedDuringTemporarySystemUi = false
        val password = pendingExportPassword
        pendingExportPassword = null
        if (uri != null && password != null) {
            backupBusy = true
            activity.backupOperationInProgress = true
            scope.launch {
                try {
                    val result = runCatching {
                        NoteSaveQueue.awaitIdle()
                        withContext(Dispatchers.IO) {
                            BackupManager.exportBackup(context, currentCrypto, password, uri)
                        }
                    }
                    password.toCharArray().fill('\u0000')
                    message = result.fold(
                        onSuccess = { "Зашифрованная резервная копия создана." },
                        onFailure = { "Не удалось создать резервную копию: ${it.message ?: "ошибка"}" }
                    )
                } finally {
                    activity.backupOperationInProgress = false
                    backupBusy = false
                    password.toCharArray().fill('\u0000')
                }
            }
        } else if (password != null) {
            password.toCharArray().fill('\u0000')
            message = "Создание резервной копии отменено."
        }
    }
    val backupImportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        activity.allowTemporarySystemUi = false
        activity.preserveSessionOnTemporaryUiReturn = false
        activity.stoppedDuringTemporarySystemUi = false
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            pendingBackupUri = uri
            backupImportPassword = ""
            backupSourceMainPassword = ""
            backupImportError = null
            backupImportProgress = null
            backupStatus = null
            showBackupImportDialog = true
        }
    }
    val biometricAvailable = biometricStatus == androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS
    val functionalSwitchColors = SwitchDefaults.colors(
        checkedThumbColor = if (darkTheme) Color(0xFF17191B) else Color.White,
        checkedTrackColor = if (darkTheme) Color(0xFFC5CDD3) else Color(0xFF51585E),
        checkedBorderColor = if (darkTheme) Color(0xFFC5CDD3) else Color(0xFF51585E),
        uncheckedThumbColor = if (darkTheme) Color(0xFFE4E8EB) else Color(0xFF5D656B),
        uncheckedTrackColor = if (darkTheme) Color(0xFF46505A) else Color(0xFFD7DDE1),
        uncheckedBorderColor = if (darkTheme) Color(0xFF9AA5AE) else Color(0xFF808A91),
        disabledUncheckedThumbColor = if (darkTheme) Color(0xFF9AA3AA) else Color(0xFFB4BAC0),
        disabledUncheckedTrackColor = if (darkTheme) Color(0xFF333A40) else Color(0xFFE5E8EA),
        disabledUncheckedBorderColor = if (darkTheme) Color(0xFF59636B) else Color(0xFFB5BCC1)
    )

    if (showBackupExportDialog) {
        AlertDialog(
            onDismissRequest = { if (!backupBusy) { showBackupExportDialog = false; backupExportPassword = ""; backupExportRepeat = "" } },
            title = { Text("Создать резервную копию") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Архив включает заметки, фотографии, файлы и настройки Umbra. Он защищён отдельным паролем, который не должен совпадать с другими паролями приложения. Для будущего импорта понадобятся пароль архива и прежний основной пароль Umbra, действовавший на момент создания копии. Биометрическая привязка к устройству не переносится и на новом телефоне настраивается заново.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = backupExportPassword,
                        onValueChange = { backupExportPassword = it },
                        label = { Text("Пароль резервной копии") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        enabled = !backupBusy
                    )
                    OutlinedTextField(
                        value = backupExportRepeat,
                        onValueChange = { backupExportRepeat = it },
                        label = { Text("Повторите пароль") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        enabled = !backupBusy
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !backupBusy && backupExportPassword.isNotEmpty() && backupExportPassword == backupExportRepeat,
                    onClick = {
                        pendingExportPassword = backupExportPassword
                        backupExportPassword = ""
                        backupExportRepeat = ""
                        showBackupExportDialog = false
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                        activity.allowTemporarySystemUi = true
                        activity.preserveSessionOnTemporaryUiReturn = true
                        backupExportLauncher.launch("Umbra-backup-$stamp.snb")
                    }
                ) { Text("Продолжить") }
            },
            dismissButton = {
                TextButton(enabled = !backupBusy, onClick = {
                    showBackupExportDialog = false
                    backupExportPassword = ""
                    backupExportRepeat = ""
                }) { Text("Отмена") }
            }
        )
    }

    if (showBackupImportDialog) {
        AlertDialog(
            onDismissRequest = { if (!backupBusy) { showBackupImportDialog = false; backupImportPassword = ""; backupSourceMainPassword = ""; backupImportError = null; backupImportProgress = null; pendingBackupUri = null } },
            title = { Text("Восстановить резервную копию") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Для восстановления нужны ДВА разных пароля. Первый — отдельный пароль резервной копии, заданный при экспорте. Второй — ПРЕЖНИЙ основной пароль Umbra, которым были зашифрованы данные в момент создания копии. Если после очистки данных вы создали новое пустое хранилище, пароль от него не подойдёт: укажите прежний пароль из исходного приложения. Биометрическая привязка к прежнему устройству не переносится.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = backupImportPassword,
                        onValueChange = { backupImportPassword = it; backupImportError = null },
                        label = { Text("1. Пароль резервной копии") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        enabled = !backupBusy
                    )
                    OutlinedTextField(
                        value = backupSourceMainPassword,
                        onValueChange = { backupSourceMainPassword = it; backupImportError = null },
                        label = { Text("2. Прежний основной пароль Umbra") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        enabled = !backupBusy
                    )
                    if (backupBusy && backupImportProgress != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(backupImportProgress!!, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (backupImportError != null) {
                        Text(backupImportError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !backupBusy && pendingBackupUri != null,
                    onClick = {
                        val uri = pendingBackupUri ?: return@TextButton
                        val backupPassword = backupImportPassword
                        val mainPassword = backupSourceMainPassword
                        val validationError = BackupImportInputValidation.error(backupPassword, mainPassword)
                        if (validationError != null) {
                            backupImportError = validationError
                            return@TextButton
                        }
                        backupImportError = null
                        backupImportProgress = "Запускаю проверку…"
                        backupBusy = true
                        activity.backupOperationInProgress = true
                        scope.launch {
                            try {
                                val result = runCatching {
                                    NoteSaveQueue.awaitIdle()
                                    withContext(Dispatchers.IO) {
                                        BackupManager.restoreBackup(
                                            context, currentCrypto, uri, backupPassword, mainPassword,
                                            onProgress = { stage -> activity.runOnUiThread { backupImportProgress = stage } }
                                        )
                                    }
                                }
                                result.onSuccess { restored ->
                                    onBackupRestored(restored)
                                    showBackupImportDialog = false
                                    pendingBackupUri = null
                                    backupImportPassword = ""
                                    backupSourceMainPassword = ""
                                    backupImportProgress = null
                                    backupStatus = "Резервная копия успешно восстановлена. Биометрию можно включить заново."
                                    message = "Резервная копия восстановлена. Биометрию можно включить заново на этом устройстве."
                                }.onFailure { error ->
                                    (error as? BackupRestoreException)?.recoveredSessionCrypto?.let(onBackupSessionRecovered)
                                    val detail = generateSequence(error as Throwable?) { it.cause }
                                        .mapNotNull { it.message?.takeIf(String::isNotBlank) }
                                        .firstOrNull() ?: error.javaClass.simpleName
                                    backupImportError = "Восстановление не выполнено: $detail"
                                    backupImportProgress = null
                                    backupImportPassword = ""
                                    backupSourceMainPassword = ""
                                }
                            } finally {
                                backupPassword.toCharArray().fill('\u0000')
                                mainPassword.toCharArray().fill('\u0000')
                                activity.backupOperationInProgress = false
                                backupBusy = false
                            }
                        }
                    }
                ) { if (backupBusy) Text("Восстановление…") else Text("Проверить и восстановить") }
            },
            dismissButton = {
                TextButton(enabled = !backupBusy, onClick = {
                    showBackupImportDialog = false
                    backupImportPassword = ""
                    backupSourceMainPassword = ""
                    backupImportError = null
                    backupImportProgress = null
                    pendingBackupUri = null
                }) { Text("Отмена") }
            }
        )
    }

    if (showHiddenSetupDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!hiddenSetupBusy) {
                    showHiddenSetupDialog = false
                    hiddenPassword = ""
                    repeatedHiddenPassword = ""
                    hiddenSetupError = null
                }
            },
            title = { Text("Отдельный пароль") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Пароль не сохраняется в приложении и не может быть восстановлен. Биометрический вход для этой области не применяется.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = hiddenPassword,
                        onValueChange = { hiddenPassword = it; hiddenSetupError = null },
                        label = { Text("Новый пароль") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        enabled = !hiddenSetupBusy
                    )
                    OutlinedTextField(
                        value = repeatedHiddenPassword,
                        onValueChange = { repeatedHiddenPassword = it; hiddenSetupError = null },
                        label = { Text("Повторите пароль") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        enabled = !hiddenSetupBusy
                    )
                    if (hiddenSetupError != null) {
                        Text(hiddenSetupError!!, color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !hiddenSetupBusy && hiddenPassword.isNotEmpty() && hiddenPassword == repeatedHiddenPassword,
                    onClick = {
                        hiddenSetupBusy = true
                        val passphrase = hiddenPassword
                        hiddenPassword = ""
                        repeatedHiddenPassword = ""
                        scope.launch {
                            val conflictCheck = withContext(Dispatchers.Default) {
                                runCatching {
                                    val generation = StorageGate.currentGeneration()
                                    StorageGate.withAccess(generation) {
                                        val primaryKey = Vault.unlock(context, passphrase)
                                        val matchesPrimary = primaryKey != null
                                        primaryKey?.destroy()
                                        matchesPrimary || PanicCredential.verify(context, passphrase)
                                    }
                                }
                            }
                            val result: Result<Unit> = when {
                                conflictCheck.isFailure -> Result.failure(
                                    conflictCheck.exceptionOrNull() ?: IllegalStateException("Хранилище занято")
                                )
                                conflictCheck.getOrThrow() -> Result.failure(
                                    IllegalArgumentException("Используйте пароль, отличный от основного и аварийного.")
                                )
                                else -> withContext(Dispatchers.IO) {
                                    runCatching { HiddenVault.configure(context, passphrase) }
                                }
                            }
                            hiddenSetupBusy = false
                            result.onSuccess {
                                onHiddenVaultConfiguredChange(true)
                                showHiddenSetupDialog = false
                                message = "Настройки сохранены."
                            }.onFailure { error ->
                                hiddenSetupError = error.message ?: "Не удалось настроить хранилище."
                            }
                        }
                    }
                ) { if (hiddenSetupBusy) Text("Создание…") else Text("Создать") }
            },
            dismissButton = {
                TextButton(enabled = !hiddenSetupBusy, onClick = {
                    showHiddenSetupDialog = false
                    hiddenPassword = ""
                    repeatedHiddenPassword = ""
                    hiddenSetupError = null
                }) { Text("Отмена") }
            }
        )
    }

    if (showPanicDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!panicBusy) {
                    showPanicDialog = false
                    panicPassword = ""
                    repeatedPanicPassword = ""
                    panicError = null
                }
            },
            title = { Text(if (panicConfigured) "Изменить секретный пароль" else "Секретный пароль уничтожения") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Этот пароль вводится в то же поле, что и основной. При его вводе Umbra покажет «Попытки исчерпаны» и без подтверждения начнёт необратимое уничтожение всех локальных данных и ключей.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = panicPassword,
                        onValueChange = { panicPassword = it; panicError = null },
                        label = { Text("Секретный пароль") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        enabled = !panicBusy
                    )
                    OutlinedTextField(
                        value = repeatedPanicPassword,
                        onValueChange = { repeatedPanicPassword = it; panicError = null },
                        label = { Text("Повторите секретный пароль") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        enabled = !panicBusy
                    )
                    if (panicError != null) {
                        Text(panicError!!, color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !panicBusy && panicPassword.isNotEmpty() && panicPassword == repeatedPanicPassword,
                    onClick = {
                        panicBusy = true
                        panicError = null
                        scope.launch {
                            val isPrimaryPassword = withContext(Dispatchers.Default) {
                                val testCrypto = Vault.unlock(context, panicPassword)
                                val matchesPrimary = testCrypto != null
                                testCrypto?.destroy()
                                matchesPrimary
                            }
                            val isHiddenPassword = if (isPrimaryPassword) false else {
                                withContext(Dispatchers.Default) {
                                    HiddenVault.matchesPassphrase(context, panicPassword)
                                }
                            }
                            if (isPrimaryPassword) {
                                panicError = "Задайте другой секретный пароль."
                                panicBusy = false
                            } else if (isHiddenPassword) {
                                panicError = "Задайте другой секретный пароль."
                                panicBusy = false
                            } else {
                                val saved = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val generation = StorageGate.currentGeneration()
                                        StorageGate.withAccess(generation) {
                                            PanicCredential.set(context, panicPassword)
                                        }
                                    }
                                }
                                panicBusy = false
                                saved.onSuccess {
                                    panicConfigured = true
                                    onPanicPasswordConfiguredChange(true)
                                    showPanicDialog = false
                                    panicPassword = ""
                                    repeatedPanicPassword = ""
                                    message = "Секретный пароль уничтожения установлен."
                                }.onFailure {
                                    panicError = it.message ?: "Не удалось сохранить секретный пароль."
                                }
                            }
                        }
                    }
                ) { if (panicBusy) Text("Сохранение…") else Text("Сохранить") }
            },
            dismissButton = {
                TextButton(
                    enabled = !panicBusy,
                    onClick = {
                        showPanicDialog = false
                        panicPassword = ""
                        repeatedPanicPassword = ""
                        panicError = null
                    }
                ) { Text("Отмена") }
            }
        )
    }

    if (showRemovePanicDialog) {
        AlertDialog(
            onDismissRequest = { showRemovePanicDialog = false },
            title = { Text("Отключить самоуничтожение?") },
            text = { Text("Секретный пароль будет удалён. Основной пароль и данные останутся без изменений.") },
            confirmButton = {
                TextButton(onClick = {
                    val removal = runCatching { PanicCredential.remove(context) }
                    if (removal.isSuccess) {
                        panicConfigured = false
                        onPanicPasswordConfiguredChange(false)
                        showRemovePanicDialog = false
                        message = "Секретный пароль уничтожения удалён."
                    } else {
                        panicConfigured = PanicCredential.isConfigured(context)
                        message = removal.exceptionOrNull()?.message
                            ?: "Не удалось удалить секретный пароль уничтожения."
                    }
                }) { Text("Отключить") }
            },
            dismissButton = {
                TextButton(onClick = { showRemovePanicDialog = false }) { Text("Отмена") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Настройки") },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = !backupBusy) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(20.dp).verticalScroll(rememberScrollState())) {
            Text(
                "Umbra · версия 1.4.31",
                modifier = Modifier.pointerInput(Unit) {
                    detectTapGestures(onTap = {
                        val now = SystemClock.elapsedRealtime()
                        versionTapCount = if (now - lastVersionTapAt <= 1_500L) versionTapCount + 1 else 1
                        lastVersionTapAt = now
                        if (versionTapCount >= 5) {
                            versionTapCount = 0
                            hiddenVaultRequest()
                        }
                    })
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(22.dp))
            Text("Внешний вид", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Column(Modifier.fillMaxWidth().padding(vertical = 9.dp)) {
                Text("Оформление", style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(3.dp))
                Text(
                    when (themeMode) {
                        AppThemeMode.SYSTEM -> "Тема автоматически следует настройкам устройства"
                        AppThemeMode.LIGHT -> "Выбрана светлая нейтральная тема"
                        AppThemeMode.DARK -> "Выбрана тёмная графитовая тема"
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    FilterChip(
                        selected = themeMode == AppThemeMode.SYSTEM,
                        onClick = { onThemeModeChange(AppThemeMode.SYSTEM) },
                        label = { Text("Как на устройстве") }
                    )
                    FilterChip(
                        selected = themeMode == AppThemeMode.LIGHT,
                        onClick = { onThemeModeChange(AppThemeMode.LIGHT) },
                        label = { Text("Светлая") }
                    )
                    FilterChip(
                        selected = themeMode == AppThemeMode.DARK,
                        onClick = { onThemeModeChange(AppThemeMode.DARK) },
                        label = { Text("Тёмная") }
                    )
                }
            }
            Spacer(Modifier.height(26.dp))
            Text("Безопасность", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            if (!hiddenVaultConfigured) {
                SettingRow(
                    title = "Дополнительное файловое хранилище",
                    subtitle = "Можно создать отдельную область с независимым паролем."
                ) {
                    TextButton(onClick = { showHiddenSetupDialog = true }) { Text("Настроить") }
                }
                Spacer(Modifier.height(18.dp))
            }
            SettingRow(
                title = "Вход по отпечатку",
                subtitle = when {
                    biometricEnabled -> "Включён. Основной пароль остаётся доступен."
                    biometricAvailable -> "Можно разблокировать приложение сильной биометрией Android."
                    biometricStatus == androidx.biometric.BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                        "Сначала добавьте отпечаток или биометрию в настройках Android."
                    else -> "На устройстве нет доступной сильной биометрии."
                }
            ) {
                Switch(
                    checked = biometricEnabled,
                    enabled = biometricAvailable || biometricEnabled,
                    onCheckedChange = { enabled -> onBiometricChange(enabled) { message = it } },
                    colors = functionalSwitchColors
                )
            }
            Spacer(Modifier.height(18.dp))
            SettingRow(
                title = "Блокировка скриншотов",
                subtitle = if (screenshotBlockingEnabled)
                    "Снимки экрана и запись экрана заблокированы для окна приложения"
                else "Снимки экрана разрешены"
            ) {
                Switch(
                    checked = screenshotBlockingEnabled,
                    onCheckedChange = onScreenshotBlockingChange,
                    colors = functionalSwitchColors
                )
            }
            Spacer(Modifier.height(18.dp))
            SettingRow(
                title = "Секретный пароль уничтожения",
                subtitle = if (panicConfigured)
                    "Установлен. Ввод на экране блокировки уничтожает все локальные хранилища и ключи."
                else "Не установлен. При необходимости задайте отдельный пароль."
            ) {
                TextButton(onClick = { showPanicDialog = true }) {
                    Text(if (panicConfigured) "Изменить" else "Установить")
                }
            }
            if (panicConfigured) {
                TextButton(onClick = { showRemovePanicDialog = true }) {
                    Text("Отключить секретный пароль")
                }
            }
            if (message != null) {
                Spacer(Modifier.height(8.dp))
                Text(message!!, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(26.dp))
            Text("Автоблокировка", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf(
                    -1 to "Никогда",
                    0 to "Мгновенно",
                    1 to "1 мин",
                    5 to "5 мин",
                    10 to "10 мин",
                    15 to "15 мин",
                    30 to "30 мин"
                ).forEach { (minutes, label) ->
                    FilterChip(
                        selected = autoLockMinutes == minutes,
                        onClick = { onAutoLockChange(minutes) },
                        label = { Text(label) }
                    )
                }
            }
            Spacer(Modifier.height(25.dp))
            Text("Резервное копирование", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                "Создайте переносимый зашифрованный архив или восстановите данные. При импорте нужны пароль архива и прежний основной пароль Umbra, действовавший при создании копии.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { showBackupExportDialog = true },
                    enabled = !backupBusy,
                    modifier = Modifier.weight(1f)
                ) { Text("Экспорт") }
                Button(
                    onClick = {
                        activity.allowTemporarySystemUi = true
                        activity.preserveSessionOnTemporaryUiReturn = true
                        backupImportLauncher.launch(arrayOf("application/octet-stream", "application/x-umbra-backup", "*/*"))
                    },
                    enabled = !backupBusy,
                    modifier = Modifier.weight(1f)
                ) { Text("Импорт") }
            }
            if (backupBusy) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("Обработка резервной копии…", style = MaterialTheme.typography.bodySmall)
                }
            }
            if (backupStatus != null) {
                Spacer(Modifier.height(8.dp))
                Text(backupStatus!!, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(28.dp))
            Spacer(
                Modifier.fillMaxWidth().height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Spacer(Modifier.height(12.dp))
            TextButton(
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://infernics.ru")))
                    }.onFailure {
                        message = "Не удалось открыть infernics.ru. Проверьте подключение к интернету."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Поддержать разработчика")
            }
        }
    }
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String,
    control: @Composable () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 14.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(3.dp))
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall)
        }
        control()
    }
}


@Composable
private fun AudioRecordingControl(
    crypto: Crypto,
    storageDirectoryName: String,
    onRecordingFinished: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val recording by AudioRecordingService.isRecording.collectAsState()
    val recordingError by AudioRecordingService.lastError.collectAsState()
    var wasRecording by remember { mutableStateOf(recording) }
    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            runCatching { AudioRecordingService.start(context, crypto, storageDirectoryName) }
                .onFailure { Toast.makeText(context, "Не удалось запустить диктофон: ${it.message}", Toast.LENGTH_LONG).show() }
        } else {
            Toast.makeText(context, "Для записи нужен доступ к микрофону.", Toast.LENGTH_LONG).show()
        }
    }
    LaunchedEffect(recording) {
        if (wasRecording && !recording) onRecordingFinished?.invoke()
        wasRecording = recording
    }
    LaunchedEffect(recordingError) {
        if (recordingError != null) {
            Toast.makeText(context, recordingError, Toast.LENGTH_LONG).show()
            AudioRecordingService.lastError.value = null
        }
    }
    SmallFloatingActionButton(
        onClick = {
            if (recording) {
                AudioRecordingService.stop(context)
            } else {
                val permissions = buildList {
                    add(Manifest.permission.RECORD_AUDIO)
                    if (android.os.Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
                }.filter { ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED }
                if (permissions.isEmpty()) {
                    runCatching { AudioRecordingService.start(context, crypto, storageDirectoryName) }
                        .onFailure { Toast.makeText(context, "Не удалось запустить диктофон: ${it.message}", Toast.LENGTH_LONG).show() }
                } else permissionLauncher.launch(permissions.toTypedArray())
            }
        }
    ) {
        Icon(
            if (recording) Icons.Default.Stop else Icons.Default.Mic,
            contentDescription = if (recording) "Остановить запись" else "Начать аудиозапись"
        )
    }
}

private fun selectedDocumentUris(data: Intent?): List<Uri> {
    if (data == null) return emptyList()
    val selected = mutableListOf<Uri>()
    data.data?.let { selected.add(it) }
    val clip = data.clipData
    if (clip != null) {
        for (index in 0 until clip.itemCount) {
            clip.getItemAt(index).uri?.let { selected.add(it) }
        }
    }
    return selected.distinctBy { it.toString() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FileVaultScreen(
    activity: MainActivity,
    crypto: Crypto,
    onBack: () -> Unit,
    onLock: () -> Unit,
    onOpenCamera: () -> Unit,
    storageDirectoryName: String = "file_vault",
    initialTab: Int = 0,
    mainCrypto: Crypto? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val audioRecording by AudioRecordingService.isRecording.collectAsState()
    val repository = remember(crypto, storageDirectoryName) {
        FileVaultRepository(context, crypto, storageDirectoryName)
    }
    val mainRepository = remember(mainCrypto) {
        mainCrypto?.let { FileVaultRepository(context, it, "file_vault") }
    }
    var files by remember { mutableStateOf<List<VaultFile>>(emptyList()) }
    var showAddSourceDialog by remember { mutableStateOf(false) }
    var showMainVaultPicker by remember { mutableStateOf(false) }
    var mainVaultFiles by remember { mutableStateOf<List<VaultFile>>(emptyList()) }
    var selectedMainVaultIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var playingFileId by remember { mutableStateOf<String?>(null) }
    var playbackPaused by remember { mutableStateOf(false) }
    var playbackPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var playbackTempFile by remember { mutableStateOf<java.io.File?>(null) }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var pendingExport by remember { mutableStateOf<VaultFile?>(null) }
    var deleteTarget by remember { mutableStateOf<VaultFile?>(null) }
    var previewTarget by remember { mutableStateOf<VaultFile?>(null) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectionMode by remember { mutableStateOf(false) }
    var confirmBatchDelete by remember { mutableStateOf(false) }
    var pendingBatchExportIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var showSearch by remember(storageDirectoryName) { mutableStateOf(false) }
    var searchQuery by remember(storageDirectoryName) { mutableStateOf("") }
    var contactsCount by remember(storageDirectoryName) { mutableStateOf(0) }

    LaunchedEffect(crypto, storageDirectoryName) {
        contactsCount = runCatching {
            withContext(Dispatchers.IO) {
                val hidden = storageDirectoryName == HiddenVault.DIRECTORY_NAME
                ContactRepository(
                    context,
                    crypto,
                    if (hidden) HiddenVault.DIRECTORY_NAME else ContactRepository.DIRECTORY_NAME,
                    if (hidden) ContactRepository.HIDDEN_VAULT_CONTEXT else ContactRepository.MAIN_VAULT_CONTEXT
                ).loadAll().size
            }
        }.getOrDefault(0)
    }

    BackHandler {
        if (selectionMode) {
            selectedIds = emptySet()
            selectionMode = false
        } else {
            onBack()
        }
    }

    suspend fun reload() {
        files = withContext(Dispatchers.IO) { repository.loadAll() }
        selectedIds = selectedIds.intersect(files.map { it.id }.toSet())
        if (files.isEmpty()) selectionMode = false
        loading = false
    }

    fun stopPlayback() {
        runCatching { playbackPlayer?.stop() }
        runCatching { playbackPlayer?.release() }
        playbackPlayer = null
        playbackTempFile?.let { file ->
            kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                runCatching { repository.deletePlaybackFile(file) }
            }
        }
        playbackTempFile = null
        playingFileId = null
        playbackPaused = false
    }

    fun togglePlayback(item: VaultFile) {
        if (!item.isAudioLike()) return
        if (playingFileId == item.id) {
            val player = playbackPlayer
            if (player?.isPlaying == true) {
                player.pause()
                playbackPaused = true
            } else {
                runCatching { player?.start() }
                playbackPaused = false
            }
            return
        }
        stopPlayback()
        busy = true
        scope.launch {
            var prepared: java.io.File? = null
            var player: MediaPlayer? = null
            try {
                val playbackFile = withContext(Dispatchers.IO) {
                    repository.preparePlaybackFile(item.id)
                }
                prepared = playbackFile
                val localPlayer = MediaPlayer()
                player = localPlayer
                localPlayer.setDataSource(playbackFile.absolutePath)
                localPlayer.setOnCompletionListener {
                    runCatching { it.release() }
                    playbackPlayer = null
                    playbackTempFile?.let { file ->
                        scope.launch(Dispatchers.IO) { runCatching { repository.deletePlaybackFile(file) } }
                    }
                    playbackTempFile = null
                    playingFileId = null
                    playbackPaused = false
                }
                localPlayer.setOnErrorListener { failedPlayer, _, _ ->
                    runCatching { failedPlayer.release() }
                    playbackPlayer = null
                    playbackTempFile?.let { file ->
                        scope.launch(Dispatchers.IO) { runCatching { repository.deletePlaybackFile(file) } }
                    }
                    playbackTempFile = null
                    playingFileId = null
                    playbackPaused = false
                    true
                }
                withContext(Dispatchers.IO) { localPlayer.prepare() }
                localPlayer.start()
                playbackPlayer = localPlayer
                playbackTempFile = playbackFile
                playingFileId = item.id
                playbackPaused = false
            } catch (error: Exception) {
                runCatching { player?.release() }
                prepared?.let { file ->
                    withContext(Dispatchers.IO) { runCatching { repository.deletePlaybackFile(file) } }
                }
                message = "Не удалось воспроизвести аудио: ${error.message ?: "ошибка декодирования"}"
            } finally {
                busy = false
            }
        }
    }

    DisposableEffect(repository) {
        onDispose { stopPlayback() }
    }

    fun toggleSelection(id: String) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
        selectionMode = true
    }

    fun finishTemporaryPicker() {
        activity.allowTemporarySystemUi = false
        activity.stoppedDuringTemporarySystemUi = false
        activity.preserveSessionOnTemporaryUiReturn = false
    }

    LaunchedEffect(crypto) { reload() }

    
    
    val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        finishTemporaryPicker()
        val data = result.data
        val uris = if (result.resultCode == Activity.RESULT_OK) {
            selectedDocumentUris(data)
        } else emptyList()

        if (uris.isNotEmpty()) {
            val grantFlags = (data?.flags ?: 0) and
                (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            val persistableGrant = data?.let {
                it.flags and Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION != 0
            } == true
            if (persistableGrant && grantFlags != 0) {
                uris.forEach { uri ->
                    runCatching { context.contentResolver.takePersistableUriPermission(uri, grantFlags) }
                }
            }

            busy = true
            message = null
            scope.launch {
                val resultBatch = withContext(Dispatchers.IO) {
                    runCatching { repository.importManyAndRemoveOriginal(uris) }
                }
                busy = false
                resultBatch.onSuccess { batch ->
                    message = buildString {
                        append("Добавлено в защищённое хранилище: ${batch.imported}.")
                        append(" Оригиналы перезаписаны: ${batch.originalsOverwritten}; удалены провайдером: ${batch.originalsDeleted}.")
                        if (batch.failedNames.isNotEmpty()) {
                            append(" Не удалось обработать: ${batch.failedNames.joinToString()}")
                        }
                        if (batch.imported > batch.originalsDeleted) {
                            append(" Некоторые исходники могли остаться — проверьте исходное расположение.")
                        }
                    }
                }.onFailure { error ->
                    message = "Не удалось выполнить импорт: ${error.message ?: "ошибка чтения"}. Исходные файлы не удалялись этим шагом."
                }
                reload()
            }
        } else {
            
            message = null
        }
    }

    val exportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        finishTemporaryPicker()
        val item = pendingExport
        pendingExport = null
        if (uri != null && item != null) {
            busy = true
            message = null
            scope.launch {
                val result = withContext(Dispatchers.IO) { runCatching { repository.export(item.id, uri) } }
                busy = false
                result.onSuccess { message = "Файл расшифрован и сохранён в выбранное место." }
                    .onFailure { message = "Не удалось экспортировать файл: ${it.message ?: "ошибка записи"}" }
                reload()
            }
        }
    }

    val treeLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        finishTemporaryPicker()
        val ids = pendingBatchExportIds
        pendingBatchExportIds = emptyList()
        if (treeUri != null && ids.isNotEmpty()) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching { context.contentResolver.takePersistableUriPermission(treeUri, flags) }
            busy = true
            message = null
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching { repository.exportManyToTree(ids, treeUri) }
                }
                busy = false
                result.onSuccess { batch ->
                    message = buildString {
                        append("Расшифровано: ${batch.exported}.")
                        if (batch.failedNames.isNotEmpty()) {
                            append(" Не удалось: ${batch.failedNames.joinToString()}")
                        }
                    }
                }.onFailure { message = "Ошибка массовой расшифровки: ${it.message ?: "неизвестная ошибка"}" }
                selectedIds = emptySet()
                selectionMode = false
            }
        }
    }

    fun requestExport(item: VaultFile) {
        pendingExport = item
        activity.allowTemporarySystemUi = true
        activity.preserveSessionOnTemporaryUiReturn = true
        exportLauncher.launch(item.name)
    }

    fun requestBatchExport() {
        if (selectedIds.isEmpty()) return
        pendingBatchExportIds = selectedIds.toList()
        activity.allowTemporarySystemUi = true
        activity.preserveSessionOnTemporaryUiReturn = true
        treeLauncher.launch(null)
    }

    

    if (showAddSourceDialog) {
        AlertDialog(
            onDismissRequest = { showAddSourceDialog = false },
            title = { Text("Добавить в секретное хранилище") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Выберите источник файлов и фотографий.")
                    TextButton(onClick = {
                        showAddSourceDialog = false
                        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = "*/*"
                            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or
                                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                        }
                        activity.allowTemporarySystemUi = true
                        activity.preserveSessionOnTemporaryUiReturn = true
                        importLauncher.launch(intent)
                    }) { Text("Из памяти устройства") }
                    TextButton(onClick = {
                        showAddSourceDialog = false
                        val source = mainRepository
                        if (source == null) {
                            message = "Обычное хранилище сейчас недоступно."
                        } else {
                            busy = true
                            scope.launch {
                                mainVaultFiles = withContext(Dispatchers.IO) { source.loadAll() }
                                selectedMainVaultIds = emptySet()
                                showMainVaultPicker = true
                                busy = false
                            }
                        }
                    }) { Text("Из обычного хранилища") }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showAddSourceDialog = false }) { Text("Отмена") } }
        )
    }

    if (showMainVaultPicker) {
        AlertDialog(
            onDismissRequest = { showMainVaultPicker = false; selectedMainVaultIds = emptySet() },
            title = { Text("Обычное хранилище") },
            text = {
                if (mainVaultFiles.isEmpty()) {
                    Text("В обычном хранилище пока нет файлов.")
                } else {
                    Column(
                        Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        mainVaultFiles.forEach { sourceItem ->
                            Row(
                                Modifier.fillMaxWidth().clickable {
                                    selectedMainVaultIds = if (sourceItem.id in selectedMainVaultIds)
                                        selectedMainVaultIds - sourceItem.id else selectedMainVaultIds + sourceItem.id
                                }.padding(vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = sourceItem.id in selectedMainVaultIds,
                                    onCheckedChange = { checked ->
                                        selectedMainVaultIds = if (checked) selectedMainVaultIds + sourceItem.id
                                            else selectedMainVaultIds - sourceItem.id
                                    }
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(sourceItem.name, maxLines = 2)
                                    Text(formatBytes(sourceItem.sizeBytes), style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = selectedMainVaultIds.isNotEmpty() && !busy,
                    onClick = {
                        val source = mainRepository ?: return@TextButton
                        val ids = selectedMainVaultIds.toList()
                        busy = true
                        showMainVaultPicker = false
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                ids.mapNotNull { id ->
                                    runCatching { repository.moveFrom(source, id) }.exceptionOrNull()?.let { id to it }
                                }
                            }
                            reload()
                            busy = false
                            selectedMainVaultIds = emptySet()
                            message = if (result.isEmpty()) {
                                "Перемещено в секретное хранилище: ${ids.size}. Оригиналы удалены из обычного хранилища."
                            } else {
                                "Перемещено: ${ids.size - result.size} из ${ids.size}. Ошибки: ${result.size}. Неудачные оригиналы сохранены."
                            }
                        }
                    }
                ) { Text("Переместить (${selectedMainVaultIds.size})") }
            },
            dismissButton = {
                TextButton(onClick = { showMainVaultPicker = false; selectedMainVaultIds = emptySet() }) {
                    Text("Отмена")
                }
            }
        )
    }

    if (deleteTarget != null) {
        val item = deleteTarget!!
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Удалить файл из хранилища?") },
            text = { Text("Зашифрованная копия «${item.name}» будет удалена.") },
            confirmButton = {
                TextButton(onClick = {
                    deleteTarget = null
                    if (previewTarget?.id == item.id) previewTarget = null
                    busy = true
                    scope.launch {
                        withContext(Dispatchers.IO) { repository.delete(item.id) }
                        reload()
                        busy = false
                    }
                }) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Отмена") }
            }
        )
    }

    if (confirmBatchDelete) {
        AlertDialog(
            onDismissRequest = { confirmBatchDelete = false },
            title = { Text("Удалить выбранные файлы?") },
            text = { Text("Будет удалено зашифрованных объектов: ${selectedIds.size}. Это действие нельзя отменить.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmBatchDelete = false
                    val ids = selectedIds.toList()
                    busy = true
                    scope.launch {
                        val removed = withContext(Dispatchers.IO) { repository.deleteMany(ids) }
                        selectedIds = emptySet()
                        selectionMode = false
                        reload()
                        busy = false
                        message = "Удалено из защищённого хранилища: $removed."
                    }
                }) { Text("Удалить") }
            },
            dismissButton = { TextButton(onClick = { confirmBatchDelete = false }) { Text("Отмена") } }
        )
    }

    previewTarget?.let { item ->
        VaultImagePreviewDialog(
            item = item,
            repository = repository,
            onDismiss = { previewTarget = null },
            onExport = { previewTarget = null; requestExport(item) },
            onDelete = { previewTarget = null; deleteTarget = item }
        )
    }

    val imageFiles = files.filter { it.isImageFile() }
    val otherFiles = files.filterNot { it.isImageFile() }
    val filteredImageFiles = imageFiles.filter { item ->
        PhotoDatePolicy.matches(item.name, item.dateTakenAt ?: item.addedAt, searchQuery)
    }
    val filteredOtherFiles = otherFiles.filter { item ->
        PhotoDatePolicy.matches(item.name, item.addedAt, searchQuery)
    }
    val imageGroups = filteredImageFiles
        .groupBy { item -> PhotoDatePolicy.dayKey(item.dateTakenAt ?: item.addedAt) }
        .toSortedMap(compareByDescending { it })
    var selectedTab by remember(storageDirectoryName, initialTab) { mutableStateOf(initialTab.coerceIn(0, 2)) }
    LaunchedEffect(selectedTab) {
        if (selectedTab == 2) {
            selectedIds = emptySet()
            selectionMode = false
            showSearch = false
            searchQuery = ""
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (selectionMode) Text("Выбрано: ${selectedIds.size}")
                    else if (selectedTab == 2) Text("Контакты")
                    else Text("Хранилище")
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (selectionMode) {
                            selectedIds = emptySet()
                            selectionMode = false
                        } else onBack()
                    }) {
                        Icon(Icons.Default.ArrowBack,
                            contentDescription = if (selectionMode) "Отменить выбор" else "К заметкам")
                    }
                },
                actions = {
                    if (selectedTab != 2) {
                        if (selectionMode) {
                            IconButton(onClick = { selectedIds = files.map { it.id }.toSet() }) {
                                Icon(Icons.Default.CheckBox, contentDescription = "Выбрать все")
                            }
                            IconButton(onClick = ::requestBatchExport, enabled = selectedIds.isNotEmpty()) {
                                Icon(Icons.Default.SaveAlt, contentDescription = "Расшифровать выбранные")
                            }
                            IconButton(onClick = { confirmBatchDelete = true }, enabled = selectedIds.isNotEmpty()) {
                                Icon(Icons.Default.Delete, contentDescription = "Удалить выбранные")
                            }
                        } else if (files.isNotEmpty()) {
                            IconButton(onClick = { selectionMode = true }) {
                                Icon(Icons.Default.CheckBox, contentDescription = "Выбрать файлы")
                            }
                        }
                        if (!selectionMode) {
                            IconButton(onClick = {
                                showSearch = !showSearch
                                if (!showSearch) searchQuery = ""
                            }) {
                                Icon(
                                    if (showSearch) Icons.Default.Close else Icons.Default.Search,
                                    contentDescription = if (showSearch) "Закрыть поиск" else "Поиск по названию или дате"
                                )
                            }
                        }
                    }
                    if (selectedTab == 2 && audioRecording && !selectionMode) {
                        IconButton(onClick = { AudioRecordingService.stop(context) }) {
                            Icon(Icons.Default.Stop, contentDescription = "Остановить аудиозапись")
                        }
                    }
                    if (!selectionMode) {
                        IconButton(onClick = onLock, enabled = !audioRecording) {
                            Icon(Icons.Default.Lock, contentDescription = "Заблокировать")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!selectionMode && selectedTab != 2) {
                    SmallFloatingActionButton(onClick = onOpenCamera) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = "Открыть камеру")
                    }
                }
                if (selectedTab != 2 && (!selectionMode || audioRecording)) AudioRecordingControl(
                    crypto = crypto,
                    storageDirectoryName = storageDirectoryName,
                    onRecordingFinished = { scope.launch { reload() } }
                )
                if (selectedTab != 2) FloatingActionButton(
                    onClick = {
                        if (storageDirectoryName == HiddenVault.DIRECTORY_NAME) {
                            showAddSourceDialog = true
                        } else {
                            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                                addCategory(Intent.CATEGORY_OPENABLE)
                                type = "*/*"
                                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                                addFlags(
                                    Intent.FLAG_GRANT_READ_URI_PERMISSION or
                                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                                        Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                                )
                            }
                            activity.allowTemporarySystemUi = true
                            activity.preserveSessionOnTemporaryUiReturn = true
                            importLauncher.launch(intent)
                        }
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Добавить файл")
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).pointerInput(selectedTab) {
                var horizontalDistance = 0f
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, dragAmount ->
                        horizontalDistance += dragAmount
                        change.consume()
                    },
                    onDragEnd = {
                        if (horizontalDistance <= -56f) selectedTab = (selectedTab + 1).coerceAtMost(2)
                        else if (horizontalDistance >= 56f) selectedTab = (selectedTab - 1).coerceAtLeast(0)
                        horizontalDistance = 0f
                    },
                    onDragCancel = { horizontalDistance = 0f }
                )
            }
        ) {
            if (message != null && selectedTab != 2) {
                Text(
                    message!!,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Фото (${imageFiles.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Файлы (${otherFiles.size})") }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Контакты ($contactsCount)") }
                )
            }
            if (showSearch) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    singleLine = true,
                    label = { Text("Название или дата") },
                    placeholder = { Text("Например, 12.08.2026") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Очистить поиск")
                            }
                        }
                    }
                )
            }
            when {
                selectedTab == 2 -> ContactsScreen(
                    crypto = crypto,
                    onBack = onBack,
                    directoryName = if (storageDirectoryName == HiddenVault.DIRECTORY_NAME)
                        HiddenVault.DIRECTORY_NAME else ContactRepository.DIRECTORY_NAME,
                    vaultContext = if (storageDirectoryName == HiddenVault.DIRECTORY_NAME)
                        ContactRepository.HIDDEN_VAULT_CONTEXT else ContactRepository.MAIN_VAULT_CONTEXT,
                    embedded = true,
                    onContactsCountChanged = { contactsCount = it },
                    modifier = Modifier.weight(1f)
                )
                loading || busy -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                selectedTab == 0 && filteredImageFiles.isEmpty() -> Box(
                    Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(28.dp)) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(38.dp))
                        Spacer(Modifier.height(10.dp))
                        Text(if (imageFiles.isEmpty()) "Фотографий пока нет" else "Ничего не найдено")
                        Text(if (imageFiles.isEmpty()) "Сделайте снимок камерой или добавьте фотографию кнопкой «+»." else "Измените название или дату поиска.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
                selectedTab == 1 && filteredOtherFiles.isEmpty() -> Box(
                    Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(28.dp)) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(38.dp))
                        Spacer(Modifier.height(10.dp))
                        Text(if (otherFiles.isEmpty()) "Файлов пока нет" else "Ничего не найдено")
                        Text(if (otherFiles.isEmpty()) "Добавьте файл кнопкой «+»." else "Измените название или дату поиска.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
                selectedTab == 0 -> LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    imageGroups.forEach { (dayKey, dayFiles) ->
                        item(key = "photo-date-$dayKey") {
                            Text(
                                PhotoDatePolicy.groupLabel(dayKey),
                                modifier = Modifier.fillMaxWidth().padding(start = 2.dp, top = 8.dp, bottom = 2.dp),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        items(
                            dayFiles.sortedByDescending { it.dateTakenAt ?: it.addedAt }.chunked(2),
                            key = { row -> "images-${row.first().id}" }
                        ) { rowFiles ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                rowFiles.forEach { item ->
                                    VaultImageTile(
                                        item = item,
                                        repository = repository,
                                        modifier = Modifier.weight(1f),
                                        selected = item.id in selectedIds,
                                        selectionMode = selectionMode,
                                        onToggleSelection = { toggleSelection(item.id) },
                                        onLongSelect = { toggleSelection(item.id) },
                                        onPreview = { previewTarget = item }
                                    )
                                }
                                repeat(2 - rowFiles.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
                else -> LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredOtherFiles, key = { it.id }) { item ->
                        VaultDocumentRow(
                            item = item,
                            selected = item.id in selectedIds,
                            selectionMode = selectionMode,
                            onToggleSelection = { toggleSelection(item.id) },
                            onLongSelect = { toggleSelection(item.id) },
                            onExport = { requestExport(item) },
                            onDelete = { deleteTarget = item },
                            onPlay = { togglePlayback(item) },
                            isPlaying = playingFileId == item.id && !playbackPaused
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VaultImageTile(
    item: VaultFile,
    repository: FileVaultRepository,
    modifier: Modifier = Modifier,
    selected: Boolean,
    selectionMode: Boolean,
    onToggleSelection: () -> Unit,
    onLongSelect: () -> Unit,
    onPreview: () -> Unit
) {
    val thumbnail by androidx.compose.runtime.produceState<android.graphics.Bitmap?>(
        null,
        item.id,
        repository
    ) {
        value = withContext(Dispatchers.IO) { repository.loadThumbnail(item.id, 560) }
    }
    
    
    
    

    Card(
        modifier = modifier.combinedClickable(
            onClick = { if (selectionMode) onToggleSelection() else onPreview() },
            onLongClick = onLongSelect
        ),
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(Modifier.padding(5.dp)) {
            Box(
                modifier = Modifier.fillMaxWidth().aspectRatio(1.12f)
                    .clip(RoundedCornerShape(7.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (thumbnail != null) {
                    Image(
                        bitmap = thumbnail!!.asImageBitmap(),
                        contentDescription = item.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(Icons.Default.InsertDriveFile, contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(30.dp))
                }
                if (selectionMode) {
                    Checkbox(
                        checked = selected,
                        onCheckedChange = { onToggleSelection() },
                        modifier = Modifier.align(Alignment.TopEnd)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), RoundedCornerShape(50))
                    )
                }
            }
            Spacer(Modifier.height(5.dp))
            Text(item.name, maxLines = 1, style = MaterialTheme.typography.labelSmall)

        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VaultDocumentRow(
    item: VaultFile,
    selected: Boolean,
    selectionMode: Boolean,
    onToggleSelection: () -> Unit,
    onLongSelect: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    onPlay: () -> Unit,
    isPlaying: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth().combinedClickable(
            onClick = { if (selectionMode) onToggleSelection() },
            onLongClick = onLongSelect
        ),
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectionMode) {
                Checkbox(checked = selected, onCheckedChange = { onToggleSelection() })
            } else {
                Icon(Icons.Default.InsertDriveFile, contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(27.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.bodyLarge, maxLines = 2)
                Text(
                    "${formatBytes(item.sizeBytes)} · ${SimpleDateFormat("d MMM yyyy", Locale("ru")).format(Date(item.addedAt))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!selectionMode) {
                if (item.isAudioLike()) {
                    IconButton(onClick = onPlay) {
                        Icon(
                            if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Приостановить воспроизведение" else "Воспроизвести аудио"
                        )
                    }
                }
                IconButton(onClick = onExport) {
                    Icon(Icons.Default.SaveAlt, contentDescription = "Экспортировать файл")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Удалить файл")
                }
            }
        }
    }
}

@Composable
private fun VaultImagePreviewDialog(
    item: VaultFile,
    repository: FileVaultRepository,
    onDismiss: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    var previewLoadFinished by remember(item.id) { mutableStateOf(false) }
    val bitmap by androidx.compose.runtime.produceState<android.graphics.Bitmap?>(
        null,
        item.id,
        repository
    ) {
        previewLoadFinished = false
        value = withContext(Dispatchers.IO) {
            runCatching { repository.loadThumbnail(item.id, 1800) }.getOrNull()
        }
        previewLoadFinished = true
    }
    
    
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(12.dp)) {
                Text(item.name, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier.fillMaxWidth().heightIn(max = 560.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap!!.asImageBitmap(),
                            contentDescription = item.name,
                            modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp),
                            contentScale = ContentScale.Fit
                        )
                    } else if (previewLoadFinished) {
                        Text(
                            "Не удалось создать предпросмотр. Файл можно экспортировать или удалить.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        CircularProgressIndicator()
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onDelete) { Text("Удалить") }
                    TextButton(onClick = onExport) { Text("Экспортировать") }
                    TextButton(onClick = onDismiss) { Text("Закрыть") }
                }
            }
        }
    }
}

private fun VaultFile.isImageFile(): Boolean {
    val mime = mimeType.lowercase(Locale.ROOT)
    if (mime.startsWith("image/")) return true
    return name.substringAfterLast('.', "").lowercase(Locale.ROOT) in setOf(
        "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif", "avif"
    )
}

private fun formatBytes(value: Long): String = when {
    value < 1024 -> "$value Б"
    value < 1024L * 1024 -> "${String.format(Locale.US, "%.1f", value / 1024.0)} КБ"
    else -> "${String.format(Locale.US, "%.1f", value / (1024.0 * 1024.0))} МБ"
}
