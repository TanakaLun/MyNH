package io.tl.mynhentai.ui.components

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class SnackbarClearanceTest {
    @Test
    fun clearsSystemNavigationOnlyWhenScaffoldDoesNot() {
        assertEquals(0.dp, snackbarBottomPadding(0.dp, 0.dp, 0.dp))
        assertEquals(48.dp, snackbarBottomPadding(0.dp, 48.dp, 0.dp))
        assertEquals(0.dp, snackbarBottomPadding(0.dp, 48.dp, 0.dp, scaffoldBottomInset = 48.dp))
    }

    @Test
    fun appNavigationIncludesSystemInsetAndSubtractsScaffoldInset() {
        assertEquals(88.dp, snackbarBottomPadding(88.dp, 24.dp, 0.dp))
        assertEquals(78.dp, snackbarBottomPadding(102.dp, 24.dp, 0.dp, scaffoldBottomInset = 24.dp))
        assertEquals(48.dp, snackbarBottomPadding(32.dp, 48.dp, 0.dp))
    }

    @Test
    fun imeTakesOverAppClearanceAndSubtractsSpaceAlreadySupplied() {
        assertEquals(102.dp, snackbarBottomPadding(102.dp, 24.dp, 40.dp))
        assertEquals(276.dp, snackbarBottomPadding(102.dp, 24.dp, 300.dp, scaffoldBottomInset = 24.dp))
        assertEquals(0.dp, snackbarBottomPadding(0.dp, 24.dp, 300.dp, scaffoldBottomInset = 300.dp))
    }

    @Test
    fun selectionToolbarSuppliesClearanceUntilItExits() {
        assertEquals(0.dp, snackbarBottomPadding(88.dp, 24.dp, 0.dp, scaffoldBottomClearance = 136.dp))
        assertEquals(164.dp, snackbarBottomPadding(
            88.dp, 24.dp, 300.dp, scaffoldBottomInset = 24.dp, scaffoldBottomClearance = 136.dp,
        ))
        assertEquals(88.dp, snackbarBottomPadding(88.dp, 24.dp, 0.dp, scaffoldBottomClearance = 0.dp))
    }
}
