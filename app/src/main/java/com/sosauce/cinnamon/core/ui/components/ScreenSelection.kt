package com.sosauce.cinnamon.core.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.kyant.shapes.Capsule
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sosauce.cinnamon.R
import com.sosauce.cinnamon.app.navigation.Screen
import com.sosauce.cinnamon.core.ui.glass.liquid.LiquidBottomTab
import com.sosauce.cinnamon.core.ui.glass.liquid.LiquidBottomTabs
import com.sosauce.cinnamon.core.ui.glass.liquid.LiquidCapsule
import com.sosauce.cinnamon.core.ui.glass.liquid.LocalLiquidBackdrop
import com.sosauce.cinnamon.core.ui.style.isMaterial
import com.sosauce.cinnamon.core.ui.style.styleColors
import com.sosauce.cinnamon.core.utils.LocalScreen
import top.yukonga.miuix.kmp.theme.MiuixTheme

private data class MainTab(
    val screen: Screen,
    @StringRes val name: Int,
    @DrawableRes val unselectedIcon: Int,
    @DrawableRes val selectedIcon: Int
)

private val mainTabs = listOf(
    MainTab(Screen.Conversations, R.string.messages, R.drawable.message_rounded, R.drawable.messages_filled),
    MainTab(Screen.Contacts, R.string.contacts, R.drawable.contacts, R.drawable.contacts_filled),
    MainTab(Screen.Calls, R.string.calls, R.drawable.call_log, R.drawable.call_log_filled),
    MainTab(Screen.Dialer(), R.string.dialer, R.drawable.dialpad, R.drawable.dialpad)
)

/**
 * Floating Liquid Glass tab bar (Kyant backdrop, same look as CZero / ZeroUI):
 * refracting capsule + a liquid lens indicator you can drag between tabs.
 *
 * @param trailingAction independent action next to the capsule (e.g. the page FAB).
 */
@Composable
fun MainTabsNavigationBar(
    onNavigate: (Screen) -> Unit,
    modifier: Modifier = Modifier,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val currentScreen = LocalScreen.current
    val haptic = LocalHapticFeedback.current
    val backdrop = LocalLiquidBackdrop.current

    // compared by type, the dialer can be opened with a prefilled number
    val selectedIndex = remember(currentScreen) {
        mainTabs.indexOfFirst { it.screen::class == currentScreen::class }.coerceAtLeast(0)
    }
    val latestScreen by rememberUpdatedState(currentScreen)
    val latestOnNavigate by rememberUpdatedState(onNavigate)
    val navigateTo: (Int) -> Unit = remember {
        { index ->
            val target = mainTabs[index].screen
            if (target::class != latestScreen::class) {
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                latestOnNavigate(target)
            }
        }
    }

    if (isMaterial()) {
        // Material 3 navigation bar (handles the navigation bar insets itself)
        Column(modifier = modifier.fillMaxWidth()) {
            if (trailingAction != null) {
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    trailingAction()
                }
            }
            NavigationBar {
                mainTabs.forEachIndexed { index, tab ->
                    val selected = index == selectedIndex
                    NavigationBarItem(
                        selected = selected,
                        onClick = { navigateTo(index) },
                        icon = {
                            Icon(
                                painter = painterResource(
                                    if (selected) tab.selectedIcon else tab.unselectedIcon
                                ),
                                contentDescription = null
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(tab.name),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }
        }
        return
    }

    if (backdrop == null) {
        // Android < 13: no RuntimeShader, nothing can refract, so the capsule is drawn opaque
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            LiquidCapsule(
                backdrop = null,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                mainTabs.forEachIndexed { index, tab ->
                    MainTabItem(
                        tab = tab,
                        selected = index == selectedIndex,
                        onClick = { navigateTo(index) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            trailingAction?.invoke()
        }
        return
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        LiquidBottomTabs(
            selectedTabIndex = { selectedIndex },
            onTabSelected = navigateTo,
            backdrop = backdrop,
            tabsCount = mainTabs.size,
            activeColor = MiuixTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        ) {
            mainTabs.forEachIndexed { index, tab ->
                LiquidBottomTab(onClick = { navigateTo(index) }) {
                    MainTabContent(tab = tab, selected = index == selectedIndex)
                }
            }
        }
        trailingAction?.invoke()
    }
}

/** Icon and label of a main tab, drawn the same in the liquid and the opaque bar. */
@Composable
private fun MainTabContent(tab: MainTab, selected: Boolean) {
    val colors = styleColors()
    val color = if (selected) colors.primary else colors.onSurface

    Icon(
        painter = painterResource(if (selected) tab.selectedIcon else tab.unselectedIcon),
        contentDescription = null,
        tint = color,
        modifier = Modifier.size(24.dp)
    )
    Text(
        text = stringResource(tab.name),
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

/** One tab of the opaque fallback bar. */
@Composable
private fun MainTabItem(
    tab: MainTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = styleColors()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .clip(Capsule())
            .background(if (selected) colors.primaryContainer else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        MainTabContent(tab = tab, selected = selected)
    }
}
