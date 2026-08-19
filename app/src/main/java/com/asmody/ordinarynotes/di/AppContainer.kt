package com.asmody.ordinarynotes.di

import android.content.Context
import androidx.room.Room
import com.asmody.ordinarynotes.data.NotesRepository
import com.asmody.ordinarynotes.data.local.NotesDatabase

/**
 * Manual service locator. Lazy singletons — cheap, no DI framework.
 * One per process, owned by [com.asmody.ordinarynotes.NotesApp].
 */
class AppContainer(context: Context) {

    val database: NotesDatabase by lazy {
        Room.databaseBuilder(context.applicationContext, NotesDatabase::class.java, NotesDatabase.NAME)
            .fallbackToDestructiveMigration() // v1: any future schema bumps wipe-on-upgrade
            .build()
    }

    val notesRepository: NotesRepository by lazy {
        NotesRepository(database.pageDao())
    }
}
