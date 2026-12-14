package io.tl.mynhentai.ui.home

import io.tl.mynhentai.ui.appkit.AppDropdownEntry
import io.tl.mynhentai.ui.appkit.AppDropdownItem
import io.tl.mynhentai.ui.appkit.AppFloatingToolbar
import io.tl.mynhentai.ui.appkit.AppIcon
import io.tl.mynhentai.ui.appkit.AppIconButton
import io.tl.mynhentai.ui.appkit.AppIcons
import io.tl.mynhentai.ui.appkit.AppInfiniteProgressIndicator
import io.tl.mynhentai.ui.appkit.AppMenuOverlay
import io.tl.mynhentai.ui.appkit.AppMenuTrigger
import io.tl.mynhentai.ui.appkit.AppPullToRefresh
import io.tl.mynhentai.ui.appkit.AppScaffold
import io.tl.mynhentai.ui.appkit.AppText
import io.tl.mynhentai.ui.appkit.AppTheme
import io.tl.mynhentai.ui.appkit.AppTopBar
import io.tl.mynhentai.ui.appkit.appLayerBackdrop
import io.tl.mynhentai.ui.appkit.appScrollEndHaptic
import io.tl.mynhentai.ui.appkit.rememberAppBackdrop
import io.tl.mynhentai.ui.appkit.rememberAppMenuState
import io.tl.mynhentai.ui.appkit.rememberAppOverscrollEffect
import io.tl.mynhentai.ui.appkit.rememberAppPullToRefreshState
import io.tl.mynhentai.ui.appkit.rememberAppScrollBehavior

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.tl.mynhentai.R
import io.tl.mynhentai.ui.components.MangaListItem
import io.tl.mynhentai.ui.components.NetworkErrorDialog
import org.koin.androidx.compose.koinViewModel

private val sortOptions = listOf("popular", "popular-today", "popular-week")

@Composable
private fun sortOptionLabel(option: String): String {
    return when (option) {
        "popular" -> stringResource(R.string.sort_popular)
        "popular-today" -> stringResource(R.string.sort_popular_today)
        "popular-week" -> stringResource(R.string.sort_popular_week)
        else -> option
    }
}

@Composable
fun HomeScreen(
    onSearchClick: () -> Unit,
    onItemClick: (Long) -> Unit,
    bottomNavPadding: Dp = 0.dp,
    viewModel: HomeViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val currentSort by viewModel.currentSort.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val listState = rememberLazyListState()
    val pullToRefreshState = rememberAppPullToRefreshState()
    val refreshTexts = listOf(
        stringResource(R.string.pull_down_to_refresh),
        stringResource(R.string.release_to_refresh),
        stringResource(R.string.refreshing),
        stringResource(R.string.refresh_successfully)
    )
    val topAppBarScrollBehavior = rememberAppScrollBehavior()

    val sortLabels = sortOptions.map { sortOptionLabel(it) }
    val backdrop = rememberAppBackdrop()

    val sortMenuEntries = remember(currentSort) {
        listOf(
            AppDropdownEntry(
                items = sortOptions.mapIndexed { index, option ->
                    AppDropdownItem(
                        text = sortLabels[index],
                        selected = option == currentSort,
                        onClick = { viewModel.setSort(option) }
                    )
                }
            )
        )
    }

    val errorState = uiState as? HomeUiState.Error
    var errorDismissed by remember(errorState) { mutableStateOf(false) }
    if (errorState != null && !errorDismissed) {
        NetworkErrorDialog(
            error = errorState.error,
            onRetry = { viewModel.retry() },
            onExit = { errorDismissed = true },
            backdrop = backdrop,
        )
    }

    val menuState = rememberAppMenuState()
    Box(modifier = Modifier.fillMaxSize()) {
    AppScaffold(
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.browse),
                backdrop = backdrop,
                scrollBehavior = topAppBarScrollBehavior,
                actions = {
                    AppMenuTrigger(
                        state = menuState,
                        backdrop = backdrop,
                        entries = sortMenuEntries,
                        icon = AppIcons.Sort,
                        contentDescription = "Sort",
                    )
                    AppIconButton(
                        onClick = onSearchClick,
                        icon = AppIcons.Search,
                        contentDescription = "Search"
                    )
                }
            )
        },
        floatingToolbar = {
            val state = uiState as? HomeUiState.Success
            if (state != null) {
                AppFloatingToolbar(
                    backdrop = backdrop,
                    modifier = Modifier
                        .padding(bottom = bottomNavPadding)
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIconButton(
                            onClick = { viewModel.previousPage() },
                            modifier = Modifier.size(32.dp)
                        ) {
                            AppIcon(
                                AppIcons.ChevronBackward,
                                contentDescription = stringResource(R.string.previous_page),
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        AppText(
                            text = "${state.currentPage} / ${state.numPages}",
                            style = AppTheme.textStyles.body1,
                            color = AppTheme.colors.onSurfaceVariantSummary,
                        )

                        AppIconButton(
                            onClick = { viewModel.nextPage() },
                            modifier = Modifier.size(32.dp)
                        ) {
                            AppIcon(
                                AppIcons.ChevronForward,
                                contentDescription = stringResource(R.string.next_page),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            Modifier
                .fillMaxSize()
                .then(
                    if (backdrop != null) Modifier.appLayerBackdrop(backdrop)
                    else Modifier
                )
        ) {
            when (val state = uiState) {
                is HomeUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        AppInfiniteProgressIndicator()
                    }
                }

                is HomeUiState.Success -> {
                    val contentPadding = PaddingValues(
                        start = 12.dp, end = 12.dp,
                        top = innerPadding.calculateTopPadding() + 8.dp,
                        bottom = innerPadding.calculateBottomPadding() + bottomNavPadding + 80.dp
                    )
                    AppPullToRefresh(
                        isRefreshing = isRefreshing,
                        onRefresh = { viewModel.refresh() },
                        pullToRefreshState = pullToRefreshState,
                        topAppBarScrollBehavior = topAppBarScrollBehavior,
                        refreshTexts = refreshTexts,
                        contentPadding = contentPadding
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .overscroll(rememberAppOverscrollEffect())
                                .appScrollEndHaptic(),
                            contentPadding = contentPadding,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.items, key = { it.id }) { manga ->
                                MangaListItem(
                                    manga = manga,
                                    imageUrl = viewModel.resolveThumbnailUrl(manga.thumbnail),
                                    onItemClick = { onItemClick(manga.id) }
                                )
                            }
                        }
                    }


                }

                is HomeUiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
    AppMenuOverlay(
        state = menuState,
        entries = sortMenuEntries,
        icon = AppIcons.Sort,
        backdrop = backdrop,
    )
    }
}
