package io.tl.mynhentai.ui.appkit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import io.github.suqi8.coui.kmp.basic.COUIScrollBehavior
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import io.github.suqi8.coui.kmp.basic.ScrollBehavior as CouiScrollBehavior
import top.yukonga.miuix.kmp.basic.ScrollBehavior as MiuixScrollBehaviorType

class AppScrollBehavior internal constructor(
    internal val miuix: MiuixScrollBehaviorType? = null,
    internal val coui: CouiScrollBehavior? = null,
) {
    val nestedScrollConnection: NestedScrollConnection
        get() = miuix?.nestedScrollConnection ?: requireNotNull(coui).nestedScrollConnection

    val contentOffset: Float
        get() = miuix?.state?.contentOffset ?: requireNotNull(coui).state.contentOffset

    val overscrollOffset: Float
        get() = miuix?.state?.overscrollOffset ?: 0f
}

@Composable
fun rememberAppScrollBehavior(): AppScrollBehavior = when (LocalUiStyle.current) {
    UiStyle.MIUIX -> {
        val behavior = MiuixScrollBehavior()
        remember(behavior) { AppScrollBehavior(miuix = behavior) }
    }
    UiStyle.COUI -> {
        val behavior = COUIScrollBehavior()
        remember(behavior) { AppScrollBehavior(coui = behavior) }
    }
}
