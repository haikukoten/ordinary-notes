package com.asmody.ordinarynotes.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [PageEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class NotesDatabase : RoomDatabase() {
    abstract fun pageDao(): PageDao

    companion object {
        const val NAME = "notes.db"
    }
}
