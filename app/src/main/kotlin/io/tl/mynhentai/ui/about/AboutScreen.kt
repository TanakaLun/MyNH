// Copyright 2025, compose-miuix-ui contributors
// SPDX-License-Identifier: Apache-2.0
// Adapted from the Miuix example AboutPage for MyNH navigation, content and settings.

package io.tl.mynhentai.ui.about

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalUriHandler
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
import io.tl.mynhentai.ui.components.AppBackNavigationIcon
import io.tl.mynhentai.ui.components.BlurredBar
import io.tl.mynhentai.ui.components.LocalSurfaceEffect
import io.tl.mynhentai.ui.components.SurfaceEffect
import io.tl.mynhentai.ui.components.rememberSurfaceBackdrop
import org.koin.compose.koinInject
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private const val PROJECT_URL = "https://github.com/TanakaLun/MyNH"
private const val MIUIX_URL = "https://github.com/compose-miuix-ui/miuix"

@Composable
fun AboutScreen(onBack: () -> Unit, onLicensesClick: () -> Unit) {
    val listState = rememberLazyListState()
    val scrollBehavior = MiuixScrollBehavior()
    val contentUnderTopBar by remember(listState) {
        derivedStateOf { listState.canScrollBackward }
    }
    val glassStyle = LocalSurfaceEffect.current == SurfaceEffect.GLASS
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
    // Foreground materials sample only the background, never the logo or text themselves.
    val foregroundBackdrop = rememberSurfaceBackdrop()
    val foregroundMaterial = aboutForegroundMaterial(foregroundBackdrop)
    val uriHandler = LocalUriHandler.current
    val powerSaveModeTracker: PowerSaveModeTracker = koinInject()
    val powerSaveMode by powerSaveModeTracker.isPowerSaveMode.collectAsState()
    val logoHeightPx = remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            if (glassStyle) {
                // Like the example, let the glass bar supply the button's backdrop and
                // animated material as soon as content scrolls underneath the bar.
                GlassTopAppBar(
                    title = stringResource(R.string.about),
                    isContentScrolled = contentUnderTopBar,
                    expandable = false,
                    backdrop = backdrop,
                    progressiveBlur = backdrop != null,
                    scrollBehavior = scrollBehavior,
                    titleAlpha = { titleAlpha },
                    navigationIcon = {
                        AppBackNavigationIcon(onClick = onBack)
                    }
                )
            } else {
                BlurredBar(backdrop = backdrop, blurEnabled = collapsed) {
                    TopAppBar(
                        title = stringResource(R.string.about),
                        expandable = false,
                        scrollBehavior = scrollBehavior,
                        titleColor = MiuixTheme.colorScheme.onSurface.copy(alpha = titleAlpha),
                        color = if (collapsed && backdrop == null) MiuixTheme.colorScheme.surface else Color.Transparent,
                        navigationIcon = {
                            AppBackNavigationIcon(onClick = onBack)
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        BgEffectBackground(
            dynamicBackground = !powerSaveMode,
            isOs3Effect = true,
            isFullSize = true,
            bgModifier = if (foregroundBackdrop != null) Modifier.layerBackdrop(foregroundBackdrop) else Modifier,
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
                        val logoColor = MiuixTheme.colorScheme.onBackground
                        Canvas(
                            modifier = Modifier.size(88.dp)
                                .graphicsLayer {
                                    val progress = ((scrollProgress - 0.35f) / 0.15f).coerceIn(0f, 1f)
                                    alpha = 1f - progress
                                    scaleX = 1f - progress * 0.05f
                                    scaleY = scaleX
                                }
                                .then(foregroundMaterial)
                        ) {
                            val n = Path().apply {
                                moveTo(size.width * 0.23f, size.height * 0.78f)
                                lineTo(size.width * 0.23f, size.height * 0.22f)
                                lineTo(size.width * 0.77f, size.height * 0.78f)
                                lineTo(size.width * 0.77f, size.height * 0.22f)
                            }
                            drawPath(
                                path = n,
                                color = logoColor,
                                style = Stroke(
                                    width = size.minDimension * 0.16f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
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
                            }.then(foregroundMaterial)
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
                        modifier = Modifier.fillMaxSize()
                            .nestedScroll(scrollBehavior.nestedScrollConnection)
                            .scrollEndHaptic(),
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
}

/** The example's foreground blur: the drawn content masks the blended background texture. */
@Composable
private fun aboutForegroundMaterial(backdrop: LayerBackdrop?): Modifier {
    if (backdrop == null) return Modifier
    val dark = isSystemInDarkTheme()
    val blendColors = remember(dark) {
        if (dark) {
            listOf(
                BlendColorEntry(Color(0xe6a1a1a1), BlurBlendMode.ColorDodge),
                BlendColorEntry(Color(0x4de6e6e6), BlurBlendMode.LinearLight),
                BlendColorEntry(Color(0xff1af500), BlurBlendMode.Lab)
            )
        } else {
            listOf(
                BlendColorEntry(Color(0xcc4a4a4a), BlurBlendMode.ColorBurn),
                BlendColorEntry(Color(0xff4f4f4f), BlurBlendMode.LinearLight),
                BlendColorEntry(Color(0xff1af200), BlurBlendMode.Lab)
            )
        }
    }
    return Modifier.textureBlur(
        backdrop = backdrop,
        shape = RoundedCornerShape(16.dp),
        blurRadius = 100f,
        noiseCoefficient = BlurDefaults.NoiseCoefficient,
        colors = BlurDefaults.blurColors(blendColors = blendColors),
        contentBlendMode = BlendMode.DstIn
    )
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
