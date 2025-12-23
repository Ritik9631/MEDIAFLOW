package com.player.myapplication.presenter

import com.player.myapplication.model.Video

interface VideoListContract {
    interface View {
        fun showLoading()
        fun showVideos(videos: List<Video>)
        fun showError(error: String)
        fun navigateToPlayer(videoUri: String)
    }

    interface Presenter {
        fun loadVideos()
        fun onVideoClicked(video: Video)
        fun onDestroy()
    }
}
