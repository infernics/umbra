package infernics.umbra

import org.junit.Assert.assertEquals
import org.junit.Test

class AppThemeModeTest {
    @Test
    fun allThemeModesHaveStableStorageValues() {
        assertEquals("system", AppThemeMode.SYSTEM.storageValue)
        assertEquals("light", AppThemeMode.LIGHT.storageValue)
        assertEquals("dark", AppThemeMode.DARK.storageValue)
    }

    @Test
    fun storedThemeModeCanBeReadBack() {
        AppThemeMode.values().forEach { mode ->
            assertEquals(mode, AppThemeMode.fromStorageValue(mode.storageValue))
        }
    }

    @Test
    fun systemModeFollowsDeviceTheme() {
        assertEquals(true, resolveDarkTheme(AppThemeMode.SYSTEM, systemIsDark = true))
        assertEquals(false, resolveDarkTheme(AppThemeMode.SYSTEM, systemIsDark = false))
    }

    @Test
    fun manualModesOverrideDeviceTheme() {
        assertEquals(true, resolveDarkTheme(AppThemeMode.DARK, systemIsDark = false))
        assertEquals(false, resolveDarkTheme(AppThemeMode.LIGHT, systemIsDark = true))
    }

    @Test
    fun unknownThemeModeIsNotAccepted() {
        assertEquals(null, AppThemeMode.fromStorageValue("sepia"))
        assertEquals(null, AppThemeMode.fromStorageValue(null))
    }
}
