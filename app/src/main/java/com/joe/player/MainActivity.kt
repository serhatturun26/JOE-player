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
                            ok = false,
                            message = "Eksik bilgi gönderildi. Xtream için sunucu, kullanıcı ve şifre; M3U için bağlantı veya .m3u/.m3u8 dosyası seçin."
                        )
                    )
                    return
                }

                onPlaylistReceived(payload)
                sendHtmlResponse(
                    out,
                    buildResultPageHtml(
                        ok = true,
                        message = "\"${payload.name}\" cihazdaki JOE Player'a gönderildi ve yükleniyor!"
                    )
                )
                return
            }

            sendNotFound(out)
        }
    }

    private fun readHttpHeaders(input: InputStream): ByteArray? {
        val buf = ByteArrayOutputStream()
        val window = ByteArray(4)
        var matched = 0
        while (buf.size() < 32768) {
            val b = input.read()
            if (b == -1) {
                return if (buf.size() > 0) buf.toByteArray() else null
            }
            buf.write(b)
            window[matched % 4] = b.toByte()
            matched++
            if (matched >= 4) {
                val i = matched - 4
                if (window[i % 4] == '\r'.code.toByte() &&
                    window[(i + 1) % 4] == '\n'.code.toByte() &&
                    window[(i + 2) % 4] == '\r'.code.toByte() &&
                    window[(i + 3) % 4] == '\n'.code.toByte()
                ) {
                    return buf.toByteArray()
                }
            }
        }
        return buf.toByteArray()
    }

    private fun readExactBytes(input: InputStream, length: Int): ByteArray {
        val out = ByteArray(length)
        var total = 0
        while (total < length) {
            val read = input.read(out, total, length - total)
            if (read <= 0) break
            total += read
        }
        return out.copyOf(total)
    }

    private fun parseUploadPayload(contentType: String, bodyBytes: ByteArray): RemotePlaylistPayload? {
        if (contentType.contains("multipart/form-data", ignoreCase = true)) {
            val boundary = Regex("""boundary=([^;\s]+)""", RegexOption.IGNORE_CASE)
                .find(contentType)?.groupValues?.getOrNull(1)?.trim('"')
                ?: return null
            return parseMultipart(boundary, bodyBytes)
        }

        val formString = String(bodyBytes, StandardCharsets.UTF_8)
        val params = mutableMapOf<String, String>()
        formString.split("&").forEach { pair ->
            if (pair.isNotEmpty()) {
                val idx = pair.indexOf('=')
                if (idx > 0) {
                    val k = URLDecoder.decode(pair.substring(0, idx), "UTF-8")
                    val v = URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
                    params[k] = v
                }
            }
        }
        return buildPayloadFromFields(
            mode = params["mode"].orEmpty(),
            name = params["name"].orEmpty(),
            xtreamUrl = params["xtreamUrl"].orEmpty(),
            username = params["username"].orEmpty(),
            password = params["password"].orEmpty(),
            m3uUrl = params["m3uUrl"].orEmpty(),
            fileContent = "",
            fileName = ""
        )
    }

    private fun parseMultipart(boundary: String, bodyBytes: ByteArray): RemotePlaylistPayload? {
        val fields = mutableMapOf<String, String>()
        var uploadedFileName = ""
        var uploadedFileBytes: ByteArray? = null

        val boundaryBytes = "--$boundary".toByteArray(StandardCharsets.ISO_8859_1)
        val positions = findAllByteSequences(bodyBytes, boundaryBytes)
        for (i in 0 until positions.size - 1) {
            val partStart = positions[i] + boundaryBytes.size
            val partEnd = positions[i + 1]
            if (partEnd <= partStart) continue

            var sliceStart = partStart
            if (sliceStart + 1 < bodyBytes.size &&
                bodyBytes[sliceStart] == '\r'.code.toByte() &&
                bodyBytes[sliceStart + 1] == '\n'.code.toByte()
            ) {
                sliceStart += 2
            }

            var sliceEnd = partEnd
            if (sliceEnd - 2 >= sliceStart &&
                bodyBytes[sliceEnd - 2] == '\r'.code.toByte() &&
                bodyBytes[sliceEnd - 1] == '\n'.code.toByte()
            ) {
                sliceEnd -= 2
            }

            val part = bodyBytes.copyOfRange(sliceStart, sliceEnd)
            val sepIdx = indexOfDoubleCrlf(part)
            if (sepIdx < 0) continue

            val partHeaders = String(part.copyOfRange(0, sepIdx), StandardCharsets.ISO_8859_1)
            val partBody = part.copyOfRange(sepIdx + 4, part.size)

            val nameMatch = Regex("""name="([^"]*)"""").find(partHeaders)
            val fieldName = nameMatch?.groupValues?.getOrNull(1).orEmpty()
            val fileMatch = Regex("""filename="([^"]*)"""").find(partHeaders)
            val fileName = fileMatch?.groupValues?.getOrNull(1).orEmpty()

            if (fileName.isNotBlank() && partBody.isNotEmpty()) {
                uploadedFileName = fileName
                uploadedFileBytes = partBody
            } else if (fieldName.isNotBlank()) {
                fields[fieldName] = String(partBody, StandardCharsets.UTF_8).trim()
            }
        }

        val fileText = uploadedFileBytes?.let { String(it, StandardCharsets.UTF_8) }.orEmpty()
        return buildPayloadFromFields(
            mode = fields["mode"].orEmpty(),
            name = fields["name"].orEmpty(),
            xtreamUrl = fields["xtreamUrl"].orEmpty(),
            username = fields["username"].orEmpty(),
            password = fields["password"].orEmpty(),
            m3uUrl = fields["m3uUrl"].orEmpty(),
            fileContent = fileText,
            fileName = uploadedFileName
        )
    }

    private fun buildPayloadFromFields(
        mode: String,
        name: String,
        xtreamUrl: String,
        username: String,
        password: String,
        m3uUrl: String,
        fileContent: String,
        fileName: String
    ): RemotePlaylistPayload? {
        return if (mode.equals("xtream", ignoreCase = true)) {
            if (xtreamUrl.isBlank() || username.isBlank() || password.isBlank()) return null
            RemotePlaylistPayload(
                name = name.ifBlank { "QR Xtream Liste" },
                type = PlaylistType.XTREAM,
                serverUrl = xtreamUrl.trim(),
                username = username.trim(),
                password = password.trim()
            )
        } else {
            if (fileContent.isNotBlank()) {
                val safeName = name.ifBlank {
                    fileName.substringAfterLast('/').substringAfterLast('\\').ifBlank { "QR M3U8 Dosyası" }
                }
                val localFile = File(context.cacheDir, "qr_upload_${System.currentTimeMillis()}.m3u8")
                localFile.writeText(fileContent, StandardCharsets.UTF_8)
                RemotePlaylistPayload(
                    name = safeName,
                    type = PlaylistType.M3U,
                    serverUrl = localFile.absolutePath
                )
            } else if (m3uUrl.isNotBlank()) {
                RemotePlaylistPayload(
                    name = name.ifBlank { "QR M3U8 Liste" },
                    type = PlaylistType.M3U,
                    serverUrl = m3uUrl.trim()
                )
            } else {
                null
            }
        }
    }

    private fun findAllByteSequences(haystack: ByteArray, needle: ByteArray): List<Int> {
        val indices = mutableListOf<Int>()
        if (needle.isEmpty()) return indices
        var i = 0
        while (i <= haystack.size - needle.size) {
            var matched = true
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) {
                    matched = false
                    break
                }
            }
            if (matched) {
                indices.add(i)
                i += needle.size
            } else {
                i++
            }
        }
        return indices
    }

    private fun indexOfDoubleCrlf(data: ByteArray): Int {
        for (i in 0..data.size - 4) {
            if (data[i] == '\r'.code.toByte() &&
                data[i + 1] == '\n'.code.toByte() &&
                data[i + 2] == '\r'.code.toByte() &&
                data[i + 3] == '\n'.code.toByte()
            ) {
                return i
            }
        }
        return -1
    }

    private fun sendHtmlResponse(out: OutputStream, html: String) {
        val bytes = html.toByteArray(StandardCharsets.UTF_8)
        val headers = "HTTP/1.1 200 OK\r\n" +
            "Content-Type: text/html; charset=UTF-8\r\n" +
            "Content-Length: ${bytes.size}\r\n" +
            "Connection: close\r\n\r\n"
        out.write(headers.toByteArray(StandardCharsets.ISO_8859_1))
        out.write(bytes)
        out.flush()
    }

    private fun sendNotFound(out: OutputStream) {
        val msg = "Bulunamadı".toByteArray(StandardCharsets.UTF_8)
        val headers = "HTTP/1.1 404 Not Found\r\n" +
            "Content-Type: text/plain; charset=UTF-8\r\n" +
            "Content-Length: ${msg.size}\r\n" +
            "Connection: close\r\n\r\n"
        out.write(headers.toByteArray(StandardCharsets.ISO_8859_1))
        out.write(msg)
        out.flush()
    }

    private fun buildUploadPageHtml(): String {
        return """
        <!DOCTYPE html>
        <html lang="tr">
        <head>
          <meta charset="UTF-8" />
          <meta name="viewport" content="width=device-width, initial-scale=1.0" />
          <title>JOE Player - Liste Gönder</title>
          <style>
            * { box-sizing: border-box; font-family: -apple-system, BlinkMacSystemFont, Roboto, sans-serif; }
            body { margin: 0; background: #070b12; color: #f8fafc; padding: 18px; }
            .box { max-width: 480px; margin: 0 auto; background: #111927; border-radius: 16px; padding: 20px; border: 1px solid #233249; }
            h2 { margin: 0 0 6px; color: #38bdf8; }
            p.sub { margin: 0 0 16px; color: #94a3b8; font-size: 13px; }
            .tabs { display: flex; gap: 8px; margin-bottom: 16px; }
            .tab { flex: 1; padding: 10px; border-radius: 10px; border: 1px solid #233249; background: #070b12; color: #94a3b8; font-weight: 700; cursor: pointer; }
            .tab.active { background: #00a8e8; color: #fff; border-color: #38bdf8; }
            label { display: block; font-size: 12px; color: #94a3b8; margin: 10px 0 5px; }
            input[type="text"], input[type="password"], input[type="file"] {
              width: 100%; padding: 11px 12px; border-radius: 10px; border: 1px solid #233249;
              background: #070b12; color: #f8fafc; font-size: 14px;
            }
            .btn { width: 100%; margin-top: 18px; padding: 13px; border: none; border-radius: 12px;
              background: #00a8e8; color: #fff; font-size: 15px; font-weight: 700; cursor: pointer; }
            .hint { font-size: 11px; color: #94a3b8; margin-top: 6px; }
            .hidden { display: none; }
          </style>
        </head>
        <body>
          <div class="box">
            <h2>JOE Player Uzaktan Yükleme</h2>
            <p class="sub">Xtream Codes bilgilerini veya M3U8 bağlantı/dosyanı gönder.</p>

            <div class="tabs">
              <button type="button" id="tabXtream" class="tab active" onclick="setMode('xtream')">Xtream Codes</button>
              <button type="button" id="tabM3u" class="tab" onclick="setMode('m3u')">M3U / M3U8 Dosya</button>
            </div>

            <form method="POST" action="/upload" enctype="multipart/form-data">
              <input type="hidden" id="modeInput" name="mode" value="xtream" />

              <label>Liste Adı</label>
              <input type="text" name="name" placeholder="Örn: Ev TV Listesi" />

              <div id="xtreamFields">
                <label>Sunucu URL</label>
                <input type="text" name="xtreamUrl" placeholder="http://sunucu-adresi:8080" />

                <label>Kullanıcı Adı</label>
                <input type="text" name="username" placeholder="Kullanıcı adı" />

                <label>Şifre</label>
                <input type="password" name="password" placeholder="Şifre" />
              </div>

              <div id="m3uFields" class="hidden">
                <label>M3U / M3U8 Bağlantısı (İsteğe bağlı)</label>
                <input type="text" name="m3uUrl" placeholder="https://.../liste.m3u8" />

                <label>Veya Cihazdan .m3u / .m3u8 Dosyası Seç</label>
                <input type="file" name="m3uFile" accept=".m3u,.m3u8,text/plain,application/x-mpegurl,audio/x-mpegurl,*/*" />
                <div class="hint">Dosya seçersen cihazdaki .m3u / .m3u8 içeriği doğrudan aktarılır.</div>
              </div>

              <button type="submit" class="btn">Cihaza Gönder</button>
            </form>
          </div>

          <script>
            function setMode(m) {
              document.getElementById('modeInput').value = m;
              document.getElementById('tabXtream').className = m === 'xtream' ? 'tab active' : 'tab';
              document.getElementById('tabM3u').className = m === 'm3u' ? 'tab active' : 'tab';
              document.getElementById('xtreamFields').className = m === 'xtream' ? '' : 'hidden';
              document.getElementById('m3uFields').className = m === 'm3u' ? '' : 'hidden';
            }
          </script>
        </body>
        </html>
        """.trimIndent()
    }

    private fun buildResultPageHtml(ok: Boolean, message: String): String {
        val color = if (ok) "#38bdf8" else "#ef5350"
        val title = if (ok) "Gönderildi" else "Uyarı"
        return """
        <!DOCTYPE html>
        <html lang="tr">
        <head>
          <meta charset="UTF-8" />
          <meta name="viewport" content="width=device-width, initial-scale=1.0" />
          <title>JOE Player</title>
          <style>
            body { margin: 0; background: #070b12; color: #f8fafc; font-family: sans-serif; padding: 24px; }
            .card { max-width: 460px; margin: 0 auto; background: #111927; padding: 22px; border-radius: 16px; border: 1px solid #233249; }
            h2 { color: $color; margin-top: 0; }
            a { display: inline-block; margin-top: 16px; padding: 10px 16px; background: #00a8e8; color: #fff; text-decoration: none; border-radius: 10px; font-weight: 700; }
          </style>
        </head>
        <body>
          <div class="card">
            <h2>$title</h2>
            <p>$message</p>
            <a href="/">Yeni Liste Gönder</a>
          </div>
        </body>
        </html>
        """.trimIndent()
    }
}

enum class PlaylistType(val label: String) {
    XTREAM("Xtream Codes"),
    M3U("M3U / M3U8"),
    GITHUB("GitHub Liste")
}

data class JoePlaylist(
    val id: String,
    val name: String,
    val type: PlaylistType,
    val serverUrl: String,
    val username: String = "",
    val password: String = "",
    val lastUpdated: String = ""
)

enum class MediaCategory {
    LIVE, MOVIE, SERIES, RADIO
}

data class JoeEpisodeItem(
    val id: String,
    val title: String,
    val seasonNumber: String,
    val streamUrl: String
)

data class JoeChannelItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val group: String = "Genel",
    val streamUrl: String = "",
    val category: MediaCategory = MediaCategory.LIVE,
    val isLive: Boolean = true,
    val posterUrl: String = "",
    val plot: String = "",
    val year: String = "",
    val rating: String = "",
    val genre: String = "",
    val duration: String = "",
    val director: String = "",
    val cast: String = "",
    val seriesInfoUrl: String = ""
)

object JoeCurrentCatalog2026 {
    val featuredMovies: List<JoeChannelItem> = listOf(
        JoeChannelItem(
            id = "cur26_m1",
            title = "Dune: Çöl Gezegeni Bölüm Üç",
            subtitle = "2026 • ★ 8.6 • Bilim-Kurgu, Macera",
            group = "Aralık 2026 Vizyon",
            category = MediaCategory.MOVIE,
            isLive = false,
            year = "2026",
            rating = "8.6",
            genre = "Bilim-Kurgu, Macera",
            plot = "Arrakis'teki iktidar mücadelesi ve Paul Atreides'in kaderi Aralık 2026 vizyonuyla devam ediyor."
        ),
        JoeChannelItem(
            id = "cur26_m2",
            title = "Avengers: Doomsday",
            subtitle = "2026 • ★ 8.4 • Aksiyon, Macera",
            group = "Aralık 2026 Vizyon",
            category = MediaCategory.MOVIE,
            isLive = false,
            year = "2026",
            rating = "8.4",
            genre = "Aksiyon, Macera",
            plot = "Çoklu evreni sarsan yeni tehdit karşısında kahramanlar Aralık 2026'da bir araya geliyor."
        ),
        JoeChannelItem(
            id = "cur26_m3",
            title = "Vahşi Gece 2",
            subtitle = "2026 • ★ 7.5 • Aksiyon, Komedi",
            group = "Aralık 2026 Vizyon",
            category = MediaCategory.MOVIE,
            isLive = false,
            year = "2026",
            rating = "7.5",
            genre = "Aksiyon, Komedi",
            plot = "Yılbaşı gecesi beklenmedik bir baskınla karşı karşıya kalan ekibin aksiyon dolu macerası."
        ),
        JoeChannelItem(
            id = "cur26_m4",
            title = "Örümcek-Adam: Yepyeni Bir Gün",
            subtitle = "2026 • ★ 8.1 • Aksiyon, Fantastik",
            group = "Aralık 2026 Vizyon",
            category = MediaCategory.MOVIE,
            isLive = false,
            year = "2026",
            rating = "8.1",
            genre = "Aksiyon, Fantastik",
            plot = "Peter Parker yeni bir başlangıcın eşiğinde şehri korumak için yeniden sahnede."
        ),
        JoeChannelItem(
            id = "cur26_m5",
            title = "Rafadan Tayfa: Gordion",
            subtitle = "2026 • ★ 8.0 • Animasyon, Macera",
            group = "Aralık 2026 Vizyon",
            category = MediaCategory.MOVIE,
            isLive = false,
            year = "2026",
            rating = "8.0",
            genre = "Animasyon, Macera",
            plot = "Tayfa, Gordion düğümünün izinde tarihi ve gizemli bir yolculuğa çıkıyor."
        ),
        JoeChannelItem(
            id = "cur26_m6",
            title = "Açlık Oyunları: Hasatta Gündoğumu",
            subtitle = "2026 • ★ 8.2 • Aksiyon, Macera",
            group = "Kasım 2026 Vizyon",
            category = MediaCategory.MOVIE,
            isLive = false,
            year = "2026",
            rating = "8.2",
            genre = "Aksiyon, Macera",
            plot = "Panem tarihinin dönüm noktalarından birinde geçen heyecan dolu hikâye."
        ),
        JoeChannelItem(
            id = "cur26_m7",
            title = "Aşk Tesadüfleri Sever 3",
            subtitle = "2026 • ★ 7.3 • Dram, Romantik",
            group = "Kasım 2026 Vizyon",
            category = MediaCategory.MOVIE,
            isLive = false,
            year = "2026",
            rating = "7.3",
            genre = "Dram, Romantik",
            plot = "Zaman ve tesadüflerin kesiştiği yeni bir aşk hikâyesi."
        ),
        JoeChannelItem(
            id = "cur26_m8",
            title = "Zor Baba 4",
            subtitle = "2026 • ★ 7.0 • Komedi, Aile",
            group = "Kasım 2026 Vizyon",
            category = MediaCategory.MOVIE,
            isLive = false,
            year = "2026",
            rating = "7.0",
            genre = "Komedi, Aile",
            plot = "Ailenin yeni kuşaklarıyla birlikte kahkaha dolu yeni maceralar."
        )
    )

    val featuredSeries: List<JoeChannelItem> = listOf(
        JoeChannelItem(
            id = "cur26_s1",
            title = "İlk Göktürk",
            subtitle = "2026 • ★ 8.8 • Tarih, Macera",
            group = "Aralık 2026 Diziler",
            category = MediaCategory.SERIES,
            isLive = false,
            year = "2026",
            rating = "8.8",
            genre = "Tarih, Macera",
            plot = "Göktürklerin kuruluşuna giden destansı süreci anlatan 2026 yapımı dizi."
        ),
        JoeChannelItem(
            id = "cur26_s2",
            title = "Maxton Hall - 3. Sezon",
            subtitle = "2026 • ★ 8.3 • Dram, Romantik",
            group = "Aralık 2026 Diziler",
            category = MediaCategory.SERIES,
            isLive = false,
            year = "2026",
            rating = "8.3",
            genre = "Dram, Romantik",
            plot = "Yeni ve final sezon bölümleriyle Aralık 2026'da izleyiciyle buluşuyor."
        ),
        JoeChannelItem(
            id = "cur26_s3",
            title = "Emily in Paris - 6. Sezon",
            subtitle = "2026 • ★ 7.6 • Komedi, Dram",
            group = "Aralık 2026 Diziler",
            category = MediaCategory.SERIES,
            isLive = false,
            year = "2026",
            rating = "7.6",
            genre = "Komedi, Dram",
            plot = "Paris'teki yeni gelişmeler ve final sezonu bölümleriyle yayında."
        ),
        JoeChannelItem(
            id = "cur26_s4",
            title = "Yüzüklerin Efendisi: Güç Yüzükleri - 3. Sezon",
            subtitle = "2026 • ★ 8.1 • Fantastik, Macera",
            group = "Kasım 2026 Diziler",
            category = MediaCategory.SERIES,
            isLive = false,
            year = "2026",
            rating = "8.1",
            genre = "Fantastik, Macera",
            plot = "İkinci Çağ'da Orta Dünya'daki güç dengelerini değiştiren yeni sezon."
        ),
        JoeChannelItem(
            id = "cur26_s5",
            title = "Bir Başkadır - 2. Sezon",
            subtitle = "2026 • ★ 8.9 • Dram",
            group = "Kasım 2026 Diziler",
            category = MediaCategory.SERIES,
            isLive = false,
            year = "2026",
            rating = "8.9",
            genre = "Dram",
            plot = "Farklı hayatların kesiştiği yeni bölümleriyle geri döndü."
        ),
        JoeChannelItem(
            id = "cur26_s6",
            title = "Percy Jackson and the Olympians - 3. Sezon",
            subtitle = "2026 • ★ 8.2 • Fantastik, Macera",
            group = "Kasım 2026 Diziler",
            category = MediaCategory.SERIES,
            isLive = false,
            year = "2026",
            rating = "8.2",
            genre = "Fantastik, Macera",
            plot = "Mitolojik görevler ve yeni mücadelelerle üçüncü sezon yayında."
        )
    )

    fun prioritizeRecent2026(items: List<JoeChannelItem>): List<JoeChannelItem> {
        if (items.isEmpty()) return items
        return items.sortedByDescending { item ->
            val combined = "${item.title} ${item.subtitle} ${item.group} ${item.year}".lowercase(Locale.ROOT)
            var score = 0
            if (combined.contains("2026")) score += 100
            if (combined.contains("aralık") || combined.contains("december") || combined.contains("12/2026")) score += 40
            if (combined.contains("kasım") || combined.contains("november") || combined.contains("11/2026")) score += 25
            if (combined.contains("vizyon") || combined.contains("yeni") || combined.contains("sezon")) score += 15
            score
        }
    }
}

data class JoePlaybackSession(
    val channel: JoeChannelItem,
    val streamUrl: String,
    val episodes: List<JoeEpisodeItem> = emptyList(),
    val currentEpisodeIndex: Int = -1,
    val refererUrl: String = "",
    val userAgent: String = "",
    val cookieHeader: String = "",
    val returnToBrowserOnClose: Boolean = false
)

enum class JoeTab(val label: String, val icon: ImageVector) {
    LIVE("Canlı TV", Icons.Rounded.LiveTv),
    MOVIES("Filmler", Icons.Rounded.Movie),
    SERIES("Diziler", Icons.Rounded.Tv),
    RADIO("Radio", Icons.Rounded.Radio),
    SETTINGS("Ayarlar", Icons.Rounded.Settings)
}

data class BrowserBookmark(
    val title: String,
    val url: String
)

data class BrowserHistoryEntry(
    val title: String,
    val url: String,
    val visitedAt: String
)

object JoeBrowserStorage {
    private const val PREFS_NAME = "joe_browser_prefs"
    private const val KEY_BOOKMARKS = "bookmarks_json"
    private const val KEY_HISTORY = "history_json"

    private val defaultBookmarks = listOf(
        BrowserBookmark("Google", "https://www.google.com"),
        BrowserBookmark("YouTube", "https://m.youtube.com"),
        BrowserBookmark("Canlı TV", "https://www.google.com/search?q=canli+tv+izle"),
        BrowserBookmark("Aralık 2026 Filmleri", "https://www.google.com/search?q=aralik+2026+filmleri")
    )

    fun loadBookmarks(context: Context): List<BrowserBookmark> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_BOOKMARKS, null) ?: return defaultBookmarks
        val list = mutableListOf<BrowserBookmark>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val url = obj.optString("url", "").trim()
                val title = obj.optString("title", url).trim().ifBlank { url }
                if (url.isNotEmpty()) {
                    list.add(BrowserBookmark(title = title, url = url))
                }
            }
        }
        return if (list.isEmpty()) defaultBookmarks else list
    }

    fun saveBookmarks(context: Context, bookmarks: List<BrowserBookmark>) {
        val arr = JSONArray()
        bookmarks.forEach { bm ->
            arr.put(
                JSONObject().apply {
                    put("title", bm.title)
                    put("url", bm.url)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BOOKMARKS, arr.toString())
            .apply()
    }

    fun loadHistory(context: Context): List<BrowserHistoryEntry> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        val list = mutableListOf<BrowserHistoryEntry>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val url = obj.optString("url", "").trim()
                val title = obj.optString("title", url).trim().ifBlank { url }
                val visitedAt = obj.optString("visitedAt", "")
                if (url.isNotEmpty()) {
                    list.add(BrowserHistoryEntry(title = title, url = url, visitedAt = visitedAt))
                }
            }
        }
        return list
    }

    fun saveHistory(context: Context, history: List<BrowserHistoryEntry>) {
        val arr = JSONArray()
        history.take(60).forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("title", entry.title)
                    put("url", entry.url)
                    put("visitedAt", entry.visitedAt)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_HISTORY, arr.toString())
            .apply()
    }

    fun clearHistory(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_HISTORY)
            .apply()
    }

    fun resetBookmarksToDefault(context: Context): List<BrowserBookmark> {
        saveBookmarks(context, defaultBookmarks)
        return defaultBookmarks
    }
}

object JoePlaylistStorage {
    private const val PREFS_NAME = "joe_player_prefs"
    private const val KEY_PLAYLISTS = "saved_playlists_json"
    private const val KEY_ACTIVE_ID = "active_playlist_id"
    private const val KEY_CACHE_PREFIX = "playlist_items_"

    fun loadPlaylists(context: Context): List<JoePlaylist> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_PLAYLISTS, null) ?: return emptyList()
        val result = mutableListOf<JoePlaylist>()
        try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val typeName = obj.optString("type", PlaylistType.M3U.name)
                val type = runCatching { PlaylistType.valueOf(typeName) }.getOrDefault(PlaylistType.M3U)
                result.add(
                    JoePlaylist(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        type = type,
                        serverUrl = obj.getString("serverUrl"),
                        username = obj.optString("username", ""),
                        password = obj.optString("password", ""),
                        lastUpdated = obj.optString("lastUpdated", "")
                    )
                )
            }
        } catch (_: Exception) {
        }
        return result
    }

    fun savePlaylists(context: Context, playlists: List<JoePlaylist>) {
        val array = JSONArray()
        playlists.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("name", item.name)
                put("type", item.type.name)
                put("serverUrl", item.serverUrl)
                put("username", item.username)
                put("password", item.password)
                put("lastUpdated", item.lastUpdated)
            }
            array.put(obj)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PLAYLISTS, array.toString())
            .apply()
    }

    suspend fun saveCachedItems(context: Context, playlistId: String, items: List<JoeChannelItem>) =
        withContext(Dispatchers.Default) {
            try {
                val sb = StringBuilder(items.size * 180)
                sb.append('[')
                items.forEachIndexed { idx, item ->
                    if (idx > 0) sb.append(',')
                    val obj = JSONObject().apply {
                        put("id", item.id)
                        put("title", item.title)
                        put("subtitle", item.subtitle)
                        put("group", item.group)
                        put("streamUrl", item.streamUrl)
                        put("category", item.category.name)
                        put("isLive", item.isLive)
                        put("posterUrl", item.posterUrl)
                        put("plot", item.plot)
                        put("year", item.year)
                        put("rating", item.rating)
                        put("genre", item.genre)
                        put("duration", item.duration)
                        put("director", item.director)
                        put("cast", item.cast)
                        put("seriesInfoUrl", item.seriesInfoUrl)
                    }
                    sb.append(obj.toString())
                }
                sb.append(']')
                val jsonStr = sb.toString()
                withContext(Dispatchers.IO) {
                    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        .edit()
                        .putString(KEY_CACHE_PREFIX + playlistId, jsonStr)
                        .apply()
                }
            } catch (_: OutOfMemoryError) {
            } catch (_: Exception) {
            }
        }

    suspend fun loadCachedItems(context: Context, playlistId: String): List<JoeChannelItem> =
        withContext(Dispatchers.IO) {
            val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_CACHE_PREFIX + playlistId, null) ?: return@withContext emptyList()
            withContext(Dispatchers.Default) {
                val result = mutableListOf<JoeChannelItem>()
                try {
                    val array = JSONArray(raw)
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        val catName = obj.optString("category", MediaCategory.LIVE.name)
                        val category = runCatching { MediaCategory.valueOf(catName) }.getOrDefault(MediaCategory.LIVE)
                        result.add(
                            JoeChannelItem(
                                id = obj.getString("id"),
                                title = obj.getString("title"),
                                subtitle = obj.optString("subtitle", ""),
                                group = obj.optString("group", "Genel"),
                                streamUrl = obj.optString("streamUrl", ""),
                                category = category,
                                isLive = obj.optBoolean("isLive", true),
                                posterUrl = JoePosterMemoryCache.normalizeUrl(obj.optString("posterUrl", "")),
                                plot = obj.optString("plot", ""),
                                year = obj.optString("year", ""),
                                rating = obj.optString("rating", ""),
                                genre = obj.optString("genre", ""),
                                duration = obj.optString("duration", ""),
                                director = obj.optString("director", ""),
                                cast = obj.optString("cast", ""),
                                seriesInfoUrl = obj.optString("seriesInfoUrl", "")
                            )
                        )
                    }
                } catch (_: OutOfMemoryError) {
                } catch (_: Exception) {
                }
                result
            }
        }

    fun deleteCachedItems(context: Context, playlistId: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_CACHE_PREFIX + playlistId)
            .apply()
    }

    fun getActivePlaylistId(context: Context): String? {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ACTIVE_ID, null)
    }

    fun setActivePlaylistId(context: Context, id: String?) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ACTIVE_ID, id)
            .apply()
    }
}

object JoePlaylistFetcher {
    suspend fun fetchAndParse(playlist: JoePlaylist): Result<List<JoeChannelItem>> = withContext(Dispatchers.IO) {
        try {
            val items = when (playlist.type) {
                PlaylistType.XTREAM -> fetchXtream(playlist)
                PlaylistType.M3U, PlaylistType.GITHUB -> fetchM3u(playlist.serverUrl)
            }
            if (items.isEmpty()) {
                Result.failure(Exception("Listeden içerik alınamadı. Bağlantı veya giriş bilgilerini kontrol edin."))
            } else {
                Result.success(items)
            }
        } catch (_: OutOfMemoryError) {
            Result.failure(Exception("Liste çok büyük olduğu için bellek sınırına ulaşıldı."))
        } catch (e: Exception) {
            Result.failure(Exception("Bağlantı hatası: ${e.message ?: "Bilinmeyen hata"}"))
        }
    }

    private fun resolveLocalFile(raw: String): File? {
        val trimmed = raw.trim()
        return when {
            trimmed.startsWith("file:///", ignoreCase = true) -> {
                val pathPart = URLDecoder.decode(trimmed.removePrefix("file://"), "UTF-8")
                File(pathPart)
            }
            trimmed.startsWith("file:/", ignoreCase = true) -> {
                val withoutScheme = trimmed.removePrefix("file:")
                val normalizedPath = if (withoutScheme.startsWith("/")) withoutScheme else "/$withoutScheme"
                File(URLDecoder.decode(normalizedPath, "UTF-8"))
            }
            trimmed.startsWith("/") -> File(trimmed)
            else -> null
        }
    }

    private fun normalizeBaseUrl(rawUrl: String): String {
        var url = rawUrl.trim()
        if (url.startsWith("file:", ignoreCase = true) || url.startsWith("/")) {
            return url
        }
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "http://$url"
        }
        return url.trimEnd('/')
    }

    private fun readSourceText(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        val localFile = resolveLocalFile(trimmed)
        if (localFile != null) {
            if (!localFile.exists() || !localFile.isFile) {
                throw Exception("Yerel dosya bulunamadı: ${localFile.absolutePath}")
            }
            return localFile.readText(StandardCharsets.UTF_8)
        }
        val url = normalizeBaseUrl(trimmed)
        val target = URL(url)
        val conn = (target.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 20000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "JOE-Player/1.0")
        }
        val code = conn.responseCode
        if (code !in 200..299) {
            throw Exception("HTTP $code")
        }
        return conn.inputStream.bufferedReader().use { it.readText() }
    }

    private fun downloadText(urlString: String): String {
        return readSourceText(urlString)
    }

    private fun extractField(obj: JSONObject, vararg keys: String): String {
        for (k in keys) {
            val raw = obj.opt(k)
            if (raw != null && raw != JSONObject.NULL) {
                val str = raw.toString().trim().replace("\\/", "/")
                if (str.isNotEmpty() && !str.equals("null", ignoreCase = true)) {
                    return str
                }
            }
        }
        return ""
    }

    private fun buildSubtitle(group: String, year: String, rating: String, genre: String, duration: String = ""): String {
        val meta = listOfNotNull(
            year.takeIf { it.isNotBlank() },
            rating.takeIf { it.isNotBlank() && it != "0" && it != "0.0" }?.let { "★ $it" },
            duration.takeIf { it.isNotBlank() },
            genre.takeIf { it.isNotBlank() } ?: group.takeIf { it.isNotBlank() }
        )
        return if (meta.isEmpty()) group else meta.joinToString(" • ")
    }

    private fun fetchCategoryMap(apiBase: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        runCatching {
            val text = downloadText(apiBase)
            val arr = JSONArray(text)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.optString("category_id", "")
                val name = obj.optString("category_name", "")
                if (id.isNotEmpty() && name.isNotEmpty()) {
                    map[id] = name
                }
            }
        }
        return map
    }

    private fun fetchM3u(rawUrl: String): List<JoeChannelItem> {
        val content = readSourceText(rawUrl)
        val lines = content.lines()
        val items = mutableListOf<JoeChannelItem>()

        var currentTitle = ""
        var currentGroup = "ULUSAL"
        var currentLogo = ""
        var currentYear = ""
        var currentPlot = ""

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            if (line.startsWith("#EXTINF:", ignoreCase = true)) {
                val groupMatch = Regex("""group-title="([^"]*)"""", RegexOption.IGNORE_CASE).find(line)
                currentGroup = groupMatch?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() } ?: "ULUSAL"

                val logoMatch = Regex("""tvg-logo="([^"]*)"""", RegexOption.IGNORE_CASE).find(line)
                currentLogo = JoePosterMemoryCache.normalizeUrl(logoMatch?.groupValues?.getOrNull(1).orEmpty())

                val plotMatch = Regex("""tvg-plot="([^"]*)"""", RegexOption.IGNORE_CASE).find(line)
                currentPlot = plotMatch?.groupValues?.getOrNull(1)?.trim().orEmpty()

                val commaIndex = line.lastIndexOf(',')
                currentTitle = if (commaIndex != -1 && commaIndex + 1 < line.length) {
                    line.substring(commaIndex + 1).trim()
                } else {
                    "Kanal ${items.size + 1}"
                }

                val yearMatch = Regex("""\b(19\d{2}|20\d{2})\b""").find(currentTitle)
                currentYear = yearMatch?.groupValues?.getOrNull(1).orEmpty()
            } else if (!line.startsWith("#") && (line.startsWith("http://") || line.startsWith("https://"))) {
                val lowerUrl = line.lowercase(Locale.ROOT)
                val lowerGroup = currentGroup.lowercase(Locale.ROOT)
                val category = when {
                    lowerUrl.contains("/series/") || lowerGroup.contains("dizi") || lowerGroup.contains("series") -> MediaCategory.SERIES
                    lowerUrl.contains("/movie/") || lowerUrl.endsWith(".mp4") || lowerUrl.endsWith(".mkv") || lowerUrl.endsWith(".avi") || lowerGroup.contains("film") || lowerGroup.contains("vod") || lowerGroup.contains("movie") -> MediaCategory.MOVIE
                    lowerGroup.contains("radyo") || lowerGroup.contains("radio") || lowerUrl.endsWith(".mp3") || lowerUrl.endsWith(".aac") -> MediaCategory.RADIO
                    else -> MediaCategory.LIVE
                }
                val title = currentTitle.ifBlank { "Yayın ${items.size + 1}" }
                items.add(
                    JoeChannelItem(
                        id = "${items.size}_${title.hashCode()}",
                        title = title,
                        subtitle = buildSubtitle(currentGroup, currentYear, "", currentGroup),
                        group = currentGroup,
                        streamUrl = line,
                        category = category,
                        isLive = category == MediaCategory.LIVE || category == MediaCategory.RADIO,
                        posterUrl = currentLogo,
                        plot = currentPlot,
                        year = currentYear,
                        genre = currentGroup
                    )
                )
                currentTitle = ""
                currentLogo = ""
                currentYear = ""
                currentPlot = ""
            }
        }
        return items
    }

    private fun fetchXtream(playlist: JoePlaylist): List<JoeChannelItem> {
        val baseUrl = normalizeBaseUrl(playlist.serverUrl)
        val user = URLEncoder.encode(playlist.username.trim(), "UTF-8")
        val pass = URLEncoder.encode(playlist.password.trim(), "UTF-8")
        val items = mutableListOf<JoeChannelItem>()

        val liveCategories = fetchCategoryMap("$baseUrl/player_api.php?username=$user&password=$pass&action=get_live_categories")
        val vodCategories = fetchCategoryMap("$baseUrl/player_api.php?username=$user&password=$pass&action=get_vod_categories")
        val seriesCategories = fetchCategoryMap("$baseUrl/player_api.php?username=$user&password=$pass&action=get_series_categories")

        runCatching {
            val liveJson = downloadText("$baseUrl/player_api.php?username=$user&password=$pass&action=get_live_streams")
            val array = JSONArray(liveJson)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val streamId = obj.optString("stream_id", "")
                val name = obj.optString("name", "Kanal ${i + 1}")
                val catId = obj.optString("category_id", "")
                val categoryName = obj.optString("category_name", "")
                    .ifBlank { liveCategories[catId].orEmpty() }
                    .ifBlank { "ULUSAL" }
                val icon = JoePosterMemoryCache.normalizeUrl(
                    extractField(obj, "stream_icon", "cover", "icon", "movie_image")
                )
                val lowerCat = categoryName.lowercase(Locale.ROOT)
                val lowerName = name.lowercase(Locale.ROOT)
                val isRadio = lowerCat.contains("radyo") || lowerCat.contains("radio") ||
                    lowerName.startsWith("radyo ") || lowerName.contains(" fm")
                if (streamId.isNotEmpty()) {
                    items.add(
                        JoeChannelItem(
                            id = "live_$streamId",
                            title = name,
                            subtitle = categoryName,
                            group = categoryName,
                            streamUrl = "$baseUrl/live/${playlist.username}/${playlist.password}/$streamId.m3u8",
                            category = if (isRadio) MediaCategory.RADIO else MediaCategory.LIVE,
                            isLive = true,
                            posterUrl = icon
                        )
                    )
                }
            }
        }

        runCatching {
            val vodJson = downloadText("$baseUrl/player_api.php?username=$user&password=$pass&action=get_vod_streams")
            val array = JSONArray(vodJson)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val streamId = extractField(obj, "stream_id", "id")
                val name = extractField(obj, "name", "title").ifBlank { "Film ${i + 1}" }
                val ext = extractField(obj, "container_extension").ifBlank { "mp4" }
                val catId = extractField(obj, "category_id")
                val categoryName = extractField(obj, "category_name")
                    .ifBlank { vodCategories[catId].orEmpty() }
                    .ifBlank { "Filmler" }
                val poster = JoePosterMemoryCache.normalizeUrl(
                    extractField(obj, "stream_icon", "cover", "movie_image", "cover_big", "icon")
                )
                val plot = extractField(obj, "plot", "description", "overview")
                val rawYear = extractField(obj, "releasedate", "releaseDate", "year")
                val year = rawYear.take(4).ifBlank {
                    Regex("""\b(19\d{2}|20\d{2})\b""").find(name)?.groupValues?.getOrNull(1).orEmpty()
                }
                val rating = extractField(obj, "rating", "rating_5based")
                val genre = extractField(obj, "genre").ifBlank { categoryName }
                val duration = extractField(obj, "duration", "runtime")
                val director = extractField(obj, "director")
                val cast = extractField(obj, "cast", "actors")
                if (streamId.isNotEmpty()) {
                    items.add(
                        JoeChannelItem(
                            id = "vod_$streamId",
                            title = name,
                            subtitle = buildSubtitle(categoryName, year, rating, genre, duration),
                            group = categoryName,
                            streamUrl = "$baseUrl/movie/${playlist.username}/${playlist.password}/$streamId.$ext",
                            category = MediaCategory.MOVIE,
                            isLive = false,
                            posterUrl = poster,
                            plot = plot,
                            year = year,
                            rating = rating,
                            genre = genre,
                            duration = duration,
                            director = director,
                            cast = cast
                        )
                    )
                }
            }
        }

        runCatching {
            val seriesJson = downloadText("$baseUrl/player_api.php?username=$user&password=$pass&action=get_series")
            val array = JSONArray(seriesJson)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val seriesId = extractField(obj, "series_id", "id")
                val name = extractField(obj, "name", "title").ifBlank { "Dizi ${i + 1}" }
                val catId = extractField(obj, "category_id")
                val categoryName = extractField(obj, "category_name")
                    .ifBlank { seriesCategories[catId].orEmpty() }
                    .ifBlank { "Diziler" }
                val poster = JoePosterMemoryCache.normalizeUrl(
                    extractField(obj, "cover", "stream_icon", "backdrop_path", "movie_image")
                )
                val plot = extractField(obj, "plot", "description")
                val year = extractField(obj, "releaseDate", "releasedate", "year").take(4)
                val rating = extractField(obj, "rating", "rating_5based")
                val genre = extractField(obj, "genre").ifBlank { categoryName }
                val duration = extractField(obj, "episode_run_time", "duration")
                val director = extractField(obj, "director")
                val cast = extractField(obj, "cast", "actors")
                val infoUrl = "$baseUrl/player_api.php?username=$user&password=$pass&action=get_series_info&series_id=$seriesId"
                if (seriesId.isNotEmpty()) {
                    items.add(
                        JoeChannelItem(
                            id = "series_$seriesId",
                            title = name,
                            subtitle = buildSubtitle(categoryName, year, rating, genre, duration),
                            group = categoryName,
                            streamUrl = infoUrl,
                            category = MediaCategory.SERIES,
                            isLive = false,
                            posterUrl = poster,
                            plot = plot,
                            year = year,
                            rating = rating,
                            genre = genre,
                            duration = duration,
                            director = director,
                            cast = cast,
                            seriesInfoUrl = infoUrl
                        )
                    )
                }
            }
        }

        if (items.isEmpty()) {
            return fetchM3u("$baseUrl/get.php?username=$user&password=$pass&type=m3u_plus&output=m3u8")
        }

        return items
    }

    suspend fun fetchVodDetails(
        item: JoeChannelItem,
        playlist: JoePlaylist?
    ): JoeChannelItem = withContext(Dispatchers.IO) {
        if (playlist == null || playlist.type != PlaylistType.XTREAM || !item.id.startsWith("vod_")) {
            return@withContext item
        }
        val vodId = item.id.removePrefix("vod_")
        if (vodId.isBlank()) return@withContext item

        try {
            val baseUrl = normalizeBaseUrl(playlist.serverUrl)
            val user = URLEncoder.encode(playlist.username.trim(), "UTF-8")
            val pass = URLEncoder.encode(playlist.password.trim(), "UTF-8")
            val infoText = downloadText("$baseUrl/player_api.php?username=$user&password=$pass&action=get_vod_info&vod_id=$vodId")
            val root = JSONObject(infoText)
            val infoObj = root.optJSONObject("info") ?: return@withContext item
            val movieDataObj = root.optJSONObject("movie_data")

            val plot = extractField(infoObj, "plot", "description", "overview")
                .ifBlank { movieDataObj?.let { extractField(it, "plot", "description") }.orEmpty() }
                .ifBlank { item.plot }
            val genre = extractField(infoObj, "genre").ifBlank { item.genre }
            val year = extractField(infoObj, "releasedate", "releaseDate", "year")
                .take(4)
                .ifBlank { item.year }
            val rating = extractField(infoObj, "rating", "rating_5based").ifBlank { item.rating }
            val duration = extractField(infoObj, "duration", "runtime").ifBlank { item.duration }
            val director = extractField(infoObj, "director").ifBlank { item.director }
            val cast = extractField(infoObj, "cast", "actors").ifBlank { item.cast }
            val poster = JoePosterMemoryCache.normalizeUrl(
                extractField(infoObj, "movie_image", "cover_big", "stream_icon", "cover")
            ).ifBlank { item.posterUrl }

            item.copy(
                plot = plot,
                genre = genre,
                year = year,
                rating = rating,
                duration = duration,
                director = director,
                cast = cast,
                posterUrl = poster,
                subtitle = buildSubtitle(item.group, year, rating, genre, duration)
            )
        } catch (_: Exception) {
            item
        }
    }

    suspend fun fetchSeriesDetailsAndEpisodes(
        item: JoeChannelItem,
        playlist: JoePlaylist?
    ): Pair<JoeChannelItem, List<JoeEpisodeItem>> = withContext(Dispatchers.IO) {
        val targetUrl = item.seriesInfoUrl.ifBlank { item.streamUrl }
        if (!targetUrl.contains("get_series_info") || playlist == null) {
            val fallbackEp = if (item.streamUrl.isNotBlank()) {
                listOf(JoeEpisodeItem(item.id, item.title, "1", item.streamUrl))
            } else {
                emptyList()
            }
            return@withContext item to fallbackEp
        }

        try {
            val infoText = downloadText(targetUrl)
            val root = JSONObject(infoText)
            val infoObj = root.optJSONObject("info")

            val updatedPlot = infoObj?.let { extractField(it, "plot", "description") }?.takeIf { it.isNotBlank() } ?: item.plot
            val updatedYear = infoObj?.let { extractField(it, "releaseDate", "releasedate", "year") }?.take(4)?.takeIf { it.isNotBlank() } ?: item.year
            val updatedRating = infoObj?.let { extractField(it, "rating", "rating_5based") }?.takeIf { it.isNotBlank() } ?: item.rating
            val updatedGenre = infoObj?.let { extractField(it, "genre") }?.takeIf { it.isNotBlank() } ?: item.genre
            val updatedDuration = infoObj?.let { extractField(it, "episode_run_time", "duration") }?.takeIf { it.isNotBlank() } ?: item.duration
            val updatedDirector = infoObj?.let { extractField(it, "director") }?.takeIf { it.isNotBlank() } ?: item.director
            val updatedCast = infoObj?.let { extractField(it, "cast", "actors") }?.takeIf { it.isNotBlank() } ?: item.cast
            val updatedPoster = infoObj?.let {
                JoePosterMemoryCache.normalizeUrl(extractField(it, "cover", "stream_icon", "movie_image"))
            }?.takeIf { it.isNotBlank() } ?: item.posterUrl

            val enrichedItem = item.copy(
                plot = updatedPlot,
                year = updatedYear,
                rating = updatedRating,
                genre = updatedGenre,
                duration = updatedDuration,
                director = updatedDirector,
                cast = updatedCast,
                posterUrl = updatedPoster,
                subtitle = buildSubtitle(item.group, updatedYear, updatedRating, updatedGenre, updatedDuration)
            )

            val episodes = mutableListOf<JoeEpisodeItem>()
            val episodesObj = root.optJSONObject("episodes")
            if (episodesObj != null) {
                val baseUrl = normalizeBaseUrl(playlist.serverUrl)
                val seasonKeys = episodesObj.keys().asSequence().toList().sortedWith { a, b ->
                    val numA = a.toIntOrNull()
                    val numB = b.toIntOrNull()
                    if (numA != null && numB != null) numA.compareTo(numB) else a.compareTo(b)
                }
                for (seasonKey in seasonKeys) {
                    val epArray = episodesObj.optJSONArray(seasonKey) ?: continue
                    for (i in 0 until epArray.length()) {
                        val epObj = epArray.getJSONObject(i)
                        val epId = epObj.optString("id", "")
                        val epTitle = epObj.optString("title", "Bölüm ${i + 1}").ifBlank { "Bölüm ${i + 1}" }
                        val ext = epObj.optString("container_extension", "mp4").ifBlank { "mp4" }
                        if (epId.isNotEmpty()) {
                            episodes.add(
                                JoeEpisodeItem(
                                    id = epId,
                                    title = "S${seasonKey} • ${i + 1}. $epTitle",
                                    seasonNumber = seasonKey,
                                    streamUrl = "$baseUrl/series/${playlist.username}/${playlist.password}/$epId.$ext"
                                )
                            )
                        }
                    }
                }
            }

            enrichedItem to episodes
        } catch (_: Exception) {
            val fallbackEp = if (item.streamUrl.isNotBlank()) {
                listOf(JoeEpisodeItem(item.id, item.title, "1", item.streamUrl))
            } else {
                emptyList()
            }
            item to fallbackEp
        }
    }
}

object JoePlaybackRegistry {
    private val players = java.util.Collections.synchronizedSet(mutableSetOf<Player>())

    fun register(player: Player) {
        players.add(player)
    }

    fun unregister(player: Player) {
        players.remove(player)
    }

    fun stopAll() {
        synchronized(players) {
            players.toList().forEach { player ->
                runCatching {
                    player.playWhenReady = false
                    player.pause()
                    player.stop()
                    player.clearMediaItems()
                }
            }
        }
    }
}

private fun Activity.enableImmersiveFullScreen() {
    requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    WindowCompat.setDecorFitsSystemWindows(window, false)
    val controller = WindowInsetsControllerCompat(window, window.decorView)
    controller.systemBarsBehavior =
        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    controller.hide(WindowInsetsCompat.Type.systemBars())
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableImmersiveFullScreen()
        super.onCreate(savedInstanceState)
        setContent {
            JoeMainScreen()
        }
    }

    override fun onResume() {
        super.onResume()
        enableImmersiveFullScreen()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enableImmersiveFullScreen()
        }
    }

    override fun onStop() {
        JoePlaybackRegistry.stopAll()
        super.onStop()
    }

    override fun onDestroy() {
        JoePlaybackRegistry.stopAll()
        super.onDestroy()
    }
}

@Composable
fun JoeAppTheme(
    palette: JoeUiPalette = JoeColors.palette(JoeAccentTheme.OCEAN),
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = palette.accentPrimary,
        onPrimary = palette.textPrimary,
        secondary = palette.accentBright,
        background = palette.background,
        onBackground = palette.textPrimary,
        surface = palette.surface,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.card,
        onSurfaceVariant = palette.textSecondary
    )

    CompositionLocalProvider(LocalJoePalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
fun JoeMainScreen() {
    val context = LocalContext.current
    val activity = context as? Activity
    val coroutineScope = rememberCoroutineScope()

    var accentTheme by remember { mutableStateOf(JoeUiPrefs.loadTheme(context)) }
    var compactList by remember { mutableStateOf(JoeUiPrefs.loadCompactList(context)) }
    var defaultResizeModeIndex by remember { mutableIntStateOf(JoeUiPrefs.loadDefaultResizeModeIndex(context)) }
    var liveMiniPreview by remember { mutableStateOf(JoeUiPrefs.loadLiveMiniPreview(context)) }
    var showMoviesOnScreen by remember { mutableStateOf(JoeUiPrefs.loadShowMoviesOnScreen(context)) }
    var posterGridColumns by remember { mutableIntStateOf(JoeUiPrefs.loadPosterGridColumns(context)) }
    val palette = remember(accentTheme) { JoeColors.palette(accentTheme) }

    LaunchedEffect(Unit) {
        activity?.enableImmersiveFullScreen()
    }

    JoeAppTheme(palette = palette) {
        var playlists by remember { mutableStateOf(JoePlaylistStorage.loadPlaylists(context)) }
        var activePlaylistId by remember { mutableStateOf(JoePlaylistStorage.getActivePlaylistId(context)) }

        val activePlaylist = remember(playlists, activePlaylistId) {
            playlists.find { it.id == activePlaylistId } ?: playlists.firstOrNull()
        }

        var allItems by remember { mutableStateOf<List<JoeChannelItem>>(emptyList()) }

        LaunchedEffect(activePlaylist?.id) {
            allItems = if (activePlaylist != null) {
                JoePlaylistStorage.loadCachedItems(context, activePlaylist.id)
            } else {
                emptyList()
            }
        }

        val liveItems = remember(allItems) {
            allItems.filter { it.category == MediaCategory.LIVE || (it.isLive && it.category != MediaCategory.RADIO) }
        }
        val movieItems = remember(allItems) {
            val fromPlaylist = allItems.filter { it.category == MediaCategory.MOVIE }.reversed()
            JoeCurrentCatalog2026.prioritizeRecent2026(fromPlaylist + JoeCurrentCatalog2026.featuredMovies)
        }
        val seriesItems = remember(allItems) {
            val fromPlaylist = allItems.filter { it.category == MediaCategory.SERIES }.reversed()
            JoeCurrentCatalog2026.prioritizeRecent2026(fromPlaylist + JoeCurrentCatalog2026.featuredSeries)
        }
        val radioItems = remember(allItems) {
            allItems.filter { it.category == MediaCategory.RADIO }
        }

        var isRefreshing by remember { mutableStateOf(false) }
        var statusMessage by remember { mutableStateOf<String?>(null) }

        var selectedTab by remember { mutableStateOf(JoeTab.MOVIES) }
        var showLeftMenuRail by remember { mutableStateOf(true) }
        var showQrUploadScreen by remember { mutableStateOf(false) }
        var detailTarget by remember { mutableStateOf<JoeChannelItem?>(null) }
        var playbackSession by remember { mutableStateOf<JoePlaybackSession?>(null) }
        var showAddPlaylistDialog by remember { mutableStateOf(false) }
        var showBrowserScreen by remember { mutableStateOf(false) }
        var isBrowserFullscreen by remember { mutableStateOf(false) }

        var liveSelectedCategoryIndex by remember { mutableIntStateOf(0) }
        var liveSelectedChannelIndex by remember { mutableIntStateOf(0) }
        var liveShowFavoritesOnly by remember { mutableStateOf(false) }

        fun returnToEntryMenu() {
            JoePlaybackRegistry.stopAll()
            playbackSession = null
            showBrowserScreen = false
            isBrowserFullscreen = false
            showQrUploadScreen = false
            selectedTab = JoeTab.MOVIES
            showLeftMenuRail = true
            activity?.enableImmersiveFullScreen()
        }

        fun nowFormatted(): String {
            return SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date())
        }

        fun refreshPlaylist(playlist: JoePlaylist, switchToMoviesOnSuccess: Boolean = false) {
            if (isRefreshing) return
            isRefreshing = true
            statusMessage = "\"${playlist.name}\" listesi indiriliyor ve güncel içerikler hazırlanıyor..."

            coroutineScope.launch {
                val result = JoePlaylistFetcher.fetchAndParse(playlist)
                result.onSuccess { fetchedItems ->
                    JoePlaylistStorage.saveCachedItems(context, playlist.id, fetchedItems)
                    val updatedList = playlists.map {
                        if (it.id == playlist.id) it.copy(lastUpdated = nowFormatted()) else it
                    }
                    playlists = updatedList
                    JoePlaylistStorage.savePlaylists(context, updatedList)

                    if (activePlaylist?.id == playlist.id || activePlaylistId == playlist.id) {
                        allItems = fetchedItems
                    }
                    statusMessage = "\"${playlist.name}\" yüklendi (${fetchedItems.size} içerik)."
                    if (switchToMoviesOnSuccess) {
                        showQrUploadScreen = false
                        selectedTab = JoeTab.MOVIES
                        showLeftMenuRail = true
                    }
                }.onFailure { err ->
                    statusMessage = err.message ?: "Liste güncellenemedi."
                }
                isRefreshing = false
            }
        }

        fun addPlaylist(newPlaylist: JoePlaylist, switchToMovies: Boolean = true) {
            val updated = playlists + newPlaylist
            playlists = updated
            JoePlaylistStorage.savePlaylists(context, updated)
            activePlaylistId = newPlaylist.id
            JoePlaylistStorage.setActivePlaylistId(context, newPlaylist.id)
            refreshPlaylist(newPlaylist, switchToMoviesOnSuccess = switchToMovies)
        }

        val currentAddPlaylistRef = rememberUpdatedState { payload: RemotePlaylistPayload ->
            showQrUploadScreen = true
            statusMessage = "\"${payload.name}\" telefondan alındı, güncel içerikler yükleniyor..."
            addPlaylist(
                JoePlaylist(
                    id = UUID.randomUUID().toString(),
                    name = payload.name,
                    type = payload.type,
                    serverUrl = payload.serverUrl,
                    username = payload.username,
                    password = payload.password,
                    lastUpdated = nowFormatted()
                ),
                switchToMovies = true
            )
        }

        val qrServer = remember {
            JoeRemoteUploadServer(
                context = context,
                port = 8765,
                onPlaylistReceived = { payload ->
                    val handler = currentAddPlaylistRef.value
                    android.os.Handler(context.mainLooper).post {
                        handler(payload)
                    }
                }
            )
        }

        DisposableEffect(qrServer) {
            qrServer.start()
            onDispose {
                qrServer.stop()
            }
        }

        LaunchedEffect(showBrowserScreen) {
            if (!showBrowserScreen) {
                isBrowserFullscreen = false
            }
        }

        fun startStream(
            item: JoeChannelItem,
            url: String,
            episodes: List<JoeEpisodeItem> = emptyList(),
            episodeIndex: Int = -1,
            refererUrl: String = "",
            userAgent: String = "",
            cookieHeader: String = "",
            returnToBrowserOnClose: Boolean = false
        ) {
            if (url.isNotBlank()) {
                JoePlaybackRegistry.stopAll()
                isBrowserFullscreen = false
                playbackSession = JoePlaybackSession(
                    channel = item,
                    streamUrl = url,
                    episodes = episodes,
                    currentEpisodeIndex = episodeIndex,
                    refererUrl = refererUrl,
                    userAgent = userAgent,
                    cookieHeader = cookieHeader,
                    returnToBrowserOnClose = returnToBrowserOnClose
                )
            }
        }

        fun deletePlaylist(id: String) {
            val updated = playlists.filterNot { it.id == id }
            playlists = updated
            JoePlaylistStorage.savePlaylists(context, updated)
            JoePlaylistStorage.deleteCachedItems(context, id)
            if (activePlaylistId == id) {
                val nextId = updated.firstOrNull()?.id
                activePlaylistId = nextId
                JoePlaylistStorage.setActivePlaylistId(context, nextId)
            }
        }

        fun selectActivePlaylist(id: String) {
            activePlaylistId = id
            JoePlaylistStorage.setActivePlaylistId(context, id)
            showQrUploadScreen = false
            coroutineScope.launch {
                val cached = JoePlaylistStorage.loadCachedItems(context, id)
                allItems = cached
                if (cached.isEmpty()) {
                    playlists.find { it.id == id }?.let { refreshPlaylist(it) }
                }
            }
        }

        playbackSession?.let { session ->
            JoeVideoPlayerScreen(
                session = session,
                channels = liveItems,
                initialResizeModeIndex = defaultResizeModeIndex,
                onSelectChannel = { newChannel -> startStream(newChannel, newChannel.streamUrl) },
                onSelectEpisode = { targetIndex, baseSeries, epList ->
                    val ep = epList.getOrNull(targetIndex)
                    if (ep != null) {
                        val playMeta = baseSeries.copy(
                            title = "${baseSeries.title} - ${ep.title}",
                            subtitle = baseSeries.group
                        )
                        startStream(
                            item = playMeta,
                            url = ep.streamUrl,
                            episodes = epList,
                            episodeIndex = targetIndex
                        )
                    }
                },
                onClosePlayer = {
                    JoePlaybackRegistry.stopAll()
                    val shouldReturnBrowser = session.returnToBrowserOnClose
                    playbackSession = null
                    activity?.enableImmersiveFullScreen()
                    if (shouldReturnBrowser) {
                        showBrowserScreen = true
                    } else if (session.channel.isLive && session.episodes.isEmpty()) {
                        selectedTab = JoeTab.LIVE
                        showLeftMenuRail = false
                    }
                }
            )
            return@JoeAppTheme
        }

        if (showQrUploadScreen) {
            QrRemoteUploadScreen(
                hasExistingPlaylists = playlists.isNotEmpty(),
                isLoadingPlaylist = isRefreshing,
                statusText = statusMessage,
                onBackToApp = { showQrUploadScreen = false },
                onManualAddClick = { showAddPlaylistDialog = true }
            )
            if (showAddPlaylistDialog) {
                AddPlaylistDialog(
                    onDismiss = { showAddPlaylistDialog = false },
                    onSave = { name, type, url, user, pass ->
                        addPlaylist(
                            JoePlaylist(
                                id = UUID.randomUUID().toString(),
                                name = name.trim(),
                                type = type,
                                serverUrl = url.trim(),
                                username = user.trim(),
                                password = pass.trim(),
                                lastUpdated = nowFormatted()
                            ),
                            switchToMovies = true
                        )
                        showAddPlaylistDialog = false
                    }
                )
            }
            return@JoeAppTheme
        }

        val hideChromeForBrowserFullscreen = showBrowserScreen && isBrowserFullscreen
        val showSideMenu = !hideChromeForBrowserFullscreen && (selectedTab != JoeTab.LIVE || showLeftMenuRail)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
        ) {
            if (!hideChromeForBrowserFullscreen) {
                statusMessage?.let { msg ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.card)
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = msg,
                            color = palette.accentBright,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Kapat",
                            tint = palette.textSecondary,
                            modifier = Modifier
                                .size(15.dp)
                                .clickable { statusMessage = null }
                        )
                    }
                }

                if (isRefreshing) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = palette.accentBright,
                        trackColor = palette.card
                    )
                }
            }

            Row(modifier = Modifier.fillMaxSize()) {
                if (showSideMenu) {
                    TvPosterLeftNavRail(
                        selectedTab = selectedTab,
                        isBrowserActive = showBrowserScreen,
                        onSelectTab = { tab ->
                            showBrowserScreen = false
                            selectedTab = tab
                            if (tab == JoeTab.LIVE) {
                                showLeftMenuRail = false
                            }
                        },
                        onQuickPlayLive = {
                            liveItems.firstOrNull()?.let { startStream(it, it.streamUrl) }
                        }
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when {
                        showBrowserScreen -> {
                            JoeLiteBrowserSection(
                                onFullscreenChanged = { fullscreen ->
                                    isBrowserFullscreen = fullscreen
                                },
                                onPlayDetectedMedia = { mediaTitle, mediaUrl, pageUrl, ua, cookies ->
                                    val webItem = JoeChannelItem(
                                        id = "web_${mediaUrl.hashCode()}",
                                        title = mediaTitle.ifBlank { "Web Yayını" },
                                        subtitle = "Tarayıcı Akışı",
                                        group = "Web",
                                        streamUrl = mediaUrl,
                                        category = MediaCategory.LIVE,
                                        isLive = mediaUrl.contains(".m3u8", ignoreCase = true)
                                    )
                                    startStream(
                                        item = webItem,
                                        url = mediaUrl,
                                        refererUrl = pageUrl,
                                        userAgent = ua,
                                        cookieHeader = cookies,
                                        returnToBrowserOnClose = true
                                    )
                                }
                            )
                        }

                        selectedTab == JoeTab.LIVE -> {
                            TvSatelliteChannelBrowserScreen(
                                hasActivePlaylist = activePlaylist != null,
                                liveItems = liveItems,
                                allItems = allItems,
                                selectedCategoryIndex = liveSelectedCategoryIndex,
                                selectedChannelIndex = liveSelectedChannelIndex,
                                showFavoritesOnly = liveShowFavoritesOnly,
                                onCategoryIndexChange = { liveSelectedCategoryIndex = it },
                                onChannelIndexChange = { liveSelectedChannelIndex = it },
                                onShowFavoritesOnlyChange = { liveShowFavoritesOnly = it },
                                onPlayChannel = { ch -> startStream(ch, ch.streamUrl) },
                                onOpenQrScreen = { showQrUploadScreen = true },
                                onOpenSettings = {
                                    selectedTab = JoeTab.SETTINGS
                                    showLeftMenuRail = true
                                },
                                onOpenMenuRail = {
                                    returnToEntryMenu()
                                }
                            )
                        }

                        selectedTab == JoeTab.SETTINGS -> {
                            SettingsManagementSection(
                                accentTheme = accentTheme,
                                compactList = compactList,
                                posterGridColumns = posterGridColumns,
                                defaultResizeModeIndex = defaultResizeModeIndex,
                                liveMiniPreview = liveMiniPreview,
                                showMoviesOnScreen = showMoviesOnScreen,
                                activePlaylist = activePlaylist,
                                playlists = playlists,
                                isRefreshing = isRefreshing,
                                onSelectTheme = { theme ->
                                    accentTheme = theme
                                    JoeUiPrefs.saveTheme(context, theme)
                                    statusMessage = "Tema ${theme.label} olarak ayarlandı."
                                },
                                onToggleCompactList = {
                                    val next = !compactList
                                    compactList = next
                                    JoeUiPrefs.saveCompactList(context, next)
                                },
                                onSelectPosterGridColumns = { cols ->
                                    val normalized = if (cols == 6) 6 else 4
                                    posterGridColumns = normalized
                                    JoeUiPrefs.savePosterGridColumns(context, normalized)
                                    statusMessage = "Filmler ve diziler ${normalized}'lü düzen olarak ayarlandı."
                                },
                                onSelectResizeModeIndex = { idx ->
                                    defaultResizeModeIndex = idx
                                    JoeUiPrefs.saveDefaultResizeModeIndex(context, idx)
                                },
                                onToggleLiveMiniPreview = {
                                    val next = !liveMiniPreview
                                    liveMiniPreview = next
                                    JoeUiPrefs.saveLiveMiniPreview(context, next)
                                },
                                onToggleShowMoviesOnScreen = {
                                    val next = !showMoviesOnScreen
                                    showMoviesOnScreen = next
                                    JoeUiPrefs.saveShowMoviesOnScreen(context, next)
                                    statusMessage = if (next) {
                                        "Filmler ekranda görünecek şekilde açıldı."
                                    } else {
                                        "Filmler ekranda gizlendi."
                                    }
                                },
                                onRefreshActivePlaylist = {
                                    activePlaylist?.let { refreshPlaylist(it) }
                                },
                                onOpenQrScreen = { showQrUploadScreen = true },
                                onOpenAddPlaylistDialog = { showAddPlaylistDialog = true },
                                onSelectPlaylist = { selectActivePlaylist(it) },
                                onRefreshPlaylist = { id ->
                                    playlists.find { it.id == id }?.let { refreshPlaylist(it) }
                                },
                                onDeletePlaylist = { deletePlaylist(it) },
                                onOpenBrowser = { showBrowserScreen = true },
                                onClearBrowserHistory = {
                                    JoeBrowserStorage.clearHistory(context)
                                    statusMessage = "Tarayıcı geçmişi temizlendi."
                                },
                                onResetBookmarks = {
                                    JoeBrowserStorage.resetBookmarksToDefault(context)
                                    statusMessage = "Yer imleri varsayılana sıfırlandı."
                                }
                            )
                        }

                        else -> {
                            TvPosterShelfDashboard(
                                selectedTab = selectedTab,
                                hasActivePlaylist = activePlaylist != null,
                                compactList = compactList,
                                posterGridColumns = posterGridColumns,
                                showMoviesOnScreen = showMoviesOnScreen,
                                liveItems = liveItems,
                                movieItems = movieItems,
                                seriesItems = seriesItems,
                                radioItems = radioItems,
                                onActivateItem = { item ->
                                    if (item.category == MediaCategory.LIVE || item.category == MediaCategory.RADIO) {
                                        startStream(item, item.streamUrl)
                                    } else {
                                        detailTarget = item
                                    }
                                },
                                onOpenQrScreen = { showQrUploadScreen = true },
                                onOpenSettings = {
                                    selectedTab = JoeTab.SETTINGS
                                    showLeftMenuRail = true
                                }
                            )
                        }
                    }
                }
            }

            if (showAddPlaylistDialog) {
                AddPlaylistDialog(
                    onDismiss = { showAddPlaylistDialog = false },
                    onSave = { name, type, url, user, pass ->
                        addPlaylist(
                            JoePlaylist(
                                id = UUID.randomUUID().toString(),
                                name = name.trim(),
                                type = type,
                                serverUrl = url.trim(),
                                username = user.trim(),
                                password = pass.trim(),
                                lastUpdated = nowFormatted()
                            ),
                            switchToMovies = true
                        )
                        showAddPlaylistDialog = false
                    }
                )
            }

            detailTarget?.let { item ->
                MediaDetailDialog(
                    item = item,
                    playlist = activePlaylist,
                    onDismiss = { detailTarget = null },
                    onPlayMovie = { playItem, playUrl ->
                        detailTarget = null
                        startStream(playItem, playUrl)
                    },
                    onPlayEpisode = { baseSeries, epList, epIndex ->
                        detailTarget = null
                        val ep = epList.getOrNull(epIndex)
                        if (ep != null) {
                            val playMeta = baseSeries.copy(
                                title = "${baseSeries.title} - ${ep.title}",
                                subtitle = baseSeries.group
                            )
                            startStream(
                                item = playMeta,
                                url = ep.streamUrl,
                                episodes = epList,
                                episodeIndex = epIndex
                            )
                        }
                    }
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun TvSatelliteChannelBrowserScreen(
    hasActivePlaylist: Boolean,
    liveItems: List<JoeChannelItem>,
    allItems: List<JoeChannelItem>,
    selectedCategoryIndex: Int,
    selectedChannelIndex: Int,
    showFavoritesOnly: Boolean,
    onCategoryIndexChange: (Int) -> Unit,
    onChannelIndexChange: (Int) -> Unit,
    onShowFavoritesOnlyChange: (Boolean) -> Unit,
    onPlayChannel: (JoeChannelItem) -> Unit,
    onOpenQrScreen: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMenuRail: () -> Unit
) {
    val pal = LocalJoePalette.current
    val context = LocalContext.current

    BackHandler {
        onOpenMenuRail()
    }

    val sourceChannels = remember(liveItems, allItems) {
        if (liveItems.isNotEmpty()) liveItems else allItems.filter { it.streamUrl.isNotBlank() }
    }

    val categories = remember(sourceChannels) {
        if (sourceChannels.isEmpty()) {
            listOf("TÜMÜ", "ULUSAL", "HABER", "SPOR", "BELGESEL", "ÇOCUK", "MÜZİK", "YEREL")
        } else {
            val distinct = sourceChannels
                .map { it.group.trim().ifBlank { "ULUSAL" } }
                .distinct()
            listOf("TÜMÜ") + distinct
        }
    }

    val safeCategoryIndex = selectedCategoryIndex.coerceIn(0, (categories.size - 1).coerceAtLeast(0))
    var activeColumn by remember { mutableIntStateOf(1) }
    var favoriteIds by remember { mutableStateOf(setOf<String>()) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearchBox by remember { mutableStateOf(false) }
    var activeAudioLangIndex by remember { mutableIntStateOf(0) }
    val audioLangs = listOf("TR", "ORJ", "EN")

    val currentCategoryName = categories.getOrElse(safeCategoryIndex) { "TÜMÜ" }

    val filteredChannels = remember(
        sourceChannels,
        currentCategoryName,
        showFavoritesOnly,
        favoriteIds,
        searchQuery
    ) {
        sourceChannels.filter { ch ->
            val catMatch = if (showFavoritesOnly) {
                favoriteIds.contains(ch.id)
            } else if (currentCategoryName == "TÜMÜ") {
                true
            } else {
                val grp = ch.group.trim().uppercase(Locale.ROOT)
                val catUpper = currentCategoryName.uppercase(Locale.ROOT)
                grp == catUpper || grp.contains(catUpper) || catUpper.contains(grp)
            }
            val queryMatch = searchQuery.isBlank() ||
                ch.title.contains(searchQuery.trim(), ignoreCase = true) ||
                ch.group.contains(searchQuery.trim(), ignoreCase = true)
            catMatch && queryMatch
        }.ifEmpty {
            if (searchQuery.isBlank() && !showFavoritesOnly) sourceChannels else emptyList()
        }
    }

    val safeChannelIndex = if (filteredChannels.isEmpty()) {
        0
    } else {
        selectedChannelIndex.coerceIn(0, filteredChannels.lastIndex)
    }

    LaunchedEffect(safeCategoryIndex, showFavoritesOnly, searchQuery, filteredChannels.size) {
        if (filteredChannels.isEmpty()) {
            if (selectedChannelIndex != 0) onChannelIndexChange(0)
        } else if (selectedChannelIndex > filteredChannels.lastIndex) {
            onChannelIndexChange(filteredChannels.lastIndex)
        }
    }

    val previewChannel = filteredChannels.getOrNull(safeChannelIndex) ?: sourceChannels.firstOrNull()
    val categoryListState = rememberLazyListState()
    val channelListState = rememberLazyListState()
    val rootFocus = remember { FocusRequester() }

    val previewPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
            volume = 0.25f
            JoePlaybackRegistry.register(this)
        }
    }

    LaunchedEffect(previewChannel?.streamUrl) {
        val url = previewChannel?.streamUrl.orEmpty()
        if (url.isNotBlank()) {
            runCatching {
                previewPlayer.stop()
                previewPlayer.clearMediaItems()
                previewPlayer.setMediaItem(MediaItem.fromUri(url))
                previewPlayer.prepare()
                previewPlayer.playWhenReady = true
            }
        }
    }

    DisposableEffect(previewPlayer) {
        onDispose {
            runCatching {
                previewPlayer.playWhenReady = false
                previewPlayer.pause()
                previewPlayer.stop()
                previewPlayer.clearMediaItems()
                previewPlayer.release()
            }
            JoePlaybackRegistry.unregister(previewPlayer)
        }
    }

    LaunchedEffect(Unit) {
        runCatching { rootFocus.requestFocus() }
    }

    LaunchedEffect(safeCategoryIndex) {
        if (categories.isNotEmpty()) {
            categoryListState.animateScrollToItem(safeCategoryIndex)
        }
    }

    LaunchedEffect(safeChannelIndex, filteredChannels.size) {
        if (filteredChannels.isNotEmpty()) {
            channelListState.animateScrollToItem(safeChannelIndex)
        }
    }

    if (!hasActivePlaylist) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(pal.background)
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(pal.card)
                    .border(1.dp, pal.borderMuted, RoundedCornerShape(14.dp))
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.QrCode2,
                    contentDescription = null,
                    tint = pal.accentBright,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = "Kanal Listesi Bulunamadı",
                    color = pal.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    text = "QR kodu okutarak telefon veya tabletten Xtream ya da M3U8 listeni hemen yükleyebilirsin.",
                    color = pal.textSecondary,
                    fontSize = 12.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onOpenQrScreen,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = pal.accentPrimary,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("QR Kod Ekranı", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onOpenSettings,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Ayarlar", color = pal.textPrimary)
                    }
                }
            }
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocus)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.DirectionLeft -> {
                            activeColumn = 0
                            true
                        }
                        Key.DirectionRight -> {
                            activeColumn = 1
                            true
                        }
                        Key.DirectionUp -> {
                            if (activeColumn == 0) {
                                if (categories.isNotEmpty()) {
                                    val nextCat = (safeCategoryIndex - 1 + categories.size) % categories.size
                                    onCategoryIndexChange(nextCat)
                                    onChannelIndexChange(0)
                                }
                            } else {
                                if (filteredChannels.isNotEmpty()) {
                                    val nextCh = (safeChannelIndex - 1 + filteredChannels.size) % filteredChannels.size
                                    onChannelIndexChange(nextCh)
                                }
                            }
                            true
                        }
                        Key.DirectionDown -> {
                            if (activeColumn == 0) {
                                if (categories.isNotEmpty()) {
                                    val nextCat = (safeCategoryIndex + 1) % categories.size
                                    onCategoryIndexChange(nextCat)
                                    onChannelIndexChange(0)
                                }
                            } else {
                                if (filteredChannels.isNotEmpty()) {
                                    val nextCh = (safeChannelIndex + 1) % filteredChannels.size
                                    onChannelIndexChange(nextCh)
                                }
                            }
                            true
                        }
                        Key.DirectionCenter, Key.Enter -> {
                            if (activeColumn == 0) {
                                activeColumn = 1
                            } else {
                                filteredChannels.getOrNull(safeChannelIndex)?.let(onPlayChannel)
                            }
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
    ) {
        if (previewChannel != null && previewChannel.streamUrl.isNotBlank()) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = previewPlayer
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { view ->
                    view.player = previewPlayer
                    view.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            JoeNetworkPoster(
                url = previewChannel?.posterUrl.orEmpty(),
                fallbackTitle = previewChannel?.title.orEmpty(),
                fallbackIcon = Icons.Rounded.LiveTv,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.78f),
                            Color.Black.copy(alpha = 0.45f),
                            Color.Black.copy(alpha = 0.72f)
                        )
                    )
                )
        )

        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.85f))
                    .padding(horizontal = 24.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFFE11D48))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "UYDU / CANLI",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Text(
                        text = previewChannel?.title?.let { "$it • $currentCategoryName" } ?: currentCategoryName,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (activeColumn == 0) "◀ KATEGORİ SEÇİMİ • ▶ KANAL LİSTESİ" else "◀ KATEGORİ • OK İZLE • GERİ MENÜ",
                    color = Color(0xFF38BDF8),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (showSearchBox) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.85f))
                        .padding(horizontal = 24.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        placeholder = {
                            Text("Kanal ara...", color = pal.textSecondary, fontSize = 13.sp)
                        },
                        textStyle = LocalTextStyle.current.copy(color = Color.White, fontSize = 13.sp),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        searchQuery = ""
                        showSearchBox = false
                    }) {
                        Text("Kapat", color = pal.accentBright, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .width(230.dp)
                        .fillMaxHeight()
                ) {
                    Text(
                        text = "Kategori:[${(safeCategoryIndex + 1).coerceAtLeast(1)}/${categories.size.coerceAtLeast(1)}]",
                        color = if (activeColumn == 0) Color(0xFF38BDF8) else Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )

                    LazyColumn(
                        state = categoryListState,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(categories) { idx, catLabel ->
                            val isSelected = idx == safeCategoryIndex
                            val isHighlighted = isSelected && activeColumn == 0
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            when {
                                                isHighlighted -> Color(0xFF00A8E8)
                                                isSelected -> Color.White.copy(alpha = 0.14f)
                                                else -> Color.Transparent
                                            }
                                        )
                                        .clickable {
                                            onCategoryIndexChange(idx)
                                            onChannelIndexChange(0)
                                            activeColumn = 1
                                        }
                                        .padding(horizontal = 10.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = catLabel.uppercase(Locale.ROOT),
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = Color.White.copy(alpha = 0.35f)
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "[${if (filteredChannels.isEmpty()) 0 else safeChannelIndex + 1}/${filteredChannels.size}]",
                            color = if (activeColumn == 1) Color(0xFF38BDF8) else Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    LazyColumn(
                        state = channelListState,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(filteredChannels, key = { _, item -> item.id }) { idx, ch ->
                            val isSelected = idx == safeChannelIndex
                            val channelNo = String.format(Locale.ROOT, "%04d", idx + 1)

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            if (isSelected) Color(0xFF00A8E8) else Color.Transparent
                                        )
                                        .clickable {
                                            onChannelIndexChange(idx)
                                            activeColumn = 1
                                            onPlayChannel(ch)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(44.dp)
                                            .height(26.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color.White.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (ch.posterUrl.isNotBlank()) {
                                            JoeNetworkPoster(
                                                url = ch.posterUrl,
                                                fallbackTitle = ch.title,
                                                fallbackIcon = Icons.Rounded.LiveTv,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Text(
                                                text = ch.title.take(3).uppercase(Locale.ROOT),
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1
                                            )
                                        }
                                    }

                                    Text(
                                        text = "$channelNo ${ch.title}",
                                        color = Color.White,
                                        fontSize = 17.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )

                                    if (favoriteIds.contains(ch.id)) {
                                        Text(
                                            text = "★",
                                            color = Color(0xFFFBBF24),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = Color.White.copy(alpha = 0.35f)
                                )
                            }
                        }
                    }
                }
            }

            TvSatelliteBottomBar(
                showFavoritesOnly = showFavoritesOnly,
                activeAudioLang = audioLangs[activeAudioLangIndex],
                onToggleFavList = { onShowFavoritesOnlyChange(!showFavoritesOnly) },
                onMenuClick = onOpenMenuRail,
                onToggleFavoriteItem = {
                    val target = filteredChannels.getOrNull(safeChannelIndex)
                    if (target != null) {
                        favoriteIds = if (favoriteIds.contains(target.id)) {
                            favoriteIds - target.id
                        } else {
                            favoriteIds + target.id
                        }
                    }
                },
                onCycleAudioLang = {
                    activeAudioLangIndex = (activeAudioLangIndex + 1) % audioLangs.size
                },
                onToggleSearch = { showSearchBox = !showSearchBox }
            )
        }
    }
}

@Composable
private fun TvSatelliteBottomBar(
    showFavoritesOnly: Boolean,
    activeAudioLang: String,
    onToggleFavList: () -> Unit,
    onMenuClick: () -> Unit,
    onToggleFavoriteItem: () -> Unit,
    onCycleAudioLang: () -> Unit,
    onToggleSearch: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.80f))
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TvRemoteLegendChip(
                badgeText = "FAV",
                badgeBg = Color(0xFF0055CC),
                label = if (showFavoritesOnly) "Tümü" else "Favori liste",
                onClick = onToggleFavList
            )
            TvRemoteLegendChip(
                badgeText = " ",
                badgeBg = Color(0xFF0077FF),
                label = "Menü",
                onClick = onMenuClick
            )
            TvRemoteLegendChip(
                badgeText = " ",
                badgeBg = Color(0xFF00B85C),
                label = "Favorite",
                onClick = onToggleFavoriteItem
            )
            TvRemoteLegendChip(
                badgeText = " ",
                badgeBg = Color(0xFFE52424),
                label = "Dil: $activeAudioLang",
                onClick = onCycleAudioLang
            )
            TvRemoteLegendChip(
                badgeText = " ",
                badgeBg = Color(0xFFEAB308),
                label = "Ara",
                onClick = onToggleSearch
            )
        }
    }
}

@Composable
private fun TvRemoteLegendChip(
    badgeText: String,
    badgeBg: Color,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(if (badgeText.isBlank() || badgeText == " ") 26.dp else 30.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(badgeBg),
            contentAlignment = Alignment.Center
        ) {
            if (badgeText.isNotBlank() && badgeText != " ") {
                Text(
                    text = badgeText,
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        Text(
            text = label,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun TvPosterLeftNavRail(
    selectedTab: JoeTab,
    isBrowserActive: Boolean,
    onSelectTab: (JoeTab) -> Unit,
    onQuickPlayLive: () -> Unit
) {
    val pal = LocalJoePalette.current
    Column(
        modifier = Modifier
            .width(148.dp)
            .fillMaxHeight()
            .background(pal.surface)
            .border(1.dp, pal.borderMuted.copy(alpha = 0.35f))
            .padding(vertical = 10.dp, horizontal = 8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .tvFocusableCard(
                    onClick = onQuickPlayLive,
                    shape = RoundedCornerShape(10.dp),
                    baseColor = Color.Transparent
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LiveTv,
                    contentDescription = null,
                    tint = Color(0xFFFF3B5C),
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "JOE TV",
                    color = pal.textPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
            }
            Text(
                text = "CANLI TV",
                color = pal.textPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                letterSpacing = 1.sp
            )
        }

        HorizontalDivider(color = pal.borderMuted.copy(alpha = 0.4f))

        JoeTab.entries.forEach { tab ->
            val active = !isBrowserActive && selectedTab == tab
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tvFocusableCard(
                        onClick = { onSelectTab(tab) },
                        shape = RoundedCornerShape(6.dp),
                        baseColor = Color.Transparent,
                        selectedColor = if (active) pal.accentPrimary else Color.Transparent
                    )
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = null,
                    tint = if (active) Color.White else pal.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = tab.label,
                    color = if (active) Color.White else pal.textSecondary,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TvPosterShelfDashboard(
    selectedTab: JoeTab,
    hasActivePlaylist: Boolean,
    compactList: Boolean,
    posterGridColumns: Int,
    showMoviesOnScreen: Boolean,
    liveItems: List<JoeChannelItem>,
    movieItems: List<JoeChannelItem>,
    seriesItems: List<JoeChannelItem>,
    radioItems: List<JoeChannelItem>,
    onActivateItem: (JoeChannelItem) -> Unit,
    onOpenQrScreen: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val pal = LocalJoePalette.current
    val initialFocus = remember { FocusRequester() }
    val gridCols = if (posterGridColumns == 6) 6 else 4

    LaunchedEffect(selectedTab, showMoviesOnScreen, gridCols) {
        delay(100L)
        runCatching { initialFocus.requestFocus() }
    }

    when (selectedTab) {
        JoeTab.MOVIES -> {
            if (!showMoviesOnScreen) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(pal.card)
                            .border(1.dp, pal.borderMuted, RoundedCornerShape(12.dp))
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Filmler Ekranda Gizli",
                            color = pal.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Filmlerin ekranda görünmesi ayarlardan kapatılmış (${movieItems.size} güncel film hazır).",
                            color = pal.textSecondary,
                            fontSize = 12.sp
                        )
                        Button(
                            onClick = onOpenSettings,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = pal.accentPrimary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Ayarlardan Aç", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            } else {
                PosterGridSection(
                    title = "Güncel Filmler • Aralık 2026 (${movieItems.size}) • ${gridCols}'lü",
                    items = movieItems,
                    columns = gridCols,
                    isCompact = compactList,
                    firstCardFocus = initialFocus,
                    fallbackIcon = Icons.Rounded.Movie,
                    onActivateItem = onActivateItem
                )
            }
        }

        JoeTab.SERIES -> {
            PosterGridSection(
                title = "Güncel Diziler • Aralık 2026 (${seriesItems.size}) • ${gridCols}'lü",
                items = seriesItems,
                columns = gridCols,
                isCompact = compactList,
                firstCardFocus = initialFocus,
                fallbackIcon = Icons.Rounded.Tv,
                onActivateItem = onActivateItem
            )
        }

        JoeTab.LIVE -> {
            if (!hasActivePlaylist && liveItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        onClick = onOpenQrScreen,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = pal.accentPrimary,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Canlı TV İçin QR Liste Yükle", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(pal.background),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    item(key = "live_shelf") {
                        PosterShelfRow(
                            title = "Canlı TV Kanalları (${liveItems.size})",
                            items = liveItems,
                            isCompact = compactList,
                            firstCardFocus = initialFocus,
                            fallbackIcon = Icons.Rounded.LiveTv,
                            showLiveTag = true,
                            onActivateItem = onActivateItem
                        )
                    }
                }
            }
        }

        JoeTab.RADIO -> {
            val radioSource = if (radioItems.isNotEmpty()) radioItems else liveItems
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(pal.background),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
            ) {
                item(key = "radio_shelf") {
                    PosterShelfRow(
                        title = if (radioItems.isNotEmpty()) "Radyo İstasyonları (${radioItems.size})" else "Ses & Canlı Yayınlar",
                        items = radioSource,
                        isCompact = compactList,
                        firstCardFocus = initialFocus,
                        fallbackIcon = Icons.Rounded.Radio,
                        onActivateItem = onActivateItem
                    )
                }
            }
        }

        JoeTab.SETTINGS -> Unit
    }
}

@Composable
private fun PosterGridSection(
    title: String,
    items: List<JoeChannelItem>,
    columns: Int,
    isCompact: Boolean,
    fallbackIcon: ImageVector,
    firstCardFocus: FocusRequester? = null,
    onActivateItem: (JoeChannelItem) -> Unit
) {
    val pal = LocalJoePalette.current
    val spacing = if (isCompact) 8.dp else 12.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.background)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title,
            color = pal.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )

        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(pal.card),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Bu bölümde içerik bulunamadı.",
                    color = pal.textSecondary,
                    fontSize = 12.sp
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalArrangement = Arrangement.spacedBy(spacing)
            ) {
                itemsIndexed(items, key = { idx, item -> "${item.id}_$idx" }) { index, item ->
                    var focused by remember { mutableStateOf(false) }
                    val infoLine = remember(item) {
                        listOfNotNull(
                            item.year.takeIf { it.isNotBlank() },
                            item.rating.takeIf { it.isNotBlank() && it != "0" && it != "0.0" }?.let { "★ $it" },
                            item.genre.takeIf { it.isNotBlank() } ?: item.group.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (index == 0 && firstCardFocus != null) {
                                    Modifier.focusRequester(firstCardFocus)
                                } else {
                                    Modifier
                                }
                            )
                            .onFocusChanged { focused = it.isFocused }
                            .focusable()
                            .clickable { onActivateItem(item) },
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.72f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(pal.card)
                                .border(
                                    width = if (focused) 2.5.dp else 1.dp,
                                    color = if (focused) Color.White else pal.borderMuted.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(6.dp)
                                )
                        ) {
                            JoeNetworkPoster(
                                url = item.posterUrl,
                                fallbackTitle = item.title,
                                fallbackIcon = fallbackIcon,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Text(
                            text = item.title,
                            color = if (focused) Color.White else pal.textPrimary,
                            fontSize = if (columns >= 6) 11.sp else 12.sp,
                            fontWeight = if (focused) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (infoLine.isNotBlank()) {
                            Text(
                                text = infoLine,
                                color = if (focused) pal.accentBright else pal.textSecondary,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PosterShelfRow(
    title: String,
    items: List<JoeChannelItem>,
    isCompact: Boolean,
    fallbackIcon: ImageVector,
    firstCardFocus: FocusRequester? = null,
    showLiveTag: Boolean = false,
    onActivateItem: (JoeChannelItem) -> Unit
) {
    val pal = LocalJoePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            color = pal.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )

        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(pal.card),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Bu bölümde içerik bulunamadı.",
                    color = pal.textSecondary,
                    fontSize = 12.sp
                )
            }
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 10.dp else 14.dp),
                contentPadding = PaddingValues(end = 12.dp)
            ) {
                itemsIndexed(items, key = { idx, item -> "${item.id}_$idx" }) { index, item ->
                    var focused by remember { mutableStateOf(false) }
                    val infoLine = remember(item) {
                        listOfNotNull(
                            item.year.takeIf { it.isNotBlank() },
                            item.rating.takeIf { it.isNotBlank() && it != "0" && it != "0.0" }?.let { "★ $it" },
                            item.genre.takeIf { it.isNotBlank() } ?: item.group.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")
                    }
                    Column(
                        modifier = Modifier
                            .width(if (isCompact) 122.dp else 144.dp)
                            .then(
                                if (index == 0 && firstCardFocus != null) {
                                    Modifier.focusRequester(firstCardFocus)
                                } else {
                                    Modifier
                                }
                            )
                            .onFocusChanged { focused = it.isFocused }
                            .focusable()
                            .clickable { onActivateItem(item) },
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.72f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(pal.card)
                                .border(
                                    width = if (focused) 2.5.dp else 1.dp,
                                    color = if (focused) Color.White else pal.borderMuted.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(6.dp)
                                )
                        ) {
                            JoeNetworkPoster(
                                url = item.posterUrl,
                                fallbackTitle = item.title,
                                fallbackIcon = fallbackIcon,
                                modifier = Modifier.fillMaxSize()
                            )

                            if (showLiveTag && item.isLive) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(pal.liveBadge)
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "CANLI",
                                        color = Color.White,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        Text(
                            text = item.title,
                            color = if (focused) Color.White else pal.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = if (focused) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (infoLine.isNotBlank()) {
                            Text(
                                text = infoLine,
                                color = if (focused) pal.accentBright else pal.textSecondary,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsManagementSection(
    accentTheme: JoeAccentTheme,
    compactList: Boolean,
    posterGridColumns: Int,
    defaultResizeModeIndex: Int,
    liveMiniPreview: Boolean,
    showMoviesOnScreen: Boolean,
    activePlaylist: JoePlaylist?,
    playlists: List<JoePlaylist>,
    isRefreshing: Boolean,
    onSelectTheme: (JoeAccentTheme) -> Unit,
    onToggleCompactList: () -> Unit,
    onSelectPosterGridColumns: (Int) -> Unit,
    onSelectResizeModeIndex: (Int) -> Unit,
    onToggleLiveMiniPreview: () -> Unit,
    onToggleShowMoviesOnScreen: () -> Unit,
    onRefreshActivePlaylist: () -> Unit,
    onOpenQrScreen: () -> Unit,
    onOpenAddPlaylistDialog: () -> Unit,
    onSelectPlaylist: (String) -> Unit,
    onRefreshPlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onOpenBrowser: () -> Unit,
    onClearBrowserHistory: () -> Unit,
    onResetBookmarks: () -> Unit
) {
    val pal = LocalJoePalette.current
    val resizeLabels = listOf("Sığdır", "Tam Ekran", "Yakınlaştır")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.background),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ayarlar",
                    color = pal.textPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenBrowser,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = pal.accentBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tarayıcı", color = pal.textPrimary, fontSize = 12.sp, maxLines = 1)
                    }
                    Button(
                        onClick = onOpenQrScreen,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = pal.accentPrimary,
                            contentColor = pal.textPrimary
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("QR Yükle", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(pal.card)
                    .border(1.dp, pal.borderMuted, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Listelerim (${playlists.size})",
                        color = pal.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    OutlinedButton(
                        onClick = onOpenAddPlaylistDialog,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.Add, contentDescription = null, tint = pal.accentBright, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Elle Ekle", color = pal.textPrimary, fontSize = 11.sp, maxLines = 1)
                    }
                }

                if (playlists.isEmpty()) {
                    Text(
                        text = "Henüz kayıtlı liste yok. QR Yükle veya Elle Ekle ile liste ekleyebilirsin.",
                        color = pal.textSecondary,
                        fontSize = 12.sp
                    )
                } else {
                    playlists.forEach { pl ->
                        val isActive = pl.id == activePlaylist?.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvFocusableCard(
                                    onClick = { onSelectPlaylist(pl.id) },
                                    shape = RoundedCornerShape(8.dp),
                                    selectedColor = if (isActive) pal.accentPrimary.copy(alpha = 0.25f) else null
                                )
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isActive) "${pl.name} (Aktif)" else pl.name,
                                    color = if (isActive) pal.accentBright else pal.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${pl.type.label} • ${pl.serverUrl}",
                                    color = pal.textSecondary,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = { onRefreshPlaylist(pl.id) },
                                    enabled = !isRefreshing,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Yenile",
                                        tint = pal.accentBright,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeletePlaylist(pl.id) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Sil",
                                        tint = pal.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(pal.card)
                    .border(1.dp, pal.borderMuted, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = pal.accentBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Görünüm ve Tema",
                        color = pal.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    JoeAccentTheme.entries.forEach { theme ->
                        val active = accentTheme == theme
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .tvFocusableCard(
                                    onClick = { onSelectTheme(theme) },
                                    shape = RoundedCornerShape(8.dp),
                                    selectedColor = if (active) theme.primary.copy(alpha = 0.25f) else null
                                )
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(theme.bright)
                                )
                                Text(
                                    text = theme.label,
                                    color = if (active) pal.accentBright else pal.textPrimary,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GridView,
                            contentDescription = null,
                            tint = pal.accentBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Filmler ve Diziler Sıra Düzeni",
                            color = pal.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    listOf(4, 6).forEach { colCount ->
                        val selected = posterGridColumns == colCount
                        Box(
                            modifier = Modifier
                                .width(84.dp)
                                .tvFocusableCard(
                                    onClick = { onSelectPosterGridColumns(colCount) },
                                    shape = RoundedCornerShape(8.dp),
                                    selectedColor = if (selected) pal.accentPrimary.copy(alpha = 0.25f) else null
                                )
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${colCount}'lü",
                                color = if (selected) pal.accentBright else pal.textPrimary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvFocusableCard(onClick = onToggleCompactList, shape = RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (compactList) Icons.Rounded.ViewCompact else Icons.Rounded.ViewAgenda,
                            contentDescription = null,
                            tint = pal.accentBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "Afiş Boyutu ve Aralık",
                                color = pal.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Düşük donanımlı TV'lerde sıkışık görünüm rahat çalışır",
                                color = pal.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Text(
                        text = if (compactList) "Sıkışık" else "Standart",
                        color = pal.accentBright,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(pal.card)
                    .border(1.dp, pal.borderMuted, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AspectRatio,
                        contentDescription = null,
                        tint = pal.accentBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Oynatma ve Sistem",
                        color = pal.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvFocusableCard(onClick = onToggleShowMoviesOnScreen, shape = RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Movie,
                            contentDescription = null,
                            tint = pal.accentBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "Filmleri Ekranda Göster",
                                color = pal.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Filmler sekmesinin ekranda görünümünü açar veya gizler",
                                color = pal.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Text(
                        text = if (showMoviesOnScreen) "AÇIK" else "KAPALI",
                        color = if (showMoviesOnScreen) pal.accentBright else pal.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    resizeLabels.forEachIndexed { idx, label ->
                        val selected = defaultResizeModeIndex == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .tvFocusableCard(
                                    onClick = { onSelectResizeModeIndex(idx) },
                                    shape = RoundedCornerShape(8.dp),
                                    selectedColor = if (selected) pal.accentPrimary.copy(alpha = 0.25f) else null
                                )
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (selected) pal.accentBright else pal.textPrimary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvFocusableCard(onClick = onToggleLiveMiniPreview, shape = RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Arka Plan Önizleme Optimizasyonu",
                        color = pal.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (liveMiniPreview) "AÇIK" else "KAPALI",
                        color = if (liveMiniPreview) pal.accentBright else pal.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRefreshActivePlaylist,
                        enabled = activePlaylist != null && !isRefreshing,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Aktif Listeyi Yenile", color = pal.textPrimary, fontSize = 12.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onClearBrowserHistory,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Geçmişi Temizle", color = pal.textPrimary, fontSize = 12.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onResetBookmarks,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Yer İmlerini Sıfırla", color = pal.textPrimary, fontSize = 12.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun QrRemoteUploadScreen(
    hasExistingPlaylists: Boolean,
    isLoadingPlaylist: Boolean,
    statusText: String?,
    onBackToApp: () -> Unit,
    onManualAddClick: () -> Unit
) {
    val pal = LocalJoePalette.current
    val context = LocalContext.current
    var localIp by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        localIp = withContext(Dispatchers.IO) {
            JoeLocalIpHelper.detectLocalIp(context)
        }
    }

    val uploadUrl = localIp?.let { "http://$it:8765" }
    val qrBitmap by remember(uploadUrl) {
        mutableStateOf(uploadUrl?.let { JoeOfflineQrGenerator.generateBitmap(it, 600) })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "QR ile Liste Yükle",
                color = pal.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            if (hasExistingPlaylists && !isLoadingPlaylist) {
                TextButton(onClick = onBackToApp) {
                    Text("Uygulamaya Geç", color = pal.accentBright, fontWeight = FontWeight.Bold)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(pal.card)
                .border(1.dp, pal.borderMuted, RoundedCornerShape(14.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isLoadingPlaylist) {
                CircularProgressIndicator(
                    color = pal.accentBright,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = "Liste Yükleniyor...",
                    color = pal.accentBright,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = statusText ?: "Kanal ve güncel içerik listesi sunucudan çekiliyor, lütfen bekleyin.",
                    color = pal.textPrimary,
                    fontSize = 12.sp
                )
            } else {
                if (!statusText.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(pal.surface)
                            .border(1.dp, pal.accentBright.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = statusText,
                            color = pal.accentBright,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (qrBitmap != null && uploadUrl != null) {
                    Box(
                        modifier = Modifier
                            .size(180.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = qrBitmap!!.asImageBitmap(),
                            contentDescription = "QR Kod",
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Text(
                        text = uploadUrl,
                        color = pal.accentBright,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Telefon veya tabletini bu cihazla aynı Wi-Fi ağına bağla, kamerayla QR kodu okut ve açılan sayfadan Xtream bilgilerini veya .m3u / .m3u8 dosyanı gönder.",
                        color = pal.textSecondary,
                        fontSize = 12.sp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = pal.liveBadge,
                        modifier = Modifier.size(38.dp)
                    )
                    Text(
                        text = "Yerel Wi-Fi Adresi Bulunamadı",
                        color = pal.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "QR ile telefon/tabletten yükleme yapmak için cihazın Wi-Fi ağına bağlı olduğundan emin ol.",
                        color = pal.textSecondary,
                        fontSize = 12.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            localIp = JoeLocalIpHelper.detectLocalIp(context)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = pal.accentPrimary,
                            contentColor = pal.textPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("QR Yenile", fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onManualAddClick,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = Icons.Rounded.Add, contentDescription = null, tint = pal.accentBright)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Elle Ekle", color = pal.textPrimary, maxLines = 1)
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun JoeLiteBrowserSection(
    onFullscreenChanged: (Boolean) -> Unit,
    onPlayDetectedMedia: (
        title: String,
        streamUrl: String,
        refererUrl: String,
        userAgent: String,
        cookieHeader: String
    ) -> Unit
) {
    val pal = LocalJoePalette.current
    val context = LocalContext.current
    val activity = context as? Activity
    val focusManager = LocalFocusManager.current

    val homeUrl = "https://www.google.com"
    var addressText by remember { mutableStateOf(homeUrl) }
    var currentPageUrl by remember { mutableStateOf(homeUrl) }
    var currentPageTitle by remember { mutableStateOf("JOE Tarayıcı") }
    var pageProgress by remember { mutableIntStateOf(100) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var desktopMode by remember { mutableStateOf(false) }
    var detectedStreams by remember { mutableStateOf<List<String>>(emptyList()) }
    var showStreamsDialog by remember { mutableStateOf(false) }
    var showBookmarksDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customFullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    var bookmarks by remember { mutableStateOf(JoeBrowserStorage.loadBookmarks(context)) }
    var history by remember { mutableStateOf(JoeBrowserStorage.loadHistory(context)) }

    val blockedHosts = remember {
        setOf(
            "doubleclick.net", "googlesyndication.com", "googleadservices.com",
            "adservice.google.com", "popads.net", "popcash.net", "propellerads.com",
            "exoclick.com", "taboola.com", "outbrain.com", "adnxs.com"
        )
    }

    fun isMediaStreamUrl(raw: String): Boolean {
        val lower = raw.lowercase(Locale.ROOT)
        if (lower.startsWith("blob:") || lower.startsWith("data:") || lower.startsWith("javascript:")) {
            return false
        }
        if (lower.contains("googlesyndication") || lower.contains("doubleclick") || lower.contains("adsystem")) {
            return false
        }
        return lower.contains(".m3u8") ||
            lower.contains(".mp4") ||
            lower.contains(".mpd") ||
            lower.contains("playlist.m3u8") ||
            lower.contains("master.m3u8")
    }

    fun recordHistory(title: String, url: String) {
        if (url.isBlank() || url == "about:blank") return
        val stamp = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val cleanTitle = title.trim().ifBlank { url }
        val filtered = history.filterNot { it.url == url }
        val updated = (listOf(BrowserHistoryEntry(title = cleanTitle, url = url, visitedAt = stamp)) + filtered)
            .take(60)
        history = updated
        JoeBrowserStorage.saveHistory(context, updated)
    }

    fun toggleCurrentBookmark() {
        val targetUrl = currentPageUrl.trim()
        if (targetUrl.isEmpty()) return
        val exists = bookmarks.any { it.url.equals(targetUrl, ignoreCase = true) }
        val updated = if (exists) {
            bookmarks.filterNot { it.url.equals(targetUrl, ignoreCase = true) }
        } else {
            val shortTitle = currentPageTitle.trim()
                .takeIf { it.isNotBlank() && it != "JOE Tarayıcı" }
                ?.take(22)
                ?: uriHostOrTitle(targetUrl)
            listOf(BrowserBookmark(title = shortTitle, url = targetUrl)) + bookmarks
        }
        bookmarks = updated
        JoeBrowserStorage.saveBookmarks(context, updated)
    }

    fun exitWebFullscreen() {
        val viewToRemove = customFullscreenView
        val cb = customFullscreenCallback
        customFullscreenView = null
        customFullscreenCallback = null
        onFullscreenChanged(false)
        if (viewToRemove != null) {
            (viewToRemove.parent as? ViewGroup)?.removeView(viewToRemove)
        }
        runCatching { cb?.onCustomViewHidden() }
        activity?.enableImmersiveFullScreen()
    }

    LaunchedEffect(customFullscreenView) {
        val isFs = customFullscreenView != null
        onFullscreenChanged(isFs)
        if (isFs) {
            showFindBar = false
            showMoreMenu = false
            activity?.enableImmersiveFullScreen()
        }
    }

    val webView = remember {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(android.graphics.Color.parseColor("#070B12"))
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = false
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                useWideViewPort = true
                loadWithOverviewMode = true
                mediaPlaybackRequiresUserGesture = false
                cacheMode = WebSettings.LOAD_DEFAULT
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            }
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    pageProgress = newProgress
                    canGoBack = view?.canGoBack() == true
                    canGoForward = view?.canGoForward() == true
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    if (!title.isNullOrBlank()) {
                        currentPageTitle = title
                        val activeUrl = view?.url ?: currentPageUrl
                        recordHistory(title, activeUrl)
                    }
                }

                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    if (view == null) {
                        callback?.onCustomViewHidden()
                        return
                    }
                    if (customFullscreenView != null) {
                        callback?.onCustomViewHidden()
                        return
                    }
                    customFullscreenView = view
                    customFullscreenCallback = callback
                }

                override fun onHideCustomView() {
                    exitWebFullscreen()
                }
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val target = request?.url?.toString().orEmpty()
                    if (target.isBlank()) return false
                    if (!target.startsWith("http://") && !target.startsWith("https://")) {
                        return true
                    }
                    addressText = target
                    currentPageUrl = target
                    return false
                }

                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?
                ): WebResourceResponse? {
                    val reqUrl = request?.url?.toString().orEmpty()
                    val host = request?.url?.host?.lowercase(Locale.ROOT).orEmpty()
                    if (blockedHosts.any { host == it || host.endsWith(".$it") }) {
                        return WebResourceResponse(
                            "text/plain",
                            "UTF-8",
                            ByteArrayInputStream(ByteArray(0))
                        )
                    }
                    if (isMediaStreamUrl(reqUrl)) {
                        post {
                            if (reqUrl !in detectedStreams) {
                                detectedStreams = (listOf(reqUrl) + detectedStreams).take(12)
                            }
                        }
                    }
                    return super.shouldInterceptRequest(view, request)
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    if (!url.isNullOrBlank()) {
                        addressText = url
                        currentPageUrl = url
                    }
                    canGoBack = view?.canGoBack() == true
                    canGoForward = view?.canGoForward() == true
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    if (!url.isNullOrBlank()) {
                        addressText = url
                        currentPageUrl = url
                        recordHistory(view?.title ?: currentPageTitle, url)
                    }
                    canGoBack = view?.canGoBack() == true
                    canGoForward = view?.canGoForward() == true
                }
            }
            loadUrl(homeUrl)
        }
    }

    fun launchStreamWithHeaders(streamUrl: String) {
        exitWebFullscreen()
        val activeUrl = webView.url?.takeIf { it.isNotBlank() } ?: currentPageUrl
        val activeUa = webView.settings.userAgentString.orEmpty()
        val cookies = runCatching {
            CookieManager.getInstance().getCookie(streamUrl)
                ?: CookieManager.getInstance().getCookie(activeUrl)
                ?: ""
        }.getOrDefault("")
        onPlayDetectedMedia(currentPageTitle, streamUrl, activeUrl, activeUa, cookies)
    }

    fun navigateToInput(rawInput: String) {
        exitWebFullscreen()
        showFindBar = false
        showMoreMenu = false
        webView.clearMatches()
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return
        val targetUrl = when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
            else -> "https://www.google.com/search?q=${URLEncoder.encode(trimmed, "UTF-8")}"
        }
        detectedStreams = emptyList()
        addressText = targetUrl
        currentPageUrl = targetUrl
        webView.loadUrl(targetUrl)
        focusManager.clearFocus()
    }

    fun copyCurrentUrl() {
        val target = webView.url?.takeIf { it.isNotBlank() } ?: currentPageUrl
        if (target.isBlank()) return
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("JOE Tarayıcı Bağlantısı", target))
        Toast.makeText(context, "Bağlantı kopyalandı", Toast.LENGTH_SHORT).show()
    }

    fun shareCurrentUrl() {
        val target = webView.url?.takeIf { it.isNotBlank() } ?: currentPageUrl
        if (target.isBlank()) return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, currentPageTitle)
            putExtra(Intent.EXTRA_TEXT, target)
        }
        context.startActivity(Intent.createChooser(intent, "Bağlantıyı Paylaş"))
    }

    BackHandler(enabled = customFullscreenView != null || showFindBar || canGoBack || webView.canGoBack()) {
        if (customFullscreenView != null) {
            exitWebFullscreen()
        } else if (showFindBar) {
            showFindBar = false
            findQuery = ""
            webView.clearMatches()
        } else if (webView.canGoBack()) {
            webView.goBack()
            canGoBack = webView.canGoBack()
            canGoForward = webView.canGoForward()
        } else {
            canGoBack = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            exitWebFullscreen()
            runCatching {
                webView.clearMatches()
                webView.stopLoading()
                webView.clearHistory()
                webView.clearCache(true)
                webView.destroy()
            }
        }
    }

    val isBookmarked = bookmarks.any { it.url.equals(currentPageUrl.trim(), ignoreCase = true) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(pal.background)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pal.surface)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = {
                        if (webView.canGoBack()) {
                            webView.goBack()
                            canGoBack = webView.canGoBack()
                            canGoForward = webView.canGoForward()
                        }
                    },
                    enabled = canGoBack || webView.canGoBack(),
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowBack,
                        contentDescription = "Geri",
                        tint = if (canGoBack || webView.canGoBack()) pal.textPrimary else pal.textSecondary.copy(alpha = 0.4f),
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = {
                        if (webView.canGoForward()) {
                            webView.goForward()
                            canGoBack = webView.canGoBack()
                            canGoForward = webView.canGoForward()
                        }
                    },
                    enabled = canGoForward || webView.canGoForward(),
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowForward,
                        contentDescription = "İleri",
                        tint = if (canGoForward || webView.canGoForward()) pal.textPrimary else pal.textSecondary.copy(alpha = 0.4f),
                        modifier = Modifier.size(19.dp)
                    )
                }

                OutlinedTextField(
                    value = addressText,
                    onValueChange = { addressText = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "Ara veya site adresi gir...",
                            color = pal.textSecondary,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    },
                    trailingIcon = {
                        if (addressText.isNotEmpty()) {
                            IconButton(
                                onClick = { addressText = "" },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Temizle",
                                    tint = pal.textSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { navigateToInput(addressText) }),
                    shape = RoundedCornerShape(18.dp),
                    textStyle = LocalTextStyle.current.copy(
                        color = pal.textPrimary,
                        fontSize = 12.sp
                    ),
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = {
                        if (pageProgress < 100) webView.stopLoading() else webView.reload()
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (pageProgress < 100) Icons.Rounded.Close else Icons.Rounded.Refresh,
                        contentDescription = "Yenile",
                        tint = pal.accentBright,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (pageProgress in 1..99) {
                LinearProgressIndicator(
                    progress = { pageProgress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                    color = pal.accentBright,
                    trackColor = pal.surface
                )
            }

            if (showFindBar) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(pal.card)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = findQuery,
                        onValueChange = { q ->
                            findQuery = q
                            if (q.isNotBlank()) {
                                webView.findAllAsync(q)
                            } else {
                                webView.clearMatches()
                            }
                        },
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = "Sayfada kelime ara...",
                                color = pal.textSecondary,
                                fontSize = 12.sp
                            )
                        },
                        textStyle = LocalTextStyle.current.copy(
                            color = pal.textPrimary,
                            fontSize = 12.sp
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = { webView.findNext(false) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Önceki",
                            tint = pal.textPrimary
                        )
                    }

                    IconButton(
                        onClick = { webView.findNext(true) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Sonraki",
                            tint = pal.textPrimary
                        )
                    }

                    IconButton(
                        onClick = {
                            showFindBar = false
                            findQuery = ""
                            webView.clearMatches()
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Kapat",
                            tint = pal.textSecondary
                        )
                    }
                }
            }

            AndroidView(
                factory = { webView },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pal.surface)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(pal.accentPrimary.copy(alpha = 0.25f))
                        .border(1.dp, pal.accentBright, RoundedCornerShape(14.dp))
                        .clickable { showBookmarksDialog = true }
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmark,
                            contentDescription = null,
                            tint = pal.accentBright,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Yer İmleri (${bookmarks.size})",
                            color = pal.accentBright,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(bookmarks) { bm ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(pal.card)
                                .border(1.dp, pal.borderMuted, RoundedCornerShape(14.dp))
                                .clickable { navigateToInput(bm.url) }
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = bm.title,
                                color = pal.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (detectedStreams.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(pal.accentPrimary)
                            .clickable {
                                if (detectedStreams.size == 1) {
                                    launchStreamWithHeaders(detectedStreams.first())
                                } else {
                                    showStreamsDialog = true
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "(${detectedStreams.size})",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Box {
                    IconButton(
                        onClick = { showMoreMenu = true },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Menü",
                            tint = pal.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (isBookmarked) "Yer İmlerinden Kaldır" else "Yer İmlerine Ekle",
                                    color = pal.textPrimary,
                                    fontSize = 13.sp
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkAdd,
                                    contentDescription = null,
                                    tint = pal.accentBright
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                toggleCurrentBookmark()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text("Geçmiş (${history.size})", color = pal.textPrimary, fontSize = 13.sp)
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = pal.accentBright
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                showHistoryDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text("Sayfada Bul", color = pal.textPrimary, fontSize = 13.sp)
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = pal.accentBright
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                showFindBar = !showFindBar
                                if (!showFindBar) {
                                    findQuery = ""
                                    webView.clearMatches()
                                } else if (findQuery.isNotBlank()) {
                                    webView.findAllAsync(findQuery)
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text("Bağlantıyı Kopyala", color = pal.textPrimary, fontSize = 13.sp)
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    tint = pal.accentBright
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                copyCurrentUrl()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text("Paylaş", color = pal.textPrimary, fontSize = 13.sp)
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = null,
                                    tint = pal.accentBright
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                shareCurrentUrl()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (desktopMode) "Masaüstü Görünüm: Açık" else "Masaüstü Görünüm: Kapalı",
                                    color = if (desktopMode) pal.accentBright else pal.textPrimary,
                                    fontSize = 13.sp
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (desktopMode) Icons.Rounded.DesktopWindows else Icons.Rounded.Language,
                                    contentDescription = null,
                                    tint = if (desktopMode) pal.accentBright else pal.textSecondary
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                desktopMode = !desktopMode
                                webView.settings.userAgentString = if (desktopMode) {
                                    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
                                } else {
                                    null
                                }
                                webView.reload()
                            }
                        )
                    }
                }
            }
        }

        customFullscreenView?.let { fsView ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                AndroidView(
                    factory = {
                        FrameLayout(it).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            setBackgroundColor(android.graphics.Color.BLACK)
                            (fsView.parent as? ViewGroup)?.removeView(fsView)
                            addView(
                                fsView,
                                ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    if (showBookmarksDialog) {
        AlertDialog(
            onDismissRequest = { showBookmarksDialog = false },
            containerColor = pal.card,
            titleContentColor = pal.textPrimary,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Yer İmleri", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    TextButton(onClick = { toggleCurrentBookmark() }) {
                        Text(
                            text = if (isBookmarked) "Sayfayı Kaldır" else "Bu Sayfayı Ekle",
                            color = pal.accentBright,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (bookmarks.isEmpty()) {
                        Text(
                            text = "Kayıtlı yer imi yok.",
                            color = pal.textSecondary,
                            fontSize = 12.sp
                        )
                    } else {
                        bookmarks.forEach { bm ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(pal.surface)
                                    .border(1.dp, pal.borderMuted, RoundedCornerShape(8.dp))
                                    .clickable {
                                        showBookmarksDialog = false
                                        navigateToInput(bm.url)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bm.title,
                                        color = pal.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = bm.url,
                                        color = pal.textSecondary,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val updated = bookmarks.filterNot { it.url == bm.url }
                                        bookmarks = updated
                                        JoeBrowserStorage.saveBookmarks(context, updated)
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Sil",
                                        tint = pal.textSecondary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBookmarksDialog = false }) {
                    Text("Kapat", color = pal.textSecondary)
                }
            }
        )
    }

    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            containerColor = pal.card,
            titleContentColor = pal.textPrimary,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tarayıcı Geçmişi", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    if (history.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                history = emptyList()
                                JoeBrowserStorage.saveHistory(context, emptyList())
                            }
                        ) {
                            Text(
                                text = "Temizle",
                                color = pal.accentBright,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (history.isEmpty()) {
                        Text(
                            text = "Henüz geçmiş kaydı yok.",
                            color = pal.textSecondary,
                            fontSize = 12.sp
                        )
                    } else {
                        history.forEach { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(pal.surface)
                                    .border(1.dp, pal.borderMuted, RoundedCornerShape(8.dp))
                                    .clickable {
                                        showHistoryDialog = false
                                        navigateToInput(entry.url)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.title,
                                        color = pal.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = entry.url,
                                        color = pal.textSecondary,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (entry.visitedAt.isNotBlank()) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = entry.visitedAt,
                                        color = pal.accentBright,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistoryDialog = false }) {
                    Text("Kapat", color = pal.textSecondary)
                }
            }
        )
    }

    if (showStreamsDialog && detectedStreams.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showStreamsDialog = false },
            containerColor = pal.card,
            titleContentColor = pal.textPrimary,
            title = {
                Text("Yakalanan Video Akışları", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    detectedStreams.forEachIndexed { idx, streamLink ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(pal.surface)
                                .border(1.dp, pal.borderMuted, RoundedCornerShape(8.dp))
                                .clickable {
                                    showStreamsDialog = false
                                    launchStreamWithHeaders(streamLink)
                                }
                                .padding(9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${idx + 1}. $streamLink",
                                color = pal.textPrimary,
                                fontSize = 11.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Oynat",
                                tint = pal.accentBright,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStreamsDialog = false }) {
                    Text("Kapat", color = pal.textSecondary)
                }
            }
        )
    }
}

private fun uriHostOrTitle(rawUrl: String): String {
    return runCatching {
        URL(rawUrl).host.removePrefix("www.")
    }.getOrDefault(rawUrl).ifBlank { "Yer İmi" }
}

@Composable
private fun MediaDetailDialog(
    item: JoeChannelItem,
    playlist: JoePlaylist?,
    onDismiss: () -> Unit,
    onPlayMovie: (JoeChannelItem, String) -> Unit,
    onPlayEpisode: (JoeChannelItem, List<JoeEpisodeItem>, Int) -> Unit
) {
    val pal = LocalJoePalette.current
    var detailItem by remember(item.id) { mutableStateOf(item) }
    var episodes by remember(item.id) { mutableStateOf<List<JoeEpisodeItem>>(emptyList()) }
    var isLoadingDetails by remember(item.id) { mutableStateOf(true) }

    LaunchedEffect(item.id) {
        isLoadingDetails = true
        if (item.category == MediaCategory.SERIES) {
            val (enriched, epList) = JoePlaylistFetcher.fetchSeriesDetailsAndEpisodes(item, playlist)
            detailItem = enriched
            episodes = epList
        } else if (item.category == MediaCategory.MOVIE) {
            detailItem = JoePlaylistFetcher.fetchVodDetails(item, playlist)
        }
        isLoadingDetails = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = pal.card,
        titleContentColor = pal.textPrimary,
        textContentColor = pal.textSecondary,
        title = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                JoeNetworkPoster(
                    url = detailItem.posterUrl,
                    fallbackTitle = detailItem.title,
                    modifier = Modifier
                        .width(64.dp)
                        .height(92.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, pal.borderMuted, RoundedCornerShape(8.dp))
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = detailItem.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = pal.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val badges = listOfNotNull(
                        detailItem.year.takeIf { it.isNotBlank() },
                        detailItem.rating.takeIf { it.isNotBlank() && it != "0" && it != "0.0" }?.let { "★ $it" },
                        detailItem.duration.takeIf { it.isNotBlank() }
                    )
                    if (badges.isNotEmpty()) {
                        Text(
                            text = badges.joinToString(" • "),
                            color = pal.accentBright,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    val genreText = detailItem.genre.ifBlank { detailItem.group }
                    if (genreText.isNotBlank()) {
                        Text(
                            text = genreText,
                            color = pal.textSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isLoadingDetails) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            color = pal.accentBright,
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "İçerik bilgileri yükleniyor...",
                            color = pal.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                Text(
                    text = detailItem.plot.ifBlank {
                        if (isLoadingDetails) "" else "Sunucu bu içerik için özet metni sağlamıyor."
                    },
                    color = pal.textPrimary.copy(alpha = 0.9f),
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )

                if (detailItem.director.isNotBlank()) {
                    Text(
                        text = "Yönetmen: ${detailItem.director}",
                        color = pal.textSecondary,
                        fontSize = 11.sp
                    )
                }

                if (detailItem.cast.isNotBlank()) {
                    Text(
                        text = "Oyuncular: ${detailItem.cast}",
                        color = pal.textSecondary,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (detailItem.category == MediaCategory.SERIES && !isLoadingDetails) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Bölümler (${episodes.size})",
                        color = pal.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    if (episodes.isEmpty()) {
                        Text(
                            text = "Bölüm listesi alınamadı.",
                            color = pal.textSecondary,
                            fontSize = 12.sp
                        )
                    } else {
                        episodes.forEachIndexed { idx, ep ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(pal.surface)
                                    .border(1.dp, pal.borderMuted, RoundedCornerShape(8.dp))
                                    .clickable { onPlayEpisode(detailItem, episodes, idx) }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = ep.title,
                                    color = pal.textPrimary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Bölümü Oynat",
                                    tint = pal.accentBright,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (detailItem.category == MediaCategory.MOVIE && detailItem.streamUrl.isNotBlank()) {
                Button(
                    onClick = { onPlayMovie(detailItem, detailItem.streamUrl) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = pal.accentPrimary,
                        contentColor = pal.textPrimary
                    )
                ) {
                    Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Filmi Oynat", fontWeight = FontWeight.Bold)
                }
            } else if (detailItem.category == MediaCategory.SERIES && episodes.isNotEmpty()) {
                Button(
                    onClick = { onPlayEpisode(detailItem, episodes, 0) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = pal.accentPrimary,
                        contentColor = pal.textPrimary
                    )
                ) {
                    Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("İlk Bölümü Oynat", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat", color = pal.textSecondary)
            }
        }
    )
}

@OptIn(UnstableApi::class)
@Composable
fun JoeVideoPlayerScreen(
    session: JoePlaybackSession,
    channels: List<JoeChannelItem>,
    initialResizeModeIndex: Int = 1,
    onSelectChannel: (JoeChannelItem) -> Unit,
    onSelectEpisode: (Int, JoeChannelItem, List<JoeEpisodeItem>) -> Unit,
    onClosePlayer: () -> Unit
) {
    val pal = LocalJoePalette.current
    val context = LocalContext.current
    val activity = context as? Activity

    val currentChannel = session.channel
    val streamUrl = session.streamUrl
    val isLiveMode = currentChannel.isLive && session.episodes.isEmpty()
    val canSwitchChannel = channels.isNotEmpty() && session.episodes.isEmpty() && !session.returnToBrowserOnClose
    val hasPrevEpisode = session.episodes.isNotEmpty() && session.currentEpisodeIndex > 0
    val hasNextEpisode = session.episodes.isNotEmpty() &&
        session.currentEpisodeIndex in 0 until (session.episodes.size - 1)

    var isOverlayVisible by remember { mutableStateOf(true) }
    var showChannelDrawer by remember { mutableStateOf(false) }
    var interactionTick by remember { mutableIntStateOf(0) }

    var selectedTrackIndex by remember { mutableIntStateOf(0) }
    var selectedQualityIndex by remember { mutableIntStateOf(0) }
    var playbackSpeedIndex by remember { mutableIntStateOf(0) }
    var resizeModeIndex by remember(initialResizeModeIndex) {
        mutableIntStateOf(initialResizeModeIndex.coerceIn(0, 2))
    }
    var decoderFallbackAttempted by remember(streamUrl) { mutableStateOf(false) }

    var playerError by remember { mutableStateOf<String?>(null) }
    var isBuffering by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var currentPosMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }

    val primaryButtonFocus = remember { FocusRequester() }
    val retryButtonFocus = remember { FocusRequester() }
    val drawerFocus = remember { FocusRequester() }
    val rootFocus = remember { FocusRequester() }

    val resizeModes = listOf(
        AspectRatioFrameLayout.RESIZE_MODE_FIT to "Sığdır",
        AspectRatioFrameLayout.RESIZE_MODE_FILL to "Tam Ekran",
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "Yakınlaştır"
    )
    val speedOptions = listOf(1.0f to "1.0x", 1.25f to "1.25x", 1.5f to "1.5x")
    val trackOptions = listOf("TR Dublaj", "TR Altyazı", "EN Altyazı", "Orijinal")
    val qualityOptions = listOf("Oto", "720p", "1080p")

    val lowEndLoadControl = remember {
        DefaultLoadControl.Builder()
            .setBufferDurationsMs(6_000, 18_000, 900, 1_800)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()
    }

    val renderersFactory = remember {
        DefaultRenderersFactory(context).apply {
            setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
            setEnableDecoderFallback(true)
        }
    }

    val exoPlayer = remember(session.refererUrl, session.userAgent, session.cookieHeader) {
        val headers = mutableMapOf<String, String>()
        if (session.refererUrl.isNotBlank()) {
            headers["Referer"] = session.refererUrl
            runCatching {
                val uri = URL(session.refererUrl)
                val origin = "${uri.protocol}://${uri.host}" +
                    if (uri.port in 1..65535) ":${uri.port}" else ""
                headers["Origin"] = origin
            }
        }
        if (session.cookieHeader.isNotBlank()) {
            headers["Cookie"] = session.cookieHeader
        }

        val effectiveUa = session.userAgent.ifBlank {
            "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
        }

        val dataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(effectiveUa)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(12000)
            .setReadTimeoutMs(15000)
            .apply {
                if (headers.isNotEmpty()) {
                    setDefaultRequestProperties(headers)
                }
            }

        ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setLoadControl(lowEndLoadControl)
            .build()
            .apply {
                playWhenReady = true
                JoePlaybackRegistry.register(this)
            }
    }

    fun releasePlayerNow() {
        runCatching {
            exoPlayer.playWhenReady = false
            exoPlayer.pause()
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
        }
        JoePlaybackRegistry.unregister(exoPlayer)
    }

    fun formatDuration(ms: Long): String {
        val totalSec = (ms.coerceAtLeast(0L) / 1000L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return if (hours > 0L) {
            String.format(Locale.ROOT, "%d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(Locale.ROOT, "%02d:%02d", mins, secs)
        }
    }

    fun switchChannelByOffset(offset: Int, keepOverlayBrief: Boolean = true) {
        if (channels.isEmpty()) return
        playerError = null
        isBuffering = true
        val currentIdx = channels.indexOfFirst { it.id == currentChannel.id }
        val targetIdx = if (currentIdx == -1) {
            0
        } else {
            (currentIdx + offset + channels.size) % channels.size
        }
        onSelectChannel(channels[targetIdx])
        isOverlayVisible = keepOverlayBrief
        interactionTick++
    }

    fun exitFullScreenAndClose() {
        releasePlayerNow()
        activity?.enableImmersiveFullScreen()
        onClosePlayer()
    }

    LaunchedEffect(isOverlayVisible, interactionTick, showChannelDrawer, playerError) {
        if (isOverlayVisible && !showChannelDrawer && playerError == null) {
            delay(2500L)
            isOverlayVisible = false
            runCatching { rootFocus.requestFocus() }
        }
    }

    LaunchedEffect(isOverlayVisible, showChannelDrawer) {
        if (showChannelDrawer) {
            delay(60L)
            runCatching { drawerFocus.requestFocus() }
        } else if (isOverlayVisible) {
            delay(60L)
            runCatching { primaryButtonFocus.requestFocus() }
        } else {
            runCatching { rootFocus.requestFocus() }
        }
    }

    LaunchedEffect(playerError) {
        if (playerError != null) {
            delay(60L)
            runCatching { retryButtonFocus.requestFocus() }
        }
    }

    LaunchedEffect(exoPlayer, isOverlayVisible, isPlaying) {
        while (isOverlayVisible && isPlaying) {
            currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            val rawDur = exoPlayer.duration
            durationMs = if (rawDur != C.TIME_UNSET && rawDur > 0L) rawDur else 0L
            delay(750L)
        }
    }

    BackHandler {
        when {
            showChannelDrawer -> {
                showChannelDrawer = false
                interactionTick++
                runCatching {
                    if (playerError != null) retryButtonFocus.requestFocus() else rootFocus.requestFocus()
                }
            }
            isOverlayVisible -> {
                isOverlayVisible = false
                runCatching { rootFocus.requestFocus() }
            }
            else -> exitFullScreenAndClose()
        }
    }

    LaunchedEffect(Unit) {
        activity?.enableImmersiveFullScreen()
        runCatching { rootFocus.requestFocus() }
    }

    LaunchedEffect(streamUrl, exoPlayer) {
        playerError = null
        isBuffering = true
        currentPosMs = 0L
        durationMs = 0L
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        exoPlayer.setMediaItem(MediaItem.fromUri(streamUrl))
        exoPlayer.playbackParameters = PlaybackParameters(speedOptions[playbackSpeedIndex].first)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    DisposableEffect(exoPlayer, streamUrl) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
            }

            override fun onPlayerError(error: PlaybackException) {
                if (error.errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED && !decoderFallbackAttempted) {
                    decoderFallbackAttempted = true
                    selectedQualityIndex = 1
                    val fallbackParams = exoPlayer.trackSelectionParameters.buildUpon()
                        .setMaxVideoSizeSd()
                        .build()
                    exoPlayer.trackSelectionParameters = fallbackParams
                    isBuffering = true
                    playerError = null
                    exoPlayer.stop()
                    exoPlayer.clearMediaItems()
                    exoPlayer.setMediaItem(MediaItem.fromUri(streamUrl))
                    exoPlayer.prepare()
                    exoPlayer.playWhenReady = true
                    return
                }
                isBuffering = false
                playerError = "Yayın açılamadı (${error.errorCodeName})"
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    LaunchedEffect(playbackSpeedIndex) {
        exoPlayer.playbackParameters = PlaybackParameters(speedOptions[playbackSpeedIndex].first)
    }

    LaunchedEffect(selectedTrackIndex, selectedQualityIndex) {
        val paramsBuilder = exoPlayer.trackSelectionParameters.buildUpon()
        when (trackOptions[selectedTrackIndex]) {
            "TR Dublaj" -> paramsBuilder
                .setPreferredAudioLanguages("tr", "tur", "tr-TR")
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            "TR Altyazı" -> paramsBuilder
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .setPreferredTextLanguages("tr", "tur", "tr-TR")
            "EN Altyazı" -> paramsBuilder
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .setPreferredTextLanguages("en", "eng", "en-US")
            "Orijinal" -> paramsBuilder
                .setPreferredAudioLanguages()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        }
        when (qualityOptions[selectedQualityIndex]) {
            "720p" -> paramsBuilder.setMaxVideoSizeSd()
            else -> paramsBuilder.clearVideoSizeConstraints()
        }
        exoPlayer.trackSelectionParameters = paramsBuilder.build()
    }

    DisposableEffect(exoPlayer) {
        val window = activity?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            releasePlayerNow()
            exoPlayer.release()
            activity?.enableImmersiveFullScreen()
        }
    }

    val currentResizeMode = resizeModes[resizeModeIndex].first
    val progressFraction = if (durationMs > 0L) {
        (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocus)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    interactionTick++
                    when (event.key) {
                        Key.DirectionCenter, Key.Enter -> {
                            if (playerError == null && !showChannelDrawer && !isOverlayVisible) {
                                isOverlayVisible = true
                                return@onPreviewKeyEvent true
                            }
                        }
                        Key.DirectionUp, Key.ChannelUp -> {
                            if (!showChannelDrawer && (isLiveMode || canSwitchChannel)) {
                                switchChannelByOffset(-1, keepOverlayBrief = true)
                                return@onPreviewKeyEvent true
                            }
                        }
                        Key.DirectionDown, Key.ChannelDown -> {
                            if (!showChannelDrawer && (isLiveMode || canSwitchChannel)) {
                                switchChannelByOffset(1, keepOverlayBrief = true)
                                return@onPreviewKeyEvent true
                            } else if (playerError == null && !showChannelDrawer && !isOverlayVisible) {
                                isOverlayVisible = true
                                return@onPreviewKeyEvent true
                            }
                        }
                        Key.DirectionLeft -> {
                            if (playerError == null && !showChannelDrawer && !isLiveMode) {
                                exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                                isOverlayVisible = true
                                return@onPreviewKeyEvent true
                            }
                        }
                        Key.DirectionRight -> {
                            if (playerError == null && !showChannelDrawer && !isLiveMode) {
                                val target = exoPlayer.currentPosition + 10_000L
                                val maxDur = if (durationMs > 0L) durationMs else target
                                exoPlayer.seekTo(target.coerceAtMost(maxDur))
                                isOverlayVisible = true
                                return@onPreviewKeyEvent true
                            }
                        }
                        Key.MediaPlayPause -> {
                            if (playerError == null) {
                                if (isPlaying) exoPlayer.pause() else exoPlayer.play()
                                isOverlayVisible = true
                                return@onPreviewKeyEvent true
                            }
                        }
                    }
                }
                false
            }
            .clickable {
                if (showChannelDrawer) {
                    showChannelDrawer = false
                } else if (playerError == null) {
                    isOverlayVisible = !isOverlayVisible
                }
                interactionTick++
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = currentResizeMode
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view ->
                view.player = exoPlayer
                view.resizeMode = currentResizeMode
            },
            modifier = Modifier.fillMaxSize()
        )

        if (isBuffering && playerError == null) {
            CircularProgressIndicator(
                color = pal.accentBright,
                strokeWidth = 4.dp,
                modifier = Modifier
                    .size(54.dp)
                    .align(Alignment.Center)
            )
        }

        playerError?.let { errText ->
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = 540.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(pal.card)
                    .border(2.dp, pal.accentBright, RoundedCornerShape(16.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = currentChannel.title,
                    color = pal.accentBright,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = errText,
                    color = pal.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Yayın çözümlenemedi veya kaynak yanıt vermiyor. ▲/▼ tuşları veya alttaki düğmelerle kanal değiştirebilirsin.",
                    color = pal.textSecondary,
                    fontSize = 12.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TvPlayerActionButton(
                        icon = Icons.Rounded.Refresh,
                        label = "Tekrar Dene",
                        isPrimary = true,
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(retryButtonFocus),
                        onClick = {
                            playerError = null
                            isBuffering = true
                            exoPlayer.stop()
                            exoPlayer.clearMediaItems()
                            exoPlayer.setMediaItem(MediaItem.fromUri(streamUrl))
                            exoPlayer.prepare()
                            exoPlayer.playWhenReady = true
                        }
                    )
                    if (canSwitchChannel) {
                        TvPlayerActionButton(
                            icon = Icons.Rounded.SkipPrevious,
                            label = "Önceki",
                            modifier = Modifier.weight(1f),
                            onClick = { switchChannelByOffset(-1, keepOverlayBrief = true) }
                        )
                        TvPlayerActionButton(
                            icon = Icons.Rounded.SkipNext,
                            label = "Sonraki",
                            modifier = Modifier.weight(1f),
                            onClick = { switchChannelByOffset(1, keepOverlayBrief = true) }
                        )
                        TvPlayerActionButton(
                            icon = Icons.Rounded.QueueMusic,
                            label = "Kanallar",
                            isPrimary = showChannelDrawer,
                            modifier = Modifier.weight(1f),
                            onClick = { showChannelDrawer = !showChannelDrawer }
                        )
                    }
                    TvPlayerActionButton(
                        icon = Icons.Rounded.ArrowBack,
                        label = "Geri Dön",
                        modifier = Modifier.weight(1f),
                        onClick = { exitFullScreenAndClose() }
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = isOverlayVisible && playerError == null && !showChannelDrawer,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.82f),
                                Color.Transparent,
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.92f)
                            )
                        )
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isLiveMode) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(pal.liveBadge)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "CANLI",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            Text(
                                text = currentChannel.title,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (currentChannel.subtitle.isNotBlank()) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = currentChannel.subtitle,
                                color = pal.textSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(pal.card.copy(alpha = 0.85f))
                            .border(1.dp, pal.borderMuted, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (isLiveMode) "▲▼ Anında Kanal • GERİ Çıkış" else "◀▶ 10sn Sar • GERİ Çıkış",
                            color = pal.accentBright,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!isLiveMode && durationMs > 0L) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = formatDuration(currentPosMs),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            LinearProgressIndicator(
                                progress = { progressFraction },
                                color = pal.accentBright,
                                trackColor = Color.White.copy(alpha = 0.25f),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                            Text(
                                text = formatDuration(durationMs),
                                color = pal.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            TvPlayerActionButton(
                                icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                label = if (isPlaying) "Duraklat" else "Oynat",
                                isPrimary = true,
                                modifier = Modifier.focusRequester(primaryButtonFocus),
                                onClick = {
                                    interactionTick++
                                    if (isPlaying) exoPlayer.pause() else exoPlayer.play()
                                }
                            )
                        }

                        if (!isLiveMode) {
                            item {
                                TvPlayerActionButton(
                                    icon = Icons.Rounded.Replay10,
                                    label = "-10 sn",
                                    onClick = {
                                        interactionTick++
                                        exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                                    }
                                )
                            }
                            item {
                                TvPlayerActionButton(
                                    icon = Icons.Rounded.Forward10,
                                    label = "+10 sn",
                                    onClick = {
                                        interactionTick++
                                        val target = exoPlayer.currentPosition + 10_000L
                                        val maxDur = if (durationMs > 0L) durationMs else target
                                        exoPlayer.seekTo(target.coerceAtMost(maxDur))
                                    }
                                )
                            }
                        }

                        if (session.episodes.size > 1) {
                            item {
                                TvPlayerActionButton(
                                    icon = Icons.Rounded.SkipPrevious,
                                    label = "Önceki Bölüm",
                                    enabled = hasPrevEpisode,
                                    onClick = {
                                        interactionTick++
                                        onSelectEpisode(session.currentEpisodeIndex - 1, currentChannel, session.episodes)
                                    }
                                )
                            }
                            item {
                                TvPlayerActionButton(
                                    icon = Icons.Rounded.SkipNext,
                                    label = "Sonraki Bölüm",
                                    enabled = hasNextEpisode,
                                    onClick = {
                                        interactionTick++
                                        onSelectEpisode(session.currentEpisodeIndex + 1, currentChannel, session.episodes)
                                    }
                                )
                            }
                        }

                        if (canSwitchChannel) {
                            item {
                                TvPlayerActionButton(
                                    icon = Icons.Rounded.QueueMusic,
                                    label = "Kanallar",
                                    isPrimary = showChannelDrawer,
                                    onClick = {
                                        interactionTick++
                                        showChannelDrawer = !showChannelDrawer
                                    }
                                )
                            }
                        }

                        item {
                            TvPlayerActionButton(
                                icon = Icons.Rounded.Subtitles,
                                label = trackOptions[selectedTrackIndex],
                                onClick = {
                                    interactionTick++
                                    selectedTrackIndex = (selectedTrackIndex + 1) % trackOptions.size
                                }
                            )
                        }

                        item {
                            TvPlayerActionButton(
                                icon = Icons.Rounded.HighQuality,
                                label = "Kalite: ${qualityOptions[selectedQualityIndex]}",
                                onClick = {
                                    interactionTick++
                                    selectedQualityIndex = (selectedQualityIndex + 1) % qualityOptions.size
                                }
                            )
                        }

                        item {
                            TvPlayerActionButton(
                                icon = Icons.Rounded.AspectRatio,
                                label = resizeModes[resizeModeIndex].second,
                                onClick = {
                                    interactionTick++
                                    resizeModeIndex = (resizeModeIndex + 1) % resizeModes.size
                                }
                            )
                        }

                        if (!isLiveMode) {
                            item {
                                TvPlayerActionButton(
                                    icon = Icons.Rounded.Speed,
                                    label = "Hız: ${speedOptions[playbackSpeedIndex].second}",
                                    onClick = {
                                        interactionTick++
                                        playbackSpeedIndex = (playbackSpeedIndex + 1) % speedOptions.size
                                    }
                                )
                            }
                        }

                        item {
                            TvPlayerActionButton(
                                icon = Icons.Rounded.Close,
                                label = "Çıkış",
                                onClick = { exitFullScreenAndClose() }
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showChannelDrawer && channels.isNotEmpty(),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            PlayerSatelliteChannelOverlay(
                channels = channels,
                currentChannel = currentChannel,
                focusRequester = drawerFocus,
                onDismiss = {
                    showChannelDrawer = false
                    interactionTick++
                    runCatching { rootFocus.requestFocus() }
                },
                onSelectChannel = { chosen ->
                    playerError = null
                    isBuffering = true
                    onSelectChannel(chosen)
                    showChannelDrawer = false
                    interactionTick++
                }
            )
        }
    }
}

@Composable
private fun PlayerSatelliteChannelOverlay(
    channels: List<JoeChannelItem>,
    currentChannel: JoeChannelItem,
    focusRequester: FocusRequester,
    onDismiss: () -> Unit,
    onSelectChannel: (JoeChannelItem) -> Unit
) {
    val categories = remember(channels) {
        val distinct = channels.map { it.group.trim().ifBlank { "ULUSAL" } }.distinct()
        listOf("TÜMÜ") + distinct
    }

    var selectedCategoryIndex by remember { mutableIntStateOf(0) }
    var activeColumn by remember { mutableIntStateOf(1) }
    var favoriteIds by remember { mutableStateOf(setOf<String>()) }
    var showFavoritesOnly by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearchBox by remember { mutableStateOf(false) }
    var activeAudioLangIndex by remember { mutableIntStateOf(0) }
    val audioLangs = listOf("TR", "ORJ", "EN")

    val currentCategoryName = categories.getOrElse(selectedCategoryIndex) { "TÜMÜ" }

    val filteredChannels = remember(
        channels,
        currentCategoryName,
        showFavoritesOnly,
        favoriteIds,
        searchQuery
    ) {
        channels.filter { ch ->
            val catMatch = if (showFavoritesOnly) {
                favoriteIds.contains(ch.id)
            } else if (currentCategoryName == "TÜMÜ") {
                true
            } else {
                val grp = ch.group.trim().uppercase(Locale.ROOT)
                val catUpper = currentCategoryName.uppercase(Locale.ROOT)
                grp == catUpper || grp.contains(catUpper) || catUpper.contains(grp)
            }
            val queryMatch = searchQuery.isBlank() ||
                ch.title.contains(searchQuery.trim(), ignoreCase = true) ||
                ch.group.contains(searchQuery.trim(), ignoreCase = true)
            catMatch && queryMatch
        }.ifEmpty {
            if (searchQuery.isBlank() && !showFavoritesOnly) channels else emptyList()
        }
    }

    var selectedChannelIndex by remember(currentCategoryName, showFavoritesOnly, searchQuery, channels.size) {
        val foundIdx = filteredChannels.indexOfFirst { it.id == currentChannel.id }
        mutableIntStateOf(if (foundIdx >= 0) foundIdx else 0)
    }

    val categoryListState = rememberLazyListState()
    val channelListState = rememberLazyListState()

    LaunchedEffect(selectedCategoryIndex) {
        if (categories.isNotEmpty()) {
            categoryListState.animateScrollToItem(selectedCategoryIndex.coerceIn(0, categories.lastIndex))
        }
    }

    LaunchedEffect(selectedChannelIndex, filteredChannels.size) {
        if (filteredChannels.isNotEmpty()) {
            channelListState.animateScrollToItem(selectedChannelIndex.coerceIn(0, filteredChannels.lastIndex))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.80f),
                        Color.Black.copy(alpha = 0.50f),
                        Color.Black.copy(alpha = 0.72f)
                    )
                )
            )
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.DirectionLeft -> {
                            activeColumn = 0
                            true
                        }
                        Key.DirectionRight -> {
                            activeColumn = 1
                            true
                        }
                        Key.DirectionUp -> {
                            if (activeColumn == 0) {
                                if (categories.isNotEmpty()) {
                                    selectedCategoryIndex =
                                        (selectedCategoryIndex - 1 + categories.size) % categories.size
                                }
                            } else {
                                if (filteredChannels.isNotEmpty()) {
                                    selectedChannelIndex =
                                        (selectedChannelIndex - 1 + filteredChannels.size) % filteredChannels.size
                                }
                            }
                            true
                        }
                        Key.DirectionDown -> {
                            if (activeColumn == 0) {
                                if (categories.isNotEmpty()) {
                                    selectedCategoryIndex = (selectedCategoryIndex + 1) % categories.size
                                }
                            } else {
                                if (filteredChannels.isNotEmpty()) {
                                    selectedChannelIndex =
                                        (selectedChannelIndex + 1) % filteredChannels.size
                                }
                            }
                            true
                        }
                        Key.DirectionCenter, Key.Enter -> {
                            if (activeColumn == 0) {
                                activeColumn = 1
                            } else {
                                filteredChannels.getOrNull(selectedChannelIndex)?.let(onSelectChannel)
                            }
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (showSearchBox) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.85f))
                        .padding(horizontal = 24.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        placeholder = {
                            Text("Kanal ara...", color = Color(0xFF94A3B8), fontSize = 13.sp)
                        },
                        textStyle = LocalTextStyle.current.copy(color = Color.White, fontSize = 13.sp),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        searchQuery = ""
                        showSearchBox = false
                    }) {
                        Text("Kapat", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .width(230.dp)
                        .fillMaxHeight()
                ) {
                    Text(
                        text = "Kategori:[${(selectedCategoryIndex + 1).coerceAtLeast(1)}/${categories.size.coerceAtLeast(1)}]",
                        color = if (activeColumn == 0) Color(0xFF38BDF8) else Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )

                    LazyColumn(
                        state = categoryListState,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(categories) { idx, catLabel ->
                            val isSelected = idx == selectedCategoryIndex
                            val isHighlighted = isSelected && activeColumn == 0
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            when {
                                                isHighlighted -> Color(0xFF00A8E8)
                                                isSelected -> Color.White.copy(alpha = 0.14f)
                                                else -> Color.Transparent
                                            }
                                        )
                                        .clickable {
                                            selectedCategoryIndex = idx
                                            activeColumn = 1
                                            selectedChannelIndex = 0
                                        }
                                        .padding(horizontal = 10.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = catLabel.uppercase(Locale.ROOT),
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = Color.White.copy(alpha = 0.35f)
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "[${if (filteredChannels.isEmpty()) 0 else selectedChannelIndex + 1}/${filteredChannels.size}]",
                            color = if (activeColumn == 1) Color(0xFF38BDF8) else Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    LazyColumn(
                        state = channelListState,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(filteredChannels, key = { _, item -> item.id }) { idx, ch ->
                            val isSelected = idx == selectedChannelIndex
                            val channelNo = String.format(Locale.ROOT, "%04d", idx + 1)

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            if (isSelected) Color(0xFF00A8E8) else Color.Transparent
                                        )
                                        .clickable {
                                            selectedChannelIndex = idx
                                            activeColumn = 1
                                            onSelectChannel(ch)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(44.dp)
                                            .height(26.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color.White.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (ch.posterUrl.isNotBlank()) {
                                            JoeNetworkPoster(
                                                url = ch.posterUrl,
                                                fallbackTitle = ch.title,
                                                fallbackIcon = Icons.Rounded.LiveTv,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Text(
                                                text = ch.title.take(3).uppercase(Locale.ROOT),
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1
                                            )
                                        }
                                    }

                                    Text(
                                        text = "$channelNo ${ch.title}",
                                        color = Color.White,
                                        fontSize = 17.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )

                                    if (favoriteIds.contains(ch.id)) {
                                        Text(
                                            text = "★",
                                            color = Color(0xFFFBBF24),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = Color.White.copy(alpha = 0.35f)
                                )
                            }
                        }
                    }
                }
            }

            TvSatelliteBottomBar(
                showFavoritesOnly = showFavoritesOnly,
                activeAudioLang = audioLangs[activeAudioLangIndex],
                onToggleFavList = { showFavoritesOnly = !showFavoritesOnly },
                onMenuClick = onDismiss,
                onToggleFavoriteItem = {
                    val target = filteredChannels.getOrNull(selectedChannelIndex)
                    if (target != null) {
                        favoriteIds = if (favoriteIds.contains(target.id)) {
                            favoriteIds - target.id
                        } else {
                            favoriteIds + target.id
                        }
                    }
                },
                onCycleAudioLang = {
                    activeAudioLangIndex = (activeAudioLangIndex + 1) % audioLangs.size
                },
                onToggleSearch = { showSearchBox = !showSearchBox }
            )
        }
    }
}

@Composable
private fun TvPlayerActionButton(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val pal = LocalJoePalette.current
    var focused by remember { mutableStateOf(false) }

    val bg = when {
        !enabled -> pal.card.copy(alpha = 0.35f)
        focused -> pal.accentPrimary
        isPrimary -> pal.accentPrimary.copy(alpha = 0.55f)
        else -> pal.card.copy(alpha = 0.9f)
    }

    val borderCol = when {
        !enabled -> pal.borderMuted.copy(alpha = 0.3f)
        focused -> pal.accentBright
        isPrimary -> pal.accentBright.copy(alpha = 0.6f)
        else -> pal.borderMuted
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(width = if (focused) 2.5.dp else 1.dp, color = borderCol, shape = RoundedCornerShape(10.dp))
            .onFocusChanged { focused = it.isFocused }
            .focusable(enabled = enabled)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) Color.White else pal.textSecondary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            color = if (enabled) Color.White else pal.textSecondary,
            fontSize = 12.sp,
            fontWeight = if (focused || isPrimary) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

private data class ParsedQuickImport(
    val type: PlaylistType,
    val serverUrl: String,
    val username: String = "",
    val password: String = "",
    val suggestedName: String = ""
)

private fun parseQuickImportInput(raw: String, currentType: PlaylistType): ParsedQuickImport? {
    val text = raw.trim()
    if (text.isEmpty()) return null

    if (text.startsWith("file://", ignoreCase = true) || text.startsWith("/")) {
        val cleanName = text.substringAfterLast('/').substringBefore('?').ifBlank { "Yerel M3U8 Liste" }
        return ParsedQuickImport(
            type = PlaylistType.M3U,
            serverUrl = text,
            suggestedName = cleanName
        )
    }

    val normalized = if (text.startsWith("http://", ignoreCase = true) || text.startsWith("https://", ignoreCase = true)) {
        text
    } else {
        "http://$text"
    }

    runCatching {
        val urlObj = URL(normalized)
        val path = urlObj.path.orEmpty()
        val query = urlObj.query.orEmpty()
        val hostPart = urlObj.host.orEmpty()
        val portPart = if (urlObj.port in 1..65535) ":${urlObj.port}" else ""
        val baseServer = "${urlObj.protocol}://$hostPart$portPart"

        val queryMap = mutableMapOf<String, String>()
        if (query.isNotBlank()) {
            query.split("&").forEach { pair ->
                val idx = pair.indexOf('=')
                if (idx > 0) {
                    val k = URLDecoder.decode(pair.substring(0, idx), "UTF-8").lowercase(Locale.ROOT)
                    val v = URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
                    queryMap[k] = v
                }
            }
        }
        val qUser = queryMap["username"].orEmpty()
        val qPass = queryMap["password"].orEmpty()
        if (qUser.isNotBlank() && qPass.isNotBlank()) {
            return ParsedQuickImport(
                type = PlaylistType.XTREAM,
                serverUrl = baseServer,
                username = qUser,
                password = qPass,
                suggestedName = hostPart.ifBlank { "Xtream Liste" }
            )
        }

        val segments = path.trim('/').split("/").filter { it.isNotBlank() }
        val lastSeg = segments.lastOrNull().orEmpty()
        val lowerLast = lastSeg.lowercase(Locale.ROOT)
        if (segments.size >= 2 && (lowerLast.endsWith(".m3u8") || lowerLast.endsWith(".m3u") || lowerLast.endsWith(".ts"))) {
            val possibleUser = segments[segments.size - 2]
            val possiblePass = if (segments.size >= 3) segments[segments.size - 3] else ""
            if (possiblePass.isNotBlank() && !possiblePass.equals("live", ignoreCase = true) && !possiblePass.equals("movie", ignoreCase = true) && !possiblePass.equals("series", ignoreCase = true)) {
                return ParsedQuickImport(
                    type = PlaylistType.XTREAM,
                    serverUrl = baseServer,
                    username = possiblePass,
                    password = possibleUser,
                    suggestedName = hostPart.ifBlank { "Xtream Liste" }
                )
            }
        }

        return ParsedQuickImport(
            type = if (currentType == PlaylistType.XTREAM) PlaylistType.M3U else currentType,
            serverUrl = normalized,
            suggestedName = lastSeg.ifBlank { hostPart }.ifBlank { "M3U8 Liste" }
        )
    }

    return ParsedQuickImport(
        type = currentType,
        serverUrl = normalized,
        suggestedName = "Yeni Liste"
    )
}

@Composable
private fun AddPlaylistDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, type: PlaylistType, url: String, user: String, pass: String) -> Unit
) {
    val pal = LocalJoePalette.current
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(PlaylistType.XTREAM) }
    var serverUrl by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var quickImportText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val fileContent = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()

            if (!fileContent.isNullOrBlank()) {
                val cachedFile = File(context.cacheDir, "picked_${System.currentTimeMillis()}.m3u8")
                cachedFile.writeText(fileContent, StandardCharsets.UTF_8)
                selectedType = PlaylistType.M3U
                serverUrl = cachedFile.absolutePath
                if (name.isBlank()) {
                    name = uri.lastPathSegment
                        ?.substringAfterLast('/')
                        ?.substringAfterLast(':')
                        ?.ifBlank { "Yerel M3U8 Dosyası" }
                        ?: "Yerel M3U8 Dosyası"
                }
                errorText = null
            } else {
                errorText = "Seçilen dosya okunamadı."
            }
        }
    }

    fun applyQuickImport(rawText: String) {
        val parsed = parseQuickImportInput(rawText, selectedType)
        if (parsed != null) {
            selectedType = parsed.type
            serverUrl = parsed.serverUrl
            if (parsed.username.isNotBlank()) username = parsed.username
            if (parsed.password.isNotBlank()) password = parsed.password
            if (name.isBlank() && parsed.suggestedName.isNotBlank()) {
                name = parsed.suggestedName
            }
            errorText = null
        }
    }

    fun pasteFromClipboardInto(targetField: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
        if (clip.isBlank()) {
            errorText = "Panoda yapıştırılacak metin bulunamadı."
            return
        }
        when (targetField) {
            "quick" -> {
                quickImportText = clip
                applyQuickImport(clip)
            }
            "server" -> serverUrl = clip.trim()
            "user" -> username = clip.trim()
            "pass" -> password = clip.trim()
            "name" -> name = clip.trim()
        }
        errorText = null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = pal.card,
        titleContentColor = pal.textPrimary,
        textContentColor = pal.textSecondary,
        title = {
            Text(
                text = "Liste Ekle (Xtream / M3U / M3U8 / Dosya)",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 310.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(PlaylistType.XTREAM, PlaylistType.M3U).forEach { type ->
                        val isSelected = selectedType == type
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) pal.accentPrimary else pal.surface)
                                .border(1.dp, pal.borderMuted, RoundedCornerShape(8.dp))
                                .clickable { selectedType = type }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (type == PlaylistType.XTREAM) "Xtream Codes" else "M3U / M3U8 / Dosya",
                                color = if (isSelected) Color.White else pal.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = quickImportText,
                        onValueChange = { quickImportText = it },
                        singleLine = true,
                        label = { Text("Hızlı Yapıştır (URL / Xtream Link)") },
                        placeholder = { Text("http://...:8080 veya m3u8 linki") },
                        textStyle = LocalTextStyle.current.copy(color = pal.textPrimary, fontSize = 12.sp),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { pasteFromClipboardInto("quick") },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = "Yapıştır",
                            tint = pal.accentBright,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    TextButton(
                        onClick = { applyQuickImport(quickImportText) },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("Ayır", color = pal.accentBright, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        label = { Text("Liste Adı") },
                        placeholder = { Text("Örn: Ev TV") },
                        textStyle = LocalTextStyle.current.copy(color = pal.textPrimary, fontSize = 12.sp),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { pasteFromClipboardInto("name") },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = "Ad Yapıştır",
                            tint = pal.accentBright,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        singleLine = true,
                        label = {
                            Text(
                                if (selectedType == PlaylistType.XTREAM) "Sunucu URL"
                                else "M3U / M3U8 Bağlantısı veya Dosya Yolu"
                            )
                        },
                        placeholder = {
                            Text(
                                if (selectedType == PlaylistType.XTREAM) "http://sunucu:8080"
                                else "https://.../liste.m3u8"
                            )
                        },
                        textStyle = LocalTextStyle.current.copy(color = pal.textPrimary, fontSize = 12.sp),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { pasteFromClipboardInto("server") },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = "URL Yapıştır",
                            tint = pal.accentBright,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (selectedType == PlaylistType.M3U) {
                        IconButton(
                            onClick = {
                                filePickerLauncher.launch(arrayOf("*/*"))
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileOpen,
                                contentDescription = "Dosya Seç",
                                tint = pal.accentBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (selectedType == PlaylistType.XTREAM) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            singleLine = true,
                            label = { Text("Kullanıcı Adı") },
                            textStyle = LocalTextStyle.current.copy(color = pal.textPrimary, fontSize = 12.sp),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { pasteFromClipboardInto("user") },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = "Kullanıcı Yapıştır",
                                tint = pal.accentBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            singleLine = true,
                            label = { Text("Şifre") },
                            textStyle = LocalTextStyle.current.copy(color = pal.textPrimary, fontSize = 12.sp),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { pasteFromClipboardInto("pass") },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = "Şifre Yapıştır",
                                tint = pal.accentBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                errorText?.let {
                    Text(
                        text = it,
                        color = pal.liveBadge,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val effectiveRaw = if (serverUrl.isBlank() && quickImportText.isNotBlank()) {
                        applyQuickImport(quickImportText)
                        serverUrl
                    } else {
                        serverUrl
                    }
                    val finalName = name.ifBlank {
                        if (selectedType == PlaylistType.XTREAM) "Xtream Liste" else "M3U8 Liste"
                    }
                    when {
                        effectiveRaw.isBlank() -> errorText = "Lütfen sunucu veya M3U/M3U8 bağlantısı girin ya da dosya seçin."
                        selectedType == PlaylistType.XTREAM && (username.isBlank() || password.isBlank()) ->
                            errorText = "Xtream için kullanıcı adı ve şifre gereklidir."
                        else -> {
                            onSave(finalName, selectedType, effectiveRaw, username, password)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = pal.accentPrimary,
                    contentColor = pal.textPrimary
                )
            ) {
                Text("Kaydet ve Yükle", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal", color = pal.textSecondary)
            }
        }
    )
}
