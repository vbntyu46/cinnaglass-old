@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.sosauce.cinnamon.core.ui.components.buttons

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sosauce.cinnamon.R
import com.sosauce.cinnamon.core.ui.glass.GlassIcon
import com.sosauce.cinnamon.core.ui.glass.GlassPressableCard
import com.sosauce.cinnamon.core.ui.glass.liquid.LiquidIconButton
import com.sosauce.cinnamon.core.ui.glass.liquid.LocalLiquidBackdrop
import com.sosauce.cinnamon.core.utils.selfAlignHorizontally
import com.sosauce.cinnamon.core.ui.miuix.AnimatedFab
import com.sosauce.cinnamon.core.ui.style.isMaterial
import com.sosauce.cinnamon.core.ui.style.styleColors

/** Size of the floating back button, also used by pages to keep their last row above it. */
val CuteNavigationButtonSize: Dp = 56.dp

@Composable
fun CuteNavigationButton(
    modifier: Modifier = Modifier,
    onNavigateUp: () -> Unit
) {

    CuteNavigationButtonSurface(
        modifier = modifier
            .selfAlignHorizontally(Alignment.Start)
            .navigationBarsPadding()
            .padding(start = 15.dp),
        onNavigateUp = onNavigateUp
    )
}

/**
 * A [CuteNavigationButton] without any modifier pre-applied.
 *
 * ZeroUI: round liquid glass button (refracts the page it floats on, like the other glass bars).
 * Material 3: tonal FAB, as before.
 */
@Composable
fun CuteNavigationButtonSurface(
    modifier: Modifier = Modifier,
    onNavigateUp: () -> Unit
) {
    val description = stringResource(R.string.back)

    if (isMaterial()) {
        AnimatedFab(
            modifier = modifier,
            onClick = onNavigateUp,
            icon = R.drawable.back,
            containerColor = styleColors().surfaceContainerHigh,
            contentDescription = description
        )
        return
    }

    // With a page recording the round button refracts it; on flat screens (PIN dialogs) it uses
    // the translucent glass fill so it still reads as glass instead of an opaque chip.
    if (LocalLiquidBackdrop.current != null) {
        LiquidIconButton(
            onClick = onNavigateUp,
            modifier = modifier,
            size = CuteNavigationButtonSize
        ) {
            GlassIcon(
                icon = R.drawable.back,
                contentDescription = description,
                modifier = Modifier.size(26.dp)
            )
        }
    } else {
        GlassPressableCard(
            onClick = onNavigateUp,
            modifier = modifier.size(CuteNavigationButtonSize),
            cornerRadius = CuteNavigationButtonSize / 2
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                GlassIcon(
                    icon = R.drawable.back,
                    contentDescription = description,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}
