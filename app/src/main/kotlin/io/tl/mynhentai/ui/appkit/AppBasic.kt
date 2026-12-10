package io.tl.mynhentai.ui.appkit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.movableContentOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit

@Composable
fun AppText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    style: TextStyle = AppTheme.textStyles.main,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.basic.Text(
            text = text,
            modifier = modifier,
            color = color,
            fontSize = fontSize,
            fontWeight = fontWeight,
            textAlign = textAlign,
            overflow = overflow,
            softWrap = softWrap,
            maxLines = maxLines,
            style = style,
        )
        UiStyle.COUI -> io.github.suqi8.coui.kmp.basic.Text(
            text = text,
            modifier = modifier,
            color = color,
            fontSize = fontSize,
            fontWeight = fontWeight,
            textAlign = textAlign,
            overflow = overflow,
            softWrap = softWrap,
            maxLines = maxLines,
            style = style,
        )
    }
}

@Composable
fun AppIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color? = null,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.basic.Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            modifier = modifier,
            tint = tint ?: top.yukonga.miuix.kmp.theme.LocalContentColor.current,
        )
        UiStyle.COUI -> io.github.suqi8.coui.kmp.basic.Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            modifier = modifier,
            tint = tint ?: io.github.suqi8.coui.kmp.theme.LocalContentColor.current,
        )
    }
}

@Composable
fun AppIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.basic.IconButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            content = content,
        )
        UiStyle.COUI -> io.github.suqi8.coui.kmp.basic.IconButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            content = content,
        )
    }
}

@Composable
fun AppScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    floatingToolbar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    contentWindowInsets: WindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
    content: @Composable (PaddingValues) -> Unit,
) {
    // Move the slots between native scaffolds so their remembered page and pager state survives.
    val body = remember {
        movableContentOf<PaddingValues, @Composable (PaddingValues) -> Unit> { padding, block -> block(padding) }
    }
    val topSlot = remember { movableContentOf<@Composable () -> Unit> { it() } }
    val bottom = remember { movableContentOf<@Composable () -> Unit> { it() } }
    val toolbar = remember { movableContentOf<@Composable () -> Unit> { it() } }
    val snackbar = remember { movableContentOf<@Composable () -> Unit> { it() } }
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.basic.Scaffold(
            modifier = modifier,
            topBar = { topSlot(topBar) },
            bottomBar = { bottom(bottomBar) },
            floatingToolbar = { toolbar(floatingToolbar) },
            snackbarHost = { snackbar(snackbarHost) },
            contentWindowInsets = contentWindowInsets,
            content = { body(it, content) },
        )
        UiStyle.COUI -> io.github.suqi8.coui.kmp.basic.Scaffold(
            modifier = modifier,
            topBar = { topSlot(topBar) },
            bottomBar = { bottom(bottomBar) },
            floatingToolbar = { toolbar(floatingToolbar) },
            snackbarHost = { snackbar(snackbarHost) },
            contentWindowInsets = contentWindowInsets,
            content = { body(it, content) },
        )
    }
}

@Composable
fun AppSmallTitle(
    text: String,
    modifier: Modifier = Modifier,
    insideMargin: PaddingValues? = null,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.basic.SmallTitle(
            text = text,
            modifier = modifier,
            insideMargin = insideMargin ?: top.yukonga.miuix.kmp.basic.SmallTitleDefaults.InsideMargin,
        )
        UiStyle.COUI -> io.github.suqi8.coui.kmp.basic.SmallTitle(
            text = text,
            modifier = modifier,
            insideMargin = insideMargin ?: io.github.suqi8.coui.kmp.basic.SmallTitleDefaults.InsideMargin,
        )
    }
}

@Composable
fun AppSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.basic.Slider(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            valueRange = valueRange,
        )
        UiStyle.COUI -> io.github.suqi8.coui.kmp.basic.Slider(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            valueRange = valueRange,
        )
    }
}

@Composable
fun AppCircularProgressIndicator(
    modifier: Modifier = Modifier,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.basic.CircularProgressIndicator(
            modifier = modifier,
        )
        UiStyle.COUI -> io.github.suqi8.coui.kmp.basic.CircularProgressIndicator(
            modifier = modifier,
        )
    }
}

@Composable
fun AppInfiniteProgressIndicator(
    modifier: Modifier = Modifier,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator(
            modifier = modifier,
        )
        UiStyle.COUI -> io.github.suqi8.coui.kmp.basic.InfiniteProgressIndicator(
            modifier = modifier,
        )
    }
}

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "",
    useLabelAsPlaceholder: Boolean = false,
    singleLine: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.basic.TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            label = label,
            useLabelAsPlaceholder = useLabelAsPlaceholder,
            singleLine = singleLine,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
        )
        UiStyle.COUI -> io.github.suqi8.coui.kmp.basic.TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            label = label,
            useLabelAsPlaceholder = useLabelAsPlaceholder,
            singleLine = singleLine,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
        )
    }
}

@Composable
fun AppTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "",
    useLabelAsPlaceholder: Boolean = false,
    singleLine: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.basic.TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            label = label,
            useLabelAsPlaceholder = useLabelAsPlaceholder,
            singleLine = singleLine,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
        )
        UiStyle.COUI -> io.github.suqi8.coui.kmp.basic.TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            label = label,
            useLabelAsPlaceholder = useLabelAsPlaceholder,
            singleLine = singleLine,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
        )
    }
}

@Composable
fun AppInputField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "",
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.basic.InputField(
            query = query,
            onQueryChange = onQueryChange,
            onSearch = onSearch,
            expanded = expanded,
            onExpandedChange = onExpandedChange,
            modifier = modifier,
            label = label,
        )
        UiStyle.COUI -> io.github.suqi8.coui.kmp.basic.InputField(
            query = query,
            onQueryChange = onQueryChange,
            onSearch = onSearch,
            expanded = expanded,
            onExpandedChange = onExpandedChange,
            modifier = modifier,
            label = label,
        )
    }
}

@Composable
fun AppFloatingToolbar(
    modifier: Modifier = Modifier,
    backdrop: AppBackdrop? = null,
    content: @Composable () -> Unit,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.basic.FloatingToolbar(
            modifier = modifier,
            content = content,
        )
        UiStyle.COUI -> CouiMaterialBackdrop(backdrop) {
            io.github.suqi8.coui.kmp.basic.FloatingToolbar(
                modifier = modifier,
                materialEffect = backdrop?.coui != null,
            ) {
                Box(
                    modifier = Modifier.heightIn(min = io.github.suqi8.coui.kmp.basic.FloatingToolbarDefaults.CapsuleHeight),
                    contentAlignment = Alignment.Center,
                ) { content() }
            }
        }
    }
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp? = null,
    insideMargin: PaddingValues? = null,
    colors: AppCardColors = AppCardColors(),
    showIndication: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.basic.Card(
            modifier = modifier,
            cornerRadius = cornerRadius ?: top.yukonga.miuix.kmp.basic.CardDefaults.CornerRadius,
            insideMargin = insideMargin ?: top.yukonga.miuix.kmp.basic.CardDefaults.InsideMargin,
            colors = colors.color?.let { top.yukonga.miuix.kmp.basic.CardDefaults.defaultColors(color = it) } ?: top.yukonga.miuix.kmp.basic.CardDefaults.defaultColors(),
            showIndication = showIndication,
            onClick = onClick,
            onLongPress = onLongPress,
            content = content,
        )
        UiStyle.COUI -> io.github.suqi8.coui.kmp.basic.Card(
            modifier = modifier,
            cornerRadius = cornerRadius ?: io.github.suqi8.coui.kmp.basic.CardDefaults.CornerRadius,
            insideMargin = insideMargin ?: io.github.suqi8.coui.kmp.basic.CardDefaults.InsideMargin,
            colors = colors.color?.let { io.github.suqi8.coui.kmp.basic.CardDefaults.defaultColors(color = it) } ?: io.github.suqi8.coui.kmp.basic.CardDefaults.defaultColors(),
            showIndication = showIndication,
            onClick = onClick,
            onLongPress = onLongPress,
            content = content,
        )
    }
}

@Composable
fun AppButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: AppButtonColors = AppButtonColors(),
    content: @Composable RowScope.() -> Unit,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.basic.Button(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            colors = if (colors.primary) top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColorsPrimary() else top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(),
            content = content,
        )
        UiStyle.COUI -> io.github.suqi8.coui.kmp.basic.Button(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            colors = if (colors.primary) io.github.suqi8.coui.kmp.basic.ButtonDefaults.buttonColorsPrimary() else io.github.suqi8.coui.kmp.basic.ButtonDefaults.buttonColors(),
            content = content,
        )
    }
}

@Composable
fun AppTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: AppButtonColors = AppButtonColors(),
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.basic.TextButton(
            text = text,
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            colors = if (colors.primary) top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary() else top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColors(),
        )
        UiStyle.COUI -> io.github.suqi8.coui.kmp.basic.TextButton(
            text = text,
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            colors = if (colors.primary) io.github.suqi8.coui.kmp.basic.ButtonDefaults.textButtonColorsPrimary() else io.github.suqi8.coui.kmp.basic.ButtonDefaults.textButtonColors(),
        )
    }
}

@Composable
fun AppBasicComponent(
    modifier: Modifier = Modifier,
    title: String? = null,
    summary: String? = null,
    startAction: (@Composable () -> Unit)? = null,
    endActions: (@Composable RowScope.() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.basic.BasicComponent(
            modifier = modifier,
            title = title,
            summary = summary,
            startAction = startAction,
            endActions = endActions,
            onClick = onClick,
            enabled = enabled,
        )
        UiStyle.COUI -> io.github.suqi8.coui.kmp.basic.BasicComponent(
            modifier = modifier,
            title = title,
            summary = summary,
            startAction = startAction,
            endActions = endActions,
            onClick = onClick,
            enabled = enabled,
        )
    }
}

@Composable
fun AppBasicComponent(
    modifier: Modifier = Modifier,
    startAction: (@Composable () -> Unit)? = null,
    endActions: (@Composable RowScope.() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.basic.BasicComponent(
            modifier = modifier,
            startAction = startAction,
            endActions = endActions,
            onClick = onClick,
            content = content,
        )
        UiStyle.COUI -> io.github.suqi8.coui.kmp.basic.BasicComponent(
            modifier = modifier,
            startAction = startAction,
            endActions = endActions,
            onClick = onClick,
            content = content,
        )
    }
}

@Composable
fun AppSwitchPreference(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.preference.SwitchPreference(
            checked = checked,
            onCheckedChange = onCheckedChange,
            title = title,
            modifier = modifier,
            summary = summary,
            enabled = enabled,
        )
        UiStyle.COUI -> io.github.suqi8.coui.kmp.preference.SwitchPreference(
            checked = checked,
            onCheckedChange = onCheckedChange,
            title = title,
            modifier = modifier,
            summary = summary,
            enabled = enabled,
        )
    }
}

@Composable
fun AppArrowPreference(
    title: String,
    modifier: Modifier = Modifier,
    titleColor: AppComponentColors = AppComponentColors(),
    summary: String? = null,
    startAction: (@Composable () -> Unit)? = null,
    endActions: @Composable RowScope.() -> Unit = {},
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.preference.ArrowPreference(
            title = title,
            modifier = modifier,
            titleColor = titleColor.color?.let { top.yukonga.miuix.kmp.basic.BasicComponentDefaults.titleColor(color = it) } ?: top.yukonga.miuix.kmp.basic.BasicComponentDefaults.titleColor(),
            summary = summary,
            startAction = startAction,
            endActions = endActions,
            onClick = onClick,
            enabled = enabled,
        )
        UiStyle.COUI -> io.github.suqi8.coui.kmp.preference.ArrowPreference(
            title = title,
            modifier = modifier,
            titleColor = titleColor.color?.let { io.github.suqi8.coui.kmp.basic.BasicComponentDefaults.titleColor(color = it) } ?: io.github.suqi8.coui.kmp.basic.BasicComponentDefaults.titleColor(),
            summary = summary,
            startAction = startAction,
            endActions = endActions,
            onClick = onClick,
            enabled = enabled,
        )
    }
}

@Composable
fun AppSliderPreference(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    valueText: String? = null,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
) {
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> top.yukonga.miuix.kmp.preference.SliderPreference(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            title = title,
            valueText = valueText,
            valueRange = valueRange,
            steps = steps,
        )
        UiStyle.COUI -> io.github.suqi8.coui.kmp.preference.SliderPreference(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            title = title,
            valueText = valueText,
            valueRange = valueRange,
            steps = steps,
        )
    }
}

class AppCardColors internal constructor(internal val color: Color? = null)

object AppCardDefaults {
    fun defaultColors(color: Color) = AppCardColors(color)
}

class AppButtonColors internal constructor(internal val primary: Boolean = false)

object AppButtonDefaults {
    fun buttonColorsPrimary() = AppButtonColors(primary = true)
    fun textButtonColorsPrimary() = AppButtonColors(primary = true)
}

class AppComponentColors internal constructor(internal val color: Color? = null)

object AppBasicComponentDefaults {
    fun titleColor(color: Color) = AppComponentColors(color)
}
