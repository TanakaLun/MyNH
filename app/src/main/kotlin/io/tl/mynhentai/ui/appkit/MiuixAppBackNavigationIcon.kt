// Copyright 2025, compose-miuix-ui contributors
// SPDX-License-Identifier: Apache-2.0
// Adapted from the Miuix example BackNavigationIcon using this release's vector icons.

package io.tl.mynhentai.ui.appkit

import io.tl.mynhentai.ui.components.LocalSurfaceEffect
import io.tl.mynhentai.ui.components.SurfaceEffect
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.tl.mynhentai.R
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun MiuixAppBackNavigationIcon(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val glassStyle = LocalSurfaceEffect.current == SurfaceEffect.GLASS
    val layoutDirection = LocalLayoutDirection.current
    val icon: @Composable () -> Unit = {
        Icon(
            imageVector = if (glassStyle) MiuixIcons.ChevronBackward else MiuixIcons.Back,
            contentDescription = stringResource(R.string.back),
            tint = if (glassStyle) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onBackground,
            modifier = Modifier.size(if (glassStyle) 28.dp else 24.dp)
                .graphicsLayer {
                    if (layoutDirection == LayoutDirection.Rtl) scaleX = -1f
                }
        )
    }
    if (glassStyle) {
        GlassIconButton(onClick = onClick, modifier = modifier, content = icon)
    } else {
        IconButton(onClick = onClick, modifier = modifier, content = icon)
    }
}
