@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.sosauce.cinnamon.core.ui.miuix

import androidx.compose.foundation.layout.heightIn
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import com.sosauce.cinnamon.core.ui.glass.GlassIcon
import com.sosauce.cinnamon.core.ui.glass.GlassPressableCard
import com.sosauce.cinnamon.core.ui.glass.liquid.LiquidIconButton
import com.sosauce.cinnamon.core.ui.glass.liquid.LocalLiquidBackdrop
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sosauce.cinnamon.core.ui.style.isMaterial
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator as MiuixCircularProgressIndicator
import top.yukonga.miuix.kmp.basic.FloatingActionButton as MiuixFloatingActionButton
import top.yukonga.miuix.kmp.theme.LocalContentColor as MiuixLocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog
import androidx.compose.material3.ButtonColors as M3ButtonColors
import androidx.compose.material3.IconButtonColors as M3IconButtonColors
import androidx.compose.material3.LocalContentColor as M3LocalContentColor
import top.yukonga.miuix.kmp.basic.Button as MiuixButton

/*
 * Miuix (HyperOS) implementations of the few Material building blocks the app uses everywhere.
 *
 * They keep the parameter names the screens already pass (shapes = ..., colors = ...), so the
 * screens only had to switch their imports, while the rendering is done by Miuix components and
 * Miuix color tokens (squircle 16dp buttons, grey secondary buttons, blue primary actions,
 * HyperOS dialogs sliding from the bottom, Miuix press indication...).
 */

/** Role of a button placed in a [AlertDialog] row, used to pick the HyperOS dialog button style. */
enum class DialogButtonRole { Confirm, Dismiss }

val LocalDialogButtonRole = compositionLocalOf<DialogButtonRole?> { null }

/** Provides the same content color to Material and Miuix content (Text, Icon…). */
@Composable
fun ProvideMiuixContentColor(color: Color, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        M3LocalContentColor provides color,
        MiuixLocalContentColor provides color,
        content = content
    )
}

private data class ResolvedButtonColors(
    val container: Color,
    val content: Color,
    val disabledContainer: Color,
    val disabledContent: Color
)

@Composable
private fun primaryButtonColors(): ResolvedButtonColors {
    val c = MiuixTheme.colorScheme
    return ResolvedButtonColors(c.primary, c.onPrimary, c.disabledPrimaryButton, c.disabledOnPrimaryButton)
}

@Composable
private fun secondaryButtonColors(): ResolvedButtonColors {
    val c = MiuixTheme.colorScheme
    return ResolvedButtonColors(
        c.secondaryVariant,
        c.onSecondaryVariant,
        c.disabledSecondaryVariant,
        c.disabledOnSecondaryVariant
    )
}

private fun M3ButtonColors.resolve() = ResolvedButtonColors(
    containerColor, contentColor, disabledContainerColor, disabledContentColor
)

private fun M3IconButtonColors.resolve() = ResolvedButtonColors(
    containerColor, contentColor, disabledContainerColor, disabledContentColor
)

@Composable
private fun MiuixStyledButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    shape: Shape?,
    colors: ResolvedButtonColors,
    contentPadding: PaddingValues?,
    interactionSource: MutableInteractionSource?,
    content: @Composable RowScope.() -> Unit
) {
    val contentColor = if (enabled) colors.content else colors.disabledContent
    val fillInDialog = if (LocalDialogButtonRole.current != null) Modifier.fillMaxWidth() else Modifier

    val styledContent: @Composable RowScope.() -> Unit = {
        ProvideMiuixContentColor(contentColor) {
            // centered: a label that wraps (long translations in half-width dialog buttons)
            // keeps its lines in the middle of the button
            ProvideTextStyle(MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center)) {
                content()
            }
        }
    }

    if (shape == null) {
        MiuixButton(
            onClick = onClick,
            modifier = modifier.then(fillInDialog),
            enabled = enabled,
            colors = MiuixButtonDefaults.buttonColors(
                color = colors.container,
                disabledColor = colors.disabledContainer,
                contentColor = colors.content,
                disabledContentColor = colors.disabledContent
            ),
            insideMargin = contentPadding ?: MiuixButtonDefaults.InsideMargin,
            interactionSource = interactionSource,
            content = styledContent
        )
    } else {
        Box(
            modifier = modifier
                .then(fillInDialog)
                .clip(shape)
                .background(if (enabled) colors.container else colors.disabledContainer)
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick
                )
                .defaultMinSize(
                    minWidth = MiuixButtonDefaults.MinWidth,
                    minHeight = MiuixButtonDefaults.MinHeight
                )
                .padding(contentPadding ?: MiuixButtonDefaults.InsideMargin),
            contentAlignment = Alignment.Center
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = styledContent
            )
        }
    }
}

/** Primary (blue) Miuix button. */
@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    shapes: ButtonShapes? = null,
    colors: M3ButtonColors? = null,
    contentPadding: PaddingValues? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    if (isMaterial()) {
        if (shape != null) {
            androidx.compose.material3.Button(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                shape = shape,
                colors = colors ?: ButtonDefaults.buttonColors(),
                contentPadding = contentPadding ?: ButtonDefaults.ContentPadding,
                interactionSource = interactionSource,
                content = content
            )
        } else {
            androidx.compose.material3.Button(
                onClick = onClick,
                shapes = shapes ?: ButtonDefaults.shapes(),
                modifier = modifier,
                enabled = enabled,
                colors = colors ?: ButtonDefaults.buttonColors(),
                contentPadding = contentPadding ?: ButtonDefaults.ContentPadding,
                interactionSource = interactionSource,
                content = content
            )
        }
        return
    }
    MiuixStyledButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        colors = colors?.resolve() ?: primaryButtonColors(),
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

/** Secondary (grey) Miuix button. */
@Composable
fun FilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    shapes: ButtonShapes? = null,
    colors: M3ButtonColors? = null,
    contentPadding: PaddingValues? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    if (isMaterial()) {
        if (shape != null) {
            androidx.compose.material3.FilledTonalButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                shape = shape,
                colors = colors ?: ButtonDefaults.filledTonalButtonColors(),
                contentPadding = contentPadding ?: ButtonDefaults.ContentPadding,
                interactionSource = interactionSource,
                content = content
            )
        } else {
            androidx.compose.material3.FilledTonalButton(
                onClick = onClick,
                shapes = shapes ?: ButtonDefaults.shapes(),
                modifier = modifier,
                enabled = enabled,
                colors = colors ?: ButtonDefaults.filledTonalButtonColors(),
                contentPadding = contentPadding ?: ButtonDefaults.ContentPadding,
                interactionSource = interactionSource,
                content = content
            )
        }
        return
    }
    MiuixStyledButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        colors = colors?.resolve() ?: secondaryButtonColors(),
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

/**
 * Text button. Inside an [AlertDialog] it becomes a full-width HyperOS dialog button
 * (blue for the confirm action, grey for the dismiss action), elsewhere a flat accent button.
 */
@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    shapes: ButtonShapes? = null,
    colors: M3ButtonColors? = null,
    contentPadding: PaddingValues? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    if (isMaterial()) {
        if (shape != null) {
            androidx.compose.material3.TextButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                shape = shape,
                colors = colors ?: ButtonDefaults.textButtonColors(),
                contentPadding = contentPadding ?: ButtonDefaults.TextButtonContentPadding,
                interactionSource = interactionSource,
                content = content
            )
        } else {
            androidx.compose.material3.TextButton(
                onClick = onClick,
                shapes = shapes ?: ButtonDefaults.shapes(),
                modifier = modifier,
                enabled = enabled,
                colors = colors ?: ButtonDefaults.textButtonColors(),
                contentPadding = contentPadding ?: ButtonDefaults.TextButtonContentPadding,
                interactionSource = interactionSource,
                content = content
            )
        }
        return
    }
    val c = MiuixTheme.colorScheme
    val resolved = colors?.resolve() ?: when (LocalDialogButtonRole.current) {
        DialogButtonRole.Confirm -> primaryButtonColors()
        DialogButtonRole.Dismiss -> secondaryButtonColors()
        null -> ResolvedButtonColors(
            Color.Transparent,
            c.primary,
            Color.Transparent,
            c.disabledOnSecondaryVariant
        )
    }
    MiuixStyledButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        colors = resolved,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
private fun MiuixIconButtonBox(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    shape: Shape,
    container: Color,
    contentColor: Color,
    interactionSource: MutableInteractionSource?,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 40.dp, minHeight = 40.dp)
            .clip(shape)
            .background(container)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        ProvideMiuixContentColor(contentColor, content)
    }
}

/** Transparent Miuix icon button (40dp, circular press feedback). */
@Composable
fun IconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    shapes: IconButtonShapes? = null,
    colors: M3IconButtonColors? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit
) {
    if (isMaterial()) {
        androidx.compose.material3.IconButton(
            onClick = onClick,
            shapes = shapes ?: IconButtonDefaults.shapes(),
            modifier = modifier,
            enabled = enabled,
            colors = colors ?: IconButtonDefaults.iconButtonColors(),
            interactionSource = interactionSource,
            content = content
        )
        return
    }
    val current = M3LocalContentColor.current
    val resolved = colors?.resolve()
    val contentColor = when {
        resolved == null -> if (enabled) current else current.copy(alpha = 0.38f)
        enabled -> resolved.content
        else -> resolved.disabledContent
    }
    MiuixIconButtonBox(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape ?: CircleShape,
        container = resolved?.let { if (enabled) it.container else it.disabledContainer } ?: Color.Transparent,
        contentColor = contentColor,
        interactionSource = interactionSource,
        content = content
    )
}

/** Filled (primary) Miuix icon button. */
@Composable
fun FilledIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    shapes: IconButtonShapes? = null,
    colors: M3IconButtonColors? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit
) {
    if (isMaterial()) {
        if (shape != null) {
            androidx.compose.material3.FilledIconButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                shape = shape,
                colors = colors ?: IconButtonDefaults.filledIconButtonColors(),
                interactionSource = interactionSource,
                content = content
            )
        } else {
            androidx.compose.material3.FilledIconButton(
                onClick = onClick,
                shapes = shapes ?: IconButtonDefaults.shapes(),
                modifier = modifier,
                enabled = enabled,
                colors = colors ?: IconButtonDefaults.filledIconButtonColors(),
                interactionSource = interactionSource,
                content = content
            )
        }
        return
    }
    val resolved = colors?.resolve() ?: primaryButtonColors()
    MiuixIconButtonBox(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape ?: CircleShape,
        container = if (enabled) resolved.container else resolved.disabledContainer,
        contentColor = if (enabled) resolved.content else resolved.disabledContent,
        interactionSource = interactionSource,
        content = content
    )
}

/** Grey Miuix icon button. */
@Composable
fun FilledTonalIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    shapes: IconButtonShapes? = null,
    colors: M3IconButtonColors? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit
) {
    if (isMaterial()) {
        if (shape != null) {
            androidx.compose.material3.FilledTonalIconButton(
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                shape = shape,
                colors = colors ?: IconButtonDefaults.filledTonalIconButtonColors(),
                interactionSource = interactionSource,
                content = content
            )
        } else {
            androidx.compose.material3.FilledTonalIconButton(
                onClick = onClick,
                shapes = shapes ?: IconButtonDefaults.shapes(),
                modifier = modifier,
                enabled = enabled,
                colors = colors ?: IconButtonDefaults.filledTonalIconButtonColors(),
                interactionSource = interactionSource,
                content = content
            )
        }
        return
    }
    val resolved = colors?.resolve() ?: secondaryButtonColors()
    MiuixIconButtonBox(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape ?: CircleShape,
        container = if (enabled) resolved.container else resolved.disabledContainer,
        contentColor = if (enabled) resolved.content else resolved.disabledContent,
        interactionSource = interactionSource,
        content = content
    )
}

/**
 * HyperOS dialog (Miuix [WindowDialog]): slides from the bottom on phones, centered on tablets,
 * centered title, summary and full-width side-by-side buttons.
 */
@Composable
fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null
) {
    if (isMaterial()) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = onDismissRequest,
            confirmButton = confirmButton,
            modifier = modifier,
            dismissButton = dismissButton,
            icon = icon,
            title = title,
            text = text
        )
        return
    }
    val colors = MiuixTheme.colorScheme
    WindowDialog(
        show = true,
        modifier = modifier,
        onDismissRequest = onDismissRequest
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (icon != null) {
                ProvideMiuixContentColor(colors.primary) {
                    Box(Modifier.padding(bottom = 12.dp)) { icon() }
                }
            }
            if (title != null) {
                ProvideMiuixContentColor(colors.onSurface) {
                    ProvideTextStyle(
                        MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                    ) {
                        Box(Modifier.padding(bottom = 12.dp)) { title() }
                    }
                }
            }
            if (text != null) {
                ProvideMiuixContentColor(colors.onSurfaceSecondary) {
                    ProvideTextStyle(
                        MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Center)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 520.dp),
                            contentAlignment = Alignment.Center
                        ) { text() }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (dismissButton != null) {
                    Box(Modifier.weight(1f)) {
                        CompositionLocalProvider(LocalDialogButtonRole provides DialogButtonRole.Dismiss) {
                            dismissButton()
                        }
                    }
                }
                Box(Modifier.weight(1f)) {
                    CompositionLocalProvider(LocalDialogButtonRole provides DialogButtonRole.Confirm) {
                        confirmButton()
                    }
                }
            }
        }
    }
}

/** Miuix floating action button (60dp circle with a soft shadow). */
@Composable
fun AnimatedFab(
    onClick: () -> Unit,
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    containerColor: Color = MiuixTheme.colorScheme.primary,
    enabled: Boolean = true,
    contentDescription: String? = null
) {
    val contentColor = when (containerColor) {
        MiuixTheme.colorScheme.primary -> MiuixTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.contentColorFor(containerColor)
            .takeIf { it != Color.Unspecified } ?: MiuixTheme.colorScheme.onSurface
    }
    if (isMaterial()) {
        FloatingActionButton(
            onClick = { if (enabled) onClick() },
            modifier = modifier,
            containerColor = if (enabled) containerColor else MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = contentColor
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = contentDescription,
                modifier = Modifier.size(24.dp)
            )
        }
        return
    }
    // Same glass as the back button on the contact editor: refracting when the page records a
    // backdrop, the plain translucent glass otherwise.
    if (LocalLiquidBackdrop.current != null) {
        LiquidIconButton(
            onClick = { if (enabled) onClick() },
            modifier = modifier,
            size = 56.dp,
            enabled = enabled
        ) {
            GlassIcon(
                icon = icon,
                contentDescription = contentDescription,
                tint = if (enabled) {
                    MiuixTheme.colorScheme.onBackground
                } else {
                    MiuixTheme.colorScheme.onSurfaceContainerVariant
                },
                modifier = Modifier.size(26.dp)
            )
        }
    } else {
        GlassPressableCard(
            onClick = { if (enabled) onClick() },
            enabled = enabled,
            modifier = modifier.size(56.dp),
            cornerRadius = 28.dp
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                GlassIcon(
                    icon = icon,
                    contentDescription = contentDescription,
                    tint = if (enabled) {
                        MiuixTheme.colorScheme.onBackground
                    } else {
                        MiuixTheme.colorScheme.onSurfaceContainerVariant
                    },
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

/** HyperOS styled loading container: a Miuix spinner while [isLoading]. */
@Composable
fun LoadingBox(
    isLoading: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    AnimatedContent(
        targetState = isLoading,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        modifier = modifier
    ) { loading ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (loading) {
                if (isMaterial()) LoadingIndicator() else MiuixCircularProgressIndicator()
            } else {
                content()
            }
        }
    }
}

/** HyperOS styled empty state. */
@Composable
fun NoXFound(
    @StringRes headlineText: Int,
    @StringRes bodyText: Int,
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier
) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(colors.secondaryContainer, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = colors.onSurfaceVariantSummary,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(headlineText),
            style = if (isMaterial()) MaterialTheme.typography.titleLargeEmphasized
            else MiuixTheme.textStyles.title4.copy(fontWeight = FontWeight.Medium),
            color = colors.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(bodyText),
            style = if (isMaterial()) MaterialTheme.typography.bodyMedium else MiuixTheme.textStyles.body2,
            color = colors.onSurfaceVariantSummary,
            textAlign = TextAlign.Center
        )
    }
}

/** Grouping shape for rows that live in the same HyperOS card. */
fun miuixGroupedShape(isFirst: Boolean, isLast: Boolean, radius: androidx.compose.ui.unit.Dp = 16.dp): Shape {
    val top = if (isFirst) radius else 0.dp
    val bottom = if (isLast) radius else 0.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

@Composable
fun rememberMiuixGroupedShape(isFirst: Boolean, isLast: Boolean): Shape =
    remember(isFirst, isLast) { miuixGroupedShape(isFirst, isLast) }
