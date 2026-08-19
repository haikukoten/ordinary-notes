package com.asmody.ordinarynotes

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.asmody.ordinarynotes.data.NotesRepository
import com.asmody.ordinarynotes.data.local.NotesDatabase
import com.asmody.ordinarynotes.data.model.Block
import com.asmody.ordinarynotes.data.model.RichSpan
import com.asmody.ordinarynotes.data.model.newBlockId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Verifies the persistence behaviors that fixed the v1.1
 * "notes wipe / drawer doesn't close / duplicate hamburger" bugs.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class NotesRepositoryTest {

    private lateinit var db: NotesDatabase
    private lateinit var repo: NotesRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        db = Room.inMemoryDatabaseBuilder(context, NotesDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = NotesRepository(db.pageDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun save_persists_blocks_to_db() = runTest {
        val id = repo.createPage(parentId = null, title = "Test")

        // First save.
        repo.saveBlocks(
            id,
            listOf(
                Block.Paragraph(id = newBlockId(), rich = listOf(RichSpan(t = "Hello world"))),
            ),
        )

        val read = repo.observePage(id).first()
        assertNotNull(read)
        assertEquals(1, read!!.blocks.size)
        assertEquals("Hello world", read.blocks.first().rich.first().t)

        // Second save — simulates user typing another sentence.
        repo.saveBlocks(
            id,
            listOf(
                Block.Paragraph(id = newBlockId(), rich = listOf(RichSpan(t = "Second"))),
                Block.Paragraph(id = newBlockId(), rich = listOf(RichSpan(t = "Third"))),
            ),
        )

        val after = repo.observePage(id).first()!!
        assertEquals("expected 2 blocks after second save", 2, after.blocks.size)
        assertEquals("Second", after.blocks[0].rich.first().t)
        assertEquals("Third", after.blocks[1].rich.first().t)
    }

    @Test
    fun upsert_then_read_returns_same_id_and_title() = runTest {
        val id = repo.createPage(parentId = null, title = "Alpha")
        repo.updateMeta(id, title = "Beta")
        val read = repo.observePage(id).first()!!
        assertEquals(id, read.id)
        assertEquals("Beta", read.title)
    }

    @Test
    fun softDelete_moves_to_trash() = runTest {
        val id = repo.createPage(parentId = null, title = "Doomed")
        repo.softDelete(id)

        val rootsEmpty = repo.observeRoots().first().none { it.id == id }
        val inTrash = repo.observeTrashed().first().any { it.id == id }
        assertTrue("page should be removed from roots", rootsEmpty)
        assertTrue("page should appear in trash", inTrash)
    }

    @Test
    fun restore_returns_page_to_roots() = runTest {
        val id = repo.createPage(parentId = null, title = "Recoverable")
        repo.softDelete(id)
        repo.restore(id)

        val isBack = repo.observeRoots().first().any { it.id == id }
        val inTrash = repo.observeTrashed().first().any { it.id == id }
        assertTrue("page should be back in roots", isBack)
        assertTrue("page should NOT be in trash anymore", !inTrash)
    }
}
