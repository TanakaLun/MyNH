package io.tl.mynhentai.ui.search

import io.tl.mynhentai.ui.appkit.AppDropdownEntry
import io.tl.mynhentai.ui.appkit.AppDropdownItem
import io.tl.mynhentai.ui.appkit.AppIconButton
import io.tl.mynhentai.ui.appkit.AppIcons
import io.tl.mynhentai.ui.appkit.AppInfiniteProgressIndicator
import io.tl.mynhentai.ui.appkit.AppMenuOverlay
import io.tl.mynhentai.ui.appkit.AppMenuTrigger
import io.tl.mynhentai.ui.appkit.AppScaffold
import io.tl.mynhentai.ui.appkit.AppTopBar
import io.tl.mynhentai.ui.appkit.appLayerBackdrop
import io.tl.mynhentai.ui.appkit.appScrollEndHaptic
import io.tl.mynhentai.ui.appkit.rememberAppBackdrop
import io.tl.mynhentai.ui.appkit.rememberAppMenuState
import io.tl.mynhentai.ui.appkit.rememberAppScrollBehavior

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.tl.mynhentai.R
import io.tl.mynhentai.ui.components.MangaListItem
import io.tl.mynhentai.ui.components.NetworkErrorDialog
import org.koin.androidx.compose.koinViewModel

private val sortOptions = listOf("date", "popular", "popular-week", "popular-today")

@Composable
private fun sortOptionLabel(option: String): String {
    return when (option) {
        "popular" -> stringResource(R.string.sort_popular)
        "popular-today" -> stringResource(R.string.sort_popular_today)
        "popular-week" -> stringResource(R.string.sort_popular_week)
        "date" -> stringResource(R.string.sort_date)
        else -> option
    }
}

@Composable
fun SearchResultsScreen(
    query: String,
    onBack: () -> Unit,
    onItemClick: (Long) -> Unit,
    viewModel: SearchResultsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val currentSort by viewModel.currentSort.collectAsState()
    val listState = rememberLazyListState()
    val topAppBarScrollBehavior = rememberAppScrollBehavior()
    val backdrop = rememberAppBackdrop()

    LaunchedEffect(query) {
        viewModel.search(query)
    }

    val errorState = uiState as? SearchUiState.Error
    if (errorState != null) {
        NetworkErrorDialog(
            error = errorState.error,
            onRetry = { viewModel.search(query) },
            onExit = onBack,
            backdrop = backdrop,
        )
    }

    val sortLabels = sortOptions.map { sortOptionLabel(it) }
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

    val menuState = rememberAppMenuState()
    Box(modifier = Modifier.fillMaxSize()) {
    AppScaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.search_results),
                backdrop = backdrop,
                scrollBehavior = topAppBarScrollBehavior,
                navigationIcon = {
                    AppIconButton(
                        onClick = onBack,
                        icon = AppIcons.Back,
                        contentDescription = stringResource(R.string.back)
                    )
                },
                actions = {
                    AppMenuTrigger(
                        state = menuState,
                        backdrop = backdrop,
                        entries = sortMenuEntries,
                        icon = AppIcons.Filter,
                        contentDescription = stringResource(R.string.sort),
                    )
                }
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
            when (val state = uiState) {
                is SearchUiState.Idle, is SearchUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        AppInfiniteProgressIndicator()
                    }
                }

                is SearchUiState.Success -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection)
                            .appScrollEndHaptic(),
                        contentPadding = PaddingValues(
                            top = innerPadding.calculateTopPadding() + 8.dp,
                            start = 12.dp,
                            end = 12.dp,
                            bottom = innerPadding.calculateBottomPadding() + 8.dp
                        ),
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

                is SearchUiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
    AppMenuOverlay(
        state = menuState,
        entries = sortMenuEntries,
        icon = AppIcons.Filter,
        backdrop = backdrop,
    )
    }
}
