package io.tl.mynhentai.ui.account

import io.tl.mynhentai.ui.appkit.AppIcon
import io.tl.mynhentai.ui.appkit.AppIcons
import io.tl.mynhentai.ui.appkit.AppTheme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage

/**
 * The API returns `avatar_url` as a site-relative path (e.g. `avatars/123.png?_=hash`),
 * which image CDNs serve under the image-server hosts. Already absolute URLs pass through.
 */
internal fun resolveAvatarUrl(raw: String): String =
    if (raw.startsWith("http://") || raw.startsWith("https://")) {
        raw
    } else {
        "https://i.nhentai.net/${raw.trimStart('/')}"
    }

@Composable
fun AccountAvatar(
    avatarUrl: String,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier,
) {
    if (avatarUrl.isBlank()) {
        AvatarPlaceholder(size = size, modifier = modifier)
    } else {
        SubcomposeAsyncImage(
            model = resolveAvatarUrl(avatarUrl),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            loading = { AvatarPlaceholder(size = size) },
            error = { AvatarPlaceholder(size = size) },
            modifier = modifier
                .size(size)
                .clip(CircleShape)
        )
    }
}

@Composable
private fun AvatarPlaceholder(
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(AppTheme.colors.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        AppIcon(
            imageVector = AppIcons.ContactsCircle,
            contentDescription = null,
            tint = AppTheme.colors.onSurfaceVariantSummary,
            modifier = Modifier.size(size * 0.6f)
        )
    }
}
