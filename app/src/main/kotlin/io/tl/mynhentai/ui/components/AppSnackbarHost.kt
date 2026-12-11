package io.tl.mynhentai.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.tl.mynhentai.ui.appkit.AppSnackbar
import io.tl.mynhentai.ui.appkit.AppSnackbarHostState

internal fun snackbarBottomPadding(
    bottomClearance: Dp,
    systemBottomInset: Dp,
    imeBottomInset: Dp,
    scaffoldBottomInset: Dp = 0.dp,
    scaffoldBottomClearance: Dp = 0.dp,
): Dp = (
    maxOf(bottomClearance, systemBottomInset, imeBottomInset) -
        maxOf(scaffoldBottomInset, scaffoldBottomClearance)
    ).coerceAtLeast(0.dp)

/** Clearances are measured from the viewport bottom and include any system navigation inset. */
@Composable
internal fun appBottomClearance(bottomClearance: Dp = 0.dp): Dp = snackbarBottomPadding(
    bottomClearance = bottomClearance,
    systemBottomInset = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding(),
    imeBottomInset = WindowInsets.ime.asPaddingValues().calculateBottomPadding(),
)

/** Adds only the clearance that the owning Scaffold has not already supplied. */
@Composable
fun AppSnackbarHost(
    state: AppSnackbarHostState,
    modifier: Modifier = Modifier,
    bottomClearance: Dp = 0.dp,
    scaffoldInsets: WindowInsets = WindowInsets(0, 0, 0, 0),
    scaffoldBottomClearance: Dp = 0.dp,
) {
    val extraBottom = snackbarBottomPadding(
        bottomClearance = bottomClearance,
        systemBottomInset = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding(),
        imeBottomInset = WindowInsets.ime.asPaddingValues().calculateBottomPadding(),
        scaffoldBottomInset = scaffoldInsets.asPaddingValues().calculateBottomPadding(),
        scaffoldBottomClearance = scaffoldBottomClearance,
    )
    AppSnackbar(
        state = state,
        modifier = modifier
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).exclude(scaffoldInsets)
            )
            .padding(bottom = extraBottom),
    )
}
