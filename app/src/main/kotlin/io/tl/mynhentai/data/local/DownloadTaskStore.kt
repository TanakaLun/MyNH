package io.tl.mynhentai.data.local

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
enum class DownloadStatus { QUEUED, RUNNING, FAILED, COMPLETED, CANCELLED }

@Serializable
data class DownloadPage(val number: Int, val url: String)

@Serializable
data class DownloadTask(
    val id: String,
    val kind: DownloadKind,
    val galleryId: Long,
    val title: String,
    val pages: List<DownloadPage>,
    val directory: String,
    val targetDir: String? = null,
    val archiveFormat: String = "cbz",
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val targetUri: String? = null,
    val error: String? = null,
    val restored: Boolean = false,
    val completedPages: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
    /** Resolved cover URL retained so queue entries can render a cover after navigation. */
    val thumbnail: String = "",
    val thumbnailWidth: Int = 1,
    val thumbnailHeight: Int = 1,
) {
    val resumable: Boolean get() = status == DownloadStatus.QUEUED || status == DownloadStatus.RUNNING
}

/** Small independent journals; successful pages are committed separately from task state. */
class DownloadTaskStore(val rootDir: File) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val lock = Any()
    private val records = linkedMapOf<String, DownloadTask>()
    private val mutableTasks = MutableStateFlow<List<DownloadTask>>(emptyList())
    val tasks: StateFlow<List<DownloadTask>> = mutableTasks.asStateFlow()

    private var loaded = false

    init {
        CoroutineScope(Dispatchers.IO).launch { synchronized(lock) { load(); publish() } }
    }

    private fun load() {
        if (loaded) return
        rootDir.mkdirs()
        rootDir.listFiles()?.filter { it.extension == "json" }?.forEach { file ->
            val task = runCatching { json.decodeFromString<DownloadTask>(file.readText()) }.getOrNull()
            if (task != null) records[task.id] = task
        }
        loaded = true
    }

    fun enqueue(
        kind: DownloadKind,
        galleryId: Long,
        title: String,
        pages: List<Pair<Int, String>>,
        directory: String? = null,
        targetDir: String? = null,
        archiveFormat: String = "cbz",
        thumbnail: String = "",
        thumbnailWidth: Int = 1,
        thumbnailHeight: Int = 1,
    ): DownloadTask = synchronized(lock) {
        load()
        val id = "${kind.name.lowercase()}_$galleryId"
        val existing = records[id]
        if (existing?.resumable == true) return@synchronized existing
        if (existing != null && existing.status != DownloadStatus.COMPLETED) {
            return@synchronized existing.copy(status = DownloadStatus.QUEUED, error = null, restored = false,
                title = title, pages = pages.map { DownloadPage(it.first, it.second) },
                thumbnail = thumbnail, thumbnailWidth = thumbnailWidth, thumbnailHeight = thumbnailHeight
            ).also(::save)
        }
        val task = DownloadTask(
            id, kind, galleryId, title, pages.map { DownloadPage(it.first, it.second) },
            directory ?: File(rootDir.parentFile, "download_staging/$id").absolutePath, targetDir, archiveFormat,
            thumbnail = thumbnail, thumbnailWidth = thumbnailWidth, thumbnailHeight = thumbnailHeight,
        )
        save(task)
        task
    }

    fun get(id: String): DownloadTask? = synchronized(lock) { load(); records[id] }

    fun resumable(): List<DownloadTask> = synchronized(lock) { load(); records.values.filter { it.resumable } }

    fun update(id: String, change: (DownloadTask) -> DownloadTask): DownloadTask? = synchronized(lock) {
        load()
        val current = records[id] ?: return@synchronized null
        val next = change(current).copy(updatedAt = System.currentTimeMillis())
        save(next)
        next
    }

    fun retry(id: String): Boolean = synchronized(lock) {
        load()
        val task = records[id] ?: return@synchronized false
        if (task.status != DownloadStatus.FAILED && task.status != DownloadStatus.CANCELLED) return@synchronized false
        save(task.copy(status = DownloadStatus.QUEUED, error = null, restored = false))
        true
    }

    fun cancel(id: String) = update(id) {
        if (it.resumable) it.copy(status = DownloadStatus.CANCELLED, error = null) else it
    }

    fun remove(id: String): Boolean = synchronized(lock) {
        load()
        val task = records[id] ?: return@synchronized false
        if (task.resumable) return@synchronized false
        val file = journal(id)
        if (file.exists() && !file.delete()) throw IOException("Cannot remove download task")
        records.remove(id)
        if (task.kind != DownloadKind.CACHE) File(task.directory).deleteRecursively()
        publish()
        true
    }

    fun refresh() = synchronized(lock) { load(); publish() }

    private fun save(task: DownloadTask) {
        rootDir.mkdirs()
        val destination = journal(task.id)
        val part = File(rootDir, "${task.id}.json.part")
        FileOutputStream(part).use { output ->
            output.write(json.encodeToString(DownloadTask.serializer(), task).toByteArray(Charsets.UTF_8))
            output.fd.sync()
        }
        if (!part.renameTo(destination)) throw IOException("Cannot commit download task")
        records[task.id] = task
        publish()
    }

    private fun journal(id: String) = File(rootDir, "$id.json")

    private fun publish() {
        mutableTasks.value = records.values.map { task ->
            task.copy(completedPages = task.pages.count { page ->
                AtomicPageTransfer.isComplete(OfflineStore.pageFile(File(task.directory), page.number, page.url))
            })
        }.sortedByDescending { it.updatedAt }
    }
}
