package com.ytfeedmanager.app.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ytfeedmanager.app.YouTubeFeedManagerApp
import com.ytfeedmanager.app.data.local.FeedItemEntity
import com.ytfeedmanager.app.data.local.LocalVideoEntity
import com.ytfeedmanager.app.data.repository.FeedRepository
import com.ytfeedmanager.app.data.storage.LocalVideoManager
import com.ytfeedmanager.app.util.YouTubeLinkParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class VideoTab {
    ALL,
    SHORTS_ONLY
}

enum class BottomNavSection {
    FEED,
    FILES
}

enum class SortOrder {
    NEWEST_FIRST,
    OLDEST_FIRST
}

data class MainUiState(
    val section: BottomNavSection = BottomNavSection.FEED,
    val selectedTab: VideoTab = VideoTab.ALL,
    val selectedCategory: String = "Todas",
    val importTargetIsShort: Boolean = false,
    val searchQuery: String = "",
    val sortOrder: SortOrder = SortOrder.NEWEST_FIRST,
    val feedItems: List<FeedItemEntity> = emptyList(),
    val localVideos: List<LocalVideoEntity> = emptyList(),
    val totalSavedCount: Int = 0,
    val selectedVideoIds: Set<Long> = emptySet(),
    val activePlayerUri: String? = null,
    val activePlayerTitle: String = "",
    val pendingAmbiguousItem: FeedItemEntity? = null,
    val showDeleteAllDialog: Boolean = false,
    val isRefreshing: Boolean = false,
    val statusMessage: String? = null
)

class FeedViewModel(
    application: Application,
    private val repository: FeedRepository
) : AndroidViewModel(application) {

    val categories = listOf("Todas", "General", "Música", "Aprendizaje", "Gaming", "Noticias")

    private val _section = MutableStateFlow(BottomNavSection.FEED)
    private val _selectedTab = MutableStateFlow(VideoTab.ALL)
    private val _selectedCategory = MutableStateFlow("Todas")
    private val _importTargetIsShort = MutableStateFlow(false)
    private val _searchQuery = MutableStateFlow("")
    private val _sortOrder = MutableStateFlow(SortOrder.NEWEST_FIRST)
    private val _selectedVideoIds = MutableStateFlow<Set<Long>>(emptySet())
    private val _activePlayerUri = MutableStateFlow<String?>(null)
    private val _activePlayerTitle = MutableStateFlow("")
    private val _pendingAmbiguousItem = MutableStateFlow<FeedItemEntity?>(null)
    private val _showDeleteAllDialog = MutableStateFlow(false)
    private val _isRefreshing = MutableStateFlow(false)
    private val _statusMessage = MutableStateFlow<String?>(null)

    private data class UiControls(
        val section: BottomNavSection,
        val tab: VideoTab,
        val category: String,
        val importIsShort: Boolean,
        val query: String,
        val sort: SortOrder,
        val selectedIds: Set<Long>,
        val playerUri: String?,
        val playerTitle: String,
        val ambiguous: FeedItemEntity?,
        val showDeleteAll: Boolean,
        val refreshing: Boolean,
        val message: String?
    )

    private val controlsFlow = combine(
        _section,
        _selectedTab,
        _selectedCategory,
        _importTargetIsShort,
        _searchQuery,
        _sortOrder
    ) { section, tab, category, importIsShort, query, sort ->
        arrayOf(section, tab, category, importIsShort, query, sort)
    }.combine(
        combine(
            _selectedVideoIds,
            _activePlayerUri,
            _activePlayerTitle,
            _pendingAmbiguousItem,
            _showDeleteAllDialog,
            _isRefreshing,
            _statusMessage
        ) { selectedIds, playerUri, playerTitle, ambiguous, showDeleteAll, refreshing, message ->
            arrayOf(selectedIds, playerUri, playerTitle, ambiguous, showDeleteAll, refreshing, message)
        }
    ) { left, right ->
        @Suppress("UNCHECKED_CAST")
        UiControls(
            section = left[0] as BottomNavSection,
            tab = left[1] as VideoTab,
            category = left[2] as String,
            importIsShort = left[3] as Boolean,
            query = left[4] as String,
            sort = left[5] as SortOrder,
            selectedIds = right[0] as Set<Long>,
            playerUri = right[1] as String?,
            playerTitle = right[2] as String,
            ambiguous = right[3] as FeedItemEntity?,
            showDeleteAll = right[4] as Boolean,
            refreshing = right[5] as Boolean,
            message = right[6] as String?
        )
    }

    val uiState: StateFlow<MainUiState> = combine(
        repository.allFeedItems,
        repository.allLocalVideos,
        controlsFlow
    ) { allFeed, allLocal, ctrl ->
        val effectiveCategory = if (ctrl.category == "Todas") "General" else ctrl.category

        val filteredFeed = allFeed.filter { item ->
            val matchesTab = when (ctrl.tab) {
                VideoTab.ALL -> true
                VideoTab.SHORTS_ONLY -> item.isShort
            }
            val matchesCat = ctrl.category == "Todas" || item.category == ctrl.category
            val matchesQuery = ctrl.query.isBlank() ||
                item.title.contains(ctrl.query, ignoreCase = true) ||
                item.url.contains(ctrl.query, ignoreCase = true) ||
                item.category.contains(ctrl.query, ignoreCase = true)
            matchesTab && matchesCat && matchesQuery
        }.let { list ->
            when (ctrl.sort) {
                SortOrder.NEWEST_FIRST -> list.sortedByDescending { it.addedAtMillis }
                SortOrder.OLDEST_FIRST -> list.sortedBy { it.addedAtMillis }
            }
        }

        val filteredLocal = allLocal.filter { vid ->
            val matchesTab = when (ctrl.tab) {
                VideoTab.ALL -> true
                VideoTab.SHORTS_ONLY -> vid.isShort
            }
            val matchesCat = ctrl.category == "Todas" || vid.category == ctrl.category
            val matchesQuery = ctrl.query.isBlank() ||
                vid.displayName.contains(ctrl.query, ignoreCase = true) ||
                vid.folderName.contains(ctrl.query, ignoreCase = true)
            matchesTab && matchesCat && matchesQuery
        }.let { list ->
            when (ctrl.sort) {
                SortOrder.NEWEST_FIRST -> list.sortedByDescending { it.addedAtMillis }
                SortOrder.OLDEST_FIRST -> list.sortedBy { it.addedAtMillis }
            }
        }

        MainUiState(
            section = ctrl.section,
            selectedTab = ctrl.tab,
            selectedCategory = ctrl.category,
            importTargetIsShort = ctrl.importIsShort || ctrl.tab == VideoTab.SHORTS_ONLY,
            searchQuery = ctrl.query,
            sortOrder = ctrl.sort,
            feedItems = filteredFeed,
            localVideos = filteredLocal,
            totalSavedCount = allFeed.size + allLocal.size,
            selectedVideoIds = ctrl.selectedIds,
            activePlayerUri = ctrl.playerUri,
            activePlayerTitle = ctrl.playerTitle,
            pendingAmbiguousItem = ctrl.ambiguous,
            showDeleteAllDialog = ctrl.showDeleteAll,
            isRefreshing = ctrl.refreshing,
            statusMessage = ctrl.message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    fun selectSection(section: BottomNavSection) {
        _section.value = section
    }

    fun selectTab(tab: VideoTab) {
        _selectedTab.value = tab
        if (tab == VideoTab.SHORTS_ONLY) {
            _importTargetIsShort.value = true
        }
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun setImportTargetIsShort(isShort: Boolean) {
        _importTargetIsShort.value = isShort
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleSortOrder() {
        _sortOrder.value = when (_sortOrder.value) {
            SortOrder.NEWEST_FIRST -> SortOrder.OLDEST_FIRST
            SortOrder.OLDEST_FIRST -> SortOrder.NEWEST_FIRST
        }
    }

    fun toggleVideoSelection(videoId: Long) {
        val current = _selectedVideoIds.value.toMutableSet()
        if (!current.add(videoId)) {
            current.remove(videoId)
        }
        _selectedVideoIds.value = current
    }

    fun clearSelection() {
        _selectedVideoIds.value = emptySet()
    }

    fun openPlayer(uriString: String, title: String) {
        _activePlayerUri.value = uriString
        _activePlayerTitle.value = title
    }

    fun closePlayer() {
        _activePlayerUri.value = null
        _activePlayerTitle.value = ""
    }

    fun openManualClassification(item: FeedItemEntity) {
        _pendingAmbiguousItem.value = item
    }

    fun dismissManualClassification() {
        _pendingAmbiguousItem.value = null
    }

    fun saveManualClassification(item: FeedItemEntity, isShort: Boolean, category: String) {
        viewModelScope.launch {
            repository.updateFeedItemClassification(item, isShort = isShort, category = category)
            _pendingAmbiguousItem.value = null
            _statusMessage.value = if (isShort) "Clasificado como Short" else "Clasificado como Video normal"
        }
    }

    fun handleSharedText(sharedText: String?) {
        val extracted = YouTubeLinkParser.extractUrlFromSharedText(sharedText) ?: return
        viewModelScope.launch {
            _isRefreshing.value = true
            val cat = if (_selectedCategory.value == "Todas") "General" else _selectedCategory.value
            val saved = repository.addSharedLink(extracted, category = cat)
            _isRefreshing.value = false
            _section.value = BottomNavSection.FEED
            if (saved.isShortAmbiguous) {
                _pendingAmbiguousItem.value = saved
                _statusMessage.value = "Enlace guardado. Confirma si es Short o Video."
            } else {
                _statusMessage.value = "Enlace agregado a la colección."
            }
        }
    }

    fun importLocalVideos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isRefreshing.value = true
            val isShort = _importTargetIsShort.value || _selectedTab.value == VideoTab.SHORTS_ONLY
            val cat = if (_selectedCategory.value == "Todas") "General" else _selectedCategory.value
            val count = repository.importLocalVideos(uris, isShort = isShort, category = cat)
            _isRefreshing.value = false
            _statusMessage.value = "Se importaron $count archivo(s) a Movies/YouTube Feed/."
        }
    }

    fun deleteSelectedLocalVideos() {
        val ids = _selectedVideoIds.value
        if (ids.isEmpty()) return
        val targets = uiState.value.localVideos.filter { it.id in ids }
        viewModelScope.launch {
            repository.deleteSelectedLocalVideos(targets)
            _selectedVideoIds.value = emptySet()
            _statusMessage.value = "Se eliminaron ${targets.size} archivo(s) seleccionado(s)."
        }
    }

    fun deleteFolderVideos(folderName: String) {
        viewModelScope.launch {
            repository.deleteLocalVideosByFolder(folderName)
            _selectedVideoIds.value = emptySet()
            _statusMessage.value = "Carpeta Movies/YouTube Feed/$folderName/ vaciada."
        }
    }

    fun requestDeleteAllConfirmation() {
        _showDeleteAllDialog.value = true
    }

    fun dismissDeleteAllDialog() {
        _showDeleteAllDialog.value = false
    }

    fun confirmDeleteAllManagedFiles() {
        viewModelScope.launch {
            _showDeleteAllDialog.value = false
            _isRefreshing.value = true
            repository.deleteAllManagedData()
            _selectedVideoIds.value = emptySet()
            _isRefreshing.value = false
            _statusMessage.value = "Se borraron los archivos y registros administrados por la aplicación."
        }
    }

    fun refreshMetadata() {
        viewModelScope.launch {
            _isRefreshing.value = true
            val updated = repository.refreshAllLinkMetadata()
            _isRefreshing.value = false
            _statusMessage.value = "Metadatos actualizados en $updated enlace(s)."
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    class Factory(private val app: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val database = (app as YouTubeFeedManagerApp).database
            val repo = FeedRepository(
                dao = database.feedDao(),
                localVideoManager = LocalVideoManager(app)
            )
            return FeedViewModel(app, repo) as T
        }
    }
}
