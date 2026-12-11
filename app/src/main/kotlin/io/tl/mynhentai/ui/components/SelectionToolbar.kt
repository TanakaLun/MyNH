package io.tl.mynhentai.ui.components

import io.tl.mynhentai.ui.appkit.AppFloatingToolbar
import io.tl.mynhentai.ui.appkit.AppIcon
import io.tl.mynhentai.ui.appkit.AppIconButton
import io.tl.mynhentai.ui.appkit.AppIcons

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.tl.mynhentai.R

@Composable
fun SelectionToolbar(
    visible: Boolean,
    selectedCount: Int,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 0.dp,
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        modifier = modifier
    ) {
        Box(Modifier.padding(bottom = bottomPadding)) {
            AppFloatingToolbar {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIconButton(onClick = onCancel) {
                        AppIcon(
                            imageVector = AppIcons.Close,
                            contentDescription = stringResource(R.string.cancel)
                        )
                    }

                    AppIconButton(onClick = onConfirm) {
                        AppIcon(
                            imageVector = AppIcons.Delete,
                            contentDescription = stringResource(R.string.delete)
                        )
                    }
                }
            }
        }
    }
}
