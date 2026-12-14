// Copyright 2025, compose-miuix-ui contributors
// SPDX-License-Identifier: Apache-2.0
// Adapted from the Miuix example LicensePage; metadata is parsed with AboutLibraries core.

package io.tl.mynhentai.ui.about

import io.tl.mynhentai.ui.appkit.AppArrowPreference
import io.tl.mynhentai.ui.appkit.AppBackNavigationIcon
import io.tl.mynhentai.ui.appkit.AppCard
import io.tl.mynhentai.ui.appkit.AppInfiniteProgressIndicator
import io.tl.mynhentai.ui.appkit.AppScaffold
import io.tl.mynhentai.ui.appkit.AppText
import io.tl.mynhentai.ui.appkit.AppTheme
import io.tl.mynhentai.ui.appkit.AppTopBar
import io.tl.mynhentai.ui.appkit.appLayerBackdrop
import io.tl.mynhentai.ui.appkit.appScrollEndHaptic
import io.tl.mynhentai.ui.appkit.rememberAppBackdrop
import io.tl.mynhentai.ui.appkit.rememberAppScrollBehavior

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mikepenz.aboutlibraries.Libs
import io.tl.mynhentai.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val metadata by produceState<Result<Libs>?>(initialValue = null, context) {
        value = try {
            Result.success(withContext(Dispatchers.IO) {
                val json = context.resources.openRawResource(R.raw.aboutlibraries)
                    .bufferedReader()
                    .use { it.readText() }
                Libs.Builder().withJson(json).build()
            })
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Result.failure(error)
        }
    }
    val scrollBehavior = rememberAppScrollBehavior()
    val backdrop = rememberAppBackdrop()

    AppScaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.about_third_party_licenses),
                backdrop = backdrop,
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    AppBackNavigationIcon(onClick = onBack)
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize()
                .then(if (backdrop != null) Modifier.appLayerBackdrop(backdrop) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            val result = metadata
            if (result == null) {
                AppInfiniteProgressIndicator()
            } else if (result.isFailure) {
                AppText(
                    text = stringResource(R.string.about_licenses_error),
                    color = AppTheme.colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(innerPadding).padding(24.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection)
                        .appScrollEndHaptic(),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = innerPadding.calculateTopPadding() + 12.dp,
                        bottom = innerPadding.calculateBottomPadding() + 12.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(result.getOrThrow().libraries, key = { it.uniqueId }) { library ->
                        val website = library.website?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
                            ?: library.scm?.url?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
                        AppCard(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp)) {
                            AppArrowPreference(
                                title = library.name,
                                summary = listOfNotNull(
                                    library.artifactVersion,
                                    library.licenses.joinToString { it.spdxId ?: it.name }.takeIf { it.isNotBlank() }
                                ).joinToString(" · "),
                                enabled = website != null,
                                onClick = { website?.let(uriHandler::openUri) }
                            )
                        }
                    }
                }
            }
        }
    }
}
