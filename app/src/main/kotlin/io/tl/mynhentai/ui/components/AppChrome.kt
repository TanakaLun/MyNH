package io.tl.mynhentai.ui.components

import androidx.compose.runtime.compositionLocalOf
import io.tl.mynhentai.data.local.SettingsHelper

/** Surface effect selected in the settings. Values match [SettingsHelper]. */
object SurfaceEffect {
    const val NONE = SettingsHelper.SURFACE_EFFECT_NONE
    const val BLUR = SettingsHelper.SURFACE_EFFECT_BLUR
    const val GLASS = SettingsHelper.SURFACE_EFFECT_GLASS
}

val LocalSurfaceEffect = compositionLocalOf { SurfaceEffect.BLUR }
