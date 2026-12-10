@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.sosauce.cinnamon.core.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import com.materialkolor.DynamicMaterialExpressiveTheme
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.rememberDynamicMaterialThemeState
import com.sosauce.cinnamon.R
import com.sosauce.cinnamon.core.datastore.rememberAppTheme
import com.sosauce.cinnamon.core.datastore.rememberPaletteStyle
import com.sosauce.cinnamon.core.datastore.rememberUseSystemFont
import com.sosauce.cinnamon.core.ui.style.LocalUiStyle
import com.sosauce.cinnamon.core.ui.style.readUiStyleBlocking
import com.sosauce.cinnamon.core.utils.CuteTheme
import com.sosauce.cinnamon.core.utils.toPaletteStyle
import androidx.compose.material3.ColorScheme
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.Colors as MiuixColors
import top.yukonga.miuix.kmp.theme.darkColorScheme as miuixDarkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme as miuixLightColorScheme

@Composable
fun CinnamonTheme(
    content: @Composable () -> Unit
) {
    val activity = LocalActivity.current
    val window = activity?.window
    val context = LocalContext.current
    // Read once per Activity: switching style recreates the Activity (full UI reset, see
    // core/ui/style/UiStyle.kt), so the whole tree is always built with a single component family.
    val uiStyle = remember { context.readUiStyleBlocking() }
    // Stored values read before the first frame: composing with the defaults first (SYSTEM theme,
    // default palette) and switching a few frames later was the white flash on launch and when
    // the call screen opened with a custom theme. See ThemeBootstrap.kt.
    val storedTheme = remember { context.readThemePrefsBlocking() }
    val theme by rememberAppTheme(initialValue = storedTheme.theme)
    val isSystemInDarkTheme = isSystemInDarkTheme()
    val useSystemFont by rememberUseSystemFont(initialValue = storedTheme.useSystemFont)
    val paletteStyle by rememberPaletteStyle(initialValue = storedTheme.paletteStyle)
    val isDark = when (theme) {
        CuteTheme.SYSTEM -> isSystemInDarkTheme
        CuteTheme.DARK, CuteTheme.AMOLED -> true
        else -> false
    }

    val seedColor = rememberSeedColor(
        isDark = isDark
    )
    // per-chat color wins, exactly like before
    val keyColor = ChatColor.color ?: seedColor

    val state = rememberDynamicMaterialThemeState(
        seedColor = keyColor,
        isDark = isDark,
        isAmoled = theme == CuteTheme.AMOLED,
        specVersion = ColorSpec.SpecVersion.SPEC_2025,
        style = paletteStyle.toPaletteStyle()
    )

    LaunchedEffect(isDark) {
        if (window == null) return@LaunchedEffect
        SystemUiController.setSystemBarsColors(
            window = window,
            isLight = !isDark
        )
    }

    DynamicMaterialExpressiveTheme(
        state = state,
        motionScheme = MotionScheme.expressive(),
        typography = if (useSystemFont) MaterialTheme.typography else GoogleSansFlexTypography
    ) {
        // Glass components read MiuixTheme. Its colors are derived from the Material scheme that
        // materialkolor just generated, so glass and content always match (chat color, AMOLED,
        // palette style included). Miuix "Monet" is NOT used: it needs material-color-utilities 6,
        // which breaks materialkolor 5 (DynamicScheme$Platform crash).
        val materialColors = MaterialTheme.colorScheme
        val miuixColors = remember(materialColors, isDark) { materialColors.toMiuixColors(isDark) }
        MiuixTheme(colors = miuixColors) {
            CompositionLocalProvider(LocalUiStyle provides uiStyle) {
                // keyed: nothing composed for one style is ever reused by the other one
                key(uiStyle) {
                    content()
                }
            }
        }
    }
}

private fun ColorScheme.toMiuixColors(isDark: Boolean): MiuixColors {
    val base = if (isDark) miuixDarkColorScheme() else miuixLightColorScheme()
    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryVariant = primary,
        onPrimaryVariant = primaryContainer,
        error = error,
        onError = onError,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer,
        disabledPrimary = primary.copy(alpha = 0.38f),
        disabledOnPrimary = onPrimary.copy(alpha = 0.6f),
        disabledPrimaryButton = primary.copy(alpha = 0.38f),
        disabledOnPrimaryButton = onPrimary.copy(alpha = 0.6f),
        disabledPrimarySlider = primary.copy(alpha = 0.38f),
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondaryContainer,
        onSecondary = onSecondaryContainer,
        secondaryContainer = surfaceContainerHighest,
        onSecondaryContainer = onSurfaceVariant,
        secondaryContainerVariant = surfaceContainerHigh,
        onSecondaryContainerVariant = onSurfaceVariant,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        tertiaryContainerVariant = tertiaryContainer,
        background = background,
        onBackground = onBackground,
        onBackgroundVariant = onSurfaceVariant,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceContainerLow,
        onSurfaceSecondary = onSurfaceVariant,
        onSurfaceVariantSummary = onSurfaceVariant,
        disabledOnSurface = onSurface.copy(alpha = 0.38f),
        surfaceContainer = surfaceContainer,
        onSurfaceContainer = onSurface,
        onSurfaceContainerVariant = onSurfaceVariant,
        surfaceContainerHigh = surfaceContainerHigh,
        onSurfaceContainerHigh = onSurfaceVariant,
        surfaceContainerHighest = surfaceContainerHighest,
        onSurfaceContainerHighest = onSurface,
        outline = outlineVariant,
        dividerLine = outlineVariant,
        sliderKeyPointForeground = primary
    )
}

val googleSansFlexFontFamily = FontFamily(
    Font(
        resId = R.font.google_sans_flex,
        variationSettings = FontVariation.Settings(
            FontVariation.Setting("ROND", 100f),
            FontVariation.weight(750),
            FontVariation.width(110f)
        )
    )
)

fun sansFlexCustomWidth(width: Float): FontFamily {
    return FontFamily(
        Font(
            resId = R.font.google_sans_flex,
            variationSettings = FontVariation.Settings(
                FontVariation.Setting("ROND", 100f),
                FontVariation.Setting("wght", 900f),
                FontVariation.width(width)
            )
        )
    )
}

val GoogleSansFlexTypography = Typography().run {
    copy(
        displayLarge = displayLarge.copy(fontFamily = googleSansFlexFontFamily),
        displayMedium = displayMedium.copy(fontFamily = googleSansFlexFontFamily),
        displaySmall = displaySmall.copy(fontFamily = googleSansFlexFontFamily),
        headlineLarge = headlineLarge.copy(fontFamily = googleSansFlexFontFamily),
        headlineMedium = headlineMedium.copy(fontFamily = googleSansFlexFontFamily),
        headlineSmall = headlineSmall.copy(fontFamily = googleSansFlexFontFamily),
        titleLarge = titleLarge.copy(fontFamily = googleSansFlexFontFamily),
        titleMedium = titleMedium.copy(fontFamily = googleSansFlexFontFamily),
        titleSmall = titleSmall.copy(fontFamily = googleSansFlexFontFamily),
        bodyLarge = bodyLarge.copy(fontFamily = googleSansFlexFontFamily),
        bodyMedium = bodyMedium.copy(fontFamily = googleSansFlexFontFamily),
        bodySmall = bodySmall.copy(fontFamily = googleSansFlexFontFamily),
        labelLarge = labelLarge.copy(fontFamily = googleSansFlexFontFamily),
        labelMedium = labelMedium.copy(fontFamily = googleSansFlexFontFamily),
        labelSmall = labelSmall.copy(fontFamily = googleSansFlexFontFamily),
        displayLargeEmphasized = displayLargeEmphasized.copy(fontFamily = googleSansFlexFontFamily),
        displayMediumEmphasized = displayMediumEmphasized.copy(fontFamily = googleSansFlexFontFamily),
        displaySmallEmphasized = displaySmallEmphasized.copy(fontFamily = googleSansFlexFontFamily),
        headlineLargeEmphasized = headlineLargeEmphasized.copy(fontFamily = googleSansFlexFontFamily),
        headlineMediumEmphasized = headlineMediumEmphasized.copy(fontFamily = googleSansFlexFontFamily),
        headlineSmallEmphasized = headlineSmallEmphasized.copy(fontFamily = googleSansFlexFontFamily),
        titleLargeEmphasized = titleLargeEmphasized.copy(fontFamily = googleSansFlexFontFamily),
        titleMediumEmphasized = titleMediumEmphasized.copy(fontFamily = googleSansFlexFontFamily),
        titleSmallEmphasized = titleSmallEmphasized.copy(fontFamily = googleSansFlexFontFamily),
        bodyLargeEmphasized = bodyLargeEmphasized.copy(fontFamily = googleSansFlexFontFamily),
        bodyMediumEmphasized = bodyMediumEmphasized.copy(fontFamily = googleSansFlexFontFamily),
        bodySmallEmphasized = bodySmallEmphasized.copy(fontFamily = googleSansFlexFontFamily),
        labelLargeEmphasized = labelLargeEmphasized.copy(fontFamily = googleSansFlexFontFamily),
        labelMediumEmphasized = labelMediumEmphasized.copy(fontFamily = googleSansFlexFontFamily),
        labelSmallEmphasized = labelSmallEmphasized.copy(fontFamily = googleSansFlexFontFamily)
    )
}
