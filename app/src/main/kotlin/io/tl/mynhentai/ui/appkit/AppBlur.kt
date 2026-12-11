package io.tl.mynhentai.ui.appkit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import io.tl.mynhentai.data.local.PowerSaveModeTracker
import io.tl.mynhentai.ui.components.LocalSurfaceEffect
import io.tl.mynhentai.ui.components.SurfaceEffect
import org.koin.compose.koinInject
import io.github.suqi8.coui.kmp.blur.LayerBackdrop as CouiLayerBackdrop
import io.github.suqi8.coui.kmp.blur.layerBackdrop as couiLayerBackdrop
import io.github.suqi8.coui.kmp.blur.rememberLayerBackdrop as rememberCouiLayerBackdrop
import io.github.suqi8.coui.kmp.blur.textureBlur as couiTextureBlur
import top.yukonga.miuix.kmp.blur.LayerBackdrop as MiuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur as miuixTextureBlur
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported

class AppBackdrop internal constructor(
    internal val miuix: MiuixLayerBackdrop? = null,
    internal val coui: CouiLayerBackdrop? = null,
)

@Composable
fun rememberAppBackdrop(): AppBackdrop? {
    if (LocalSurfaceEffect.current == SurfaceEffect.NONE) return null
    val tracker: PowerSaveModeTracker = koinInject()
    val powerSave by tracker.isPowerSaveMode.collectAsState()
    if (powerSave || !isRuntimeShaderSupported()) return null
    val surface = AppTheme.colors.surface
    return when (LocalUiStyle.current) {
        UiStyle.MIUIX -> {
            val backdrop = rememberMiuixLayerBackdrop {
                drawRect(surface)
                drawContent()
            }
            remember(backdrop) { AppBackdrop(miuix = backdrop) }
        }
        UiStyle.COUI -> {
            val backdrop = rememberCouiLayerBackdrop {
                drawRect(surface)
                drawContent()
            }
            remember(backdrop) { AppBackdrop(coui = backdrop) }
        }
    }
}

fun Modifier.appLayerBackdrop(backdrop: AppBackdrop?): Modifier = when {
    backdrop?.miuix != null -> miuixLayerBackdrop(backdrop.miuix)
    backdrop?.coui != null -> couiLayerBackdrop(backdrop.coui)
    else -> this
}

@Composable
fun Modifier.appTextureBlur(
    backdrop: AppBackdrop?,
    shape: Shape,
    blurRadius: Float = 25f,
    tint: Color = Color.Transparent,
): Modifier = when {
    backdrop?.miuix != null -> miuixTextureBlur(
        backdrop = backdrop.miuix,
        shape = shape,
        blurRadius = blurRadius,
        colors = top.yukonga.miuix.kmp.blur.BlurDefaults.blurColors(
            blendColors = listOf(top.yukonga.miuix.kmp.blur.BlendColorEntry(tint)),
        ),
    )
    backdrop?.coui != null -> couiTextureBlur(
        backdrop = backdrop.coui,
        shape = shape,
        blurRadius = blurRadius,
        colors = io.github.suqi8.coui.kmp.blur.BlurDefaults.blurColors(
            blendColors = listOf(io.github.suqi8.coui.kmp.blur.BlendColorEntry(tint)),
        ),
    )
    else -> this
}
