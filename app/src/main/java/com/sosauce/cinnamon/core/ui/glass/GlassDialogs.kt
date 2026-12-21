@file:OptIn(ExperimentalMaterial3Api::class)

package com.sosauce.cinnamon.core.ui.glass

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import com.sosauce.cinnamon.core.ui.style.isMaterial
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme


/**
 * Keeps the root backdrop recording on while a glass overlay is visible or animating out.
 * Returns a callback to call when the exit animation finished.
 */
@Composable
private fun rememberRootRecording(): () -> Unit {
    val rootState = LocalGlassRootState.current
    var active by remember { mutableStateOf(true) }
    DisposableEffect(rootState, active) {
        if (active) rootState?.let { it.activeOverlays += 1 }
        onDispose { if (active) rootState?.let { it.activeOverlays -= 1 } }
    }
    return remember { { active = false } }
}

/** Shows the overlay after the root recording had two frames to capture the screen. */
private suspend fun awaitRootRecorded() {
    withFrameNanos { }
    withFrameNanos { }
}

/**
 * Self-animating GlassDialog.
 *
 * Callers in Cinnamon show dialogs with `if (show) Dialog(...)`. GlassDialog must stay composed
 * during its exit animation, so this wrapper owns the visibility: it animates in on first
 * composition and, on dismissal, animates out first and only then runs the caller's action.
 *
 * @param content receives `dismissThen(action)`: hides the dialog, then runs `action`.
 */
@Composable
fun CinnamonGlassDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    summary: String? = null,
    content: @Composable (dismissThen: (() -> Unit) -> Unit) -> Unit
) {
    val latestOnDismiss by rememberUpdatedState(onDismissRequest)

    if (isMaterial() || !LocalGlassRootAvailable.current) {
        // Material 3 style (or outside GlassRoot): Material basic dialog, same content.
        Dialog(onDismissRequest = onDismissRequest) {
            Surface(
                modifier = modifier,
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    title?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    summary?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    content { action -> action() }
                }
            }
        }
        return
    }

    val stopRootRecording = rememberRootRecording()
    var show by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val dismissThen: (() -> Unit) -> Unit = remember {
        { action ->
            pendingAction = action
            show = false
        }
    }
    LaunchedEffect(Unit) {
        awaitRootRecorded()
        show = true
    }

    GlassDialog(
        show = show,
        onDismissRequest = { dismissThen { latestOnDismiss() } },
        backdrop = LocalOverlayBackdrop.current,
        modifier = modifier,
        title = title,
        summary = summary,
        // The library defaults to the page background (near-black in the dark theme); a brighter
        // surface keeps the dialog readable and distinct from the screen behind it.
        containerColor = MiuixTheme.colorScheme.surfaceContainer,
        onDismissFinished = {
            stopRootRecording()
            val action = pendingAction
            pendingAction = null
            action?.invoke()
        }
    ) {
        content(dismissThen)
    }
}
