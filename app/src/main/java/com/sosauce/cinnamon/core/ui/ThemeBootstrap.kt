package com.sosauce.cinnamon.core.ui

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Build
import androidx.core.view.WindowCompat
import com.sosauce.cinnamon.R
import com.sosauce.cinnamon.core.datastore.PreferencesKeys
import com.sosauce.cinnamon.core.datastore.dataStore
import com.sosauce.cinnamon.core.utils.CutePaletteStyle
import com.sosauce.cinnamon.core.utils.CuteTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * Theme preferences as stored, read synchronously.
 *
 * `rememberPreference` starts from its default value and only gets the stored one after DataStore
 * has emitted, a few frames later. For the theme that meant: the first frames of every Activity
 * were composed with the SYSTEM theme and the default palette, then everything switched to the
 * user's theme. With a dark/AMOLED theme on a light system (or the other way round) that was the
 * ~0.5 s white flash when opening the app and when the call screen showed up.
 */
data class StoredThemePrefs(
    val theme: String = CuteTheme.SYSTEM,
    val paletteStyle: String = CutePaletteStyle.TONAL_SPOT,
    val useSystemFont: Boolean = false
)

fun Context.readThemePrefsBlocking(): StoredThemePrefs = runCatching {
    runBlocking {
        val prefs = dataStore.data.first()
        StoredThemePrefs(
            theme = prefs[PreferencesKeys.THEME] ?: CuteTheme.SYSTEM,
            paletteStyle = prefs[PreferencesKeys.PALETTE_STYLE] ?: CutePaletteStyle.TONAL_SPOT,
            useSystemFont = prefs[PreferencesKeys.USE_SYSTEM_FONT] ?: false
        )
    }
}.getOrDefault(StoredThemePrefs())

fun Context.isStoredThemeDark(theme: String): Boolean = when (theme) {
    CuteTheme.DARK, CuteTheme.AMOLED -> true
    CuteTheme.LIGHT -> false
    else -> (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
}

/**
 * Call in `onCreate`, after `enableEdgeToEdge()` and before `setContent`.
 *
 * - paints the window in the stored theme's background, so nothing light shows before the
 *   first Compose frame (the window background follows the *system* night mode otherwise);
 * - sets the system bar icon colors for that theme right away;
 * - Android 13+: makes the next launch's splash screen use the stored theme too.
 */
fun Activity.applyStoredThemeToWindow(prefs: StoredThemePrefs = readThemePrefsBlocking()) {
    val isDark = isStoredThemeDark(prefs.theme)

    window.setBackgroundDrawable(
        ColorDrawable(if (isDark) WINDOW_BACKGROUND_DARK else WINDOW_BACKGROUND_LIGHT)
    )
    WindowCompat.getInsetsController(window, window.decorView).apply {
        isAppearanceLightStatusBars = !isDark
        isAppearanceLightNavigationBars = !isDark
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        runCatching {
            splashScreen.setSplashScreenTheme(
                when (prefs.theme) {
                    CuteTheme.DARK, CuteTheme.AMOLED -> R.style.Theme_CuteSplash_Dark
                    CuteTheme.LIGHT -> R.style.Theme_CuteSplash_Light
                    else -> R.style.Theme_CuteSplash
                }
            )
        }
    }
}

// same values as @color/backgroundDark (values / values-night)
private const val WINDOW_BACKGROUND_LIGHT = 0xFFF7F7F7.toInt()
private const val WINDOW_BACKGROUND_DARK = 0xFF000000.toInt()
