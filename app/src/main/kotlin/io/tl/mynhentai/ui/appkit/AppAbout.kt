package io.tl.mynhentai.ui.appkit

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.tl.mynhentai.ui.components.LocalSurfaceEffect
import io.tl.mynhentai.ui.components.SurfaceEffect
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.theme.MiuixTheme

import io.github.suqi8.coui.kmp.blur.textureBlur as couiTextureBlur

@Composable
fun AppAboutTopBar(
    title: String,
    contentUnderTopBar: Boolean,
    collapsed: Boolean,
    titleAlpha: Float,
    backdrop: AppBackdrop?,
    scrollBehavior: AppScrollBehavior,
    onBack: () -> Unit,
) {
    val glassStyle = LocalSurfaceEffect.current == SurfaceEffect.GLASS
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> {
            if (glassStyle) {
                // Like the example, let the glass bar supply the button's backdrop and
                // animated material as soon as content scrolls underneath the bar.
                GlassTopAppBar(
                    title = title,
                    isContentScrolled = contentUnderTopBar,
                    expandable = false,
                    backdrop = backdrop?.miuix,
                    progressiveBlur = backdrop != null,
                    scrollBehavior = scrollBehavior.miuix,
                    titleAlpha = { titleAlpha },
                    navigationIcon = {
                        AppBackNavigationIcon(onClick = onBack)
                    }
                )
            } else {
                BlurredBar(backdrop = backdrop?.miuix, blurEnabled = collapsed) {
                    TopAppBar(
                        title = title,
                        expandable = false,
                        scrollBehavior = scrollBehavior.miuix,
                        titleColor = MiuixTheme.colorScheme.onSurface.copy(alpha = titleAlpha),
                        color = if (collapsed && backdrop == null) MiuixTheme.colorScheme.surface else Color.Transparent,
                        navigationIcon = {
                            AppBackNavigationIcon(onClick = onBack)
                        }
                    )
                }
            }
        }
        UiStyle.COUI -> {
            androidx.compose.foundation.layout.Box(
                modifier = if (collapsed) Modifier.appTextureBlur(
                    backdrop, androidx.compose.ui.graphics.RectangleShape,
                    tint = AppTheme.colors.surface.copy(alpha = 0.8f),
                ) else Modifier,
            ) {
                io.github.suqi8.coui.kmp.basic.TopAppBar(
                    title = title,
                    expandedHeight = io.github.suqi8.coui.kmp.basic.TopAppBarDefaults.CollapsedHeight,
                    scrollBehavior = scrollBehavior.coui,
                    titleColor = AppTheme.colors.onSurface.copy(alpha = titleAlpha),
                    color = if (collapsed && backdrop == null) AppTheme.colors.surface else Color.Transparent,
                    navigationIcon = { AppBackNavigationIcon(onClick = onBack) },
                )
            }
        }
    }
}

@Composable
fun appAboutForegroundMaterial(backdrop: AppBackdrop?): Modifier = when {
    backdrop?.miuix != null -> miuixAboutForegroundMaterial(backdrop.miuix)
    backdrop?.coui != null -> couiAboutForegroundMaterial(backdrop.coui)
    else -> Modifier
}

@Composable
fun AppAboutCard(content: @Composable () -> Unit) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> MiuixAboutCard(content)
        UiStyle.COUI -> AppCard(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp)) { content() }
    }
}

/** The example's foreground blur: the drawn content masks the blended background texture. */
@Composable
private fun miuixAboutForegroundMaterial(backdrop: LayerBackdrop?): Modifier {
    if (backdrop == null) return Modifier
    val dark = isSystemInDarkTheme()
    val blendColors = remember(dark) {
        if (dark) {
            listOf(
                BlendColorEntry(Color(0xe6a1a1a1), BlurBlendMode.ColorDodge),
                BlendColorEntry(Color(0x4de6e6e6), BlurBlendMode.LinearLight),
                BlendColorEntry(Color(0xff1af500), BlurBlendMode.Lab)
            )
        } else {
            listOf(
                BlendColorEntry(Color(0xcc4a4a4a), BlurBlendMode.ColorBurn),
                BlendColorEntry(Color(0xff4f4f4f), BlurBlendMode.LinearLight),
                BlendColorEntry(Color(0xff1af200), BlurBlendMode.Lab)
            )
        }
    }
    return Modifier.textureBlur(
        backdrop = backdrop,
        shape = RoundedCornerShape(16.dp),
        blurRadius = 100f,
        noiseCoefficient = BlurDefaults.NoiseCoefficient,
        colors = BlurDefaults.blurColors(blendColors = blendColors),
        contentBlendMode = BlendMode.DstIn
    )
}

@Composable
private fun MiuixAboutCard(content: @Composable () -> Unit) {
    if (rememberAppBackdrop() != null) {
        GlassCard(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp)) { content() }
    } else {
        Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp)) { content() }
    }
}

/** The example's foreground blur: the drawn content masks the blended background texture. */
@Composable
private fun couiAboutForegroundMaterial(backdrop: io.github.suqi8.coui.kmp.blur.LayerBackdrop?): Modifier {
    if (backdrop == null) return Modifier
    val dark = isSystemInDarkTheme()
    val blendColors = remember(dark) {
        if (dark) {
            listOf(
                io.github.suqi8.coui.kmp.blur.BlendColorEntry(Color(0xe6a1a1a1), io.github.suqi8.coui.kmp.blur.BlurBlendMode.ColorDodge),
                io.github.suqi8.coui.kmp.blur.BlendColorEntry(Color(0x4de6e6e6), io.github.suqi8.coui.kmp.blur.BlurBlendMode.LinearLight),
                io.github.suqi8.coui.kmp.blur.BlendColorEntry(Color(0xff1af500), io.github.suqi8.coui.kmp.blur.BlurBlendMode.Lab)
            )
        } else {
            listOf(
                io.github.suqi8.coui.kmp.blur.BlendColorEntry(Color(0xcc4a4a4a), io.github.suqi8.coui.kmp.blur.BlurBlendMode.ColorBurn),
                io.github.suqi8.coui.kmp.blur.BlendColorEntry(Color(0xff4f4f4f), io.github.suqi8.coui.kmp.blur.BlurBlendMode.LinearLight),
                io.github.suqi8.coui.kmp.blur.BlendColorEntry(Color(0xff1af200), io.github.suqi8.coui.kmp.blur.BlurBlendMode.Lab)
            )
        }
    }
    return Modifier.couiTextureBlur(
        backdrop = backdrop,
        shape = RoundedCornerShape(16.dp),
        blurRadius = 100f,
        noiseCoefficient = io.github.suqi8.coui.kmp.blur.BlurDefaults.NoiseCoefficient,
        colors = io.github.suqi8.coui.kmp.blur.BlurDefaults.blurColors(blendColors = blendColors),
        contentBlendMode = BlendMode.DstIn
    )
}

