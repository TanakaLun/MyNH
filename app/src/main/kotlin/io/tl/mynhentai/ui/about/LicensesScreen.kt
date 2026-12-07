// Copyright 2025, compose-miuix-ui contributors
// SPDX-License-Identifier: Apache-2.0
// Adapted from the Miuix example LicensePage; metadata is parsed with AboutLibraries core.

package io.tl.mynhentai.ui.about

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
import io.tl.mynhentai.ui.components.AppIconButton
import io.tl.mynhentai.ui.components.AppTopBar
import io.tl.mynhentai.ui.components.rememberSurfaceBackdrop
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val metadata by produceState<Result<Libs>?>(initialValue = null, context) {
        value = try {
            Result.success(withContext(Dispatchers.IO) {
                val json = context.assets.open("aboutlibraries.json").bufferedReader().use { it.readText() }
                Libs.Builder().withJson(json).build()
            })
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Result.failure(error)
        }
    }
    val scrollBehavior = MiuixScrollBehavior()
    val backdrop = rememberSurfaceBackdrop()

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.about_third_party_licenses),
                backdrop = backdrop,
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    AppIconButton(
                        onClick = onBack,
                        icon = MiuixIcons.Back,
                        contentDescription = stringResource(R.string.back)
                    )
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            val result = metadata
            if (result == null) {
                InfiniteProgressIndicator()
            } else if (result.isFailure) {
                Text(
                    text = stringResource(R.string.about_licenses_error),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(innerPadding).padding(24.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection)
                        .scrollEndHaptic(),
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
                        Card(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp)) {
                            ArrowPreference(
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
