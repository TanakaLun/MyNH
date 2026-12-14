package io.tl.mynhentai.ui.components

import io.tl.mynhentai.ui.appkit.AppBottomSheet
import io.tl.mynhentai.ui.appkit.AppBackdrop
import io.tl.mynhentai.ui.appkit.AppSheetCard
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import io.tl.mynhentai.R
import io.tl.mynhentai.data.local.DownloadError
import io.tl.mynhentai.data.local.DownloadKind
import io.tl.mynhentai.data.local.DownloadStateHolder
import io.tl.mynhentai.data.local.DownloadStatus
import io.tl.mynhentai.data.local.DownloadTask
import io.tl.mynhentai.data.model.MangaSummary
import org.koin.compose.koinInject

/**
 * App-wide download overlays: hosts root dialogs ([AppPopupHost]) and the Snackbar that
 * reports finished tasks while the app is in the foreground. Wraps the whole navigation graph.
 */
@Composable
fun DownloadOverlayRoot(
    bottomClearance: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val holder: DownloadStateHolder = koinInject()
    val context = LocalContext.current.applicationContext
    val snackbarHostState = remember { AppSnackbarHostState() }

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

    Box(modifier = Modifier.fillMaxSize()) {
        content()
        AppPopupHost()
        AppSnackbarHost(
            state = snackbarHostState,
            bottomClearance = bottomClearance,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
    DownloadRetryDialog(holder = holder, onRetry = { DownloadService.retry(context, it.taskId) })
}

@Composable
internal fun DownloadQueue(backdrop: AppBackdrop?, bottomClearance: Dp, modifier: Modifier = Modifier) {
    val holder: DownloadStateHolder = koinInject()
    val tasks by holder.tasks.collectAsState()
    if (tasks.isEmpty()) return
    val context = LocalContext.current.applicationContext
    var showQueue by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    if (!showQueue) {
        Box(modifier.padding(end = 16.dp, bottom = appBottomClearance(bottomClearance) + 12.dp)) {
            AppFloatingActionButton(
                onClick = { showQueue = true },
                modifier = Modifier.size(56.dp),
                backdrop = backdrop,
            ) {
                AppIcon(
                    imageVector = AppIcons.Recent,
                    contentDescription = stringResource(R.string.download_queue),
                )
            }
            if (tasks.size > 1) {
                AppText(
                    text = tasks.size.toString(),
                    modifier = Modifier.align(Alignment.TopEnd)
                        .background(AppTheme.colors.errorContainer, CircleShape)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    color = AppTheme.colors.onErrorContainer,
                    style = AppTheme.textStyles.footnote2,
                )
            }
        }
    }

    val selectedTasks = tasks.filter { it.id in selectedIds }
    val hasResumable = selectedTasks.any { it.resumable }
    val hasFinished = selectedTasks.any { !it.resumable }
    AppBottomSheet(
        show = showQueue,
        title = if (selectedIds.isEmpty()) stringResource(R.string.download_queue)
        else stringResource(R.string.selected_count, selectedIds.size),
        backdrop = backdrop,
        handlePanel = true,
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
        val bottomInset = WindowInsets.navigationBars.union(WindowInsets.captionBar)
            .asPaddingValues().calculateBottomPadding()
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomInset + 12.dp),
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
                AppSheetCard(
                    onClick = {
                        if (selectedIds.isNotEmpty()) {
                            selectedIds = if (selected) selectedIds - task.id else selectedIds + task.id
                        }
                    },
                    onLongPress = { selectedIds = selectedIds + task.id },
                ) {
                    MangaListItemContent(
                        manga = manga,
                        imageUrl = task.thumbnail,
                        isSelected = selected,
                        footer = { DownloadProgress(task) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadProgress(task: DownloadTask) {
    val kind = stringResource(when (task.kind) {
        DownloadKind.CACHE -> R.string.cache_download
        DownloadKind.DOWNLOAD -> R.string.download_pages_zip
        DownloadKind.ARCHIVE -> if (task.archiveFormat == "zip") R.string.download_as_zip else R.string.download_as_cbz
    })
    val dark = AppTheme.isDark
    val (status, color) = when (task.status) {
        DownloadStatus.COMPLETED -> R.string.download_completed to if (dark) Color(0xFF65DB99) else Color(0xFF13743F)
        DownloadStatus.RUNNING -> R.string.download_running to if (dark) Color(0xFFFFD357) else Color(0xFF8A6200)
        DownloadStatus.FAILED -> R.string.download_failed_title to AppTheme.colors.error
        DownloadStatus.QUEUED -> R.string.download_queued to AppTheme.colors.onSurfaceVariantSummary
        DownloadStatus.CANCELLED -> R.string.download_cancelled to AppTheme.colors.onSurfaceVariantSummary
    }
    val description = listOfNotNull(kind, stringResource(status), task.error).joinToString(", ")
    val progress = when {
        task.kind == DownloadKind.ARCHIVE -> task.archiveFormat.uppercase()
        task.pages.isEmpty() -> "—"
        else -> "${task.completedPages}/${task.pages.size}"
    }
    AppText(
        text = progress,
        modifier = Modifier.semantics { stateDescription = description },
        color = color,
        style = AppTheme.textStyles.body1,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
    )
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
