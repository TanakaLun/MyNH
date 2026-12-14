package io.tl.mynhentai.ui.appkit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import io.github.suqi8.coui.kmp.blur.MaterialBlendMode
import io.github.suqi8.coui.kmp.blur.MaterialBlurStyle
import io.github.suqi8.coui.kmp.blur.ViewBlurStyle
import io.github.suqi8.coui.kmp.blur.couiMaterialBlur
import io.github.suqi8.coui.kmp.blur.couiViewBlur
import io.github.suqi8.coui.kmp.effect.LocalMaterialBackdrop
import io.github.suqi8.coui.kmp.effect.LocalPopupMaterialBlur
import io.github.suqi8.coui.kmp.effect.MaterialBackdropProvider
import io.github.suqi8.coui.kmp.effect.MaterialBlurBlendMode
import io.github.suqi8.coui.kmp.effect.MaterialBlurProvider

/** Supply a sibling's recording to floating chrome; never sample a component's own layer. */
@Composable
internal fun CouiMaterialBackdrop(backdrop: AppBackdrop?, content: @Composable () -> Unit) {
    val nativeBackdrop = backdrop?.coui
    val provider = remember(nativeBackdrop) {
        nativeBackdrop?.let {
            MaterialBackdropProvider { spec, shape ->
                Modifier.couiViewBlur(
                    backdrop = it,
                    style = ViewBlurStyle(spec.blurRadiusPx, spec.layer1, spec.mode1, spec.layer2, spec.mode2),
                    shape = shape,
                )
            }
        }
    }
    CompositionLocalProvider(LocalMaterialBackdrop provides provider, content = content)
}

/** Popups render outside the page recording, so they can safely sample its backdrop. */
@Composable
internal fun CouiPopupMaterial(backdrop: AppBackdrop?, content: @Composable () -> Unit) {
    val nativeBackdrop = backdrop?.coui
    val provider = remember(nativeBackdrop) {
        nativeBackdrop?.let {
            MaterialBlurProvider { spec, shape ->
                Modifier.couiMaterialBlur(
                    backdrop = it,
                    style = MaterialBlurStyle(
                        blurRadiusPx = spec.blurRadiusPx,
                        mixColor = spec.mixColor,
                        blendColor = spec.blendColor,
                        blendMode = when (spec.blendMode) {
                            MaterialBlurBlendMode.Overlay -> MaterialBlendMode.Overlay
                            MaterialBlurBlendMode.ColorDodge -> MaterialBlendMode.ColorDodge
                            MaterialBlurBlendMode.GlowOverlay -> MaterialBlendMode.GlowOverlay
                            MaterialBlurBlendMode.GlowColorDodge -> MaterialBlendMode.GlowColorDodge
                        },
                    ),
                    shape = shape,
                )
            }
        }
    }
    CompositionLocalProvider(LocalPopupMaterialBlur provides provider, content = content)
}
