package io.tl.mynhentai.ui.components

import io.tl.mynhentai.ui.appkit.AppDropdownImpl
import io.tl.mynhentai.ui.appkit.AppDropdownItem
import io.tl.mynhentai.ui.appkit.AppListPopupColumn
import io.tl.mynhentai.ui.appkit.AppOverlayListPopup

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun MiuixDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    options: List<String>,
    selectedOption: String,
    onOptionSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    AppOverlayListPopup(
        show = expanded,
        popupModifier = modifier,
        onDismissRequest = onDismissRequest
    ) {
        AppListPopupColumn {
            options.forEachIndexed { index, option ->
                AppDropdownImpl(
                    item = AppDropdownItem(text = option.replace("-", " ")),
                    optionSize = options.size,
                    isSelected = selectedOption == option,
                    index = index,
                    onSelectedIndexChange = {
                        onOptionSelected(option)
                        onDismissRequest()
                    }
                )
            }
        }
    }
}
