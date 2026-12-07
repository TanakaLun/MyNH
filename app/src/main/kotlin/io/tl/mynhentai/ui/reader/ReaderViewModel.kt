package io.tl.mynhentai.ui.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.tl.mynhentai.data.local.HistoryEntity
import io.tl.mynhentai.data.local.ReadProgressEntity
import io.tl.mynhentai.data.model.MangaPage
import io.tl.mynhentai.data.repository.MangaRepository
import io.tl.mynhentai.data.tracker.UsageTracker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ReaderUiState {
    data object Loading : ReaderUiState
    data class Success(
        val title: String,
        val pages: List<MangaPage>,
        val initialPage: Int = 1
    ) : ReaderUiState
    data class Error(val error: Throwable) : ReaderUiState
}

class ReaderViewModel(
    private val repository: MangaRepository,
    private val cdnRepository: io.tl.mynhentai.data.api.CdnRepository,
    private val usageTracker: UsageTracker,
) : ViewModel() {

    private val _uiState = MutableStateFlow<ReaderUiState>(ReaderUiState.Loading)
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    private val _showControls = MutableStateFlow(true)
    val showControls: StateFlow<Boolean> = _showControls.asStateFlow()

    private var saveJob: Job? = null
    private var currentGalleryId: Long? = null

    fun load(id: Long) {
        currentGalleryId = id
        viewModelScope.launch {
            _uiState.value = ReaderUiState.Loading
            try {
                repository.ensureCdnLoaded()
                val detail = repository.getDetail(id)
                val savedProgress = repository.getReadProgress(id)
                _uiState.value = ReaderUiState.Success(
                    title = detail.title.pretty ?: detail.title.english ?: "",
                    pages = detail.pages.sortedBy { it.number },
                    initialPage = savedProgress?.pageNumber?.coerceIn(1, detail.pages.size) ?: 1
                )
                usageTracker.startReading(detail)
                repository.addHistory(
                    HistoryEntity(
                        id = detail.id,
                        title = detail.title.pretty ?: detail.title.english ?: "",
                        thumbnail = detail.cover.path,
                        thumbnailWidth = detail.cover.width,
                        thumbnailHeight = detail.cover.height,
                        numPages = detail.numPages
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = ReaderUiState.Error(e)
            }
        }
    }

    fun toggleControls() {
        _showControls.value = !_showControls.value
    }

    fun resolveImageUrl(path: String): String = cdnRepository.resolveImageUrl(path)

    fun saveProgress(galleryId: Long, pageNumber: Int) {
        usageTracker.updateReadingPage(pageNumber)
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(500)
            repository.saveReadProgress(ReadProgressEntity(galleryId = galleryId, pageNumber = pageNumber))
        }
    }

    fun stopReadingTracking() {
        usageTracker.stopReading(currentGalleryId)
    }
}
