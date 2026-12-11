package io.tl.mynhentai.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.tl.mynhentai.data.local.BackupData
import io.tl.mynhentai.data.local.BackupHelper
import io.tl.mynhentai.data.local.BlacklistedTagEntity
import io.tl.mynhentai.data.local.SettingsHelper
import io.tl.mynhentai.data.repository.MangaRepository
import io.tl.mynhentai.data.repository.AccountRepository
import io.tl.mynhentai.data.repository.UsageRepository
import io.tl.mynhentai.ui.components.DownloadService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(
    private val settings: SettingsHelper,
    private val repository: MangaRepository,
    private val backupHelper: BackupHelper,
    private val usageRepository: UsageRepository,
    private val accountRepository: AccountRepository,
) : ViewModel() {

    private val _concurrency = MutableStateFlow(settings.maxConcurrency)
    val concurrency: StateFlow<Int> = _concurrency.asStateFlow()

    private val _languageFilter = MutableStateFlow(settings.languageFilter)
    val languageFilter: StateFlow<String> = _languageFilter.asStateFlow()

    private val _languageFilterEnabled = MutableStateFlow(settings.languageFilterEnabled)
    val languageFilterEnabled: StateFlow<Boolean> = _languageFilterEnabled.asStateFlow()

    val uiStyle: StateFlow<Int> = settings.uiStyleFlow

    fun setUiStyle(index: Int) {
        settings.uiStyle = index
    }

    private val _monetEnabled = MutableStateFlow(settings.monetEnabled)
    val monetEnabled: StateFlow<Boolean> = _monetEnabled.asStateFlow()

    private val _backAnimStyle = MutableStateFlow(settings.backAnimStyle)
    val backAnimStyle: StateFlow<String> = _backAnimStyle.asStateFlow()

    private val _surfaceEffect = MutableStateFlow(settings.surfaceEffect)
    val surfaceEffect: StateFlow<Int> = _surfaceEffect.asStateFlow()

    private val _useFloatingNavbar = MutableStateFlow(settings.useFloatingNavbar)
    val useFloatingNavbar: StateFlow<Boolean> = _useFloatingNavbar.asStateFlow()

    private val _floatingNavbarStyle = MutableStateFlow(settings.floatingNavbarStyle)
    val floatingNavbarStyle: StateFlow<Int> = _floatingNavbarStyle.asStateFlow()

    private val _floatingNavbarPosition = MutableStateFlow(settings.floatingNavbarPosition)
    val floatingNavbarPosition: StateFlow<Int> = _floatingNavbarPosition.asStateFlow()

    private val _downloadNotificationMode = MutableStateFlow(settings.downloadNotificationMode)
    val downloadNotificationMode: StateFlow<Int> = _downloadNotificationMode.asStateFlow()

    private val _readerPageAnimation = MutableStateFlow(settings.readerPageAnimation)
    val readerPageAnimation: StateFlow<String> = _readerPageAnimation.asStateFlow()

    private val _statisticsEnabled = MutableStateFlow(settings.statisticsEnabled)
    val statisticsEnabled: StateFlow<Boolean> = _statisticsEnabled.asStateFlow()

    private val _statisticsRecordQueries = MutableStateFlow(settings.statisticsRecordQueries)
    val statisticsRecordQueries: StateFlow<Boolean> = _statisticsRecordQueries.asStateFlow()

    private val _statisticsRangeDays = MutableStateFlow(settings.statisticsRangeDays)
    val statisticsRangeDays: StateFlow<Int> = _statisticsRangeDays.asStateFlow()

    val blacklistedTags: StateFlow<List<BlacklistedTagEntity>> = repository.getAllBlacklistedTags()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setMonetEnabled(enabled: Boolean) {
        settings.monetEnabled = enabled
        _monetEnabled.value = enabled
    }

    fun setConcurrency(value: Int) {
        settings.maxConcurrency = value
        _concurrency.value = value
    }

    fun setLanguageFilter(value: String) {
        settings.languageFilter = value
        _languageFilter.value = value
    }

    fun setLanguageFilterEnabled(enabled: Boolean) {
        settings.languageFilterEnabled = enabled
        _languageFilterEnabled.value = enabled
    }

    fun setBackAnimStyle(style: String) {
        settings.backAnimStyle = style
        _backAnimStyle.value = style
    }

    fun setSurfaceEffect(effect: Int) {
        settings.surfaceEffect = effect
        _surfaceEffect.value = settings.surfaceEffect
    }

    fun setUseFloatingNavbar(enabled: Boolean) {
        settings.useFloatingNavbar = enabled
        _useFloatingNavbar.value = enabled
    }

    fun setFloatingNavbarStyle(style: Int) {
        settings.floatingNavbarStyle = style
        _floatingNavbarStyle.value = style
    }

    fun setFloatingNavbarPosition(position: Int) {
        settings.floatingNavbarPosition = position
        _floatingNavbarPosition.value = position
    }

    fun setDownloadNotificationMode(mode: Int) {
        settings.downloadNotificationMode = mode
        _downloadNotificationMode.value = mode
    }

    fun setReaderPageAnimation(name: String) {
        settings.readerPageAnimation = name
        _readerPageAnimation.value = name
    }

    fun setStatisticsEnabled(enabled: Boolean) {
        settings.statisticsEnabled = enabled
        _statisticsEnabled.value = enabled
    }

    fun setStatisticsRecordQueries(enabled: Boolean) {
        settings.statisticsRecordQueries = enabled
        _statisticsRecordQueries.value = enabled
    }

    fun setStatisticsRangeIndex(index: Int) {
        val days = STATISTICS_RANGE_DAYS.getOrElse(index) { SettingsHelper.STATISTICS_RANGE_YEAR }
        settings.statisticsRangeDays = days
        _statisticsRangeDays.value = days
    }

    fun clearStatistics() {
        viewModelScope.launch {
            usageRepository.clearAll()
        }
    }

    suspend fun exportBackup(
        uri: Uri,
        favorites: Boolean,
        history: Boolean,
        backupSettings: Boolean,
        statistics: Boolean,
    ): Result<Unit> = runCatching {
        backupHelper.export(uri, favorites, history, backupSettings, statistics)
    }

    suspend fun parseBackup(uri: Uri): Result<BackupData> = runCatching {
        backupHelper.parse(uri)
    }

    suspend fun importBackup(
        data: BackupData,
        favorites: Boolean,
        history: Boolean,
        backupSettings: Boolean,
        statistics: Boolean,
    ): Result<Unit> = runCatching {
        backupHelper.importFrom(data, favorites, history, backupSettings, statistics)
        resyncFromSettings()
    }

    private fun resyncFromSettings() {
        _concurrency.value = settings.maxConcurrency
        _languageFilter.value = settings.languageFilter
        _languageFilterEnabled.value = settings.languageFilterEnabled
        _monetEnabled.value = settings.monetEnabled
        _backAnimStyle.value = settings.backAnimStyle
        _surfaceEffect.value = settings.surfaceEffect
        _useFloatingNavbar.value = settings.useFloatingNavbar
        _floatingNavbarStyle.value = settings.floatingNavbarStyle
        _floatingNavbarPosition.value = settings.floatingNavbarPosition
        _downloadNotificationMode.value = settings.downloadNotificationMode
        _readerPageAnimation.value = settings.readerPageAnimation
        _statisticsEnabled.value = settings.statisticsEnabled
        _statisticsRecordQueries.value = settings.statisticsRecordQueries
        _statisticsRangeDays.value = settings.statisticsRangeDays
    }

    fun removeBlacklistedTag(tagId: Long) {
        viewModelScope.launch {
            accountRepository.removeBlacklistedTag(tagId)
        }
    }

    private val _coilCacheSize = MutableStateFlow(0L)
    val coilCacheSize: StateFlow<Long> = _coilCacheSize.asStateFlow()

    private val _offlineCacheSize = MutableStateFlow(0L)
    val offlineCacheSize: StateFlow<Long> = _offlineCacheSize.asStateFlow()

    fun clearCoilCache() {
        settings.clearCoilCache()
        _coilCacheSize.value = 0L
    }

    fun clearOfflineCache(context: Context) {
        viewModelScope.launch {
            DownloadService.cancelCaches(context.applicationContext)
            withContext(Dispatchers.IO) { settings.clearOfflineCache() }
            _offlineCacheSize.value = 0L
        }
    }

    fun refreshCacheSizes() {
        viewModelScope.launch {
            val sizes = withContext(Dispatchers.IO) {
                settings.coilCacheSize() to settings.offlineCacheSize()
            }
            _coilCacheSize.value = sizes.first
            _offlineCacheSize.value = sizes.second
        }
    }

    private companion object {
        val STATISTICS_RANGE_DAYS = listOf(
            SettingsHelper.STATISTICS_RANGE_WEEK,
            SettingsHelper.STATISTICS_RANGE_MONTH,
            SettingsHelper.STATISTICS_RANGE_YEAR,
            SettingsHelper.STATISTICS_RANGE_UNLIMITED,
        )
    }
}
