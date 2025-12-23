package com.player.myapplication

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import com.player.myapplication.model.Audio
import com.player.myapplication.view.HomeScreen

class MainActivity : ComponentActivity(), VideoListContract.View {

    private lateinit var presenter: VideoListContract.Presenter
    private lateinit var audioRepository: AudioRepository

    // UI State managed by the View implementation
    private val videosState = mutableStateListOf<Video>()
    private val audioState = mutableStateListOf<Audio>()
    private val isLoadingState = mutableStateOf(false)
    private val errorState = mutableStateOf<String?>(null)
    private val currentScreen = mutableStateOf<Screen>(Screen.Home)
    private var selectedVideoUri: String = ""

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions.entries.all { it.value }
        if (granted) {
            presenter.loadVideos()
            loadAudio()
        } else {
            Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show()
        }
    }


    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val repository = VideoRepository(this)
        audioRepository = AudioRepository(this)
        presenter = VideoListPresenter(this, repository)

        setContent {
            MyApplicationTheme {
                // Handle back press for Player screen
                BackHandler(enabled = currentScreen.value == Screen.Player) {
                    currentScreen.value = Screen.Home
                }

                when (currentScreen.value) {
                    Screen.Home -> {
                        LaunchedEffect(Unit) {
                            checkPermissions()
                        }
                        HomeScreen(
                            videos = videosState,
                            audios = audioState,
                            isLoading = isLoadingState.value,
                            errorMessage = errorState.value,
                            onVideoClick = { video ->
                                presenter.onVideoClicked(video)
                            }
                        )
                    }
                    Screen.VideoList -> {
                        currentScreen.value = Screen.Home
                    }
                    Screen.Player -> {
                        PlayerScreen(videoUri = selectedVideoUri)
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
    
    private fun loadAudio() {
        lifecycleScope.launch {
            val audios = audioRepository.getAllAudio()
            audioState.clear()
            audioState.addAll(audios)
        }
    }

    override fun showLoading() {
        isLoadingState.value = true
        errorState.value = null
    }

    override fun showVideos(videos: List<Video>) {
        isLoadingState.value = false
        videosState.clear()
        videosState.addAll(videos)
        // Also load audio when videos are loaded (permissions granted)
        loadAudio()
    }

    override fun showError(error: String) {
        isLoadingState.value = false
        errorState.value = error
    }

    override fun navigateToPlayer(videoUri: String) {
        selectedVideoUri = videoUri
        currentScreen.value = Screen.Player
    }

    override fun onDestroy() {
        super.onDestroy()
        presenter.onDestroy()
    }
}

enum class Screen {
    Home,
    VideoList,
    Player
}