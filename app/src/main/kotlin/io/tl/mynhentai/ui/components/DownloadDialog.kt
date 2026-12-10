package io.tl.mynhentai.ui.components

import io.tl.mynhentai.ui.appkit.AppBackdrop
import io.tl.mynhentai.ui.appkit.AppDialog
import io.tl.mynhentai.ui.appkit.AppDialogButton
import io.tl.mynhentai.ui.appkit.AppText
import io.tl.mynhentai.ui.appkit.AppTextField
import io.tl.mynhentai.ui.appkit.AppTheme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.tl.mynhentai.R
import io.tl.mynhentai.data.model.MangaDetail

@Composable
fun DownloadDialog(
    detail: MangaDetail,
    archiveAvailable: Boolean,
    backdrop: AppBackdrop?,
    onDismiss: () -> Unit,
    onDownload: (filename: String, path: String) -> Unit,
    onArchive: (filename: String, format: String) -> Unit,
    onCache: () -> Unit
) {
    val filename = rememberTextFieldState(initialText = detail.title.pretty ?: detail.title.english ?: "gallery_${detail.id}")

    AppDialog(
        show = true,
        title = stringResource(R.string.download_manga),
        backdrop = backdrop,
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AppTextField(
                state = filename,
                label = stringResource(R.string.filename),
                modifier = Modifier.fillMaxWidth()
            )

            AppText(
                text = stringResource(R.string.save_to, DownloadManager.defaultDownloadPath),
                style = AppTheme.textStyles.body1,
                color = AppTheme.colors.onSurfaceVariantSummary
            )

            AppText(
                text = stringResource(R.string.download_bg_hint),
                style = AppTheme.textStyles.body1,
                color = AppTheme.colors.onSurfaceVariantSummary
            )

            if (archiveAvailable) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppDialogButton(
                        text = stringResource(R.string.download_as_cbz),
                        onClick = { onArchive(filename.text.toString(), "cbz") },
                        modifier = Modifier.weight(1f)
                    )
                    AppDialogButton(
                        text = stringResource(R.string.download_as_zip),
                        onClick = { onArchive(filename.text.toString(), "zip") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!archiveAvailable) {
                    AppDialogButton(
                        text = stringResource(R.string.download_pages_zip),
                        onClick = { onDownload(filename.text.toString(), DownloadManager.defaultDownloadPath) },
                        modifier = Modifier.weight(1f),
                        primary = true
                    )
                }
                AppDialogButton(
                    text = stringResource(R.string.cache_download),
                    onClick = { onCache() },
                    modifier = Modifier.weight(1f)
                )
            }

            AppDialogButton(
                text = stringResource(R.string.close),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
