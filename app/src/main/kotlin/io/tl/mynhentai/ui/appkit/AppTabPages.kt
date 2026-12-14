package io.tl.mynhentai.ui.appkit

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.distinctUntilChanged

/** COUI segmented tabs page horizontally; MiuiX keeps its existing page layout. */
@Composable
fun AppTabPages(
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    pageCount: Int,
    content: @Composable (Int) -> Unit,
) {
    if (LocalUiStyle.current == UiStyle.COUI) {
        val pager = rememberPagerState(initialPage = selectedIndex, pageCount = { pageCount })
        val latestOnSelected = rememberUpdatedState(onSelected)
        LaunchedEffect(selectedIndex) {
            if (pager.currentPage != selectedIndex) pager.animateScrollToPage(selectedIndex)
        }
        LaunchedEffect(pager) {
            snapshotFlow { pager.settledPage }
                .distinctUntilChanged()
                .drop(1)
                .collect { latestOnSelected.value(it) }
        }
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize(), key = { it }) { page ->
            content(page)
        }
    } else {
        content(selectedIndex)
    }
}
