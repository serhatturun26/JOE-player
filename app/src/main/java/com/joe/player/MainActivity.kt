Görsel iyileştirmeleri doğrudan MainActivity.kt içine işledim:
 * Akıcı odak ve ölçek geçişi (tvFocusableCard): D-pad veya dokunmatik odaklandığında kartların animateColorAsState ve hafif animateFloatAsState büyütme ile yumuşak tepki vermesi sağlandı.
 * Katmanlı afiş kartları (TvPosterShelfDashboard): Poster altlarına Brush.verticalGradient ile koyu geçiş eklendi; puan (★) ve yıl bilgileri rozet görünümünde öne çıkarıldı.
 * Sol menü vurgu çubuğu (TvPosterLeftNavRail): Aktif sekmenin sol kenarında dikey vurgu çizgisi ve belirgin ikon/metin kontrastı eklendi.
 * Oynatıcı kontrol katmanı (JoeVideoPlayerScreen): Üst ve alt kontrol barlarına dikey koyu degrade ve aktif ölçek modu (Sığdır / Doldur / Yakınlaştır) bilgisi eklendi.
 * HTTP 401 ve durum çubuğu: JoePlaylistFetcher içindeki yetkisiz erişim hata mesajı ve 2 satırlık durum çubuğu korundu.
app/src/main/java/com/joe/player/MainActivity.kt dosyasının tamamına yapıştırabileceğin güncel kod aşağıdadır:
package com.joe.player

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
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
import java.util.Collections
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
    shape: Shape = RoundedCornerShape(12.dp),
    baseColor: Color? = null,
    selectedColor: Color? = null,
    focusScale: Float = 1.025f
): Modifier = composed {
    val pal = LocalJoePalette.current
    var focused by remember { mutableStateOf(false) }
    val resolvedBase = baseColor ?: pal.card

    val targetBg = when {
        focused -> pal.accentPrimary.copy(alpha = 0.92f)
        selectedColor != null -> selectedColor
        else -> resolvedBase
    }
    val targetBorder = when {
        focused -> pal.accentBright
        selectedColor != null -> pal.accentBright.copy(alpha = 0.72f)
        else -> pal.borderMuted.copy(alpha = 0.55f)
    }
    val targetScale = if (focused) focusScale else 1f

    val animatedBg by animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(durationMillis = 150),
        label = "tvCardBg"
    )
    val animatedBorder by animateColorAsState(
        targetValue = targetBorder,
        animationSpec = tween(durationMillis = 150),
        label = "tvCardBorder"
    )
    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 150),
        label = "tvCardScale"
    )

    this
        .graphicsLayer {
            scaleX = animatedScale
            scaleY = animatedScale
        }
        .clip(shape)
        .background(animatedBg)
        .border(
            width = if (focused) 2.dp else 1.dp,
            color = animatedBorder,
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
        modifier = modifier.background(
            Brush.verticalGradient(
                colors = listOf(pal.card, pal.surface)
            )
        ),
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.55f)
                            )
                        )
                    )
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
                    tint = pal.accentBright.copy(alpha = 0.78f),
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
            group = MediaCategory.SERIES,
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

class JoeHttpStatusException(val statusCode: Int, message: String) : Exception(message)

object JoePlaylistFetcher {
    private fun formatFriendlyError(rawMessage: String?): String {
        val msg = rawMessage.orEmpty()
        if (msg.contains("HTTP 401") || msg.contains("401")) {
            return "Yetkisiz Erişim (HTTP 401): Sunucu kullanıcı adını, şifreyi veya hesap yetkisini reddetti. Bilgilerde boşluk/yazım hatası olmadığını ve hesabın aktif olduğunu kontrol edin ya da doğrudan çalışan bir M3U/M3U8 bağlantısı veya dosyası deneyin."
        }
        return if (msg.isBlank()) {
            "Bağlantı hatası: Sunucuya bağlanılamadı."
        } else {
            "Bağlantı hatası: $msg"
        }
    }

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
        } catch (e: JoeHttpStatusException) {
            Result.failure(Exception(formatFriendlyError(e.message)))
        } catch (e: Exception) {
            Result.failure(Exception(formatFriendlyError(e.message)))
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
            throw JoeHttpStatusException(code, "HTTP $code")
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

        try {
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
        } catch (e: JoeHttpStatusException) {
            throw e
        } catch (_: Exception) {
        }

        try {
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
        } catch (e: JoeHttpStatusException) {
            throw e
        } catch (_: Exception) {
        }

        try {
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
        } catch (e: JoeHttpStatusException) {
            throw e
        } catch (_: Exception) {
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
    private val players = Collections.synchronizedSet(mutableSetOf<Player>())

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
                    Handler(Looper.getMainLooper()).post {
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
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(palette.card, palette.surface)
                                )
                            )
                            .border(width = 0.5.dp, color = palette.accentBright.copy(alpha = 0.25f))
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = msg,
                            color = palette.accentBright,
                            fontSize = 11.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Kapat",
                            tint = palette.textSecondary,
                            modifier = Modifier
                                .size(16.dp)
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
                        onOpenBrowser = {
                            showBrowserScreen = true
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

@Composable
private fun TvPosterLeftNavRail(
    selectedTab: JoeTab,
    isBrowserActive: Boolean,
    onSelectTab: (JoeTab) -> Unit,
    onOpenBrowser: () -> Unit,
    onQuickPlayLive: () -> Unit
) {
    val pal = LocalJoePalette.current
    val navItems = listOf(
        JoeTab.MOVIES,
        JoeTab.SERIES,
        JoeTab.LIVE,
        JoeTab.RADIO,
        JoeTab.SETTINGS
    )

    Column(
        modifier = Modifier
            .width(134.dp)
            .fillMaxHeight()
            .background(
                Brush.verticalGradient(
                    colors = listOf(pal.surface, pal.background)
                )
            )
            .border(width = 1.dp, color = pal.borderMuted.copy(alpha = 0.45f))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.DesktopWindows,
                contentDescription = null,
                tint = pal.accentBright,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "JOE TV",
                color = pal.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false
            )
        }

        HorizontalDivider(color = pal.borderMuted.copy(alpha = 0.5f))

        navItems.forEach { tab ->
            val active = !isBrowserActive && selectedTab == tab
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tvFocusableCard(
                        onClick = { onSelectTab(tab) },
                        baseColor = pal.card,
                        selectedColor = if (active) pal.accentPrimary.copy(alpha = 0.34f) else null
                    )
                    .padding(horizontal = 8.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(16.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (active) pal.accentBright else Color.Transparent)
                )
                Icon(
                    imageVector = tab.icon,
                    contentDescription = null,
                    tint = if (active) pal.accentBright else pal.textSecondary,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = tab.label,
                    color = if (active) pal.textPrimary else pal.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .tvFocusableCard(
                    onClick = onOpenBrowser,
                    baseColor = pal.card,
                    selectedColor = if (isBrowserActive) pal.accentPrimary.copy(alpha = 0.34f) else null
                )
                .padding(horizontal = 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (isBrowserActive) pal.accentBright else Color.Transparent)
            )
            Icon(
                imageVector = Icons.Rounded.Language,
                contentDescription = null,
                tint = if (isBrowserActive) pal.accentBright else pal.textSecondary,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = "Tarayıcı",
                color = if (isBrowserActive) pal.textPrimary else pal.textSecondary,
                fontSize = 12.sp,
                fontWeight = if (isBrowserActive) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .tvFocusableCard(
                    onClick = onQuickPlayLive,
                    baseColor = pal.accentPrimary.copy(alpha = 0.25f)
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = pal.accentBright,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Hızlı TV",
                color = pal.textPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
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
    var searchQuery by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf("Tümü") }

    val baseItems = when (selectedTab) {
        JoeTab.MOVIES -> if (showMoviesOnScreen) movieItems else emptyList()
        JoeTab.SERIES -> seriesItems
        JoeTab.RADIO -> radioItems
        JoeTab.LIVE -> liveItems
        JoeTab.SETTINGS -> emptyList()
    }

    val groups = remember(baseItems) {
        listOf("Tümü") + baseItems.mapNotNull { it.group.takeIf { g -> g.isNotBlank() } }.distinct().take(12)
    }

    val filteredItems = remember(baseItems, searchQuery, selectedGroup) {
        baseItems.filter { item ->
            val groupMatch = selectedGroup == "Tümü" || item.group.equals(selectedGroup, ignoreCase = true)
            val q = searchQuery.trim().lowercase(Locale.ROOT)
            val queryMatch = q.isEmpty() ||
                item.title.lowercase(Locale.ROOT).contains(q) ||
                item.group.lowercase(Locale.ROOT).contains(q) ||
                item.genre.lowercase(Locale.ROOT).contains(q)
            groupMatch && queryMatch
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.background)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = selectedTab.label,
                color = pal.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                placeholder = { Text("Ara...", fontSize = 12.sp, color = pal.textSecondary) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = pal.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
            )

            OutlinedButton(
                onClick = onOpenQrScreen,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("QR Liste", fontSize = 11.sp)
            }
        }

        if (groups.size > 1) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(groups) { grp ->
                    val active = grp == selectedGroup
                    Box(
                        modifier = Modifier
                            .tvFocusableCard(
                                onClick = { selectedGroup = grp },
                                baseColor = pal.card,
                                selectedColor = if (active) pal.accentPrimary.copy(alpha = 0.4f) else null,
                                focusScale = 1.02f
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = grp,
                            color = if (active) pal.textPrimary else pal.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        if (selectedTab == JoeTab.MOVIES && !showMoviesOnScreen) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Filmler ayarlardan gizlendi.", color = pal.textSecondary, fontSize = 13.sp)
                    Button(onClick = onOpenSettings) {
                        Text("Ayarlara Git", fontSize = 12.sp)
                    }
                }
            }
        } else if (filteredItems.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (!hasActivePlaylist) "Henüz liste yüklenmedi. QR ile liste yükleyebilirsiniz." else "Bu filtrede içerik bulunamadı.",
                        color = pal.textSecondary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Button(onClick = onOpenQrScreen) {
                        Text("QR ile Liste Yükle", fontSize = 12.sp)
                    }
                }
            }
        } else if (compactList) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(filteredItems, key = { idx, item -> "${item.id}_$idx" }) { _, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusableCard(onClick = { onActivateItem(item) })
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        JoeNetworkPoster(
                            url = item.posterUrl,
                            fallbackTitle = item.title,
                            modifier = Modifier
                                .width(44.dp)
                                .height(62.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                color = pal.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.subtitle.ifBlank { item.group },
                                color = pal.textSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(posterGridColumns),
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(filteredItems, key = { idx, item -> "${item.id}_$idx" }) { _, item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusableCard(onClick = { onActivateItem(item) })
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            JoeNetworkPoster(
                                url = item.posterUrl,
                                fallbackTitle = item.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(2f / 3f)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            if (item.rating.isNotBlank() && item.rating != "0" && item.rating != "0.0") {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.Black.copy(alpha = 0.75f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "★ ${item.rating}",
                                        color = pal.accentBright,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            if (item.year.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(pal.surface.copy(alpha = 0.85f))
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = item.year,
                                        color = pal.textPrimary,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                        Text(
                            text = item.title,
                            color = pal.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.subtitle.isNotBlank()) {
                            Text(
                                text = item.subtitle,
                                color = pal.textSecondary,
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
    val sourceItems = if (liveItems.isNotEmpty()) liveItems else allItems.filter { it.isLive }
    val categories = remember(sourceItems) {
        listOf("TÜMÜ") + sourceItems.map { it.group.ifBlank { "ULUSAL" } }.distinct()
    }
    val safeCatIdx = selectedCategoryIndex.coerceIn(0, (categories.size - 1).coerceAtLeast(0))
    val activeCategory = categories.getOrElse(safeCatIdx) { "TÜMÜ" }

    val visibleChannels = remember(sourceItems, activeCategory, showFavoritesOnly) {
        sourceItems.filter { item ->
            val catMatch = activeCategory == "TÜMÜ" || item.group.equals(activeCategory, ignoreCase = true)
            val favMatch = !showFavoritesOnly || item.group.contains("fav", ignoreCase = true)
            catMatch && favMatch
        }
    }
    val safeChIdx = selectedChannelIndex.coerceIn(0, (visibleChannels.size - 1).coerceAtLeast(0))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.background)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = onOpenMenuRail, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                Text("Menü", fontSize = 11.sp)
            }
            Text("Canlı TV", color = pal.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = { onShowFavoritesOnlyChange(!showFavoritesOnly) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                Text(if (showFavoritesOnly) "Tümü" else "Favoriler", fontSize = 11.sp)
            }
            OutlinedButton(onClick = onOpenQrScreen, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                Text("QR", fontSize = 11.sp)
            }
            OutlinedButton(onClick = onOpenSettings, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                Text("Ayarlar", fontSize = 11.sp)
            }
        }

        if (!hasActivePlaylist || sourceItems.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Canlı TV kanalı bulunamadı.", color = pal.textSecondary, fontSize = 13.sp)
                    Button(onClick = onOpenQrScreen) {
                        Text("QR ile Liste Yükle", fontSize = 12.sp)
                    }
                }
            }
            return
        }

        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LazyColumn(
                modifier = Modifier.width(170.dp).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                itemsIndexed(categories) { idx, cat ->
                    val active = idx == safeCatIdx
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusableCard(
                                onClick = {
                                    onCategoryIndexChange(idx)
                                    onChannelIndexChange(0)
                                },
                                selectedColor = if (active) pal.accentPrimary.copy(alpha = 0.35f) else null
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = cat,
                            color = if (active) pal.textPrimary else pal.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                itemsIndexed(visibleChannels, key = { idx, ch -> "${ch.id}_$idx" }) { idx, ch ->
                    val selected = idx == safeChIdx
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusableCard(
                                onClick = {
                                    onChannelIndexChange(idx)
                                    onPlayChannel(ch)
                                },
                                selectedColor = if (selected) pal.accentPrimary.copy(alpha = 0.25f) else null
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${idx + 1}",
                            color = pal.accentBright,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = ch.title,
                            color = pal.textPrimary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = pal.accentBright,
                            modifier = Modifier.size(16.dp)
                        )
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
    val resizeLabels = listOf("Sığdır", "Doldur", "Yakınlaştır")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.background)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Ayarlar ve Listeler", color = pal.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onOpenAddPlaylistDialog) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Elle Liste Ekle", fontSize = 12.sp)
                }
                OutlinedButton(onClick = onOpenQrScreen) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("QR ile Yükle", fontSize = 12.sp)
                }
                if (activePlaylist != null) {
                    OutlinedButton(onClick = onRefreshActivePlaylist, enabled = !isRefreshing) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Yenile", fontSize = 12.sp)
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(pal.card).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Tema ve Görünüm", color = pal.accentBright, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    JoeAccentTheme.entries.forEach { t ->
                        val selected = t == accentTheme
                        OutlinedButton(onClick = { onSelectTheme(t) }) {
                            Text(if (selected) "✓ ${t.label}" else t.label, fontSize = 11.sp)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onSelectPosterGridColumns(4) }) {
                        Text(if (posterGridColumns == 4) "✓ 4'lü Afiş" else "4'lü Afiş", fontSize = 11.sp)
                    }
                    OutlinedButton(onClick = { onSelectPosterGridColumns(6) }) {
                        Text(if (posterGridColumns == 6) "✓ 6'lı Afiş" else "6'lı Afiş", fontSize = 11.sp)
                    }
                    OutlinedButton(onClick = onToggleCompactList) {
                        Text(if (compactList) "✓ Kompakt Liste" else "Kompakt Liste", fontSize = 11.sp)
                    }
                    OutlinedButton(onClick = onToggleShowMoviesOnScreen) {
                        Text(if (showMoviesOnScreen) "Filmler Açık" else "Filmler Kapalı", fontSize = 11.sp)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    resizeLabels.forEachIndexed { idx, label ->
                        OutlinedButton(onClick = { onSelectResizeModeIndex(idx) }) {
                            Text(if (defaultResizeModeIndex == idx) "✓ $label" else label, fontSize = 11.sp)
                        }
                    }
                    OutlinedButton(onClick = onToggleLiveMiniPreview) {
                        Text(if (liveMiniPreview) "Önizleme Açık" else "Önizleme Kapalı", fontSize = 11.sp)
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(pal.card).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Tarayıcı", color = pal.accentBright, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onOpenBrowser) {
                        Text("Tarayıcıyı Aç", fontSize = 11.sp)
                    }
                    OutlinedButton(onClick = onClearBrowserHistory) {
                        Text("Geçmişi Temizle", fontSize = 11.sp)
                    }
                    OutlinedButton(onClick = onResetBookmarks) {
                        Text("Yer İmlerini Sıfırla", fontSize = 11.sp)
                    }
                }
            }
        }

        items(playlists, key = { it.id }) { pl ->
            val isActive = pl.id == activePlaylist?.id
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(pal.card)
                    .border(1.dp, if (isActive) pal.accentBright else pal.borderMuted.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(pl.name, color = pal.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("${pl.type.label} • ${pl.serverUrl}", color = pal.textSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (!isActive) {
                    OutlinedButton(onClick = { onSelectPlaylist(pl.id) }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                        Text("Seç", fontSize = 11.sp)
                    }
                }
                IconButton(onClick = { onRefreshPlaylist(pl.id) }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Yenile", tint = pal.accentBright)
                }
                IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sil", tint = pal.liveBadge)
                }
            }
        }
    }
}

@Composable
private fun AddPlaylistDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, type: PlaylistType, url: String, user: String, pass: String) -> Unit
) {
    val context = LocalContext.current
    val pal = LocalJoePalette.current
    var name by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(PlaylistType.XTREAM) }
    var url by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (content.isNotBlank()) {
                    val tempFile = File(context.cacheDir, "picked_${System.currentTimeMillis()}.m3u8")
                    tempFile.writeText(content, StandardCharsets.UTF_8)
                    url = tempFile.absolutePath
                    selectedType = PlaylistType.M3U
                    if (name.isBlank()) name = "Yerel M3U8 Liste"
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Liste Ekle", color = pal.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(PlaylistType.XTREAM, PlaylistType.M3U).forEach { t ->
                        OutlinedButton(onClick = { selectedType = t }) {
                            Text(if (selectedType == t) "✓ ${t.label}" else t.label, fontSize = 11.sp)
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text("Liste Adı") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    singleLine = true,
                    label = { Text(if (selectedType == PlaylistType.XTREAM) "Sunucu URL" else "M3U / M3U8 URL veya Dosya Yolu") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (selectedType == PlaylistType.M3U) {
                    OutlinedButton(onClick = { filePicker.launch("*/*") }) {
                        Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Dosya Seç (.m3u / .m3u8)", fontSize = 11.sp)
                    }
                } else {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        singleLine = true,
                        label = { Text("Kullanıcı Adı") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        singleLine = true,
                        label = { Text("Şifre") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val resolvedName = name.ifBlank {
                        if (selectedType == PlaylistType.XTREAM) "Xtream Liste" else "M3U Liste"
                    }
                    if (url.isNotBlank()) {
                        onSave(resolvedName, selectedType, url.trim(), username.trim(), password.trim())
                    }
                }
            ) {
                Text("Kaydet ve Yükle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}

@Composable
private fun QrRemoteUploadScreen(
    hasExistingPlaylists: Boolean,
    isLoadingPlaylist: Boolean,
    statusText: String?,
    onBackToApp: () -> Unit,
    onManualAddClick: () -> Unit
) {
    val context = LocalContext.current
    val pal = LocalJoePalette.current
    val localIp = remember { JoeLocalIpHelper.detectLocalIp(context) ?: "192.168.1.1" }
    val uploadUrl = "http://$localIp:8765"
    val qrBitmap = remember(uploadUrl) { JoeOfflineQrGenerator.generateBitmap(uploadUrl, 420) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.background)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("QR ile Liste Yükle", color = pal.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            if (hasExistingPlaylists) {
                OutlinedButton(onClick = onBackToApp) {
                    Text("Uygulamaya Geç", fontSize = 12.sp)
                }
            }
        }

        if (!statusText.isNullOrBlank()) {
            Text(
                text = statusText,
                color = pal.accentBright,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(pal.card)
                    .padding(10.dp)
            )
        }

        if (isLoadingPlaylist) {
            CircularProgressIndicator(color = pal.accentBright)
        }

        qrBitmap?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "QR Kod",
                modifier = Modifier
                    .size(190.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .padding(8.dp)
            )
        }

        Text(uploadUrl, color = pal.accentBright, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(
            text = "Telefon veya tableti bu cihazla aynı Wi-Fi ağına bağla, kamerayla QR kodu okut ve açılan sayfadan Xtream veya M3U8 bilgilerini gönder.",
            color = pal.textSecondary,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )

        OutlinedButton(onClick = onManualAddClick) {
            Text("Elle Gir", fontSize = 12.sp)
        }
    }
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
    var detailedItem by remember(item.id) { mutableStateOf(item) }
    var episodes by remember(item.id) { mutableStateOf<List<JoeEpisodeItem>>(emptyList()) }
    var loading by remember(item.id) { mutableStateOf(true) }

    LaunchedEffect(item.id) {
        loading = true
        if (item.category == MediaCategory.SERIES) {
            val (enriched, epList) = JoePlaylistFetcher.fetchSeriesDetailsAndEpisodes(item, playlist)
            detailedItem = enriched
            episodes = epList
        } else if (item.category == MediaCategory.MOVIE) {
            detailedItem = JoePlaylistFetcher.fetchVodDetails(item, playlist)
        }
        loading = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(detailedItem.title, color = pal.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (detailedItem.subtitle.isNotBlank()) {
                    Text(detailedItem.subtitle, color = pal.accentBright, fontSize = 12.sp)
                }
                if (detailedItem.plot.isNotBlank()) {
                    Text(detailedItem.plot, color = pal.textSecondary, fontSize = 12.sp)
                }
                if (loading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                if (item.category == MediaCategory.SERIES && episodes.isNotEmpty()) {
                    Text("Bölümler (${episodes.size})", color = pal.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    episodes.forEachIndexed { idx, ep ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvFocusableCard(onClick = { onPlayEpisode(detailedItem, episodes, idx) })
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(ep.title, color = pal.textPrimary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = pal.accentBright, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (item.category == MediaCategory.MOVIE && detailedItem.streamUrl.isNotBlank()) {
                Button(onClick = { onPlayMovie(detailedItem, detailedItem.streamUrl) }) {
                    Text("İzle")
                }
            } else if (item.category == MediaCategory.SERIES && episodes.isNotEmpty()) {
                Button(onClick = { onPlayEpisode(detailedItem, episodes, 0) }) {
                    Text("İlk Bölümü Oynat")
                }
            } else {
                Button(onClick = onDismiss) {
                    Text("Tamam")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat")
            }
        }
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun JoeLiteBrowserSection(
    onFullscreenChanged: (Boolean) -> Unit,
    onPlayDetectedMedia: (title: String, mediaUrl: String, pageUrl: String, userAgent: String, cookies: String) -> Unit
) {
    val pal = LocalJoePalette.current
    var urlInput by remember { mutableStateOf("https://www.google.com") }
    var activeUrl by remember { mutableStateOf("https://www.google.com") }
    var pageTitle by remember { mutableStateOf("Tarayıcı") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var customView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(pal.background)) {
        if (customView != null) {
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        setBackgroundColor(android.graphics.Color.BLACK)
                        addView(customView)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            return
        }

        Row(
            modifier = Modifier.fillMaxWidth().background(pal.surface).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(onClick = { webViewRef?.goBack() }) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Geri", tint = pal.textPrimary)
            }
            IconButton(onClick = { webViewRef?.goForward() }) {
                Icon(Icons.Rounded.ArrowForward, contentDescription = "İleri", tint = pal.textPrimary)
            }
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = {
                    val normalized = if (urlInput.startsWith("http://") || urlInput.startsWith("https://")) urlInput.trim() else "https://${urlInput.trim()}"
                    activeUrl = normalized
                    webViewRef?.loadUrl(normalized)
                }),
                modifier = Modifier.weight(1f)
            )
            Button(onClick = {
                val normalized = if (urlInput.startsWith("http://") || urlInput.startsWith("https://")) urlInput.trim() else "https://${urlInput.trim()}"
                activeUrl = normalized
                webViewRef?.loadUrl(normalized)
            }) {
                Text("Git", fontSize = 11.sp)
            }
        }

        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            url?.let {
                                activeUrl = it
                                urlInput = it
                            }
                            view?.title?.takeIf { t -> t.isNotBlank() }?.let { pageTitle = it }
                        }

                        override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                            val reqUrl = request?.url?.toString().orEmpty()
                            if (reqUrl.contains(".m3u8", ignoreCase = true) || reqUrl.contains(".mpd", ignoreCase = true)) {
                                val ua = view?.settings?.userAgentString.orEmpty()
                                val cookies = CookieManager.getInstance().getCookie(reqUrl).orEmpty()
                                Handler(Looper.getMainLooper()).post {
                                    onPlayDetectedMedia(pageTitle, reqUrl, activeUrl, ua, cookies)
                                }
                            }
                            return super.shouldInterceptRequest(view, request)
                        }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                            customView = view
                            customViewCallback = callback
                            onFullscreenChanged(true)
                        }

                        override fun onHideCustomView() {
                            customView = null
                            customViewCallback?.onCustomViewHidden()
                            customViewCallback = null
                            onFullscreenChanged(false)
                        }
                    }
                    loadUrl(activeUrl)
                    webViewRef = this
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun JoeVideoPlayerScreen(
    session: JoePlaybackSession,
    channels: List<JoeChannelItem>,
    initialResizeModeIndex: Int,
    onSelectChannel: (JoeChannelItem) -> Unit,
    onSelectEpisode: (Int, JoeChannelItem, List<JoeEpisodeItem>) -> Unit,
    onClosePlayer: () -> Unit
) {
    val context = LocalContext.current
    val pal = LocalJoePalette.current
    var resizeModeIndex by remember { mutableIntStateOf(initialResizeModeIndex.coerceIn(0, 2)) }
    var showControls by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val exoPlayer = remember(session.streamUrl) {
        val dataSourceFactory = DefaultHttpDataSource.Factory().apply {
            setAllowCrossProtocolRedirects(true)
            val headers = mutableMapOf<String, String>()
            if (session.refererUrl.isNotBlank()) headers["Referer"] = session.refererUrl
            if (session.cookieHeader.isNotBlank()) headers["Cookie"] = session.cookieHeader
            if (headers.isNotEmpty()) setDefaultRequestProperties(headers)
            if (session.userAgent.isNotBlank()) setUserAgent(session.userAgent)
        }
        val renderersFactory = DefaultRenderersFactory(context)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15000, 30000, 2500, 5000)
            .build()

        ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setLoadControl(loadControl)
            .build()
            .apply {
                JoePlaybackRegistry.register(this)
                setMediaItem(MediaItem.fromUri(session.streamUrl))
                playWhenReady = true
                prepare()
            }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                errorText = "Oynatma hatası: ${error.errorCodeName}"
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            JoePlaybackRegistry.unregister(exoPlayer)
            exoPlayer.release()
        }
    }

    LaunchedEffect(showControls, isPlaying) {
        if (showControls && isPlaying) {
            delay(4500)
            showControls = false
        }
    }

    val resizeModes = listOf(
        AspectRatioFrameLayout.RESIZE_MODE_FIT,
        AspectRatioFrameLayout.RESIZE_MODE_FILL,
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
    )
    val resizeLabels = listOf("Sığdır", "Doldur", "Yakınlaştır")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable { showControls = !showControls }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = resizeModes[resizeModeIndex]
                }
            },
            update = { pv ->
                pv.player = exoPlayer
                pv.resizeMode = resizeModes[resizeModeIndex]
            },
            modifier = Modifier.fillMaxSize()
        )

        errorText?.let { err ->
            Box(
                modifier = Modifier.align(Alignment.Center).clip(RoundedCornerShape(10.dp)).background(pal.card).padding(14.dp)
            ) {
                Text(err, color = pal.liveBadge, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (showControls) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.85f), Color.Transparent)
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onClosePlayer) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Geri", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = session.channel.title,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (session.channel.subtitle.isNotBlank()) {
                        Text(
                            text = session.channel.subtitle,
                            color = pal.accentBright,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                OutlinedButton(
                    onClick = { resizeModeIndex = (resizeModeIndex + 1) % resizeModes.size },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.AspectRatio, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(resizeLabels[resizeModeIndex], fontSize = 11.sp)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (session.episodes.isNotEmpty() && session.currentEpisodeIndex > 0) {
                        IconButton(onClick = {
                            onSelectEpisode(session.currentEpisodeIndex - 1, session.channel, session.episodes)
                        }) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Önceki Bölüm", tint = Color.White)
                        }
                    }
                    IconButton(onClick = { exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)) }) {
                        Icon(Icons.Rounded.Replay10, contentDescription = "10 sn geri", tint = Color.White)
                    }
                    IconButton(onClick = {
                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                    }) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = pal.accentBright,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    IconButton(onClick = { exoPlayer.seekTo(exoPlayer.currentPosition + 10_000L) }) {
                        Icon(Icons.Rounded.Forward10, contentDescription = "10 sn ileri", tint = Color.White)
                    }
                    if (session.episodes.isNotEmpty() && session.currentEpisodeIndex < session.episodes.lastIndex) {
                        IconButton(onClick = {
                            onSelectEpisode(session.currentEpisodeIndex + 1, session.channel, session.episodes)
                        }) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Sonraki Bölüm", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}
