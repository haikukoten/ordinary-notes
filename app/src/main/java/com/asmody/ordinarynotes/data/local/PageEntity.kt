package com.asmody.ordinarynotes.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A single page in the wiki. Block content is stored as a JSON blob in `blocksJson`.
 *
 * - `parentId` is null for top-level pages, otherwise an FK to another `id`.
 * - `workspaceId` lets us scope top-level pages per workspace (v1: single workspace).
 * - `isDeleted` > 0 means in Trash.
 * - `orderIndex` is a per-parent sort key (sparse; we increment by 1024 to insert cheaply).
 */
@Entity(
    tableName = "pages",
    foreignKeys = [
        ForeignKey(
            entity = PageEntity::class,
            parentColumns = ["id"],
            childColumns = ["parentId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("parentId"),
        Index("workspaceId"),
        Index("isDeleted"),
    ],
)
data class PageEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "parentId") val parentId: String?,
    @ColumnInfo(name = "workspaceId") val workspaceId: String,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "icon") val icon: String?,
    @ColumnInfo(name = "blocksJson") val blocksJson: String,
    @ColumnInfo(name = "isDeleted") val isDeleted: Int = 0,
    @ColumnInfo(name = "deletedAt") val deletedAt: Long? = null,
    @ColumnInfo(name = "createdAt") val createdAt: Long,
    @ColumnInfo(name = "updatedAt") val updatedAt: Long,
    @ColumnInfo(name = "orderIndex") val orderIndex: Int = 0,
)
