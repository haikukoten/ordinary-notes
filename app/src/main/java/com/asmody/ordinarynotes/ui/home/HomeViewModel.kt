package com.asmody.ordinarynotes.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.asmody.ordinarynotes.data.NotesRepository
import com.asmody.ordinarynotes.data.Page
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val roots: List<Page> = emptyList(),
    val trashed: List<Page> = emptyList(),
    val children: List<Page> = emptyList(),
    val selectedPageId: String? = null,
    val searchQuery: String = "",
    val searchResults: List<Page> = emptyList(),
    val sidebarVisible: Boolean = true,
    val trashVisible: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val repo: NotesRepository,
) : ViewModel() {

    private val _selectedPageId = MutableStateFlow<String?>(null)
    val selectedPageId: StateFlow<String?> = _selectedPageId.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sidebarVisible = MutableStateFlow(true)
    val sidebarVisible: StateFlow<Boolean> = _sidebarVisible.asStateFlow()

    private val _trashVisible = MutableStateFlow(false)
    val trashVisible: StateFlow<Boolean> = _trashVisible.asStateFlow()

    val roots: StateFlow<List<Page>> =
        repo.observeRoots().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val trashed: StateFlow<List<Page>> =
        repo.observeTrashed().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val children: StateFlow<List<Page>> =
        _selectedPageId.flatMapLatest { id -> repo.observeChildren(id) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val searchResults: StateFlow<List<Page>> =
        _searchQuery.flatMapLatest { q ->
            if (q.isBlank()) flowOf(emptyList()) else repo.search(q)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Combine into a single record. We compose two combines because Flow.combine isn't
    // overloaded for 8 sources in the stdlib; this keeps the impl clear and fast.
    private val flowA = combine(roots, trashed, children, _selectedPageId) { r, t, c, sel ->
        Quad(r, t, c, sel)
    }
    private val flowB = combine(_searchQuery, searchResults, _sidebarVisible, _trashVisible) { q, s, v, tr ->
        Quad4(q, s, v, tr)
    }

    val state: StateFlow<HomeUiState> = combine(flowA, flowB) { a, b ->
        HomeUiState(
            roots = a.r,
            trashed = a.t,
            children = a.c,
            selectedPageId = a.sel,
            searchQuery = b.q,
            searchResults = b.s,
            sidebarVisible = b.v,
            trashVisible = b.tr,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    private data class Quad(val r: List<Page>, val t: List<Page>, val c: List<Page>, val sel: String?)
    private data class Quad4(val q: String, val s: List<Page>, val v: Boolean, val tr: Boolean)

    init {
        viewModelScope.launch {
            roots.collect { rs ->
                if (_selectedPageId.value == null && rs.isNotEmpty()) {
                    _selectedPageId.value = rs.first().id
                }
            }
        }
    }

    fun selectPage(id: String?) { _selectedPageId.value = id }
    fun toggleSidebar() { _sidebarVisible.value = !_sidebarVisible.value }
    fun setSidebarVisible(v: Boolean) { _sidebarVisible.value = v }
    fun setTrashVisible(v: Boolean) { _trashVisible.value = v }
    fun setSearch(q: String) { _searchQuery.value = q }

    fun newPage(parentId: String?, title: String = "") {
        viewModelScope.launch {
            val id = repo.createPage(parentId = parentId, title = title.ifBlank { "Untitled" })
            _selectedPageId.value = id
            _sidebarVisible.value = false
        }
    }

    fun softDelete(id: String) { viewModelScope.launch { repo.softDelete(id) } }
    fun restore(id: String) { viewModelScope.launch { repo.restore(id) } }
    fun purge(id: String) { viewModelScope.launch { repo.purge(id) } }
    fun rename(id: String, title: String) { viewModelScope.launch { repo.updateMeta(id, title = title) } }

    class Factory(private val repo: NotesRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            HomeViewModel(repo) as T
    }
}
