package io.tl.mynhentai.ui.account

import io.tl.mynhentai.ui.appkit.AppArrowPreference
import io.tl.mynhentai.ui.appkit.AppBasicComponent
import io.tl.mynhentai.ui.appkit.AppBasicComponentDefaults
import io.tl.mynhentai.ui.appkit.AppButtonDefaults
import io.tl.mynhentai.ui.appkit.AppCard
import io.tl.mynhentai.ui.appkit.AppDialog
import io.tl.mynhentai.ui.appkit.AppDialogButton
import io.tl.mynhentai.ui.appkit.AppIconButton
import io.tl.mynhentai.ui.appkit.AppIcons
import io.tl.mynhentai.ui.appkit.AppScaffold
import io.tl.mynhentai.ui.appkit.AppSmallTitle
import io.tl.mynhentai.ui.appkit.AppSnackbarHostState
import io.tl.mynhentai.ui.appkit.AppSwitchPreference
import io.tl.mynhentai.ui.appkit.AppText
import io.tl.mynhentai.ui.appkit.AppTextButton
import io.tl.mynhentai.ui.appkit.AppTextField
import io.tl.mynhentai.ui.appkit.AppTheme
import io.tl.mynhentai.ui.appkit.AppTopBar
import io.tl.mynhentai.ui.appkit.appLayerBackdrop
import io.tl.mynhentai.ui.appkit.appScrollEndHaptic
import io.tl.mynhentai.ui.appkit.rememberAppBackdrop
import io.tl.mynhentai.ui.appkit.rememberAppOverscrollEffect
import io.tl.mynhentai.ui.appkit.rememberAppScrollBehavior

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.overscroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.tl.mynhentai.R
import io.tl.mynhentai.data.model.AccountProfile
import io.tl.mynhentai.data.repository.SyncPhase
import io.tl.mynhentai.data.repository.SyncProgress
import io.tl.mynhentai.ui.components.AppSnackbarHost
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountScreen(
    onBack: () -> Unit,
    onOpenGallery: (Long) -> Unit,
    viewModel: AccountViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val event by viewModel.events.collectAsState()
    val bindError by viewModel.bindError.collectAsState()
    val openGallery by viewModel.openGallery.collectAsState()

    val context = LocalContext.current
    val snackbarHostState = remember { AppSnackbarHostState() }
    var showKeyDialog by remember { mutableStateOf(false) }
    var showUnbindDialog by remember { mutableStateOf(false) }
    val keyInput = rememberTextFieldState()

    val topAppBarScrollBehavior = rememberAppScrollBehavior()
    val backdrop = rememberAppBackdrop()

    LaunchedEffect(keyInput.text) {
        if (bindError != null) viewModel.clearBindError()
    }

    LaunchedEffect(event?.id) {
        event?.let { current ->
            val message = buildString {
                append(context.getString(current.messageRes))
                current.detail?.takeIf { it.isNotBlank() }?.let { append(": $it") }
            }
            snackbarHostState.showSnackbar(message)
            if (current.messageRes == R.string.account_bound_success && showKeyDialog) {
                showKeyDialog = false
                keyInput.setTextAndPlaceCursorAtEnd("")
                viewModel.clearBindError()
            }
            viewModel.dismissEvent()
        }
    }

    LaunchedEffect(openGallery) {
        openGallery?.let {
            viewModel.consumeOpenGallery()
            onOpenGallery(it)
        }
    }

    // Close the key sheet if the bound account disappears (unbind) as a safety net.
    val boundUserId = state.account?.profile?.id
    LaunchedEffect(boundUserId) {
        if (boundUserId == null && showKeyDialog && !state.binding) {
            keyInput.setTextAndPlaceCursorAtEnd("")
        }
    }

    if (showKeyDialog) {
        AppDialog(
            show = true,
            title = stringResource(R.string.account_key_title),
            backdrop = backdrop,
            onDismissRequest = {
                showKeyDialog = false
                viewModel.clearBindError()
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppText(
                    text = stringResource(R.string.account_key_hint),
                    style = AppTheme.textStyles.footnote2,
                    color = AppTheme.colors.onSurfaceVariantSummary
                )
                AppTextField(
                    state = keyInput,
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(R.string.account_key_label),
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                    outputTransformation = OutputTransformation {
                        replace(0, length, "•".repeat(length))
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    )
                )
                val error = bindError
                if (error != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(AppTheme.colors.errorContainer)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        AppText(
                            text = stringResource(error.messageRes),
                            style = AppTheme.textStyles.body2,
                            color = AppTheme.colors.onErrorContainer
                        )
                        error.detail?.takeIf { it.isNotBlank() }?.let { detail ->
                            AppText(
                                text = detail,
                                style = AppTheme.textStyles.footnote2,
                                color = AppTheme.colors.onErrorContainer
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppDialogButton(
                        text = stringResource(R.string.account_paste),
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            val text = clipboard?.primaryClip
                                ?.takeIf { it.itemCount > 0 }
                                ?.getItemAt(0)
                                ?.coerceToText(context)
                                ?.toString()
                                ?.trim()
                            if (!text.isNullOrBlank()) keyInput.setTextAndPlaceCursorAtEnd(text)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    AppDialogButton(
                        text = if (state.binding) {
                            stringResource(R.string.account_binding)
                        } else {
                            stringResource(R.string.account_verify_bind)
                        },
                        onClick = { viewModel.bind(keyInput.text.toString()) },
                        enabled = keyInput.text.isNotBlank() && !state.binding,
                        primary = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                AppText(
                    text = stringResource(R.string.account_key_privacy),
                    style = AppTheme.textStyles.footnote2,
                    color = AppTheme.colors.onSurfaceVariantSummary
                )
                AppDialogButton(
                    text = stringResource(R.string.account_get_key),
                    onClick = { openApiKeyPage(context) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showUnbindDialog) {
        AppDialog(
            show = true,
            title = stringResource(R.string.account_unbind),
            backdrop = backdrop,
            onDismissRequest = { showUnbindDialog = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppText(
                    text = stringResource(R.string.account_unbind_confirm),
                    style = AppTheme.textStyles.body2,
                    color = AppTheme.colors.onSurfaceVariantSummary
                )
                AppDialogButton(
                    text = stringResource(R.string.cancel),
                    onClick = { showUnbindDialog = false },
                    modifier = Modifier.fillMaxWidth()
                )
                AppDialogButton(
                    text = stringResource(R.string.account_unbind),
                    onClick = {
                        showUnbindDialog = false
                        viewModel.unbind()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    destructive = true
                )
            }
        }
    }

    if (state.mergePrompt) {
        AppDialog(
            show = true,
            title = stringResource(R.string.account_merge_title),
            backdrop = backdrop,
            onDismissRequest = { viewModel.dismissMergePrompt() }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppText(
                    text = stringResource(R.string.account_merge_message, state.localFavorites),
                    style = AppTheme.textStyles.body2,
                    color = AppTheme.colors.onSurfaceVariantSummary
                )
                AppDialogButton(
                    text = stringResource(R.string.account_merge_upload),
                    onClick = { viewModel.confirmMerge(true) },
                    primary = true,
                    modifier = Modifier.fillMaxWidth()
                )
                AppDialogButton(
                    text = stringResource(R.string.account_merge_pull),
                    onClick = { viewModel.confirmMerge(false) },
                    modifier = Modifier.fillMaxWidth()
                )
                AppDialogButton(
                    text = stringResource(R.string.account_merge_later),
                    onClick = { viewModel.dismissMergePrompt() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    AppScaffold(
        contentWindowInsets = WindowInsets(0.dp),
        snackbarHost = { AppSnackbarHost(state = snackbarHostState) },
        topBar = {
            AppTopBar(
                title = stringResource(R.string.account),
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .overscroll(rememberAppOverscrollEffect())
                    .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection)
                    .appScrollEndHaptic(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = innerPadding.calculateBottomPadding() +
                        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp
                )
            ) {
                val account = state.account
                if (account == null) {
                    item {
                        UnboundSection(
                            onBind = {
                                viewModel.clearBindError()
                                showKeyDialog = true
                            },
                            onOpenApiKeyPage = { openApiKeyPage(context) }
                        )
                    }
                } else {
                    if (account.authInvalid) {
                        item {
                            Column {
                                AppSmallTitle(text = stringResource(R.string.account))
                                AppCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        AppText(
                                            text = stringResource(R.string.account_invalid_key),
                                            style = AppTheme.textStyles.body2,
                                            color = AppTheme.colors.error
                                        )
                                        AppTextButton(
                                            text = stringResource(R.string.account_rebind),
                                            onClick = {
                                                viewModel.clearBindError()
                                                showKeyDialog = true
                                            },
                                            colors = AppButtonDefaults.textButtonColorsPrimary()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Column {
                            AppSmallTitle(text = stringResource(R.string.account_profile))
                            ProfileCard(
                                profile = account.profile,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                            )
                        }
                    }

                    item {
                        Column {
                            AppSmallTitle(text = stringResource(R.string.account_sync))
                            AppCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                            ) {
                                AppBasicComponent(
                                    title = stringResource(R.string.account_cloud_favorites),
                                    endActions = {
                                        AppText(
                                            text = "${state.localFavorites}",
                                            style = AppTheme.textStyles.body2,
                                            color = AppTheme.colors.onSurfaceVariantSummary
                                        )
                                    }
                                )
                                AppBasicComponent(
                                    title = stringResource(R.string.account_pending_changes),
                                    endActions = {
                                        AppText(
                                            text = "${state.pendingCount}",
                                            style = AppTheme.textStyles.body2,
                                            color = AppTheme.colors.onSurfaceVariantSummary
                                        )
                                    }
                                )
                                AppBasicComponent(
                                    title = stringResource(R.string.account_last_sync),
                                    endActions = {
                                        AppText(
                                            text = if (account.lastSyncAt > 0L) {
                                                formatDateTime(account.lastSyncAt)
                                            } else {
                                                stringResource(R.string.account_never)
                                            },
                                            style = AppTheme.textStyles.body2,
                                            color = AppTheme.colors.onSurfaceVariantSummary
                                        )
                                    }
                                )
                                AppArrowPreference(
                                    title = if (state.syncing) {
                                        stringResource(R.string.account_syncing)
                                    } else {
                                        stringResource(R.string.account_sync_now)
                                    },
                                    summary = state.progress?.let { describeProgress(it) },
                                    enabled = !state.syncing,
                                    onClick = { viewModel.syncNow() }
                                )
                                AppArrowPreference(
                                    title = stringResource(R.string.account_random_favorite),
                                    enabled = !state.syncing,
                                    onClick = { viewModel.randomFavorite() }
                                )
                                AppSwitchPreference(
                                    checked = state.favoritesSyncEnabled,
                                    onCheckedChange = { viewModel.setFavoritesSyncEnabled(it) },
                                    title = stringResource(R.string.account_favorites_sync_switch),
                                    summary = stringResource(R.string.account_favorites_sync_summary)
                                )
                                AppSwitchPreference(
                                    checked = state.blacklistSyncEnabled,
                                    onCheckedChange = { viewModel.setBlacklistSyncEnabled(it) },
                                    title = stringResource(R.string.account_blacklist_sync_switch),
                                    summary = stringResource(R.string.account_blacklist_sync_summary)
                                )
                            }
                        }
                    }

                    item {
                        Column {
                            AppSmallTitle(text = stringResource(R.string.account_key))
                            AppCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                            ) {
                                AppArrowPreference(
                                    title = stringResource(R.string.account_change_key),
                                    onClick = {
                                        viewModel.clearBindError()
                                        showKeyDialog = true
                                    }
                                )
                                AppArrowPreference(
                                    title = stringResource(R.string.account_get_key),
                                    summary = stringResource(R.string.account_get_key_summary),
                                    onClick = { openApiKeyPage(context) }
                                )
                                AppArrowPreference(
                                    title = stringResource(R.string.account_unbind),
                                    titleColor = AppBasicComponentDefaults.titleColor(
                                        color = AppTheme.colors.error
                                    ),
                                    onClick = { showUnbindDialog = true }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun TextFieldState.setTextAndPlaceCursorAtEnd(text: String) {
    edit {
        replace(0, length, text)
        selection = TextRange(text.length)
    }
}

@Composable
private fun UnboundSection(
    onBind: () -> Unit,
    onOpenApiKeyPage: () -> Unit,
) {
    Column {
        AppSmallTitle(text = stringResource(R.string.account))
        AppCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
        ) {
            AppBasicComponent(
                title = stringResource(R.string.account_bind),
                summary = stringResource(R.string.account_bind_summary),
                onClick = onBind
            )
            AppBasicComponent(
                title = stringResource(R.string.account_get_key),
                summary = stringResource(R.string.account_get_key_summary),
                onClick = onOpenApiKeyPage
            )
        }
        Column(modifier = Modifier.padding(top = 12.dp)) {
            AppSmallTitle(text = stringResource(R.string.account_about_title))
            AppCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            ) {
                AppText(
                    text = stringResource(R.string.account_about_body),
                    style = AppTheme.textStyles.body2,
                    color = AppTheme.colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileCard(
    profile: AccountProfile,
    modifier: Modifier = Modifier,
) {
    AppCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AccountAvatar(avatarUrl = profile.avatarUrl, size = 56.dp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    AppText(
                        text = profile.username,
                        style = AppTheme.textStyles.title3,
                        color = AppTheme.colors.onSurface
                    )
                    AppText(
                        text = stringResource(R.string.account_uid, profile.id),
                        style = AppTheme.textStyles.footnote2,
                        color = AppTheme.colors.onSurfaceVariantSummary
                    )
                }
            }
            if (profile.about.isNotBlank()) {
                AppText(
                    text = profile.about,
                    style = AppTheme.textStyles.body2,
                    color = AppTheme.colors.onSurface,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (profile.favoriteTags.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AppText(
                        text = stringResource(R.string.account_favorite_tags),
                        style = AppTheme.textStyles.footnote2,
                        color = AppTheme.colors.onSurfaceVariantSummary
                    )
                    AppText(
                        text = profile.favoriteTags,
                        style = AppTheme.textStyles.body2,
                        color = AppTheme.colors.onSurface
                    )
                }
            }
            if (profile.roles.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    profile.roles.forEach { role ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(AppTheme.colors.tertiaryContainer)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            AppText(
                                text = role,
                                style = AppTheme.textStyles.footnote2,
                                color = AppTheme.colors.onTertiaryContainer
                            )
                        }
                    }
                }
            }
            AppText(
                text = stringResource(
                    R.string.account_bound_at,
                    if (profile.boundAt > 0L) formatDateTime(profile.boundAt) else "—"
                ),
                style = AppTheme.textStyles.footnote2,
                color = AppTheme.colors.onSurfaceVariantSummary
            )
        }
    }
}

@Composable
private fun describeProgress(progress: SyncProgress): String = when (progress.phase) {
    SyncPhase.PUSH_FAVORITES -> stringResource(
        R.string.account_progress_push,
        progress.current,
        progress.total
    )
    SyncPhase.MERGE_FAVORITES -> stringResource(
        R.string.account_progress_merge,
        progress.current,
        progress.total
    )
    SyncPhase.PULL_FAVORITES -> stringResource(
        R.string.account_progress_pull,
        progress.current,
        progress.total
    )
    SyncPhase.PUSH_BLACKLIST -> stringResource(R.string.account_progress_blacklist_push)
    SyncPhase.PULL_BLACKLIST -> stringResource(R.string.account_progress_blacklist_pull)
    SyncPhase.DONE -> stringResource(R.string.account_sync_success)
}

private fun formatDateTime(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))

private fun openApiKeyPage(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://nhentai.net/user/settings#apikeys"))
        )
    }
}
