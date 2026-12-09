package io.tl.mynhentai.ui.detail

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import io.tl.mynhentai.R
import io.tl.mynhentai.data.model.MangaSummary
import io.tl.mynhentai.data.model.Tag
import io.tl.mynhentai.ui.components.AppTopBar
import io.tl.mynhentai.ui.components.AppSnackbarHost
import io.tl.mynhentai.ui.components.DownloadDialog
import io.tl.mynhentai.ui.components.NetworkErrorDialog
import io.tl.mynhentai.ui.components.TagChip
import io.tl.mynhentai.ui.components.AppDialog
import io.tl.mynhentai.ui.components.AppDialogButton
import io.tl.mynhentai.ui.components.AppIconButton
import io.tl.mynhentai.ui.components.MangaCoverPreview
import io.tl.mynhentai.ui.components.mangaCoverPreview
import io.tl.mynhentai.ui.components.mangaCoverTransition
import io.tl.mynhentai.ui.components.mangaDetailCoverTransition
import io.tl.mynhentai.ui.components.rememberMangaCoverSource
import io.tl.mynhentai.ui.components.rememberSurfaceBackdrop
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Favorites
import top.yukonga.miuix.kmp.icon.extended.FavoritesFill
import top.yukonga.miuix.kmp.icon.extended.Play
import top.yukonga.miuix.kmp.icon.extended.Link
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun DetailScreen(
    galleryId: Long,
    onBack: () -> Unit,
    onReaderClick: (Long) -> Unit,
    onTagClick: (String) -> Unit,
    onItemClick: (Long) -> Unit,
    viewModel: DetailViewModel = koinViewModel()
) {
    val preview = mangaCoverPreview(galleryId)
    val uiState by viewModel.uiState.collectAsState()
    val related by viewModel.related.collectAsState()
    val archiveAvailable by viewModel.archiveAvailable.collectAsState()
    val archiveError by viewModel.archiveError.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var blacklistTag by remember { mutableStateOf<Tag?>(null) }
    var showDownloadDialog by remember { mutableStateOf(false) }

    LaunchedEffect(galleryId) {
        viewModel.load(galleryId)
    }

    val topAppBarScrollBehavior = MiuixScrollBehavior()
    val backdrop = rememberSurfaceBackdrop()
    val scaffoldInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)

    Scaffold(
        contentWindowInsets = scaffoldInsets,
        snackbarHost = {
            AppSnackbarHost(state = snackbarHostState, scaffoldInsets = scaffoldInsets)
        },
        topBar = {
            AppTopBar(
                title = stringResource(R.string.detail),
                backdrop = backdrop,
                scrollBehavior = topAppBarScrollBehavior,
                navigationIcon = {
                    AppIconButton(
                        onClick = onBack,
                        icon = MiuixIcons.Back,
                        contentDescription = stringResource(R.string.back)
                    )
                },
                actions = {
                    AppIconButton(
                        onClick = {
                            copyMangaLink(context, galleryId)
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    context.getString(R.string.link_copied)
                                )
                            }
                        },
                        icon = MiuixIcons.Link,
                        contentDescription = stringResource(R.string.share)
                    )
                }
            )
        }
    ) { innerPadding ->
        if (blacklistTag != null) {
            AppDialog(
                show = true,
                title = stringResource(R.string.blacklist_tag),
                summary = stringResource(R.string.blacklist_tag_confirm, blacklistTag?.name ?: ""),
                backdrop = backdrop,
                onDismissRequest = { blacklistTag = null }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppDialogButton(
                        text = stringResource(R.string.blacklist),
                        onClick = {
                            blacklistTag?.let { viewModel.blacklistTag(it) }
                            blacklistTag = null
                        },
                        modifier = Modifier.weight(1f),
                        destructive = true
                    )
                    AppDialogButton(
                        text = stringResource(R.string.cancel),
                        onClick = { blacklistTag = null },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (showDownloadDialog) {
            val state = uiState
            if (state is DetailUiState.Success) {
                DownloadDialog(
                    detail = state.detail,
                    archiveAvailable = archiveAvailable,
                    backdrop = backdrop,
                    onDismiss = { showDownloadDialog = false },
                    onDownload = { filename, path ->
                        viewModel.startDownload(context, state.detail, filename, path)
                        showDownloadDialog = false
                    },
                    onArchive = { filename, format ->
                        viewModel.startArchiveDownload(context, state.detail, filename, format)
                        showDownloadDialog = false
                    },
                    onCache = {
                        viewModel.startCache(context, state.detail)
                        showDownloadDialog = false
                    }
                )
            }
        }

        val archiveFailure = archiveError
        if (archiveFailure != null) {
            AppDialog(
                show = true,
                title = stringResource(R.string.download_failed_title),
                backdrop = backdrop,
                onDismissRequest = { viewModel.consumeArchiveError() }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = buildString {
                            append(stringResource(archiveFailure.messageRes))
                            archiveFailure.detail?.takeIf { it.isNotBlank() }?.let { append(": $it") }
                        },
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                    AppDialogButton(
                        text = stringResource(R.string.close),
                        onClick = { viewModel.consumeArchiveError() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        val errorState = uiState as? DetailUiState.Error
        if (errorState != null) {
            NetworkErrorDialog(
                error = errorState.error,
                backdrop = backdrop,
                onRetry = { viewModel.load(galleryId) },
                onExit = onBack,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (backdrop != null) Modifier.layerBackdrop(backdrop)
                    else Modifier
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection)
                    .scrollEndHaptic()
                    .verticalScroll(rememberScrollState())
            ) {
                Column(
                    modifier = Modifier.padding(
                        top = innerPadding.calculateTopPadding(),
                        bottom = 12.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val detail = (uiState as? DetailUiState.Success)?.detail
                    if (detail != null || preview != null) {
                        DetailHeader(
                            galleryId = galleryId,
                            imageUrl = detail?.let { viewModel.resolveThumbnailUrl(it.cover.path) }
                                ?: preview!!.imageUrl,
                            width = detail?.cover?.width ?: preview!!.width,
                            height = detail?.cover?.height ?: preview!!.height,
                            title = detail?.let { it.title.pretty ?: it.title.english ?: "Untitled" }
                                ?: preview!!.title,
                            preview = preview,
                            pageSummary = detail?.let {
                                stringResource(R.string.pages_favorites_format, it.numPages, it.numFavorites)
                            }
                        )
                    }

                    when (val state = uiState) {
                        is DetailUiState.Loading -> {
                            if (preview != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    InfiniteProgressIndicator()
                                }
                            }
                        }

                        is DetailUiState.Success -> {
                            val detail = state.detail
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                                    modifier = Modifier
                                        .weight(1f)
                                ) {
                                    Button(
                                        onClick = { },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColorsPrimary()
                                    ) {
                                        Icon(MiuixIcons.Play, null, Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.read))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .clip(RoundedCornerShape(16.dp))
                                            .combinedClickable(
                                                onClick = { onReaderClick(detail.id) },
                                                onLongClick = { showDownloadDialog = true }
                                            )
                                    )
                                }
        
                                Button(
                                    onClick = {
                                        viewModel.toggleFavorite(detail, state.isFavorite)
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        if (state.isFavorite) MiuixIcons.FavoritesFill
                                        else MiuixIcons.Favorites,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (state.isFavorite) stringResource(R.string.favorited) else stringResource(R.string.favorite))
                                }
                            }
        
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        insideMargin = androidx.compose.foundation.layout.PaddingValues(12.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val tagsByType = detail.tags.groupBy { it.type }
                                tagsByType.forEach { (type, tags) ->
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .height(28.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(MiuixTheme.colorScheme.tertiaryContainer)
                                                .padding(horizontal = 10.dp, vertical = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = type.replaceFirstChar { it.uppercase() },
                                                style = MiuixTheme.textStyles.footnote2,
                                                color = MiuixTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                        tags.forEach { tag ->
                                            TagChip(
                                                tag = tag,
                                                onClick = {
                                                    onTagClick("${tag.type}:${tag.name}")
                                                },
                                                onLongClick = {
                                                    blacklistTag = tag
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                            
                        SmallTitle(text = stringResource(R.string.pages_preview))
                        Card(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            insideMargin = androidx.compose.foundation.layout.PaddingValues(12.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    detail.pages.take(20).chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            pair.forEach { page ->
                                                AsyncImage(
                                                    model = viewModel.resolveImageUrl(page.path),
                                                    contentDescription = "Page ${page.number}",
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(
                                                            if (page.width > 0) page.width.toFloat() / page.height
                                                            else 0.7f
                                                        )
                                                        .clip(RoundedCornerShape(12.dp)),
                                                        contentScale = ContentScale.Crop
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                        if (related.isNotEmpty()) {
                            SmallTitle(text = stringResource(R.string.related_galleries))
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp),
                                insideMargin = PaddingValues(12.dp)
                            ) {
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(related, key = { it.id }) { item ->
                                        RelatedMangaItem(
                                            manga = item,
                                            imageUrl = viewModel.resolveThumbnailUrl(item.thumbnail),
                                            onClick = { onItemClick(item.id) }
                                        )
                                    }
                                }
                            }
                        }
                        }

                        is DetailUiState.Error -> Unit
                    }
                }
            }
            if (uiState is DetailUiState.Loading && preview == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    InfiniteProgressIndicator()
                }
            }
        }
    }
}

@Composable
private fun DetailHeader(
    galleryId: Long,
    imageUrl: String,
    width: Int,
    height: Int,
    title: String,
    preview: MangaCoverPreview?,
    pageSummary: String?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AsyncImage(
            model = imageUrl,
            placeholder = preview?.painter,
            contentDescription = title,
            modifier = Modifier
                .width(120.dp)
                .aspectRatio(if (width > 0 && height > 0) width.toFloat() / height else 0.7f)
                .mangaDetailCoverTransition(galleryId)
                .clip(RoundedCornerShape(12.dp)),
            contentScale = ContentScale.Crop
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.title3
            )
            if (pageSummary != null) {
                Text(
                    text = pageSummary,
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
        }
    }
}

@Composable
private fun RelatedMangaItem(
    manga: MangaSummary,
    imageUrl: String,
    onClick: () -> Unit,
) {
    val source = rememberMangaCoverSource(
        galleryId = manga.id,
        imageUrl = imageUrl,
        width = manga.thumbnailWidth,
        height = manga.thumbnailHeight,
        title = manga.englishTitle ?: manga.japaneseTitle ?: stringResource(R.string.untitled)
    )
    Column(
        modifier = Modifier
            .width(104.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable {
                source.prepare()
                onClick()
            }
    ) {
        AsyncImage(
            model = imageUrl,
            contentDescription = manga.englishTitle ?: manga.japaneseTitle,
            contentScale = ContentScale.Crop,
            onSuccess = source::onSuccess,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(
                    if (manga.thumbnailWidth > 0 && manga.thumbnailHeight > 0) {
                        manga.thumbnailWidth.toFloat() / manga.thumbnailHeight
                    } else {
                        0.7f
                    }
                )
                .mangaCoverTransition(source)
                .clip(RoundedCornerShape(12.dp))
        )
        Text(
            text = manga.englishTitle ?: manga.japaneseTitle ?: "",
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurface,
            maxLines = 2,
            modifier = Modifier.padding(top = 4.dp, start = 2.dp, end = 2.dp)
        )
    }
}

private fun copyMangaLink(context: Context, galleryId: Long) {
    val url = "https://nhentai.net/g/$galleryId/"
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("nhentai", url))
}
