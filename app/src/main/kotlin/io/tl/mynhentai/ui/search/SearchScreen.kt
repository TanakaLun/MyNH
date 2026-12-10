package io.tl.mynhentai.ui.search

import io.tl.mynhentai.ui.appkit.AppCard
import io.tl.mynhentai.ui.appkit.AppIcon
import io.tl.mynhentai.ui.appkit.AppIconButton
import io.tl.mynhentai.ui.appkit.AppIcons
import io.tl.mynhentai.ui.appkit.AppInputField
import io.tl.mynhentai.ui.appkit.AppScaffold
import io.tl.mynhentai.ui.appkit.AppText
import io.tl.mynhentai.ui.appkit.AppTheme
import io.tl.mynhentai.ui.appkit.AppTopBar
import io.tl.mynhentai.ui.appkit.appLayerBackdrop
import io.tl.mynhentai.ui.appkit.appScrollEndHaptic
import io.tl.mynhentai.ui.appkit.rememberAppBackdrop
import io.tl.mynhentai.ui.appkit.rememberAppScrollBehavior

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.tl.mynhentai.R
import org.koin.androidx.compose.koinViewModel

@Composable
fun SearchScreen(
    initialQuery: String = "",
    onBack: () -> Unit,
    onSearch: (String) -> Unit,
    viewModel: SearchViewModel = koinViewModel()
) {
    val searchHistory by viewModel.searchHistory.collectAsState()
    var query by remember { mutableStateOf(initialQuery) }
    val topAppBarScrollBehavior = rememberAppScrollBehavior()
    val backdrop = rememberAppBackdrop()

    LaunchedEffect(initialQuery) {
        if (initialQuery.isNotBlank()) {
            onSearch(initialQuery)
        }
    }

    AppScaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.search),
                backdrop = backdrop,
                scrollBehavior = topAppBarScrollBehavior,
                navigationIcon = {
                    AppIconButton(
                        onClick = onBack,
                        icon = AppIcons.Back,
                        contentDescription = stringResource(R.string.back)
                    )
                }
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
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier.padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                ) {
                    AppInputField(
                        query = query,
                        onQueryChange = { query = it },
                        onSearch = { q ->
                            if (q.isNotBlank()) {
                                onSearch(q)
                            }
                        },
                        expanded = true,
                        onExpandedChange = {},
                        label = stringResource(R.string.search_hint)
                    )
                }
                AppText(
                    text = stringResource(R.string.cancel),
                    modifier = Modifier
                        .padding(start = 8.dp, end = 16.dp)
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            onClick = onBack
                        ),
                    style = AppTheme.textStyles.title4
                        .copy(fontWeight = FontWeight.Bold),
                    color = AppTheme.colors.primary
                )
            }

            if (searchHistory.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection)
                        .appScrollEndHaptic(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    items(searchHistory, key = { it }) { historyItem ->
                        AppCard(
                            modifier = Modifier.padding(bottom = 4.dp),
                            insideMargin = PaddingValues(0.dp),
                            showIndication = true,
                            onClick = {
                                query = historyItem
                                onSearch(historyItem)
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppIcon(
                                    AppIcons.Recent,
                                    contentDescription = null,
                                    tint = AppTheme.colors.onSurfaceVariantSummary,
                                    modifier = Modifier.size(20.dp)
                                )
                                AppText(
                                    text = historyItem,
                                    modifier = Modifier.weight(1f)
                                )
                                AppIconButton(onClick = { viewModel.removeHistoryItem(historyItem) }) {
                                    AppIcon(
                                        AppIcons.Close,
                                        contentDescription = "Remove",
                                        tint = AppTheme.colors.onSurfaceVariantSummary
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    AppText(stringResource(R.string.search_empty))
                }
            }
        }
        }
    }
}
