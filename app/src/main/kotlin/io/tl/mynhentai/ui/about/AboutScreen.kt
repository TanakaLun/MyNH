// Copyright 2025, compose-miuix-ui contributors
// SPDX-License-Identifier: Apache-2.0
// Adapted from the Miuix example AboutPage for MyNH navigation, content and settings.

package io.tl.mynhentai.ui.about

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.tl.mynhentai.BuildConfig
import io.tl.mynhentai.R
import io.tl.mynhentai.data.local.PowerSaveModeTracker
import io.tl.mynhentai.ui.about.effect.BgEffectBackground
import io.tl.mynhentai.ui.components.AppBottomSheet
import io.tl.mynhentai.ui.components.AppDropdownPreference
import io.tl.mynhentai.ui.components.AppIconButton
import io.tl.mynhentai.ui.components.BlurredBar
import io.tl.mynhentai.ui.components.rememberSurfaceBackdrop
import org.koin.compose.koinInject
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private const val PROJECT_URL = "https://github.com/TanakaLun/MyNH"
private const val MIUIX_URL = "https://github.com/compose-miuix-ui/miuix"

@Composable
fun AboutScreen(onBack: () -> Unit, onLicensesClick: () -> Unit) {
    val listState = rememberLazyListState()
    val scrollProgress by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                val spacer = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "logoSpacer" }
                if (spacer != null && spacer.size > 0) {
                    (listState.firstVisibleItemScrollOffset.toFloat() / spacer.size).coerceIn(0f, 1f)
                } else 0f
            }
        }
    }
    val collapsed by remember { derivedStateOf { scrollProgress == 1f } }
    val showTitle by remember { derivedStateOf { scrollProgress >= 0.45f } }
    val titleAlpha by animateFloatAsState(
        targetValue = if (showTitle) 1f else 0f,
        animationSpec = tween(200),
        label = "aboutTitle"
    )
    val backdrop = rememberSurfaceBackdrop()
    val uriHandler = LocalUriHandler.current
    val powerSaveModeTracker: PowerSaveModeTracker = koinInject()
    val powerSaveMode by powerSaveModeTracker.isPowerSaveMode.collectAsState()
    val shaderSupported = isRuntimeShaderSupported()
    var dynamicBackground by rememberSaveable { mutableStateOf(true) }
    var fullScreenBackground by rememberSaveable { mutableStateOf(true) }
    var os3Effect by rememberSaveable { mutableStateOf(true) }
    var showBackgroundSettings by rememberSaveable { mutableStateOf(false) }
    val logoHeightPx = remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            BlurredBar(backdrop = backdrop, blurEnabled = collapsed) {
                TopAppBar(
                    title = stringResource(R.string.about),
                    expandable = false,
                    titleColor = MiuixTheme.colorScheme.onSurface.copy(alpha = titleAlpha),
                    color = if (collapsed && backdrop == null) MiuixTheme.colorScheme.surface else Color.Transparent,
                    navigationIcon = {
                        AppIconButton(
                            onClick = onBack,
                            icon = MiuixIcons.Back,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                )
            }
        }
    ) { innerPadding ->
        BgEffectBackground(
            dynamicBackground = dynamicBackground && !powerSaveMode,
            isOs3Effect = os3Effect,
            isFullSize = fullScreenBackground,
            modifier = Modifier.fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
            alpha = { 1f - scrollProgress }
        ) {
            Layout(
                modifier = Modifier.fillMaxSize(),
                content = {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .padding(top = innerPadding.calculateTopPadding() + 92.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(88.dp)
                                .graphicsLayer {
                                    val progress = ((scrollProgress - 0.35f) / 0.15f).coerceIn(0f, 1f)
                                    alpha = 1f - progress
                                    scaleX = 1f - progress * 0.05f
                                    scaleY = scaleX
                                }
                                .clip(RoundedCornerShape(24.dp))
                                .background(MiuixTheme.colorScheme.primary)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_launcher_foreground),
                                contentDescription = null,
                                modifier = Modifier.size(88.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.app_name),
                            color = MiuixTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold,
                            fontSize = 35.sp,
                            modifier = Modifier.padding(top = 12.dp, bottom = 5.dp).graphicsLayer {
                                val progress = ((scrollProgress - 0.20f) / 0.15f).coerceIn(0f, 1f)
                                alpha = 1f - progress
                                scaleX = 1f - progress * 0.05f
                                scaleY = scaleX
                            }
                        )
                        Text(
                            text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().graphicsLayer {
                                val progress = ((scrollProgress - 0.05f) / 0.15f).coerceIn(0f, 1f)
                                alpha = 1f - progress
                                scaleX = 1f - progress * 0.05f
                                scaleY = scaleX
                            }
                        )
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize().scrollEndHaptic(),
                        contentPadding = PaddingValues(top = innerPadding.calculateTopPadding())
                    ) {
                        item(key = "logoSpacer") {
                            Box(
                                Modifier.fillMaxWidth()
                                    .layout { measurable, constraints ->
                                        val height = (logoHeightPx.intValue - innerPadding.calculateTopPadding().roundToPx() + 126.dp.roundToPx()).coerceAtLeast(0)
                                        val placeable = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
                                        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                                    }
                                    .clickable(
                                        enabled = shaderSupported,
                                        onClickLabel = stringResource(R.string.about_background_settings),
                                        indication = null,
                                        interactionSource = null
                                    ) { showBackgroundSettings = true }
                            )
                        }
                        item(key = "about") {
                            Box {
                                // Keep enough scroll range to collapse the entire header, even on tall screens.
                                Spacer(Modifier.fillParentMaxHeight())
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                        .padding(bottom = innerPadding.calculateBottomPadding() + 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    AboutCard {
                                        AboutLink(R.string.about_view_source, "GitHub") { uriHandler.openUri(PROJECT_URL) }
                                        AboutLink(R.string.about_report_issue, "GitHub") { uriHandler.openUri("$PROJECT_URL/issues") }
                                    }
                                    AboutCard {
                                        AboutLink(R.string.about_license, "MIT") { uriHandler.openUri("$PROJECT_URL/blob/HEAD/LICENSE") }
                                        ArrowPreference(
                                            title = stringResource(R.string.about_third_party_licenses),
                                            onClick = onLicensesClick
                                        )
                                        ArrowPreference(
                                            title = stringResource(R.string.about_miuix),
                                            summary = stringResource(R.string.about_miuix_summary),
                                            onClick = { uriHandler.openUri(MIUIX_URL) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            ) { measurables, constraints ->
                val relaxed = constraints.copy(minWidth = 0, minHeight = 0)
                val logo = measurables[0].measure(relaxed)
                if (logoHeightPx.intValue != logo.height) logoHeightPx.intValue = logo.height
                val list = measurables[1].measure(relaxed)
                val width = constraints.constrainWidth(maxOf(logo.width, list.width))
                val height = constraints.constrainHeight(maxOf(logo.height, list.height))
                layout(width, height) {
                    logo.placeRelative(0, 0)
                    list.placeRelative(0, 0)
                }
            }
        }
    }

    AppBottomSheet(
        show = showBackgroundSettings,
        title = stringResource(R.string.about_background_effect),
        onDismissRequest = { showBackgroundSettings = false },
        backdrop = null
    ) {
        Column {
            AppDropdownPreference(
                title = stringResource(R.string.about_effect_variant),
                items = listOf("OS2", "OS3"),
                selectedIndex = if (os3Effect) 1 else 0,
                onSelectedIndexChange = { os3Effect = it == 1 },
                backdrop = null
            )
            SwitchPreference(
                title = stringResource(R.string.about_dynamic_background),
                checked = dynamicBackground,
                enabled = !powerSaveMode,
                onCheckedChange = { dynamicBackground = it }
            )
            SwitchPreference(
                title = stringResource(R.string.about_fullscreen_background),
                checked = fullScreenBackground,
                onCheckedChange = { fullScreenBackground = it }
            )
            Spacer(Modifier.height(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()))
        }
    }
}

@Composable
private fun AboutCard(content: @Composable () -> Unit) {
    if (rememberSurfaceBackdrop() != null) {
        GlassCard(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp)) { content() }
    } else {
        Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp)) { content() }
    }
}

@Composable
private fun AboutLink(titleRes: Int, label: String, onClick: () -> Unit) {
    ArrowPreference(
        title = stringResource(titleRes),
        endActions = {
            Text(
                text = label,
                fontSize = MiuixTheme.textStyles.body2.fontSize,
                color = MiuixTheme.colorScheme.onSurfaceVariantActions
            )
        },
        onClick = onClick
    )
}
