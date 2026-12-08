package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.TechnoClipEditorScreen
import com.example.ui.theme.TechnoClipTheme
import com.example.viewmodel.EditorViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: EditorViewModel = viewModel()
            val uiState by vm.uiState.collectAsStateWithLifecycle()
            TechnoClipTheme(darkTheme = uiState.settings.darkTheme) {
                TechnoClipEditorScreen(vm = vm)
            }
        }
    }
}
