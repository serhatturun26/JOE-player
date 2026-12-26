package com.st.player.ui

import android.net.Uri
import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay

@Composable
fun VideoPlayer(
    streamUrl: String,
    title: String,
    epgSubtitle: String,
    channelNumber: Int?,
    isLiveStream: Boolean,
    initialPositionMs: Long = 0L,
    onSavePosition: (Long) -> Unit = {},
    enableRemoteZapping: Boolean = false,
    showOsdInitially: Boolean = false,
    onZapPrev: () -> Unit = {},
    onZapNext: () -> Unit = {},
    onSelectChannelNumber: (Int) -> Unit = {},
    onExitFullScreen: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var showOsd by remember(streamUrl, showOsdInitially) { mutableStateOf(showOsdInitially) }
    var playbackError by remember(streamUrl) { mutableStateOf<String?>(null) }
    var digitBuffer by remember { mutableStateOf("") }
    var retryNonce by remember { mutableIntStateOf(0) }

    val exoPlayer = remember(context) {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                3_000,
                25_000,
                1_500,
                2_500
            )
            .build()

        ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
            .build().apply {
                playWhenReady = true
                videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
            }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                playbackError = error.localizedMessage ?: "Yayın oynatılamadı"
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    playbackError = null
                }
            }
        }
        exoPlayer.addListener(listener)

        onDispose {
            if (!isLiveStream && exoPlayer.currentPosition > 0L) {
                onSavePosition(exoPlayer.currentPosition)
            }
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(streamUrl, retryNonce) {
        if (streamUrl.isBlank()) return@LaunchedEffect
        playbackError = null
        val mediaItem = MediaItem.fromUri(Uri.parse(streamUrl.trim()))
        exoPlayer.setMediaItem(mediaItem)
        exoPlayer.prepare()
        if (!isLiveStream && initialPositionMs > 0L) {
            exoPlayer.seekTo(initialPositionMs)
        }
        exoPlayer.playWhenReady = true
    }

    LaunchedEffect(showOsd, enableRemoteZapping) {
        if (showOsd && enableRemoteZapping) {
            delay(4_000L)
            showOsd = false
        }
    }

    LaunchedEffect(digitBuffer) {
        if (digitBuffer.isNotEmpty()) {
            delay(1_500L)
            val num = digitBuffer.toIntOrNull()
            digitBuffer = ""
            if (num != null && num > 0) {
                onSelectChannelNumber(num)
                showOsd = true
            }
        }
    }

    LaunchedEffect(isLiveStream, exoPlayer) {
        if (!isLiveStream) {
            while (true) {
                delay(10_000L)
                val pos = exoPlayer.currentPosition
                if (pos > 0L) {
                    onSavePosition(pos)
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusable()
            .onKeyEvent { event ->
                val native = event.nativeKeyEvent
                if (native.action != KeyEvent.ACTION_DOWN) return@onKeyEvent false

                when (native.keyCode) {
                    KeyEvent.KEYCODE_DPAD_UP,
                    KeyEvent.KEYCODE_CHANNEL_UP -> {
                        if (enableRemoteZapping) {
                            onZapNext()
                            showOsd = true
                            true
                        } else false
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN,
                    KeyEvent.KEYCODE_CHANNEL_DOWN -> {
                        if (enableRemoteZapping) {
                            onZapPrev()
                            showOsd = true
                            true
                        } else false
                    }
                    KeyEvent.KEYCODE_DPAD_CENTER,
                    KeyEvent.KEYCODE_ENTER -> {
                        if (enableRemoteZapping) {
                            showOsd = !showOsd
                            true
                        } else false
                    }
                    KeyEvent.KEYCODE_BACK,
                    KeyEvent.KEYCODE_ESCAPE -> {
                        if (enableRemoteZapping) {
                            onExitFullScreen()
                            true
                        } else false
                    }
                    in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> {
                        if (enableRemoteZapping) {
                            val digit = (native.keyCode - KeyEvent.KEYCODE_0).toString()
                            digitBuffer = (digitBuffer + digit).takeLast(4)
                            showOsd = true
                            true
                        } else false
                    }
                    else -> false
                }
            }
            .clickable {
                if (enableRemoteZapping) {
                    showOsd = !showOsd
                }
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = !isLiveStream || !enableRemoteZapping
                    keepScreenOn = true
                }
            },
            update = { view ->
                view.player = exoPlayer
                view.useController = !isLiveStream || !enableRemoteZapping
            },
            modifier = Modifier.fillMaxSize()
        )

        if (digitBuffer.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(20.dp)
                    .background(Color(0xCC0A0F1A), RoundedCornerShape(8.dp))
                    .border(1.dp, Color(0xFF00E5FF), RoundedCornerShape(8.dp))
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = digitBuffer,
                    color = Color(0xFF00E5FF),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (showOsd && enableRemoteZapping) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color(0xD90A0F1A))
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = channelNumber?.let { "#$it  $title" } ?: title,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (epgSubtitle.isNotBlank()) {
                        Text(
                            text = epgSubtitle,
                            color = Color(0xFFFFD54F),
                            fontSize = 13.sp
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF162236), RoundedCornerShape(6.dp))
                            .border(1.dp, Color(0xFF263248), RoundedCornerShape(6.dp))
                            .clickable { retryNonce++ }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text("Yeniden Bağlan", color = Color(0xFF00E5FF), fontSize = 13.sp)
                    }
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF1E3A5F), RoundedCornerShape(6.dp))
                            .clickable { onExitFullScreen() }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text("Liste", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        val err = playbackError
        if (err != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(Color(0xE6121B2B), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFFFF6B6B), RoundedCornerShape(10.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Yayın Hatası",
                    color = Color(0xFFFF6B6B),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = err,
                    color = Color.White,
                    fontSize = 13.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF1E3A5F), RoundedCornerShape(6.dp))
                            .clickable { retryNonce++ }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text("Tekrar Dene", color = Color.White, fontSize = 13.sp)
                    }
                    if (enableRemoteZapping) {
                        Box(
                            modifier = Modifier
                                .background(Color(0xFF162236), RoundedCornerShape(6.dp))
                                .clickable { onExitFullScreen() }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text("Kapat", color = Color(0xFF00E5FF), fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}
