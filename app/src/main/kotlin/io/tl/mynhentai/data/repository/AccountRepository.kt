package io.tl.mynhentai.data.repository

import android.os.SystemClock
import androidx.room.withTransaction
import io.tl.mynhentai.data.api.AccountService
import io.tl.mynhentai.data.local.AccountStore
import io.tl.mynhentai.data.local.BlacklistedTagEntity
import io.tl.mynhentai.data.local.FavoriteEntity
import io.tl.mynhentai.data.local.MangaDao
import io.tl.mynhentai.data.local.MangaDatabase
import io.tl.mynhentai.data.local.PendingKind
import io.tl.mynhentai.data.local.PendingSyncEntity
import io.tl.mynhentai.data.local.SettingsHelper
import io.tl.mynhentai.data.local.SyncDao
import io.tl.mynhentai.data.model.ApiUser
import io.tl.mynhentai.data.model.BlacklistUpdateRequest
import io.tl.mynhentai.data.model.MangaSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException

enum class SyncPhase {
    PUSH_FAVORITES,
    MERGE_FAVORITES,
    PULL_FAVORITES,
    PUSH_BLACKLIST,
    PULL_BLACKLIST,
    DONE,
}

data class SyncProgress(
    val phase: SyncPhase,
    val current: Int = 0,
    val total: Int = 0,
)

/** Local changes and their retry intents commit together; network operations run in order. */
class AccountRepository(
    private val service: AccountService,
    private val accountStore: AccountStore,
    private val settings: SettingsHelper,
    private val mangaDao: MangaDao,
    private val syncDao: SyncDao,
    private val database: MangaDatabase,
    private val favoriteCallIntervalMs: Long = 4_300L,
    private val monotonicTimeMs: () -> Long = { SystemClock.elapsedRealtime() },
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()
    // Local edits remain available while a remote request is suspended. Binding takes both
    // locks in this order so a staged key can never receive another account's queued work.
    private val localMutex = Mutex()
    private var lastFavoriteCallAt: Long? = null

    private val _syncing = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = _syncing.asStateFlow()

    private val _progress = MutableStateFlow<SyncProgress?>(null)
    val progress: StateFlow<SyncProgress?> = _progress.asStateFlow()

    val mergePending: Boolean
        get() = settings.accountMergePending

    suspend fun bind(rawKey: String): Result<ApiUser> {
        val key = rawKey.trim()
        if (key.isBlank() || key.any { it.isWhitespace() }) {
            return Result.failure(IllegalArgumentException("invalid api key"))
        }
        return syncMutex.withLock {
            localMutex.withLock {
                val previousKey = accountStore.apiKey()
                val previousAccount = accountStore.state.value?.profile?.id
                val previousAuthInvalid = settings.accountAuthInvalid
                accountStore.stageApiKey(key)
                try {
                    accountStore.clearAuthInvalid()
                    val user = service.getMe()
                    val changedAccount = previousAccount != user.id
                    val needsMerge = changedAccount && mangaDao.getFavoritesOnce().isNotEmpty()
                    database.withTransaction {
                        if (changedAccount) syncDao.clear()
                        accountStore.completeBind(key, user)
                        if (changedAccount) settings.accountMergePending = needsMerge
                    }
                    Result.success(user)
                } catch (e: CancellationException) {
                    accountStore.restoreApiKey(previousKey)
                    if (previousAuthInvalid) accountStore.markAuthInvalid()
                    throw e
                } catch (t: Throwable) {
                    accountStore.restoreApiKey(previousKey)
                    if (previousAuthInvalid) accountStore.markAuthInvalid()
                    Result.failure(t)
                }
            }
        }
    }

    suspend fun refreshProfile(): Result<ApiUser> = syncMutex.withLock {
        accountResult {
            check(accountStore.isBound()) { "account not bound" }
            service.getMe().also { accountStore.updateProfile(it) }
        }
    }

    suspend fun unbind() {
        syncMutex.withLock {
            localMutex.withLock {
                database.withTransaction {
                    syncDao.clear()
                    accountStore.unbind()
                    settings.accountMergePending = false
                }
                _progress.value = null
            }
        }
    }

    fun scheduleStartupSync() {
        if (!accountStore.isBound()) return
        scope.launch { syncIfStale() }
    }

    suspend fun syncIfStale(): Result<Unit>? {
        if (!accountStore.isBound() || settings.accountMergePending) return null
        if (!settings.favoritesSyncEnabled && !settings.blacklistSyncEnabled) return null
        val state = accountStore.state.value ?: return null
        if (state.authInvalid) return null
        if (System.currentTimeMillis() - state.lastSyncAt <= SYNC_STALE_MS) return null
        return syncAll()
    }

    suspend fun syncAll(linkLocal: Boolean = false): Result<Unit> = syncMutex.withLock {
        accountResult {
            check(accountStore.isBound()) { "account not bound" }
            check(linkLocal || !settings.accountMergePending) { "local favorites are not merged yet" }
            _syncing.value = true
            try {
                accountStore.clearAuthInvalid()
                if (settings.favoritesSyncEnabled) syncFavorites(linkLocal)
                if (settings.blacklistSyncEnabled) syncBlacklist()
                settings.accountMergePending = false
                accountStore.setLastSyncAt(System.currentTimeMillis())
                _progress.value = SyncProgress(SyncPhase.DONE)
            } finally {
                _syncing.value = false
                _progress.value = null
            }
        }
    }

    private suspend fun syncFavorites(linkLocal: Boolean) {
        if (linkLocal) {
            val remoteIds = fetchAllFavorites().mapTo(HashSet()) { it.id }
            localMutex.withLock {
                database.withTransaction {
                    if (!settings.favoritesSyncEnabled) return@withTransaction
                    // Re-read after fetching: a local removal during the fetch must win.
                    val pendingIds = favoritePending().mapTo(HashSet()) { it.targetId }
                    val localOnly = mangaDao.getFavoritesOnce().filter {
                        it.id !in remoteIds && it.id !in pendingIds
                    }
                    _progress.value = SyncProgress(SyncPhase.MERGE_FAVORITES, 0, localOnly.size)
                    localOnly.forEach {
                        syncDao.enqueue(PendingSyncEntity(kind = PendingKind.FAVORITE_ADD, targetId = it.id))
                    }
                }
            }
        }
        pushFavoritePending()
        applyRemoteFavorites(fetchAllFavorites())
    }

    private suspend fun favoritePending(): List<PendingSyncEntity> =
        syncDao.getByKinds(listOf(PendingKind.FAVORITE_ADD, PendingKind.FAVORITE_REMOVE))

    private suspend fun blacklistPending(): List<PendingSyncEntity> =
        syncDao.getByKinds(listOf(PendingKind.BLACKLIST_ADD, PendingKind.BLACKLIST_REMOVE))

    private suspend fun pushFavoritePending(targetId: Long? = null) {
        val rows = if (targetId == null) favoritePending() else syncDao.getForTarget(
            listOf(PendingKind.FAVORITE_ADD, PendingKind.FAVORITE_REMOVE), targetId,
        )
        rows.forEachIndexed { index, row ->
            if (!settings.favoritesSyncEnabled) return
            // A preceding request may have suspended while this row was superseded locally.
            if (syncDao.getById(row.id) != null) {
                _progress.value = SyncProgress(SyncPhase.PUSH_FAVORITES, index + 1, rows.size)
                pushFavoriteRow(row)
            }
        }
    }

    private suspend fun pushFavoriteRow(row: PendingSyncEntity) {
        val add = row.kind == PendingKind.FAVORITE_ADD
        try {
            val response = favoriteCall {
                if (add) service.addFavorite(row.targetId) else service.removeFavorite(row.targetId)
            }
            check(response.favorited == add) { "favorite update was not applied" }
            syncDao.delete(row.id)
        } catch (e: HttpException) {
            if (e.code() == 404) {
                syncDao.delete(row.id)
            } else {
                throw e
            }
        }
    }

    private suspend fun fetchAllFavorites(): List<MangaSummary> {
        val first = favoriteCall { service.getFavorites(1) }
        check(first.numPages <= MAX_PAGES) { "favorites exceed the supported page limit" }
        val pageCount = first.numPages.coerceAtLeast(1)
        val result = first.result.toMutableList()
        _progress.value = SyncProgress(SyncPhase.PULL_FAVORITES, 1, pageCount)
        for (page in 2..pageCount) {
            val next = favoriteCall { service.getFavorites(page) }
            check(next.numPages <= pageCount) { "favorites changed while fetching; retry sync" }
            result += next.result
            _progress.value = SyncProgress(SyncPhase.PULL_FAVORITES, page, pageCount)
        }
        return result
    }

    private suspend fun applyRemoteFavorites(remote: List<MangaSummary>) {
        localMutex.withLock {
            database.withTransaction {
                if (!settings.favoritesSyncEnabled) return@withTransaction
                val localById = mangaDao.getFavoritesOnce().associateBy { it.id }
                val pending = favoritePending().associateBy { it.targetId }
                val entities = remote.filter { it.id !in pending }
                    .map { it.toFavorite(localById[it.id]) }.toMutableList()
                pending.values.filter { it.kind == PendingKind.FAVORITE_ADD }.forEach {
                    localById[it.targetId]?.let(entities::add)
                }
                if (entities.isEmpty()) {
                    mangaDao.deleteAllFavorites()
                } else {
                    mangaDao.insertFavorites(entities)
                    mangaDao.deleteFavoritesNotIn(entities.map { it.id })
                }
            }
        }
    }

    private suspend fun syncBlacklist() {
        val rows = blacklistPending()
        if (rows.isNotEmpty()) {
            // Legacy queues may contain both directions; only their latest intent is sent.
            val latest = rows.associateBy { it.targetId }.values
            _progress.value = SyncProgress(SyncPhase.PUSH_BLACKLIST)
            val result = service.updateBlacklist(
                BlacklistUpdateRequest(
                    added = latest.filter { it.kind == PendingKind.BLACKLIST_ADD }.map { it.targetId },
                    removed = latest.filter { it.kind == PendingKind.BLACKLIST_REMOVE }.map { it.targetId },
                )
            )
            check(result.success) { "blacklist update was not applied" }
            database.withTransaction { rows.forEach { syncDao.delete(it.id) } }
        }

        _progress.value = SyncProgress(SyncPhase.PULL_BLACKLIST)
        val remote = service.getBlacklist()
        localMutex.withLock {
            database.withTransaction {
                if (!settings.blacklistSyncEnabled) return@withTransaction
                val localById = mangaDao.getBlacklistedTagsOnce().associateBy { it.tagId }
                val pending = blacklistPending().associateBy { it.targetId }
                val entities = remote.tags.filter { it.id !in pending }.map { tag ->
                    BlacklistedTagEntity(
                        tagId = tag.id,
                        tagName = tag.name,
                        addedAt = localById[tag.id]?.addedAt ?: System.currentTimeMillis(),
                    )
                }.toMutableList()
                pending.values.filter { it.kind == PendingKind.BLACKLIST_ADD }.forEach {
                    localById[it.targetId]?.let(entities::add)
                }
                if (entities.isEmpty()) {
                    mangaDao.deleteAllBlacklistedTags()
                } else {
                    mangaDao.insertBlacklistedTags(entities)
                    mangaDao.deleteBlacklistedTagsNotIn(entities.map { it.tagId })
                }
            }
        }
    }

    suspend fun addFavorite(favorite: FavoriteEntity) {
        mutateFavorite(favorite.id, PendingKind.FAVORITE_ADD) { mangaDao.insert(favorite) }
    }

    suspend fun importFavorites(favorites: List<FavoriteEntity>) {
        localMutex.withLock {
            database.withTransaction {
                mangaDao.insertFavorites(favorites)
                val enqueue = accountStore.isBound() && settings.favoritesSyncEnabled
                favorites.forEach { favorite ->
                    replaceIntent(favorite.id, PendingKind.FAVORITE_ADD,
                        PendingKind.FAVORITE_ADD, PendingKind.FAVORITE_REMOVE, enqueue)
                }
            }
        }
    }

    suspend fun removeFavorite(id: Long) {
        mutateFavorite(id, PendingKind.FAVORITE_REMOVE) { mangaDao.deleteById(id) }
    }

    private suspend fun mutateFavorite(id: Long, kind: String, mutation: suspend () -> Unit) {
        localMutex.withLock {
            database.withTransaction {
                mutation()
                replaceIntent(id, kind, PendingKind.FAVORITE_ADD, PendingKind.FAVORITE_REMOVE,
                    accountStore.isBound() && settings.favoritesSyncEnabled)
            }
        }
        // Read the queue again inside the network lock: this caller's intent may be obsolete.
        syncMutex.withLock {
            if (accountStore.isBound() && settings.favoritesSyncEnabled && !settings.accountAuthInvalid) {
                accountResult { pushFavoritePending(id) }
            }
        }
    }

    suspend fun addBlacklistedTag(tag: BlacklistedTagEntity) {
        mutateBlacklist(tag.tagId, PendingKind.BLACKLIST_ADD) { mangaDao.insertBlacklistedTag(tag) }
    }

    suspend fun removeBlacklistedTag(tagId: Long) {
        mutateBlacklist(tagId, PendingKind.BLACKLIST_REMOVE) { mangaDao.removeBlacklistedTag(tagId) }
    }

    private suspend fun mutateBlacklist(tagId: Long, kind: String, mutation: suspend () -> Unit) {
        localMutex.withLock {
            database.withTransaction {
                mutation()
                replaceIntent(tagId, kind, PendingKind.BLACKLIST_ADD, PendingKind.BLACKLIST_REMOVE,
                    accountStore.isBound() && settings.blacklistSyncEnabled)
            }
        }
    }

    private suspend fun replaceIntent(
        targetId: Long,
        kind: String,
        addKind: String,
        removeKind: String,
        enqueue: Boolean,
    ) {
        syncDao.deleteByTarget(if (kind == addKind) removeKind else addKind, targetId)
        if (enqueue) syncDao.enqueue(PendingSyncEntity(kind = kind, targetId = targetId))
        else syncDao.deleteByTarget(kind, targetId)
    }

    suspend fun calibrateFavorite(detailFavorite: FavoriteEntity, serverFavorite: Boolean): Boolean? =
        localMutex.withLock {
            if (!accountStore.isBound() || !settings.favoritesSyncEnabled || settings.accountAuthInvalid) {
                return@withLock null
            }
            database.withTransaction {
                if (!syncDao.hasPendingFavorite(detailFavorite.id)) {
                    if (serverFavorite) {
                        val existing = mangaDao.getFavorite(detailFavorite.id)
                        mangaDao.insert(detailFavorite.copy(addedAt = existing?.addedAt ?: detailFavorite.addedAt))
                    } else {
                        mangaDao.deleteById(detailFavorite.id)
                    }
                }
                mangaDao.getFavorite(detailFavorite.id) != null
            }
        }

    suspend fun randomFavorite(): Result<Long> = syncMutex.withLock {
        accountResult {
            check(accountStore.isBound()) { "account not bound" }
            val response = favoriteCall { service.getRandomFavorite() }
            response.id?.takeIf { it > 0 } ?: error("empty favorites")
        }
    }

    /** Asks the server for a short lived archive URL (cbz / zip). */
    suspend fun downloadUrl(galleryId: Long, format: String): Result<String> = syncMutex.withLock {
        accountResult {
            check(accountStore.isBound()) { "account not bound" }
            val response = service.getDownloadUrl(galleryId, format)
            response.url.takeIf { it.isNotBlank() } ?: error("empty download url")
        }
    }

    private suspend fun <T> favoriteCall(block: suspend () -> T): T {
        lastFavoriteCallAt?.let { last ->
            val wait = favoriteCallIntervalMs - (monotonicTimeMs() - last)
            if (wait > 0) delay(wait)
        }
        lastFavoriteCallAt = monotonicTimeMs()
        return block()
    }

    private suspend fun <T> accountResult(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (t: Throwable) {
        if (t is HttpException && t.code() == 401) accountStore.markAuthInvalid()
        Result.failure(t)
    }

    private fun MangaSummary.toFavorite(existing: FavoriteEntity?): FavoriteEntity =
        FavoriteEntity(
            id = id,
            title = englishTitle ?: japaneseTitle ?: existing?.title ?: "",
            thumbnail = thumbnail,
            thumbnailWidth = thumbnailWidth,
            thumbnailHeight = thumbnailHeight,
            numPages = numPages,
            addedAt = existing?.addedAt ?: System.currentTimeMillis(),
        )

    private companion object {
        const val SYNC_STALE_MS = 15 * 60_000L
        const val MAX_PAGES = 200
    }
}
