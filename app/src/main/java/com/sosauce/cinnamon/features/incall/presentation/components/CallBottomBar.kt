package com.sosauce.cinnamon.features.incall.presentation.components

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.IconButtonDefaults
import com.sosauce.cinnamon.core.ui.miuix.FilledIconButton
import android.telecom.CallAudioState
import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.ContextCompat
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.sosauce.cinnamon.core.ui.miuix.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import com.sosauce.cinnamon.R
import com.sosauce.cinnamon.core.utils.selfAlignHorizontally
import com.sosauce.cinnamon.features.incall.presentation.CallAction
import com.sosauce.cinnamon.features.incall.presentation.CallUiState
import com.sosauce.cinnamon.features.incall.presentation.CallingState
import com.sosauce.cinnamon.features.incall.presentation.DialerPaneContent
import com.sosauce.nekobites.animations.bouncySpec
import com.sosauce.cinnamon.core.ui.style.styleColors

@Composable
fun CallBottomBar(
    onCallAction: (CallAction) -> Unit,
    callUiState: CallingState
) {

    val interactionSources = List(5) { remember { MutableInteractionSource() } }
    var paneContent by remember { mutableStateOf(DialerPaneContent.NOTHING) }

    val isEnded = callUiState.callState == CallUiState.ENDED
    val isHolding = callUiState.isHolding
    val isMuted = callUiState.isMuted
    val isRecording = callUiState.isRecording

    val context = LocalContext.current
    // the microphone permission is only asked the first time recording is used
    val recordPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onCallAction(CallAction.ToggleRecording)
        } else {
            Toast.makeText(
                context,
                context.getString(R.string.call_recording_permission),
                Toast.LENGTH_SHORT
            ).show()
        }
    }
    val toggleRecording = {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (isRecording || hasPermission) {
            onCallAction(CallAction.ToggleRecording)
        } else {
            recordPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val actions = listOf(
        CallAction(
            onClick = { onCallAction(CallAction.ToggleMute(!isMuted)) },
            isActive = isMuted,
            icon = if (isMuted) R.drawable.mic_off else R.drawable.mic_off,
            label = if (isMuted) R.string.unmute else R.string.mute
        ),
        CallAction(
            onClick = {
                paneContent = if (paneContent == DialerPaneContent.AUDIO_SWITCHER) {
                    DialerPaneContent.NOTHING
                } else DialerPaneContent.AUDIO_SWITCHER
            },
            isActive = callUiState.currentAudioRoute.type != CallAudioState.ROUTE_EARPIECE || paneContent == DialerPaneContent.AUDIO_SWITCHER,
            icon = callUiState.currentAudioRoute.type.routeToIcon(),
            label = R.string.audio
        ),
        // With a second call, hold becomes swap (holds this call and resumes the other one)
        if (callUiState.otherCall != null) {
            CallAction(
                onClick = { onCallAction(CallAction.SwapCalls) },
                isActive = false,
                icon = R.drawable.swap_calls,
                label = R.string.swap
            )
        } else {
            CallAction(
                onClick = { onCallAction(CallAction.ToggleHold) },
                isActive = isHolding,
                icon = R.drawable.pause_filled,
                label = R.string.hold
            )
        },
        CallAction(
            onClick = {
                paneContent = if (paneContent != DialerPaneContent.DIALPAD) {
                    DialerPaneContent.DIALPAD
                } else {
                    DialerPaneContent.NOTHING
                }
            },
            isActive = paneContent == DialerPaneContent.DIALPAD,
            icon = R.drawable.dialpad,
            label = R.string.dialpad
        ),
        CallAction(
            onClick = toggleRecording,
            isActive = isRecording,
            icon = R.drawable.record_call,
            label = if (isRecording) R.string.call_recording else R.string.call_record,
            // a call can only be recorded once it's connected (stopping is always possible)
            enabled = isRecording || callUiState.callState == CallUiState.ONGOING
        )

    )




    Column(
        modifier = Modifier
            .navigationBarsPadding()
            .selfAlignHorizontally()
            .fillMaxWidth(0.95f)
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnimatedContent(
            targetState = paneContent,
            transitionSpec = {
                (slideInVertically(bouncySpec()) { it / 2 } + fadeIn() + scaleIn(
                    bouncySpec(),
                    initialScale = 0.96f
                )) togetherWith
                        (slideOutVertically(bouncySpec()) { it / 2 } + fadeOut() + scaleOut(
                            bouncySpec(),
                            targetScale = 0.96f
                        ))
            }
        ) { target ->
            when (target) {
                DialerPaneContent.NOTHING -> Unit
                DialerPaneContent.DIALPAD, DialerPaneContent.AUDIO_SWITCHER -> {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = styleColors().surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(Modifier.padding(12.dp)) {
                            when (target) {
                                DialerPaneContent.DIALPAD -> Dialpad(
                                    onSendTone = { onCallAction(CallAction.StartTone(it)) },
                                )

                                DialerPaneContent.AUDIO_SWITCHER -> AudioSwitcher(
                                    onCallAction = onCallAction,
                                    routes = callUiState.availableAudioRoutes,
                                    currentRoute = callUiState.currentAudioRoute
                                )
                            }
                        }
                    }
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = styleColors().surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(vertical = 18.dp, horizontal = 8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    actions.fastForEachIndexed { index, action ->
                        val miuixColors = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            FilledIconButton(
                                onClick = { action.onClick() },
                                enabled = !isEnded && action.enabled,
                                interactionSource = interactionSources[index],
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = if (action.isActive) miuixColors.primary else miuixColors.secondaryContainer,
                                    contentColor = if (action.isActive) miuixColors.onPrimary else miuixColors.onSurface,
                                    disabledContainerColor = miuixColors.disabledSecondary,
                                    disabledContentColor = miuixColors.disabledOnSecondary
                                ),
                                modifier = Modifier.size(60.dp)
                            ) {
                                Icon(
                                    painter = painterResource(action.icon),
                                    contentDescription = null,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(action.label),
                                style = MaterialTheme.typography.labelMedium,
                                color = miuixColors.onSurfaceVariantSummary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                FilledIconButton(
                    onClick = { onCallAction(CallAction.HangUp) },
                    enabled = !isEnded,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = styleColors().error,
                        contentColor = styleColors().onError,
                        disabledContainerColor = styleColors().surfaceContainerHighest,
                        disabledContentColor = styleColors().onSurfaceVariant
                    ),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 6.dp)
                        .size(72.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.hang_up_filled),
                        contentDescription = stringResource(if (isEnded) R.string.call_ended else R.string.hang_up),
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }
    }
}

private data class CallAction(
    val onClick: () -> Unit,
    val isActive: Boolean,
    @DrawableRes val icon: Int,
    @StringRes val label: Int,
    val enabled: Boolean = true
)
