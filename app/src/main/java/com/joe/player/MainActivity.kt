package com.joe.player

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.wifi.WifiManager
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewCompact
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class JoeUiPalette(
    val background: Color,
    val surface: Color,
    val card: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val borderMuted: Color,
    val accentPrimary: Color,
    val accentBright: Color,
    val liveBadge: Color
)

enum class JoeAccentTheme(
    val label: String,
    val primary: Color,
    val bright: Color
) {
    OCEAN("Okyanus", Color(0xFF0284C7), Color(0xFF38BDF8)),
    EMERALD("Zümrüt", Color(0xFF059669), Color(0xFF34D399)),
    AMBER("Kehribar", Color(0xFFD97706), Color(0xFFFBBF24))
}

object JoeColors {
    fun palette(theme: JoeAccentTheme): JoeUiPalette {
        return JoeUiPalette(
            background = Color(0xFF070B12),
            surface = Color(0xFF0D1420),
            card = Color(0xFF131D2E),
            textPrimary = Color(0xFFF8FAFC),
            textSecondary = Color(0xFF94A3B8),
            borderMuted = Color(0xFF233249),
            accentPrimary = theme.primary,
            accentBright = theme.bright,
            liveBadge = Color(0xFFE11D48)
        )
    }
}

val LocalJoePalette = androidx.compose.runtime.staticCompositionLocalOf {
    JoeColors.palette(JoeAccentTheme.OCEAN)
}

object JoeUiPrefs {
    private const val PREFS_NAME = "joe_ui_prefs"
    private const val KEY_THEME = "accent_theme"
    private const val KEY_COMPACT = "compact_list"
    private const val KEY_RESIZE = "default_resize_mode"
    private const val KEY_MINI_PREVIEW = "live_mini_preview"
    private const val KEY_SHOW_MOVIES = "show_movies_on_screen"
    private const val KEY_POSTER_COLUMNS = "poster_grid_columns"

    fun loadTheme(context: Context): JoeAccentTheme {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_THEME, JoeAccentTheme.OCEAN.name)
            .orEmpty()
        return runCatching { JoeAccentTheme.valueOf(raw) }.getOrDefault(JoeAccentTheme.OCEAN)
    }

    fun saveTheme(context: Context, theme: JoeAccentTheme) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME, theme.name)
            .apply()
    }

    fun loadCompactList(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_COMPACT, false)
    }

    fun saveCompactList(context: Context, value: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_COMPACT, value)
            .apply()
    }

    fun loadDefaultResizeModeIndex(context: Context): Int {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_RESIZE, 1)
            .coerceIn(0, 2)
    }

    fun saveDefaultResizeModeIndex(context: Context, index: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_RESIZE, index.coerceIn(0, 2))
            .apply()
    }

    fun loadLiveMiniPreview(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_MINI_PREVIEW, true)
    }

    fun saveLiveMiniPreview(context: Context, value: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_MINI_PREVIEW, value)
            .apply()
    }

    fun loadShowMoviesOnScreen(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SHOW_MOVIES, true)
    }

    fun saveShowMoviesOnScreen(context: Context, value: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SHOW_MOVIES, value)
            .apply()
    }

    fun loadPosterGridColumns(context: Context): Int {
        val saved = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_POSTER_COLUMNS, 4)
        return if (saved == 6) 6 else 4
    }

    fun savePosterGridColumns(context: Context, columns: Int) {
        val normalized = if (columns == 6) 6 else 4
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_POSTER_COLUMNS, normalized)
            .apply()
    }
}

private fun Modifier.tvFocusableCard(
    onClick: () -> Unit,
    shape: Shape = RoundedCornerShape(10.dp),
    baseColor: Color? = null,
    selectedColor: Color? = null
): Modifier = composed {
    val pal = LocalJoePalette.current
    var focused by remember { mutableStateOf(false) }
    val resolvedBase = baseColor ?: pal.card
    val bg = when {
        focused -> pal.accentPrimary
        selectedColor != null -> selectedColor
        else -> resolvedBase
    }
    val borderCol = when {
        focused -> pal.accentBright
        selectedColor != null -> pal.accentBright.copy(alpha = 0.65f)
        else -> pal.borderMuted.copy(alpha = 0.45f)
    }
    this
        .clip(shape)
        .background(bg)
        .border(
            width = if (focused) 2.dp else 1.dp,
            color = borderCol,
            shape = shape
        )
        .onFocusChanged { focused = it.isFocused }
        .focusable()
        .clickable(onClick = onClick)
}

object JoeOfflineQrGenerator {
    fun generateBitmap(content: String, size: Int = 512): Bitmap? {
        if (content.isBlank() || size <= 0) return null
        return runCatching {
            val matrix = buildSimpleQrMatrix(content)
            val n = matrix.size
            val quietZone = 2
            val totalCells = n + quietZone * 2
            val scale = (size / totalCells).coerceAtLeast(1)
            val actualSize = totalCells * scale
            val bmp = Bitmap.createBitmap(actualSize, actualSize, Bitmap.Config.ARGB_8888)
            for (y in 0 until actualSize) {
                val cellY = (y / scale) - quietZone
                for (x in 0 until actualSize) {
                    val cellX = (x / scale) - quietZone
                    val isDark = if (cellX in 0 until n && cellY in 0 until n) {
                        matrix[cellY][cellX]
                    } else {
                        false
                    }
                    bmp.setPixel(
                        x,
                        y,
                        if (isDark) android.graphics.Color.BLACK else android.graphics.Color.WHITE
                    )
                }
            }
            bmp
        }.getOrNull()
    }

    private fun buildSimpleQrMatrix(text: String): Array<BooleanArray> {
        val size = 29
        val grid = Array(size) { BooleanArray(size) }
        val reserved = Array(size) { BooleanArray(size) }

        fun drawFinder(top: Int, left: Int) {
            for (r in -1..7) {
                for (c in -1..7) {
                    val rr = top + r
                    val cc = left + c
                    if (rr in 0 until size && cc in 0 until size) {
                        reserved[rr][cc] = true
                        val inOuter = r in 0..6 && c in 0..6
                        val border = r == 0 || r == 6 || c == 0 || c == 6
                        val center = r in 2..4 && c in 2..4
                        grid[rr][cc] = inOuter && (border || center)
                    }
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(0, size - 7)
        drawFinder(size - 7, 0)

        for (i in 8 until size - 8) {
            val timingBit = i % 2 == 0
            grid[6][i] = timingBit
            reserved[6][i] = true
            grid[i][6] = timingBit
            reserved[i][6] = true
        }

        val payloadBytes = text.toByteArray(StandardCharsets.UTF_8)
        val bits = ArrayList<Boolean>(payloadBytes.size * 8 + 32)
        for (i in 11 downTo 0) {
            bits.add(((payloadBytes.size) shr i) and 1 == 1)
        }
        for (b in payloadBytes) {
            val v = b.toInt() and 0xFF
            for (i in 7 downTo 0) {
                bits.add(((v shr i) and 1) == 1)
            }
        }
        var hash = 0x5A37C19F
        for (b in payloadBytes) {
            hash = (hash * 31) xor (b.toInt() and 0xFF)
        }
        for (i in 31 downTo 0) {
            bits.add(((hash ushr i) and 1) == 1)
        }

        var bitIdx = 0
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (!reserved[r][c]) {
                    val dataBit = if (bitIdx < bits.size) {
                        bits[bitIdx++]
                    } else {
                        ((r * 7 + c * 13 + bitIdx) % 3) == 0
                    }
                    val checker = ((r + c) % 2) == 0
                    grid[r][c] = dataBit xor checker
                }
            }
        }
        return grid
    }
}

private object JoePosterMemoryCache {
    private val cache = ConcurrentHashMap<String, Bitmap>()
    private val failedUrls = ConcurrentHashMap.newKeySet<String>()

    fun normalizeUrl(raw: String): String {
        val cleaned = raw.trim().replace("\\/", "/").replace(" ", "%20")
        if (cleaned.isEmpty() || cleaned.equals("null", ignoreCase = true) || cleaned.equals("n/a", ignoreCase = true)) {
            return ""
        }
        return when {
            cleaned.startsWith("http://", ignoreCase = true) || cleaned.startsWith("https://", ignoreCase = true) -> cleaned
            cleaned.startsWith("//") -> "https:$cleaned"
            else -> ""
        }
    }

    fun get(url: String): Bitmap? = cache[url]

    fun isFailed(url: String): Boolean = failedUrls.contains(url)

    fun markFailed(url: String) {
        if (failedUrls.size > 1200) {
            failedUrls.clear()
        }
        failedUrls.add(url)
    }

    fun put(url: String, bitmap: Bitmap) {
        if (cache.size > 200) {
            cache.clear()
        }
        cache[url] = bitmap
    }

    fun rootOriginFor(urlString: String): String {
        return runCatching {
            val u = URL(urlString)
            val portPart = if (u.port in 1..65535) ":${u.port}" else ""
            "${u.protocol}://${u.host}$portPart/"
        }.getOrDefault(urlString)
    }

    fun diskFile(context: Context, url: String): File {
        val digest = MessageDigest.getInstance("MD5").digest(url.toByteArray(StandardCharsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        val dir = File(context.cacheDir, "joe_posters").apply { mkdirs() }
        return File(dir, "$hex.img")
    }
}

@Composable
private fun JoeNetworkPoster(
    url: String,
    modifier: Modifier = Modifier,
    fallbackTitle: String = "",
    fallbackIcon: ImageVector = Icons.Rounded.Movie
) {
    val pal = LocalJoePalette.current
    val context = LocalContext.current
    val trimmed = remember(url) { JoePosterMemoryCache.normalizeUrl(url) }
    var bitmap by remember(trimmed) {
        mutableStateOf(if (trimmed.isNotEmpty()) JoePosterMemoryCache.get(trimmed) else null)
    }

    LaunchedEffect(trimmed) {
        if (trimmed.isEmpty() || bitmap != null || JoePosterMemoryCache.isFailed(trimmed)) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            val cacheFile = JoePosterMemoryCache.diskFile(context, trimmed)
            if (cacheFile.exists() && cacheFile.length() > 0L) {
                val diskBmp = runCatching {
                    BitmapFactory.decodeFile(cacheFile.absolutePath)
                }.getOrNull()
                if (diskBmp != null && diskBmp.width > 1 && diskBmp.height > 1) {
                    return@withContext diskBmp
                } else {
                    runCatching { cacheFile.delete() }
                }
            }

            val candidates = if (trimmed.startsWith("http://", ignoreCase = true)) {
                listOf("https://" + trimmed.removePrefix("http://"), trimmed)
            } else {
                listOf(trimmed)
            }

            for (candidate in candidates) {
                val bmp = runCatching {
                    val origin = JoePosterMemoryCache.rootOriginFor(candidate)
                    val conn = (URL(candidate).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 5000
                        readTimeout = 6500
                        instanceFollowRedirects = true
                        setRequestProperty(
                            "User-Agent",
                            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
                        )
                        setRequestProperty("Referer", origin)
                        setRequestProperty("Accept", "image/webp,image/apng,image/jpeg,image/png,image/*,*/*;q=0.8")
                    }
                    if (conn.responseCode !in 200..299) return@runCatching null
                    val rawBytes = conn.inputStream.use { it.readBytes() }
                    if (rawBytes.size < 128) return@runCatching null
                    val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                    if (decoded != null && decoded.width > 1 && decoded.height > 1) {
                        runCatching { cacheFile.writeBytes(rawBytes) }
                        decoded
                    } else {
                        null
                    }
                }.getOrNull()
                if (bmp != null) return@withContext bmp
            }
            null
        }
        if (loaded != null) {
            JoePosterMemoryCache.put(trimmed, loaded)
            bitmap = loaded
        } else if (trimmed.isNotEmpty()) {
            JoePosterMemoryCache.markFailed(trimmed)
        }
    }

    Box(
        modifier = modifier.background(pal.card),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val shortLabel = remember(fallbackTitle) {
                fallbackTitle.trim()
                    .split(Regex("""\s+"""))
                    .filter { it.isNotBlank() && !it.startsWith("202") && !it.startsWith("19") }
                    .take(2)
                    .joinToString(" ")
                    .take(14)
            }
            Column(
                modifier = Modifier.padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = fallbackIcon,
                    contentDescription = null,
                    tint = pal.accentBright.copy(alpha = 0.7f),
                    modifier = Modifier.size(22.dp)
                )
                if (shortLabel.isNotBlank()) {
                    Text(
                        text = shortLabel,
                        color = pal.textSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

object JoeLocalIpHelper {
    @Suppress("DEPRECATION")
    fun detectLocalIp(context: Context): String? {
        runCatching {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val wifiIpInt = wifiManager?.connectionInfo?.ipAddress ?: 0
            if (wifiIpInt != 0) {
                val ip = String.format(
                    Locale.ROOT,
                    "%d.%d.%d.%d",
                    wifiIpInt and 0xff,
                    (wifiIpInt shr 8) and 0xff,
                    (wifiIpInt shr 16) and 0xff,
                    (wifiIpInt shr 24) and 0xff
                )
                if (!ip.startsWith("127.") && ip != "0.0.0.0") {
                    return ip
                }
            }
        }
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching null
            for (intf in interfaces) {
                if (!intf.isUp || intf.isLoopback) continue
                for (addr in intf.inetAddresses) {
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        val host = addr.hostAddress.orEmpty()
                        if (host.isNotBlank() && !host.startsWith("127.")) {
                            return@runCatching host
                        }
                    }
                }
            }
            null
        }.getOrNull()
    }
}

data class RemotePlaylistPayload(
    val name: String,
    val type: PlaylistType,
    val serverUrl: String,
    val username: String = "",
    val password: String = ""
)

class JoeRemoteUploadServer(
    private val context: Context,
    private val port: Int = 8765,
    private val onPlaylistReceived: (RemotePlaylistPayload) -> Unit
) {
    private var serverSocket: ServerSocket? = null
    @Volatile
    private var running = false
    private var thread: Thread? = null

    fun start() {
        if (running) return
        running = true
        thread = Thread({
            try {
                val socket = ServerSocket(port).apply { reuseAddress = true }
                serverSocket = socket
                while (running && !socket.isClosed) {
                    val client = try {
                        socket.accept()
                    } catch (_: Exception) {
                        break
                    }
                    Thread({ handleClient(client) }, "JoeQrClient").start()
                }
            } catch (_: Exception) {
            } finally {
                running = false
            }
        }, "JoeQrServer").apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running = false
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private fun handleClient(client: Socket) {
        client.use { sock ->
            sock.soTimeout = 10000
            val input = sock.getInputStream()
            val out = sock.getOutputStream()

            val headerData = readHttpHeaders(input) ?: return
            val headerText = String(headerData, StandardCharsets.ISO_8859_1)
            val lines = headerText.split("\r\n")
            val requestLine = lines.firstOrNull().orEmpty()
            val parts = requestLine.split(" ")
            val method = parts.getOrNull(0).orEmpty().uppercase(Locale.ROOT)
            val rawPath = parts.getOrNull(1).orEmpty().substringBefore("?")

            val contentLength = lines.firstOrNull {
                it.startsWith("Content-Length:", ignoreCase = true)
            }?.substringAfter(":")?.trim()?.toIntOrNull() ?: 0

            val bodyBytes = if (contentLength > 0 && contentLength <= 20 * 1024 * 1024) {
                readExactBytes(input, contentLength)
            } else {
                ByteArray(0)
            }

            if (method == "GET" && (rawPath == "/" || rawPath.isBlank())) {
                sendHtmlResponse(out, buildUploadPageHtml())
                return
            }

            if (method == "POST" && rawPath == "/upload") {
                val contentType = lines.firstOrNull {
                    it.startsWith("Content-Type:", ignoreCase = true)
                }.orEmpty()

                val payload = parseUploadPayload(contentType, bodyBytes)
                if (payload == null) {
                    sendHtmlResponse(
                        out,
                        buildResultPageHtml(
                            ok = false
