package com.asmody.ordinarynotes.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PageDao {

    // ----- Reads (flows for reactive UI) -----
    @Query("SELECT * FROM pages WHERE parentId IS :parentId AND isDeleted = 0 ORDER BY orderIndex ASC, createdAt ASC")
    fun observeChildren(parentId: String?): Flow<List<PageEntity>>

    @Query("SELECT * FROM pages WHERE parentId IS NULL AND isDeleted = 0 ORDER BY orderIndex ASC, createdAt ASC")
    fun observeRoots(): Flow<List<PageEntity>>

    @Query("SELECT * FROM pages WHERE isDeleted = 1 ORDER BY deletedAt DESC")
    fun observeTrashed(): Flow<List<PageEntity>>

    @Query("SELECT * FROM pages WHERE id = :id LIMIT 1")
    fun observePage(id: String): Flow<PageEntity?>

    @Query("SELECT * FROM pages WHERE id = :id LIMIT 1")
    suspend fun getPage(id: String): PageEntity?

    /** Full-text-ish search across title + body. Uses LIKE so it works without FTS. */
    @Query(
        """
        SELECT * FROM pages
        WHERE isDeleted = 0 AND (title LIKE :q OR blocksJson LIKE :q)
        ORDER BY updatedAt DESC
        LIMIT 50
        """
    )
    fun search(q: String): Flow<List<PageEntity>>

    // ----- Writes -----
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(page: PageEntity)

    @Update
    suspend fun update(page: PageEntity)

    @Query("UPDATE pages SET isDeleted = 1, deletedAt = :now WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)

    @Query("UPDATE pages SET isDeleted = 0, deletedAt = NULL WHERE id = :id")
    suspend fun restore(id: String)

    @Query("DELETE FROM pages WHERE id = :id")
    suspend fun purge(id: String)

    @Query("DELETE FROM pages WHERE isDeleted = 1 AND deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeExpired(before: Long)

    @Query("SELECT COUNT(*) FROM pages")
    suspend fun count(): Int
}
