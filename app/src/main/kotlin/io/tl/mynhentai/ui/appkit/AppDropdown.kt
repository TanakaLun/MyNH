package io.tl.mynhentai.ui.appkit

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

class AppDropdownItem(
    val text: String,
    val enabled: Boolean = true,
    val selected: Boolean = false,
    val onClick: (() -> Unit)? = null,
    val icon: (@Composable (Modifier) -> Unit)? = null,
    val summary: String? = null,
) {
    internal fun miuix() = top.yukonga.miuix.kmp.basic.DropdownItem(text, enabled, selected, onClick, icon, summary)
    internal fun coui() = io.github.suqi8.coui.kmp.basic.DropdownItem(text, enabled, selected, onClick, icon, summary)
}

class AppDropdownEntry(val items: List<AppDropdownItem>) {
    internal fun miuix() = top.yukonga.miuix.kmp.basic.DropdownEntry(items.map { it.miuix() })
    internal fun coui() = io.github.suqi8.coui.kmp.basic.DropdownEntry(items.map { it.coui() })
}
