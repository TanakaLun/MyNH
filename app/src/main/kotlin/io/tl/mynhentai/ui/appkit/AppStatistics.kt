package io.tl.mynhentai.ui.appkit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

@Composable
fun rememberAppFlatBackdrop(color: Color): AppBackdrop = when (LocalUiStyle.current) {
    UiStyle.MIUIX -> {
        val backdrop = top.yukonga.miuix.kmp.blur.rememberLayerBackdrop { drawRect(color) }
        remember(backdrop) { AppBackdrop(miuix = backdrop) }
    }
    UiStyle.COUI -> {
        val backdrop = io.github.suqi8.coui.kmp.blur.rememberLayerBackdrop { drawRect(color) }
        remember(backdrop) { AppBackdrop(coui = backdrop) }
    }
}

@Composable
fun AppSegmentedTabRow(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: AppBackdrop,
    modifier: Modifier = Modifier,
    surfaceAlpha: Float = 1f,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow(
            tabs = tabs, selectedIndex = selectedIndex, onSelect = onSelect,
            backdrop = requireNotNull(backdrop.miuix), modifier = modifier, surfaceAlpha = surfaceAlpha,
        )
        UiStyle.COUI -> io.github.suqi8.coui.kmp.basic.TabRowWithContour(
            tabs, selectedIndex, onSelect, modifier,
            height = io.github.suqi8.coui.kmp.basic.TabRowDefaults.TabRowWithContourTinyHeight,
            cornerRadius = io.github.suqi8.coui.kmp.basic.TabRowDefaults.TabRowWithContourTinyCornerRadius,
            contourPadding = io.github.suqi8.coui.kmp.basic.TabRowDefaults.TabRowWithContourTinyPadding,
        )
    }
}
