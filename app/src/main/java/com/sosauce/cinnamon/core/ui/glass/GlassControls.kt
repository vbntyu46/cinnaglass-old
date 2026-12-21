@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.sosauce.cinnamon.core.ui.glass

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults as M3TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.res.painterResource
import com.sosauce.cinnamon.core.ui.style.MainTopBarScrollBehavior
import com.sosauce.cinnamon.core.ui.style.isMaterial
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sosauce.cinnamon.R
import com.sosauce.cinnamon.app.navigation.Screen
import com.sosauce.cinnamon.core.ui.miuix.MiuixDropdownPopup
import com.sosauce.cinnamon.core.ui.miuix.MiuixMenuItem
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassCardDefaults
import androidx.compose.foundation.layout.height
import com.kyant.shapes.Capsule
import com.sosauce.cinnamon.core.ui.glass.liquid.LiquidCapsule
import com.sosauce.cinnamon.core.ui.glass.liquid.LiquidIconButton
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.glass.GlassPopup
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.glassPress
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------------------------
// Menus
// ---------------------------------------------------------------------------------------------

/**
 * Row of a glass menu (rendered as GlassPopupItem).
 */
data class GlassMenuItem(
    val text: String,
    val onClick: () -> Unit,
    @DrawableRes val icon: Int? = null,
    val summary: String? = null,
    val selected: Boolean = false,
    val enabled: Boolean = true,
    val dismissOnClick: Boolean = true
)

/**
 * GlassIconButton that opens an anchored GlassPopup. Works inside GlassTopAppBar actions,
 * toolbars and navigation bars; the popup itself is drawn by the page overlay host.
 */
@Composable
fun GlassMenuButton(
    @DrawableRes icon: Int,
    contentDescription: String?,
    items: List<GlassMenuItem>,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 44.dp
) {
    var expanded by remember { mutableStateOf(false) }
    var anchorBounds by remember { mutableStateOf(Rect.Zero) }

    if (isMaterial()) {
        MaterialMenuButton(
            icon = icon,
            contentDescription = contentDescription,
            items = items,
            expanded = expanded,
            onExpandedChange = { expanded = it },
            modifier = modifier
        )
        return
    }

    LiquidIconButton(
        onClick = { expanded = !expanded },
        size = size,
        modifier = modifier.onGloballyPositioned { anchorBounds = it.boundsInWindow() }
    ) {
        GlassIcon(icon = icon, contentDescription = contentDescription)
    }

    GlassOverlay {
        GlassPopup(
            show = expanded,
            onDismissRequest = { expanded = false },
            anchorBounds = anchorBounds,
            // the popup lives above the page recording: opaque miuix surface (no self-sampling)
            backdrop = null
        ) {
            items.forEachIndexed { index, item ->
                GlassPopupRow(
                    text = item.text,
                    icon = item.icon?.let { ImageVector.vectorResource(it) },
                    summary = item.summary,
                    selected = item.selected,
                    enabled = item.enabled,
                    shape = popupItemShape(index, items.size),
                    onClick = {
                        item.onClick()
                        if (item.dismissOnClick) expanded = false
                    }
                )
            }
        }
    }
}

/**
 * Rounded press highlight of a popup row. The rows closest to the popup edges get the outer
 * corner radius of the popup itself, the ones in the middle stay tighter: that is the MIUI menu
 * look, where the highlight melts into the panel's rounding at its ends.
 */
private fun popupItemShape(index: Int, count: Int): Shape {
    val outer = 20.dp
    val inner = 12.dp
    val first = index == 0
    val last = index == count - 1
    return RoundedCornerShape(
        topStart = if (first) outer else inner,
        topEnd = if (first) outer else inner,
        bottomStart = if (last) outer else inner,
        bottomEnd = if (last) outer else inner
    )
}

/** Menu row of a [GlassPopup] with the same sinking press as the SIM picker rows. */
@Composable
private fun GlassPopupRow(
    text: String,
    onClick: () -> Unit,
    shape: Shape,
    icon: ImageVector? = null,
    summary: String? = null,
    selected: Boolean = false,
    enabled: Boolean = true
) {
    val colors = MiuixTheme.colorScheme
    val contentColor = when {
        !enabled -> colors.onSurfaceContainerVariant.copy(alpha = 0.4f)
        selected -> colors.primary
        else -> colors.onSurfaceContainer
    }
    GlassPressableCard(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 1.dp),
        shape = shape
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier
                        .padding(end = 12.dp)
                        .size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = text,
                    color = contentColor,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (summary != null) {
                    Text(
                        text = summary,
                        color = colors.onSurfaceContainerVariant,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (selected) {
                Icon(
                    painter = painterResource(R.drawable.check),
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier
                        .padding(start = 12.dp)
                        .size(18.dp)
                )
            }
        }
    }
}

/** Material 3 icon button + DropdownMenu, same items as the glass popup. */
@Composable
private fun MaterialMenuButton(
    @DrawableRes icon: Int,
    contentDescription: String?,
    items: List<GlassMenuItem>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        IconButton(
            onClick = { onExpandedChange(!expanded) },
            shapes = IconButtonDefaults.shapes()
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = contentDescription
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) }
        ) {
            items.forEach { item ->
                MaterialMenuRow(
                    item = item,
                    onClick = {
                        item.onClick()
                        if (item.dismissOnClick) onExpandedChange(false)
                    }
                )
            }
        }
    }
}

@Composable
private fun MaterialMenuRow(
    item: GlassMenuItem,
    onClick: () -> Unit
) {
    val color = if (item.selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    val leading: (@Composable () -> Unit)? = if (item.icon != null) {
        { Icon(painter = painterResource(item.icon), contentDescription = null, tint = color) }
    } else null
    val trailing: (@Composable () -> Unit)? = when {
        item.selected -> {
            { Icon(painter = painterResource(R.drawable.check), contentDescription = null, tint = color) }
        }

        item.summary != null -> {
            { Text(text = item.summary, style = MaterialTheme.typography.labelMedium) }
        }

        else -> null
    }
    DropdownMenuItem(
        text = { Text(text = item.text, color = color) },
        onClick = onClick,
        enabled = item.enabled,
        leadingIcon = leading,
        trailingIcon = trailing
    )
}

/**
 * Sort direction + extra filter options in one glass menu.
 */
@Composable
fun GlassSortingMenu(
    isSortedAscending: Boolean,
    onChangeSorting: (Boolean) -> Unit,
    options: List<GlassMenuItem> = emptyList(),
    modifier: Modifier = Modifier
) {
    val items = buildList {
        add(
            GlassMenuItem(
                text = stringResource(R.string.sort_ascending),
                icon = R.drawable.up,
                selected = isSortedAscending,
                onClick = { onChangeSorting(true) }
            )
        )
        add(
            GlassMenuItem(
                text = stringResource(R.string.sort_descending),
                icon = R.drawable.down,
                selected = !isSortedAscending,
                onClick = { onChangeSorting(false) }
            )
        )
        addAll(options)
    }
    var expanded by remember { mutableStateOf(false) }
    // The menu hangs from the button itself (WindowListPopup), instead of the glass popup that
    // morphed out of the anchor's top-right corner with a jagged, blur-heavy animation.
    Box(modifier = modifier) {
        LiquidIconButton(onClick = { expanded = !expanded }) {
            GlassIcon(
                icon = if (isSortedAscending) R.drawable.up else R.drawable.down,
                contentDescription = stringResource(R.string.sort)
            )
        }
        MiuixDropdownPopup(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            items.forEachIndexed { index, item ->
                MiuixMenuItem(
                    text = item.text,
                    icon = item.icon,
                    summary = item.summary,
                    selected = item.selected,
                    enabled = item.enabled,
                    isFirst = index == 0,
                    isLast = index == items.lastIndex,
                    onClick = {
                        item.onClick()
                        if (item.dismissOnClick) expanded = false
                    }
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Top bar
// ---------------------------------------------------------------------------------------------

/**
 * Collapsing glass title bar of the main tabs (Messages / Contacts / Calls).
 * Bind `scrollBehavior.nestedScrollConnection` on the page list.
 */
@Composable
fun MainGlassTopBar(
    title: String,
    isContentScrolled: Boolean,
    scrollBehavior: MainTopBarScrollBehavior,
    onNavigate: (Screen) -> Unit,
    actions: @Composable RowScope.() -> Unit = {}
) {
    if (isMaterial()) {
        // Material 3: large collapsing top app bar
        LargeTopAppBar(
            title = { Text(text = title) },
            actions = {
                actions()
                IconButton(
                    onClick = { onNavigate(Screen.Settings) },
                    shapes = IconButtonDefaults.shapes()
                ) {
                    Icon(
                        painter = painterResource(R.drawable.settings_filled),
                        contentDescription = stringResource(R.string.settings)
                    )
                }
            },
            scrollBehavior = scrollBehavior.material,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
            )
        )
        return
    }
    GlassTopAppBar(
        title = title,
        isContentScrolled = isContentScrolled,
        // buttons are liquid glass (Kyant); the bar itself keeps its gradient band
        backdrop = null,
        scrollBehavior = requireNotNull(scrollBehavior.miuix),
        // the title blur transition re-renders the title every scroll frame
        titleBlurRadius = 0.dp,
        actions = {
            actions()
            Spacer(Modifier.width(8.dp))
            LiquidIconButton(onClick = { onNavigate(Screen.Settings) }) {
                GlassIcon(
                    icon = R.drawable.settings_filled,
                    contentDescription = stringResource(R.string.settings)
                )
            }
        }
    )
}

// ---------------------------------------------------------------------------------------------
// Search
// ---------------------------------------------------------------------------------------------

/**
 * Floating glass capsule with a glass text field, bound to the ViewModel's TextFieldState.
 */
@Composable
fun GlassSearchCapsule(
    textFieldState: TextFieldState,
    modifier: Modifier = Modifier,
    placeholder: String = stringResource(R.string.search_here),
    @DrawableRes leadingIcon: Int = R.drawable.search,
    outsidePadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    if (isMaterial()) {
        MaterialSearchCapsule(
            textFieldState = textFieldState,
            modifier = modifier,
            placeholder = placeholder,
            leadingIcon = leadingIcon,
            outsidePadding = outsidePadding,
            trailing = trailing
        )
        return
    }
    LiquidCapsule(
        modifier = modifier
            .fillMaxWidth()
            .padding(outsidePadding)
            .height(54.dp),
        contentPadding = PaddingValues(start = 6.dp, end = 5.dp)
    ) {
        GlassTextField(
            state = textFieldState,
            modifier = Modifier.weight(1f),
            label = placeholder,
            useLabelAsPlaceholder = true,
            cornerRadius = 50.dp,
            lineLimits = TextFieldLineLimits.SingleLine,
            // the liquid capsule is the container: transparent field, no focus outline
            // (the capsule already frames the field, miuix would draw a second border on it)
            colors = TextFieldDefaults.textFieldColors(
                backgroundColor = Color.Transparent,
                labelColor = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                borderColor = Color.Transparent
            ),
            // borderColor is transparent, so keep the caret visible explicitly
            cursorBrush = SolidColor(MiuixTheme.colorScheme.primary),
            leadingIcon = {
                GlassIcon(
                    icon = leadingIcon,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    modifier = Modifier.padding(start = 10.dp, end = 4.dp)
                )
            },
            trailingIcon = {
                AnimatedVisibility(
                    visible = textFieldState.text.isNotEmpty(),
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut()
                ) {
                    GlassIcon(
                        icon = R.drawable.cancel_filled,
                        contentDescription = stringResource(R.string.clear_search),
                        tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .clip(Capsule())
                            .clickable { textFieldState.clearText() }
                            .padding(4.dp)
                    )
                }
            }
        )
        trailing?.invoke(this)
    }
}

/** Material 3 search bar look: tonal full-rounded field, same TextFieldState binding. */
@Composable
private fun MaterialSearchCapsule(
    textFieldState: TextFieldState,
    modifier: Modifier,
    placeholder: String,
    @DrawableRes leadingIcon: Int,
    outsidePadding: PaddingValues,
    trailing: (@Composable RowScope.() -> Unit)?
) {
    LiquidCapsule(
        modifier = modifier
            .fillMaxWidth()
            .padding(outsidePadding)
            .height(56.dp),
        contentPadding = PaddingValues(start = 4.dp, end = 4.dp)
    ) {
        com.sosauce.cinnamon.core.ui.miuix.TextField(
            state = textFieldState,
            modifier = Modifier.weight(1f),
            placeholder = { Text(text = placeholder) },
            lineLimits = TextFieldLineLimits.SingleLine,
            shape = CircleShape,
            colors = M3TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent
            ),
            leadingIcon = {
                Icon(
                    painter = painterResource(leadingIcon),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 10.dp)
                )
            },
            trailingIcon = {
                AnimatedVisibility(
                    visible = textFieldState.text.isNotEmpty(),
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut()
                ) {
                    IconButton(
                        onClick = { textFieldState.clearText() },
                        shapes = IconButtonDefaults.shapes()
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.cancel_filled),
                            contentDescription = stringResource(R.string.clear_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        )
        trailing?.invoke(this)
    }
}

// ---------------------------------------------------------------------------------------------
// In-content buttons
// ---------------------------------------------------------------------------------------------

/**
 * Pill button for the page content (e.g. "Archived", "Voicemail").
 * Content can't sample its own recording, so it uses GlassCard's translucent glass fill.
 */
@Composable
fun GlassPillButton(
    text: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isMaterial()) {
        FilledTonalButton(
            onClick = onClick,
            modifier = modifier,
            shapes = ButtonDefaults.shapes()
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(text = text, style = MaterialTheme.typography.labelLarge)
        }
        return
    }
    GlassCard(
        modifier = modifier,
        cornerRadius = 50.dp,
        insideMargin = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        colors = GlassCardDefaults.colors(
            color = MiuixTheme.colorScheme.primary.copy(alpha = 0.12f)
        ),
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassIcon(
                icon = icon,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = MiuixTheme.colorScheme.primary
            )
        }
    }
}

/**
 * Borderless icon action for the inside of a glass toolbar: press-scale like glass buttons,
 * without stacking a second glass layer on the toolbar.
 */
@Composable
fun GlassToolbarAction(
    @DrawableRes icon: Int,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MiuixTheme.colorScheme.onBackground,
    enabled: Boolean = true
) {
    if (isMaterial()) {
        IconButton(
            onClick = onClick,
            shapes = IconButtonDefaults.shapes(),
            modifier = modifier,
            enabled = enabled
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = contentDescription,
                tint = if (enabled) tint else tint.copy(alpha = 0.38f)
            )
        }
        return
    }
    val interactionSource = remember { MutableInteractionSource() }
    androidx.compose.foundation.layout.Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(44.dp)
            .glassPress(interactionSource)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
    ) {
        GlassIcon(
            icon = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.38f)
        )
    }
}

/**
 * Tappable glass card: the translucent glass fill of [GlassCardDefaults] plus the press feedback
 * Miuix glass cards are supposed to have — the surface sinks ([glassPress]) and its fill brightens
 * while the finger is on it.
 *
 * [GlassCard] itself only takes a callback and creates its interaction source internally, so a
 * caller can't add anything on top of the press. The dialpad keys and the option rows of the SIM /
 * number dialogs were built with it and gave no feedback at all: the finger landed on a dead
 * surface. This is the same material, drawn by hand so the highlight can be seen.
 *
 * @param onLongClick long-press action, e.g. `+` on the 0 key.
 */
@Composable
fun GlassPressableCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    cornerRadius: Dp = 22.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    enabled: Boolean = true,
    role: Role = Role.Button,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    // A quick tap presses and releases within a frame or two, so a state derived from
    // "is pressed right now" would never be drawn. Listen to the raw interactions instead and
    // hold the highlight for a short moment after the finger leaves: every tap gives feedback.
    var pressVisible by remember { mutableStateOf(false) }
    LaunchedEffect(interactionSource) {
        var hideJob: Job? = null
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    hideJob?.cancel()
                    pressVisible = true
                }

                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    hideJob?.cancel()
                    hideJob = launch {
                        delay(PressVisibleAfterRelease)
                        pressVisible = false
                    }
                }
            }
        }
    }
    val base = GlassCardDefaults.color()
    // brighten towards the on-container colour: lightens the key in a dark theme, darkens it in a
    // light one, so the highlight reads as a press either way
    val fill by animateColorAsState(
        targetValue = when {
            !enabled -> base
            pressVisible -> lerp(base, MiuixTheme.colorScheme.onSurfaceContainer, 0.16f)
            else -> base
        },
        animationSpec = tween(110),
        label = "glassPressableFill"
    )

    Box(
        modifier = modifier
            .glassPress(interactionSource, enabled = enabled)
            .clip(shape)
            .background(fill)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = role,
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        content()
    }
}

/** How long the press highlight stays on screen after a quick tap. */
private const val PressVisibleAfterRelease = 110L
