// Copyright 2025, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
// Adapted from coui/example AboutPage for MyNH application information and links.
package io.tl.mynhentai.ui.appkit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.suqi8.coui.kmp.basic.BasicComponent
import io.github.suqi8.coui.kmp.basic.ButtonDefaults
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.TextButton
import io.github.suqi8.coui.kmp.preference.ArrowPreference
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.rememberCOUIFlingBehavior
import io.tl.mynhentai.BuildConfig
import io.tl.mynhentai.R

private const val ProjectUrl = "https://github.com/TanakaLun/MyNH"

/** The example's ColorOS About-device layout, populated with this application's information. */
@Composable
fun AppCouiAboutPage(onBack: () -> Unit, onLicensesClick: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    val scrollBehavior = rememberAppScrollBehavior()
    val backdrop = rememberAppBackdrop()
    val listState = rememberLazyListState()
    val cardModifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)
    AppScaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.about),
                backdrop = backdrop,
                scrollBehavior = scrollBehavior,
                navigationIcon = { AppBackNavigationIcon(onClick = onBack) },
            )
        },
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize()
                .appLayerBackdrop(backdrop)
                .appScrollEndHaptic()
                .appOverScrollVertical()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + 12.dp,
                bottom = padding.calculateBottomPadding(),
            ),
            flingBehavior = rememberCOUIFlingBehavior(),
        ) {
            item(key = "hero") {
                CouiAboutHero { uriHandler.openUri(ProjectUrl) }
            }
            item(key = "summary") {
                Card(modifier = cardModifier) {
                    CardListGroup {
                        item {
                            BasicComponent(
                                title = stringResource(R.string.about_name),
                                endActions = { CouiAboutEndValue(stringResource(R.string.app_name)) },
                            )
                        }
                        item {
                            BasicComponent(
                                title = stringResource(R.string.about_package),
                                endActions = { CouiAboutEndValue(BuildConfig.APPLICATION_ID) },
                            )
                        }
                    }
                }
            }
            item(key = "details") {
                PreferenceCategory(title = stringResource(R.string.about_group_details))
                Card(modifier = cardModifier) {
                    CardListGroup {
                        item {
                            BasicComponent(
                                title = stringResource(R.string.about_version_label),
                                endActions = { CouiAboutEndValue("${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})") },
                            )
                        }
                        item {
                            BasicComponent(
                                title = stringResource(R.string.about_design_language),
                                endActions = { CouiAboutEndValue("ColorOS 17 · COUI 17") },
                            )
                        }
                        item {
                            BasicComponent(
                                title = stringResource(R.string.about_platforms),
                                endActions = { CouiAboutEndValue("Android") },
                            )
                        }
                    }
                }
            }
            item(key = "community") {
                PreferenceCategory(title = stringResource(R.string.about_group_community))
                Card(modifier = cardModifier) {
                    CardListGroup {
                        item {
                            ArrowPreference(
                                title = stringResource(R.string.about_view_source),
                                endActions = { CouiAboutEndValue("GitHub") },
                                onClick = { uriHandler.openUri(ProjectUrl) },
                            )
                        }
                        item {
                            ArrowPreference(
                                title = stringResource(R.string.about_report_issue),
                                endActions = { CouiAboutEndValue("GitHub") },
                                onClick = { uriHandler.openUri("$ProjectUrl/issues") },
                            )
                        }
                    }
                }
            }
            item(key = "legal") {
                PreferenceCategory(title = stringResource(R.string.about_group_legal))
                Card(modifier = cardModifier) {
                    CardListGroup {
                        item {
                            ArrowPreference(
                                title = stringResource(R.string.about_license),
                                endActions = { CouiAboutEndValue("MIT") },
                                onClick = { uriHandler.openUri("$ProjectUrl/blob/HEAD/LICENSE") },
                            )
                        }
                        item {
                            ArrowPreference(
                                title = stringResource(R.string.about_third_party_licenses),
                                onClick = onLicensesClick,
                            )
                        }
                    }
                }
            }
            item(key = "tail") { Spacer(Modifier.height(32.dp)) }
        }
    }
}

@Composable
private fun CouiAboutHero(onViewSource: () -> Unit) {
    val colors = COUITheme.colorScheme
    val background = Brush.linearGradient(
        listOf(colors.violet, colors.primary, colors.cyan),
        start = Offset.Zero,
        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
    )
    Box(
        modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)
            .fillMaxWidth().height(240.dp).clip(RoundedCornerShape(24.dp)).background(background),
    ) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset.Zero,
                    radius = 900f,
                ),
            ),
        )
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 46.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.app_name),
                color = Color.White,
                fontSize = 52.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                color = Color(0xD9FFFFFF),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
            TextButton(
                text = stringResource(R.string.about_view_source),
                onClick = onViewSource,
                modifier = Modifier.padding(top = 20.dp),
                minHeight = 40.dp,
                insideMargin = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                colors = ButtonDefaults.textButtonColorsTransparent(textColor = Color.White),
                textStyle = COUITheme.textStyles.buttonM,
            )
        }
    }
}

@Composable
private fun CouiAboutEndValue(text: String) {
    Text(
        text = text,
        style = COUITheme.textStyles.bodyM,
        color = COUITheme.colorScheme.labelTertiary,
        textAlign = TextAlign.End,
    )
}
