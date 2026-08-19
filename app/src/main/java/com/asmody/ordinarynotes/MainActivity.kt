package com.asmody.ordinarynotes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import com.asmody.ordinarynotes.ui.AppRoot
import com.asmody.ordinarynotes.ui.theme.NotesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = application as NotesApp
        setContent {
            NotesTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppRoot(container = app.container)
                }
            }
        }
    }
}
