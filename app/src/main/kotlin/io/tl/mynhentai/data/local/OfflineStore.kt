package io.tl.mynhentai.data.local

import io.tl.mynhentai.data.model.MangaDetail
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Blocking disk operations; callers must use an IO dispatcher. */
class OfflineStore(private val rootDir: File) {
    private val json = Json { ignoreUnknownKeys = true }
    private val entries = MutableStateFlow<List<OfflineGallery>>(emptyList())

    // Discover persisted galleries when a screen subscribes, without disk IO during DI creation.
    val galleries: Flow<List<OfflineGallery>> = entries.onStart {
        withContext(Dispatchers.IO) { refresh() }
    }

    @Synchronized
    fun prepare(detail: MangaDetail) {
        require(detail.id > 0 && detail.numPages > 0 && detail.numPages == detail.pages.size)
        require(detail.pages.all { it.number in 1..detail.numPages } && detail.pages.map { it.number }.distinct().size == detail.pages.size)
        val previous = readMetadata(detail.id)
        val saved = detail.copy(
            isFavorited = null,
            cover = if (detail.cover.path.startsWith("file:", ignoreCase = true)) {
                previous?.cover ?: throw IOException("Original offline cover metadata is unavailable")
            } else detail.cover,
            pages = detail.pages.map { page ->
                if (page.path.startsWith("file:", ignoreCase = true)) {
                    previous?.pages?.firstOrNull { it.number == page.number }
                        ?: throw IOException("Original offline page metadata is unavailable")
                } else page
            }
        )
        val directory = directory(detail.id)
        if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Cannot create offline directory")
        val pending = File(directory, "metadata.json.part")
        FileOutputStream(pending).use { output ->
            output.write(json.encodeToString(MangaDetail.serializer(), saved).toByteArray(Charsets.UTF_8))
            output.fd.sync()
        }
        Files.move(
            pending.toPath(), File(directory, "metadata.json").toPath(),
            StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING
        )
        refresh()
    }

    fun directory(galleryId: Long): File {
        require(galleryId > 0)
        return File(rootDir, galleryId.toString())
    }

    fun pageFile(galleryId: Long, number: Int, path: String): File =
        pageFile(directory(galleryId), number, path)

    @Synchronized
    fun getDetail(galleryId: Long): MangaDetail? = readMetadata(galleryId)?.let(::localDetail)

    @Synchronized
    fun refresh() {
        entries.value = rootDir.listFiles().orEmpty().mapNotNull { directory ->
            val id = directory.name.toLongOrNull()?.takeIf { it > 0 } ?: return@mapNotNull null
            if (!directory.isDirectory) return@mapNotNull null
            val detail = readMetadata(id) ?: return@mapNotNull null
            val local = localDetail(detail)
            OfflineGallery(local, local.pages.count { it.path.startsWith("file:") })
        }.sortedByDescending { it.detail.id }
    }

    @Synchronized
    fun delete(galleryId: Long) {
        if (!directory(galleryId).deleteRecursively()) throw IOException("Cannot delete offline gallery")
        refresh()
    }

    @Synchronized
    fun clear() {
        if (!rootDir.deleteRecursively()) throw IOException("Cannot clear offline galleries")
        refresh()
    }

    @Synchronized
    fun size(): Long = if (rootDir.exists()) {
        rootDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    } else 0L

    private fun readMetadata(galleryId: Long): MangaDetail? {
        val file = File(directory(galleryId), "metadata.json")
        return try {
            if (!file.isFile) return null
            json.decodeFromString(MangaDetail.serializer(), file.readText()).takeIf { detail ->
                detail.id == galleryId && detail.numPages > 0 && detail.numPages == detail.pages.size &&
                    detail.pages.all { it.number in 1..detail.numPages && !it.path.startsWith("file:", ignoreCase = true) } &&
                    detail.pages.map { it.number }.distinct().size == detail.pages.size
            }
        } catch (_: IOException) {
            null
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun localDetail(detail: MangaDetail): MangaDetail {
        val pages = detail.pages.map { page ->
            val file = pageFile(detail.id, page.number, page.path)
            if (file.isFile && file.length() > 0) page.copy(path = file.toURI().toString()) else page
        }
        return detail.copy(isFavorited = null, pages = pages)
    }

    companion object {
        private val imageExtensions = setOf("jpg", "jpeg", "png", "webp", "gif", "avif")
        fun pageFile(directory: File, number: Int, path: String): File {
            require(number > 0)
            val extension = path.substringBefore('?').substringBefore('#')
                .substringAfterLast('/').substringAfterLast('.', "").lowercase(Locale.ROOT)
                .takeIf { it in imageExtensions } ?: "bin"
            return File(directory, "$number.$extension")
        }
    }
}

data class OfflineGallery(val detail: MangaDetail, val cachedPages: Int) {
    val totalPages: Int get() = detail.pages.size
    val isComplete: Boolean get() = cachedPages == totalPages
    val coverPath: String get() = detail.pages.firstOrNull { it.path.startsWith("file:") }?.path
        ?: detail.cover.path
}
