package io.tl.mynhentai.ui.appkit

import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.suqi8.coui.kmp.utils.scrollEndHaptic as couiScrollEndHaptic
import top.yukonga.miuix.kmp.utils.scrollEndHaptic as miuixScrollEndHaptic
import top.yukonga.miuix.kmp.utils.overScrollVertical as miuixOverScrollVertical
import io.github.suqi8.coui.kmp.utils.overScrollVertical as couiOverScrollVertical

@Composable
fun Modifier.appScrollEndHaptic(): Modifier = when (LocalUiStyle.current) {
    UiStyle.MIUIX -> miuixScrollEndHaptic()
    UiStyle.COUI -> couiScrollEndHaptic()
}

@Composable
fun rememberAppOverscrollEffect(): OverscrollEffect? = rememberOverscrollEffect()

@Composable
fun Modifier.appOverScrollVertical(): Modifier = when (LocalUiStyle.current) {
    UiStyle.MIUIX -> miuixOverScrollVertical()
    UiStyle.COUI -> couiOverScrollVertical()
}
