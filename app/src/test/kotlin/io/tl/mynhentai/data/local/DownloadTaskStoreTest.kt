package io.tl.mynhentai.data.local

import java.io.File
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DownloadTaskStoreTest {
    @get:Rule val temporary = TemporaryFolder()

    private fun store() = DownloadTaskStore(File(temporary.root, "download_tasks"))
    private fun DownloadTaskStore.pageTask(id: Long = 42) = enqueue(
        DownloadKind.DOWNLOAD, id, "Gallery $id",
        listOf(1 to "https://images.test/first.webp?size=full", 2 to "https://images.test/second.gif"),
    )

    @Test fun restartRestoresJournalWithStableIdentityAndExportTarget() {
        val first = store()
        val task = first.pageTask()
        first.update(task.id) { it.copy(status = DownloadStatus.RUNNING, targetUri = "content://downloads/37") }

        val restored = store().get(task.id)!!
        assertEquals(task.id, restored.id)
        assertEquals(task.pages, restored.pages)
        assertEquals(task.directory, restored.directory)
        assertEquals("content://downloads/37", restored.targetUri)
        assertEquals(DownloadStatus.RUNNING, restored.status)
    }

    @Test fun activeRequestsDeduplicateByKindAndGalleryAcrossRestart() {
        val first = store()
        val task = first.pageTask()
        val restarted = store()
        val duplicate = restarted.pageTask()
        val cache = restarted.enqueue(DownloadKind.CACHE, task.galleryId, "Offline", emptyList())
        val other = restarted.pageTask(43)

        assertEquals(task.id, duplicate.id)
        assertNotEquals(task.id, cache.id)
        assertNotEquals(task.id, other.id)
        assertEquals(3, restarted.resumable().size)
    }

    @Test fun onlyQueuedAndInterruptedRunningTasksResumeAutomatically() {
        val first = store()
        val queued = first.pageTask(1)
        val interrupted = first.pageTask(2)
        first.update(interrupted.id) { it.copy(status = DownloadStatus.RUNNING) }
        val failed = first.pageTask(3)
        first.update(failed.id) { it.copy(status = DownloadStatus.FAILED, error = "Network lost") }
        val cancelled = first.pageTask(4)
        first.cancel(cancelled.id)
        val completed = first.pageTask(5)
        first.update(completed.id) { it.copy(status = DownloadStatus.COMPLETED) }

        val restarted = store()
        assertEquals(setOf(queued.id, interrupted.id), restarted.resumable().map { it.id }.toSet())
        assertEquals("Network lost", restarted.get(failed.id)!!.error)
        assertEquals(DownloadStatus.CANCELLED, restarted.get(cancelled.id)!!.status)
        assertTrue(restarted.retry(failed.id))
        assertTrue(restarted.retry(cancelled.id))
        assertFalse(restarted.retry(completed.id))
        assertEquals(DownloadStatus.QUEUED, store().get(failed.id)!!.status)
    }

    @Test fun restartCountsOnlyCommittedNonemptyPagesAndPreservesThemForRetry() {
        val first = store()
        val task = first.pageTask()
        val good = OfflineStore.pageFile(File(task.directory), 1, task.pages[0].url)
        AtomicPageTransfer.write("complete page".byteInputStream(), good, 13)
        val second = OfflineStore.pageFile(File(task.directory), 2, task.pages[1].url)
        second.writeBytes(byteArrayOf())
        File(second.parentFile, "${second.name}.part").writeText("unfinished")
        first.update(task.id) { it.copy(status = DownloadStatus.FAILED) }

        val restarted = store()
        restarted.refresh()
        assertEquals(1, restarted.tasks.value.single().completedPages)
        assertTrue(restarted.retry(task.id))
        assertEquals("complete page", good.readText())
        assertEquals(1, restarted.tasks.value.single().completedPages)
    }

    @Test fun interruptedJournalWriteCannotReplaceLastCommittedState() {
        val first = store()
        val task = first.pageTask()
        File(first.rootDir, "${task.id}.json.part").writeText("{broken new task")
        File(first.rootDir, "corrupted.json").writeText("broken unrelated journal")

        val restarted = store()
        assertEquals(DownloadStatus.QUEUED, restarted.get(task.id)!!.status)
        assertEquals(listOf(task.id), restarted.resumable().map { it.id })
    }

    @Test fun failedCommitLeavesPreviousInMemoryAndDiskState() {
        val first = store()
        val task = first.pageTask()
        File(first.rootDir, "${task.id}.json.part").mkdir()
        try {
            first.update(task.id) { it.copy(status = DownloadStatus.COMPLETED) }
            throw AssertionError("Expected journal write failure")
        } catch (_: IOException) { }
        assertEquals(DownloadStatus.QUEUED, first.get(task.id)!!.status)
        assertEquals(DownloadStatus.QUEUED, store().get(task.id)!!.status)
    }

    @Test fun removingTerminalTaskKeepsOfflinePagesButRemovesDownloadStaging() {
        val first = store()
        val cacheDir = File(temporary.root, "offline/42").apply { mkdirs() }
        val page = File(cacheDir, "1.jpg").apply { writeText("cached") }
        val cache = first.enqueue(DownloadKind.CACHE, 42, "Offline", emptyList(), directory = cacheDir.absolutePath)
        assertFalse(first.remove(cache.id))
        first.cancel(cache.id)
        assertTrue(first.remove(cache.id))
        assertEquals("cached", page.readText())

        val download = first.pageTask()
        File(download.directory).mkdirs()
        File(download.directory, "1.webp").writeText("staged")
        first.cancel(download.id)
        assertTrue(first.remove(download.id))
        assertFalse(File(download.directory).exists())
        assertTrue(store().resumable().isEmpty())
    }
}
