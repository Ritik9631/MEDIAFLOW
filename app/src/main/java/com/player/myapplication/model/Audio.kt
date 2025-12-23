package com.player.myapplication.model

import android.net.Uri

data class Audio(
    val id: Long,
    val uri: Uri,
    val name: String,
    val artist: String?,
    val duration: Long
)
