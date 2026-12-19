package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.MonoViewModel
import com.example.ui.components.AssistantOverlay
import com.example.ui.theme.MonoAiTheme

class AssistantOverlayActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val monoViewModel: MonoViewModel = viewModel()
            val uiState by monoViewModel.uiState.collectAsStateWithLifecycle()
            var overlayVisible by rememberSaveable { mutableStateOf(true) }

            MonoAiTheme(darkTheme = uiState.settings.isDarkTheme) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AssistantOverlay(
                        visible = overlayVisible,
                        uiState = uiState,
                        onStartVoiceInput = monoViewModel::startVoiceInput,
                        onStopVoiceInput = monoViewModel::stopVoiceInput,
                        onStopSpeaking = monoViewModel::stopSpeaking,
                        onExpandToChat = {
                            overlayVisible = false
                            val intent = Intent(this@AssistantOverlayActivity, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                            }
                            startActivity(intent)
                            finish()
                        },
                        onDismiss = {
                            overlayVisible = false
                            finish()
                        },
                    )
                }
            }
        }
    }
}
