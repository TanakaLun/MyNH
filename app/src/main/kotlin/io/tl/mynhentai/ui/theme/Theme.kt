package io.tl.mynhentai.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.movableContentOf
import io.tl.mynhentai.data.local.PowerSaveModeTracker
import io.github.suqi8.coui.kmp.effect.LocalCOUIMaterialEffectEnabled
import io.tl.mynhentai.ui.appkit.appIsRuntimeShaderSupported
import io.tl.mynhentai.ui.appkit.LocalUiStyle
import io.tl.mynhentai.ui.appkit.UiStyle
import io.tl.mynhentai.ui.components.SurfaceEffect
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.ColorSchemeMode as CouiColorSchemeMode
import io.github.suqi8.coui.kmp.theme.ThemeController as CouiThemeController
import io.tl.mynhentai.data.local.SettingsHelper
import io.tl.mynhentai.ui.components.LocalSurfaceEffect
import org.koin.compose.koinInject
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

@Composable
fun MyNHentaiTheme(
    content: @Composable () -> Unit
) {
    val settings: SettingsHelper = koinInject()
    val uiStyle by settings.uiStyleFlow.collectAsState()
    val style = if (uiStyle == SettingsHelper.UI_STYLE_COUI) UiStyle.COUI else UiStyle.MIUIX
    val monetEnabled by settings.monetEnabledFlow.collectAsState()
    val surfaceEffect by settings.surfaceEffectFlow.collectAsState()
    val colorSchemeMode = if (monetEnabled) ColorSchemeMode.MonetSystem else ColorSchemeMode.System
    val controller = remember(colorSchemeMode) {
        ThemeController(colorSchemeMode = colorSchemeMode)
    }
    val couiMode = if (monetEnabled) CouiColorSchemeMode.MonetSystem else CouiColorSchemeMode.System
    val couiController = remember(couiMode) { CouiThemeController(colorSchemeMode = couiMode) }
    val effectiveEffect = if (style == UiStyle.COUI && surfaceEffect == SurfaceEffect.GLASS) {
        SurfaceEffect.BLUR
    } else {
        surfaceEffect
    }
    // Move the same composition between providers so remembers in navigation and pages survive.
    val powerSaveTracker: PowerSaveModeTracker = koinInject()
    val powerSave by powerSaveTracker.isPowerSaveMode.collectAsState()
    val materialEnabled = effectiveEffect != SurfaceEffect.NONE && !powerSave && appIsRuntimeShaderSupported()
    val themedContent = remember { movableContentOf<@Composable () -> Unit> { it() } }
    CompositionLocalProvider(LocalUiStyle provides style, LocalSurfaceEffect provides effectiveEffect) {
        when (style) {
            UiStyle.MIUIX -> MiuixTheme(controller = controller) { themedContent(content) }
            UiStyle.COUI -> COUITheme(controller = couiController) {
                CompositionLocalProvider(LocalCOUIMaterialEffectEnabled provides materialEnabled) {
                    themedContent(content)
                }
            }
        }
    }
}
