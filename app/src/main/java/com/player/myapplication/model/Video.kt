package com.player.myapplication.model

import android.net.Uri

data class Video(
    val id: Long,
    val name: String,
    val contentUri: Uri,
    val duration: Long
)
