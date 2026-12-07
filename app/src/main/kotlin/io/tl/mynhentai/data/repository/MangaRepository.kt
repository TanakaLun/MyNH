package io.tl.mynhentai.data.repository

import io.tl.mynhentai.data.api.CdnRepository
import io.tl.mynhentai.data.api.MangaService
import io.tl.mynhentai.data.local.BlacklistedTagEntity
import io.tl.mynhentai.data.local.FavoriteEntity
import io.tl.mynhentai.data.local.HistoryEntity
import io.tl.mynhentai.data.local.MangaDao
import io.tl.mynhentai.data.local.OfflineStore
import io.tl.mynhentai.data.model.MangaDetail
import io.tl.mynhentai.data.model.MangaSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MangaRepository(
    private val api: MangaService,
    private val cdnRepository: CdnRepository,
    private val dao: MangaDao,
    private val offlineStore: OfflineStore
) {
    suspend fun getPopular(page: Int = 1): List<MangaSummary> = api.getPopular(page)

    suspend fun getGalleries(page: Int = 1, sort: String = "date") =
        api.getGalleries(page, sort)

    suspend fun getDetail(id: Long): MangaDetail =
        withContext(Dispatchers.IO) { offlineStore.getDetail(id) } ?: api.getGalleryDetail(id)

    val offlineGalleries get() = offlineStore.galleries

    suspend fun deleteOfflineGallery(id: Long) = withContext(Dispatchers.IO) {
        offlineStore.delete(id)
    }

    suspend fun search(query: String, page: Int = 1, sort: String = "date") =
        api.search(query, page, sort)

    suspend fun getRandom(): MangaSummary = api.getRandom()

    suspend fun getRelated(id: Long): List<MangaSummary> = api.getRelated(id).result

    suspend fun refreshCdn() = cdnRepository.refresh()

    suspend fun ensureCdnLoaded() = cdnRepository.ensureLoaded()

    fun resolveThumbnailUrl(path: String): String = cdnRepository.resolveThumbnailUrl(path)

    fun resolveImageUrl(path: String): String = cdnRepository.resolveImageUrl(path)

    fun getAllFavorites(): Flow<List<FavoriteEntity>> = dao.getAllFavorites()

    fun isFavorite(id: Long): Flow<Boolean> = dao.isFavorite(id)

    suspend fun getFavorite(id: Long): FavoriteEntity? = dao.getFavorite(id)

    fun getAllBlacklistedTags(): Flow<List<BlacklistedTagEntity>> = dao.getAllBlacklistedTags()

    suspend fun isTagBlacklisted(tagId: Long): Boolean = dao.isTagBlacklisted(tagId)

    suspend fun getAllBlacklistedTagIds(): List<Long> = dao.getAllBlacklistedTagIds()

    suspend fun getReadProgress(galleryId: Long) = dao.getReadProgress(galleryId)
    suspend fun saveReadProgress(progress: io.tl.mynhentai.data.local.ReadProgressEntity) = dao.saveReadProgress(progress)
    suspend fun deleteReadProgress(galleryId: Long) = dao.deleteReadProgress(galleryId)

    fun getAllHistory(): Flow<List<HistoryEntity>> = dao.getAllHistory()

    suspend fun addHistory(history: HistoryEntity) = dao.insertHistory(history)

    suspend fun removeHistory(id: Long) = dao.deleteHistoryById(id)

    suspend fun removeHistoryByIds(ids: List<Long>) = dao.deleteHistoryByIds(ids)
}
