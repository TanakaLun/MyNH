package io.tl.mynhentai.ui.components

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

@RunWith(Parameterized::class)
class SnackbarClearanceTest(
    private val scenario: String,
    private val appBar: Int,
    private val systemInset: Int,
    private val imeInset: Int,
    private val scaffoldInset: Int,
    private val toolbar: Int,
    private val expectedPadding: Int,
) {
    @Test
    fun addsOnlyTheClearanceMissingFromTheScaffold() {
        assertEquals(
            scenario,
            expectedPadding.dp,
            snackbarBottomPadding(
                bottomClearance = appBar.dp,
                systemBottomInset = systemInset.dp,
                imeBottomInset = imeInset.dp,
                scaffoldBottomInset = scaffoldInset.dp,
                scaffoldBottomClearance = toolbar.dp,
            ),
        )
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun scenarios(): Collection<Array<Any>> = listOf(
            arrayOf("no bar or system inset", 0, 0, 0, 0, 0, 0),
            arrayOf("no bar with gesture navigation", 0, 24, 0, 0, 0, 24),
            arrayOf("no bar with three button navigation", 0, 48, 0, 0, 0, 48),
            arrayOf("measured docked bar includes system inset", 88, 24, 0, 0, 0, 88),
            arrayOf("measured floating bar includes its bottom margin", 102, 24, 0, 0, 0, 102),
            arrayOf("measured glass bar includes system inset", 110, 48, 0, 0, 0, 110),
            arrayOf("system inset exceeds measured bar", 32, 48, 0, 0, 0, 48),
            arrayOf("IME replaces bar clearance", 88, 24, 300, 0, 0, 300),
            arrayOf("bar exceeds partially opened IME", 102, 24, 40, 0, 0, 102),
            arrayOf("scaffold already clears system navigation", 0, 48, 0, 48, 0, 0),
            arrayOf("scaffold system inset is included in app bar", 102, 24, 0, 24, 0, 78),
            arrayOf("IME adds only excess over scaffold navigation inset", 0, 24, 300, 24, 0, 276),
            arrayOf("scaffold already clears IME", 0, 24, 300, 300, 0, 0),
            arrayOf("selection toolbar entering supplies app and system clearance", 88, 24, 0, 0, 136, 0),
            arrayOf("selection toolbar visible with IME", 88, 24, 300, 0, 136, 164),
            arrayOf("selection toolbar exit resets measured clearance", 88, 24, 0, 0, 0, 88),
            arrayOf("toolbar already includes scaffold inset", 88, 24, 300, 24, 136, 164),
            arrayOf("supplied clearance greater than all obstructions", 88, 24, 0, 160, 136, 0),
        )
    }
}
