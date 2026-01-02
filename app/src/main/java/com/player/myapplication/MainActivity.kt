package com.player.myapplication

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.player.myapplication.repository.AudioRepository
import com.player.myapplication.repository.VideoRepository
import com.player.myapplication.view.HomeScreen
import com.player.myapplication.view.PlayerScreen
import com.player.myapplication.ui.theme.MyApplicationTheme
import com.player.myapplication.viewmodel.VideoListViewModel

class MainActivity : ComponentActivity() {

    private val currentScreen = mutableStateOf(Screen.Home)
    private lateinit var viewModel: VideoListViewModel

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions.entries.all { it.value }
        if (granted) {
            viewModel.loadMedia()
        } else {
            Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val videoRepository = VideoRepository(this)
        val audioRepository = AudioRepository(this)

        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return VideoListViewModel(videoRepository, audioRepository) as T
            }
        }

        setContent {
            viewModel = viewModel(factory = factory)

            MyApplicationTheme {
                // Handle back press for Player screen
                BackHandler(enabled = currentScreen.value == Screen.Player) {
                    currentScreen.value = Screen.Home
                    viewModel.clearSelectedVideo()
                }

                val selectedVideoUri by viewModel.selectedVideoUri.collectAsStateWithLifecycle()

                LaunchedEffect(selectedVideoUri) {
                    if (selectedVideoUri != null) {
                        currentScreen.value = Screen.Player
                    }
                }

                when (currentScreen.value) {
                    Screen.Home -> {
                        LaunchedEffect(Unit) {
                            checkPermissions()
                        }
                        HomeScreen(
                            viewModel = viewModel,
                            onVideoClick = { video ->
                                viewModel.onVideoClicked(video)
                            }
                        )
                    }
                    Screen.Player -> {
                        selectedVideoUri?.let {
                            PlayerScreen(videoUri = it)
                        }
                    }
                }
            }
        }
    }

    private fun checkPermissions() {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        permissionLauncher.launch(permissions)
    }
}

enum class Screen {
    Home,
    Player
}
