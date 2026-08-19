package com.asmody.ordinarynotes

import android.app.Application
import com.asmody.ordinarynotes.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NotesApp : Application() {

    lateinit var container: AppContainer
        private set

    /** Long-lived application scope for fire-and-forget DB work. */
    val applicationScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(applicationContext)
        // Seed default Welcome page once; purge trash older than 7 days on each launch.
        applicationScope.launch {
            runCatching { container.notesRepository.seedIfEmpty() }
            runCatching { container.notesRepository.purgeExpired() }
        }
    }
}
