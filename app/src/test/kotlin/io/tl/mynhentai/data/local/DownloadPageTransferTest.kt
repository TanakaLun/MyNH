package io.tl.mynhentai.data.local

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DownloadPageTransferTest {
    @get:Rule val temporary = TemporaryFolder()

    @Test fun finalPageAppearsOnlyAfterWholeResponseIsCommitted() {
        val destination = File(temporary.root, "1.avif")
        val bytes = ByteArray(80_000) { (it % 251).toByte() }
        AtomicPageTransfer.write(bytes.inputStream(), destination, bytes.size.toLong()) {
            assertFalse(destination.exists())
            assertTrue(File(temporary.root, "1.avif.part").exists())
        }
        assertTrue(bytes.contentEquals(destination.readBytes()))
        assertTrue(AtomicPageTransfer.isComplete(destination))
        assertFalse(File(temporary.root, "1.avif.part").exists())
    }

    @Test fun truncatedAndEmptyBodiesNeverBecomeReusablePages() {
        val destination = File(temporary.root, "2.webp")
        for ((body, expected) in listOf("short" to 100L, "" to 0L, "too long" to 3L)) {
            try {
                AtomicPageTransfer.write(body.byteInputStream(), destination, expected)
                throw AssertionError("Expected incomplete response")
            } catch (_: IOException) { }
            assertFalse(AtomicPageTransfer.isComplete(destination))
            assertFalse(File(temporary.root, "2.webp.part").exists())
        }
    }

    @Test fun unknownLengthResponseStillRequiresNonemptySuccessfulEnd() {
        val destination = File(temporary.root, "3.gif")
        AtomicPageTransfer.write("GIF bytes".byteInputStream(), destination)
        assertEquals("GIF bytes", destination.readText())
        assertTrue(AtomicPageTransfer.isComplete(destination))
    }

    @Test fun failedReplacementPreservesPreviouslyCommittedPage() {
        val destination = File(temporary.root, "4.jpeg").apply { writeText("previous good page") }
        val input = object : InputStream() {
            private var reads = 0
            override fun read(): Int {
                if (reads++ < 4) return 'x'.code
                throw IOException("Connection interrupted")
            }
        }
        try {
            AtomicPageTransfer.write(input, destination, 20)
            throw AssertionError("Expected interrupted response")
        } catch (_: IOException) { }
        assertEquals("previous good page", destination.readText())
        assertFalse(File(temporary.root, "4.jpeg.part").exists())
    }

    @Test fun cancellationDeletesPartialPageAndRetryCanCommit() {
        val destination = File(temporary.root, "5.png")
        try {
            AtomicPageTransfer.write(ByteArray(100_000).inputStream(), destination) {
                throw CancellationException("Cancelled by user")
            }
            throw AssertionError("Expected cancellation")
        } catch (_: CancellationException) { }
        assertFalse(destination.exists())
        assertFalse(File(temporary.root, "5.png.part").exists())
        AtomicPageTransfer.write("retry succeeded".byteInputStream(), destination, 15)
        assertEquals("retry succeeded", destination.readText())
    }

    @Test fun stalePartialFileIsReplacedAndNeverCountedAsComplete() {
        val destination = OfflineStore.pageFile(temporary.root, 6, "https://images.test/picture.WEBP?token=ignored")
        val partial = File(destination.parentFile, "${destination.name}.part").apply { writeText("stale prefix") }
        assertFalse(AtomicPageTransfer.isComplete(partial))
        AtomicPageTransfer.write("fresh".byteInputStream(), destination, 5)
        assertEquals("6.webp", destination.name)
        assertEquals("fresh", destination.readText())
        assertFalse(partial.exists())
    }

    @Test fun cachedFileUriCanBeCopiedToDownloadStagingForZipExport() {
        val source = File(temporary.root, "offline/42/1.avif").apply {
            parentFile!!.mkdirs()
            writeText("cached avif bytes")
        }
        val url = source.toURI().toString()
        val destination = OfflineStore.pageFile(File(temporary.root, "download_staging/download_42"), 1, url)
        AtomicPageTransfer.copy(File(java.net.URI(url)), destination)
        assertEquals("1.avif", destination.name)
        assertEquals(source.readText(), destination.readText())
        assertEquals("cached avif bytes", source.readText())
        assertFalse(File(destination.parentFile, "${destination.name}.part").exists())
    }
}
