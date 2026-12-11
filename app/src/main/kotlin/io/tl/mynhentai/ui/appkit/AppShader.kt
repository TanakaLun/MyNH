package io.tl.mynhentai.ui.appkit

import androidx.compose.ui.graphics.Brush
import top.yukonga.miuix.kmp.material.asBrush

// Both themes share the app's existing platform shader animation.
typealias AppRuntimeShader = top.yukonga.miuix.kmp.material.RuntimeShader

fun AppRuntimeShader(source: String): AppRuntimeShader = top.yukonga.miuix.kmp.material.RuntimeShader(source)

fun AppRuntimeShader.appAsBrush(): Brush = asBrush()
fun appIsRuntimeShaderSupported(): Boolean = top.yukonga.miuix.kmp.material.isRuntimeShaderSupported()
