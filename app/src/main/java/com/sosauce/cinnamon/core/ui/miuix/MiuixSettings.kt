@file:OptIn(ExperimentalMaterial3Api::class)

package com.sosauce.cinnamon.core.ui.miuix

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.semantics.Role
import com.sosauce.cinnamon.core.ui.style.isMaterial
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sosauce.cinnamon.R
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.RectangleShape
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop as pageLayerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop as rememberPageLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.vibrancy
import com.sosauce.cinnamon.core.ui.components.buttons.CuteNavigationButtonSize
import com.sosauce.cinnamon.core.ui.components.buttons.CuteNavigationButtonSurface
import com.sosauce.cinnamon.core.ui.glass.liquid.LocalLiquidBackdrop
import com.sosauce.cinnamon.core.ui.glass.liquid.isLiquidGlassSupported
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.ArrowRight
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/*
 * HyperOS preference building blocks, implemented with Miuix
 * (SmallTitle + Card + SwitchPreference / ArrowPreference / BasicComponent).
 * They replace the former NekoBites Material settings components with the same call shape.
 */

/** Back arrow used in every Miuix top app bar of the app. */
@Composable
fun MiuixBackButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(R.drawable.back),
            contentDescription = stringResource(R.string.back),
            tint = MiuixTheme.colorScheme.onBackground,
            modifier = Modifier.size(24.dp)
        )
    }
}

/**
 * A full HyperOS page: Miuix [Scaffold] + collapsing large title [TopAppBar] + scrollable column.
 *
 * The page content is recorded (Kyant backdrop, Android 13+): the title bar is no longer a solid
 * fill but a blur of the rows scrolling under it, and the back arrow is a floating liquid glass
 * button in the bottom-left corner (where the other screens have theirs), refracting the same
 * recording. Below Android 13 the bar keeps its opaque fill and the button its opaque fallback.
 */
@Composable
fun MiuixPage(
    title: String,
    onNavigateUp: (() -> Unit)?,
    modifier: Modifier = Modifier,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
    scrollBehavior: ScrollBehavior = MiuixScrollBehavior(rememberTopAppBarState()),
    content: @Composable ColumnScope.() -> Unit
) {
    if (isMaterial()) {
        MaterialPage(
            title = title,
            onNavigateUp = onNavigateUp,
            modifier = modifier,
            actions = actions,
            content = content
        )
        return
    }
    val background = MiuixTheme.colorScheme.surface
    val pageBackdrop = if (isLiquidGlassSupported()) rememberPageLayerBackdrop() else null

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            containerColor = background,
            topBar = {
                TopAppBar(
                    title = title,
                    scrollBehavior = scrollBehavior,
                    color = if (pageBackdrop != null) Color.Transparent else background,
                    modifier = if (pageBackdrop != null) {
                        Modifier.blurredBarBackground(pageBackdrop, background)
                    } else Modifier,
                    actions = actions
                )
            }
        ) { paddingValues ->
            // Only the content is recorded (with its opaque background), the bar and the back
            // button are drawn outside of it, so the glass never samples itself.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (pageBackdrop != null) Modifier.pageLayerBackdrop(pageBackdrop) else Modifier)
                    .background(background)
            ) {
                PageColumn(
                    topPadding = paddingValues.calculateTopPadding(),
                    hasBackButton = onNavigateUp != null,
                    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
                    content = content
                )
            }
        }
        onNavigateUp?.let { navigateUp ->
            CompositionLocalProvider(LocalLiquidBackdrop provides pageBackdrop) {
                PageBackButton(onNavigateUp = navigateUp)
            }
        }
    }
}

/** Material 3 page: large collapsing top app bar + scrollable column, back button bottom-left. */
@Composable
private fun MaterialPage(
    title: String,
    onNavigateUp: (() -> Unit)?,
    modifier: Modifier,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Box(modifier = modifier.fillMaxSize()) {
        androidx.compose.material3.Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                LargeTopAppBar(
                    title = { Text(text = title) },
                    actions = actions,
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                )
            }
        ) { paddingValues ->
            PageColumn(
                topPadding = paddingValues.calculateTopPadding(),
                hasBackButton = onNavigateUp != null,
                content = content
            )
        }
        onNavigateUp?.let { PageBackButton(onNavigateUp = it) }
    }
}

@Composable
private fun PageColumn(
    topPadding: Dp,
    hasBackButton: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = topPadding)
            .navigationBarsPadding()
            // the last row can scroll above the floating back button
            .padding(
                bottom = if (hasBackButton) {
                    CuteNavigationButtonSize + PageBackButtonBottomPadding + 16.dp
                } else 16.dp
            ),
        content = content
    )
}

/** Floating back button of a settings page, bottom-left like on every other screen. */
@Composable
private fun BoxScope.PageBackButton(onNavigateUp: () -> Unit) {
    CuteNavigationButtonSurface(
        onNavigateUp = onNavigateUp,
        modifier = Modifier
            .align(Alignment.BottomStart)
            .navigationBarsPadding()
            .padding(start = 15.dp, bottom = PageBackButtonBottomPadding)
    )
}

private val PageBackButtonBottomPadding = 12.dp

/**
 * Background of a title bar that floats over [backdrop]: the rows scrolling under it are blurred
 * and tinted with the page color, instead of being hidden by a solid fill.
 */
private fun Modifier.blurredBarBackground(backdrop: Backdrop, color: Color): Modifier =
    drawBackdrop(
        backdrop = backdrop,
        shape = { RectangleShape },
        effects = {
            vibrancy()
            blur(24.dp.toPx())
        },
        highlight = null,
        shadow = null,
        onDrawSurface = { drawRect(color.copy(alpha = 0.72f)) }
    )

/** Material 3 trailing chevron of clickable rows. */
@Composable
private fun MaterialChevron() {
    Icon(
        painter = painterResource(R.drawable.arrow_right),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp)
    )
}

@Composable
private fun materialListColors() = ListItemDefaults.colors(containerColor = Color.Transparent)

@Composable
fun MiuixPreferenceIcon(
    @DrawableRes icon: Int,
    tint: Color = MiuixTheme.colorScheme.onBackground
) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        tint = tint,
        modifier = Modifier
            .padding(end = 8.dp)
            .size(24.dp)
    )
}

@Composable
fun MiuixArrow(modifier: Modifier = Modifier) {
    Image(
        imageVector = MiuixIcons.Basic.ArrowRight,
        contentDescription = null,
        colorFilter = ColorFilter.tint(MiuixTheme.colorScheme.onSurfaceVariantActions),
        modifier = modifier.size(width = 10.dp, height = 16.dp)
    )
}

private fun iconAction(@DrawableRes icon: Int?): (@Composable () -> Unit)? =
    icon?.let { res -> @Composable { MiuixPreferenceIcon(res) } }

private val ArrowEndAction: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
    MiuixArrow(Modifier.padding(end = 16.dp))
}

/** Small grey section title followed by a white rounded card containing the preferences. */
@Composable
fun SettingsGroup(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    if (isMaterial()) {
        Column(modifier = modifier.fillMaxWidth()) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 28.dp, end = 28.dp, top = 16.dp, bottom = 8.dp)
            )
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 8.dp)
            ) {
                Column(content = content)
            }
        }
        return
    }
    Column(modifier = modifier.fillMaxWidth()) {
        SmallTitle(text = title)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(bottom = 12.dp),
            content = content
        )
    }
}

/** Miuix card without a title, for content that doesn't need a section header. */
@Composable
fun SettingsCardGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    if (isMaterial()) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp)
        ) {
            Column(content = content)
        }
        return
    }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = 12.dp),
        content = content
    )
}

@Composable
fun SettingsSwitch(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    description: String? = null,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true
) {
    if (isMaterial()) {
        ListItem(
            headlineContent = { Text(text = title) },
            supportingContent = if (description != null) {
                { Text(text = description) }
            } else null,
            leadingContent = if (icon != null) {
                { Icon(painter = painterResource(icon), contentDescription = null) }
            } else null,
            trailingContent = {
                Switch(checked = checked, onCheckedChange = null, enabled = enabled)
            },
            colors = materialListColors(),
            modifier = Modifier.toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
        )
        return
    }
    SwitchPreference(
        checked = checked,
        onCheckedChange = onCheckedChange,
        title = title,
        summary = description,
        startAction = iconAction(icon),
        enabled = enabled
    )
}

@Composable
fun SettingsClickable(
    title: String,
    onClick: () -> Unit,
    description: String? = null,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    iconTint: Color? = null
) {
    if (isMaterial()) {
        ListItem(
            headlineContent = { Text(text = title) },
            supportingContent = if (description != null) {
                { Text(text = description) }
            } else null,
            leadingContent = if (icon != null) {
                {
                    Icon(
                        painter = painterResource(icon),
                        contentDescription = null,
                        tint = iconTint ?: MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else null,
            trailingContent = { MaterialChevron() },
            colors = materialListColors(),
            modifier = Modifier
                .clickable(enabled = enabled, onClick = onClick)
                .then(if (enabled) Modifier else Modifier.alpha(0.38f))
        )
        return
    }
    ArrowPreference(
        title = title,
        summary = description,
        startAction = if (icon != null && iconTint != null) {
            { MiuixPreferenceIcon(icon, tint = iconTint) }
        } else iconAction(icon),
        onClick = onClick,
        enabled = enabled
    )
}

/** A free-form clickable row of a settings card (shows the HyperOS chevron when clickable). */
@Composable
fun SettingsItem(
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (isMaterial()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        ) {
            Column(modifier = Modifier.weight(1f), content = content)
            if (onClick != null) {
                Box(Modifier.padding(end = 16.dp)) { MaterialChevron() }
            }
        }
        return
    }
    BasicComponent(
        onClick = onClick,
        insideMargin = PaddingValues(0.dp),
        endActions = if (onClick != null) ArrowEndAction else null,
        content = content
    )
}

@Composable
fun SettingsRow(
    title: String,
    description: String? = null,
    @DrawableRes icon: Int? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        icon?.let { MiuixPreferenceIcon(it) }
        Column(Modifier.weight(1f)) {
            if (isMaterial()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                description?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Text(
                    text = title,
                    fontSize = MiuixTheme.textStyles.headline1.fontSize,
                    fontWeight = FontWeight.Medium,
                    color = MiuixTheme.colorScheme.onBackground
                )
                description?.let {
                    Text(
                        text = it,
                        fontSize = MiuixTheme.textStyles.body2.fontSize,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
            }
        }
        trailing?.let {
            Spacer(Modifier.width(8.dp))
            it()
        }
    }
}

/** Title / summary row followed by an horizontal list of [SelectableTile]s. */
@Composable
fun SettingsPicker(
    title: String,
    description: String? = null,
    content: LazyListScope.() -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        if (isMaterial()) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                description?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            BasicComponent(
                title = title,
                summary = description,
                insideMargin = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)
            )
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
            content = content
        )
    }
}

/** HyperOS style selectable tile: rounded preview, blue outline + check when selected. */
@Composable
fun SelectableTile(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    width: Dp = 72.dp,
    containerColor: Color = MiuixTheme.colorScheme.secondaryContainer,
    content: @Composable () -> Unit
) {
    val colors = MiuixTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(width)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(shape)
                .background(containerColor)
                .border(
                    width = 2.dp,
                    color = if (selected) colors.primary else Color.Transparent,
                    shape = shape
                )
                .clickable(onClick = onClick)
        ) {
            ProvideMiuixContentColor(colors.onSurface) { content() }
            if (selected) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(16.dp)
                        .background(colors.primary, CircleShape)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.check),
                        contentDescription = null,
                        tint = colors.onPrimary,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = MiuixTheme.textStyles.footnote1.fontSize,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = if (selected) colors.primary else colors.onSurfaceVariantSummary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun SettingsEmptyState(
    @DrawableRes icon: Int,
    text: String
) {
    if (isMaterial()) {
        ListItem(
            headlineContent = {
                Text(text = text, color = MaterialTheme.colorScheme.onSurfaceVariant)
            },
            leadingContent = {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            colors = materialListColors()
        )
        return
    }
    BasicComponent(
        title = text,
        titleColor = BasicComponentDefaults.titleColor(
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        ),
        startAction = {
            MiuixPreferenceIcon(icon, tint = MiuixTheme.colorScheme.onSurfaceVariantSummary)
        }
    )
}

@Composable
fun SettingsIconBadge(
    @DrawableRes icon: Int,
    containerColor: Color = MiuixTheme.colorScheme.tertiaryContainer,
    contentColor: Color = MiuixTheme.colorScheme.onTertiaryContainer,
    shape: Shape = RoundedCornerShape(12.dp)
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .background(containerColor, shape)
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(24.dp)
        )
    }
}

/** Plain vertical container used by pages that build their own scrolling. */
@Composable
fun SettingsPage(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier.padding(contentPadding),
        content = content
    )
}
