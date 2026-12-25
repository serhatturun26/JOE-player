package com.st.player.ui

import android.net.Uri
import android.view.KeyEvent
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayer(
    streamUrl: String,
    title: String = "",
    epgSubtitle: String = "",
    channelNumber: Int? = null,
    enableRemoteZapping: Boolean = false,
    showOsdInitially: Boolean = true,
    onZapPrev: () -> Unit = {},
    onZapNext: () -> Unit = {},
    onExitFullScreen: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showOsd by remember(streamUrl, title, showOsdInitially) { mutableStateOf(showOsdInitially && title.isNotEmpty()) }
    var playbackError by remember(streamUrl) { mutableStateOf<String?>(null) }
    var retryNonce by remember(streamUrl) { mutableIntStateOf(0) }
    var resizeModeIndex by remember { mutableIntStateOf(0) }

    val resizeModes = remember {
        listOf(
            AspectRatioFrameLayout.RESIZE_MODE_FIT to "FIT",
            AspectRatioFrameLayout.RESIZE_MODE_FILL to "FILL",
            AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "ZOOM"
        )
    }

    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                playbackError = error.errorCodeName
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    playbackError = null
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(streamUrl, retryNonce) {
        if (streamUrl.isNotEmpty()) {
            playbackError = null
            exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(streamUrl)))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
            if (showOsdInitially && title.isNotEmpty()) {
                showOsd = true
            }
        }
    }

    LaunchedEffect(showOsd, streamUrl) {
        if (showOsd) {
            delay(4500)
            showOsd = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { event ->
                if (event.nativeKeyEvent.action != KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                when (event.nativeKeyEvent.keyCode) {
                    KeyEvent.KEYCODE_CHANNEL_UP, KeyEvent.KEYCODE_DPAD_UP -> {
                        if (enableRemoteZapping) {
                            onZapNext()
                            true
                        } else false
                    }
                    KeyEvent.KEYCODE_CHANNEL_DOWN, KeyEvent.KEYCODE_DPAD_DOWN -> {
                        if (enableRemoteZapping) {
                            onZapPrev()
                            true
                        } else false
                    }
                    KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> {
                        if (enableRemoteZapping) {
                            onExitFullScreen()
                            true
                        } else false
                    }
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                        if (title.isNotEmpty()) showOsd = !showOsd
                        true
                    }
                    else -> false
                }
            }
            .clickable {
                if (title.isNotEmpty()) showOsd = !showOsd
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = resizeModes[resizeModeIndex].first
                    keepScreenOn = true
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view ->
                view.resizeMode = resizeModes[resizeModeIndex].first
            },
            modifier = Modifier.fillMaxSize()
        )

        if (playbackError != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(Color(0xDD101828), RoundedCornerShape(8.dp))
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Yayın hatası: $playbackError",
                    color = Color(0xFFFF6B6B),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "YENİDEN DENE",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(Color(0xFF00E5FF), RoundedCornerShape(6.dp))
                        .clickable { retryNonce++ }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        if (showOsd && title.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color(0xD90A0F1A))
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = channelNumber?.let { "#$it  $title" } ?: title,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (epgSubtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = epgSubtitle,
                            color = Color(0xFFFFD54F),
                            fontSize = 13.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (enableRemoteZapping) "Yukarı/Aşağı: Kanal Değiştir • Geri: Liste" else "Tam ekran için OK/Tıkla",
                        color = Color(0xFF00E5FF),
                        fontSize = 12.sp
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = resizeModes[resizeModeIndex].second,
                        color = Color(0xFF00E5FF),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .background(Color(0xFF162236), RoundedCornerShape(6.dp))
                            .clickable { resizeModeIndex = (resizeModeIndex + 1) % resizeModes.size }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                    if (enableRemoteZapping) {
                        Text(
                            text = "ÇIKIŞ",
                            color = Color.White,
                            modifier = Modifier
                                .background(Color(0xFF1E3A5F), RoundedCornerShape(6.dp))
                                .clickable { onExitFullScreen() }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
