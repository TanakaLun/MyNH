package io.tl.mynhentai.ui.components

import io.tl.mynhentai.ui.appkit.AppBottomSheet
import io.tl.mynhentai.ui.appkit.AppDialog
import io.tl.mynhentai.ui.appkit.AppDialogButton
import io.tl.mynhentai.ui.appkit.AppFloatingActionButton
import io.tl.mynhentai.ui.appkit.AppIcon
import io.tl.mynhentai.ui.appkit.AppIconButton
import io.tl.mynhentai.ui.appkit.AppIcons
import io.tl.mynhentai.ui.appkit.AppPopupHost
import io.tl.mynhentai.ui.appkit.AppSnackbarHostState
import io.tl.mynhentai.ui.appkit.AppText
import io.tl.mynhentai.ui.appkit.AppTheme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import io.tl.mynhentai.R
import io.tl.mynhentai.data.local.DownloadError
import io.tl.mynhentai.data.local.DownloadKind
import io.tl.mynhentai.data.local.DownloadStateHolder
import io.tl.mynhentai.data.local.DownloadStatus
import io.tl.mynhentai.data.model.MangaSummary
import org.koin.compose.koinInject

/**
 * App-wide download overlays: hosts root dialogs ([AppPopupHost]) and the Snackbar that
 * reports finished tasks while the app is in the foreground. Wraps the whole navigation graph.
 */
@Composable
fun DownloadOverlayRoot(
    bottomClearance: Dp = 0.dp,
    showQueueFab: Boolean = true,
    content: @Composable () -> Unit,
) {
    val holder: DownloadStateHolder = koinInject()
    val context = LocalContext.current.applicationContext
    val snackbarHostState = remember { AppSnackbarHostState() }
    val tasks by holder.tasks.collectAsState()
    var showQueue by remember { mutableStateOf(false) }
    val overlayBottomClearance = appBottomClearance(bottomClearance)

    LaunchedEffect(holder) {
        holder.completions.collect { event ->
            val message = context.getString(
                if (event.kind == DownloadKind.CACHE) {
                    R.string.toast_cache_finished
                } else {
                    R.string.toast_download_finished
                },
                event.title,
            )
            snackbarHostState.showSnackbar(message = message)
        }
    }

    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    Box(modifier = Modifier.fillMaxSize()) {
        content()
        if (showQueueFab && tasks.isNotEmpty() && !showQueue) {
            Box(
                modifier = Modifier.align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = overlayBottomClearance + 12.dp),
            ) {
                AppFloatingActionButton(
                    onClick = { showQueue = true },
                    modifier = Modifier.size(56.dp),
                ) {
                    AppIcon(
                        imageVector = AppIcons.Recent,
                        contentDescription = stringResource(R.string.download_queue),
                    )
                }
                if (tasks.size > 1) {
                    Box(
                        modifier = Modifier.align(Alignment.TopEnd)
                            .background(AppTheme.colors.errorContainer, CircleShape)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        AppText(
                            text = tasks.size.toString(),
                            color = AppTheme.colors.onErrorContainer,
                            style = AppTheme.textStyles.footnote2,
                        )
                    }
                }
            }
        }
        AppPopupHost()
        AppSnackbarHost(
            state = snackbarHostState,
            bottomClearance = bottomClearance,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
    DownloadRetryDialog(holder = holder, onRetry = { DownloadService.retry(context, it.taskId) })

    val selectedTasks = tasks.filter { it.id in selectedIds }
    val hasResumable = selectedTasks.any { it.resumable }
    val hasFinished = selectedTasks.any { !it.resumable }
    AppBottomSheet(
        show = showQueue,
        title = if (selectedIds.isEmpty()) stringResource(R.string.download_queue)
        else stringResource(R.string.selected_count, selectedIds.size),
        backdrop = null,
        handlePanel = true,
        enableWindowDim = false,
        enablePullUp = false,
        onDismissRequest = {
            if (selectedIds.isNotEmpty()) selectedIds = emptySet() else showQueue = false
        },
        startAction = if (selectedIds.isEmpty()) null else {
            {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (hasResumable) AppIconButton(
                        onClick = {
                            selectedTasks.filter { it.resumable }.forEach { DownloadService.cancel(context, it.id) }
                            selectedIds = emptySet()
                        },
                        icon = AppIcons.Close,
                        contentDescription = stringResource(R.string.cancel),
                    )
                    if (hasFinished) AppIconButton(
                        onClick = {
                            selectedTasks.filter { !it.resumable }.forEach { DownloadService.remove(context, it.id) }
                            selectedIds = emptySet()
                        },
                        icon = AppIcons.Delete,
                        contentDescription = stringResource(R.string.delete),
                    )
                    if (selectedTasks.any { it.status == DownloadStatus.FAILED || it.status == DownloadStatus.CANCELLED }) AppIconButton(
                        onClick = {
                            selectedTasks.filter { it.status == DownloadStatus.FAILED || it.status == DownloadStatus.CANCELLED }
                                .forEach { DownloadService.retry(context, it.id) }
                            selectedIds = emptySet()
                        },
                        icon = AppIcons.Refresh,
                        contentDescription = stringResource(R.string.retry),
                    )
                }
            }
        },
        endAction = {
            AppIconButton(
                onClick = {
                    if (selectedIds.isNotEmpty()) selectedIds = emptySet() else showQueue = false
                },
                icon = AppIcons.Close,
                contentDescription = stringResource(R.string.close),
            )
        },
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(tasks, key = { it.id }) { task ->
                val selected = task.id in selectedIds
                val manga = MangaSummary(
                    id = task.galleryId,
                    mediaId = task.galleryId.toString(),
                    englishTitle = task.title,
                    thumbnail = task.thumbnail,
                    thumbnailWidth = task.thumbnailWidth,
                    thumbnailHeight = task.thumbnailHeight,
                    numPages = task.pages.size,
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    MangaListItem(
                        manga = manga,
                        imageUrl = task.thumbnail,
                        onItemClick = {
                            if (selectedIds.isNotEmpty()) {
                                selectedIds = if (selected) selectedIds - task.id else selectedIds + task.id
                            }
                        },
                        onLongClick = { selectedIds = selectedIds + task.id },
                        isSelected = selected,
                        enableCoverTransition = false,
                        compactSelectionIndicator = true,
                    )
                    val kind = stringResource(when (task.kind) {
                        DownloadKind.CACHE -> R.string.cache_download
                        DownloadKind.DOWNLOAD -> R.string.download_pages_zip
                        DownloadKind.ARCHIVE -> if (task.archiveFormat == "zip") R.string.download_as_zip else R.string.download_as_cbz
                    })
                    val status = stringResource(when (task.status) {
                        DownloadStatus.QUEUED -> R.string.download_queued
                        DownloadStatus.RUNNING -> R.string.download_running
                        DownloadStatus.FAILED -> R.string.download_failed_title
                        DownloadStatus.COMPLETED -> R.string.download_completed
                        DownloadStatus.CANCELLED -> R.string.download_cancelled
                    })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppText("$kind · $status", color = AppTheme.colors.onSurfaceVariantSummary, modifier = Modifier.weight(1f))
                        if (task.pages.isNotEmpty()) {
                            AppText(
                                stringResource(R.string.notification_pages_progress, task.completedPages, task.pages.size),
                                color = AppTheme.colors.onSurfaceVariantSummary,
                            )
                        }
                    }
                    if (task.restored && task.resumable) AppText(stringResource(R.string.download_restored))
                    task.error?.let { AppText(it, color = AppTheme.colors.onSurfaceVariantSummary, maxLines = 2) }
                }
            }
        }
    }
}

@Composable
private fun DownloadRetryDialog(holder: DownloadStateHolder, onRetry: (DownloadError) -> Unit) {
    val errors by holder.errors.collectAsState()
    val error = errors.firstOrNull() ?: return

    AppDialog(
        show = true,
        title = stringResource(
            if (error.kind == DownloadKind.CACHE) {
                R.string.cache_failed_title
            } else {
                R.string.download_failed_title
            }
        ),
        summary = stringResource(R.string.download_failed_body, error.message),
        backdrop = null,
        renderInRootScaffold = false,
        onDismissRequest = { holder.dismissError(error.taskId) },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (error.title.isNotBlank()) {
                AppText(
                    text = error.title,
                    style = AppTheme.textStyles.body1,
                    color = AppTheme.colors.onSurfaceVariantSummary,
                    maxLines = 2,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (error.retryable) {
                    AppDialogButton(
                        text = stringResource(R.string.retry),
                        onClick = {
                            onRetry(error)
                            holder.dismissError(error.taskId)
                        },
                        modifier = Modifier.weight(1f),
                        primary = true
                    )
                }
                AppDialogButton(
                    text = stringResource(R.string.cancel),
                    onClick = { holder.dismissError(error.taskId) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
