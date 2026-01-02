package com.player.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.player.myapplication.model.Audio
import com.player.myapplication.model.Video
import com.player.myapplication.repository.AudioRepository
import com.player.myapplication.repository.VideoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class VideoListUiState {
    object Loading : VideoListUiState()
    data class Success(val videos: List<Video>, val audios: List<Audio> = emptyList()) : VideoListUiState()
    data class Error(val message: String) : VideoListUiState()
}

class VideoListViewModel(
    private val videoRepository: VideoRepository,
    private val audioRepository: AudioRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<VideoListUiState>(VideoListUiState.Loading)
    val uiState: StateFlow<VideoListUiState> = _uiState.asStateFlow()

    private val _selectedVideoUri = MutableStateFlow<String?>(null)
    val selectedVideoUri: StateFlow<String?> = _selectedVideoUri.asStateFlow()

    private val _currentPlayingAudio = MutableStateFlow<Audio?>(null)
    val currentPlayingAudio: StateFlow<Audio?> = _currentPlayingAudio.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()

    private val _totalDuration = MutableStateFlow(0L)
    val totalDuration: StateFlow<Long> = _totalDuration.asStateFlow()

    fun loadMedia() {
        _uiState.value = VideoListUiState.Loading
        viewModelScope.launch {
            try {
                val videoList = videoRepository.getVideos()
                val audioList = audioRepository.getAllAudio()
                _uiState.value = VideoListUiState.Success(videoList, audioList)
            } catch (e: Exception) {
                _uiState.value = VideoListUiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun onVideoClicked(video: Video) {
        _selectedVideoUri.value = video.contentUri.toString()
    }

    fun clearSelectedVideo() {
        _selectedVideoUri.value = null
    }

    fun onAudioSelected(audio: Audio) {
        _currentPlayingAudio.value = audio
    }

    fun updatePlaybackState(playing: Boolean) {
        _isPlaying.value = playing
    }

    fun updateDuration(duration: Long) {
        _totalDuration.value = duration
    }

    fun updatePosition(position: Long) {
        _currentPosition.value = position
    }
}
