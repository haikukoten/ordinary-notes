package com.asmody.ordinarynotes.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.asmody.ordinarynotes.data.NotesRepository
import com.asmody.ordinarynotes.data.Page
import com.asmody.ordinarynotes.data.model.Block
import com.asmody.ordinarynotes.data.model.RichSpan
import com.asmody.ordinarynotes.data.model.emptyBlocks
import com.asmody.ordinarynotes.data.model.newBlockId
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

data class EditorUiState(
    val page: Page? = null,
    val blocks: List<Block> = emptyList(),
    val title: String = "",
    val icon: String? = null,
    val saveStatus: SaveStatus = SaveStatus.Idle,
)

sealed class SaveStatus { object Idle : SaveStatus(); object Saving : SaveStatus(); object Saved : SaveStatus() }

@OptIn(FlowPreview::class)
class EditorViewModel(
    private val repo: NotesRepository,
    private val pageId: String,
) : ViewModel() {

    private val _page = MutableStateFlow<Page?>(null)
    val page: StateFlow<Page?> = _page.asStateFlow()

    private val _saveStatus = MutableStateFlow<SaveStatus>(SaveStatus.Idle)
    val saveStatus: StateFlow<SaveStatus> = _saveStatus.asStateFlow()

    private val _blocks = MutableStateFlow<List<Block>>(emptyBlocks())
    private val _title = MutableStateFlow("")
    private val _icon = MutableStateFlow<String?>(null)

    /**
     * One-shot flag. We seed in-memory state from the DB only on the FIRST emission
     * per VM instance. After that, the in-memory flows are the source of truth and
     * DB echoes (triggered by our own saves) are ignored — that's what fixes the
     * "note wipes on next edit" bug, where the debounced save → Room emission →
     * `if (size mismatch) _blocks = p.blocks` race reverted the user's typed text.
     */
    private var initialLoaded = false

    init {
        viewModelScope.launch {
            repo.observePage(pageId).collectLatest { p ->
                _page.value = p
                if (p == null) return@collectLatest
                if (!initialLoaded) {
                    _title.value = p.title
                    _icon.value = p.icon
                    _blocks.value = p.blocks
                    initialLoaded = true
                } else {
                    // Keep _page in sync for the title-bar pill, but never overwrite
                    // the user's pending edits.
                    if (_title.value.isEmpty() && p.title.isNotEmpty()) {
                        // Only snap if user somehow cleared the title field.
                        _title.value = p.title
                    }
                    if (_icon.value == null && p.icon != null) {
                        _icon.value = p.icon
                    }
                }
            }
        }
        // Debounced auto-save.
        viewModelScope.launch {
            _blocks.debounce(250).distinctUntilChanged().collectLatest {
                _saveStatus.value = SaveStatus.Saving
                runCatching { repo.saveBlocks(pageId, it) }
                _saveStatus.value = SaveStatus.Saved
            }
        }
        viewModelScope.launch {
            _title.debounce(250).distinctUntilChanged().collectLatest {
                runCatching { repo.updateMeta(pageId, title = it) }
            }
        }
        viewModelScope.launch {
            _icon.debounce(250).distinctUntilChanged().collectLatest {
                runCatching { repo.updateMeta(pageId, icon = it) }
            }
        }
    }

    val state: StateFlow<EditorUiState> = MutableStateFlow(EditorUiState())

    fun setTitle(t: String) { _title.value = t }
    fun setIcon(i: String?) { _icon.value = i }
    private fun setBlocks(b: List<Block>) { _blocks.value = b }

    fun replaceAll(blocks: List<Block>) = setBlocks(blocks)

    fun updateBlockRich(blockId: String, rich: List<RichSpan>) {
        setBlocks(_blocks.value.map { if (it.id == blockId) it.withRich(rich) else it })
    }

    fun insertBlockAfter(blockId: String?, new: Block) {
        val list = _blocks.value.toMutableList()
        val idx = if (blockId == null) list.size else list.indexOfFirst { it.id == blockId }.let { if (it < 0) list.size else it + 1 }
        list.add(idx, new)
        setBlocks(list)
    }

    fun removeBlock(blockId: String) {
        val list = _blocks.value.toMutableList()
        val idx = list.indexOfFirst { it.id == blockId }
        if (idx >= 0) {
            list.removeAt(idx)
            if (list.isEmpty()) list.add(Block.Paragraph(id = newBlockId()))
            setBlocks(list)
        }
    }

    fun changeType(blockId: String, newType: Block) {
        setBlocks(_blocks.value.map { if (it.id == blockId) newType else it })
    }

    fun splitAt(blockId: String, offset: Int) {
        val list = _blocks.value.toMutableList()
        val idx = list.indexOfFirst { it.id == blockId }
        if (idx < 0) return
        val current = list[idx]
        val (left, right) = splitRich(current.rich, offset)
        list[idx] = current.withRich(left)
        val newBlock = Block.Paragraph(id = newBlockId(), rich = right)
        list.add(idx + 1, newBlock)
        setBlocks(list)
    }

    fun toggleTodo(blockId: String) {
        val list = _blocks.value.toMutableList()
        val idx = list.indexOfFirst { it.id == blockId }
        if (idx < 0) return
        val b = list[idx]
        if (b is Block.Todo) list[idx] = b.copy(checked = !b.checked)
        setBlocks(list)
    }

    class Factory(private val repo: NotesRepository, private val pageId: String) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            EditorViewModel(repo, pageId) as T
    }
}

private fun Block.withRich(rich: List<RichSpan>): Block = when (this) {
    is Block.Paragraph -> copy(rich = rich)
    is Block.Heading -> copy(rich = rich)
    is Block.Bulleted -> copy(rich = rich)
    is Block.Numbered -> copy(rich = rich)
    is Block.Todo -> copy(rich = rich)
    is Block.Quote -> copy(rich = rich)
    is Block.Code -> copy(rich = rich)
    is Block.Divider -> this
}

private fun splitRich(rich: List<RichSpan>, offset: Int): Pair<List<RichSpan>, List<RichSpan>> {
    var remain = offset
    val left = mutableListOf<RichSpan>()
    val right = mutableListOf<RichSpan>()
    for (span in rich) {
        val len = span.t.length
        if (remain <= 0) { right.add(span); continue }
        if (remain >= len) { left.add(span); remain -= len; continue }
        val cut = span.t.substring(0, remain)
        val rest = span.t.substring(remain)
        if (cut.isNotEmpty()) left.add(span.copy(t = cut))
        if (rest.isNotEmpty()) right.add(span.copy(t = rest))
        remain = 0
    }
    if (left.isEmpty()) left.add(RichSpan(t = ""))
    if (right.isEmpty()) right.add(RichSpan(t = ""))
    return left to right
}
