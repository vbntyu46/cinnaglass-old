@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.sosauce.cinnamon.core.ui.glass

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FabPosition
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.kyant.backdrop.backdrops.layerBackdrop as liquidLayerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop as rememberLiquidLayerBackdrop
import com.sosauce.cinnamon.core.ui.glass.liquid.LocalLiquidBackdrop
import com.sosauce.cinnamon.core.ui.glass.liquid.isLiquidGlassSupported
import com.sosauce.cinnamon.core.ui.style.isMaterial

/**
 * Drop-in replacement of Material3 `Scaffold` (same parameters).
 *
 * - The page content is recorded into a backdrop (opaque background included),
 * - bars / FAB are drawn OUTSIDE of the recording, so every glass component refracts and blurs
 *   the real page content without self-sampling,
 * - menus registered with [GlassOverlay] are drawn on top of the whole page.
 *
 * Existing screens can switch with a single import:
 * `import com.sosauce.cinnamon.core.ui.glass.GlassScaffold as Scaffold`
 */
@Composable
fun GlassScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = NoBar,
    bottomBar: @Composable () -> Unit = NoBar,
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    containerColor: Color = MaterialTheme.colorScheme.background,
    contentColor: Color = contentColorFor(containerColor),
    contentWindowInsets: WindowInsets = ScaffoldDefaults.contentWindowInsets,
    sharedTransitionScope: SharedTransitionScope? = null,
    content: @Composable (PaddingValues) -> Unit
) {
    // One recording per page (Kyant backdrop): every liquid bar/button refracts it.
    // Below Android 13 there is no RuntimeShader -> no recording, opaque fallbacks.
    // Material 3 style: no recording at all, bars are opaque Material surfaces.
    val liquidBackdrop =
        if (!isMaterial() && isLiquidGlassSupported()) rememberLiquidLayerBackdrop() else null
    // During navigation, shared elements (contact rows, avatars…) are drawn in the
    // SharedTransitionLayout overlay, i.e. above everything that is not in it — including the glass
    // bars. Put the bars in that overlay too, one level higher, so list items fly UNDER them.
    val barsModifier = if (sharedTransitionScope != null) {
        glassBarsAboveSharedElements(sharedTransitionScope)
    } else Modifier
    val overlayHost = remember { GlassOverlayHostState() }

    CompositionLocalProvider(
        LocalLiquidBackdrop provides liquidBackdrop,
        LocalGlassOverlayHost provides overlayHost
    ) {
        Box(modifier = modifier.fillMaxSize()) {
            androidx.compose.material3.Scaffold(
                // A slot the screen didn't fill must stay EMPTY. Wrapping the default `{}` in a Box
                // still gave Scaffold a (0 px high) top bar, and Scaffold then used that bar's
                // height instead of the status bar inset: every screen without a top bar got
                // `paddingValues.top == 0` and its first row was drawn under the status bar
                // (dialer favorites, voicemail, archive, new conversation, forwarding, contact
                // editor, setup, call screen…). Same for the navigation bar at the bottom.
                topBar = if (topBar === NoBar) NoBar else {
                    { Box(Modifier.fillMaxWidth().then(barsModifier)) { topBar() } }
                },
                bottomBar = if (bottomBar === NoBar) NoBar else {
                    { Box(Modifier.fillMaxWidth().then(barsModifier)) { bottomBar() } }
                },
                snackbarHost = snackbarHost,
                floatingActionButton = { Box(barsModifier) { floatingActionButton() } },
                floatingActionButtonPosition = floatingActionButtonPosition,
                containerColor = containerColor,
                contentColor = contentColor,
                contentWindowInsets = contentWindowInsets
            ) { paddingValues ->
                // Only the page content is recorded. The opaque background must be part of the
                // recording, otherwise the blur bleeds transparent pixels.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (liquidBackdrop != null) Modifier.liquidLayerBackdrop(liquidBackdrop)
                            else Modifier
                        )
                        .background(containerColor)
                ) {
                    content(paddingValues)
                }
            }
            GlassOverlayLayer(overlayHost)
        }
    }
}

/** Default of the bar slots: lets [GlassScaffold] tell "no bar" from a bar the screen provided. */
private val NoBar: @Composable () -> Unit = {}

@Composable
private fun glassBarsAboveSharedElements(scope: SharedTransitionScope): Modifier {
    val navScope = LocalNavAnimatedContentScope.current
    return with(scope) {
        with(navScope) {
            Modifier
                .renderInSharedTransitionScopeOverlay(zIndexInOverlay = 1f)
                // in the overlay the page's own fade doesn't apply: fade the bars ourselves
                .animateEnterExit(enter = fadeIn(), exit = fadeOut())
        }
    }
}
