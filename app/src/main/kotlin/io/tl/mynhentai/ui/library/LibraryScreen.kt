package io.tl.mynhentai.ui.library

import io.tl.mynhentai.ui.appkit.AppIconButton
import io.tl.mynhentai.ui.appkit.AppIcons
import io.tl.mynhentai.ui.appkit.AppScaffold
import io.tl.mynhentai.ui.appkit.AppSnackbarHostState
import io.tl.mynhentai.ui.appkit.AppSegmentedTabRow
import io.tl.mynhentai.ui.appkit.AppText
import io.tl.mynhentai.ui.appkit.AppTheme
import io.tl.mynhentai.ui.appkit.AppTopBar
import io.tl.mynhentai.ui.appkit.appLayerBackdrop
import io.tl.mynhentai.ui.appkit.appScrollEndHaptic
import io.tl.mynhentai.ui.appkit.rememberAppBackdrop
import io.tl.mynhentai.ui.appkit.rememberAppFlatBackdrop
import io.tl.mynhentai.ui.appkit.rememberAppOverscrollEffect
import io.tl.mynhentai.ui.appkit.rememberAppScrollBehavior

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.overscroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.tl.mynhentai.R
import io.tl.mynhentai.data.model.MangaSummary
import io.tl.mynhentai.ui.components.AppSnackbarHost
import io.tl.mynhentai.ui.components.MangaListItem
import io.tl.mynhentai.ui.components.SelectionToolbar
import org.koin.androidx.compose.koinViewModel

@Composable
fun LibraryScreen(
    onItemClick: (Long) -> Unit,
    bottomNavPadding: Dp = 0.dp,
    viewModel: LibraryViewModel = koinViewModel()
) {
    val favorites by viewModel.favorites.collectAsState()
    val downloaded by viewModel.downloaded.collectAsState()
    val bound by viewModel.bound.collectAsState()
    val syncing by viewModel.syncing.collectAsState()
    val syncMessage by viewModel.syncMessage.collectAsState()
    val randomGallery by viewModel.randomGallery.collectAsState()
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val density = LocalDensity.current
    var selectionToolbarHeight by remember { mutableStateOf(0.dp) }
    val snackbarHostState = remember { AppSnackbarHostState() }

    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var downloadedTab by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.syncIfStale()
    }
    LaunchedEffect(randomGallery) {
        randomGallery?.let {
            viewModel.consumeRandomGallery()
            onItemClick(it)
        }
    }
    LaunchedEffect(syncMessage) {
        syncMessage?.let {
            snackbarHostState.showSnackbar(context.getString(it))
            viewModel.consumeSyncMessage()
        }
    }

    val topAppBarScrollBehavior = rememberAppScrollBehavior()
    val backdrop = rememberAppBackdrop()
    val tabBackdrop = rememberAppFlatBackdrop(AppTheme.colors.surface)

    AppScaffold(
        contentWindowInsets = WindowInsets(0.dp),
        snackbarHost = {
            AppSnackbarHost(
                state = snackbarHostState,
                bottomClearance = bottomNavPadding,
                scaffoldBottomClearance = selectionToolbarHeight,
            )
        },
        topBar = {
            AppTopBar(
                title = if (selectionMode) stringResource(R.string.selected_count, selectedIds.size)
                    else stringResource(if (downloadedTab) R.string.offline_downloaded else R.string.favorites),
                backdrop = backdrop,
                scrollBehavior = topAppBarScrollBehavior,
                actions = {
                    if (selectionMode && downloadedTab) {
                        AppIconButton(
                            onClick = {
                                selectedIds.forEach { viewModel.deleteOffline(context.applicationContext, it) }
                                selectionMode = false
                                selectedIds = emptySet()
                            },
                            icon = AppIcons.Delete,
                            contentDescription = stringResource(R.string.delete),
                        )
                        AppIconButton(
                            onClick = {
                                selectionMode = false
                                selectedIds = emptySet()
                            },
                            icon = AppIcons.Close,
                            contentDescription = stringResource(R.string.cancel),
                        )
                    } else if (bound && !downloadedTab) {
                        AppIconButton(
                            onClick = { viewModel.syncNow() },
                            icon = AppIcons.Refresh,
                            contentDescription = stringResource(R.string.account_sync_now)
                        )
                        AppIconButton(
                            onClick = { viewModel.randomFavorite() },
                            icon = AppIcons.Favorites,
                            contentDescription = stringResource(R.string.account_random_favorite)
                        )
                    }
                },
                bottomContent = {
                    AppSegmentedTabRow(
                        tabs = listOf(stringResource(R.string.favorites), stringResource(R.string.offline_downloaded)),
                        selectedIndex = if (downloadedTab) 1 else 0,
                        onSelect = { index ->
                            downloadedTab = index == 1
                            selectionMode = false
                            selectedIds = emptySet()
                        },
                        backdrop = tabBackdrop,
                        modifier = Modifier.padding(horizontal = 16.dp).padding(top = 6.dp, bottom = 12.dp),
                    )
                }
            )
        },
        floatingToolbar = {
            Box(Modifier.onSizeChanged { selectionToolbarHeight = with(density) { it.height.toDp() } }) {
                SelectionToolbar(
                    visible = selectionMode && !downloadedTab,
                    selectedCount = selectedIds.size,
                    onConfirm = {
                        viewModel.removeFavoritesByIds(selectedIds.toList())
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
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection)
                .then(if (backdrop != null) Modifier.appLayerBackdrop(backdrop) else Modifier)
                .then(Modifier.appLayerBackdrop(tabBackdrop))
        ) {
            io.tl.mynhentai.ui.appkit.AppTabPages(
                selectedIndex = if (downloadedTab) 1 else 0,
                onSelected = { index ->
                    downloadedTab = index == 1
                    selectionMode = false
                    selectedIds = emptySet()
                },
                pageCount = 2,
            ) { page ->
                if (page == 1) {
                    if (downloaded.isEmpty()) {
                        Box(
                            Modifier.fillMaxSize().padding(top = innerPadding.calculateTopPadding()),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppText(
                                text = stringResource(R.string.offline_empty),
                                color = AppTheme.colors.onSurfaceVariantSummary
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 12.dp, end = 12.dp, top = innerPadding.calculateTopPadding() + 8.dp,
                                bottom = innerPadding.calculateBottomPadding() + bottomNavPadding + 8.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(downloaded, key = { it.detail.id }) { gallery ->
                                val detail = gallery.detail
                                Column {
                                    MangaListItem(
                                        manga = MangaSummary(
                                            id = detail.id,
                                            mediaId = detail.mediaId,
                                            englishTitle = detail.title.pretty ?: detail.title.english,
                                            japaneseTitle = detail.title.japanese,
                                            thumbnail = detail.cover.path,
                                            thumbnailWidth = detail.cover.width,
                                            thumbnailHeight = detail.cover.height,
                                            numPages = gallery.totalPages
                                        ),
                                        imageUrl = viewModel.resolveThumbnailUrl(gallery.coverPath),
                                        onItemClick = {
                                            if (selectionMode) {
                                                selectedIds = if (detail.id in selectedIds) selectedIds - detail.id else selectedIds + detail.id
                                                if (selectedIds.isEmpty()) selectionMode = false
                                            } else {
                                                onItemClick(detail.id)
                                            }
                                        },
                                        onLongClick = {
                                            selectionMode = true
                                            selectedIds = setOf(detail.id)
                                        },
                                        isSelected = detail.id in selectedIds,
                                    )
                                    AppText(
                                        text = stringResource(
                                            if (gallery.isComplete) R.string.offline_complete else R.string.offline_partial,
                                            gallery.cachedPages, gallery.totalPages
                                        ),
                                        modifier = Modifier.padding(start = 8.dp),
                                        color = AppTheme.colors.onSurfaceVariantSummary
                                    )
                                }
                            }
                        }
                    }
                } else {
                if (favorites.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(top = innerPadding.calculateTopPadding()),
                        contentAlignment = Alignment.Center
                    ) {
                        AppText(
                            text = stringResource(R.string.no_favorites),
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
                            .appScrollEndHaptic(),
                        contentPadding = PaddingValues(
                            top = innerPadding.calculateTopPadding() + 8.dp,
                            start = 12.dp,
                            end = 12.dp,
                            bottom = innerPadding.calculateBottomPadding() + bottomNavPadding + 8.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(favorites, key = { it.id }) { fav ->
                            MangaListItem(
                                manga = MangaSummary(
                                    id = fav.id,
                                    mediaId = "",
                                    englishTitle = fav.title,
                                    thumbnail = fav.thumbnail,
                                    thumbnailWidth = fav.thumbnailWidth,
                                    thumbnailHeight = fav.thumbnailHeight,
                                    numPages = fav.numPages
                                ),
                                imageUrl = viewModel.resolveThumbnailUrl(fav.thumbnail),
                                onItemClick = {
                                    if (selectionMode) {
                                        selectedIds = if (fav.id in selectedIds) {
                                            selectedIds - fav.id
                                        } else {
                                            selectedIds + fav.id
                                        }
                                        if (selectedIds.isEmpty()) {
                                            selectionMode = false
                                        }
                                    } else {
                                        onItemClick(fav.id)
                                    }
                                },
                                onLongClick = {
                                    selectionMode = true
                                    selectedIds = setOf(fav.id)
                                },
                                isSelected = fav.id in selectedIds
                            )
                        }
                    }
                }
                }
            }
        }
    }
}
