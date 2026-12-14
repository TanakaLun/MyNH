package io.tl.mynhentai.ui.components

import io.tl.mynhentai.ui.navigation.MangaCoverSource
import io.tl.mynhentai.ui.navigation.rememberMangaCoverSource
import io.tl.mynhentai.ui.navigation.mangaCoverTransition

import io.tl.mynhentai.ui.appkit.AppCard
import io.tl.mynhentai.ui.appkit.AppIcon
import io.tl.mynhentai.ui.appkit.AppIcons
import io.tl.mynhentai.ui.appkit.AppText
import io.tl.mynhentai.ui.appkit.AppTheme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import io.tl.mynhentai.R
import io.tl.mynhentai.data.model.MangaSummary
import io.tl.mynhentai.data.model.TagHelper

private val cardShape = RoundedCornerShape(8.dp)

@Composable
fun MangaListItem(
    manga: MangaSummary,
    imageUrl: String,
    onItemClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    isSelected: Boolean = false,
    modifier: Modifier = Modifier,
    footer: (@Composable () -> Unit)? = null,
) {
    val source = rememberMangaCoverSource(
        galleryId = manga.id,
        imageUrl = imageUrl,
        width = manga.thumbnailWidth,
        height = manga.thumbnailHeight,
        title = manga.englishTitle ?: manga.japaneseTitle ?: stringResource(R.string.untitled),
    )
    AppCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 8.dp,
        insideMargin = androidx.compose.foundation.layout.PaddingValues(0.dp),
        onClick = {
            source.prepare()
            onItemClick()
        },
        onLongPress = onLongClick,
    ) {
        MangaListItemContent(manga, imageUrl, isSelected, source, footer)
    }
}

@Composable
internal fun MangaListItemContent(
    manga: MangaSummary,
    imageUrl: String,
    isSelected: Boolean,
    source: MangaCoverSource? = null,
    footer: (@Composable () -> Unit)? = null,
) {
    val coverWidth = if (footer != null) 76.dp else 100.dp
    val ratio = if (manga.thumbnailWidth > 0 && manga.thumbnailHeight > 0) {
        manga.thumbnailWidth.toFloat() / manga.thumbnailHeight
    } else 0.7f
    Row(
        modifier = Modifier.padding(if (footer != null) 12.dp else 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box {
            AsyncImage(
                model = imageUrl,
                contentDescription = manga.englishTitle ?: manga.japaneseTitle,
                modifier = Modifier
                    .width(coverWidth)
                    .aspectRatio(ratio)
                    .then(if (source != null) Modifier.mangaCoverTransition(source) else Modifier)
                    .clip(cardShape),
                contentScale = ContentScale.Crop,
                onSuccess = { source?.onSuccess(it) }
            )

            if (isSelected) {
                if (footer != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(24.dp)
                            .background(AppTheme.colors.primary, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        AppIcon(
                            imageVector = AppIcons.Ok,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = AppTheme.colors.onPrimary,
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(cardShape)
                            .background(Color.Black.copy(alpha = 0.5f)),
                        contentAlignment = Alignment.Center
                    ) {
                        AppIcon(
                            imageVector = AppIcons.Ok,
                            contentDescription = null,
                            modifier = Modifier.padding(8.dp),
                            tint = Color.White
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f).then(
                if (footer != null) Modifier.heightIn(min = coverWidth / ratio) else Modifier
            ),
            verticalArrangement = if (footer != null) Arrangement.SpaceBetween else Arrangement.spacedBy(4.dp),
        ) {
            AppText(
                text = manga.englishTitle ?: manga.japaneseTitle ?: stringResource(R.string.untitled),
                style = AppTheme.textStyles.main,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (footer != null) {
                Box(Modifier.align(Alignment.End).padding(top = 8.dp)) { footer() }
            } else Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppText(
                    text = stringResource(R.string.pages_format, manga.numPages),
                    style = AppTheme.textStyles.footnote2,
                    color = AppTheme.colors.onSurfaceVariantSummary
                )

                val language = TagHelper.getLanguage(manga.tagIds)
                if (language != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(AppTheme.colors.secondaryContainer)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        AppText(
                            text = language,
                            fontSize = 11.sp,
                            color = AppTheme.colors.onSecondaryContainer
                        )
                    }
                }
            }
        }
    }
}
