package io.tl.mynhentai.ui.components

import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.IBinder
import android.os.PowerManager
import android.provider.MediaStore
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import io.tl.mynhentai.R
import io.tl.mynhentai.data.local.AtomicPageTransfer
import io.tl.mynhentai.data.local.DownloadCompleted
import io.tl.mynhentai.data.local.DownloadError
import io.tl.mynhentai.data.local.DownloadKind
import io.tl.mynhentai.data.local.DownloadStateHolder
import io.tl.mynhentai.data.local.DownloadStatus
import io.tl.mynhentai.data.local.DownloadTask
import io.tl.mynhentai.data.local.DownloadTaskStore
import io.tl.mynhentai.data.local.OfflineStore
import io.tl.mynhentai.data.local.SettingsHelper
import io.tl.mynhentai.data.repository.AccountRepository
import java.io.File
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.withPermit
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.koin.android.ext.android.get
import org.koin.core.context.GlobalContext

/** Journals own task state; this service only owns the currently executing jobs. */
class DownloadService : Service() {
    private val lock = Any()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = mutableMapOf<String, Job>()
    private lateinit var client: OkHttpClient
    private lateinit var store: DownloadTaskStore
    private lateinit var offline: OfflineStore
    private lateinit var account: AccountRepository
    private lateinit var holder: DownloadStateHolder
    private lateinit var settings: SettingsHelper
    private lateinit var wakeLock: PowerManager.WakeLock
    private lateinit var semaphore: Semaphore
    private var latestStartId = 0
    private var foreground = false
    @Volatile private var destroyed = false
    private var lastNotificationAt = 0L

    override fun onCreate() {
        super.onCreate()
        client = get()
        store = get()
        offline = get()
        account = get()
        holder = get()
        settings = get()
        semaphore = Semaphore(getSharedPreferences(SettingsHelper.PREFS_NAME, MODE_PRIVATE)
            .getInt(SettingsHelper.KEY_CONCURRENCY, SettingsHelper.DEFAULT_MAX_CONCURRENCY).coerceIn(1, 30))
        wakeLock = (getSystemService(POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "$packageName:download")
            .apply { setReferenceCounted(false) }
        liveService = this
        startRequested = false
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        synchronized(lock) {
            latestStartId = startId
            liveService = this
            startRequested = false
            // Even an empty recovery intent must satisfy the foreground-service deadline.
            if (!foreground) {
                startForeground(NotificationHelper.DOWNLOAD_NOTIFICATION_ID, statusNotification())
                foreground = true
            }
        }
        scope.launch {
            commandGate.withLock {
                synchronized(lock) {
                    val requestedId = intent?.getStringExtra(EXTRA_TASK_ID)
                    store.resumable().forEach { task -> startTask(task, restored = task.id != requestedId) }
                    stopIfIdle()
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        synchronized(lock) {
            destroyed = true
            if (jobs.isEmpty() && liveService === this) liveService = null
            scope.cancel()
            if (wakeLock.isHeld) wakeLock.release()
        }
        super.onDestroy()
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        synchronized(lock) {
            jobs.keys.toList().forEach { id ->
                store.update(id) { if (it.resumable) it.copy(status = DownloadStatus.FAILED,
                    error = getString(R.string.download_timeout)) else it }
            }
            destroyed = true
            scope.cancel()
            if (wakeLock.isHeld) wakeLock.release()
            if (foreground) stopForeground(STOP_FOREGROUND_REMOVE)
            foreground = false
            stopSelf()
        }
    }

    private fun startTask(task: DownloadTask, restored: Boolean) {
        if (destroyed || jobs.containsKey(task.id)) return
        val current = store.update(task.id) { if (it.resumable) it.copy(status = DownloadStatus.RUNNING,
            restored = restored || it.restored) else it }
        if (current?.resumable != true) return
        if (!wakeLock.isHeld) wakeLock.acquire(6 * 60 * 60 * 1000L)
        val job = scope.launch(start = CoroutineStart.LAZY) {
            try {
                runTask(store.get(task.id) ?: return@launch)
            } finally {
                synchronized(lock) {
                    jobs.remove(task.id)
                    if (destroyed && jobs.isEmpty() && liveService === this@DownloadService) liveService = null
                    if (!destroyed) scope.launch {
                        commandGate.withLock {
                            synchronized(lock) {
                                store.resumable().filter { it.status == DownloadStatus.QUEUED }
                                    .forEach { startTask(it, restored = false) }
                                if (jobs.isEmpty()) stopIfIdle() else refreshNotification(force = true)
                            }
                        }
                    }
                }
            }
        }
        jobs[task.id] = job
        job.start()
    }

    private suspend fun runTask(task: DownloadTask) {
        try {
            if (!alreadyPublished(task)) {
                when (task.kind) {
                    DownloadKind.CACHE -> {
                        if (offline.getDetail(task.galleryId) == null) throw IOException(getString(R.string.download_cache_missing))
                        fetchPages(task)
                        offline.refresh()
                    }
                    DownloadKind.DOWNLOAD -> {
                        fetchPages(task)
                        export(task) { uri ->
                            val output = contentResolver.openOutputStream(uri, "w") ?: throw IOException(getString(R.string.error_empty_response))
                            output.use { stream ->
                                ZipOutputStream(stream).use { zip ->
                                    task.pages.sortedBy { it.number }.forEach { page ->
                                        currentCoroutineContext().ensureActive()
                                        val file = OfflineStore.pageFile(File(task.directory), page.number, page.url)
                                        zip.putNextEntry(ZipEntry(file.name))
                                        file.inputStream().use { it.copyTo(zip) }
                                        zip.closeEntry()
                                    }
                                }
                            }
                        }
                    }
                    DownloadKind.ARCHIVE -> {
                        val archive = File(task.directory, "archive.${task.archiveFormat}")
                        if (!AtomicPageTransfer.isComplete(archive)) {
                            val url = account.downloadUrl(task.galleryId, task.archiveFormat).getOrThrow()
                            transfer(url, archive) { done, total ->
                                refreshNotification(text = getString(R.string.notification_archive_progress,
                                    NotificationHelper.formatBytes(done), NotificationHelper.formatBytes(total.coerceAtLeast(done))))
                            }
                        }
                        export(task) { uri ->
                            val output = contentResolver.openOutputStream(uri, "w") ?: throw IOException(getString(R.string.error_empty_response))
                            output.use { stream -> archive.inputStream().use { input ->
                                val buffer = ByteArray(64 * 1024)
                                while (true) {
                                    currentCoroutineContext().ensureActive()
                                    val count = input.read(buffer)
                                    if (count == -1) break
                                    stream.write(buffer, 0, count)
                                }
                            } }
                        }
                    }
                }
            }
            currentCoroutineContext().ensureActive()
            val result = store.update(task.id) { if (it.resumable) it.copy(status = DownloadStatus.COMPLETED, error = null) else it }
            if (result?.status == DownloadStatus.COMPLETED) reportResult(task, null)
        } catch (cancelled: CancellationException) {
            // Process/service interruption preserves RUNNING for a later foreground restore.
            throw cancelled
        } catch (error: Exception) {
            val message = error.message?.takeIf { it.isNotBlank() } ?: getString(R.string.error_network)
            val result = store.update(task.id) { if (it.resumable) it.copy(status = DownloadStatus.FAILED, error = message) else it }
            if (result?.status == DownloadStatus.FAILED) reportResult(task, message)
        } finally {
            if (task.kind == DownloadKind.CACHE) offline.refresh()
            store.refresh()
        }
    }

    private suspend fun fetchPages(task: DownloadTask) = coroutineScope {
        if (task.pages.isEmpty()) throw IOException(getString(R.string.error_empty_response))
        val directory = if (task.kind == DownloadKind.CACHE) offline.directory(task.galleryId) else File(task.directory)
        val done = AtomicInteger(task.pages.count { AtomicPageTransfer.isComplete(OfflineStore.pageFile(directory, it.number, it.url)) })
        val failures = task.pages.map { page -> async {
            val file = if (task.kind == DownloadKind.CACHE) offline.pageFile(task.galleryId, page.number, page.url)
                else OfflineStore.pageFile(directory, page.number, page.url)
            if (AtomicPageTransfer.isComplete(file)) return@async null
            try {
                semaphore.withPermit { transfer(page.url, file) }
                val count = done.incrementAndGet()
                store.refresh()
                refreshNotification(text = getString(R.string.notification_pages_progress, count, task.pages.size))
                null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) { error }
        } }.awaitAll().filterNotNull()
        if (failures.isNotEmpty()) throw IOException(getString(R.string.error_failed_pages,
            failures.first().message ?: getString(R.string.error_network), failures.size))
    }

    private suspend fun transfer(url: String, file: File, progress: (Long, Long) -> Unit = { _, _ -> }) {
        if (url.startsWith("file:")) {
            val source = File(java.net.URI(url))
            val context = currentCoroutineContext()
            val total = source.length()
            AtomicPageTransfer.copy(source, file) { done ->
                context.ensureActive()
                progress(done, total)
            }
            return
        }
        val call = client.newCall(Request.Builder().url(url).build())
        val finished = CompletableDeferred<Unit>()
        try {
            suspendCancellableCoroutine<Unit> { continuation ->
                continuation.invokeOnCancellation { call.cancel() }
                call.enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        try { continuation.resumeWith(Result.failure(e)) } finally { finished.complete(Unit) }
                    }
                    override fun onResponse(call: Call, response: Response) {
                        try {
                            val result = runCatching {
                                response.use {
                                    if (!response.isSuccessful) throw IOException(if (response.code == 429) getString(R.string.error_http_429)
                                        else getString(R.string.error_http_status, response.code))
                                    val body = response.body ?: throw IOException(getString(R.string.error_empty_response))
                                    body.byteStream().use { input -> AtomicPageTransfer.write(input, file, body.contentLength()) { bytes ->
                                        if (!continuation.isActive) throw CancellationException()
                                        progress(bytes, body.contentLength())
                                    } }
                                }
                            }
                            continuation.resumeWith(result)
                        } finally { finished.complete(Unit) }
                    }
                })
            }
        } finally {
            // Cancellation resumes the continuation before OkHttp has closed/deleted its .part.
            withContext(NonCancellable) { finished.await() }
        }
    }

    private fun pending(uri: Uri): Boolean? = contentResolver.query(uri, arrayOf(MediaStore.Downloads.IS_PENDING), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getInt(0) != 0 else null
    }

    private fun alreadyPublished(task: DownloadTask): Boolean {
        val uri = task.targetUri?.let(Uri::parse) ?: return false
        if (pending(uri) == false) return true
        contentResolver.delete(uri, null, null)
        store.update(task.id) { it.copy(targetUri = null) }
        return false
    }

    private suspend fun export(task: DownloadTask, write: suspend (Uri) -> Unit) {
        val previous = store.get(task.id)?.targetUri?.let(Uri::parse)
        if (previous != null) {
            if (pending(previous) == false) return
            contentResolver.delete(previous, null, null)
            store.update(task.id) { it.copy(targetUri = null) }
        }
        currentCoroutineContext().ensureActive()
        val format = if (task.kind == DownloadKind.ARCHIVE) task.archiveFormat else "zip"
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, "${task.title.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "gallery" }}.$format")
            put(MediaStore.Downloads.MIME_TYPE, "application/zip")
            put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/MyNHentai")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException(getString(R.string.error_empty_response))
        try {
            store.update(task.id) { it.copy(targetUri = uri.toString()) }
            currentCoroutineContext().ensureActive()
            write(uri)
            currentCoroutineContext().ensureActive()
            if (contentResolver.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null) != 1)
                throw IOException(getString(R.string.error_empty_response))
        } catch (error: Exception) {
            // Keep the URI in the journal until retry has checked whether publish committed.
            if (pending(uri) == true) contentResolver.delete(uri, null, null)
            throw error
        }
    }

    private fun cancelTask(id: String) = synchronized(lock) {
        store.cancel(id)
        jobs[id]?.cancel()
    }

    private fun stopIfIdle() {
        if (jobs.isNotEmpty() || destroyed) return
        if (wakeLock.isHeld) wakeLock.release()
        // startId guards against an already delivered newer service request.
        if (stopSelfResult(latestStartId)) {
            if (foreground) stopForeground(STOP_FOREGROUND_REMOVE)
            foreground = false
            if (liveService === this) liveService = null
        }
    }

    private fun reportResult(task: DownloadTask, message: String?) {
        val visible = ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        val notificationId = NotificationHelper.taskNotificationId(task.id.hashCode() and 0x0fffffff)
        if (message != null) {
            holder.reportError(DownloadError(task.id, task.kind, task.galleryId, task.title, task.targetDir,
                task.pages.map { it.number to it.url }, message))
            if (!visible) NotificationManagerCompat.from(this).notify(notificationId,
                NotificationHelper.buildFailedNotification(this, task.kind, task.title, message, task.galleryId))
        } else if (visible) holder.reportCompletion(DownloadCompleted(task.kind, task.title))
        else NotificationManagerCompat.from(this).notify(notificationId,
            NotificationHelper.buildCompletionNotification(this, task.kind, task.title, null, task.galleryId))
    }

    private fun statusNotification(text: String? = null) = NotificationHelper.buildDownloadNotification(
        context = this,
        title = getString(R.string.notification_downloading_title),
        text = text ?: getString(R.string.notification_downloads_active, jobs.size),
        percent = null,
        showProgress = settings.downloadNotificationMode != SettingsHelper.DOWNLOAD_NOTIFY_DISABLED,
        promoted = settings.downloadNotificationMode == SettingsHelper.DOWNLOAD_NOTIFY_LIVE,
        shortText = null,
        galleryId = jobs.keys.firstOrNull()?.let { store.get(it)?.galleryId },
    )

    private fun refreshNotification(force: Boolean = false, text: String? = null) = synchronized(lock) {
        if (!foreground || destroyed) return@synchronized
        val now = System.currentTimeMillis()
        if (!force && now - lastNotificationAt < 500L) return@synchronized
        lastNotificationAt = now
        NotificationManagerCompat.from(this).notify(NotificationHelper.DOWNLOAD_NOTIFICATION_ID, statusNotification(text))
    }

    companion object {
        private const val EXTRA_TASK_ID = "task_id"
        private val commandGate = Mutex()
        private val commands = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        @Volatile private var liveService: DownloadService? = null
        @Volatile private var startRequested = false

        private suspend fun launch(context: Context, id: String? = null) {
            val previous = liveService
            if (previous?.destroyed == true) {
                val active = synchronized(previous.lock) { previous.jobs.values.toList() }
                active.forEach { it.join() }
            }
            if (startRequested) return
            startRequested = true
            try {
                context.startForegroundService(Intent(context, DownloadService::class.java).apply {
                    if (id != null) putExtra(EXTRA_TASK_ID, id)
                })
            } catch (error: Exception) {
                startRequested = false
                throw error
            }
        }

        fun restore(context: Context) {
            val app = context.applicationContext
            commands.launch { commandGate.withLock {
                val store = GlobalContext.get().get<DownloadTaskStore>()
                if (store.resumable().isNotEmpty() && (liveService == null || liveService?.destroyed == true) && !startRequested) launch(app)
            } }
        }

        fun retry(context: Context, taskId: String) {
            val app = context.applicationContext
            commands.launch { commandGate.withLock {
                liveService?.let { service -> synchronized(service.lock) { service.jobs[taskId] } }?.join()
                if (GlobalContext.get().get<DownloadTaskStore>().retry(taskId)) launch(app, taskId)
            } }
        }

        fun cancel(context: Context, taskId: String) {
            val app = context.applicationContext
            commands.launch { commandGate.withLock {
                val service = liveService
                if (service != null) service.cancelTask(taskId) else GlobalContext.get().get<DownloadTaskStore>().cancel(taskId)
            } }
        }

        suspend fun cancelCaches(context: Context, galleryId: Long? = null) = withContext(Dispatchers.IO) {
            commandGate.withLock {
                val store = GlobalContext.get().get<DownloadTaskStore>()
                store.refresh()
                val ids = store.tasks.value.filter { it.kind == DownloadKind.CACHE &&
                    (galleryId == null || it.galleryId == galleryId) }.map { it.id }
                ids.forEach { id -> store.update(id) { it.copy(status = DownloadStatus.CANCELLED, error = null) } }
                val service = liveService
                val active = service?.let { synchronized(it.lock) { ids.mapNotNull(it.jobs::get) } }.orEmpty()
                active.forEach { it.cancel() }
                active.forEach { it.join() }
            }
        }

        fun remove(context: Context, taskId: String) {
            val app = context.applicationContext
            commands.launch { commandGate.withLock {
                val store = GlobalContext.get().get<DownloadTaskStore>()
                val task = store.get(taskId) ?: return@withLock
                if (task.resumable) return@withLock
                liveService?.let { service -> synchronized(service.lock) { service.jobs[taskId] } }?.join()
                task.targetUri?.let { value ->
                    val uri = Uri.parse(value)
                    app.contentResolver.query(uri, arrayOf(MediaStore.Downloads.IS_PENDING), null, null, null)?.use {
                        if (it.moveToFirst() && it.getInt(0) != 0) app.contentResolver.delete(uri, null, null)
                    }
                }
                store.remove(taskId)
                GlobalContext.get().get<DownloadStateHolder>().dismissError(taskId)
            } }
        }

        fun startDownload(context: Context, pages: List<Pair<Int, String>>, galleryId: Long, title: String, targetDir: String,
                          thumbnail: String = "", thumbnailWidth: Int = 1, thumbnailHeight: Int = 1) {
            val app = context.applicationContext
            commands.launch { commandGate.withLock {
                val task = GlobalContext.get().get<DownloadTaskStore>().enqueue(DownloadKind.DOWNLOAD, galleryId, title, pages, targetDir = targetDir,
                    thumbnail = thumbnail, thumbnailWidth = thumbnailWidth, thumbnailHeight = thumbnailHeight)
                if (task.resumable) launch(app, task.id)
            } }
        }

        fun startCache(context: Context, pages: List<Pair<Int, String>>, galleryId: Long, title: String,
                       thumbnail: String = "", thumbnailWidth: Int = 1, thumbnailHeight: Int = 1) {
            val app = context.applicationContext
            commands.launch { commandGate.withLock {
                val task = GlobalContext.get().get<DownloadTaskStore>().enqueue(DownloadKind.CACHE, galleryId, title, pages,
                    directory = GlobalContext.get().get<OfflineStore>().directory(galleryId).absolutePath,
                    thumbnail = thumbnail, thumbnailWidth = thumbnailWidth, thumbnailHeight = thumbnailHeight)
                if (task.resumable) launch(app, task.id)
            } }
        }

        @Suppress("UNUSED_PARAMETER")
        fun startArchive(context: Context, url: String, galleryId: Long, title: String, targetDir: String, format: String,
                         thumbnail: String = "", thumbnailWidth: Int = 1, thumbnailHeight: Int = 1) {
            val app = context.applicationContext
            commands.launch { commandGate.withLock {
                val task = GlobalContext.get().get<DownloadTaskStore>().enqueue(DownloadKind.ARCHIVE, galleryId, title, emptyList(),
                    targetDir = targetDir, archiveFormat = format.takeIf { it == "zip" } ?: "cbz",
                    thumbnail = thumbnail, thumbnailWidth = thumbnailWidth, thumbnailHeight = thumbnailHeight)
                if (task.resumable) launch(app, task.id)
            } }
        }
    }
}
