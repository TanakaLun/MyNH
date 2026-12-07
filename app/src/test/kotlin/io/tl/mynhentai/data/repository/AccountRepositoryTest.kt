package io.tl.mynhentai.data.repository

import android.app.Application
import android.content.Context
import androidx.room.Room
import io.mockk.every
import io.mockk.mockk
import io.tl.mynhentai.data.api.AccountService
import io.tl.mynhentai.data.local.AccountStore
import io.tl.mynhentai.data.local.BackupData
import io.tl.mynhentai.data.local.BackupHelper
import io.tl.mynhentai.data.local.OfflineStore
import io.tl.mynhentai.data.local.BlacklistedTagEntity
import io.tl.mynhentai.data.local.FavoriteEntity
import io.tl.mynhentai.data.local.MangaDatabase
import io.tl.mynhentai.data.local.PendingKind
import io.tl.mynhentai.data.local.PendingSyncEntity
import io.tl.mynhentai.data.local.SecretStore
import io.tl.mynhentai.data.local.SettingsHelper
import io.tl.mynhentai.data.model.ApiFavoriteResponse
import io.tl.mynhentai.data.model.ApiResponse
import io.tl.mynhentai.data.model.ApiUser
import io.tl.mynhentai.data.model.BlacklistApiResponse
import io.tl.mynhentai.data.model.BlacklistListResponse
import io.tl.mynhentai.data.model.BlacklistUpdateRequest
import io.tl.mynhentai.data.model.BlacklistedTagDto
import io.tl.mynhentai.data.model.DownloadResponse
import io.tl.mynhentai.data.model.MangaSummary
import io.tl.mynhentai.data.model.RandomFavoriteResponse
import java.io.IOException
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class AccountRepositoryTest {
    private lateinit var database: MangaDatabase
    private lateinit var settings: SettingsHelper
    private lateinit var accountStore: AccountStore
    private lateinit var service: FakeAccountService
    private lateinit var repository: AccountRepository
    private var storedKey: String? = null

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication<Application>()
        context.getSharedPreferences(SettingsHelper.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        settings = SettingsHelper(context, OfflineStore(File(context.filesDir, "offline")))
        val secrets = mockk<SecretStore>()
        every { secrets.readApiKey() } answers { storedKey }
        every { secrets.saveApiKey(any()) } answers { storedKey = firstArg(); Unit }
        every { secrets.clear() } answers { storedKey = null; Unit }
        accountStore = AccountStore(settings, secrets)
        database = Room.inMemoryDatabaseBuilder(context, MangaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        service = FakeAccountService()
        repository = newRepository()
        runBlocking { repository.bind("first-key").getOrThrow() }
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun enqueueFailureRollsBackAllLocalMutationsAndOppositeCleanup() = runTest {
        val dao = database.mangaDao()
        val sync = database.syncDao()
        sync.enqueue(PendingSyncEntity(kind = PendingKind.FAVORITE_REMOVE, targetId = 1))
        sync.enqueue(PendingSyncEntity(kind = PendingKind.BLACKLIST_REMOVE, targetId = 2))
        dao.insert(favorite(3))
        sync.enqueue(PendingSyncEntity(kind = PendingKind.FAVORITE_ADD, targetId = 3))
        dao.insertBlacklistedTag(tag(4))
        sync.enqueue(PendingSyncEntity(kind = PendingKind.BLACKLIST_ADD, targetId = 4))
        val before = sync.getByKinds(ALL_KINDS)
        database.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER reject_pending BEFORE INSERT ON pending_sync " +
                "BEGIN SELECT RAISE(ABORT, 'enqueue failed'); END"
        )

        assertNotNull(runCatching { repository.addFavorite(favorite(1)) }.exceptionOrNull())
        assertNotNull(runCatching { repository.addBlacklistedTag(tag(2)) }.exceptionOrNull())
        assertNotNull(runCatching { repository.removeFavorite(3) }.exceptionOrNull())
        assertNotNull(runCatching { repository.removeBlacklistedTag(4) }.exceptionOrNull())

        assertNull(dao.getFavorite(1))
        assertFalse(dao.isTagBlacklisted(2))
        assertEquals(favorite(3), dao.getFavorite(3))
        assertTrue(dao.isTagBlacklisted(4))
        assertEquals(before, sync.getByKinds(ALL_KINDS))
        assertTrue(service.favoriteCalls.isEmpty())
    }

    @Test
    fun failedPushSurvivesRepositoryRecreation() = runTest {
        service.onAdd = { throw IOException("offline") }
        repository.addFavorite(favorite(1))
        assertEquals(listOf(1L), pending(PendingKind.FAVORITE_ADD))

        service.onAdd = {}
        newRepository().syncAll().getOrThrow()

        assertEquals(setOf(1L), service.favorites.keys)
        assertEquals(listOf(1L), database.mangaDao().getFavoritesOnce().map { it.id })
        assertTrue(database.syncDao().getByKinds(ALL_KINDS).isEmpty())
    }

    @Test
    fun rejectedAuthenticationStillPersistsNewIntents() = runTest {
        accountStore.markAuthInvalid()
        repository.addFavorite(favorite(1))
        repository.addBlacklistedTag(tag(2))
        repository.removeFavorite(1)
        repository.removeBlacklistedTag(2)

        assertNull(database.mangaDao().getFavorite(1))
        assertFalse(database.mangaDao().isTagBlacklisted(2))
        assertEquals(listOf(1L), pending(PendingKind.FAVORITE_REMOVE))
        assertEquals(listOf(2L), pending(PendingKind.BLACKLIST_REMOVE))
        assertTrue(service.favoriteCalls.isEmpty())
    }

    @Test
    fun disabledAndUnboundMutationsStillChangeLocalStateWithoutEnqueueing() = runTest {
        settings.favoritesSyncEnabled = false
        settings.blacklistSyncEnabled = false
        repository.addFavorite(favorite(1))
        repository.addBlacklistedTag(tag(2))
        assertNotNull(database.mangaDao().getFavorite(1))
        assertTrue(database.mangaDao().isTagBlacklisted(2))
        repository.removeFavorite(1)
        repository.removeBlacklistedTag(2)
        repository.unbind()
        settings.favoritesSyncEnabled = true
        settings.blacklistSyncEnabled = true
        repository.addFavorite(favorite(3))
        repository.addBlacklistedTag(tag(4))

        assertNull(database.mangaDao().getFavorite(1))
        assertFalse(database.mangaDao().isTagBlacklisted(2))
        assertNotNull(database.mangaDao().getFavorite(3))
        assertTrue(database.mangaDao().isTagBlacklisted(4))
        assertTrue(database.syncDao().getByKinds(ALL_KINDS).isEmpty())
        assertTrue(service.favoriteCalls.isEmpty())
    }

    @Test
    fun favoritePullPreservesAddAndRemoveCommittedDuringFetch() = runTest {
        database.mangaDao().insert(favorite(1))
        service.favorites[1] = summary(1)
        val fetch = Gate()
        service.onFavorites = { fetch.pause() }
        val syncing = async { repository.syncAll().getOrThrow() }
        fetch.entered.await()

        val removal = async { repository.removeFavorite(1) }
        database.mangaDao().isFavorite(1).first { !it }
        val addition = async { repository.addFavorite(favorite(2)) }
        database.mangaDao().isFavorite(2).first { it }
        fetch.release.complete(Unit)
        syncing.await()
        removal.await()
        addition.await()

        assertEquals(listOf(2L), database.mangaDao().getFavoritesOnce().map { it.id })
        assertEquals(setOf(2L), service.favorites.keys)
    }

    @Test
    fun favoriteRemovalWhileAddPushIsInFlightSurvivesAcknowledgement() = runTest {
        val add = Gate()
        val remove = Gate()
        service.onAdd = { add.pause() }
        service.onRemove = { remove.pause() }
        val addition = async { repository.addFavorite(favorite(1)) }
        add.entered.await()
        val oldRow = database.syncDao().getByKind(PendingKind.FAVORITE_ADD).single()
        val removal = async { repository.removeFavorite(1) }
        database.mangaDao().isFavorite(1).first { !it }
        add.release.complete(Unit)
        remove.entered.await()

        assertNull(database.syncDao().getById(oldRow.id))
        assertEquals(listOf(1L), pending(PendingKind.FAVORITE_REMOVE))
        assertNull(database.mangaDao().getFavorite(1))
        remove.release.complete(Unit)
        addition.await()
        removal.await()
        assertTrue(database.syncDao().getByKinds(ALL_KINDS).isEmpty())
        assertTrue(service.favorites.isEmpty())
    }

    @Test
    fun obsoleteImmediateCallReadsLatestIntentAndSameKindReplacementSurvives() = runTest {
        val firstAdd = Gate()
        val lastAdd = Gate()
        var calls = 0
        service.onAdd = {
            calls++
            if (calls == 1) firstAdd.pause() else lastAdd.pause()
        }
        val initial = async { repository.addFavorite(favorite(1)) }
        firstAdd.entered.await()
        val original = database.syncDao().getByKind(PendingKind.FAVORITE_ADD).single()
        val removal = async { repository.removeFavorite(1) }
        database.mangaDao().isFavorite(1).first { !it }
        val finalAddition = async { repository.addFavorite(favorite(1).copy(title = "latest")) }
        database.mangaDao().isFavorite(1).first { it }
        val latest = database.syncDao().getByKind(PendingKind.FAVORITE_ADD).single()
        assertTrue(latest.id > original.id)
        firstAdd.release.complete(Unit)
        lastAdd.entered.await()

        assertEquals(latest, database.syncDao().getById(latest.id))
        assertEquals(listOf("add:1", "add:1"), service.favoriteCalls)
        lastAdd.release.complete(Unit)
        initial.await()
        removal.await()
        finalAddition.await()
        assertEquals("latest", database.mangaDao().getFavorite(1)?.title)
        assertEquals(setOf(1L), service.favorites.keys)
        assertTrue(database.syncDao().getByKinds(ALL_KINDS).isEmpty())
    }

    @Test
    fun blacklistPullPreservesBothDirectionsCommittedDuringFetch() = runTest {
        settings.favoritesSyncEnabled = false
        database.mangaDao().insertBlacklistedTag(tag(1))
        service.tags[1] = BlacklistedTagDto(1, name = "tag1")
        val fetch = Gate()
        service.onBlacklist = { fetch.pause() }
        val syncing = async { repository.syncAll().getOrThrow() }
        fetch.entered.await()

        repository.removeBlacklistedTag(1)
        repository.addBlacklistedTag(tag(2))
        fetch.release.complete(Unit)
        syncing.await()

        assertEquals(listOf(tag(2)), database.mangaDao().getBlacklistedTagsOnce())
        assertEquals(listOf(1L), pending(PendingKind.BLACKLIST_REMOVE))
        assertEquals(listOf(2L), pending(PendingKind.BLACKLIST_ADD))
    }

    @Test
    fun disablingSyncDuringFetchPreservesSubsequentLocalEdits() = runTest {
        database.mangaDao().insert(favorite(1))
        service.favorites[1] = summary(1)
        val fetch = Gate()
        service.onFavorites = { fetch.pause() }
        val syncing = async { repository.syncAll().getOrThrow() }
        fetch.entered.await()
        settings.favoritesSyncEnabled = false
        val removal = async { repository.removeFavorite(1) }
        database.mangaDao().isFavorite(1).first { !it }
        val addition = async { repository.addFavorite(favorite(2)) }
        database.mangaDao().isFavorite(2).first { it }
        fetch.release.complete(Unit)
        syncing.await()
        removal.await()
        addition.await()

        assertEquals(listOf(2L), database.mangaDao().getFavoritesOnce().map { it.id })
        assertTrue(database.syncDao().getByKinds(ALL_KINDS).isEmpty())
        assertTrue(service.favoriteCalls.isEmpty())
    }

    @Test
    fun firstBindMergeUploadsLocalFavoritesAndKeepsRemoteFavorites() = runTest {
        database.mangaDao().insert(favorite(1))
        service.favorites[2] = summary(2)
        settings.accountMergePending = true
        repository.syncAll(linkLocal = true).getOrThrow()

        assertEquals(setOf(1L, 2L), database.mangaDao().getFavoritesOnce().map { it.id }.toSet())
        assertEquals(setOf(1L, 2L), service.favorites.keys)
        assertTrue(database.syncDao().getByKinds(ALL_KINDS).isEmpty())
        assertFalse(settings.accountMergePending)
    }

    @Test
    fun blacklistPushAcknowledgesOnlyRowsActuallySent() = runTest {
        settings.favoritesSyncEnabled = false
        repository.addBlacklistedTag(tag(1))
        repository.removeBlacklistedTag(2)
        repository.addBlacklistedTag(tag(3))
        val sent = database.syncDao().getByKinds(ALL_KINDS)
        val push = Gate()
        service.onUpdateBlacklist = { push.pause() }
        val syncing = async { repository.syncAll().getOrThrow() }
        push.entered.await()

        repository.removeBlacklistedTag(1)
        repository.addBlacklistedTag(tag(2))
        // Renew the original direction, forcing a new row with the same unique key.
        repository.addBlacklistedTag(tag(3).copy(tagName = "latest"))
        val latest = database.syncDao().getByKind(PendingKind.BLACKLIST_ADD)
        push.release.complete(Unit)
        syncing.await()

        assertTrue(sent.none { row -> database.syncDao().getById(row.id) != null })
        assertEquals(latest, database.syncDao().getByKind(PendingKind.BLACKLIST_ADD))
        assertEquals(listOf(1L), pending(PendingKind.BLACKLIST_REMOVE))
        assertEquals(setOf(2L, 3L), database.mangaDao().getAllBlacklistedTagIds().toSet())
        assertEquals("latest", database.mangaDao().getBlacklistedTagsOnce().first { it.tagId == 3L }.tagName)
        assertEquals(BlacklistUpdateRequest(added = listOf(1, 3), removed = listOf(2)), service.blacklistUpdates.single())
    }

    @Test
    fun failedBlacklistPushRetainsIntentsForNextRepository() = runTest {
        settings.favoritesSyncEnabled = false
        repository.addBlacklistedTag(tag(1))
        repository.removeBlacklistedTag(2)
        service.onUpdateBlacklist = { throw IOException("offline") }
        assertTrue(repository.syncAll().isFailure)
        assertEquals(listOf(1L), pending(PendingKind.BLACKLIST_ADD))
        assertEquals(listOf(2L), pending(PendingKind.BLACKLIST_REMOVE))
        service.onUpdateBlacklist = {}
        newRepository().syncAll().getOrThrow()
        assertTrue(database.syncDao().getByKinds(ALL_KINDS).isEmpty())
        assertEquals(setOf(1L), service.tags.keys)
    }

    @Test
    fun cancellationDuringPushPropagatesAndLeavesDurableIntent() = runTest {
        val entered = CompletableDeferred<Unit>()
        service.onAdd = { entered.complete(Unit); awaitCancellation() }
        val operation = launch { repository.addFavorite(favorite(1)) }
        entered.await()
        operation.cancelAndJoin()

        assertTrue(operation.isCancelled)
        assertEquals(listOf(1L), pending(PendingKind.FAVORITE_ADD))
        assertNotNull(database.mangaDao().getFavorite(1))
        service.onAdd = {}
        newRepository().syncAll().getOrThrow()
        assertEquals(setOf(1L), service.favorites.keys)
    }

    @Test
    fun cancellationDuringSyncIsThrownInsteadOfReturnedAsFailure() = runTest {
        service.onFavorites = { throw CancellationException("cancelled fetch") }
        val thrown = runCatching { repository.syncAll() }.exceptionOrNull()
        assertTrue(thrown is CancellationException)
        assertFalse(repository.syncing.value)
        assertNull(repository.progress.value)
    }

    @Test
    fun firstBindMergeDoesNotResurrectRemovalMadeDuringFetch() = runTest {
        database.mangaDao().insert(favorite(1))
        settings.accountMergePending = true
        val fetch = Gate()
        service.onFavorites = { fetch.pause() }
        val syncing = async { repository.syncAll(linkLocal = true).getOrThrow() }
        fetch.entered.await()
        val removal = async { repository.removeFavorite(1) }
        database.mangaDao().isFavorite(1).first { !it }
        fetch.release.complete(Unit)
        syncing.await()
        removal.await()

        assertNull(database.mangaDao().getFavorite(1))
        assertFalse(service.favoriteCalls.any { it == "add:1" })
        assertFalse(settings.accountMergePending)
    }

    @Test
    fun excessiveRemotePageCountFailsWithoutTruncatingLocalMirror() = runTest {
        database.mangaDao().insert(favorite(1))
        service.favoritePages = 201
        assertTrue(repository.syncAll().isFailure)
        assertEquals(favorite(1), database.mangaDao().getFavorite(1))
        assertEquals(0L, settings.accountLastSyncAt)
    }

    @Test
    fun calibrationReturnsPersistedStateAndPreservesPendingIntent() = runTest {
        service.onAdd = { throw IOException("offline") }
        repository.addFavorite(favorite(1))
        assertEquals(true, repository.calibrateFavorite(favorite(1), serverFavorite = false))
        service.onRemove = { throw IOException("offline") }
        repository.removeFavorite(1)
        assertEquals(false, repository.calibrateFavorite(favorite(1), serverFavorite = true))
        assertNull(database.mangaDao().getFavorite(1))
        assertEquals(true, repository.calibrateFavorite(favorite(2), serverFavorite = true))
        assertEquals(false, repository.calibrateFavorite(favorite(2), serverFavorite = false))
        settings.favoritesSyncEnabled = false
        assertNull(repository.calibrateFavorite(favorite(3), serverFavorite = true))
        assertNull(database.mangaDao().getFavorite(3))
    }

    @Test
    fun rebindKeepsSameAccountsQueueAndClearsDifferentAccountsQueue() = runTest {
        accountStore.markAuthInvalid()
        repository.addFavorite(favorite(1))
        repository.bind("replacement-key").getOrThrow()
        assertEquals(listOf(1L), pending(PendingKind.FAVORITE_ADD))
        assertFalse(settings.accountAuthInvalid)
        service.user = ApiUser(2, "second")
        repository.bind("second-key").getOrThrow()
        assertTrue(database.syncDao().getByKinds(ALL_KINDS).isEmpty())
        assertTrue(settings.accountMergePending)
        accountStore.markAuthInvalid()
        repository.addFavorite(favorite(2))
        assertEquals(listOf(2L), pending(PendingKind.FAVORITE_ADD))
    }

    @Test
    fun bindingAndUnbindingWaitForInflightPushAndDoNotClearNewWorkLater() = runTest {
        val push = Gate()
        service.onAdd = { push.pause() }
        val addition = async { repository.addFavorite(favorite(1)) }
        push.entered.await()
        val unbinding = async { repository.unbind() }
        service.user = ApiUser(2, "second")
        val binding = async { repository.bind("second-key").getOrThrow() }
        runCurrent()
        assertFalse(unbinding.isCompleted)
        assertFalse(binding.isCompleted)
        assertEquals("first-key", storedKey)
        push.release.complete(Unit)
        addition.await()
        unbinding.await()
        binding.await()
        accountStore.markAuthInvalid()
        repository.addFavorite(favorite(2))
        runCurrent()

        assertEquals("second-key", storedKey)
        assertEquals(2L, accountStore.state.value?.profile?.id)
        assertEquals(listOf(2L), pending(PendingKind.FAVORITE_ADD))
    }

    @Test
    fun randomFavoritesAndMirrorFetchShareMonotonicFavoriteThrottle() = runTest {
        val times = mutableListOf<Long>()
        service.onAdd = { times += testScheduler.currentTime }
        service.onRandom = { times += testScheduler.currentTime }
        service.onFavorites = { times += testScheduler.currentTime }
        val throttled = newRepository(intervalMs = 4_300L, clock = { testScheduler.currentTime })
        throttled.addFavorite(favorite(1))
        assertEquals(1L, throttled.randomFavorite().getOrThrow())
        throttled.syncAll().getOrThrow()
        assertEquals(listOf(0L, 4_300L, 8_600L), times)
    }

    @Test
    fun restoredFavoritesReplacePendingRemovalAndSurviveNextRemoteMirror() = runTest {
        accountStore.markAuthInvalid()
        repository.removeFavorite(1)
        val backup = BackupHelper(RuntimeEnvironment.getApplication<Application>(),
            database.mangaDao(), database.usageDao(), settings, repository)

        backup.importFrom(BackupData(favorites = listOf(favorite(1), favorite(2))),
            favorites = true, history = false, backupSettings = false, statistics = false)

        assertEquals(listOf(1L, 2L), pending(PendingKind.FAVORITE_ADD))
        assertTrue(pending(PendingKind.FAVORITE_REMOVE).isEmpty())
        accountStore.clearAuthInvalid()
        newRepository().syncAll().getOrThrow()
        assertEquals(setOf(1L, 2L), database.mangaDao().getFavoritesOnce().map { it.id }.toSet())
    }

    private fun newRepository(intervalMs: Long = 0, clock: () -> Long = { 0L }) = AccountRepository(
        service, accountStore, settings, database.mangaDao(), database.syncDao(), database,
        favoriteCallIntervalMs = intervalMs, monotonicTimeMs = clock,
    )

    private suspend fun pending(kind: String): List<Long> =
        database.syncDao().getByKind(kind).map { it.targetId }

    private class Gate {
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        suspend fun pause() {
            entered.complete(Unit)
            release.await()
        }
    }

    private class FakeAccountService : AccountService {
        var user = ApiUser(1, "first")
        val favorites = linkedMapOf<Long, MangaSummary>()
        val tags = linkedMapOf<Long, BlacklistedTagDto>()
        val favoriteCalls = mutableListOf<String>()
        val blacklistUpdates = mutableListOf<BlacklistUpdateRequest>()
        var favoritePages = 1
        var onAdd: suspend (Long) -> Unit = {}
        var onRemove: suspend (Long) -> Unit = {}
        var onFavorites: suspend (Int) -> Unit = {}
        var onRandom: suspend () -> Unit = {}
        var onBlacklist: suspend () -> Unit = {}
        var onUpdateBlacklist: suspend () -> Unit = {}

        override suspend fun getMe(): ApiUser = user

        override suspend fun getFavorites(page: Int): ApiResponse<MangaSummary> {
            val snapshot = ApiResponse(favorites.values.toList(), favoritePages, 25)
            onFavorites(page)
            return snapshot
        }

        override suspend fun getRandomFavorite(): RandomFavoriteResponse {
            onRandom()
            return RandomFavoriteResponse(favorites.keys.firstOrNull())
        }

        override suspend fun getFavorite(id: Long) = ApiFavoriteResponse(id in favorites)

        override suspend fun addFavorite(id: Long): ApiFavoriteResponse {
            favoriteCalls += "add:$id"
            onAdd(id)
            favorites[id] = summary(id)
            return ApiFavoriteResponse(true)
        }

        override suspend fun removeFavorite(id: Long): ApiFavoriteResponse {
            favoriteCalls += "remove:$id"
            onRemove(id)
            favorites.remove(id)
            return ApiFavoriteResponse(false)
        }

        override suspend fun getBlacklist(): BlacklistListResponse {
            val snapshot = BlacklistListResponse(tags.values.toList(), tags.size)
            onBlacklist()
            return snapshot
        }

        override suspend fun updateBlacklist(body: BlacklistUpdateRequest): BlacklistApiResponse {
            blacklistUpdates += body
            onUpdateBlacklist()
            body.added.forEach { tags[it] = BlacklistedTagDto(it, name = "tag$it") }
            body.removed.forEach { tags.remove(it) }
            return BlacklistApiResponse(success = true, count = tags.size)
        }

        override suspend fun getDownloadUrl(id: Long, format: String) =
            DownloadResponse("https://example.test/$id.$format")
    }

    private companion object {
        val ALL_KINDS = listOf(
            PendingKind.FAVORITE_ADD, PendingKind.FAVORITE_REMOVE,
            PendingKind.BLACKLIST_ADD, PendingKind.BLACKLIST_REMOVE,
        )

        fun favorite(id: Long) = FavoriteEntity(id, "favorite$id", "thumb$id", 100, 200, 10, addedAt = id)
        fun tag(id: Long) = BlacklistedTagEntity(id, "tag$id", addedAt = id)
        fun summary(id: Long) = MangaSummary(id, "$id", "favorite$id", thumbnail = "thumb$id",
            thumbnailWidth = 100, thumbnailHeight = 200, numPages = 10)
    }
}
