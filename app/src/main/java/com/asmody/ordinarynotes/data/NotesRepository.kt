package com.asmody.ordinarynotes.data

import com.asmody.ordinarynotes.data.local.NotesDatabase
import com.asmody.ordinarynotes.data.local.PageDao
import com.asmody.ordinarynotes.data.local.PageEntity
import com.asmody.ordinarynotes.data.model.Block
import com.asmody.ordinarynotes.data.model.emptyBlocks
import com.asmody.ordinarynotes.data.model.newBlockId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** A page as the UI sees it: entity minus JSON encoding details. */
data class Page(
    val id: String,
    val parentId: String?,
    val title: String,
    val icon: String?,
    val blocks: List<Block>,
    val createdAt: Long,
    val updatedAt: Long,
    val orderIndex: Int,
    val isDeleted: Boolean,
)

/**
 * Thin wrapper around [PageDao]. Marshalls block JSON to/from `PageEntity`,
 * seeds the welcome page on first launch, and offers Flow APIs the UI consumes.
 */
class NotesRepository(
    private val dao: PageDao,
    private val json: Json = defaultJson,
) {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val blockSerializer = ListSerializer(Block.serializer())

    fun observeRoots(): Flow<List<Page>> =
        dao.observeRoots().map { rows -> rows.map { it.toDomain() } }.flowOn(Dispatchers.IO)

    fun observeChildren(parentId: String?): Flow<List<Page>> =
        dao.observeChildren(parentId).map { rows -> rows.map { it.toDomain() } }.flowOn(Dispatchers.IO)

    fun observePage(id: String): Flow<Page?> =
        dao.observePage(id).map { entity -> entity?.toDomain() }.flowOn(Dispatchers.IO)

    fun observeTrashed(): Flow<List<Page>> =
        dao.observeTrashed().map { rows -> rows.map { it.toDomain() } }.flowOn(Dispatchers.IO)

    fun search(query: String): Flow<List<Page>> {
        val q = "%${query.trim()}%"
        return dao.search(q).map { rows -> rows.map { it.toDomain() } }.flowOn(Dispatchers.IO)
    }

    suspend fun createPage(parentId: String?, title: String = "", icon: String? = null): String {
        val now = System.currentTimeMillis()
        val id = newBlockId()
        val page = PageEntity(
            id = id,
            parentId = parentId,
            workspaceId = DEFAULT_WORKSPACE,
            title = title,
            icon = icon,
            blocksJson = json.encodeToString(blockSerializer, emptyBlocks()),
            createdAt = now,
            updatedAt = now,
            orderIndex = now.toInt(), // sparse
        )
        dao.upsert(page)
        return id
    }

    suspend fun updateMeta(id: String, title: String? = null, icon: String? = null, parentId: String? = null) {
        val now = System.currentTimeMillis()
        val current = dao.getPage(id) ?: return
        dao.update(
            current.copy(
                title = title ?: current.title,
                icon = icon ?: current.icon,
                parentId = parentId ?: current.parentId,
                updatedAt = now,
            )
        )
    }

    suspend fun saveBlocks(id: String, blocks: List<Block>) {
        val now = System.currentTimeMillis()
        val current = dao.getPage(id) ?: return
        dao.update(
            current.copy(
                blocksJson = json.encodeToString(blockSerializer, blocks),
                updatedAt = now,
            )
        )
    }

    suspend fun softDelete(id: String) = dao.softDelete(id, System.currentTimeMillis())
    suspend fun restore(id: String) = dao.restore(id)
    suspend fun purge(id: String) = dao.purge(id)

    /** Purge trash older than [olderThanMillis] ago. */
    suspend fun purgeExpired(olderThanMillis: Long = 7L * 24 * 60 * 60 * 1000) {
        dao.purgeExpired(System.currentTimeMillis() - olderThanMillis)
    }

    /** One-shot check + seed. Safe to call multiple times. */
    suspend fun seedIfEmpty() {
        if (dao.count() > 0) return
        val now = System.currentTimeMillis()
        val welcomeId = newBlockId()
        val welcomeBlocks = listOf(
            Block.Heading(level = 1, id = newBlockId(), rich = listOf(com.asmody.ordinarynotes.data.model.RichSpan(t = "Welcome to ordinary notes"))),
            Block.Paragraph(
                id = newBlockId(),
                rich = listOf(com.asmody.ordinarynotes.data.model.RichSpan(t = "This is your private space. Everything you write here is stored only on this device — no sign up, no cloud, no tracking.")),
            ),
            Block.Paragraph(
                id = newBlockId(),
                rich = listOf(com.asmody.ordinarynotes.data.model.RichSpan(t = "Type ")),
            ),
            Block.Paragraph(
                id = newBlockId(),
                rich = listOf(
                    com.asmody.ordinarynotes.data.model.RichSpan(t = "Try the "),
                    com.asmody.ordinarynotes.data.model.RichSpan(t = "/"),
                    com.asmody.ordinarynotes.data.model.RichSpan(t = " command to insert headings, lists, todos, quotes or code blocks."),
                ),
            ),
            Block.Divider(id = newBlockId()),
            Block.Heading(level = 2, id = newBlockId(), rich = listOf(com.asmody.ordinarynotes.data.model.RichSpan(t = "Getting started")),
            ),
            Block.Bulleted(id = newBlockId(), rich = listOf(com.asmody.ordinarynotes.data.model.RichSpan(t = "Tap the ☰ button to open the sidebar.")),
            ),
            Block.Bulleted(id = newBlockId(), rich = listOf(com.asmody.ordinarynotes.data.model.RichSpan(t = "Hit + next to “Workspace” to add a page.")),
            ),
            Block.Bulleted(id = newBlockId(), rich = listOf(com.asmody.ordinarynotes.data.model.RichSpan(t = "Indent a row in the sidebar to nest it as a sub-page.")),
            ),
            Block.Todo(id = newBlockId(), checked = false, rich = listOf(com.asmody.ordinarynotes.data.model.RichSpan(t = "Make your first page ✏️"))),
        )
        dao.upsert(
            PageEntity(
                id = welcomeId,
                parentId = null,
                workspaceId = DEFAULT_WORKSPACE,
                title = "Welcome",
                icon = "👋",
                blocksJson = json.encodeToString(blockSerializer, welcomeBlocks),
                createdAt = now,
                updatedAt = now,
                orderIndex = 0,
            )
        )
    }

    private fun PageEntity.toDomain(): Page = Page(
        id = id,
        parentId = parentId,
        title = title,
        icon = icon,
        blocks = runCatching { json.decodeFromString(blockSerializer, blocksJson) }.getOrElse { emptyBlocks() },
        createdAt = createdAt,
        updatedAt = updatedAt,
        orderIndex = orderIndex,
        isDeleted = isDeleted != 0,
    )

    companion object {
        const val DEFAULT_WORKSPACE = "ws_default"
        val defaultJson: Json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            prettyPrint = false
        }
    }
}

// Distinguish Active page among the list. Tiny helper for UI.
fun List<Page>.flattenTree(): List<Page> = this
