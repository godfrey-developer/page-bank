package com.pagebank.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pagebank.app.data.model.BookmarkEntity
import com.pagebank.app.data.model.CollectionSummary
import com.pagebank.app.data.model.DefaultCollections
import com.pagebank.app.data.model.LinkPlatform
import com.pagebank.app.data.repository.BookmarkRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class BankTab(val label: String) {
    BANK("Bank"),
    COLLECTIONS("Collections"),
    FAVORITES("Favorites")
}

enum class LayoutMode {
    LIST,
    GRID
}

data class PendingIncomingLink(
    val url: String,
    val suggestedTitle: String = "",
    val suggestedNote: String = "",
    val suggestedCollection: String = DefaultCollections.WATCH_LATER
)

data class PageBankUiState(
    val allBookmarks: List<BookmarkEntity> = emptyList(),
    val visibleBookmarks: List<BookmarkEntity> = emptyList(),
    val collections: List<CollectionSummary> = emptyList(),
    val availableCollectionNames: List<String> = DefaultCollections.presets,
    val platformCounts: Map<LinkPlatform, Int> = emptyMap(),
    val selectedTab: BankTab = BankTab.BANK,
    val selectedPlatform: LinkPlatform? = null,
    val selectedCollection: String? = null,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val layoutMode: LayoutMode = LayoutMode.LIST,
    val refreshingIds: Set<Long> = emptySet(),
    val pendingIncomingLink: PendingIncomingLink? = null,
    val isLoaded: Boolean = false
)

sealed interface UiEvent {
    data class Message(val text: String) : UiEvent
    data class Deleted(val bookmark: BookmarkEntity) : UiEvent
    data class ExportReady(val json: String) : UiEvent
}

class MainViewModel(
    private val repository: BookmarkRepository
) : ViewModel() {

    private val selectedTab = MutableStateFlow(BankTab.BANK)
    private val selectedPlatform = MutableStateFlow<LinkPlatform?>(null)
    private val selectedCollection = MutableStateFlow<String?>(null)
    private val searchQuery = MutableStateFlow("")
    private val isSearchActive = MutableStateFlow(false)
    private val layoutMode = MutableStateFlow(LayoutMode.LIST)
    private val refreshingIds = MutableStateFlow<Set<Long>>(emptySet())
    private val pendingIncomingLink = MutableStateFlow<PendingIncomingLink?>(null)

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    val uiState: StateFlow<PageBankUiState> = combine(
        repository.bookmarks,
        selectedTab,
        selectedPlatform,
        selectedCollection,
        combine(searchQuery, isSearchActive, layoutMode, refreshingIds, pendingIncomingLink) { q, active, layout, refreshing, incoming ->
            FilterExtras(q, active, layout, refreshing, incoming)
        }
    ) { all, tab, platform, collection, extras ->
        val query = extras.searchQuery.trim().lowercase()
        val base = when (tab) {
            BankTab.FAVORITES -> all.filter { it.isFavorite }
            else -> all
        }
        val filtered = base.filter { item ->
            val matchesPlatform = platform == null || item.platformEnum == platform
            val matchesCollection = collection == null || item.collection.equals(collection, ignoreCase = true)
            val matchesQuery = query.isEmpty() ||
                item.title.lowercase().contains(query) ||
                item.author.lowercase().contains(query) ||
                item.description.lowercase().contains(query) ||
                item.note.lowercase().contains(query) ||
                item.url.lowercase().contains(query) ||
                item.collection.lowercase().contains(query) ||
                item.platformEnum.displayName.lowercase().contains(query)
            matchesPlatform && matchesCollection && matchesQuery
        }

        val platformCounts = LinkPlatform.entries.associateWith { p ->
            all.count { it.platformEnum == p }
        }

        val grouped = all.groupBy { it.collection.ifBlank { DefaultCollections.WATCH_LATER } }
        val collectionSummaries = grouped.entries
            .map { (name, items) ->
                val topPlatform = items.groupingBy { it.platformEnum }.eachCount()
                    .maxByOrNull { it.value }?.key ?: LinkPlatform.WEB
                val cover = items.firstOrNull { it.thumbnailUrl.isNotBlank() }?.thumbnailUrl.orEmpty()
                CollectionSummary(
                    name = name,
                    count = items.size,
                    favoriteCount = items.count { it.isFavorite },
                    coverThumbnailUrl = cover,
                    topPlatform = topPlatform
                )
            }
            .sortedWith(compareByDescending<CollectionSummary> { it.count }.thenBy { it.name })

        val collectionNames = (DefaultCollections.presets + all.map { it.collection })
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

        PageBankUiState(
            allBookmarks = all,
            visibleBookmarks = filtered,
            collections = collectionSummaries,
            availableCollectionNames = collectionNames,
            platformCounts = platformCounts,
            selectedTab = tab,
            selectedPlatform = platform,
            selectedCollection = collection,
            searchQuery = extras.searchQuery,
            isSearchActive = extras.isSearchActive,
            layoutMode = extras.layoutMode,
            refreshingIds = extras.refreshingIds,
            pendingIncomingLink = extras.pendingIncomingLink,
            isLoaded = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PageBankUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureStarterDataIfFirstLaunch()
        }
    }

    fun selectTab(tab: BankTab) {
        selectedTab.value = tab
        if (tab != BankTab.BANK) {
            selectedCollection.value = null
        }
    }

    fun selectPlatform(platform: LinkPlatform?) {
        selectedPlatform.value = if (selectedPlatform.value == platform) null else platform
    }

    fun openCollection(name: String) {
        selectedCollection.value = name
        selectedPlatform.value = null
        selectedTab.value = BankTab.BANK
    }

    fun clearCollectionFilter() {
        selectedCollection.value = null
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun toggleSearch() {
        val next = !isSearchActive.value
        isSearchActive.value = next
        if (!next) searchQuery.value = ""
    }

    fun toggleLayoutMode() {
        layoutMode.value = if (layoutMode.value == LayoutMode.LIST) LayoutMode.GRID else LayoutMode.LIST
    }

    fun setPendingIncomingLink(link: PendingIncomingLink?) {
        pendingIncomingLink.value = link
    }

    fun saveLink(
        url: String,
        collection: String,
        note: String,
        suggestedTitle: String? = null,
        isFavorite: Boolean = false,
        onSaved: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            runCatching {
                repository.saveLink(
                    rawUrl = url,
                    collection = collection,
                    note = note,
                    suggestedTitle = suggestedTitle,
                    isFavorite = isFavorite
                )
            }.onSuccess { saved ->
                pendingIncomingLink.value = null
                _events.tryEmit(UiEvent.Message("Saved to ${saved.collection} • Fetching preview…"))
                onSaved?.invoke()
            }.onFailure { err ->
                _events.tryEmit(UiEvent.Message(err.message ?: "Could not save that link"))
            }
        }
    }

    fun refreshPreview(bookmarkId: Long) {
        if (bookmarkId in refreshingIds.value) return
        refreshingIds.value = refreshingIds.value + bookmarkId
        viewModelScope.launch {
            runCatching {
                repository.refreshPreview(bookmarkId)
            }.onSuccess { updated ->
                val msg = if (updated?.thumbnailUrl?.isNotBlank() == true) {
                    "Preview refreshed"
                } else {
                    "Details updated (platform limited image preview)"
                }
                _events.tryEmit(UiEvent.Message(msg))
            }.onFailure {
                _events.tryEmit(UiEvent.Message("Couldn't reach link right now"))
            }
            refreshingIds.value = refreshingIds.value - bookmarkId
        }
    }

    fun toggleFavorite(bookmark: BookmarkEntity) {
        viewModelScope.launch {
            repository.toggleFavorite(bookmark)
        }
    }

    fun updateBookmarkDetails(
        id: Long,
        title: String,
        note: String,
        collection: String,
        isFavorite: Boolean
    ) {
        viewModelScope.launch {
            repository.updateDetails(id, title, note, collection, isFavorite)
            _events.tryEmit(UiEvent.Message("Bookmark updated"))
        }
    }

    fun deleteBookmark(bookmark: BookmarkEntity) {
        viewModelScope.launch {
            repository.delete(bookmark)
            _events.tryEmit(UiEvent.Deleted(bookmark))
        }
    }

    fun undoDelete(bookmark: BookmarkEntity) {
        viewModelScope.launch {
            repository.restore(bookmark)
            _events.tryEmit(UiEvent.Message("Restored to ${bookmark.collection}"))
        }
    }

    fun markOpened(bookmark: BookmarkEntity) {
        viewModelScope.launch {
            repository.markOpened(bookmark.id)
        }
    }

    fun exportAllBookmarks() {
        viewModelScope.launch {
            runCatching { repository.exportJson() }
                .onSuccess { json -> _events.tryEmit(UiEvent.ExportReady(json)) }
                .onFailure { _events.tryEmit(UiEvent.Message("Export failed")) }
        }
    }

    fun importBookmarksJson(rawJson: String) {
        viewModelScope.launch {
            runCatching { repository.importJson(rawJson) }
                .onSuccess { count ->
                    val text = if (count > 0) "Imported $count new link(s)" else "No new links found to import"
                    _events.tryEmit(UiEvent.Message(text))
                }
                .onFailure {
                    _events.tryEmit(UiEvent.Message("Invalid Page Bank backup JSON"))
                }
        }
    }

    private data class FilterExtras(
        val searchQuery: String,
        val isSearchActive: Boolean,
        val layoutMode: LayoutMode,
        val refreshingIds: Set<Long>,
        val pendingIncomingLink: PendingIncomingLink?
    )

    class Factory(private val repository: BookmarkRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }
}
