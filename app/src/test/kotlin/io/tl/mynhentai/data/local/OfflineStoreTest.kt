package io.tl.mynhentai.data.local

import io.tl.mynhentai.data.model.Cover
import io.tl.mynhentai.data.model.MangaDetail
import io.tl.mynhentai.data.model.MangaPage
import io.tl.mynhentai.data.model.Tag
import io.tl.mynhentai.data.model.Title
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class OfflineStoreTest {
    @get:Rule val temporary = TemporaryFolder()

    private fun detail(id: Long = 123) = MangaDetail(
        id = id,
        mediaId = "456",
        title = Title(english = "Saved title", japanese = "保存", pretty = "Saved"),
        cover = Cover("galleries/456/cover.jpg", 400, 600),
        pages = listOf(
            MangaPage(1, "galleries/456/1.webp?token=abc", 800, 1200),
            MangaPage(2, "https://cdn.example/2.png", 900, 1300)
        ),
        tags = listOf(Tag(10, "test", "tag")),
        numPages = 2,
        numFavorites = 42,
        isFavorited = true,
        commentCount = 8
    )

    @Test fun restartRetainsFullMetadataAndDownloadedPages() = runBlocking {
        val root = temporary.newFolder()
        val original = detail()
        val store = OfflineStore(root)
        store.prepare(original)
        val page = store.pageFile(original.id, 1, original.pages[0].path)
        page.writeBytes(byteArrayOf(1, 2, 3))
        store.pageFile(original.id, 2, original.pages[1].path).writeBytes(byteArrayOf(4))

        val restored = OfflineStore(root)
        val saved = restored.getDetail(original.id)!!
        assertEquals(original.copy(isFavorited = null, pages = saved.pages), saved)
        assertEquals(page.toURI().toString(), saved.pages[0].path)
        assertEquals(original.cover, saved.cover)
        val gallery = restored.galleries.first().single()
        assertTrue(gallery.isComplete)
        assertEquals(2, gallery.cachedPages)
        assertEquals(2, gallery.totalPages)
        assertEquals(page.toURI().toString(), gallery.coverPath)
    }

    @Test fun partialDownloadKeepsMissingPageNetworkPathAndSurvivesPrepare() = runBlocking {
        val store = OfflineStore(temporary.newFolder())
        val original = detail()
        store.prepare(original)
        val local = store.pageFile(original.id, 1, original.pages[0].path)
        local.writeText("downloaded bytes")
        val saved = store.getDetail(original.id)!!
        assertEquals(local.toURI().toString(), saved.pages[0].path)
        assertEquals(original.pages[1], saved.pages[1])
        assertNull(saved.isFavorited)
        store.prepare(saved)
        val gallery = store.galleries.first().single()
        assertFalse(gallery.isComplete)
        assertEquals(1, gallery.cachedPages)
        assertEquals(2, gallery.totalPages)
        local.delete()
        assertEquals(original.pages[0], store.getDetail(original.id)!!.pages[0])
    }

    @Test fun incompleteAndEmptyFilesAreNeverReadAsDownloadedPages() = runBlocking {
        val store = OfflineStore(temporary.newFolder())
        val original = detail()
        store.prepare(original)
        val first = store.pageFile(original.id, 1, original.pages[0].path)
        File(first.parentFile, first.name + ".part").writeText("unfinished")
        store.pageFile(original.id, 2, original.pages[1].path).createNewFile()
        val gallery = store.galleries.first().single()
        assertEquals(0, gallery.cachedPages)
        assertFalse(gallery.isComplete)
        assertEquals(original.pages, store.getDetail(original.id)!!.pages)
        assertEquals(original.cover.path, gallery.coverPath)
    }

    @Test fun deletingOneGalleryRemovesItsFilesAndPreservesOtherDownloads() = runBlocking {
        val store = OfflineStore(temporary.newFolder())
        val first = detail(123)
        val second = detail(124)
        store.prepare(first)
        store.prepare(second)
        val firstPage = store.pageFile(first.id, 1, first.pages[0].path)
        firstPage.writeText("cached")
        store.delete(first.id)
        assertNull(store.getDetail(first.id))
        assertFalse(firstPage.exists())
        assertEquals(listOf(second.id), store.galleries.first().map { it.detail.id })
    }

    @Test fun corruptAndInconsistentManifestsDoNotHideValidGalleries() = runBlocking {
        val root = temporary.newFolder()
        val store = OfflineStore(root)
        store.prepare(detail())
        File(root, "124").mkdirs()
        File(root, "124/metadata.json").writeText("broken json")
        File(root, "125").mkdirs()
        File(root, "125/metadata.json").writeText(
            Json.encodeToString(MangaDetail.serializer(), detail(125).copy(numPages = 9))
        )
        File(root, "126").mkdirs()
        File(root, "126/metadata.json.part").writeText(
            Json.encodeToString(MangaDetail.serializer(), detail(126))
        )
        assertEquals(listOf(123L), OfflineStore(root).galleries.first().map { it.detail.id })
        assertNull(store.getDetail(124))
        assertNull(store.getDetail(125))
        assertNull(store.getDetail(126))
    }

    @Test fun fileNamesRetainSupportedImageTypesWithoutQueryStrings() {
        val directory = temporary.newFolder()
        assertEquals("7.webp", OfflineStore.pageFile(directory, 7, "gallery/7.WEBP?token=.jpg").name)
        assertEquals("8.jpeg", OfflineStore.pageFile(directory, 8, "https://cdn/8.jpeg#fragment").name)
        assertEquals("9.bin", OfflineStore.pageFile(directory, 9, "gallery/9.unknown?format=png").name)
    }
}
