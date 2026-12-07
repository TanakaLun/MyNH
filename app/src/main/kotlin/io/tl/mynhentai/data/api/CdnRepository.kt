package io.tl.mynhentai.data.api

import io.tl.mynhentai.data.local.SettingsHelper
import io.tl.mynhentai.data.model.CdnResponse
import kotlinx.serialization.json.Json

/**
 * Resolves the relative media paths returned by the API into CDN URLs.
 *
 * The nhentai CDN rules require using the server list from `GET /api/v2/cdn`: subdomains must
 * not be hardcoded because the list changes. The last successful list is cached in settings so
 * a cold start can keep working, and [ensureLoaded] refreshes it when nothing is cached yet.
 */
class CdnRepository(
    private val mangaService: MangaService,
    private val settings: SettingsHelper,
) {

    private val json = Json { ignoreUnknownKeys = true }

    private var thumbServers: List<String> = emptyList()
    private var imageServers: List<String> = emptyList()

    init {
        restoreFromCache()
    }

    suspend fun refresh() {
        val response = mangaService.getCdnServers()
        val thumbs = response.thumbServers.filter { it.isNotBlank() }
        val images = response.imageServers.filter { it.isNotBlank() }
        if (thumbs.isEmpty() || images.isEmpty()) return
        thumbServers = thumbs
        imageServers = images
        settings.cdnConfigJson = json.encodeToString(CdnResponse.serializer(), response)
    }

    /** Loads the CDN config only if this process has no server list yet. */
    suspend fun ensureLoaded() {
        if (thumbServers.isEmpty() || imageServers.isEmpty()) {
            runCatching { refresh() }
        }
    }

    fun resolveThumbnailUrl(path: String): String = resolve(thumbServers, path)

    fun resolveImageUrl(path: String): String = resolve(imageServers, path)

    private fun resolve(servers: List<String>, path: String): String {
        if (path.isBlank()) return ""
        if (isAbsoluteUrl(path)) return path
        if (servers.isEmpty()) return ""
        val server = servers[pickServer(path, servers.size)]
        return "${server.trimEnd('/')}/${path.trimStart('/')}"
    }

    private fun restoreFromCache() {
        val raw = settings.cdnConfigJson
        if (raw.isBlank()) return
        val cached = runCatching {
            json.decodeFromString(CdnResponse.serializer(), raw)
        }.getOrNull() ?: return
        thumbServers = cached.thumbServers.filter { it.isNotBlank() }
        imageServers = cached.imageServers.filter { it.isNotBlank() }
    }

    private fun isAbsoluteUrl(path: String): Boolean =
        path.startsWith("file:", ignoreCase = true) ||
            path.startsWith("https://", ignoreCase = true) ||
            path.startsWith("http://", ignoreCase = true)

    private fun pickServer(path: String, serverCount: Int): Int {
        val hash = path.hashCode() and Int.MAX_VALUE
        return hash % serverCount
    }
}
