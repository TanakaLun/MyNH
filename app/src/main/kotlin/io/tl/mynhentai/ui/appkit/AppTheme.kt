package io.tl.mynhentai.ui.appkit

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import io.github.suqi8.coui.kmp.theme.COUITheme
import top.yukonga.miuix.kmp.theme.MiuixTheme

class AppColorScheme internal constructor(
    val surface: Color,
    val onSurface: Color,
    val onBackground: Color,
    val onSurfaceVariantSummary: Color,
    val onSurfaceVariantActions: Color,
    val surfaceContainer: Color,
    val surfaceVariant: Color,
    val primary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val error: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val outline: Color,
    val onPrimary: Color,
)

class AppTextStyles internal constructor(
    val main: TextStyle,
    val body1: TextStyle,
    val body2: TextStyle,
    val footnote1: TextStyle,
    val footnote2: TextStyle,
    val button: TextStyle,
    val title3: TextStyle,
    val title4: TextStyle,
)

object AppTheme {
    val colors: AppColorScheme
        @Composable @ReadOnlyComposable get() = when (LocalUiStyle.current) {
            UiStyle.MIUIX -> AppColorScheme(
                surface = MiuixTheme.colorScheme.surface,
                onSurface = MiuixTheme.colorScheme.onSurface,
                onBackground = MiuixTheme.colorScheme.onBackground,
                onSurfaceVariantSummary = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                onSurfaceVariantActions = MiuixTheme.colorScheme.onSurfaceVariantActions,
                surfaceContainer = MiuixTheme.colorScheme.surfaceContainer,
                surfaceVariant = MiuixTheme.colorScheme.surfaceVariant,
                primary = MiuixTheme.colorScheme.primary,
                secondaryContainer = MiuixTheme.colorScheme.secondaryContainer,
                onSecondaryContainer = MiuixTheme.colorScheme.onSecondaryContainer,
                tertiaryContainer = MiuixTheme.colorScheme.tertiaryContainer,
                onTertiaryContainer = MiuixTheme.colorScheme.onTertiaryContainer,
                error = MiuixTheme.colorScheme.error,
                errorContainer = MiuixTheme.colorScheme.errorContainer,
                onErrorContainer = MiuixTheme.colorScheme.onErrorContainer,
                outline = MiuixTheme.colorScheme.outline,
                onPrimary = MiuixTheme.colorScheme.onPrimary,
            )
            UiStyle.COUI -> AppColorScheme(
                surface = COUITheme.colorScheme.backgroundWithCard,
                onSurface = COUITheme.colorScheme.labelPrimary,
                onBackground = COUITheme.colorScheme.labelPrimary,
                onSurfaceVariantSummary = COUITheme.colorScheme.labelSecondaryVariant,
                onSurfaceVariantActions = COUITheme.colorScheme.labelTertiary,
                surfaceContainer = COUITheme.colorScheme.cardBackground,
                surfaceVariant = COUITheme.colorScheme.card,
                primary = COUITheme.colorScheme.primary,
                secondaryContainer = COUITheme.colorScheme.secondaryContainer,
                onSecondaryContainer = COUITheme.colorScheme.labelPrimary,
                tertiaryContainer = COUITheme.colorScheme.secondary,
                onTertiaryContainer = COUITheme.colorScheme.primaryText,
                error = COUITheme.colorScheme.error,
                errorContainer = COUITheme.colorScheme.errorTextBg,
                onErrorContainer = COUITheme.colorScheme.labelOnColor,
                outline = COUITheme.colorScheme.outline,
                onPrimary = COUITheme.colorScheme.onPrimary,
            )
        }

    val textStyles: AppTextStyles
        @Composable @ReadOnlyComposable get() = when (LocalUiStyle.current) {
            UiStyle.MIUIX -> AppTextStyles(
                main = MiuixTheme.textStyles.main,
                body1 = MiuixTheme.textStyles.body1,
                body2 = MiuixTheme.textStyles.body2,
                footnote1 = MiuixTheme.textStyles.footnote1,
                footnote2 = MiuixTheme.textStyles.footnote2,
                button = MiuixTheme.textStyles.button,
                title3 = MiuixTheme.textStyles.title3,
                title4 = MiuixTheme.textStyles.title4,
            )
            UiStyle.COUI -> AppTextStyles(
                main = COUITheme.textStyles.bodyXL,
                body1 = COUITheme.textStyles.bodyXL,
                body2 = COUITheme.textStyles.bodyM,
                footnote1 = COUITheme.textStyles.bodyS,
                footnote2 = COUITheme.textStyles.bodyXS,
                button = COUITheme.textStyles.buttonL,
                title3 = COUITheme.textStyles.headlineM,
                title4 = COUITheme.textStyles.headlineS,
            )
        }

    val isDark: Boolean
        @Composable @ReadOnlyComposable get() = when (LocalUiStyle.current) {
            UiStyle.MIUIX -> isSystemInDarkTheme()
            UiStyle.COUI -> COUITheme.isDark
        }
}
