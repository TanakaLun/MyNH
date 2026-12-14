package io.tl.mynhentai.ui.navigation

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import kotlin.ConsistentCopyVisibility
import coil.compose.AsyncImagePainter
import io.tl.mynhentai.ui.navigation.AppRoute
import kotlinx.coroutines.flow.first
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.transition.NavTransitionScope

/** In-memory handoff of the image already displayed by the tapped item. */
@ConsistentCopyVisibility
data class MangaCoverPreview internal constructor(
    val galleryId: Long,
    val imageUrl: String,
    val width: Int,
    val height: Int,
    val title: String,
    val painter: Painter?,
    internal val sourceToken: Any,
    internal val sourceEntry: NavKey?,
)

@OptIn(ExperimentalSharedTransitionApi::class)
private class CoverTransitions(
    val scope: SharedTransitionScope,
    val currentEntry: NavKey?,
    val enabled: Boolean,
    val previews: MutableMap<Long, MangaCoverPreview>,
    val entries: MutableList<NavTransitionScope>,
)

private val LocalCoverTransitions = staticCompositionLocalOf<CoverTransitions?> { null }

/** The overlay sits above page clipping and backdrop capture, below app-wide dialogs/snackbars. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun MangaCoverTransitionHost(
    routes: List<NavKey>,
    enabled: Boolean,
    content: @Composable () -> Unit,
) {
    val previews = remember { mutableStateMapOf<Long, MangaCoverPreview>() }
    val entries = remember { mutableStateListOf<NavTransitionScope>() }
    SharedTransitionLayout {
        val sharedScope = this
        val transitions = remember(sharedScope, routes.lastOrNull(), enabled) {
            CoverTransitions(sharedScope, routes.lastOrNull(), enabled, previews, entries)
        }
        LaunchedEffect(routes) {
            // Let entering/exiting elements register their animations before releasing old painters.
            withFrameNanos { }
            withFrameNanos { }
            snapshotFlow { !sharedScope.isTransitionActive && entries.none { it.isRunning } }.first { it }
            val retained = routes.filterIsInstance<AppRoute.Detail>().mapTo(mutableSetOf()) { it.id }
            previews.keys.filterNot(retained::contains).forEach { previews.remove(it) }
        }
        CompositionLocalProvider(LocalCoverTransitions provides transitions, content = content)
    }
}

class MangaCoverSource internal constructor(
    private val preview: MangaCoverPreview,
    private val preparePreview: (MangaCoverPreview) -> Unit,
) {
    private var painter: Painter? = null
    internal val galleryId get() = preview.galleryId
    internal val token get() = preview.sourceToken

    fun onSuccess(state: AsyncImagePainter.State.Success) {
        painter = state.painter
    }

    fun prepare() {
        preparePreview(preview.copy(painter = painter))
    }
}

@Composable
fun rememberMangaCoverSource(
    galleryId: Long,
    imageUrl: String,
    width: Int,
    height: Int,
    title: String,
): MangaCoverSource {
    val transitions = LocalCoverTransitions.current
    val entry = LocalNavTransitionScope.current.entryKey
    val token = remember { Any() }
    val currentTransitions by rememberUpdatedState(transitions)
    return remember(galleryId, imageUrl, width, height, title, entry) {
        MangaCoverSource(
            MangaCoverPreview(galleryId, imageUrl, width, height, title, null, token, entry),
        ) { preview ->
            val current = currentTransitions
            if (current?.currentEntry == entry) current?.previews?.set(galleryId, preview)
        }
    }
}

@Composable
fun mangaCoverPreview(galleryId: Long): MangaCoverPreview? =
    LocalCoverTransitions.current?.previews?.get(galleryId)

@Composable
fun Modifier.mangaCoverTransition(source: MangaCoverSource): Modifier = sharedCover(key = source.token)

@Composable
fun Modifier.mangaDetailCoverTransition(galleryId: Long): Modifier =
    sharedCover(key = mangaCoverPreview(galleryId)?.sourceToken)

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun Modifier.sharedCover(key: Any?): Modifier {
    val transitions = LocalCoverTransitions.current ?: return this
    val entry = LocalNavTransitionScope.current
    DisposableEffect(entry, transitions.entries) {
        transitions.entries.add(entry)
        onDispose { transitions.entries.remove(entry) }
    }
    // Miuix owns the predictive-back clock. Keep its interactive/cancelled gestures intact rather
    // than starting an independent time-based image animation when the gesture is committed.
    var gestureInFlight by remember(entry) { mutableStateOf(false) }
    val gesturing = entry.gesture != null
    LaunchedEffect(gesturing, entry.isRunning) {
        if (gesturing) gestureInFlight = true
        else if (!entry.isRunning) gestureInFlight = false
    }
    if (key == null || !transitions.enabled || gesturing || gestureInFlight) return this
    return with(transitions.scope) {
        sharedElementWithCallerManagedVisibility(
            sharedContentState = rememberSharedContentState(key),
            visible = transitions.currentEntry == entry.entryKey,
            boundsTransform = CoverBoundsTransform,
        )
    }
}

private val CoverBoundsTransform = BoundsTransform { _, _ ->
    tween(durationMillis = 300, easing = FastOutSlowInEasing)
}
