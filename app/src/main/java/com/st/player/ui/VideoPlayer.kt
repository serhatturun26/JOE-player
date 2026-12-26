package com.st.player.ui

import android.net.Uri
import android.view.KeyEvent
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay

private data class TrackOption(
    val label: String,
    val language: String?,
    val override: TrackSelectionOverride?
)

private fun mapPlaybackError(error: PlaybackException): String = when (error.errorCode) {
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> "Ağ bağlantısı zaman aşımına uğradı"
    PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
    PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE -> "Sunucu yayını reddetti veya yanıt geçersiz"
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
    PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED -> "Yayın formatı okunamadı"
    PlaybackException.ERROR_CODE_DECODING_FAILED,
    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED -> "Video/Ses çözücü başlatılamadı"
    else -> error.errorCodeName
}

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayer(
    streamUrl: String,
    title: String = "",
    epgSubtitle: String = "",
    channelNumber: Int? = null,
    isLiveStream: Boolean = true,
    initialPositionMs: Long = 0L,
    onSavePosition: (Long) -> Unit = {},
    enableRemoteZapping: Boolean = false,
    showOsdInitially: Boolean = true,
    onZapPrev: () -> Unit = {},
    onZapNext: () -> Unit = {},
    onSelectChannelNumber: (Int) -> Unit = {},
    onExitFullScreen: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentOnSavePosition by rememberUpdatedState(onSavePosition)
    val currentIsLiveStream by rememberUpdatedState(isLiveStream)

    var showOsd by remember(streamUrl, title, showOsdInitially) {
        mutableStateOf(showOsdInitially && title.isNotEmpty())
    }
    var playbackError by remember(streamUrl) { mutableStateOf<String?>(null) }
    var autoRetryCount by remember(streamUrl) { mutableIntStateOf(0) }
    var retryNonce by remember(streamUrl) { mutableIntStateOf(0) }
    var isRetrying by remember(streamUrl) { mutableStateOf(false) }
    var resizeModeIndex by rememberSaveable { mutableIntStateOf(0) }

    var digitBuffer by remember { mutableStateOf("") }
    var audioOptions by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var audioIndex by remember { mutableIntStateOf(0) }
    var preferredAudioLang by rememberSaveable { mutableStateOf<String?>(null) }
    var subtitlesEnabled by rememberSaveable { mutableStateOf(true) }

    val sleepMinutesOptions = remember { listOf(0, 15, 30, 60, 90) }
    var sleepOptionIndex by remember { mutableIntStateOf(0) }
    var remainingSleepSeconds by remember { mutableIntStateOf(0) }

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

    fun applyAudioSelection(option: TrackOption, index: Int) {
        audioIndex = index
        preferredAudioLang = option.language
        val builder = exoPlayer.trackSelectionParameters.buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
        if (option.override != null) {
            builder.addOverride(option.override)
        }
        exoPlayer.trackSelectionParameters = builder.build()
    }

    fun rebuildAudioOptions(tracks: Tracks) {
        val list = mutableListOf(TrackOption("Otomatik", null, null))
        var idx = 1
        var matchedIndex = 0
        tracks.groups.forEach { group ->
            if (group.type == C.TRACK_TYPE_AUDIO && group.isSupported) {
                for (i in 0 until group.length) {
                    val fmt = group.getTrackFormat(i)
                    val lang = fmt.language?.takeIf { it.isNotBlank() }
                    val label = fmt.label?.takeIf { it.isNotBlank() }?.let {
                        "${lang ?: "Ses $idx"} ($it)"
                    } ?: (lang ?: "Ses $idx")
                    val option = TrackOption(label, lang, TrackSelectionOverride(group.mediaTrackGroup, i))
                    list.add(option)
                    if (matchedIndex == 0 && preferredAudioLang != null && lang.equals(preferredAudioLang, ignoreCase = true)) {
                        matchedIndex = idx
                    }
                    idx++
                }
            }
        }
        audioOptions = list
        if (matchedIndex > 0) {
            applyAudioSelection(list[matchedIndex], matchedIndex)
        } else {
            audioIndex = 0
        }
    }

    DisposableEffect(exoPlayer, streamUrl) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                playbackError = mapPlaybackError(error)
                if (currentIsLiveStream && autoRetryCount < 3) {
                    isRetrying = true
                } else {
                    isRetrying = false
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_READY -> {
                        playbackError = null
                        isRetrying = false
                        autoRetryCount = 0
                    }
                    Player.STATE_ENDED -> {
                        if (!currentIsLiveStream) {
                            currentOnSavePosition(0L)
                        }
                    }
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                rebuildAudioOptions(tracks)
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            if (!currentIsLiveStream && exoPlayer.currentPosition > 0L) {
                currentOnSavePosition(exoPlayer.currentPosition)
            }
            exoPlayer.removeListener(listener)
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer.stop()
            exoPlayer.release()
        }
    }

    LaunchedEffect(isRetrying, streamUrl) {
        if (isRetrying && currentIsLiveStream && autoRetryCount < 3) {
            val backoffMs = listOf(1_500L, 3_000L, 6_000L).getOrElse(autoRetryCount) { 6_000L }
            delay(backoffMs)
            autoRetryCount++
            retryNonce++
        }
    }

    LaunchedEffect(streamUrl, retryNonce) {
        if (streamUrl.isNotEmpty()) {
            playbackError = null
            isRetrying = false
            audioIndex = 0
            exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(streamUrl)))
            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subtitlesEnabled)
                .build()
            if (!isLiveStream && initialPositionMs > 10_000L && retryNonce == 0) {
                exoPlayer.seekTo(initialPositionMs)
            }
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
            if (showOsdInitially && title.isNotEmpty()) {
                showOsd = true
            }
        }
    }

    LaunchedEffect(streamUrl, isLiveStream) {
        if (!isLiveStream && streamUrl.isNotEmpty()) {
            while (true) {
                delay(15_000L)
                if (exoPlayer.currentPosition > 0L) {
                    currentOnSavePosition(exoPlayer.currentPosition)
                }
            }
        }
    }

    LaunchedEffect(remainingSleepSeconds) {
        if (remainingSleepSeconds > 0) {
            delay(1_000L)
            remainingSleepSeconds -= 1
            if (remainingSleepSeconds == 0) {
                exoPlayer.pause()
                sleepOptionIndex = 0
            }
        }
    }

    LaunchedEffect(showOsd, streamUrl) {
        if (showOsd) {
            delay(5000)
            showOsd = false
        }
    }

    LaunchedEffect(digitBuffer) {
        if (digitBuffer.isNotEmpty()) {
            delay(1600)
            val num = digitBuffer.toIntOrNull()
            digitBuffer = ""
            if (num != null && enableRemoteZapping) {
                onSelectChannelNumber(num)
            }
        }
    }

    fun cycleAudioTrack() {
        if (audioOptions.size <= 1) return
        val next = (audioIndex + 1) % audioOptions.size
        applyAudioSelection(audioOptions[next], next)
    }

    fun toggleSubtitles() {
        subtitlesEnabled = !subtitlesEnabled
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subtitlesEnabled)
            .build()
    }

    fun cycleSleepTimer() {
        sleepOptionIndex = (sleepOptionIndex + 1) % sleepMinutesOptions.size
        val mins = sleepMinutesOptions[sleepOptionIndex]
        remainingSleepSeconds = mins * 60
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { event ->
                if (event.nativeKeyEvent.action != KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                val code = event.nativeKeyEvent.keyCode
                if (code in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 && enableRemoteZapping) {
                    val digit = code - KeyEvent.KEYCODE_0
                    digitBuffer = (digitBuffer + digit.toString()).takeLast(4)
                    return@onPreviewKeyEvent true
                }
                when (code) {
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

        if (digitBuffer.isNotEmpty()) {
            Text(
                text = "Kanal: $digitBuffer",
                color = Color(0xFF00E5FF),
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(24.dp)
                    .background(Color(0xCC0A0F1A), RoundedCornerShape(8.dp))
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            )
        }

        if (playbackError != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(Color(0xDD101828), RoundedCornerShape(8.dp))
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isRetrying) {
                        "$playbackError • Yeniden deneniyor (${autoRetryCount + 1}/3)"
                    } else {
                        "Yayın hatası: $playbackError"
                    },
                    color = if (isRetrying) Color(0xFFFFD54F) else Color(0xFFFF6B6B),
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
                        .clickable {
                            autoRetryCount = 0
                            isRetrying = false
                            retryNonce++
                        }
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
                    val sleepText = if (remainingSleepSeconds > 0) {
                        " • Uyku: ${remainingSleepSeconds / 60}dk"
                    } else ""
                    Text(
                        text = if (enableRemoteZapping) {
                            "0-9: Kanal • Yukarı/Aşağı: Zap • Geri: Liste$sleepText"
                        } else {
                            "Tam ekran için OK/Tıkla$sleepText"
                        },
                        color = Color(0xFF00E5FF),
                        fontSize = 12.sp
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val audioLabel = audioOptions.getOrNull(audioIndex)?.label ?: "Ses"
                    Text(
                        text = "SES: $audioLabel",
                        color = Color.White,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .background(Color(0xFF162236), RoundedCornerShape(6.dp))
                            .clickable { cycleAudioTrack() }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                    Text(
                        text = if (subtitlesEnabled) "ALTYAZI: AÇIK" else "ALTYAZI: KAPALI",
                        color = Color.White,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .background(Color(0xFF162236), RoundedCornerShape(6.dp))
                            .clickable { toggleSubtitles() }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                    val timerLabel = if (remainingSleepSeconds > 0) {
                        "UYKU: ${remainingSleepSeconds / 60}dk"
                    } else "UYKU: KAPALI"
                    Text(
                        text = timerLabel,
                        color = Color(0xFFFFD54F),
                        fontSize = 12.sp,
                        modifier = Modifier
                            .background(Color(0xFF162236), RoundedCornerShape(6.dp))
                            .clickable { cycleSleepTimer() }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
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
