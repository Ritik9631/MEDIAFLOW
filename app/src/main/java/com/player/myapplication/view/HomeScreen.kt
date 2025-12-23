package com.player.myapplication.view

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.player.myapplication.R
import com.player.myapplication.model.Video
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.player.myapplication.model.Audio
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    videos: List<Video>,
    audios: List<Audio>,
    isLoading: Boolean,
    errorMessage: String?,
    onVideoClick: (Video) -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    val exoPlayer = remember { ExoPlayer.Builder(context).build() }
    
    var currentPlayingAudio by remember { mutableStateOf<Audio?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var currentPosition by remember { mutableLongStateOf(0L) }
    var totalDuration by remember { mutableLongStateOf(0L) }

    // Synchronize player state and manage listener
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlayingParam: Boolean) {
                isPlaying = isPlayingParam
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) {
                    totalDuration = exoPlayer.duration
                } else if (state == Player.STATE_ENDED) {
                    isPlaying = false
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                totalDuration = exoPlayer.duration.coerceAtLeast(0L)
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Update progress bar while playing
    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            currentPosition = exoPlayer.currentPosition
            delay(500)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full screen background image
        Image(
            painter = painterResource(id = R.drawable.audio_background),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { 
                        Text(
                            text = if (selectedTab == 0) "Videos" else "Audios", 
                            color = Color.White 
                        ) 
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = Color.Black.copy(alpha = 0.5f)
                    )
                )
            },
            bottomBar = {
                Column(modifier = Modifier.background(Color.Transparent)) {
                    currentPlayingAudio?.let { audio ->
                        MiniPlayer(
                            audio = audio,
                            isPlaying = isPlaying,
                            currentPosition = currentPosition,
                            totalDuration = totalDuration,
                            onTogglePlay = {
                                if (exoPlayer.isPlaying) {
                                    exoPlayer.pause()
                                } else {
                                    if (exoPlayer.playbackState == Player.STATE_ENDED) {
                                        exoPlayer.seekTo(0)
                                    }
                                    exoPlayer.play()
                                }
                            },
                            onSeek = { position ->
                                currentPosition = position.toLong()
                                exoPlayer.seekTo(currentPosition)
                            }
                        )
                    }
                    NavigationBar(
                        containerColor = Color.Black.copy(alpha = 0.8f),
                        contentColor = Color.White
                    ) {
                        NavigationBarItem(
                            icon = { Icon(Icons.Filled.Home, contentDescription = "Videos") },
                            label = { Text("Videos") },
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.White,
                                unselectedIconColor = Color.Gray,
                                selectedTextColor = Color.White,
                                unselectedTextColor = Color.Gray,
                                indicatorColor = Color.DarkGray
                            )
                        )
                        NavigationBarItem(
                            icon = { 
                                Icon(
                                    painter = painterResource(id = R.drawable.audio_icon),
                                    contentDescription = "Audio",
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(24.dp)
                                ) 
                            },
                            label = { Text("Audio") },
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.White,
                                unselectedIconColor = Color.Gray,
                                selectedTextColor = Color.White,
                                unselectedTextColor = Color.Gray,
                                indicatorColor = Color.DarkGray
                            )
                        )
                    }
                }
            },
            containerColor = Color.Transparent
        ) { paddingValues ->
            Box(modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)) {
                
                when (selectedTab) {
                    0 -> {
                        VideoListScreen(
                            videos = videos,
                            isLoading = isLoading,
                            errorMessage = errorMessage,
                            onVideoClick = onVideoClick
                        )
                    }
                    1 -> {
                        AudioListScreen(
                            audios = audios,
                            onAudioClick = { audio ->
                                currentPlayingAudio = audio
                                val mediaItem = MediaItem.fromUri(audio.uri)
                                exoPlayer.setMediaItem(mediaItem)
                                exoPlayer.prepare()
                                exoPlayer.play()
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MiniPlayer(
    audio: Audio,
    isPlaying: Boolean,
    currentPosition: Long,
    totalDuration: Long,
    onTogglePlay: () -> Unit,
    onSeek: (Float) -> Unit
) {
    var sliderDraggingValue by remember { mutableStateOf<Float?>(null) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .wrapContentHeight(),
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        tonalElevation = 0.dp,
    ) {
        Box {
            // New specific background for miniplayer
            Image(
                painter = painterResource(id = R.drawable.audioplayerbackground),
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop
            )
            
            // Overlay to maintain readability
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = 0.3f))
            )

            Column(modifier = Modifier.padding(bottom = 8.dp)) {
                Row(
                    modifier = Modifier
                        .height(72.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.audio_icon),
                        contentDescription = null,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = audio.name,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            color = Color.White
                        )
                        Text(
                            text = audio.artist ?: "Unknown Artist",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            color = Color.LightGray
                        )
                    }

                    IconButton(onClick = { /* Previous */ }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous", tint = Color.White)
                    }
                    IconButton(onClick = onTogglePlay) {
                        if (isPlaying) {
                            Icon(
                                painter = painterResource(id = android.R.drawable.ic_media_pause),
                                contentDescription = "Pause",
                                tint = Color.White
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Play",
                                tint = Color.White
                            )
                        }
                    }
                    IconButton(onClick = { /* Next */ }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next", tint = Color.White)
                    }
                }

                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Slider(
                        value = sliderDraggingValue ?: currentPosition.toFloat(),
                        onValueChange = { sliderDraggingValue = it },
                        onValueChangeFinished = {
                            sliderDraggingValue?.let {
                                onSeek(it)
                                sliderDraggingValue = null
                            }
                        },
                        valueRange = 0f..totalDuration.coerceAtLeast(1L).toFloat(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp),
                        thumb = {
                            SliderDefaults.Thumb(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                thumbSize = androidx.compose.ui.unit.DpSize(12.dp, 12.dp),
                                colors = SliderDefaults.colors(thumbColor = Color(0xFFEAB308))
                            )
                        },
                        track = { sliderState ->
                            SliderDefaults.Track(
                                sliderState = sliderState,
                                colors = SliderDefaults.colors(
                                    activeTrackColor = Color(0xFFEAB308),
                                    inactiveTrackColor = Color.Gray.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier.height(4.dp)
                            )
                        }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatTime(currentPosition),
                            color = Color.LightGray.copy(alpha = 0.8f),
                            fontSize = 10.sp
                        )
                        Text(
                            text = formatTime(totalDuration),
                            color = Color.LightGray.copy(alpha = 0.8f),
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}

fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

@Composable
fun AudioListScreen(
    audios: List<Audio>,
    onAudioClick: (Audio) -> Unit
) {
    if (audios.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No audio files found", color = Color.Gray)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(audios) { audio ->
                AudioItem(audio, onClick = { onAudioClick(audio) })
            }
        }
    }
}

@Composable
fun AudioItem(audio: Audio, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.audio_icon),
                contentDescription = null,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = audio.name,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    color = Color.White
                )
                Text(
                    text = audio.artist ?: "Unknown Artist",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.LightGray
                )
            }
        }
    }
}
