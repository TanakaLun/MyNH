package io.tl.mynhentai.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.long
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

class SettingsHelper(private val appContext: Context, private val offlineStore: OfflineStore) {

    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    var maxConcurrency: Int
        get() = prefs.getInt(KEY_CONCURRENCY, DEFAULT_MAX_CONCURRENCY)
        set(value) {
            prefs.edit().putInt(KEY_CONCURRENCY, value).apply()
        }

    var languageFilter: String
        get() = prefs.getString(KEY_LANGUAGE, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_LANGUAGE, value).apply()
        }

    var languageFilterEnabled: Boolean
        get() = prefs.getBoolean(KEY_LANG_FILTER_ENABLED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_LANG_FILTER_ENABLED, value).apply()
        }

    private val _uiStyleFlow = MutableStateFlow(prefs.getInt(KEY_UI_STYLE, UI_STYLE_MIUIX))
    val uiStyleFlow: StateFlow<Int> = _uiStyleFlow.asStateFlow()

    var uiStyle: Int
        get() = _uiStyleFlow.value
        set(value) {
            prefs.edit().putInt(KEY_UI_STYLE, value).apply()
            _uiStyleFlow.value = value
        }

    private val _monetEnabledFlow = MutableStateFlow(prefs.getBoolean(KEY_MONET_ENABLED, false))
    val monetEnabledFlow: StateFlow<Boolean> = _monetEnabledFlow.asStateFlow()

    var monetEnabled: Boolean
        get() = _monetEnabledFlow.value
        set(value) {
            prefs.edit().putBoolean(KEY_MONET_ENABLED, value).apply()
            _monetEnabledFlow.value = value
        }

    private val _backAnimStyleFlow = MutableStateFlow(prefs.getString(KEY_BACK_ANIM_STYLE, "slide") ?: "slide")
    val backAnimStyleFlow: StateFlow<String> = _backAnimStyleFlow.asStateFlow()

    var backAnimStyle: String
        get() = _backAnimStyleFlow.value
        set(value) {
            prefs.edit().putString(KEY_BACK_ANIM_STYLE, value).apply()
            _backAnimStyleFlow.value = value
        }

    private val _surfaceEffectFlow = MutableStateFlow(readSurfaceEffect())
    val surfaceEffectFlow: StateFlow<Int> = _surfaceEffectFlow.asStateFlow()

    var surfaceEffect: Int
        get() = _surfaceEffectFlow.value
        set(value) {
            val coerced = value.coerceIn(SURFACE_EFFECT_NONE, SURFACE_EFFECT_GLASS)
            prefs.edit().putInt(KEY_SURFACE_EFFECT, coerced).apply()
            _surfaceEffectFlow.value = coerced
        }

    private fun readSurfaceEffect(): Int {
        if (prefs.contains(KEY_SURFACE_EFFECT)) {
            return prefs.getInt(KEY_SURFACE_EFFECT, SURFACE_EFFECT_BLUR)
                .coerceIn(SURFACE_EFFECT_NONE, SURFACE_EFFECT_GLASS)
        }
        // Migrate the legacy blur switch: on -> blur, off -> none.
        return if (prefs.getBoolean(KEY_BLUR_ENABLED, true)) {
            SURFACE_EFFECT_BLUR
        } else {
            SURFACE_EFFECT_NONE
        }
    }

    private val _useFloatingNavbarFlow = MutableStateFlow(prefs.getBoolean(KEY_USE_FLOATING_NAVBAR, false))
    val useFloatingNavbarFlow: StateFlow<Boolean> = _useFloatingNavbarFlow.asStateFlow()

    var useFloatingNavbar: Boolean
        get() = _useFloatingNavbarFlow.value
        set(value) {
            prefs.edit().putBoolean(KEY_USE_FLOATING_NAVBAR, value).apply()
            _useFloatingNavbarFlow.value = value
        }

    private val _floatingNavbarStyleFlow = MutableStateFlow(prefs.getInt(KEY_FLOATING_NAVBAR_STYLE, 0))
    val floatingNavbarStyleFlow: StateFlow<Int> = _floatingNavbarStyleFlow.asStateFlow()

    var floatingNavbarStyle: Int
        get() = _floatingNavbarStyleFlow.value
        set(value) {
            prefs.edit().putInt(KEY_FLOATING_NAVBAR_STYLE, value).apply()
            _floatingNavbarStyleFlow.value = value
        }

    private val _floatingNavbarPositionFlow = MutableStateFlow(prefs.getInt(KEY_FLOATING_NAVBAR_POSITION, 0))
    val floatingNavbarPositionFlow: StateFlow<Int> = _floatingNavbarPositionFlow.asStateFlow()

    var floatingNavbarPosition: Int
        get() = _floatingNavbarPositionFlow.value
        set(value) {
            prefs.edit().putInt(KEY_FLOATING_NAVBAR_POSITION, value).apply()
            _floatingNavbarPositionFlow.value = value
        }

    private val _statisticsEnabledFlow = MutableStateFlow(prefs.getBoolean(KEY_STATISTICS_ENABLED, true))
    val statisticsEnabledFlow: StateFlow<Boolean> = _statisticsEnabledFlow.asStateFlow()

    var statisticsEnabled: Boolean
        get() = _statisticsEnabledFlow.value
        set(value) {
            prefs.edit().putBoolean(KEY_STATISTICS_ENABLED, value).apply()
            _statisticsEnabledFlow.value = value
        }

    private val _statisticsRangeDaysFlow = MutableStateFlow(readStatisticsRangeDays())
    val statisticsRangeDaysFlow: StateFlow<Int> = _statisticsRangeDaysFlow.asStateFlow()

    /** Statistics retention window in days; 0 means unlimited. */
    var statisticsRangeDays: Int
        get() = _statisticsRangeDaysFlow.value
        set(value) {
            val normalized = if (value <= 0) 0 else value
            prefs.edit().putInt(KEY_STATISTICS_RANGE_DAYS, normalized).apply()
            _statisticsRangeDaysFlow.value = normalized
        }

    private fun readStatisticsRangeDays(): Int =
        prefs.getInt(KEY_STATISTICS_RANGE_DAYS, STATISTICS_RANGE_YEAR)
            .let { if (it <= 0) 0 else it }

    private val _statisticsRecordQueriesFlow = MutableStateFlow(prefs.getBoolean(KEY_STATISTICS_RECORD_QUERIES, true))
    val statisticsRecordQueriesFlow: StateFlow<Boolean> = _statisticsRecordQueriesFlow.asStateFlow()

    var statisticsRecordQueries: Boolean
        get() = _statisticsRecordQueriesFlow.value
        set(value) {
            prefs.edit().putBoolean(KEY_STATISTICS_RECORD_QUERIES, value).apply()
            _statisticsRecordQueriesFlow.value = value
        }

    private val _favoritesSyncEnabledFlow = MutableStateFlow(prefs.getBoolean(KEY_FAVORITES_SYNC, true))
    val favoritesSyncEnabledFlow: StateFlow<Boolean> = _favoritesSyncEnabledFlow.asStateFlow()

    var favoritesSyncEnabled: Boolean
        get() = _favoritesSyncEnabledFlow.value
        set(value) {
            prefs.edit().putBoolean(KEY_FAVORITES_SYNC, value).apply()
            _favoritesSyncEnabledFlow.value = value
        }

    private val _blacklistSyncEnabledFlow = MutableStateFlow(prefs.getBoolean(KEY_BLACKLIST_SYNC, true))
    val blacklistSyncEnabledFlow: StateFlow<Boolean> = _blacklistSyncEnabledFlow.asStateFlow()

    var blacklistSyncEnabled: Boolean
        get() = _blacklistSyncEnabledFlow.value
        set(value) {
            prefs.edit().putBoolean(KEY_BLACKLIST_SYNC, value).apply()
            _blacklistSyncEnabledFlow.value = value
        }

    private val _downloadNotificationModeFlow =
        MutableStateFlow(prefs.getInt(KEY_DOWNLOAD_NOTIFICATION_MODE, DOWNLOAD_NOTIFY_LIVE))
    val downloadNotificationModeFlow: StateFlow<Int> = _downloadNotificationModeFlow.asStateFlow()

    var downloadNotificationMode: Int
        get() = _downloadNotificationModeFlow.value
        set(value) {
            prefs.edit().putInt(KEY_DOWNLOAD_NOTIFICATION_MODE, value).apply()
            _downloadNotificationModeFlow.value = value
        }

    private val _readerPageAnimationFlow = MutableStateFlow(
        prefs.getString(KEY_READER_PAGE_ANIMATION, DEFAULT_READER_PAGE_ANIMATION)
            ?: DEFAULT_READER_PAGE_ANIMATION
    )
    val readerPageAnimationFlow: StateFlow<String> = _readerPageAnimationFlow.asStateFlow()

    var readerPageAnimation: String
        get() = _readerPageAnimationFlow.value
        set(value) {
            prefs.edit().putString(KEY_READER_PAGE_ANIMATION, value).apply()
            _readerPageAnimationFlow.value = value
        }

    var accountProfileJson: String
        get() = prefs.getString(KEY_ACCOUNT_PROFILE, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_ACCOUNT_PROFILE, value).apply()
        }

    /** Last successfully fetched `/api/v2/cdn` payload, so cold starts never guess CDN hosts. */
    var cdnConfigJson: String
        get() = prefs.getString(KEY_CDN_CONFIG, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_CDN_CONFIG, value).apply()
        }

    var accountLastSyncAt: Long
        get() = prefs.getLong(KEY_ACCOUNT_LAST_SYNC, 0L)
        set(value) {
            prefs.edit().putLong(KEY_ACCOUNT_LAST_SYNC, value).apply()
        }

    var accountAuthInvalid: Boolean
        get() = prefs.getBoolean(KEY_ACCOUNT_AUTH_INVALID, false)
        set(value) {
            prefs.edit().putBoolean(KEY_ACCOUNT_AUTH_INVALID, value).apply()
        }

    /**
     * True when the account was just bound while local favorites exist and the user has not
     * decided yet whether to upload them. Auto sync stays paused until it is resolved.
     */
    var accountMergePending: Boolean
        get() = prefs.getBoolean(KEY_ACCOUNT_MERGE_PENDING, false)
        set(value) {
            prefs.edit().putBoolean(KEY_ACCOUNT_MERGE_PENDING, value).apply()
        }

    fun exportToJson(): JsonObject = buildJsonObject {
        prefs.all.forEach { (key, value) ->
            if (key.startsWith(ACCOUNT_KEY_PREFIX)) return@forEach
            when (value) {
                is Boolean -> put(key, value)
                is Int -> put(key, value)
                is Long -> put(key, value)
                is Float -> put(key, value)
                is String -> put(key, value)
                is Set<*> -> put(key, JsonArray(value.filterNotNull().map { JsonPrimitive(it.toString()) }))
                else -> put(key, JsonPrimitive(value.toString()))
            }
        }
    }

    fun importFromJson(obj: JsonObject) {
        val editor = prefs.edit()
        obj.forEach { (key, element) ->
            if (key.startsWith(ACCOUNT_KEY_PREFIX)) return@forEach
            val prim = element as? JsonPrimitive ?: return@forEach
            when {
                prim.isString -> editor.putString(key, prim.content)
                prim.booleanOrNull != null -> editor.putBoolean(key, prim.boolean)
                prim.intOrNull != null -> editor.putInt(key, prim.int)
                prim.longOrNull != null -> editor.putLong(key, prim.long)
                prim.doubleOrNull != null -> editor.putFloat(key, prim.double.toFloat())
                else -> editor.putString(key, prim.content)
            }
        }
        editor.apply()
        reloadFlows()
    }

    private fun reloadFlows() {
        _uiStyleFlow.value = prefs.getInt(KEY_UI_STYLE, UI_STYLE_MIUIX)
        _monetEnabledFlow.value = prefs.getBoolean(KEY_MONET_ENABLED, false)
        _backAnimStyleFlow.value = prefs.getString(KEY_BACK_ANIM_STYLE, "slide") ?: "slide"
        _surfaceEffectFlow.value = readSurfaceEffect()
        _useFloatingNavbarFlow.value = prefs.getBoolean(KEY_USE_FLOATING_NAVBAR, false)
        _floatingNavbarStyleFlow.value = prefs.getInt(KEY_FLOATING_NAVBAR_STYLE, 0)
        _floatingNavbarPositionFlow.value = prefs.getInt(KEY_FLOATING_NAVBAR_POSITION, 0)
        _statisticsEnabledFlow.value = prefs.getBoolean(KEY_STATISTICS_ENABLED, true)
        _statisticsRecordQueriesFlow.value = prefs.getBoolean(KEY_STATISTICS_RECORD_QUERIES, true)
        _statisticsRangeDaysFlow.value = readStatisticsRangeDays()
        _favoritesSyncEnabledFlow.value = prefs.getBoolean(KEY_FAVORITES_SYNC, true)
        _blacklistSyncEnabledFlow.value = prefs.getBoolean(KEY_BLACKLIST_SYNC, true)
        _downloadNotificationModeFlow.value =
            prefs.getInt(KEY_DOWNLOAD_NOTIFICATION_MODE, DOWNLOAD_NOTIFY_LIVE)
        _readerPageAnimationFlow.value =
            prefs.getString(KEY_READER_PAGE_ANIMATION, DEFAULT_READER_PAGE_ANIMATION)
                ?: DEFAULT_READER_PAGE_ANIMATION
    }

    val coilCacheDir: java.io.File
        get() = java.io.File(appContext.cacheDir, "coil_cache")

    val offlineCacheDir: java.io.File
        get() = java.io.File(appContext.filesDir, "offline")

    private val searchHistoryFile: java.io.File
        get() = java.io.File(appContext.filesDir, "search_history.json")

    private fun readSearchHistory(): List<String> {
        return try {
            if (!searchHistoryFile.exists()) return emptyList()
            val text = searchHistoryFile.readText()
            json.decodeFromString<HistoryData>(text).items
        } catch (e: Exception) {
            emptyList()
        }
    }

    private val _searchHistoryFlow = MutableStateFlow(readSearchHistory())
    val searchHistoryFlow: StateFlow<List<String>> = _searchHistoryFlow.asStateFlow()

    private fun writeSearchHistory(history: List<String>) {
        try {
            searchHistoryFile.parentFile?.mkdirs()
            searchHistoryFile.writeText(json.encodeToString(HistoryData.serializer(), HistoryData(history)))
        } catch (_: Exception) { }
    }

    fun addSearchHistoryItem(query: String) {
        val history = _searchHistoryFlow.value.toMutableList()
        history.remove(query)
        history.add(0, query)
        _searchHistoryFlow.value = history
        writeSearchHistory(history)
    }

    fun removeSearchHistoryItem(query: String) {
        val history = _searchHistoryFlow.value.filter { it != query }
        _searchHistoryFlow.value = history
        writeSearchHistory(history)
    }

    fun clearSearchHistory() {
        _searchHistoryFlow.value = emptyList()
        writeSearchHistory(emptyList())
    }

    fun coilCacheSize(): Long {
        return if (coilCacheDir.exists()) {
            coilCacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        } else 0L
    }

    fun offlineCacheSize(): Long = offlineStore.size()

    fun totalCacheSize(): Long = coilCacheSize() + offlineCacheSize()

    fun clearCoilCache() {
        coilCacheDir.deleteRecursively()
    }

    fun clearOfflineCache() {
        offlineStore.clear()
        java.io.File(appContext.cacheDir, "offline").deleteRecursively()
    }

    fun clearAllCache() {
        clearCoilCache()
        clearOfflineCache()
    }

    @Serializable
    data class HistoryData(val items: List<String>)

    companion object {
        const val PREFS_NAME = "mynhentai_settings"
        const val KEY_CONCURRENCY = "max_concurrency"
        const val DEFAULT_MAX_CONCURRENCY = 4

        const val DOWNLOAD_NOTIFY_DISABLED = 0
        const val DOWNLOAD_NOTIFY_NORMAL = 1
        const val DOWNLOAD_NOTIFY_LIVE = 2

        const val UI_STYLE_MIUIX = 0
        const val UI_STYLE_COUI = 1
        private const val KEY_UI_STYLE = "ui_style"

        const val SURFACE_EFFECT_NONE = 0
        const val SURFACE_EFFECT_BLUR = 1
        const val SURFACE_EFFECT_GLASS = 2

        const val STATISTICS_RANGE_WEEK = 7
        const val STATISTICS_RANGE_MONTH = 30
        const val STATISTICS_RANGE_YEAR = 365
        const val STATISTICS_RANGE_UNLIMITED = 0
        private const val KEY_LANGUAGE = "language_filter"
        private const val KEY_LANG_FILTER_ENABLED = "language_filter_enabled"
        private const val KEY_MONET_ENABLED = "monet_enabled"
        private const val KEY_BACK_ANIM_STYLE = "back_anim_style"
        private const val KEY_BLUR_ENABLED = "blur_enabled"
        private const val KEY_SURFACE_EFFECT = "surface_effect"
        private const val KEY_USE_FLOATING_NAVBAR = "use_floating_navbar"
        private const val KEY_FLOATING_NAVBAR_STYLE = "floating_navbar_style"
        private const val KEY_FLOATING_NAVBAR_POSITION = "floating_navbar_position"
        private const val KEY_STATISTICS_ENABLED = "statistics_enabled"
        private const val KEY_STATISTICS_RECORD_QUERIES = "statistics_record_queries"
        private const val KEY_STATISTICS_RANGE_DAYS = "statistics_range_days"
        private const val KEY_FAVORITES_SYNC = "favorites_sync_enabled"
        private const val KEY_BLACKLIST_SYNC = "blacklist_sync_enabled"
        private const val KEY_DOWNLOAD_NOTIFICATION_MODE = "download_notification_mode"
        private const val KEY_READER_PAGE_ANIMATION = "reader_page_animation"
        private const val KEY_CDN_CONFIG = "cdn_config"
        private const val DEFAULT_READER_PAGE_ANIMATION = "Scroll"
        private const val KEY_ACCOUNT_PROFILE = "account_profile"
        private const val KEY_ACCOUNT_LAST_SYNC = "account_last_sync_at"
        private const val KEY_ACCOUNT_AUTH_INVALID = "account_auth_invalid"
        private const val KEY_ACCOUNT_MERGE_PENDING = "account_merge_pending"

        /** Account keys are private to this device and are never exported to a backup. */
        private const val ACCOUNT_KEY_PREFIX = "account_"
    }
}
