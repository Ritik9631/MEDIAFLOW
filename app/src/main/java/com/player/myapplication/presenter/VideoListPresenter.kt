package com.player.myapplication.presenter

import com.player.myapplication.model.Video
import com.player.myapplication.model.VideoRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class VideoListPresenter(
    private var view: VideoListContract.View?,
    private val repository: VideoRepository
) : VideoListContract.Presenter {

    private val presenterScope = CoroutineScope(Dispatchers.Main + Job())

    override fun loadVideos() {
        view?.showLoading()
        presenterScope.launch {
            try {
                val videos = repository.getVideos()
                view?.showVideos(videos)
            } catch (e: Exception) {
                view?.showError(e.message ?: "Unknown error")
            }
        }
    }

    override fun onVideoClicked(video: Video) {
        // Handle navigation in View
        view?.navigateToPlayer(video.contentUri.toString())
    }

    override fun onDestroy() {
        view = null // avoid memory leaks
        // cancel scope if needed, though usually bound to lifecycle
    }
}
