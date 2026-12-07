package io.tl.mynhentai.data.repository

import io.mockk.mockk
import io.mockk.coEvery
import io.mockk.coVerify
import io.tl.mynhentai.data.api.CdnRepository
import io.tl.mynhentai.data.api.MangaService
import io.tl.mynhentai.data.local.MangaDao
import io.tl.mynhentai.data.local.OfflineStore
import io.tl.mynhentai.data.local.ReadProgressEntity
import io.tl.mynhentai.data.local.SettingsHelper
import io.tl.mynhentai.data.model.ApiResponse
import io.tl.mynhentai.data.model.CdnResponse
import io.tl.mynhentai.data.model.Cover
import io.tl.mynhentai.data.model.MangaDetail
import io.tl.mynhentai.data.model.MangaPage
import io.tl.mynhentai.data.model.MangaSummary
import io.tl.mynhentai.data.model.RelatedGalleriesResponse
import io.tl.mynhentai.data.model.Title
import io.tl.mynhentai.data.tracker.UsageTracker
import io.tl.mynhentai.ui.reader.ReaderUiState
import io.tl.mynhentai.ui.reader.ReaderViewModel
import java.io.IOException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class MangaRepositoryOfflineTest {
    @get:Rule val temporary = TemporaryFolder()

    private fun cdn(service: MangaService) =
        CdnRepository(service, mockk<SettingsHelper>(relaxed = true))

    private fun detail(id: Long) = MangaDetail(
        id = id,
        mediaId = "media$id",
        title = Title(english = "Gallery $id"),
        cover = Cover("galleries/$id/cover.jpg", 400, 600),
        pages = listOf(MangaPage(1, "galleries/$id/1.webp", 800, 1200)),
        numPages = 1,
        isFavorited = true
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun readerLoadsOfflinePagesAndRestoresClampedProgress() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val store = OfflineStore(temporary.newFolder())
            val original = detail(123).copy(
                pages = (1..3).map { MangaPage(it, "galleries/123/$it.webp", 800, 1200) },
                numPages = 3
            )
            store.prepare(original)
            original.pages.forEach { store.pageFile(123, it.number, it.path).writeText("cached page") }
            val service = FakeService { throw IOException("Offline") }
            val cdn = cdn(service)
            val dao = mockk<MangaDao>(relaxed = true)
            val repository = MangaRepository(service, cdn, dao, store)
            for ((saved, expected) in listOf(2 to 2, 99 to 3, -5 to 1)) {
                coEvery { dao.getReadProgress(123) } returns ReadProgressEntity(123, saved)
                val reader = ReaderViewModel(repository, cdn, mockk<UsageTracker>(relaxed = true))
                reader.load(123)
                val loaded = reader.uiState.first { it !is ReaderUiState.Loading }
                assertTrue("Expected offline reader success, got $loaded", loaded is ReaderUiState.Success)
                val state = loaded as ReaderUiState.Success
                assertEquals(expected, state.initialPage)
                assertEquals(original.pages.map { store.pageFile(123, it.number, it.path).toURI().toString() },
                    state.pages.map { it.path })
                assertEquals(state.pages.first().path, reader.resolveImageUrl(state.pages.first().path))
            }
            coVerify(exactly = 3) { dao.insertHistory(match { it.thumbnail == original.cover.path }) }
            assertTrue(service.detailRequests.isEmpty())
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test fun savedGalleryIsReadableAfterRestartWithUnavailableService() = runBlocking {
        val root = temporary.newFolder()
        val store = OfflineStore(root)
        val original = detail(123)
        store.prepare(original)
        val file = store.pageFile(123, 1, original.pages.single().path)
        file.writeText("downloaded")
        val service = FakeService { throw IOException("Offline") }
        val repository = MangaRepository(service, cdn(service), mockk<MangaDao>(), OfflineStore(root))

        val saved = repository.getDetail(123)
        assertEquals("Gallery 123", saved.title.english)
        assertEquals(file.toURI().toString(), saved.pages.single().path)
        assertEquals(original.cover, saved.cover)
        assertNull(saved.isFavorited)
        assertTrue(service.detailRequests.isEmpty())
        assertEquals(file.toURI().toString(), repository.resolveImageUrl(saved.pages.single().path))
    }

    @Test fun unsavedGalleryUsesOnlineDetailAndRetainsServerFavoriteState() = runBlocking {
        val expected = detail(456)
        val service = FakeService { expected }
        val repository = MangaRepository(
            service, cdn(service), mockk<MangaDao>(), OfflineStore(temporary.newFolder())
        )
        assertEquals(expected, repository.getDetail(456))
        assertEquals(listOf(456L), service.detailRequests)
    }

    @Test fun cdnResolversPreserveLocalAndAbsoluteNetworkUrls() = runBlocking {
        val service = FakeService { detail(it) }
        val cdn = cdn(service)
        val urls = listOf("file:///data/offline/123/1.webp", "https://cdn.example/1.png?token=1", "http://cdn.example/2.jpg")
        for (url in urls) {
            assertEquals(url, cdn.resolveImageUrl(url))
            assertEquals(url, cdn.resolveThumbnailUrl(url))
        }
        cdn.refresh()
        for (url in urls) {
            assertEquals(url, cdn.resolveImageUrl(url))
            assertEquals(url, cdn.resolveThumbnailUrl(url))
        }
        assertEquals("https://images.example/gallery/1.jpg", cdn.resolveImageUrl("gallery/1.jpg"))
        assertEquals("https://thumbs.example/gallery/1.jpg", cdn.resolveThumbnailUrl("gallery/1.jpg"))
    }

    private class FakeService(private val detail: (Long) -> MangaDetail) : MangaService {
        val detailRequests = mutableListOf<Long>()
        override suspend fun getGalleryDetail(id: Long): MangaDetail {
            detailRequests += id
            return detail(id)
        }
        override suspend fun getCdnServers() = CdnResponse(
            imageServers = listOf("https://images.example"),
            thumbServers = listOf("https://thumbs.example")
        )
        override suspend fun getPopular(page: Int): List<MangaSummary> = error("Unused endpoint")
        override suspend fun getGalleries(page: Int, sort: String): ApiResponse<MangaSummary> = error("Unused endpoint")
        override suspend fun getRandom(): MangaSummary = error("Unused endpoint")
        override suspend fun getRelated(id: Long): RelatedGalleriesResponse = error("Unused endpoint")
        override suspend fun search(query: String, page: Int, sort: String): ApiResponse<MangaSummary> = error("Unused endpoint")
    }
}
