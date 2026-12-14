package io.tl.mynhentai.ui.history

import io.tl.mynhentai.ui.appkit.AppScaffold
import io.tl.mynhentai.ui.appkit.AppText
import io.tl.mynhentai.ui.appkit.AppTheme
import io.tl.mynhentai.ui.appkit.AppTopBar
import io.tl.mynhentai.ui.appkit.appLayerBackdrop
import io.tl.mynhentai.ui.appkit.appScrollEndHaptic
import io.tl.mynhentai.ui.appkit.rememberAppBackdrop
import io.tl.mynhentai.ui.appkit.rememberAppOverscrollEffect
import io.tl.mynhentai.ui.appkit.rememberAppScrollBehavior

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.overscroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.tl.mynhentai.R
import io.tl.mynhentai.data.model.MangaSummary
import io.tl.mynhentai.ui.components.MangaListItem
import io.tl.mynhentai.ui.components.SelectionToolbar
import org.koin.androidx.compose.koinViewModel

@Composable
fun HistoryScreen(
    onItemClick: (Long) -> Unit,
    bottomNavPadding: Dp = 0.dp,
    viewModel: HistoryViewModel = koinViewModel()
) {
    val history by viewModel.history.collectAsState()
    val listState = rememberLazyListState()

    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }

    val topAppBarScrollBehavior = rememberAppScrollBehavior()
    val backdrop = rememberAppBackdrop()

    AppScaffold(
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            AppTopBar(
                title = if (selectionMode) "Selected ${selectedIds.size}" else stringResource(R.string.history),
                backdrop = backdrop,
                scrollBehavior = topAppBarScrollBehavior,
            )
        },
        floatingToolbar = {
            SelectionToolbar(
                visible = selectionMode,
                selectedCount = selectedIds.size,
                onConfirm = {
                    viewModel.removeHistoryByIds(selectedIds.toList())
                    selectionMode = false
                    selectedIds = emptySet()
                },
                onCancel = {
                    selectionMode = false
                    selectedIds = emptySet()
                },
                bottomPadding = bottomNavPadding
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (backdrop != null) Modifier.appLayerBackdrop(backdrop)
                    else Modifier
                )
        ) {
            if (history.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    AppText(
                        text = stringResource(R.string.no_history),
                        style = AppTheme.textStyles.body1,
                        color = AppTheme.colors.onSurfaceVariantSummary
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .overscroll(rememberAppOverscrollEffect())
                        .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection)
                        .appScrollEndHaptic(),
                    contentPadding = PaddingValues(
                        top = innerPadding.calculateTopPadding() + 8.dp,
                        start = 12.dp,
                        end = 12.dp,
                        bottom = innerPadding.calculateBottomPadding() + bottomNavPadding + 8.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(history, key = { it.id }) { item ->
                        MangaListItem(
                            manga = MangaSummary(
                                id = item.id,
                                mediaId = "",
                                englishTitle = item.title,
                                thumbnail = item.thumbnail,
                                thumbnailWidth = item.thumbnailWidth,
                                thumbnailHeight = item.thumbnailHeight,
                                numPages = item.numPages
                            ),
                            imageUrl = viewModel.resolveThumbnailUrl(item.thumbnail),
                            onItemClick = {
                                if (selectionMode) {
                                    selectedIds = if (item.id in selectedIds) {
                                        selectedIds - item.id
                                    } else {
                                        selectedIds + item.id
                                    }
                                    if (selectedIds.isEmpty()) {
                                        selectionMode = false
                                    }
                                } else {
                                    onItemClick(item.id)
                                }
                            },
                            onLongClick = {
                                selectionMode = true
                                selectedIds = setOf(item.id)
                            },
                            isSelected = item.id in selectedIds
                        )
                    }
                }
            }
        }
    }
}
