package io.tl.mynhentai.ui.appkit

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import androidx.compose.runtime.remember
import androidx.compose.runtime.movableContentOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class AppSnackbarHostState {
    internal val miuix = top.yukonga.miuix.kmp.basic.SnackbarHostState()
    internal val coui = io.github.suqi8.coui.kmp.basic.SnackbarHostState()
    private val mutex = Mutex()
    internal var request by mutableStateOf<SnackbarRequest?>(null)
        private set

    suspend fun showSnackbar(message: String) = mutex.withLock {
        val pending = SnackbarRequest(message)
        request = pending
        try {
            pending.finished.await()
        } finally {
            if (request === pending) request = null
        }
    }
}

internal class SnackbarRequest(val message: String) {
    val finished = CompletableDeferred<Unit>()
}

@Composable
fun AppSnackbar(state: AppSnackbarHostState, modifier: Modifier = Modifier) {
    val style = LocalUiStyle.current
    val request = state.request
    // The request lives above either native host; changing style resumes the visible message.
    LaunchedEffect(style, request) {
        if (request != null) {
            when (style) {
                UiStyle.MIUIX -> state.miuix.showSnackbar(request.message)
                UiStyle.COUI -> state.coui.showSnackbar(request.message)
            }
            request.finished.complete(Unit)
        }
    }
    when (style) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.basic.SnackbarHost(state.miuix, modifier)
        UiStyle.COUI -> io.github.suqi8.coui.kmp.basic.SnackbarHost(state.coui, modifier)
    }
}

class AppPullToRefreshState internal constructor(
    internal val miuix: top.yukonga.miuix.kmp.basic.PullToRefreshState,
    internal val coui: io.github.suqi8.coui.kmp.basic.PullToRefreshState,
)

@Composable
fun rememberAppPullToRefreshState(): AppPullToRefreshState {
    val miuix = top.yukonga.miuix.kmp.basic.rememberPullToRefreshState()
    val coui = io.github.suqi8.coui.kmp.basic.rememberPullToRefreshState()
    return remember(miuix, coui) { AppPullToRefreshState(miuix, coui) }
}

@Composable
fun AppPullToRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    pullToRefreshState: AppPullToRefreshState,
    topAppBarScrollBehavior: AppScrollBehavior?,
    refreshTexts: List<String>,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable () -> Unit,
) {
    val body = remember { movableContentOf<@Composable () -> Unit> { it() } }
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.basic.PullToRefresh(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = modifier,
            pullToRefreshState = pullToRefreshState.miuix,
            topAppBarScrollBehavior = topAppBarScrollBehavior?.miuix,
            refreshTexts = refreshTexts,
            contentPadding = contentPadding,
            content = { body(content) },
        )
        UiStyle.COUI -> io.github.suqi8.coui.kmp.basic.PullToRefresh(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = modifier,
            pullToRefreshState = pullToRefreshState.coui,
            topAppBarScrollBehavior = topAppBarScrollBehavior?.coui,
            refreshTexts = refreshTexts,
            contentPadding = contentPadding,
            content = { body(content) },
        )
    }
}

@Composable
fun AppPopupHost() {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.utils.MiuixPopupUtils.MiuixPopupHost()
        UiStyle.COUI -> io.github.suqi8.coui.kmp.utils.COUIPopupUtils.COUIPopupHost()
    }
}

@Composable
fun AppListPopupColumn(content: @Composable () -> Unit) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.basic.ListPopupColumn(content)
        UiStyle.COUI -> io.github.suqi8.coui.kmp.basic.ListPopupColumn(content)
    }
}

@Composable
fun AppOverlayListPopup(
    show: Boolean,
    popupModifier: Modifier = Modifier,
    onDismissRequest: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.overlay.OverlayListPopup(
            show = show, popupModifier = popupModifier, onDismissRequest = onDismissRequest, content = content,
        )
        UiStyle.COUI -> io.github.suqi8.coui.kmp.overlay.OverlayListPopup(
            show = show, popupModifier = popupModifier, onDismissRequest = onDismissRequest, content = content,
        )
    }
}

@Composable
fun AppDropdownImpl(
    item: AppDropdownItem,
    optionSize: Int,
    isSelected: Boolean,
    index: Int,
    onSelectedIndexChange: (Int) -> Unit,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.basic.DropdownImpl(
            item = item.miuix(), optionSize = optionSize, isSelected = isSelected,
            index = index, onSelectedIndexChange = onSelectedIndexChange,
        )
        UiStyle.COUI -> io.github.suqi8.coui.kmp.basic.DropdownImpl(
            item = item.coui(), optionSize = optionSize, isSelected = isSelected,
            index = index, onSelectedIndexChange = onSelectedIndexChange,
        )
    }
}
