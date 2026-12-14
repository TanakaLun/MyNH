package io.tl.mynhentai.ui.appkit

import androidx.compose.runtime.staticCompositionLocalOf

enum class UiStyle { MIUIX, COUI }

val LocalUiStyle = staticCompositionLocalOf { UiStyle.MIUIX }
