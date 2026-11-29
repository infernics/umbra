package infernics.umbra

import android.content.Context
import android.content.res.Configuration

internal enum class AppThemeMode(val storageValue: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromStorageValue(value: String?): AppThemeMode? =
            values().firstOrNull { it.storageValue == value }
    }
}

internal fun resolveDarkTheme(mode: AppThemeMode, systemIsDark: Boolean): Boolean = when (mode) {
    AppThemeMode.SYSTEM -> systemIsDark
    AppThemeMode.LIGHT -> false
    AppThemeMode.DARK -> true
}

object AppPreferences {
    private const val FILE_NAME = "umbra_preferences"
    private const val KEY_DARK_THEME = "dark_theme"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_SCREENSHOT_BLOCKING = "screenshot_blocking"
    private const val KEY_AUTO_LOCK_MINUTES = "auto_lock_minutes"
    private const val KEY_INITIAL_BIOMETRIC_OFFER_PENDING = "initial_biometric_offer_pending"
    private const val KEY_HIDE_NOTE_PREVIEWS = "hide_note_previews"
    private const val KEY_STORAGE_PIN_SALT = "storage_pin_salt"
    private const val KEY_STORAGE_PIN_HASH = "storage_pin_hash"

    internal fun getThemeMode(context: Context): AppThemeMode {
        val prefs = preferences(context)
        val storedMode = prefs.getString(KEY_THEME_MODE, null)
        if (storedMode != null) {
            return AppThemeMode.fromStorageValue(storedMode) ?: AppThemeMode.SYSTEM
        }

        // Preserve an explicitly chosen theme from older app versions.
        // A missing legacy key means the user never changed the old default,
        // so the new default should follow the Android system setting.
        return if (prefs.contains(KEY_DARK_THEME)) {
            if (prefs.getBoolean(KEY_DARK_THEME, true)) AppThemeMode.DARK else AppThemeMode.LIGHT
        } else {
            AppThemeMode.SYSTEM
        }
    }

    fun isDarkTheme(context: Context): Boolean = when (getThemeMode(context)) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM ->
            (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
    }

    internal fun setThemeMode(context: Context, mode: AppThemeMode) {
        val legacyDarkValue = when (mode) {
            AppThemeMode.DARK -> true
            AppThemeMode.LIGHT -> false
            AppThemeMode.SYSTEM ->
                (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                    Configuration.UI_MODE_NIGHT_YES
        }
        preferences(context).edit()
            .putString(KEY_THEME_MODE, mode.storageValue)
            .putBoolean(KEY_DARK_THEME, legacyDarkValue)
            .apply()
    }

    fun setDarkTheme(context: Context, enabled: Boolean) {
        setThemeMode(context, if (enabled) AppThemeMode.DARK else AppThemeMode.LIGHT)
    }

    fun isScreenshotBlockingEnabled(context: Context): Boolean =
        preferences(context).getBoolean(KEY_SCREENSHOT_BLOCKING, false)

    fun setScreenshotBlockingEnabled(context: Context, enabled: Boolean) {
        preferences(context).edit().putBoolean(KEY_SCREENSHOT_BLOCKING, enabled).apply()
    }

    fun isInitialBiometricOfferPending(context: Context): Boolean =
        preferences(context).getBoolean(KEY_INITIAL_BIOMETRIC_OFFER_PENDING, false)

    fun setInitialBiometricOfferPending(context: Context, pending: Boolean) {
        preferences(context).edit().putBoolean(KEY_INITIAL_BIOMETRIC_OFFER_PENDING, pending).commit()
    }

    
    fun getAutoLockMinutes(context: Context): Int =
        preferences(context).getInt(KEY_AUTO_LOCK_MINUTES, 0).let { value ->
            if (value in AutoLockPolicy.supportedMinutes) value else 0
        }

    fun setAutoLockMinutes(context: Context, minutes: Int) {
        require(minutes in AutoLockPolicy.supportedMinutes)
        preferences(context).edit().putInt(KEY_AUTO_LOCK_MINUTES, minutes).apply()
    }

    internal fun backupSettings(context: Context): BackupSettings = BackupSettings(
        darkTheme = isDarkTheme(context),
        themeMode = getThemeMode(context),
        screenshotBlocking = isScreenshotBlockingEnabled(context),
        autoLockMinutes = getAutoLockMinutes(context)
    )

    internal fun applyBackupSettings(context: Context, settings: BackupSettings) {
        require(settings.autoLockMinutes in AutoLockPolicy.supportedMinutes)
        check(
            preferences(context).edit()
                .putBoolean(KEY_DARK_THEME, settings.darkTheme)
                .putString(KEY_THEME_MODE, settings.themeMode.storageValue)
                .putBoolean(KEY_SCREENSHOT_BLOCKING, settings.screenshotBlocking)
                .putInt(KEY_AUTO_LOCK_MINUTES, settings.autoLockMinutes)
                .commit()
        ) { "Не удалось восстановить настройки приложения." }
    }


    fun areNotePreviewsHidden(context: Context): Boolean =
        preferences(context).getBoolean(KEY_HIDE_NOTE_PREVIEWS, false)

    fun setNotePreviewsHidden(context: Context, hidden: Boolean) {
        preferences(context).edit().putBoolean(KEY_HIDE_NOTE_PREVIEWS, hidden).apply()
    }

    internal fun storagePinVerifier(context: Context): PinCode.Verifier? {
        val prefs = preferences(context)
        val salt = prefs.getString(KEY_STORAGE_PIN_SALT, null)
        val hash = prefs.getString(KEY_STORAGE_PIN_HASH, null)
        return pinVerifierFromStoredValues(salt, hash)
    }

    internal fun setStoragePin(context: Context, verifier: PinCode.Verifier?) {
        val editor = preferences(context).edit()
        if (verifier == null) {
            editor.remove(KEY_STORAGE_PIN_SALT).remove(KEY_STORAGE_PIN_HASH)
        } else {
            editor.putString(KEY_STORAGE_PIN_SALT, verifier.saltHex)
                .putString(KEY_STORAGE_PIN_HASH, verifier.hashHex)
        }
        check(editor.commit()) { "Не удалось сохранить PIN хранилища." }
    }

    fun reset(context: Context) {
        preferences(context).edit().clear().commit()
    }

    private fun preferences(context: Context) =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)
}
