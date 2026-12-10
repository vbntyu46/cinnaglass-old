package com.sosauce.cinnamon.core.ui

import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext


@Composable
fun rememberSeedColor(
    isDark: Boolean
): Color {
    return if (isDark) anyDarkColorScheme().primary else anyLightColorScheme().primary
}

@Composable
fun anyLightColorScheme(): ColorScheme {
    val context = LocalContext.current

    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicLightColorScheme(context)
    } else {
        lightColorScheme()
    }
}

@Composable
fun anyDarkColorScheme(): ColorScheme {
    val context = LocalContext.current

    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(context)
    } else {
        darkColorScheme()
    }
}

/**
 * Per-chat color applied to the whole theme (CinnamonTheme) while a conversation is on screen.
 *
 * It used to be a single global value set by the conversation screen and cleared by its
 * RetainedEffect's `onRetire`. Retiring happens late (after the exit transition, and not at all
 * while the entry is kept in the back stack), so the chat colors stayed on the main screens for
 * about a second after going back, and after some flows (chat -> contact / settings, a second
 * chat on top of the first, activity recreation) a stale or cleared value was left behind and
 * the colors stayed wrong until the app was restarted.
 *
 * Now the color is derived: screens [register] the color of their thread, and the navigation host
 * says which thread is on top ([activeThreadId], null on every other screen). Both are snapshot
 * state, so the theme follows the back stack immediately and can't get stuck.
 */
object ChatColor {
    private val threadColors = mutableStateMapOf<Long, Color>()

    /** Thread of the conversation screen currently on top, null on any other screen. */
    var activeThreadId by mutableStateOf<Long?>(null)

    val color: Color?
        get() = activeThreadId?.let { threadColors[it] }

    fun register(threadId: Long, color: Color?) {
        // called on every composition of the conversation: only write real changes
        if (threadColors[threadId] == color) return
        if (color == null) threadColors.remove(threadId) else threadColors[threadId] = color
    }
}