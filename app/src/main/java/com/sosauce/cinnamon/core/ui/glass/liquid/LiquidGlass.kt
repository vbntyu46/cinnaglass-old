/*
 * Liquid Glass primitives for Cinnamon, built on Kyant0/AndroidLiquidGlass ("backdrop").
 * LiquidButton is adapted from ZeroUI (https://github.com/Xocio/ZeroUI), Copyright 2026 Xocio,
 * Apache License 2.0.
 */
@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.sosauce.cinnamon.core.ui.glass.liquid

import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import com.sosauce.cinnamon.core.ui.style.isMaterial
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Kyant backdrop of the current page, recorded by GlassScaffold.
 * Null below Android 13 (no RuntimeShader): liquid components draw an opaque fallback.
 */
val LocalLiquidBackdrop = compositionLocalOf<LayerBackdrop?> { null }

/** Alpha of the icon / label of a disabled liquid button (the glass itself stays opaque). */
private const val DisabledContentAlpha = 0.38f

/** True on Android 13 and above. */
@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.TIRAMISU)
fun isLiquidGlassSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

/** Translucent body color drawn on liquid surfaces (same recipe as ZeroUI). */
@Composable
fun liquidSurfaceTint(): Color = MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.4f)

/**
 * Refracting liquid glass surface over [backdrop].
 * Without a backdrop it clips to [shape] and fills it with [fallbackColor].
 */
fun Modifier.liquidGlass(
    backdrop: Backdrop?,
    shape: () -> Shape,
    fallbackColor: Color,
    tint: Color = Color.Unspecified,
    blurRadius: Dp = 8.dp,
    refractionHeight: Dp = 16.dp,
    refractionAmount: Dp = 24.dp,
    highlight: Boolean = true,
    shadow: Boolean = true,
): Modifier {
    if (backdrop == null) {
        return this
            .clip(shape())
            .background(fallbackColor)
    }
    return drawBackdrop(
        backdrop = backdrop,
        shape = shape,
        effects = {
            vibrancy()
            blur(blurRadius.toPx())
            lens(refractionHeight.toPx(), refractionAmount.toPx())
        },
        highlight = if (highlight) {
            { Highlight.Default }
        } else null,
        shadow = if (shadow) {
            { Shadow.Default }
        } else null,
        onDrawSurface = if (tint.isSpecified) {
            { drawRect(tint) }
        } else null
    )
}

/**
 * Capsule liquid glass container (search bar, toolbars, selection bar…).
 */
@Composable
fun LiquidCapsule(
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalLiquidBackdrop.current,
    tint: Color = liquidSurfaceTint(),
    contentPadding: PaddingValues = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
    content: @Composable RowScope.() -> Unit
) {
    if (isMaterial()) {
        // Material 3: tonal capsule surface
        Surface(
            modifier = modifier,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 1.dp
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
        return
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .liquidGlass(
                backdrop = backdrop,
                shape = { Capsule() },
                fallbackColor = MiuixTheme.colorScheme.surfaceContainer,
                tint = tint
            )
            // the capsule floats over the page it refracts: keep its own background from
            // forwarding taps to the rows recorded behind it
            .blockStrayTouches()
            .padding(contentPadding),
        content = content
    )
}

/**
 * Interactive liquid glass button: refracts, follows the finger, squishes when pressed.
 *
 * @param tint colors the glass (e.g. primary for a FAB / call button).
 */
@Composable
fun LiquidButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalLiquidBackdrop.current,
    enabled: Boolean = true,
    tint: Color = Color.Unspecified,
    surfaceColor: Color = Color.Unspecified,
    minHeight: Dp = 48.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp),
    content: @Composable RowScope.() -> Unit
) {
    if (isMaterial()) {
        val container = if (tint.isSpecified) tint else MaterialTheme.colorScheme.surfaceContainerHigh
        Surface(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier
                .alpha(if (enabled) 1f else 0.5f)
                .defaultMinSize(minHeight = minHeight),
            shape = CircleShape,
            color = container,
            contentColor = MaterialTheme.colorScheme.contentColorFor(container)
        ) {
            Row(
                modifier = Modifier.padding(contentPadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                content = content
            )
        }
        return
    }
    if (backdrop == null) {
        val fallback = when {
            tint.isSpecified -> tint
            surfaceColor.isSpecified -> surfaceColor
            else -> MiuixTheme.colorScheme.surfaceContainer
        }
        Row(
            modifier = modifier
                .alpha(if (enabled) 1f else 0.5f)
                .clip(Capsule())
                .background(fallback)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .defaultMinSize(minHeight = minHeight)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
        return
    }

    val animationScope = rememberCoroutineScope()
    val interactiveHighlight = remember(animationScope) { InteractiveHighlight(animationScope, shape = Capsule()) }
    // a button that stops being tappable (empty dial field) must not keep the finger light on it
    LaunchedEffect(enabled) {
        if (!enabled) interactiveHighlight.cancelHighlight()
    }

    Row(
        modifier
            .drawBackdrop(
                backdrop = backdrop,
                shape = { Capsule() },
                effects = {
                    vibrancy()
                    blur(2.dp.toPx())
                    lens(12.dp.toPx(), 24.dp.toPx())
                },
                layerBlock = {
                    val width = size.width
                    val height = size.height
                    val progress = interactiveHighlight.pressProgress
                    val scale = lerp(1f, 1f + 4.dp.toPx() / height, progress)
                    // the glass follows the finger, but only within its own bounds: an uncapped
                    // offset let a small round button (backspace) drift out of the panel it sits in
                    val follow = (size.minDimension * 0.12f).coerceAtLeast(1f)
                    val initialDerivative = 0.05f
                    val offset = interactiveHighlight.offset
                    translationX = follow * tanh(initialDerivative * offset.x / follow)
                    translationY = follow * tanh(initialDerivative * offset.y / follow)
                    val maxDragScale = 4.dp.toPx() / height
                    val offsetAngle = atan2(offset.y, offset.x)
                    val pullX = abs(cos(offsetAngle) * offset.x / size.maxDimension).coerceAtMost(1f)
                    val pullY = abs(sin(offsetAngle) * offset.y / size.maxDimension).coerceAtMost(1f)
                    scaleX = scale + maxDragScale * pullX * (width / height).coerceAtMost(1f)
                    scaleY = scale + maxDragScale * pullY * (height / width).coerceAtMost(1f)
                },
                onDrawSurface = {
                    if (tint.isSpecified) {
                        drawRect(tint, blendMode = BlendMode.Hue)
                        drawRect(tint.copy(alpha = 0.75f))
                    }
                    if (surfaceColor.isSpecified) {
                        drawRect(surfaceColor)
                    }
                }
            )
            .clickable(
                enabled = enabled,
                interactionSource = null,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .then(interactiveHighlight.modifier)
            .then(if (enabled) interactiveHighlight.gestureModifier else Modifier)
            // Disabled = dimmed content, never a dimmed glass. An alpha below 1 on the whole
            // button rendered it through an offscreen layer clipped to its bounding box: the
            // shadow and the rim light of the round glass were cut along that box, which drew a
            // see-through square around the dialpad backspace (disabled while the field is
            // empty) and made the glass itself fade almost completely over the dialpad panel.
            // This layer comes after drawBackdrop, so it only covers the icon / label.
            .graphicsLayer { alpha = if (enabled) 1f else DisabledContentAlpha }
            .defaultMinSize(minHeight = minHeight)
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/**
 * Round liquid glass icon button (top bar actions, back, backspace, FAB…).
 */
@Composable
fun LiquidIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    backdrop: Backdrop? = LocalLiquidBackdrop.current,
    enabled: Boolean = true,
    tint: Color = Color.Unspecified,
    surfaceColor: Color = liquidSurfaceTint(),
    content: @Composable BoxScope.() -> Unit
) {
    if (isMaterial()) {
        // Material 3 Expressive icon buttons (shape morphing on press)
        val boxContent: @Composable () -> Unit = {
            Box(contentAlignment = Alignment.Center, content = content)
        }
        if (tint.isSpecified) {
            FilledIconButton(
                onClick = onClick,
                shapes = IconButtonDefaults.shapes(),
                modifier = modifier.size(size),
                enabled = enabled,
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = tint),
                content = boxContent
            )
        } else {
            IconButton(
                onClick = onClick,
                shapes = IconButtonDefaults.shapes(),
                modifier = modifier.size(size),
                enabled = enabled,
                content = boxContent
            )
        }
        return
    }
    LiquidButton(
        onClick = onClick,
        modifier = modifier.size(size),
        backdrop = backdrop,
        enabled = enabled,
        tint = tint,
        surfaceColor = if (tint.isSpecified) Color.Unspecified else surfaceColor,
        minHeight = size,
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(contentAlignment = Alignment.Center, content = content)
    }
}
