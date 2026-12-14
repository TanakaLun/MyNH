package io.tl.mynhentai.ui.appkit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import io.github.suqi8.coui.kmp.blur.MaterialBlurDefaults
import io.github.suqi8.coui.kmp.blur.couiMaterialBlur
import io.github.suqi8.coui.kmp.layout.DialogDefaults
import io.github.suqi8.coui.kmp.layout.BottomSheetDefaults
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.Button
import io.github.suqi8.coui.kmp.basic.ButtonDefaults
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.TextButton
import io.github.suqi8.coui.kmp.menu.OverlayIconDropdownMenu
import io.github.suqi8.coui.kmp.overlay.OverlayBottomSheet
import io.github.suqi8.coui.kmp.overlay.OverlayDialog
import io.github.suqi8.coui.kmp.preference.OverlayDropdownPreference
import io.tl.mynhentai.ui.components.LocalSurfaceEffect
import io.tl.mynhentai.ui.components.SurfaceEffect
import top.yukonga.miuix.kmp.glass.GlassCard

@Composable
fun AppDropdownPreference(
    title: String,
    items: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    backdrop: AppBackdrop?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    summary: String? = null,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> MiuixAppDropdownPreference(title, items, selectedIndex, onSelectedIndexChange, backdrop?.miuix, modifier, enabled, summary)
        UiStyle.COUI -> CouiPopupMaterial(backdrop) {
            OverlayDropdownPreference(
                title = title,
                items = items,
                selectedIndex = selectedIndex.coerceIn(0, items.lastIndex.coerceAtLeast(0)),
                onSelectedIndexChange = onSelectedIndexChange,
                modifier = modifier,
                enabled = enabled,
                summary = summary,
            )
        }
    }
}

@Composable
fun AppBottomSheet(
    show: Boolean,
    title: String,
    onDismissRequest: () -> Unit,
    backdrop: AppBackdrop?,
    handlePanel: Boolean = false,
    enableWindowDim: Boolean = true,
    enablePullUp: Boolean = true,
    onDismissFinished: (() -> Unit)? = null,
    startAction: (@Composable () -> Unit)? = null,
    endAction: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> MiuixAppBottomSheet(show, title, onDismissRequest, backdrop?.miuix, onDismissFinished, startAction, endAction, content)
        UiStyle.COUI -> OverlayBottomSheet(
            backgroundModifier = backdrop?.coui?.let {
                Modifier.couiMaterialBlur(it, MaterialBlurDefaults.bottomSheet(AppTheme.isDark))
            } ?: Modifier,
            backgroundColor = if (backdrop?.coui != null) Color.Transparent else BottomSheetDefaults.backgroundColor(),
            materialStroke = backdrop?.coui != null,
            handlePanel = handlePanel,
            enableWindowDim = enableWindowDim,
            enablePullUp = enablePullUp,
            show = show,
            title = title,
            onDismissRequest = onDismissRequest,
            onDismissFinished = onDismissFinished,
            startAction = startAction,
            endAction = endAction,
        ) {
            Box(
                Modifier
                    .padding(horizontal = if (handlePanel) 16.dp else 24.dp)
                    .then(if (handlePanel) Modifier.fillMaxSize() else Modifier),
            ) {
                content()
            }
        }
    }
}

@Composable
fun AppSheetCard(
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    content: @Composable () -> Unit,
) {
    if (LocalUiStyle.current == UiStyle.MIUIX && LocalSurfaceEffect.current == SurfaceEffect.GLASS) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            insideMargin = PaddingValues(0.dp),
            onClick = onClick,
            onLongPress = onLongPress,
        ) { content() }
    } else {
        AppCard(
            modifier = Modifier.fillMaxWidth(),
            colors = AppCardDefaults.defaultColors(AppTheme.colors.secondaryContainer),
            insideMargin = PaddingValues(0.dp),
            onClick = onClick,
            onLongPress = onLongPress,
        ) { content() }
    }
}

@Composable
fun AppDialog(
    show: Boolean,
    title: String?,
    onDismissRequest: () -> Unit,
    backdrop: AppBackdrop?,
    summary: String? = null,
    renderInRootScaffold: Boolean = true,
    onDismissFinished: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> MiuixAppDialog(show, title, onDismissRequest, backdrop?.miuix, summary, renderInRootScaffold, onDismissFinished, content)
        UiStyle.COUI -> OverlayDialog(
            backgroundModifier = backdrop?.coui?.let {
                Modifier.couiMaterialBlur(it, MaterialBlurDefaults.dialog(AppTheme.isDark))
            } ?: Modifier,
            backgroundColor = if (backdrop?.coui != null) Color.Transparent else DialogDefaults.backgroundColor(),
            show = show,
            title = title,
            summary = summary,
            onDismissRequest = onDismissRequest,
            onDismissFinished = onDismissFinished,
            renderInRootScaffold = renderInRootScaffold,
        ) {
            Box(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp)) { content() }
        }
    }
}

@Composable
fun AppDialogButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = false,
    destructive: Boolean = false,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> MiuixAppDialogButton(text, onClick, modifier, enabled, primary, destructive)
        UiStyle.COUI -> if (primary) {
            Button(onClick, modifier, enabled) { Text(text) }
        } else {
            TextButton(
                text = text,
                onClick = onClick,
                modifier = modifier,
                enabled = enabled,
                colors = if (destructive) ButtonDefaults.textButtonColors(
                    color = AppTheme.colors.errorContainer,
                    textColor = AppTheme.colors.onErrorContainer,
                ) else ButtonDefaults.textButtonColors(),
            )
        }
    }
}

@Composable
fun AppMenuTrigger(
    state: AppMenuState,
    entries: List<AppDropdownEntry>,
    icon: ImageVector,
    contentDescription: String?,
    glassIcon: ImageVector = icon,
    backdrop: AppBackdrop? = null,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> MiuixAppMenuTrigger(state, entries.map { it.miuix() }, icon, contentDescription, glassIcon)
        UiStyle.COUI -> CouiPopupMaterial(backdrop) {
            OverlayIconDropdownMenu(entries = entries.map { it.coui() }) {
                Icon(icon, contentDescription)
            }
        }
    }
}

@Composable
fun BoxScope.AppMenuOverlay(
    state: AppMenuState,
    entries: List<AppDropdownEntry>,
    icon: ImageVector,
    backdrop: AppBackdrop?,
) {
    if (LocalUiStyle.current == UiStyle.MIUIX) {
        MiuixAppMenuOverlay(state, entries.map { it.miuix() }, icon, backdrop?.miuix)
    }
}
