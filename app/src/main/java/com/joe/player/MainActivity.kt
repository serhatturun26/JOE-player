package com.joe.player

import android.app.Activity
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

enum class MediaCategory(val apiValue: String, val label: String) {
    LIVE("live", "Canlı TV"),
    VOD("movie", "Filmler"),
    SERIES("series", "Diziler");

    companion object {
        fun fromString(value: String?): MediaCategory =
            entries.firstOrNull { it.apiValue == value || it.name == value } ?: LIVE
    }
}

data class XtreamAccount(
    val serverUrl: String,
    val username: String,
    val password: String
) {
    val cleanBaseUrl: String
        get() = serverUrl.trim().removeSuffix("/")
}

data class LiveStream(
    val stream_id: Int = 0,
    val name: String = "",
    val stream_icon: String? = null,
    val category_id: String = ""
) {
    fun buildStreamUrl(account: XtreamAccount, ext: String = "ts"): String {
        return "${account.cleanBaseUrl}/live/${account.username}/${account.password}/$stream_id.$ext"
    }
}

object XtreamApiClient {
    private val gson = Gson()

    suspend fun getLiveStreams(
        account: XtreamAccount,
        categoryKey: String = MediaCategory.LIVE.apiValue
    ): List<LiveStream> = withContext(Dispatchers.IO) {
        val category = MediaCategory.fromString(categoryKey)
        val action = when (category) {
            MediaCategory.LIVE -> "get_live_streams"
            MediaCategory.VOD -> "get_vod_streams"
            MediaCategory.SERIES -> "get_series"
        }
        val url = "${account.cleanBaseUrl}/player_api.php?username=${account.username}&password=${account.password}&action=$action"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", "JoePlayer/1.0")
        }
        try {
            val json = conn.inputStream.bufferedReader().use { it.readText() }
            val type = object : TypeToken<List<LiveStream>>() {}.type
            runCatching { gson.fromJson<List<LiveStream>>(json, type) ?: emptyList() }
                .getOrDefault(emptyList())
        } finally {
            conn.disconnect()
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                JoePlayerApp()
            }
        }
    }
}

@Composable
private fun JoePlayerApp() {
    val scope = rememberCoroutineScope()
    var serverUrl by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(MediaCategory.LIVE) }
    var activeAccount by remember { mutableStateOf<XtreamAccount?>(null) }
    var channels by remember { mutableStateOf<List<LiveStream>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var statusError by remember { mutableStateOf<String?>(null) }

    val currentAccount = activeAccount
    if (currentAccount == null) {
        LoginScreen(
            serverUrl = serverUrl,
            username = username,
            password = password,
            selectedCategory = selectedCategory,
            isLoading = isLoading,
            errorMessage = statusError,
            onServerUrlChange = { serverUrl = it },
            onUsernameChange = { username = it },
            onPasswordChange = { password = it },
            onCategoryChange = { selectedCategory = it },
            onConnect = {
                val acc = XtreamAccount(serverUrl, username, password)
                isLoading = true
                statusError = null
                scope.launch {
                    val list = runCatching {
                        XtreamApiClient.getLiveStreams(acc, selectedCategory.apiValue)
                    }.getOrElse { emptyList() }
                    isLoading = false
                    if (list.isEmpty()) {
                        statusError = "Liste alınamadı veya boş (${selectedCategory.label})."
                    } else {
                        channels = list
                        activeAccount = acc
                    }
                }
            }
        )
    } else {
        XtreamPlayerScreen(
            account = currentAccount,
            channels = channels,
            onExitToLogin = { activeAccount = null }
        )
    }
}

@Composable
private fun LoginScreen(
    serverUrl: String,
    username: String,
    password: String,
    selectedCategory: MediaCategory,
    isLoading: Boolean,
    errorMessage: String?,
    onServerUrlChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onCategoryChange: (MediaCategory) -> Unit,
    onConnect: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E0E12))
            .padding(32.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("JOE Player", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = serverUrl,
            onValueChange = onServerUrlChange,
            label = { Text("Server URL (http://...:8080)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = username,
            onValueChange = onUsernameChange,
            label = { Text("Kullanıcı Adı") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = password,
            onValueChange = onPasswordChange,
            label = { Text("Şifre") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MediaCategory.entries.forEach { cat ->
                val selected = cat == selectedCategory
                Button(onClick = { onCategoryChange(cat) }) {
                    Text(if (selected) "[${cat.label}]" else cat.label)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        if (isLoading) {
            CircularProgressIndicator()
        } else {
            Button(onClick = onConnect) {
                Text("Bağlan")
            }
        }
        errorMessage?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, color = Color(0xFFFF6B6B))
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun XtreamPlayerScreen(
    account: XtreamAccount,
    channels: List<LiveStream>,
    onExitToLogin: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity

    var currentIndex by remember { mutableIntStateOf(0) }
    var showChannelList by remember { mutableStateOf(true) }
    var errorText by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    DisposableEffect(Unit) {
        val window = activity?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    val exoPlayer = remember {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(10_000, 30_000, 2_500, 5_000)
            .build()
        val renderersFactory = DefaultRenderersFactory(context)
            .setEnableDecoderFallback(true)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
        val dataSourceFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(15_000)
            .setUserAgent("JoePlayer/1.0")

        ExoPlayer.Builder(context, renderersFactory)
            .setLoadControl(loadControl)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .build()
            .apply {
                playWhenReady = true
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        errorText = "Yayın hatası: ${error.errorCodeName}"
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_READY) {
                            errorText = null
                        }
                    }
                })
            }
    }

    LaunchedEffect(currentIndex, channels) {
        val channel = channels.getOrNull(currentIndex) ?: return@LaunchedEffect
        errorText = null
        exoPlayer.setMediaItem(MediaItem.fromUri(channel.buildStreamUrl(account)))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    DisposableEffect(Unit) {
        onDispose { exoPlayer.release() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onKeyEvent { event ->
                if (event.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                    when (event.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_DPAD_CENTER,
                        KeyEvent.KEYCODE_ENTER -> {
                            showChannelList = !showChannelList
                            true
                        }
                        KeyEvent.KEYCODE_BACK -> {
                            if (showChannelList) {
                                showChannelList = false
                                true
                            } else {
                                onExitToLogin()
                                true
                            }
                        }
                        else -> false
                    }
                } else false
            }
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    keepScreenOn = true
                }
            }
        )

        errorText?.let { msg ->
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(24.dp)
                    .background(Color(0xCC990000), RoundedCornerShape(8.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(msg, color = Color.White, fontSize = 14.sp)
            }
        }

        if (showChannelList && channels.isNotEmpty()) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxHeight()
                    .width(340.dp)
                    .align(Alignment.CenterStart)
                    .background(Color(0xDD111111))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(channels) { index, stream ->
                    var isFocused by remember { mutableStateOf(false) }
                    val isPlaying = index == currentIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isFocused = it.isFocused }
                            .border(
                                width = if (isFocused) 3.dp else 1.dp,
                                color = if (isFocused) Color(0xFFFFD600) else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .background(
                                color = when {
                                    isPlaying -> Color(0xFF1F4E79)
                                    isFocused -> Color(0xFF333333)
                                    else -> Color(0xFF1E1E1E)
                                },
                                shape = RoundedCornerShape(8.dp)
                            )
                            .focusable()
                            .clickable {
                                currentIndex = index
                                showChannelList = false
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${index + 1}.",
                            color = Color(0xFFFFD600),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(38.dp)
                        )
                        Text(
                            text = stream.name,
                            color = Color.White,
                            fontSize = 15.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
