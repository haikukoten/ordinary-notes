package com.asmody.ordinarynotes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.viewmodel.compose.viewModel
import com.asmody.ordinarynotes.di.AppContainer
import com.asmody.ordinarynotes.ui.editor.EditorScreen
import com.asmody.ordinarynotes.ui.home.HomeUiState
import com.asmody.ordinarynotes.ui.home.HomeViewModel
import com.asmody.ordinarynotes.ui.sidebar.Sidebar
import com.asmody.ordinarynotes.ui.sidebar.TrashScreen

/**
 * App-wide container of the repository — supplied once so any composable in the tree
 * can pick it up without viewModelStore plumbing.
 */
val LocalNotesRepository = staticCompositionLocalOf<com.asmody.ordinarynotes.data.NotesRepository> {
    error("NotesRepository not provided")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(container: AppContainer) {
    val vm: HomeViewModel = viewModel(factory = HomeViewModel.Factory(container.notesRepository))
    val state by vm.state.collectAsState()

    val overlayOpen = state.sidebarVisible || state.trashVisible

    BackHandler(enabled = overlayOpen) {
        vm.setSidebarVisible(false)
        vm.setTrashVisible(false)
    }

    CompositionLocalProvider(LocalNotesRepository provides container.notesRepository) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = currentPageTitle(state),
                            style = MaterialTheme.typography.titleLarge,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { vm.toggleSidebar() }) {
                            Icon(Icons.Filled.Menu, contentDescription = "Open sidebar")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
            },
            contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        ) { padding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                val showSidebar = state.sidebarVisible || state.trashVisible
                if (showSidebar) {
                    Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(0.78f)) {
                        if (state.trashVisible) {
                            TrashScreen(
                                trashed = state.trashed,
                                onRestore = { id -> vm.restore(id) },
                                onPurge = { id -> vm.purge(id) },
                                onClose = { vm.setTrashVisible(false) },
                            )
                        } else {
                            Sidebar(
                                state = state,
                                onSelect = { id ->
                                    vm.selectPage(id)
                                    vm.setSidebarVisible(false)
                                },
                                onNewPage = { parentId -> vm.newPage(parentId) },
                                onRename = { id, t -> vm.rename(id, t) },
                                onSoftDelete = { id -> vm.softDelete(id) },
                                onOpenTrash = { vm.setTrashVisible(true) },
                                onSearch = { q -> vm.setSearch(q) },
                            )
                        }
                    }
                }
                if (!showSidebar) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        EditorScreen(
                            pageId = state.selectedPageId,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun isWideScreen(): Boolean =
    LocalConfiguration.current.screenWidthDp >= 600

private fun currentPageTitle(state: HomeUiState): String {
    val id = state.selectedPageId ?: return "ordinary notes"
    return (state.roots.firstOrNull { it.id == id }?.title
        ?: state.children.firstOrNull { it.id == id }?.title
        ?: "ordinary notes")
}
