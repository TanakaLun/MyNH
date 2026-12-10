package io.tl.mynhentai.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.overscroll
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.pow
import kotlinx.coroutines.launch
import io.tl.mynhentai.R
import io.tl.mynhentai.data.local.BackupData
import io.tl.mynhentai.data.local.AccountStore
import io.tl.mynhentai.ui.reader.turn.PageAnimation
import io.tl.mynhentai.data.local.PowerSaveModeTracker
import io.tl.mynhentai.data.local.SettingsHelper
import io.tl.mynhentai.ui.account.AccountAvatar
import io.tl.mynhentai.ui.components.AppBottomSheet
import io.tl.mynhentai.ui.components.AppDialog
import io.tl.mynhentai.ui.components.AppDialogButton
import io.tl.mynhentai.ui.components.AppDropdownPreference
import io.tl.mynhentai.ui.components.AppTopBar
import io.tl.mynhentai.ui.components.AppSnackbarHost
import io.tl.mynhentai.ui.components.rememberSurfaceBackdrop
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private val languageOptions = listOf("", "chinese", "english", "japanese")
private val languageLabels = mapOf(
    "" to "All",
    "chinese" to "中文",
    "english" to "English",
    "japanese" to "日本語"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    bottomNavPadding: Dp = 0.dp,
    onAccountClick: () -> Unit = {},
    onAboutClick: () -> Unit = {},
    viewModel: SettingsViewModel = koinViewModel()
) {
    val concurrency by viewModel.concurrency.collectAsState()
    val languageFilter by viewModel.languageFilter.collectAsState()
    val languageFilterEnabled by viewModel.languageFilterEnabled.collectAsState()
    val blacklistedTags by viewModel.blacklistedTags.collectAsState()
    val coilCacheSize by viewModel.coilCacheSize.collectAsState()
    val offlineCacheSize by viewModel.offlineCacheSize.collectAsState()
    val backAnimStyle by viewModel.backAnimStyle.collectAsState()
    val monetEnabled by viewModel.monetEnabled.collectAsState()
    val uiStyle by viewModel.uiStyle.collectAsState()
    val surfaceEffect by viewModel.surfaceEffect.collectAsState()
    val powerSaveModeTracker: PowerSaveModeTracker = koinInject()
    val isPowerSaveMode by powerSaveModeTracker.isPowerSaveMode.collectAsState()
    val accountStore: AccountStore = koinInject()
    val accountState by accountStore.state.collectAsState()
    val useFloatingNavbar by viewModel.useFloatingNavbar.collectAsState()
    val floatingNavbarPosition by viewModel.floatingNavbarPosition.collectAsState()
    val downloadNotificationMode by viewModel.downloadNotificationMode.collectAsState()
    val readerPageAnimation by viewModel.readerPageAnimation.collectAsState()
    val statisticsEnabled by viewModel.statisticsEnabled.collectAsState()
    val statisticsRecordQueries by viewModel.statisticsRecordQueries.collectAsState()
    val statisticsRangeDays by viewModel.statisticsRangeDays.collectAsState()
    var showBlacklistDialog by remember { mutableStateOf(false) }
    var showClearStatisticsDialog by remember { mutableStateOf(false) }
    val backdrop = rememberSurfaceBackdrop()

    var showExportSheet by remember { mutableStateOf(false) }
    var showImportSheet by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<BackupData?>(null) }
    var exportSelection by remember { mutableStateOf(ExportSelection()) }
    var exportFavorites by remember { mutableStateOf(true) }
    var exportHistory by remember { mutableStateOf(true) }
    var exportSettings by remember { mutableStateOf(true) }
    var exportStatistics by remember { mutableStateOf(true) }
    var importFavorites by remember(pendingImport) { mutableStateOf(pendingImport?.favorites != null) }
    var importHistory by remember(pendingImport) { mutableStateOf(pendingImport?.history != null) }
    var importSettings by remember(pendingImport) { mutableStateOf(pendingImport?.settings != null) }
    var importStatistics by remember(pendingImport) {
        mutableStateOf(pendingImport?.usageEvents != null || pendingImport?.readingRecords != null)
    }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    fun showBackupResult(titleRes: Int, reason: String?) {
        val message = if (reason.isNullOrBlank()) {
            context.getString(titleRes)
        } else {
            "${context.getString(titleRes)}: $reason"
        }
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val selection = exportSelection
            scope.launch {
                val result = viewModel.exportBackup(
                    uri,
                    selection.favorites,
                    selection.history,
                    selection.backupSettings,
                    selection.statistics,
                )
                if (result.isSuccess) {
                    showBackupResult(R.string.export_success, null)
                } else {
                    showBackupResult(R.string.export_failed, result.exceptionOrNull()?.message)
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                viewModel.parseBackup(uri).fold(
                    onSuccess = { data ->
                        if (data.favorites == null && data.history == null && data.settings == null &&
                            data.usageEvents == null && data.readingRecords == null
                        ) {
                            showBackupResult(R.string.backup_invalid, null)
                        } else {
                            pendingImport = data
                            showImportSheet = true
                        }
                    },
                    onFailure = { e ->
                        showBackupResult(R.string.backup_invalid, e.message)
                    }
                )
            }
        }
    }

    val listState = rememberLazyListState()

    LaunchedEffect(Unit) { viewModel.refreshCacheSizes() }

    fun Long.formatSize(): String {
        if (this <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB")
        val digitGroups = (kotlin.math.log10(this.toDouble()) / kotlin.math.log10(1024.0)).toInt().coerceAtMost(units.size - 1)
        return String.format(
            java.util.Locale.getDefault(),
            "%.1f %s",
            this / 1024.0.pow(digitGroups.toDouble()),
            units[digitGroups]
        )
    }

    if (showBlacklistDialog) {
        AppDialog(
            show = true,
            title = stringResource(R.string.blacklist_management),
            backdrop = backdrop,
            onDismissRequest = { showBlacklistDialog = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (blacklistedTags.isEmpty()) {
                    Text(
                        stringResource(R.string.no_blacklisted_tags),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        blacklistedTags.forEach { tag ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(MiuixTheme.colorScheme.errorContainer)
                                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    tag.tagName,
                                    style = MiuixTheme.textStyles.body1,
                                    color = MiuixTheme.colorScheme.onErrorContainer
                                )
                                IconButton(
                                    onClick = { viewModel.removeBlacklistedTag(tag.tagId) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        MiuixIcons.Close,
                                        contentDescription = stringResource(R.string.remove),
                                        tint = MiuixTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                AppDialogButton(
                    text = stringResource(R.string.close),
                    onClick = { showBlacklistDialog = false },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showClearStatisticsDialog) {
        AppDialog(
            show = true,
            title = stringResource(R.string.statistics_clear),
            backdrop = backdrop,
            onDismissRequest = { showClearStatisticsDialog = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.statistics_clear_confirm),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
                AppDialogButton(
                    text = stringResource(R.string.cancel),
                    onClick = { showClearStatisticsDialog = false },
                    modifier = Modifier.fillMaxWidth()
                )
                AppDialogButton(
                    text = stringResource(R.string.confirm),
                    onClick = {
                        viewModel.clearStatistics()
                        showClearStatisticsDialog = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    destructive = true
                )
            }
        }
    }

    AppBottomSheet(
        show = showExportSheet,
        title = stringResource(R.string.export_items),
        backdrop = backdrop,
        onDismissRequest = { showExportSheet = false },
        startAction = {
            IconButton(onClick = { showExportSheet = false }) {
                Icon(
                    imageVector = MiuixIcons.Close,
                    contentDescription = stringResource(R.string.close),
                    tint = MiuixTheme.colorScheme.onBackground
                )
            }
        },
        endAction = {
            IconButton(
                onClick = {
                    exportSelection = ExportSelection(
                        favorites = exportFavorites,
                        history = exportHistory,
                        backupSettings = exportSettings,
                        statistics = exportStatistics,
                    )
                    showExportSheet = false
                    exportLauncher.launch("mynhentai-backup.json")
                },
                enabled = exportFavorites || exportHistory || exportSettings || exportStatistics
            ) {
                Icon(
                    imageVector = MiuixIcons.Ok,
                    contentDescription = stringResource(R.string.export_confirm),
                    tint = MiuixTheme.colorScheme.onBackground
                )
            }
        }
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .scrollEndHaptic()
                .overScrollVertical()
        ) {
            item {
                SmallTitle(
                    text = stringResource(R.string.backup),
                    insideMargin = PaddingValues(16.dp, 8.dp)
                )
                Card(
                    modifier = Modifier.padding(bottom = 12.dp),
                    colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer)
                ) {
                    SwitchPreference(
                        checked = exportFavorites,
                        onCheckedChange = { exportFavorites = it },
                        title = stringResource(R.string.favorites)
                    )
                    SwitchPreference(
                        checked = exportHistory,
                        onCheckedChange = { exportHistory = it },
                        title = stringResource(R.string.history)
                    )
                    SwitchPreference(
                        checked = exportSettings,
                        onCheckedChange = { exportSettings = it },
                        title = stringResource(R.string.settings)
                    )
                    SwitchPreference(
                        checked = exportStatistics,
                        onCheckedChange = { exportStatistics = it },
                        title = stringResource(R.string.statistics_data)
                    )
                }
            }
            item {
                Spacer(
                    Modifier.padding(
                        bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                            WindowInsets.captionBar.asPaddingValues().calculateBottomPadding()
                    )
                )
            }
        }
    }

    pendingImport?.let { backup ->
        AppBottomSheet(
            show = showImportSheet,
            title = stringResource(R.string.import_items),
            backdrop = backdrop,
            onDismissRequest = { showImportSheet = false },
            onDismissFinished = { pendingImport = null },
            startAction = {
                IconButton(onClick = { showImportSheet = false }) {
                    Icon(
                        imageVector = MiuixIcons.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = MiuixTheme.colorScheme.onBackground
                    )
                }
            },
            endAction = {
                IconButton(
                    onClick = {
                        scope.launch {
                            val result = viewModel.importBackup(
                                backup, importFavorites, importHistory, importSettings, importStatistics
                            )
                            showImportSheet = false
                            if (result.isSuccess) {
                                showBackupResult(R.string.import_success, null)
                            } else {
                                showBackupResult(R.string.import_failed, result.exceptionOrNull()?.message)
                            }
                        }
                    },
                    enabled = importFavorites || importHistory || importSettings || importStatistics
                ) {
                    Icon(
                        imageVector = MiuixIcons.Ok,
                        contentDescription = stringResource(R.string.import_confirm),
                        tint = MiuixTheme.colorScheme.onBackground
                    )
                }
            }
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .scrollEndHaptic()
                    .overScrollVertical()
            ) {
                item {
                    SmallTitle(
                        text = stringResource(R.string.backup),
                        insideMargin = PaddingValues(16.dp, 8.dp)
                    )
                    Card(
                        modifier = Modifier.padding(bottom = 12.dp),
                        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer)
                    ) {
                        SwitchPreference(
                            checked = importFavorites,
                            onCheckedChange = { importFavorites = it },
                            title = stringResource(R.string.favorites),
                            enabled = backup.favorites != null
                        )
                        SwitchPreference(
                            checked = importHistory,
                            onCheckedChange = { importHistory = it },
                            title = stringResource(R.string.history),
                            enabled = backup.history != null
                        )
                        SwitchPreference(
                            checked = importSettings,
                            onCheckedChange = { importSettings = it },
                            title = stringResource(R.string.settings),
                            enabled = backup.settings != null
                        )
                        SwitchPreference(
                            checked = importStatistics,
                            onCheckedChange = { importStatistics = it },
                            title = stringResource(R.string.statistics_data),
                            enabled = backup.usageEvents != null || backup.readingRecords != null
                        )
                    }
                }
                item {
                    Spacer(
                        Modifier.padding(
                            bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                                WindowInsets.captionBar.asPaddingValues().calculateBottomPadding()
                        )
                    )
                }
            }
        }
    }

    val topAppBarScrollBehavior = MiuixScrollBehavior()

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        snackbarHost = {
            AppSnackbarHost(
                state = snackbarHostState,
                bottomClearance = bottomNavPadding,
            )
        },
        topBar = {
            AppTopBar(
                title = stringResource(R.string.settings),
                backdrop = backdrop,
                scrollBehavior = topAppBarScrollBehavior,
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (backdrop != null) Modifier.layerBackdrop(backdrop)
                    else Modifier
                )
        ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .overscroll(rememberOverscrollEffect())
                .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection)
                .scrollEndHaptic(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 16.dp,
                bottom = innerPadding.calculateBottomPadding() + bottomNavPadding + 16.dp
            )
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallTitle(text = stringResource(R.string.account))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        insideMargin = androidx.compose.foundation.layout.PaddingValues(0.dp)
                    ) {
                        val avatarAction: (@Composable () -> Unit)? = if (accountState != null) {
                            {
                                AccountAvatar(
                                    avatarUrl = accountState?.profile?.avatarUrl.orEmpty(),
                                    size = 32.dp
                                )
                            }
                        } else {
                            null
                        }
                        ArrowPreference(
                            title = accountState?.profile?.username
                                ?: stringResource(R.string.account_bind),
                            summary = if (accountState != null) {
                                stringResource(R.string.account_bound_summary)
                            } else {
                                stringResource(R.string.account_bind_summary)
                            },
                            startAction = avatarAction,
                            onClick = onAccountClick
                        )
                    }
                }
            }
            
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallTitle(text = stringResource(R.string.language_preference))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        insideMargin = androidx.compose.foundation.layout.PaddingValues(0.dp)
                    ) {
                        AppDropdownPreference(
                            title = stringResource(R.string.language_filter),
                            items = languageLabels.values.toList(),
                            backdrop = backdrop,
                            selectedIndex = languageLabels.values.toList().indexOf(languageLabels[languageFilter] ?: "All"),
                            onSelectedIndexChange = { index ->
                                val selected = languageLabels.values.toList()[index]
                                val key = languageLabels.entries.find { it.value == selected }?.key ?: ""
                                viewModel.setLanguageFilter(key)
                            }
                        )
                        SwitchPreference(
                            checked = languageFilterEnabled,
                            onCheckedChange = { viewModel.setLanguageFilterEnabled(it) },
                            title = stringResource(R.string.sync_language_to_search)
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallTitle(text = stringResource(R.string.statistics))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        insideMargin = androidx.compose.foundation.layout.PaddingValues(0.dp)
                    ) {
                        SwitchPreference(
                            checked = statisticsEnabled,
                            onCheckedChange = { viewModel.setStatisticsEnabled(it) },
                            title = stringResource(R.string.statistics_enabled),
                            summary = stringResource(R.string.statistics_enabled_summary)
                        )
                        SwitchPreference(
                            checked = statisticsRecordQueries,
                            onCheckedChange = { viewModel.setStatisticsRecordQueries(it) },
                            title = stringResource(R.string.statistics_record_queries),
                            summary = stringResource(R.string.statistics_record_queries_summary),
                            enabled = statisticsEnabled
                        )
                        val rangeOptions = listOf(
                            stringResource(R.string.statistics_range_week),
                            stringResource(R.string.statistics_range_month),
                            stringResource(R.string.statistics_range_year),
                            stringResource(R.string.statistics_range_unlimited)
                        )
                        val rangeDays = listOf(
                            SettingsHelper.STATISTICS_RANGE_WEEK,
                            SettingsHelper.STATISTICS_RANGE_MONTH,
                            SettingsHelper.STATISTICS_RANGE_YEAR,
                            SettingsHelper.STATISTICS_RANGE_UNLIMITED
                        )
                        AppDropdownPreference(
                            title = stringResource(R.string.statistics_range),
                            items = rangeOptions,
                            selectedIndex = rangeDays.indexOf(statisticsRangeDays).coerceAtLeast(0),
                            backdrop = backdrop,
                            enabled = statisticsEnabled,
                            summary = stringResource(R.string.statistics_range_summary),
                            onSelectedIndexChange = { viewModel.setStatisticsRangeIndex(it) }
                        )
                        ArrowPreference(
                            title = stringResource(R.string.statistics_clear),
                            enabled = statisticsEnabled,
                            onClick = { showClearStatisticsDialog = true }
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallTitle(text = stringResource(R.string.downloads))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        insideMargin = androidx.compose.foundation.layout.PaddingValues(0.dp)
                    ) {
                        AppDropdownPreference(
                            title = stringResource(R.string.download_notification),
                            items = listOf(
                                stringResource(R.string.download_notification_disabled),
                                stringResource(R.string.download_notification_normal),
                                stringResource(R.string.download_notification_live)
                            ),
                            backdrop = backdrop,
                            selectedIndex = downloadNotificationMode.coerceIn(0, 2),
                            onSelectedIndexChange = { viewModel.setDownloadNotificationMode(it) }
                        )
                        SliderPreference(
                            value = concurrency.toFloat(),
                            onValueChange = { viewModel.setConcurrency(it.toInt()) },
                            title = stringResource(R.string.max_concurrent_downloads),
                            valueText = "$concurrency",
                            valueRange = 1f..30f,
                            steps = 9
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallTitle(text = stringResource(R.string.cache))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        insideMargin = androidx.compose.foundation.layout.PaddingValues(0.dp)
                    ) {
                        ArrowPreference(
                            title = stringResource(R.string.clear_image_cache),
                            endActions = {
                                Text(
                                    text = coilCacheSize.formatSize(),
                                    fontSize = MiuixTheme.textStyles.body2.fontSize,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                )
                            },
                            onClick = { viewModel.clearCoilCache() }
                        )
                        if (offlineCacheSize > 0L) {
                            ArrowPreference(
                                title = stringResource(R.string.clear_offline_cache),
                                summary = offlineCacheSize.formatSize(),
                                onClick = { viewModel.clearOfflineCache(context) }
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallTitle(text = stringResource(R.string.blacklist))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        insideMargin = androidx.compose.foundation.layout.PaddingValues(0.dp)
                    ) {
                        ArrowPreference(
                            title = stringResource(R.string.blacklist_management),
                            endActions = {
                                Text(
                                    text = "${blacklistedTags.size}",
                                    fontSize = MiuixTheme.textStyles.body2.fontSize,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                )
                            },
                            onClick = { showBlacklistDialog = true }
                        )
                    }
                }
            }

            item {
                val positionOptions = listOf(
                    stringResource(R.string.floating_navbar_position_center),
                    stringResource(R.string.floating_navbar_position_start),
                    stringResource(R.string.floating_navbar_position_end)
                )
                val animNames = listOf(stringResource(R.string.back_anim_slide), stringResource(R.string.back_anim_scale), stringResource(R.string.back_anim_none))
                val animValues = listOf("slide", "scale", "none")
                val currentAnimIndex = when (backAnimStyle) {
                    "scale" -> 1
                    "none" -> 2
                    else -> 0
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallTitle(text = stringResource(R.string.appearance))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        insideMargin = androidx.compose.foundation.layout.PaddingValues(0.dp)
                    ) {
                        SwitchPreference(
                            checked = monetEnabled,
                            onCheckedChange = { viewModel.setMonetEnabled(it) },
                            title = stringResource(R.string.monet),
                            summary = stringResource(R.string.monet_summary)
                        )
                        io.tl.mynhentai.ui.appkit.AppDropdownPreference(
                            title = stringResource(R.string.ui_style),
                            items = listOf(stringResource(R.string.ui_style_miuix), stringResource(R.string.ui_style_coui)),
                            selectedIndex = uiStyle.coerceIn(0, 1),
                            backdrop = io.tl.mynhentai.ui.appkit.rememberAppBackdrop(),
                            onSelectedIndexChange = viewModel::setUiStyle,
                        )
                        val effectOptions = buildList {
                            add(stringResource(R.string.surface_effect_none))
                            add(stringResource(R.string.surface_effect_blur))
                            if (uiStyle != SettingsHelper.UI_STYLE_COUI) add(stringResource(R.string.surface_effect_glass))
                        }
                        AppDropdownPreference(
                            title = stringResource(R.string.surface_effect),
                            items = effectOptions,
                            selectedIndex = surfaceEffect.coerceIn(0, effectOptions.size - 1),
                            backdrop = backdrop,
                            enabled = !isPowerSaveMode,
                            summary = if (isPowerSaveMode) {
                                stringResource(R.string.blur_disabled_power_save)
                            } else {
                                null
                            },
                            onSelectedIndexChange = { viewModel.setSurfaceEffect(it) }
                        )
                                                SwitchPreference(
                            title = stringResource(R.string.use_floating_navbar),
                            checked = useFloatingNavbar,
                            onCheckedChange = { viewModel.setUseFloatingNavbar(it) }
                        )
                        androidx.compose.animation.AnimatedVisibility(visible = useFloatingNavbar) {
                            AppDropdownPreference(
                                title = stringResource(R.string.floating_navbar_position),
                                items = positionOptions,
                                backdrop = backdrop,
                                selectedIndex = floatingNavbarPosition.coerceIn(0, positionOptions.size - 1),
                                onSelectedIndexChange = { viewModel.setFloatingNavbarPosition(it) }
                            )
                        }
                        AppDropdownPreference(
                            title = stringResource(R.string.back_animation),
                            items = animNames,
                            backdrop = backdrop,
                            selectedIndex = currentAnimIndex,
                            onSelectedIndexChange = { index ->
                                viewModel.setBackAnimStyle(animValues[index])
                            }
                        )
                        val animations = PageAnimation.entries
                        AppDropdownPreference(
                            title = stringResource(R.string.reader_page_animation),
                            items = animations.map { animation -> stringResource(readerAnimationLabelRes(animation)) },
                            backdrop = backdrop,
                            selectedIndex = animations
                                .indexOf(PageAnimation.fromName(readerPageAnimation))
                                .coerceAtLeast(0),
                            onSelectedIndexChange = { index ->
                                viewModel.setReaderPageAnimation(animations[index].name)
                            }
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallTitle(text = stringResource(R.string.backup))
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        insideMargin = androidx.compose.foundation.layout.PaddingValues(0.dp)
                    ) {
                        ArrowPreference(
                            title = stringResource(R.string.export_data),
                            onClick = { showExportSheet = true }
                        )
                        ArrowPreference(
                            title = stringResource(R.string.import_data),
                            onClick = { importLauncher.launch(arrayOf("*/*")) }
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    insideMargin = PaddingValues(0.dp)
                ) {
                    ArrowPreference(
                        title = stringResource(R.string.about),
                        onClick = onAboutClick
                    )
                }
            }
        }
        }
    }
}

private data class ExportSelection(
    val favorites: Boolean = true,
    val history: Boolean = true,
    val backupSettings: Boolean = true,
    val statistics: Boolean = true,
)

private fun readerAnimationLabelRes(animation: PageAnimation): Int = when (animation) {
    PageAnimation.Scroll -> R.string.reader_animation_scroll
    PageAnimation.Slide -> R.string.reader_animation_slide
    PageAnimation.Cover -> R.string.reader_animation_cover
    PageAnimation.Parallax -> R.string.reader_animation_parallax
    PageAnimation.Fade -> R.string.reader_animation_fade
    PageAnimation.None -> R.string.reader_animation_none
    PageAnimation.Simulation -> R.string.reader_animation_simulation
    PageAnimation.GoogleCurl -> R.string.reader_animation_google_curl
    PageAnimation.IosCurl -> R.string.reader_animation_ios_curl
}
