package io.tl.mynhentai.data.local

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream

/** Only a fully received, nonempty response becomes visible under its final name. */
object AtomicPageTransfer {
    fun isComplete(file: File): Boolean = file.isFile && file.length() > 0 && !file.name.endsWith(".part")

    fun copy(source: File, destination: File, progress: (Long) -> Unit = {}) {
        source.inputStream().use { write(it, destination, source.length(), progress) }
    }

    fun write(
        input: InputStream,
        destination: File,
        contentLength: Long = -1,
        progress: (Long) -> Unit = {},
    ) {
        destination.parentFile?.mkdirs()
        val part = File(destination.parentFile, "${destination.name}.part")
        try {
            var received = 0L
            FileOutputStream(part).use { output ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count == -1) break
                    output.write(buffer, 0, count)
                    received += count
                    progress(received)
                }
                if (received == 0L || (contentLength >= 0L && received != contentLength)) {
                    throw IOException("Incomplete download: $received of $contentLength bytes")
                }
                output.fd.sync()
            }
            if (!part.renameTo(destination)) throw IOException("Cannot commit downloaded file")
        } finally {
            part.delete()
        }
    }
}
