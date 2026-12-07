package io.tl.mynhentai.ui.reader

import java.io.IOException
import okhttp3.OkHttpClient
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ReaderOfflineImageTest {
    @get:Rule val temp = TemporaryFolder()
    private val client = OkHttpClient()

    @Test fun exportsLocalImageFromPathWithSpacesWithoutNetwork() {
        val image = temp.newFile("page with spaces.webp")
        val bytes = byteArrayOf(82, 73, 70, 70, 0, -1)
        image.writeBytes(bytes)
        assertArrayEquals(bytes, openReaderImage(image.toURI().toASCIIString(), client).use { it.readBytes() })
    }

    @Test fun streamsRemoteImage() {
        MockWebServer().use { server ->
            server.start()
            server.enqueue(MockResponse.Builder().body("image content").build())
            assertEquals("image content", openReaderImage(server.url("/page.webp").toString(), client).use { it.reader().readText() })
        }
    }

    @Test fun rejectsHttpErrorInsteadOfSavingItsBody() {
        MockWebServer().use { server ->
            server.start()
            server.enqueue(MockResponse.Builder().code(404).body("not an image").build())
            assertThrows(IOException::class.java) {
                openReaderImage(server.url("/missing.webp").toString(), client).close()
            }
        }
    }
}
