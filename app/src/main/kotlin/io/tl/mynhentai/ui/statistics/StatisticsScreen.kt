package io.tl.mynhentai.ui.statistics

import io.tl.mynhentai.ui.appkit.AppCard
import io.tl.mynhentai.ui.appkit.AppScaffold
import io.tl.mynhentai.ui.appkit.AppSegmentedTabRow
import io.tl.mynhentai.ui.appkit.AppSmallTitle
import io.tl.mynhentai.ui.appkit.AppText
import io.tl.mynhentai.ui.appkit.AppTheme
import io.tl.mynhentai.ui.appkit.AppTopBar
import io.tl.mynhentai.ui.appkit.appLayerBackdrop
import io.tl.mynhentai.ui.appkit.appScrollEndHaptic
import io.tl.mynhentai.ui.appkit.rememberAppBackdrop
import io.tl.mynhentai.ui.appkit.rememberAppFlatBackdrop
import io.tl.mynhentai.ui.appkit.rememberAppOverscrollEffect
import io.tl.mynhentai.ui.appkit.rememberAppScrollBehavior

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.overscroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.tl.mynhentai.R
import io.tl.mynhentai.ui.components.LocalSurfaceEffect
import io.tl.mynhentai.ui.components.SurfaceEffect
import io.tl.mynhentai.ui.statistics.components.ActivityTrailCard
import io.tl.mynhentai.ui.statistics.components.DailyBarChart
import io.tl.mynhentai.ui.statistics.components.HabitCard
import io.tl.mynhentai.ui.statistics.components.OverviewCard
import io.tl.mynhentai.ui.statistics.components.SearchPreferenceCard
import io.tl.mynhentai.ui.statistics.components.TasteProfileCard
import io.tl.mynhentai.ui.statistics.components.TopTagsCard
import io.tl.mynhentai.ui.statistics.components.YearHeatmap
import org.koin.androidx.compose.koinViewModel

@Composable
fun StatisticsScreen(
    bottomNavPadding: Dp = 0.dp,
    onItemClick: (Long) -> Unit,
    onSearchClick: (String) -> Unit,
    viewModel: StatisticsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()

    val topAppBarScrollBehavior = rememberAppScrollBehavior()
    val backdrop = rememberAppBackdrop()
    val effect = LocalSurfaceEffect.current
    val useCouiTabs = io.tl.mynhentai.ui.appkit.LocalUiStyle.current == io.tl.mynhentai.ui.appkit.UiStyle.COUI
    val surfaceColor = AppTheme.colors.surface
    // Flat recording layer used by the in-list segmented tab row so it never samples itself.
    val glassTabBackdrop = rememberAppFlatBackdrop(surfaceColor)

    AppScaffold(
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.statistics),
                backdrop = backdrop,
                scrollBehavior = topAppBarScrollBehavior,
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (backdrop != null) Modifier.appLayerBackdrop(backdrop)
                    else Modifier
                )
                .then(
                    if (effect == SurfaceEffect.GLASS) Modifier.appLayerBackdrop(glassTabBackdrop)
                    else Modifier
                )
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .overscroll(rememberAppOverscrollEffect())
                    .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection)
                    .appScrollEndHaptic(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = innerPadding.calculateBottomPadding() + bottomNavPadding +
                        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp
                )
            ) {
                item {
                    Section(title = stringResource(R.string.stats_overview)) {
                        OverviewCard(
                            stats = state.stats,
                            modifier = Modifier.sectionCardModifier()
                        )
                    }
                }

                item {
                    Section(title = stringResource(R.string.stats_heatmap)) {
                        ChartCard {
                            YearHeatmap(daily = state.stats.daily)
                        }
                    }
                }

                item {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppSmallTitle(
                                text = stringResource(R.string.stats_daily),
                                modifier = Modifier.weight(1f)
                            )
                            if (useCouiTabs) {
                                AppSegmentedTabRow(
                                    tabs = listOf(stringResource(R.string.stats_range_7), stringResource(R.string.stats_range_30)),
                                    selectedIndex = if (state.rangeDays == 7) 0 else 1,
                                    onSelect = { viewModel.setRangeDays(if (it == 0) 7 else 30) },
                                    backdrop = glassTabBackdrop,
                                )
                            } else if (effect != SurfaceEffect.GLASS) {
                                RangeSelector(
                                    selected = state.rangeDays,
                                    onSelect = viewModel::setRangeDays
                                )
                            }
                        }
                        if (effect == SurfaceEffect.GLASS) {
                            AppSegmentedTabRow(
                                tabs = listOf(
                                    stringResource(R.string.stats_range_7),
                                    stringResource(R.string.stats_range_30)
                                ),
                                selectedIndex = if (state.rangeDays == 7) 0 else 1,
                                onSelect = { index -> viewModel.setRangeDays(if (index == 0) 7 else 30) },
                                backdrop = glassTabBackdrop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                surfaceAlpha = 1f
                            )
                        }
                        ChartCard {
                            DailyBarChart(
                                daily = state.stats.daily,
                                rangeDays = state.rangeDays
                            )
                        }
                    }
                }

                item {
                    Section(title = stringResource(R.string.stats_top_tags)) {
                        TopTagsCard(
                            topTags = state.stats.topTags,
                            modifier = Modifier.sectionCardModifier()
                        )
                    }
                }

                item {
                    Section(title = stringResource(R.string.stats_taste_profile)) {
                        TasteProfileCard(
                            tagGroups = state.stats.tagGroups,
                            modifier = Modifier.sectionCardModifier()
                        )
                    }
                }

                item {
                    Section(title = stringResource(R.string.stats_habits)) {
                        HabitCard(
                            habits = state.stats.habits,
                            modifier = Modifier.sectionCardModifier()
                        )
                    }
                }

                if (state.recordQueries) {
                    item {
                        Section(title = stringResource(R.string.stats_search_preferences)) {
                            SearchPreferenceCard(
                                topSearches = state.stats.topSearches,
                                recentSearches = state.stats.recentSearches,
                                onSearchClick = onSearchClick,
                                modifier = Modifier.sectionCardModifier()
                            )
                        }
                    }
                }

                item {
                    Section(title = stringResource(R.string.stats_activity_trail)) {
                        ActivityTrailCard(
                            trail = state.stats.trail,
                            resolveCover = viewModel::resolveCover,
                            onItemClick = onItemClick,
                            onSearchClick = onSearchClick,
                            modifier = Modifier.sectionCardModifier()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Section(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column {
        AppSmallTitle(text = title)
        content()
    }
}

@Composable
private fun ChartCard(content: @Composable ColumnScope.() -> Unit) {
    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            content()
        }
    }
}

private fun Modifier.sectionCardModifier(): Modifier =
    this.fillMaxWidth().padding(horizontal = 12.dp)

@Composable
private fun RangeSelector(
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(AppTheme.colors.surfaceVariant)
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        listOf(7, 30).forEach { days ->
            val active = days == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (active) AppTheme.colors.primary else Color.Transparent
                    )
                    .clickable { onSelect(days) }
                    .padding(horizontal = 12.dp, vertical = 3.dp)
            ) {
                AppText(
                    text = stringResource(
                        if (days == 7) R.string.stats_range_7 else R.string.stats_range_30
                    ),
                    style = AppTheme.textStyles.footnote2,
                    color = if (active) {
                        AppTheme.colors.onPrimary
                    } else {
                        AppTheme.colors.onSurfaceVariantSummary
                    }
                )
            }
        }
    }
}
