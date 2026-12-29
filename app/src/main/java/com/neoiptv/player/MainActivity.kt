package com.neoiptv.player

import android.app.UiModeManager
import android.app.PictureInPictureParams
import android.app.Dialog
import android.content.Intent
import android.os.Build
import android.util.Rational
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.LruCache
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Job
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import org.json.JSONArray
import java.util.concurrent.Executors

private val MUTED = Color.rgb(170,181,205)
private val WHITE = Color.WHITE
private val GREEN = Color.rgb(83,213,169)

private enum class Page(val label: String, val glyph: String) {
    HOME("Ana sayfa", "⌂"), LIVE("Canlı TV", "▣"), MOVIES("Filmler", "▶"),
    SERIES("Diziler", "▤"), FAVORITES("Favoriler", "★"), CONTINUE("Devam et", "▷"), RECENT("Son izlenen", "◷"),
    GUIDE("TV Rehberi", "▦"), PROFILES("Hesaplar", "▤"), SETTINGS("Ayarlar", "⚙")
}

private enum class LiveScope(val label: String, val shortLabel: String) {
    ALL("Tüm kanallar", "Tümü"),
    CATEGORY("Bu kategori", "Grup"),
    FAVORITES("Favoriler", "Favori"),
    RECENT("Son kanallar", "Son")
}

@UnstableApi
class MainActivity : AppCompatActivity() {
    private val api = Catalog()
    private var pairDialog: AlertDialog? = null
    private var pairConfirmation: AlertDialog? = null
    private var pairJob: Job? = null
    private var initialQrShown = false
    private val qrScanner = registerForActivityResult(ScanContract()) { result ->
        val raw = result.contents
        if (raw != null && !isTv) {
            val ticket = PairTicket.parse(raw)
            if (ticket == null) toast("Geçerli bir NEO IPTV eşleştirme QR kodu değil.")
            else selectAccountForTv(ticket)
        }
    }
    private var movieInfoDialog: Dialog? = null
    private var movieInfoJob: Job? = null
    private val movieInfoCache = linkedMapOf<String, Pair<Long, MovieInfo>>()

    private val settings by lazy { NeoSettings(this) }
    private val BG get() = settings.theme.bg
    private val PANEL get() = settings.theme.panel
    private val PANEL2 get() = settings.theme.panel2
    private val PURPLE get() = settings.theme.accent
    private val LAVENDER get() = settings.theme.highlight
    private val unlockedProfiles = mutableSetOf<String>()
    private var liveIndex = emptyMap<String, Media>()
    private var launchLastChannel = false
    private var bufferingSince = 0L
    private var stableSince = 0L
    private var foreground = false
    private var activityResumed = false
    private var playerLogo: ImageView? = null
    private var playerGuide: TextView? = null
    private var playerGuideJob: Job? = null
    private var guideMediaId: String? = null
    private var guidePrograms: List<EpgProgram> = emptyList()
    private var playerGuideProgress: ProgressBar? = null
    private var playerClock: TextView? = null
    private var playerGuideTime: TextView? = null
    private val playerClockFormat = java.text.SimpleDateFormat("HH:mm", java.util.Locale("tr", "TR"))
    private var guideCheckedAt = 0L
    private val guideCache = linkedMapOf<String, Pair<Long, List<EpgProgram>>>()
    private lateinit var vault: Vault
    private val catalogStore by lazy { CatalogStore(applicationContext) }
    private val catalogSavedAt = mutableMapOf<Kind, Long>()
    private val catalogAttempts = mutableMapOf<Kind, Long>()
    private val diskChecked = mutableSetOf<Kind>()
    private val dailyCatalogCheck = object : Runnable {
        override fun run() {
            if (!foreground) return
            refreshDueCatalogs()
            handler.postDelayed(this, 15L * 60L * 1000L)
        }
    }
    private val prefs by lazy { getSharedPreferences("neo_v2", MODE_PRIVATE) }
    private val handler = Handler(Looper.getMainLooper())
    private val images = Executors.newFixedThreadPool(3)
    private val pendingImages = mutableMapOf<String, MutableList<java.lang.ref.WeakReference<ImageView>>>()
    private val cacheImages = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }
    private val profiles = mutableListOf<Source>()
    private val cache = mutableMapOf<Kind, List<Media>>()
    private val savedFavorites = linkedMapOf<String, Media>()
    private val recent = linkedMapOf<String, Media>()
    private val watchEntries = linkedMapOf<String, WatchEntry>()
    private val watchedEpisodes = linkedSetOf<String>()
    private var catalogSearchJob: Job? = null
    private var librarySort = LibrarySort.PROVIDER
    private var libraryKind = LibraryKind.ALL
    private var minimumProviderScore = 0.0
    private var libraryYear = LibraryYear.ALL
    private data class BrowseFilters(
        val query: String = "", val category: String = "Tümü",
        val sort: LibrarySort = LibrarySort.PROVIDER, val kind: LibraryKind = LibraryKind.ALL,
        val score: Double = 0.0, val year: LibraryYear = LibraryYear.ALL
    )
    private data class BrowseMemory(val filters: BrowseFilters, val itemId: String? = null,
                                    val position: Int = 0, val gridFocused: Boolean = false)
    private val browseMemory = linkedMapOf<String, BrowseMemory>()
    private var gridBrowseKey: String? = null
    private var gridBrowseFilters: BrowseFilters? = null
    private var seriesOrigin: Page? = null
    private var positionPlayable = false
    private var lastPositionSave = 0L
    private var source: Source? = null
    private var page = Page.HOME
    private var homeHeroIndex = 0
    private var homeHeroTask: Runnable? = null
    private var homeLoadJob: Job? = null
    private var homeOrderJob: Job? = null
    private data class HomeRated(
        val films: List<Media>?, val shows: List<Media>?, val revision: Long,
        val year: Int, val items: List<Media>
    )
    private var homeRated: HomeRated? = null
    private var globalSearchDialog: Dialog? = null
    private var refreshGlobalSearch: (() -> Unit)? = null
    private data class ReadyReleaseOrder(
        val snapshot: List<Media>, val revision: Long, val year: Int, val items: List<Media>
    )
    private data class PendingReleaseOrder(
        val snapshot: List<Media>, val revision: Long, val year: Int, val task: Deferred<List<Media>>
    )
    private val releaseOrders = mutableMapOf<Kind, ReadyReleaseOrder>()
    private val pendingReleaseOrders = mutableMapOf<Kind, PendingReleaseOrder>()
    private var homeScroll: ScrollView? = null
    private var renderedPage: Page? = null
    private var renderedGeneration = -1L
    private var series: Media? = null
    private var episodes = emptyList<Media>()
    // Keep the open library page when visiting settings from the header.
    private data class SettingsOrigin(
        val page: Page,
        val series: Media?,
        val filters: BrowseFilters,
        val seriesOrigin: Page?
    )
    private var settingsOrigin: SettingsOrigin? = null
    // Downloads are owned by the active account, not by individual screens.
    private val catalogJobs = mutableMapOf<Kind, Job>()
    private val catalogErrors = mutableMapOf<Kind, String>()
    private val episodeJobs = mutableMapOf<String, Job>()
    private val episodeErrors = mutableMapOf<String, String>()
    private val episodeCache = linkedMapOf<String, List<Media>>()
    private data class CachedIndex(
        val snapshot: List<Media>,
        val revision: Long,
        val index: LibraryIndex
    )
    private val searchIndexes = linkedMapOf<String, CachedIndex>()
    private data class PendingIndex(val snapshot: List<Media>, val revision: Long,
                                    val task: Deferred<LibraryIndex>)
    private val pendingSearchIndexes = linkedMapOf<String, PendingIndex>()
    private var detailsRevision = 0L
    private var generation = 0L
    private var busy = false
    private var notice = ""
    private var query = ""
    private var category = "Tümü"
    private var player: ExoPlayer? = null
    private var playing: Media? = null
    private var playerStatus: TextView? = null
    private var playerTitle: TextView? = null
    private var playerFavorite: TextView? = null
    private var playerVideo: PlayerView? = null
    private var zapScope = LiveScope.ALL
    private var zapNumbers: Map<String, Int> = emptyMap()
    private var zapChannels: List<Media> = emptyList()
        set(value) {
            field = value
            zapNumbers = value.withIndex().associate { it.value.id to (it.index + 1) }
        }
    private var numberEntry = ""
    private var numberOverlay: TextView? = null
    private val commitNumberTask = Runnable { commitChannelNumber() }
    private var recentDirty = false
    private val saveRecentTask = Runnable { flushRecent() }
    private var playerFrame: FrameLayout? = null
    private var tapSurface: View? = null
    private var channelPanel: View? = null
    private var channelSearchJob: Job? = null
    private var overlayTop: View? = null
    private var overlayBottom: View? = null
    private var primaryControl: View? = null
    private var playerCategory: TextView? = null
    private var playerQuality: TextView? = null
    private var playerPlayPause: TextView? = null
    private var playerNextEpisode: TextView? = null
    private var autoNextPanel: LinearLayout? = null
    private var autoNextText: TextView? = null
    private var autoNextCancelButton: TextView? = null
    private data class AutoNextPending(val episodeId: String, val targetId: String, val deadline: Long)
    private var autoNextPending: AutoNextPending? = null
    private var autoNextOfferedEpisode: String? = null
    private val autoNextTick = object : Runnable {
        override fun run() {
            val pending = autoNextPending ?: return
            val current = playing
            val exo = player
            if (current == null || exo == null || current.id != pending.episodeId ||
                !canAutoAdvance(exo, current)) {
                cancelAutoNext()
                return
            }
            val next = nextEpisode(current)
            if (next == null || next.id != pending.targetId) {
                cancelAutoNext()
                return
            }
            val remaining = pending.deadline - SystemClock.elapsedRealtime()
            if (remaining <= 0L) {
                cancelAutoNext()
                advanceEpisode(pending.targetId)
                return
            }
            val seconds = (remaining + 999L) / 1000L
            val label = next.episode?.label().orEmpty()
            autoNextText?.text = "Sıradaki bölüm • $seconds sn\n" +
                listOf(label, next.title).filter { it.isNotBlank() }.joinToString(" • ")
            // Align updates to seconds; deadline is monotonic and is never extended by a UI refresh.
            handler.postDelayed(this, (remaining - (seconds - 1L) * 1000L).coerceAtLeast(20L))
        }
    }
    private var playerSeek: SeekBar? = null
    private var playerTime: TextView? = null
    private var seekDragging = false
    private var controlsHidden = false
    private var pictureMode = 0
    private var consumedRevealKey = -1
    private var playerLayoutOrientation = Configuration.ORIENTATION_UNDEFINED
    private val hideControlsTask = Runnable { hideControls() }
    private val progressTask = object : Runnable {
        override fun run() {
            if (player == null || playing == null) return
            refreshPlayerInfo()
            monitorPlayback()
            if (player?.isPlaying == true &&
                SystemClock.elapsedRealtime() - lastPositionSave >= 30_000L) {
                savePosition()
            }
            val media = playing
            if (media?.kind == Kind.LIVE && SystemClock.elapsedRealtime() - guideCheckedAt > 120000L)
                updateGuide(media)
            handler.postDelayed(this, 1000L)
        }
    }
    private var retryCount = 0
    private var retryTask: Runnable? = null
    private var wasPlayingBeforeStop = false
    private var resumeAfterMulti = false
    private var inPipTransition = false
    private var epgDialog: Dialog? = null
    private var epgJob: Job? = null
    private var isTv = false
    private lateinit var root: LinearLayout
    private lateinit var body: LinearLayout
    private lateinit var status: TextView
    private var navSelected: View? = null
    private var catalogGrid: GridView? = null
    private var adapter: MediaAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val mode = getSystemService(Context.UI_MODE_SERVICE) as UiModeManager
        isTv = mode.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
            packageManager.hasSystemFeature("android.software.leanback")
        if (isTv) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window.statusBarColor = BG
        window.navigationBarColor = BG
        vault = Vault(this)
        try {
            vault.get("profiles")?.let { raw ->
                val array = JSONArray(raw)
                for (i in 0 until array.length()) profiles.add(Source.from(array.getJSONObject(i)))
            }
        } catch (_: Exception) { notice = "Kayıtlı hesaplar okunamadı. Yeniden hesap ekleyebilirsin." }
        catalogStore.setProfiles(profiles)
        source = profiles.firstOrNull { it.id == prefs.getString("active", "") } ?: profiles.firstOrNull()
        readSaved()
        launchLastChannel = settings.resumeLive && source != null
        immersive(false)
        if (source != null) fetch(Kind.LIVE) else render()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density + .5f).toInt()
    private fun txt(value: String, size: Int = 15, color: Int = WHITE, bold: Boolean = false) =
        TextView(this).apply {
            text = value; textSize = size.toFloat(); setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER_VERTICAL
        }

    private fun shape(color: Int, radius: Int = 12, stroke: Int? = null): GradientDrawable =
        GradientDrawable().apply {
            setColor(color); cornerRadius = dp(radius).toFloat()
            if (stroke != null) setStroke(dp(2), stroke)
        }

    private fun selector(color: Int, radius: Int = 12): StateListDrawable = StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_focused), shape(PANEL2, radius, LAVENDER))
        addState(intArrayOf(android.R.attr.state_pressed), shape(PURPLE, radius))
        addState(intArrayOf(), shape(color, radius))
    }

    private fun button(value: String, filled: Boolean = false, onClick: () -> Unit): TextView =
        txt(value, if (isTv) 17 else 14, WHITE, true).apply {
            gravity = Gravity.CENTER
            minHeight = dp(if (isTv) 52 else 44)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = selector(if (filled) PURPLE else PANEL)
            isClickable = true; isFocusable = true
            setOnClickListener { onClick() }
        }

    private fun col() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun row() = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
    private fun gap(parent: LinearLayout, height: Int = 10) =
        parent.addView(View(this), LinearLayout.LayoutParams(1, dp(height)))
    private fun line(parent: LinearLayout, text: String, size: Int = 16) {
        parent.addView(txt(text, size, WHITE, true), LinearLayout.LayoutParams(-1, -2))
    }
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    private fun add(parent: LinearLayout, view: View, width: Int = -1, height: Int = -2, bottom: Int = 0) {
        parent.addView(view, LinearLayout.LayoutParams(width, height).apply { bottomMargin = dp(bottom) })
    }
    private fun weighted(parent: LinearLayout, view: View, margin: Int = 6) {
        parent.addView(view, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(margin) })
    }

    private fun headerAction(search: Boolean, label: String, action: () -> Unit): View {
        val icon = object : View(this) {
            private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = WHITE
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = 1.8f
                strokeCap = android.graphics.Paint.Cap.ROUND
            }
            override fun onDraw(canvas: android.graphics.Canvas) {
                super.onDraw(canvas)
                val scale = minOf(width, height) / 44f
                canvas.save()
                canvas.translate(width / 2f, height / 2f)
                canvas.scale(scale, scale)
                if (search) {
                    canvas.drawCircle(-2.5f, -2.5f, 7f, paint)
                    canvas.drawLine(2.6f, 2.6f, 9f, 9f, paint)
                } else {
                    canvas.drawCircle(0f, 0f, 6.5f, paint)
                    canvas.drawCircle(0f, 0f, 2.5f, paint)
                    for (i in 0..7) {
                        canvas.save()
                        canvas.rotate(i * 45f)
                        canvas.drawLine(0f, -7.5f, 0f, -10.5f, paint)
                        canvas.restore()
                    }
                }
                canvas.restore()
            }
        }
        return icon.apply {
            background = selector(PANEL, 11)
            isClickable = true; isFocusable = true
            contentDescription = label
            tag = "focus:header:$label"
            setOnClickListener { action() }
        }
    }

    private fun navItem(destination: Page, mobile: Boolean): View {
        val selected = page == destination
        val color = if (selected) LAVENDER else MUTED
        val label = if (mobile) when (destination) {
            Page.HOME -> "Ana"
            Page.LIVE -> "TV"
            Page.MOVIES -> "Film"
            Page.SERIES -> "Dizi"
            Page.PROFILES -> "Profil"
            else -> destination.label
        } else if (destination == Page.FAVORITES) "Listem" else destination.label
        val item = LinearLayout(this).apply {
            orientation = if (mobile) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
            gravity = if (mobile) Gravity.CENTER else Gravity.CENTER_VERTICAL
            setPadding(dp(if (mobile) 2 else 10), dp(6), dp(if (mobile) 2 else 8), dp(6))
            minimumHeight = dp(if (mobile) 54 else 43)
            background = StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_focused), shape(PANEL2, 10, LAVENDER))
                addState(intArrayOf(android.R.attr.state_pressed), shape(PANEL2, 10))
                addState(intArrayOf(), if (selected) shape(PANEL2, 10) else shape(Color.TRANSPARENT, 10))
            }
            isFocusable = true; isClickable = true; isSelected = selected
            tag = "focus:nav:$destination"
            contentDescription = destination.label
            setOnClickListener { go(destination) }
        }
        val icon = DashboardIcon(destination, color)
        item.addView(icon, LinearLayout.LayoutParams(dp(if (mobile) 22 else 23), dp(if (mobile) 22 else 23)).apply {
            if (mobile) bottomMargin = dp(2) else marginEnd = dp(8)
        })
        item.addView(txt(label, if (mobile) 11 else 15, if (selected) LAVENDER else WHITE, selected).apply {
            maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
            gravity = if (mobile) Gravity.CENTER else Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(if (mobile) -1 else 0, -2, if (mobile) 0f else 1f))
        return item
    }

    // Small original line icons, drawn locally; no outside assets needed.
    private inner class DashboardIcon(private val destination: Page, tint: Int) : View(this@MainActivity) {
        private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            this.color = tint; style = android.graphics.Paint.Style.STROKE
            strokeWidth = 1.7f; strokeJoin = android.graphics.Paint.Join.ROUND
            strokeCap = android.graphics.Paint.Cap.ROUND
        }
        override fun onDraw(canvas: android.graphics.Canvas) {
            super.onDraw(canvas)
            val s = minOf(width, height) / 24f
            canvas.save()
            canvas.translate((width - 24f * s) / 2f, (height - 24f * s) / 2f)
            canvas.scale(s, s)
            fun path(vararg values: Float) {
                val p = android.graphics.Path()
                p.moveTo(values[0], values[1])
                for (i in 2 until values.size step 2) p.lineTo(values[i], values[i + 1])
                canvas.drawPath(p, paint)
            }
            fun box(l: Float,t: Float,r: Float,b: Float) {
                canvas.drawRoundRect(l,t,r,b,2f,2f,paint)
            }
            when (destination) {
                Page.HOME -> {
                    path(2f,11f,12f,3f,22f,11f)
                    path(5f,10f,5f,21f,10f,21f,10f,15f,14f,15f,14f,21f,19f,21f,19f,10f)
                }
                Page.LIVE -> { box(3f,5f,21f,18f); path(8f,21f,16f,21f); path(12f,18f,12f,21f) }
                Page.MOVIES -> {
                    canvas.drawCircle(12f,12f,9f,paint)
                    path(10f,8f,16f,12f,10f,16f,10f,8f)
                }
                Page.SERIES -> {
                    box(3f,8f,21f,21f); path(3f,8f,6f,3f,21f,3f,18f,8f)
                    path(8f,3f,11f,8f); path(14f,3f,17f,8f)
                }
                Page.FAVORITES -> { path(6f,3f,18f,3f,18f,21f,12f,17f,6f,21f,6f,3f) }
                Page.PROFILES -> {
                    canvas.drawCircle(12f,7f,4f,paint)
                    canvas.drawArc(4f,13f,20f,27f,180f,180f,false,paint)
                }
                Page.SETTINGS -> {
                    canvas.drawCircle(12f,12f,5f,paint); canvas.drawCircle(12f,12f,2f,paint)
                    for (i in 0..7) {
                        canvas.save(); canvas.rotate(i*45f,12f,12f); path(12f,3f,12f,6f); canvas.restore()
                    }
                }
                Page.GUIDE -> {
                    box(3f,4f,21f,20f)
                    path(3f,9f,21f,9f); path(3f,14f,21f,14f); path(9f,9f,9f,20f)
                }
                Page.CONTINUE, Page.RECENT -> {
                    canvas.drawCircle(12f,12f,9f,paint)
                    path(12f,6f,12f,12f,16f,14f)
                }
            }
            canvas.restore()
        }
    }

    private fun render() {
        if (playing != null || isFinishing || isDestroyed) return
        rememberBrowse()
        val sameHome = page == Page.HOME && renderedPage == Page.HOME && renderedGeneration == generation
        val oldY = if (sameHome) homeScroll?.scrollY ?: 0 else 0
        val focusKey = if (sameHome && isTv) (currentFocus?.tag as? String)?.takeIf { it.startsWith("focus:") } else null
        homeHeroTask?.let(handler::removeCallbacks); homeHeroTask = null
        homeOrderJob?.cancel(); homeOrderJob = null
        homeScroll = null
        catalogSearchJob?.cancel()
        syncVisibleStatus()
        catalogGrid = null; adapter = null; navSelected = null
        gridBrowseKey = null; gridBrowseFilters = null
        window.statusBarColor = BG
        window.navigationBarColor = BG
        root = col().apply { setBackgroundColor(BG) }
        val compact = !isTv && resources.configuration.screenWidthDp < 360
        if (!isTv) {
            val header = row().apply {
                val horizontal = dp(if (compact) 12 else 16)
                setPadding(horizontal, dp(10), horizontal, dp(7))
            }
            val brandSize = if (compact) 20 else 24
            header.addView(txt("NEO", brandSize, WHITE, true))
            header.addView(txt(" IPTV", brandSize, LAVENDER, true))
            header.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
            if (page == Page.HOME) {
                header.addView(headerAction(true, "Genel arama") { showGlobalSearch() },
                    LinearLayout.LayoutParams(dp(44), dp(44)).apply { marginEnd = dp(5) })
            }
            if (page == Page.HOME) {
                header.addView(headerAction(false, "Ayarlar") { go(Page.SETTINGS) },
                    LinearLayout.LayoutParams(dp(44), dp(44)))
            } else {
                header.addView(button("⚙ Ayarlar") { go(Page.SETTINGS) }.apply {
                    minHeight = dp(38); contentDescription = "Ayarlar"
                }, LinearLayout.LayoutParams(-2, dp(40)))
            }
            add(root, header)
        }
        val content = LinearLayout(this).apply {
            orientation = if (isTv) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
        }
        if (isTv) {
            val side = col().apply {
                setPadding(dp(10), dp(15), dp(9), dp(10))
                setBackgroundColor(BG); isFocusable = false
            }
            val brand = row()
            brand.addView(txt("NEO", 23, WHITE, true))
            brand.addView(txt(" IPTV", 23, LAVENDER, true))
            add(side, brand, bottom = 19)
            val destinations = listOf(Page.HOME, Page.LIVE, Page.MOVIES, Page.SERIES,
                Page.FAVORITES, Page.SETTINGS, Page.PROFILES, Page.GUIDE, Page.CONTINUE, Page.RECENT)
            destinations.forEach { p ->
                val item = navItem(p, false)
                add(side, item, bottom = 4)
                if (p == page) navSelected = item
            }
            val sidebar = ScrollView(this).apply {
                isFillViewport = true; isFocusable = false
                descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
                isVerticalScrollBarEnabled = false; addView(side)
            }
            val sideWidth = if (resources.configuration.screenWidthDp >= 1100) 176 else 155
            content.addView(sidebar, LinearLayout.LayoutParams(dp(sideWidth), -1))
        }
        val main = col().apply { setPadding(dp(if (isTv) 10 else 14), dp(if (isTv) 12 else 3),
            dp(14), dp(7)) }
        status = txt("", 13, MUTED).apply { maxLines = 2 }
        updateStatus()
        // On the dashboard, an existing catalog stays visible during refresh.
        if (notice.isNotBlank() || (busy && page != Page.HOME)) add(main, status, bottom = 6)
        body = col()
        main.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
        content.addView(main, if (isTv) LinearLayout.LayoutParams(0, -1, 1f) else LinearLayout.LayoutParams(-1, -1))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        if (!isTv) {
            val nav = row().apply {
                setPadding(dp(7), dp(4), dp(7), dp(5)); setBackgroundColor(PANEL)
            }
            listOf(Page.HOME, Page.LIVE, Page.MOVIES, Page.SERIES, Page.PROFILES).forEach { p ->
                nav.addView(navItem(p, true), LinearLayout.LayoutParams(0, dp(56), 1f).apply { marginEnd = dp(2) })
            }
            add(root, nav)
        }
        setContentView(root)
        when (page) {
            Page.HOME -> home()
            Page.PROFILES -> profilePage()
            Page.SETTINGS -> settingsPage()
            else -> catalogPage()
        }
        renderedPage = page; renderedGeneration = generation
        if (sameHome && oldY > 0) homeScroll?.let { scroll ->
            scroll.post { if (scroll.isAttachedToWindow) scroll.scrollTo(0, oldY) }
        }
        if (isTv) {
            val restored = focusKey?.let { root.findViewWithTag<View>(it) }
            if (restored != null) restored.requestFocus()
            else if (currentFocus == null) navSelected?.requestFocus()
        }
    }

    private fun updateStatus() {
        if (::status.isInitialized) {
            status.text = notice.ifBlank {
                if (busy) {
                    val available = if (series != null) episodes.isNotEmpty()
                        else visibleCatalogKind()?.let { cache[it]?.isNotEmpty() } == true
                    if (available) "Liste arka planda yenileniyor…" else "Yükleniyor…"
                } else ""
            }
            status.setTextColor(if (busy) LAVENDER else MUTED)
        }
    }

    private fun scrollBody(): LinearLayout {
        val inner = col().apply { setPadding(0, 0, 0, dp(12)) }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
            addView(inner)
        }
        if (page == Page.HOME) homeScroll = scroll
        body.addView(scroll, LinearLayout.LayoutParams(-1, -1))
        return inner
    }

    private fun home() {
        val inner = scrollBody()
        val profile = source
        if (profile == null) {
            val hero = col().apply {
                setPadding(dp(22), dp(24), dp(22), dp(24))
                background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    intArrayOf(PANEL2, PANEL, BG)).apply { cornerRadius = dp(18).toFloat() }
            }
            add(hero, txt("Yayın dünyan burada", if (isTv) 30 else 25, WHITE, true), bottom = 8)
            add(hero, txt("Xtream veya M3U hesabını bağla.", 15, MUTED), bottom = 18)
            add(hero, heroButton("＋ Hesap ekle") { pickSourceType() }, bottom = 8)
            add(hero, button(if (isTv) "Telefonla hesap ekle • QR" else "TV’ye gönder • QR") {
                if (isTv) showTvPairing() else scanTvQr()
            })
            add(inner, hero, bottom = 18)
            return
        }

        // Only real items from the active account. Avoid unsolicited adult
        // promotion on the dashboard; the library itself remains unchanged.
        val year = currentReleaseYear()
        val movieSnapshot = cache[Kind.MOVIE]
        val seriesSnapshot = cache[Kind.SERIES]
        val movieOrder = movieSnapshot?.let { readyReleaseOrder(Kind.MOVIE, it, year) }
        val seriesOrder = seriesSnapshot?.let { readyReleaseOrder(Kind.SERIES, it, year) }
        val movies = homeLatestItems(movieOrder.orEmpty(), year, 14)
        val shows = homeLatestItems(seriesOrder.orEmpty(), year, 14)
        val live = dashboardItems(cache[Kind.LIVE].orEmpty(), 14)
        if (isTv) {
            val top = row()
            top.addView(txt("Ana sayfa", 21, WHITE, true), LinearLayout.LayoutParams(0, -2, 1f))
            top.addView(headerAction(true, "Genel arama") { showGlobalSearch() },
                LinearLayout.LayoutParams(dp(44), dp(44)).apply { marginEnd = dp(6) })
            top.addView(headerAction(false, "Ayarlar") { go(Page.SETTINGS) },
                LinearLayout.LayoutParams(dp(44), dp(44)))
            add(inner, top, bottom = 7)
        }
        val featured = (movies.filter { artwork(it).toHttpUrlOrNull() != null }.take(3) +
            shows.filter { artwork(it).toHttpUrlOrNull() != null }.take(3)).distinctBy { it.id }
        val heroItems = featured.ifEmpty {
            (movies.take(2) + shows.take(2)).ifEmpty { live.take(4) }
        }
        if (heroItems.isNotEmpty()) {
            val hero = cinemaHero(heroItems)
            add(inner, hero, bottom = 8)
        } else {
            val banner = col().apply {
                setPadding(dp(20), dp(20), dp(20), dp(20))
                background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    intArrayOf(PANEL2, BG)).apply { cornerRadius = dp(18).toFloat() }
            }
            add(banner, txt("Yayınların", if (isTv) 26 else 22, WHITE, true), bottom = 6)
            add(banner, txt(if (busy || catalogJobs.isNotEmpty()) "Yayınların hazırlanıyor…" else "Yayın kataloğunu keşfet.", 14, MUTED), bottom = 14)
            add(banner, heroButton("▶ Canlı TV") { go(Page.LIVE) })
            add(inner, banner, bottom = 9)
        }

        val unfinished = dashboardItems(watchEntries.values.map { it.media }, 12)
        val recentChannel = lastLive()?.takeIf { homeSuitable(it) }
        val firstUnfinished = unfinished.firstOrNull()
        val quick = listOf(
            homeQuickCard(Page.LIVE, if (recentChannel == null) "Canlı TV" else "Son kanal",
                recentChannel?.title ?: "Kanalları aç") {
                if (recentChannel != null) openMedia(recentChannel) else go(Page.LIVE)
            },
            homeQuickCard(Page.CONTINUE, "Devam et", firstUnfinished?.title ?: "Yarım kalanlar") {
                if (firstUnfinished != null) resumeEntry(firstUnfinished) else go(Page.CONTINUE)
            },
            homeQuickCard(Page.FAVORITES, "Listem", "Favorilerim") { go(Page.FAVORITES) },
            homeQuickCard(Page.GUIDE, "TV rehberi", "Program akışı") { go(Page.GUIDE) }
        )
        // One compact row unless extreme width/font scaling calls for two.
        val columns = if (resources.configuration.screenWidthDp < 300 ||
            resources.configuration.fontScale > 1.25f) 2 else 4
        quick.chunked(columns).forEach { cards ->
            val strip = row()
            cards.forEachIndexed { index, card -> weighted(strip, card, if (index == cards.lastIndex) 0 else 6) }
            add(inner, strip, bottom = 9)
        }
        if (unfinished.isNotEmpty()) shelf(inner, "İzlemeye devam et", Page.CONTINUE, unfinished, true)
        val knownMovies = movies.any { providerRelease(it, movieInfoCache[it.id]?.second).year != null }
        val knownShows = shows.any { providerRelease(it, movieInfoCache[it.id]?.second).year != null }
        val currentMovies = movies.firstOrNull()?.let { providerRelease(it, movieInfoCache[it.id]?.second).year } == year
        val currentShows = shows.firstOrNull()?.let { providerRelease(it, movieInfoCache[it.id]?.second).year } == year
        shelf(inner, if (currentMovies) "$year · En yeni filmler" else if (knownMovies || movieOrder == null)
            "En yeni filmler" else "Filmler",
            Page.MOVIES, movies, newest = true, sorting = movieSnapshot != null && movieOrder == null)
        shelf(inner, if (currentShows) "$year · En yeni diziler" else if (knownShows || seriesOrder == null)
            "En yeni diziler" else "Diziler",
            Page.SERIES, shows, newest = true, sorting = seriesSnapshot != null && seriesOrder == null)
        val rated = readyHomeRated(movieSnapshot, seriesSnapshot, year)
        if (!rated.isNullOrEmpty()) {
            shelf(inner, "Yüksek puanlı içerikler", Page.MOVIES, rated,
                allAction = { showGlobalSearch("puan:8", LibrarySort.SCORE_DESC, ratedOnly = true) }, shelfKey = "rated")
        }
        prepareHomeReleaseOrders(year)
        scheduleDashboardLoads()
    }

    // A compact account-local search. The same index is reused while typing; no
    // new provider request and no external metadata service is used by the search.
    private fun showGlobalSearch(initialQuery: String = "", sort: LibrarySort = LibrarySort.PROVIDER,
                                 ratedOnly: Boolean = false) {
        if (source == null) { pickSourceType(); return }
        globalSearchDialog?.dismiss()
        val session = generation
        val dialog = Dialog(this)
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        globalSearchDialog = dialog
        val frame = col().apply {
            background = shape(BG, 18, PANEL2)
            setPadding(dp(13), dp(13), dp(13), dp(10))
        }
        val heading = row()
        heading.addView(txt(if (ratedOnly) "Yüksek puanlı içerikler" else "Genel arama",
            if (isTv) 22 else 19, WHITE, true), LinearLayout.LayoutParams(0, -2, 1f))
        heading.addView(button("×") { dialog.dismiss() }.apply {
            contentDescription = "Aramayı kapat"; minHeight = dp(40)
        })
        add(frame, heading, bottom = 8)
        val input = EditText(this).apply {
            setSingleLine(true)
            hint = "Kanal, film veya dizi ara…"
            inputType = InputType.TYPE_CLASS_TEXT
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
            setText(initialQuery)
            setTextColor(WHITE); setHintTextColor(MUTED)
            textSize = 15f
            background = selector(PANEL, 11)
            setPadding(dp(12), dp(8), dp(9), dp(8)); minHeight = dp(46)
        }
        val searchRow = row()
        searchRow.addView(input, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(6) })
        searchRow.addView(button("×") { input.setText("") }.apply { contentDescription = "Aramayı temizle" })
        add(frame, searchRow, bottom = 8)
        var kind = LibraryKind.ALL
        val chips = row()
        val chipViews = linkedMapOf<LibraryKind, TextView>()
        val count = txt("", 12, MUTED).apply { maxLines = 3 }
        val results = object : BaseAdapter() {
            private var items: List<Media> = emptyList()
            fun replace(value: List<Media>) { items = value; notifyDataSetChanged() }
            override fun getCount() = items.size
            override fun getItem(position: Int) = items[position]
            override fun getItemId(position: Int) = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val media = getItem(position)
                val item = convertView as? LinearLayout ?: row().apply {
                    background = shape(PANEL, 10)
                    setPadding(dp(7), dp(6), dp(9), dp(6))
                    minimumHeight = dp(70)
                    val image = ImageView(this@MainActivity).apply {
                        background = shape(PANEL2, 7)
                        clipToOutline = true
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    }
                    addView(image, LinearLayout.LayoutParams(dp(48), dp(59)).apply { marginEnd = dp(10) })
                    val labels = col()
                    add(labels, txt("", if (isTv) 16 else 14, WHITE, true).apply {
                        maxLines = 2; ellipsize = android.text.TextUtils.TruncateAt.END
                    }, bottom = 3)
                    add(labels, txt("", 11, MUTED).apply {
                        maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
                    })
                    addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
                    addView(txt("›", 22, LAVENDER, true))
                }
                val image = item.getChildAt(0) as ImageView
                val labels = item.getChildAt(1) as LinearLayout
                val info = movieInfoCache[media.id]?.second ?: media.metadata
                val type = when (media.kind) {
                    Kind.LIVE -> "Canlı TV"
                    Kind.MOVIE -> "Film"
                    Kind.SERIES -> "Dizi"
                    Kind.EPISODE -> "Dizi bölümü"
                }
                val score = ProviderScore.parse(info?.providerRating)?.let { "★ ${it.normalizedText()}/10" }
                val release = providerRelease(media, info)
                (labels.getChildAt(0) as TextView).text = media.title
                (labels.getChildAt(1) as TextView).text = listOfNotNull(type, release.year?.toString(),
                    score, media.category.takeIf { it.isNotBlank() }).joinToString(" • ")
                image.scaleType = if (media.kind == Kind.LIVE) ImageView.ScaleType.FIT_CENTER
                    else ImageView.ScaleType.CENTER_CROP
                val address = artwork(media)
                loadImage(image, address)
                item.contentDescription = "${media.title}, $type"
                return item
            }
        }
        val list = ListView(this).apply {
            adapter = results
            divider = android.graphics.drawable.ColorDrawable(Color.TRANSPARENT)
            dividerHeight = dp(6)
            setSelector(shape(Color.TRANSPARENT, 10, LAVENDER))
            setDrawSelectorOnTop(true)
            isFocusable = true
            clipToPadding = false
        }
        var request: Job? = null
        var indexTask: Deferred<LibraryIndex>? = null
        var indexedSnapshots: List<List<Media>?>? = null
        var indexedRevision = -1L

        fun runSearch(immediate: Boolean = false) {
            request?.cancel()
            if (session != generation || globalSearchDialog !== dialog) return
            val q = input.text.toString().trim()
            val chosen = kind
            val snapshots = listOf(cache[Kind.LIVE], cache[Kind.MOVIE], cache[Kind.SERIES])
            val pending = snapshots.any { it == null }
            val suffix = if (pending) " • Bazı listeler henüz hazır değil" else ""
            val oldSnapshots = indexedSnapshots
            val changed = oldSnapshots == null || snapshots.indices.any { oldSnapshots[it] !== snapshots[it] } ||
                indexedRevision != detailsRevision
            if (changed) {
                indexTask?.cancel(); indexTask = null
                indexedSnapshots = snapshots; indexedRevision = detailsRevision
            }
            if (q.isBlank() && !ratedOnly) {
                results.replace(emptyList()); list.isEnabled = true
                count.text = "Aramak istediğin içeriğin adını yaz.$suffix"
                return
            }
            count.text = "Aranıyor…"
            list.isEnabled = false
            request = lifecycleScope.launch {
                try {
                    if (!immediate) delay(200)
                    val task = indexTask ?: run {
                        val visible = snapshots.map { visibleMedia(it.orEmpty()) }
                        val details = movieInfoCache.mapValues { it.value.second }
                        val year = currentReleaseYear()
                        lifecycleScope.async(Dispatchers.Default) {
                            val combined = ArrayList<Media>(visible.sumOf { it.size })
                            for (part in visible) {
                                part.forEachIndexed { i, media ->
                                    if (i % 256 == 0) ensureActive()
                                    if (ratedOnly) {
                                        if (media.kind !in listOf(Kind.MOVIE, Kind.SERIES) ||
                                            hiddenPreviewWords.containsMatchIn(searchKey(media.category + " " + media.title)))
                                            return@forEachIndexed
                                        val release = providerRelease(media, details[media.id])
                                        if (release.year != null && release.year > year) return@forEachIndexed
                                    }
                                    combined.add(media)
                                }
                            }
                            LibraryIndex.build(combined, details)
                        }.also { indexTask = it }
                    }
                    val index = task.await()
                    val found = withContext(Dispatchers.Default) {
                        index.search(q, "Tümü", sort, chosen, if (ratedOnly) 8.0 else 0.0, LibraryYear.ALL)
                    }
                    if (session == generation && globalSearchDialog === dialog &&
                        input.text.toString().trim() == q && kind == chosen) {
                        results.replace(found); list.isEnabled = true
                        count.text = (if (found.isEmpty()) "Sonuç bulunamadı" else "${found.size} sonuç") + suffix
                        if (found.isNotEmpty()) list.setSelection(0)
                    }
                } catch (e: CancellationException) { throw e }
                  catch (_: Exception) {
                    if (globalSearchDialog === dialog) {
                        indexTask?.cancel(); indexTask = null
                        results.replace(emptyList()); list.isEnabled = true; count.text = "Arama tamamlanamadı. Tekrar dene."
                    }
                }
            }
        }

        val types = if (ratedOnly) LibraryKind.entries.filter { it != LibraryKind.LIVE } else LibraryKind.entries
        types.forEachIndexed { index, type ->
            val chip = button(if (type == LibraryKind.LIVE) "TV" else type.label, kind == type) {
                kind = type
                chipViews.forEach { (k, v) ->
                    v.background = selector(if (k == kind) PURPLE else PANEL, 10)
                    v.isSelected = k == kind
                }
                runSearch(true)
            }.apply {
                maxLines = 1
                setPadding(dp(4), dp(6), dp(4), dp(6)); minHeight = dp(38)
                isSelected = kind == type
            }
            chipViews[type] = chip
            weighted(chips, chip, if (index == types.lastIndex) 0 else 6)
        }
        add(frame, chips, bottom = 7)
        add(frame, count, bottom = 6)
        frame.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { runSearch() }
            override fun afterTextChanged(s: Editable?) {}
        })
        input.setOnEditorActionListener { view, action, _ ->
            if (action == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) {
                (getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager)
                    .hideSoftInputFromWindow(view.windowToken, 0)
                runSearch(true)
                if (isTv) list.requestFocus()
                true
            } else false
        }
        list.setOnItemClickListener { _, _, position, _ ->
            if (!list.isEnabled || session != generation) return@setOnItemClickListener
            val media = results.getItem(position)
            if (!canView(media)) { toast("Bu kategori kilitli."); return@setOnItemClickListener }
            dialog.dismiss()
            if (media.kind == Kind.LIVE) openMedia(media) else cinemaDetails(media)
        }
        dialog.setContentView(frame)
        dialog.setOnDismissListener {
            request?.cancel(); indexTask?.cancel()
            if (globalSearchDialog === dialog) {
                globalSearchDialog = null
                refreshGlobalSearch = null
            }
        }
        dialog.show()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * (if (isTv) .70f else .95f)).toInt(),
            (resources.displayMetrics.heightPixels * (if (isTv) .86f else .83f)).toInt()
        )
        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or
            WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
        input.requestFocus()
        input.setSelection(input.text.length)
        refreshGlobalSearch = { runSearch(true) }
        runSearch(true)
        // Home already schedules normal per-account loads. Search doesn't bypass
        // daily caching or trigger individual details requests.
        scheduleDashboardLoads()
    }

    private fun homeQuickCard(destination: Page, title: String, subtitle: String, action: () -> Unit): View {
        val card = col().apply {
            gravity = Gravity.CENTER
            background = selector(PANEL, 12)
            setPadding(dp(3), dp(8), dp(3), dp(8))
            minimumHeight = dp(if (isTv) 68 else 63)
            isFocusable = true; isClickable = true
            tag = "focus:home:quick:$destination"
            contentDescription = "$title, $subtitle"
            setOnClickListener { action() }
        }
        add(card, DashboardIcon(destination, LAVENDER), dp(if (isTv) 26 else 23), dp(if (isTv) 26 else 23), 5)
        add(card, txt(title, if (isTv) 14 else 11, WHITE, true).apply {
            gravity = Gravity.CENTER
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
        })
        return card
    }

    private fun homeLatestItems(items: List<Media>, year: Int, limit: Int): List<Media> =
        items.asSequence().filter { media ->
            val actual = providerRelease(media, movieInfoCache[media.id]?.second).year
            actual == null || actual <= year
        }.filter(::homeSuitable).distinctBy { it.id }.take(limit).toList()

    private val hiddenPreviewWords = Regex("(^| )(adult|xxx|porno|porn|erotik|erotic|yetişkin|yetiskin|18 plus|18plus|18)( |$)")
    private fun homeSuitable(media: Media): Boolean {
        if (!canView(media)) return false
        return !hiddenPreviewWords.containsMatchIn(searchKey(media.category + " " + media.title))
    }

    private fun dashboardItems(items: List<Media>, limit: Int): List<Media> =
        items.asSequence().filter(::homeSuitable).distinctBy { it.id }.take(limit).toList()

    private fun artwork(media: Media): String =
        media.image.ifBlank { media.metadata?.poster.orEmpty() }

    private fun heroButton(label: String, action: () -> Unit): TextView =
        txt(label, if (isTv) 15 else 13, BG, true).apply {
            gravity = Gravity.CENTER
            minHeight = dp(if (isTv) 44 else 42)
            setPadding(dp(12), dp(6), dp(12), dp(6))
            background = StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_focused), shape(WHITE, 10, LAVENDER))
                addState(intArrayOf(android.R.attr.state_pressed), shape(WHITE, 10))
                addState(intArrayOf(), shape(LAVENDER, 10))
            }
            isFocusable = true; isClickable = true
            setOnClickListener { action() }
        }

    private fun cinemaHero(items: List<Media>): View {
        val widthDp = resources.configuration.screenWidthDp
        val heightDp = resources.configuration.screenHeightDp
        val largeText = resources.configuration.fontScale > 1.2f
        val tileHeight = if (isTv) (heightDp * .39f).toInt().coerceIn(155, 275)
            else if (widthDp > heightDp) 185
            else ((widthDp - 28) * .5625f).toInt().coerceIn(if (largeText) 205 else 170, 275)
        val wrapper = col()
        val panel = FrameLayout(this).apply {
            background = shape(PANEL, 16)
            clipToOutline = true
        }
        add(wrapper, panel, -1, dp(tileHeight), if (items.size > 1) 2 else 0)
        val picture = object : ImageView(this) {
            var liveArtwork = false
            fun adjustScale() {
                val image = drawable
                scaleType = when {
                    liveArtwork -> ImageView.ScaleType.FIT_CENTER
                    image != null && image.intrinsicWidth > 0 && image.intrinsicHeight > 0 &&
                        image.intrinsicWidth < image.intrinsicHeight * 1.15f -> ImageView.ScaleType.FIT_END
                    else -> ImageView.ScaleType.CENTER_CROP
                }
            }
            override fun setImageBitmap(bitmap: Bitmap?) {
                super.setImageBitmap(bitmap)
                adjustScale()
            }
        }.apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val imageWidth = if (isTv) dp((widthDp * .48f).toInt()) else -1
        panel.addView(picture, FrameLayout.LayoutParams(imageWidth, -1, Gravity.END or Gravity.TOP))
        val shade = View(this).apply {
            background = GradientDrawable(
                if (isTv) GradientDrawable.Orientation.LEFT_RIGHT else GradientDrawable.Orientation.BOTTOM_TOP,
                if (isTv) intArrayOf(BG, 0xEF09121F.toInt(), 0x8009121F.toInt(), 0x0009121F)
                else intArrayOf(0xF509121F.toInt(), 0xDA09121F.toInt(), 0x5009121F, 0x0009121F))
        }
        panel.addView(shade, FrameLayout.LayoutParams(-1, -1))
        val info = col().apply { setPadding(dp(13), dp(8), dp(13), dp(11)) }
        val contentWidth = if (isTv) dp(((widthDp - 155) * .68f).toInt().coerceAtLeast(215)) else -1
        panel.addView(info, FrameLayout.LayoutParams(contentWidth, -2, Gravity.BOTTOM or Gravity.START))
        val eyebrow = txt("", if (isTv) 11 else 10, LAVENDER, true).apply { maxLines = 1 }
        val title = txt("", if (isTv) 24 else if (largeText) 18 else 21, WHITE, true).apply {
            maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
        }
        val facts = txt("", if (isTv) 12 else 11, MUTED, true).apply {
            maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
        }
        add(info, eyebrow, bottom = 3)
        add(info, title, bottom = 3)
        add(info, facts, bottom = 7)
        var index = homeHeroIndex.coerceIn(0, items.lastIndex)
        val actions = row()
        val play = heroButton("▶ İzle") { openMedia(items[index]) }.apply {
            tag = "focus:hero:play"; minHeight = dp(40); maxLines = 1
        }
        val infoButton = button("Bilgi") {
            val current = items[index]
            if (current.kind == Kind.LIVE) showEpg(current) else cinemaDetails(current)
        }.apply {
            tag = "focus:hero:info"; maxLines = 1; minHeight = dp(40)
        }
        val favorite = button("☆") { toggleFavorite(items[index]) }.apply {
            tag = "focus:hero:favorite"
            setPadding(dp(4), dp(4), dp(4), dp(4)); minHeight = dp(40)
        }
        weighted(actions, play, 6)
        weighted(actions, infoButton, 6)
        actions.addView(favorite, LinearLayout.LayoutParams(dp(42), dp(40)))
        add(info, actions)
        val indicatorViews = mutableListOf<Pair<View, View>>()
        fun update() {
            val media = items[index]
            homeHeroIndex = index
            val detail = if (media.kind == Kind.LIVE) null
                else movieInfoCache[media.id]?.second ?: MovieInfo.basic(media)
            val release = providerRelease(media, detail)
            eyebrow.text = when (media.kind) {
                Kind.LIVE -> "ÖNE ÇIKAN KANAL"
                Kind.MOVIE -> "ÖNE ÇIKAN FİLM"
                else -> "ÖNE ÇIKAN DİZİ"
            }
            title.text = detail?.title?.ifBlank { media.title } ?: media.title
            facts.text = listOfNotNull(
                release.year?.toString(),
                detail?.genre?.takeIf { it.isNotBlank() },
                ProviderScore.parse(detail?.providerRating)?.let { "★ ${it.normalizedText()}/10" },
                if (media.kind == Kind.LIVE) media.category else null
            ).joinToString("  •  ")
            facts.visibility = if (facts.text.isBlank()) View.GONE else View.VISIBLE
            play.text = if (media.kind == Kind.SERIES) "▶ Bölümler" else "▶ İzle"
            infoButton.text = if (media.kind == Kind.LIVE) "Rehber" else "Bilgi"
            favorite.text = if (savedFavorites.containsKey(media.id)) "★" else "☆"
            favorite.contentDescription = if (savedFavorites.containsKey(media.id)) "Favoriden çıkar" else "Favorilere ekle"
            picture.liveArtwork = media.kind == Kind.LIVE
            loadImage(picture, artwork(media))
            picture.adjustScale()
            indicatorViews.forEachIndexed { i, (target, mark) ->
                val selected = index == i
                target.isSelected = selected
                target.contentDescription = "${i + 1}. vitrin içeriği" + if (selected) ", seçili" else ""
                mark.background = shape(if (selected) LAVENDER else MUTED, 5)
                mark.layoutParams = FrameLayout.LayoutParams(dp(if (selected) 18 else 6), dp(5), Gravity.CENTER)
            }
        }
        if (items.size > 1) {
            val indicators = row().apply { gravity = Gravity.CENTER }
            if (isTv) indicators.addView(button("‹") {
                index = (index + items.size - 1) % items.size; update()
            }.apply { minHeight = dp(32); contentDescription = "Önceki içerik"; tag = "focus:hero:previous" },
                LinearLayout.LayoutParams(dp(37), dp(32)))
            items.indices.forEach { i ->
                val dot = FrameLayout(this).apply {
                    background = StateListDrawable().apply {
                        addState(intArrayOf(android.R.attr.state_focused), shape(PANEL2, 8, LAVENDER))
                        addState(intArrayOf(), shape(Color.TRANSPARENT, 8))
                    }
                    isClickable = true; isFocusable = true
                    tag = "focus:hero:dot:$i"
                    setOnClickListener { index = i; update() }
                }
                val mark = View(this)
                dot.addView(mark, FrameLayout.LayoutParams(dp(6), dp(5), Gravity.CENTER))
                indicators.addView(dot, LinearLayout.LayoutParams(dp(if (isTv) 33 else 29), dp(32)))
                indicatorViews.add(dot to mark)
            }
            if (isTv) indicators.addView(button("›") {
                index = (index + 1) % items.size; update()
            }.apply { minHeight = dp(32); contentDescription = "Sonraki içerik"; tag = "focus:hero:next" },
                LinearLayout.LayoutParams(dp(37), dp(32)))
            add(wrapper, indicators)
            val rotate = object : Runnable {
                override fun run() {
                    if (page != Page.HOME || playing != null || !wrapper.isAttachedToWindow) return
                    val visible = android.graphics.Rect()
                    if (foreground && hasWindowFocus() && !wrapper.hasFocus() &&
                        wrapper.getLocalVisibleRect(visible) && visible.height() >= panel.height / 2) {
                        index = (index + 1) % items.size; update()
                    }
                    handler.postDelayed(this, 9000L)
                }
            }
            homeHeroTask = rotate
            handler.postDelayed(rotate, 9000L)
        }
        update()
        return wrapper
    }

    private fun shelf(parent: LinearLayout, title: String, destination: Page,
                      items: List<Media>, resume: Boolean = false,
                      newest: Boolean = false, sorting: Boolean = false,
                      allAction: (() -> Unit)? = null, shelfKey: String = destination.name) {
        val header = row()
        header.addView(txt(title, if (isTv) 21 else 19, WHITE, true),
            LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(button("Tümü ›") {
            if (allAction != null) allAction() else if (newest) openNewestLibrary(destination) else go(destination)
        }.apply {
            minHeight = dp(34); tag = "focus:shelf:$shelfKey"
            setPadding(dp(9), dp(5), dp(9), dp(5))
        })
        add(parent, header, bottom = 7)
        if (items.isEmpty()) {
            // Don't invent content or programme data when the provider has none.
            val key = when (destination) { Page.LIVE -> Kind.LIVE; Page.MOVIES -> Kind.MOVIE
                Page.SERIES -> Kind.SERIES; else -> null }
            val waiting = key != null && (catalogJobs.containsKey(catalogKey(key)) ||
                (source != null && !cache.containsKey(key) && catalogErrors[catalogKey(key)] == null))
            val label = if (sorting) "Yayın tarihine göre sıralanıyor…" else if (waiting) "Hazırlanıyor…  •  Listeyi aç" else "Listeyi aç"
            add(parent, button(label) {
                if (allAction != null) allAction() else if (newest) openNewestLibrary(destination) else go(destination)
            }.apply { tag = "focus:empty:$shelfKey" }, bottom = 14)
            return
        }
        val strip = row().apply {
            setPadding(dp(2), dp(2), dp(2), dp(3)); clipChildren = false
            gravity = Gravity.TOP
        }
        val horizontal = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            isFocusable = false
            descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
            clipToPadding = false; addView(strip)
        }
        items.forEach { media ->
            val poster = media.kind != Kind.LIVE
            val itemWidth = if (resume) (if (isTv) 196 else 151)
                else if (poster) (if (isTv) 126 else 105) else (if (isTv) 184 else 158)
            val item = col().apply {
                background = selector(PANEL, 12)
                setPadding(dp(5), dp(5), dp(5), dp(8))
                isFocusable = true; isClickable = true
                tag = "focus:shelf:$shelfKey:${media.id}"
                contentDescription = media.title
                setOnClickListener {
                    if (resume) resumeEntry(media)
                    else if (media.kind == Kind.LIVE) openMedia(media)
                    else cinemaDetails(media)
                }
                setOnLongClickListener { mediaOptions(media); true }
            }
            val art = FrameLayout(this).apply { background = shape(PANEL2, 8); clipToOutline = true }
            val placeholder = txt(if (poster) "▶" else "TV", 23, LAVENDER, true).apply { gravity = Gravity.CENTER }
            art.addView(placeholder, FrameLayout.LayoutParams(-1, -1))
            val picture = ImageView(this).apply {
                scaleType = if (poster) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_CENTER
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }
            art.addView(picture, FrameLayout.LayoutParams(-1, -1))
            val release = if (poster) providerRelease(media, movieInfoCache[media.id]?.second) else ProviderRelease(null)
            if (poster && newest && release.year != null) {
                val yearBadge = txt(release.year.toString(), 11, WHITE, true).apply {
                    setPadding(dp(7), dp(3), dp(7), dp(3)); background = shape(0xE50A1422.toInt(), 6)
                }
                art.addView(yearBadge, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START)
                    .apply { setMargins(dp(5), dp(5), 0, 0) })
            }
            if (!poster) {
                val badge = txt("● CANLI", 10, WHITE, true).apply {
                    setPadding(dp(7), dp(3), dp(7), dp(3)); background = shape(0xC50A1422.toInt(), 6)
                }
                art.addView(badge, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.START)
                    .apply { setMargins(dp(5), 0, 0, dp(5)) })
            }
            loadImage(picture, artwork(media))
            add(item, art, -1, dp(if (resume) (if (isTv) 104 else 79)
                else if (poster) (if (isTv) 163 else 135) else (if (isTv) 98 else 84)), 5)
            val titleText = if (poster) MovieInfo.basic(media).title.ifBlank { media.title } else media.title
            add(item, txt(titleText, 13, WHITE, true).apply {
                minLines = if (resume) 1 else 2; maxLines = if (resume) 1 else 2
                ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(dp(3), 0, dp(3), 0)
            })
            val entry = if (resume) watchEntries[media.id] else null
            val sub = entry?.remainingLabel() ?: entry?.label() ?: if (poster) {
                val detail = movieInfoCache[media.id]?.second ?: MovieInfo.basic(media)
                listOfNotNull(if (!newest) release.year?.toString() else if (release.year == null) "Yıl bilinmiyor" else null,
                    ProviderScore.parse(detail.providerRating)?.let { "★ ${it.normalizedText()}" })
                    .joinToString(" • ").ifBlank { detail.genre.ifBlank { media.category } }
            } else guideCache[media.id]?.takeIf {
                SystemClock.elapsedRealtime() - it.first < 120_000L
            }?.second?.firstOrNull { it.isNow() }?.title ?: media.category
            add(item, txt(sub, 11, MUTED).apply {
                maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(dp(3), 0, dp(3), 0)
            })
            entry?.percent()?.let { pct -> add(item, watchBar().apply { progress = pct
                progressTintList = android.content.res.ColorStateList.valueOf(LAVENDER)
            }, -1, dp(5)) }
            strip.addView(item, LinearLayout.LayoutParams(dp(itemWidth), -2).apply { marginEnd = dp(9) })
        }
        add(parent, horizontal, bottom = 14)
    }

    // Sequential, once-per-cache lifecycle. A fresh encrypted snapshot avoids
    // provider requests, and switching screens doesn't trigger duplicate loads.
    private fun scheduleDashboardLoads() {
        val selected = source ?: return
        if (!selected.xtream || !foreground || launchLastChannel || page != Page.HOME ||
            playing != null || homeLoadJob?.isActive == true) return
        val wanted = listOf(Kind.MOVIE, Kind.SERIES).filter { kind ->
            if (cache.containsKey(kind)) false else {
                val last = catalogAttempts[kind]
                last == null || SystemClock.elapsedRealtime() - last >= 15L * 60L * 1000L
            }
        }
        if (wanted.isEmpty()) return
        val token = generation
        val job = lifecycleScope.launch(start = CoroutineStart.LAZY) {
            delay(350)
            catalogJobs[Kind.LIVE]?.join()
            for (kind in wanted) {
                if (generation != token || source != selected || page != Page.HOME || !foreground || playing != null) break
                fetch(kind, display = false)
                catalogJobs[kind]?.join()
            }
        }
        homeLoadJob = job
        job.start()
    }

    private fun browseKey(): String? = when {
        series != null -> "episode:${series!!.id}"
        page in listOf(Page.HOME, Page.PROFILES, Page.SETTINGS) -> null
        else -> page.name
    }

    private fun currentBrowseFilters() = BrowseFilters(query, category, librarySort,
        libraryKind, minimumProviderScore, libraryYear)

    private fun applyBrowseFilters(filters: BrowseFilters) {
        query = filters.query; category = filters.category; librarySort = filters.sort
        libraryKind = filters.kind; minimumProviderScore = filters.score; libraryYear = filters.year
    }

    private fun putBrowse(key: String, memory: BrowseMemory) {
        browseMemory.remove(key)
        browseMemory[key] = memory
        while (browseMemory.size > 28) browseMemory.keys.firstOrNull()?.let { browseMemory.remove(it) }
    }

    private fun rememberBrowse() {
        val key = browseKey() ?: return
        val filters = currentBrowseFilters()
        val previous = browseMemory[key]
        val grid = catalogGrid
        val items = adapter
        if (gridBrowseKey == key && gridBrowseFilters == filters && grid != null &&
            grid.isAttachedToWindow && grid.childCount > 0 && items != null && items.getCount() > 0) {
            val focused = isTv && grid.hasFocus()
            val position = (if (focused && grid.selectedItemPosition >= 0) grid.selectedItemPosition
                else grid.firstVisiblePosition).coerceIn(0, items.getCount() - 1)
            putBrowse(key, BrowseMemory(filters, items.getItem(position).id, position, focused))
        } else if (previous?.filters != filters) putBrowse(key, BrowseMemory(filters))
    }

    private fun defaultBrowseFilters(): BrowseFilters = BrowseFilters(
        sort = if (series == null && page in listOf(Page.MOVIES, Page.SERIES))
            LibrarySort.YEAR_NEWEST else LibrarySort.PROVIDER
    )

    private fun restoreBrowse() {
        applyBrowseFilters(browseKey()?.let { browseMemory[it]?.filters } ?: defaultBrowseFilters())
    }

    private fun openNewestLibrary(destination: Page) {
        if (destination == Page.MOVIES || destination == Page.SERIES) {
            putBrowse(destination.name, BrowseMemory(BrowseFilters(sort = LibrarySort.YEAR_NEWEST)))
        }
        go(destination)
    }

    private fun go(target: Page) {
        if (target == Page.SETTINGS && page == Page.SETTINGS) return
        rememberBrowse()
        if (target == Page.SETTINGS) {
            settingsOrigin = SettingsOrigin(page, series, currentBrowseFilters(), seriesOrigin)
        } else {
            settingsOrigin = null; seriesOrigin = null
        }
        launchLastChannel = false
        page = target; series = null; episodes = emptyList(); notice = ""
        restoreBrowse()
        val kind = visibleCatalogKind()
        if (kind != null && source != null) fetch(kind)
        else render()
    }

    private fun closeSeries() {
        val destination = seriesOrigin ?: Page.SERIES
        go(destination)
    }

    private fun closeSettings() {
        val previous = settingsOrigin
        settingsOrigin = null
        if (previous == null) { go(Page.HOME); return }
        page = previous.page
        series = previous.series
        seriesOrigin = previous.seriesOrigin
        episodes = series?.let { episodeCache[it.id] }.orEmpty()
        applyBrowseFilters(previous.filters)
        notice = ""
        val openedSeries = series
        val kind = visibleCatalogKind()
        if (openedSeries != null) fetchEpisodes(openedSeries)
        else if (kind != null && source != null) fetch(kind)
        else render()
    }

    private fun pageKind(): Kind? = when (page) {
        Page.LIVE, Page.GUIDE -> Kind.LIVE
        Page.MOVIES -> Kind.MOVIE
        Page.SERIES -> Kind.SERIES
        else -> null
    }

    private fun data(): List<Media> = visibleMedia(when {
        series != null -> episodes
        page == Page.FAVORITES -> savedFavorites.values.toList()
        page == Page.RECENT -> recent.values.toList()
        page == Page.CONTINUE -> watchEntries.values.map { it.media }
        else -> pageKind()?.let { cache[it] }.orEmpty()
    })

    // Read the category locks only once, not once per item of a large list.
    private fun visibleMedia(items: List<Media>): List<Media> {
        val id = source?.id ?: return items
        if (id in unlockedProfiles) return items
        val locked = settings.lockedCategories(id)
        if (locked.isEmpty()) return items
        return items.filter {
            it.kind != Kind.LIVE || liveIndex[it.id]?.let { live -> live.category !in locked } == true
        }
    }

    private fun visibleCatalogKind(): Kind? = when {
        series != null -> null
        page == Page.HOME -> Kind.LIVE
        else -> pageKind()
    }

    // M3U contains all categories in a single download.
    private fun catalogKey(kind: Kind): Kind =
        if (source?.xtream == false) Kind.LIVE else kind

    private fun syncVisibleStatus() {
        val openedSeries = series
        val kind = visibleCatalogKind()
        if (openedSeries != null) {
            episodes = episodeCache[openedSeries.id].orEmpty()
            busy = episodeJobs.containsKey(openedSeries.id)
            notice = episodeErrors[openedSeries.id].orEmpty()
        } else if (kind != null && source != null) {
            val key = catalogKey(kind)
            busy = catalogJobs.containsKey(key)
            notice = catalogErrors[key].orEmpty()
        } else {
            busy = false
            if (source != null) notice = ""
        }
    }

    private fun clearCatalogSession() {
        flushRecent()
        generation++
        homeLoadJob?.cancel(); homeLoadJob = null
        homeOrderJob?.cancel(); homeOrderJob = null
        pendingReleaseOrders.values.forEach { it.task.cancel() }
        pendingReleaseOrders.clear(); releaseOrders.clear()
        homeRated = null
        globalSearchDialog?.dismiss()
        homeHeroTask?.let(handler::removeCallbacks); homeHeroTask = null
        homeHeroIndex = 0
        catalogSearchJob?.cancel()
        catalogJobs.values.forEach { it.cancel() }
        episodeJobs.values.forEach { it.cancel() }
        catalogJobs.clear(); catalogErrors.clear()
        catalogSavedAt.clear(); catalogAttempts.clear(); diskChecked.clear()
        episodeJobs.clear(); episodeErrors.clear(); episodeCache.clear()
        searchIndexes.clear()
        pendingSearchIndexes.values.forEach { it.task.cancel() }; pendingSearchIndexes.clear()
        browseMemory.clear(); gridBrowseKey = null; gridBrowseFilters = null; seriesOrigin = null
        settingsOrigin = null; resetLibraryFilters()
        cache.clear(); liveIndex = emptyMap()
        movieInfoJob?.cancel(); movieInfoCache.clear()
        detailsRevision++
        launchLastChannel = false
        busy = false; notice = ""
    }

    private fun resetLibraryFilters() {
        applyBrowseFilters(defaultBrowseFilters())
    }

    private fun invalidateReleaseOrder(kind: Kind) {
        releaseOrders.remove(kind)
        pendingReleaseOrders.remove(kind)?.task?.cancel()
    }

    private fun readyReleaseOrder(kind: Kind, snapshot: List<Media>, year: Int): List<Media>? {
        val ready = releaseOrders[kind] ?: return null
        return ready.items.takeIf { ready.snapshot === snapshot && ready.revision == detailsRevision && ready.year == year }
    }

    private suspend fun getReleaseOrder(kind: Kind, snapshot: List<Media>, revision: Long,
                                        year: Int, details: Map<String, MovieInfo>, session: Long): List<Media> {
        val ready = releaseOrders[kind]
        if (ready != null && ready.snapshot === snapshot && ready.revision == revision && ready.year == year)
            return ready.items
        val old = pendingReleaseOrders[kind]
        val pending = if (old != null && old.snapshot === snapshot && old.revision == revision &&
            old.year == year && !old.task.isCancelled) old else {
            invalidateReleaseOrder(kind)
            PendingReleaseOrder(snapshot, revision, year, lifecycleScope.async(Dispatchers.Default) {
                newestCatalog(snapshot, details, year)
            }).also { pendingReleaseOrders[kind] = it }
        }
        val sorted = pending.task.await()
        if (session == generation && cache[kind] === snapshot && revision == detailsRevision &&
            pendingReleaseOrders[kind] === pending) {
            pendingReleaseOrders.remove(kind)
            releaseOrders[kind] = ReadyReleaseOrder(snapshot, revision, year, sorted)
        }
        return sorted
    }

    private fun readyHomeRated(films: List<Media>?, shows: List<Media>?, year: Int): List<Media>? {
        val saved = homeRated ?: return null
        return saved.items.takeIf { saved.films === films && saved.shows === shows &&
            saved.revision == detailsRevision && saved.year == year }
    }

    private suspend fun bestHomeRated(films: List<Media>?, shows: List<Media>?,
                                      details: Map<String, MovieInfo>, year: Int): List<Media> =
        withContext(Dispatchers.Default) {
            data class Rated(val media: Media, val score: Double, val release: ProviderRelease, val ordinal: Int)
            val releaseComparator = newestReleaseComparator(year)
            val comparator = compareByDescending<Rated> { it.score }
                .thenComparator { a, b -> releaseComparator.compare(a.release, b.release) }
                .thenBy { it.ordinal }
            // Keep only fourteen results in memory; no requests for individual titles.
            val top = java.util.PriorityQueue<Rated>(14, comparator.reversed())
            var offset = 0
            for (list in listOf(films.orEmpty(), shows.orEmpty())) {
                list.forEachIndexed { index, media ->
                    if (index % 256 == 0) ensureActive()
                    if (media.kind == Kind.LIVE || media.kind == Kind.EPISODE) return@forEachIndexed
                    val score = ProviderScore.parse((details[media.id] ?: media.metadata)?.providerRating)
                        ?.normalized ?: return@forEachIndexed
                    if (score < 8.0 || hiddenPreviewWords.containsMatchIn(searchKey(media.category + " " + media.title)))
                        return@forEachIndexed
                    val release = providerRelease(media, details[media.id])
                    if (release.year != null && release.year > year) return@forEachIndexed
                    val item = Rated(media, score, release, offset + index)
                    if (top.size < 14) top.add(item)
                    else if (comparator.compare(item, top.peek()) < 0) {
                        top.poll(); top.add(item)
                    }
                }
                offset += list.size
            }
            top.toList().sortedWith(comparator).map { it.media }.distinctBy { it.id }
        }

    private fun prepareHomeReleaseOrders(year: Int) {
        val wanted = listOf(Kind.MOVIE, Kind.SERIES).mapNotNull { kind ->
            val snapshot = cache[kind] ?: return@mapNotNull null
            if (readyReleaseOrder(kind, snapshot, year) != null) null else kind to snapshot
        }
        val films = cache[Kind.MOVIE]
        val shows = cache[Kind.SERIES]
        val wantRated = (films != null || shows != null) && readyHomeRated(films, shows, year) == null
        if (wanted.isEmpty() && !wantRated) return
        val session = generation
        val revision = detailsRevision
        val details = movieInfoCache.mapValues { it.value.second }
        homeOrderJob = lifecycleScope.launch {
            try {
                for ((kind, snapshot) in wanted) {
                    if (generation != session || page != Page.HOME || playing != null ||
                        cache[kind] !== snapshot || detailsRevision != revision) return@launch
                    getReleaseOrder(kind, snapshot, revision, year, details, session)
                }
                if (wantRated) {
                    val rated = bestHomeRated(films, shows, details, year)
                    if (generation == session && detailsRevision == revision &&
                        cache[Kind.MOVIE] === films && cache[Kind.SERIES] === shows)
                        homeRated = HomeRated(films, shows, revision, year, rated)
                }
                if (generation == session && page == Page.HOME && playing == null &&
                    revision == detailsRevision && wanted.all { (kind, snapshot) ->
                        readyReleaseOrder(kind, snapshot, year) != null
                    }) render()
            } catch (e: CancellationException) { throw e }
              catch (_: Exception) { /* Keep the dashboard usable; opening the catalog can retry sorting. */ }
        }
    }

    private fun invalidateSearchIndex(key: String) {
        searchIndexes.remove(key)
        pendingSearchIndexes.remove(key)?.task?.cancel()
    }

    private suspend fun libraryIndex(key: String, snapshot: List<Media>, revision: Long,
                                     details: Map<String, MovieInfo>, session: Long): LibraryIndex {
        val saved = searchIndexes[key]
        if (saved != null && saved.snapshot === snapshot && saved.revision == revision) return saved.index
        val oldPending = pendingSearchIndexes[key]
        val pending = if (oldPending != null && oldPending.snapshot === snapshot && oldPending.revision == revision &&
            !oldPending.task.isCancelled) oldPending else {
            invalidateSearchIndex(key)
            while (pendingSearchIndexes.size >= 2) {
                pendingSearchIndexes.keys.firstOrNull()?.let { pendingSearchIndexes.remove(it)?.task?.cancel() }
            }
            // Account-scoped, not owned by one keystroke; editing the query will reuse it.
            PendingIndex(snapshot, revision, lifecycleScope.async(Dispatchers.Default) {
                LibraryIndex.build(snapshot, details)
            }).also { pendingSearchIndexes[key] = it }
        }
        val ready = pending.task.await()
        if (generation == session && pendingSearchIndexes[key] === pending) {
            pendingSearchIndexes.remove(key)
            searchIndexes.remove(key)
            if (searchIndexes.size >= 3) searchIndexes.keys.firstOrNull()?.let { searchIndexes.remove(it) }
            searchIndexes[key] = CachedIndex(snapshot, revision, ready)
        }
        return ready
    }

    private fun watchBar(): ProgressBar =
        ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progressTintList = android.content.res.ColorStateList.valueOf(PURPLE)
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(PANEL2)
        }

    private fun pickCategory(snapshot: List<Media>, selected: (String) -> Unit) {
        val counts = snapshot.groupingBy { it.category }.eachCount()
        val categories = counts.keys.filter { it != "Tümü" }
        val names = listOf("Tümü") + if (series != null)
            categories.sortedWith(compareBy<String> { it.substringBefore('.').toIntOrNull() ?: Int.MAX_VALUE }
                .thenBy { searchKey(it) })
        else categories.sortedBy { searchKey(it) }
        var visible = names
        val content = col().apply { setPadding(dp(16), dp(8), dp(16), dp(12)) }
        val search = EditText(this).apply {
            hint = if (series != null) "Sezon ara…" else "Kategori ara…"; setSingleLine(true)
            setTextColor(WHITE); setHintTextColor(MUTED)
            background = selector(PANEL)
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        add(content, search, bottom = 8)
        val list = ListView(this)
        val rows = object : BaseAdapter() {
            override fun getCount() = visible.size
            override fun getItem(position: Int) = visible[position]
            override fun getItemId(position: Int) = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val name = getItem(position)
                val total = if (name == "Tümü") snapshot.size else counts[name] ?: 0
                return (convertView as? TextView ?: txt("", 15, WHITE, true)).apply {
                    text = "$name  •  $total"
                    setTextColor(if (name == category) LAVENDER else WHITE)
                    setPadding(dp(12), dp(12), dp(12), dp(12))
                    background = selector(PANEL, 8)
                }
            }
        }
        list.adapter = rows
        add(content, list, -1, (resources.displayMetrics.heightPixels * 0.45f).toInt())
        val dialog = AlertDialog.Builder(this).setTitle(if (series != null) "Sezon seç" else "Kategori seç")
            .setView(content).setNegativeButton("Kapat", null).create()
        list.setOnItemClickListener { _, _, position, _ ->
            val picked = visible.getOrNull(position) ?: return@setOnItemClickListener
            dialog.dismiss(); selected(picked)
        }
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val key = searchKey(s.toString())
                visible = names.filter { searchKey(it).contains(key) }
                rows.notifyDataSetChanged()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
        dialog.show()
        if (isTv) {
            list.requestFocus()
            list.setSelection(visible.indexOf(category).coerceAtLeast(0))
        }
    }

    private fun catalogPage() {
        val header = row()
        val title = series?.title ?: page.label
        header.addView(txt(title, if (isTv) 26 else 22, WHITE, true).apply { maxLines = 2 }, LinearLayout.LayoutParams(0, -2, 1f))
        if (series != null) {
            header.addView(button(if (savedFavorites.containsKey(series!!.id)) "★" else "☆") { series?.let { toggleFavorite(it) } })
            header.addView(button("↻") { series?.let { fetchEpisodes(it, true) } }
                .apply { contentDescription = "Dizi bölümlerini yenile" })
            header.addView(button("Geri") { closeSeries() })
        } else if (pageKind() != null && source != null) header.addView(button("Yenile") { fetch(pageKind()!!, true) })
        add(body, header, bottom = 8)
        if (source == null) {
            add(body, txt("Önce bir yayın hesabı ekle.", 16, MUTED), bottom = 12)
            add(body, button("Hesap ekle", true) { pickSourceType() })
            return
        }
        val snapshot = data()
        if (busy && snapshot.isEmpty()) {
            add(body, ProgressBar(this).apply { isIndeterminate = true }, dp(42), dp(42), 10)
            add(body, txt("İçerik ilk kez yükleniyor…", 15, MUTED))
            return
        }
        if (snapshot.isEmpty()) {
            add(body, txt(if (page == Page.CONTINUE) "Yarım kalan film ve dizi bölümlerin burada görünecek."
                else if (page == Page.SERIES && !source!!.xtream) "Bu M3U listesinde dizi bölümü olarak tanınan yayın yok. Sezon grupları için Xtream kullan."
                else notice.ifBlank { "Bu bölümde gösterilecek içerik yok." }, 15, MUTED), bottom = 12)
            if (series != null) add(body, button("Tekrar yükle") { series?.let { fetchEpisodes(it, true) } })
            else if (pageKind() != null) add(body, button("Tekrar yükle") { fetch(pageKind()!!, true) })
            return
        }

        if (series == null) {
            val savedAt = pageKind()?.let { catalogSavedAt[catalogKey(it)] }
            if (savedAt != null && savedAt > 0L) {
                val date = java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale("tr", "TR"))
                    .format(java.util.Date(savedAt))
                add(body, txt("Son güncelleme: $date  •  24 saatte bir", 12, MUTED), bottom = 6)
            }
        }
        if (page == Page.GUIDE) add(body, txt("Program listesini görmek için bir kanal seç.", 13, MUTED), bottom = 8)
        val filterRow = row()
        val search = EditText(this).apply {
            hint = if (series != null) "Bölüm ara…" else if (page == Page.MOVIES || page == Page.SERIES) "Ad, oyuncu, puan, yıl…" else "İçerik ara…"
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
            setText(query); setSingleLine(true)
            setTextColor(WHITE); setHintTextColor(MUTED); textSize = 14f
            background = selector(PANEL)
            setPadding(dp(12), dp(8), dp(12), dp(8)); minHeight = dp(46)
        }
        filterRow.addView(search, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(8) })
        val categoryButton = button(if (category == "Tümü") { if (series != null) "Sezon ▾" else "Kategori ▾" } else category) {
            pickCategory(snapshot) { chosen ->
                category = chosen; render()
                if (isTv) catalogGrid?.requestFocus()
            }
        }.apply {
            maxWidth = dp(if (isTv) 260 else 130); maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        filterRow.addView(button("×") { search.setText("") }.apply {
            minWidth = dp(36); setPadding(dp(8), dp(6), dp(8), dp(6)); contentDescription = "Aramayı temizle"
        }, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = dp(5) })
        filterRow.addView(categoryButton)
        add(body, filterRow, bottom = 7)
        if (series == null) {
            val filters = row()
            val compactFilters = isTv || resources.configuration.screenHeightDp < 440
            val hasVod = snapshot.any { it.kind != Kind.LIVE }
            val sortLabel = if (!compactFilters) librarySort.label else when (librarySort) {
                LibrarySort.PROVIDER -> "Sırala"
                LibrarySort.NAME_ASC -> "A–Z"
                LibrarySort.NAME_DESC -> "Z–A"
                LibrarySort.YEAR_NEWEST -> "En yeni"
                LibrarySort.YEAR_OLDEST -> "En eski"
                LibrarySort.SCORE_DESC -> "Puan ↓"
            }
            val sortOptions = if (hasVod) LibrarySort.entries else
                listOf(LibrarySort.PROVIDER, LibrarySort.NAME_ASC, LibrarySort.NAME_DESC)
            weighted(filters, button("↕  $sortLabel") {
                AlertDialog.Builder(this).setTitle("Sıralama")
                    .setSingleChoiceItems(sortOptions.map { it.label }.toTypedArray(),
                        sortOptions.indexOf(librarySort)) { dialog, i ->
                        librarySort = sortOptions[i]; dialog.dismiss(); render()
                    }.setNegativeButton("Kapat", null).show()
            }.apply { maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END })
            if (hasVod) weighted(filters, button(if (minimumProviderScore > 0) "Puan ≥ ${minimumProviderScore.toInt()}/10"
                else if (compactFilters) "Puan ▾" else "Sağlayıcı puanı ▾") {
                val scores = listOf(0.0, 5.0, 6.0, 7.0, 8.0, 9.0)
                val labels = scores.map { if (it == 0.0) "Tüm içerikler" else "${it.toInt()} / 10 ve üzeri" }
                AlertDialog.Builder(this).setTitle("Sağlayıcı puanı (10 üzerinden)")
                    .setSingleChoiceItems(labels.toTypedArray(), scores.indexOf(minimumProviderScore)) { dialog, i ->
                        minimumProviderScore = scores[i]; dialog.dismiss(); render()
                    }.setNegativeButton("Kapat", null).show()
            }.apply {
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            }, if (compactFilters) 6 else 0)
            if (hasVod) {
                val options = if (compactFilters) filters else row()
                val yearLabel = if (!compactFilters) {
                    if (libraryYear == LibraryYear.ALL) "Yıl ▾" else libraryYear.label
                } else when (libraryYear) {
                    LibraryYear.ALL -> "Yıl ▾"
                    LibraryYear.RECENT -> "2020+"
                    LibraryYear.Y2010 -> "2010–19"
                    LibraryYear.Y2000 -> "2000–09"
                    LibraryYear.CLASSIC -> "≤1999"
                    LibraryYear.UNKNOWN -> "Bilinmiyor"
                }
                weighted(options, button(yearLabel) {
                    val years = LibraryYear.entries
                    AlertDialog.Builder(this).setTitle("Yayın yılı")
                        .setSingleChoiceItems(years.map { it.label }.toTypedArray(), years.indexOf(libraryYear)) { dialog, index ->
                            libraryYear = years[index]; dialog.dismiss(); render()
                        }.setNegativeButton("Kapat", null).show()
                }.apply { maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END })
                weighted(options, button(if (compactFilters) "Sıfırla" else "Filtreleri temizle") {
                    resetLibraryFilters(); render()
                }.apply { maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END }, 0)
                if (!compactFilters) {
                    add(body, filters, bottom = 6)
                    add(body, options, bottom = 6)
                } else add(body, filters, bottom = 6)
            } else add(body, filters, bottom = 6)
        }
        if (page in listOf(Page.FAVORITES, Page.RECENT, Page.CONTINUE)) {
            val types = LibraryKind.entries.filter { page != Page.CONTINUE || it != LibraryKind.LIVE }
            val typeRow = row()
            types.forEach { type ->
                weighted(typeRow, button(type.label, type == libraryKind) {
                    libraryKind = type; minimumProviderScore = 0.0; libraryYear = LibraryYear.ALL; render()
                }.apply { maxLines = 1 })
            }
            add(body, typeRow, bottom = 6)
        }
        val count = txt("İçerikler hazırlanıyor…", 12, MUTED)
        add(body, count, bottom = 6)
        val grid = GridView(this).apply {
            numColumns = if (series != null) 1 else GridView.AUTO_FIT
            columnWidth = dp(if (page == Page.LIVE || page == Page.GUIDE) { if (isTv) 174 else 145 } else { if (isTv) 142 else 132 })
            stretchMode = GridView.STRETCH_COLUMN_WIDTH
            horizontalSpacing = dp(9); verticalSpacing = dp(9)
            gravity = Gravity.CENTER
            clipToPadding = false; setPadding(dp(3), dp(3), dp(3), dp(10))
            isFocusable = true
            setSelector(shape(Color.TRANSPARENT, 12, LAVENDER))
            setDrawSelectorOnTop(true)
            descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
            setOnItemClickListener { _, _, position, _ ->
                (adapter?.getItem(position) as? Media)?.let {
                    when {
                        page == Page.GUIDE -> showEpg(it)
                        page == Page.CONTINUE -> resumeEntry(it)
                        series != null && it.kind == Kind.EPISODE -> openMedia(it)
                        it.kind in listOf(Kind.MOVIE, Kind.SERIES, Kind.EPISODE) -> cinemaDetails(it)
                        else -> openMedia(it)
                    }
                }
            }
            setOnItemLongClickListener { _, _, position, _ ->
                (adapter?.getItem(position) as? Media)?.let { mediaOptions(it) }; true
            }
        }
        catalogGrid = grid
        gridBrowseKey = browseKey()
        val episodeRows = series != null
        val items = MediaAdapter(episodeRows)
        adapter = items
        grid.adapter = items
        body.addView(grid, LinearLayout.LayoutParams(-1, 0, 1f))
        val indexKey = series?.id ?: pageKind()?.name ?: page.name
        val session = generation
        fun refresh(immediate: Boolean = false) {
            catalogSearchJob?.cancel()
            val filters = currentBrowseFilters()
            val q = filters.query
            val cat = filters.category
            val sort = filters.sort
            val kind = filters.kind
            val rating = filters.score
            val year = filters.year
            fun show(result: List<Media>) {
                if (adapter !== items || playing != null || session != generation || filters != currentBrowseFilters()) return
                val previous = gridBrowseKey?.let { browseMemory[it] }?.takeIf { it.filters == filters }
                items.replace(result)
                grid.isEnabled = true
                gridBrowseFilters = filters
                count.text = if (result.isEmpty()) "Sonuç bulunamadı • filtreleri değiştirebilirsin."
                    else "${result.size} / ${snapshot.size} " + (if (episodeRows) "bölüm" else "içerik") +
                        if (!episodeRows && sort == LibrarySort.YEAR_NEWEST && page in listOf(Page.MOVIES, Page.SERIES))
                            " • ${currentReleaseYear()} → geçmiş yıllar" else ""
                if (result.isNotEmpty()) {
                    val found = previous?.itemId?.let { id -> result.indexOfFirst { it.id == id } } ?: -1
                    val position = if (found >= 0) found else (previous?.position ?: 0).coerceIn(0, result.lastIndex)
                    grid.setSelection(position)
                    if (previous?.gridFocused == true && isTv) grid.requestFocus()
                }
            }

            if (episodeRows) {
                val words = searchKey(q).split(' ').filter { it.isNotBlank() }
                val result = snapshot.filter { media ->
                    val searchable = searchKey(listOf(media.title, media.category,
                        media.episode?.label().orEmpty()).joinToString(" "))
                    (cat == "Tümü" || media.category == cat) && words.all { searchable.contains(it) }
                }
                show(result)
                return
            }
            if (q.isBlank() && sort == LibrarySort.PROVIDER && rating <= 0.0 && year == LibraryYear.ALL) {
                if (cat == "Tümü" && kind == LibraryKind.ALL) { show(snapshot); return }
                if (snapshot.size <= 3000) {
                    show(snapshot.filter { (cat == "Tümü" || it.category == cat) && kind.matches(it.kind) })
                } else {
                    count.text = "Filtreleniyor…"
                    grid.isEnabled = false
                    catalogSearchJob = lifecycleScope.launch {
                        val result = withContext(Dispatchers.Default) {
                            snapshot.filter { (cat == "Tümü" || it.category == cat) && kind.matches(it.kind) }
                        }
                        show(result)
                    }
                }
                return
            }

            val releaseKind = if (page in listOf(Page.MOVIES, Page.SERIES) && series == null)
                pageKind() else null
            val releaseSnapshot = releaseKind?.let { cache[it] }
            if (releaseKind != null && releaseSnapshot != null && q.isBlank() &&
                sort == LibrarySort.YEAR_NEWEST && rating <= 0.0 && year == LibraryYear.ALL) {
                val nowYear = currentReleaseYear()
                count.text = "Yayın tarihine göre sıralanıyor…"
                grid.isEnabled = false
                val revision = detailsRevision
                val details = movieInfoCache.mapValues { it.value.second }
                catalogSearchJob = lifecycleScope.launch {
                    try {
                        val sorted = getReleaseOrder(releaseKind, releaseSnapshot, revision, nowYear, details, session)
                        val result = if (cat == "Tümü" && kind == LibraryKind.ALL) sorted else
                            withContext(Dispatchers.Default) {
                                sorted.filter { (cat == "Tümü" || it.category == cat) && kind.matches(it.kind) }
                            }
                        show(result)
                    } catch (e: CancellationException) { throw e }
                      catch (_: Exception) {
                        if (adapter === items && session == generation && filters == currentBrowseFilters()) {
                            items.replace(emptyList()); grid.isEnabled = true
                            count.text = "Liste sıralanamadı. Tekrar dene."
                        }
                    }
                }
                return
            }

            count.text = "Aranıyor…"
            grid.isEnabled = false
            val revision = detailsRevision
            val details = movieInfoCache.mapValues { it.value.second }
            catalogSearchJob = lifecycleScope.launch {
                try {
                    if (!immediate) delay(180)
                    val ready = libraryIndex(indexKey, snapshot, revision, details, session)
                    val result = withContext(Dispatchers.Default) {
                        ready.search(q, cat, sort, kind, rating, year)
                    }
                    show(result)
                } catch (e: CancellationException) { throw e }
                  catch (_: Exception) {
                    if (adapter === items && session == generation && filters == currentBrowseFilters()) {
                        items.replace(emptyList()); grid.isEnabled = true
                        gridBrowseFilters = filters
                        count.text = "Arama hazırlanamadı. Tekrar dene."
                    }
                }
            }
        }
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                query = s.toString()
                gridBrowseKey?.let { putBrowse(it, BrowseMemory(currentBrowseFilters())) }
                refresh()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
        search.setOnEditorActionListener { view, action, _ ->
            if (action == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) {
                val keyboard = getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                keyboard.hideSoftInputFromWindow(view.windowToken, 0)
                rememberBrowse()
                refresh(true)
                if (isTv) grid.requestFocus()
                true
            } else false
        }
        refresh(true)
    }

    private inner class MediaAdapter(private val episodeRows: Boolean = false) : BaseAdapter() {
        private var items: List<Media> = emptyList()
        fun replace(value: List<Media>) { items = value; notifyDataSetChanged() }
        override fun getCount() = items.size
        override fun getItem(position: Int) = items[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val media = items[position]
            if (episodeRows) return episodeRow(media, convertView)
            val card = (convertView as? LinearLayout) ?: col().apply {
                background = shape(PANEL, 10)
                setPadding(dp(5), dp(5), dp(5), dp(7))
                val art = FrameLayout(this@MainActivity).apply { background = shape(PANEL2, 9); clipToOutline = true }
                val image = ImageView(this@MainActivity).apply { scaleType = ImageView.ScaleType.FIT_CENTER; clipToOutline = true }
                val placeholder = txt("▶", 30, LAVENDER, true).apply { gravity = Gravity.CENTER }
                art.addView(placeholder, FrameLayout.LayoutParams(-1, -1))
                art.addView(image, FrameLayout.LayoutParams(-1, -1))
                addView(art, LinearLayout.LayoutParams(-1, dp(if (isTv) 82 else 74)))
                addView(txt("", 14, WHITE, true).apply { maxLines = 2; minLines = 2; ellipsize = android.text.TextUtils.TruncateAt.END })
                addView(txt("", 11, MUTED).apply { maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END })
                addView(watchBar(), LinearLayout.LayoutParams(-1, dp(5)).apply { topMargin = dp(4) })
            }
            val art = card.getChildAt(0) as FrameLayout
            val image = art.getChildAt(1) as ImageView
            val isPoster = media.kind in listOf(Kind.MOVIE, Kind.SERIES, Kind.EPISODE)
            art.layoutParams = LinearLayout.LayoutParams(-1, dp(if (isPoster) { if (isTv) 180 else 170 } else { if (isTv) 96 else 82 }))
            image.scaleType = if (isPoster) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_CENTER
            (card.getChildAt(1) as TextView).text = (if (savedFavorites.containsKey(media.id)) "★ " else "") + media.title
            val info = movieInfoCache[media.id]?.second ?: media.metadata
            val entry = watchEntries[media.id]
            val score = ProviderScore.parse(info?.providerRating)?.let { "★ ${it.normalizedText()}/10" }
            val release = providerRelease(media, info)
            val year = release.date.takeIf { it.isNotBlank() }?.let { date ->
                "${date.substring(8, 10)}.${date.substring(5, 7)}.${date.substring(0, 4)}"
            } ?: release.year?.toString()
            (card.getChildAt(2) as TextView).text = entry?.remainingLabel() ?: entry?.label()
                ?: listOfNotNull(if (isPoster) year ?: "Yıl bilinmiyor" else null, score, media.category).joinToString(" • ")
            val bar = card.getChildAt(3) as ProgressBar
            val percent = entry?.percent()
            bar.visibility = if (percent != null) View.VISIBLE else if (isPoster) View.INVISIBLE else View.GONE
            bar.progress = percent ?: 0
            loadImage(image, media.image)
            return card
        }
    }

    private fun episodeRow(media: Media, convertView: View?): View {
        val card = (convertView as? LinearLayout) ?: row().apply {
            background = shape(PANEL, 12)
            setPadding(dp(8), dp(8), dp(12), dp(8))
            gravity = Gravity.CENTER_VERTICAL
            val art = FrameLayout(this@MainActivity).apply {
                background = shape(PANEL2, 9); clipToOutline = true
                addView(txt("▶", 24, LAVENDER, true).apply { gravity = Gravity.CENTER },
                    FrameLayout.LayoutParams(-1, -1))
                addView(ImageView(this@MainActivity).apply { scaleType = ImageView.ScaleType.CENTER_CROP },
                    FrameLayout.LayoutParams(-1, -1))
            }
            addView(art, LinearLayout.LayoutParams(dp(if (isTv) 148 else 108), dp(if (isTv) 86 else 70))
                .apply { marginEnd = dp(12) })
            val details = col()
            add(details, txt("", 11, LAVENDER, true).apply { maxLines = 1 }, bottom = 3)
            add(details, txt("", if (isTv) 18 else 15, WHITE, true).apply {
                maxLines = 2; ellipsize = android.text.TextUtils.TruncateAt.END
            }, bottom = 4)
            add(details, txt("", 12, MUTED).apply { maxLines = 1 }, bottom = 4)
            add(details, watchBar(), -1, dp(4))
            addView(details, LinearLayout.LayoutParams(0, -2, 1f))
            addView(txt("›", 26, LAVENDER, true).apply { setPadding(dp(10), 0, 0, 0) })
        }
        val image = (card.getChildAt(0) as FrameLayout).getChildAt(1) as ImageView
        loadImage(image, media.image)
        val details = card.getChildAt(1) as LinearLayout
        val entry = watchEntries[media.id]
        val watched = media.id in watchedEpisodes
        (details.getChildAt(0) as TextView).text = media.episode?.label()?.ifBlank { media.category } ?: media.category
        (details.getChildAt(1) as TextView).text = (if (savedFavorites.containsKey(media.id)) "★ " else "") + media.title
        (details.getChildAt(2) as TextView).text = entry?.remainingLabel() ?: entry?.label()
            ?: if (watched) "✓ İzlendi" else "İzle"
        val progress = details.getChildAt(3) as ProgressBar
        progress.progress = entry?.percent() ?: if (watched) 100 else 0
        progress.visibility = if (watched || entry?.percent() != null) View.VISIBLE else View.INVISIBLE
        return card
    }

    private fun loadImage(target: ImageView, address: String) {
        if (target.tag == address && target.drawable != null) return
        target.tag = address
        target.setImageDrawable(null)
        val url = address.toHttpUrlOrNull() ?: return
        cacheImages.get(address)?.let { target.setImageBitmap(it); return }
        val waiting = pendingImages[address]
        if (waiting != null) {
            if (waiting.none { it.get() === target }) waiting.add(java.lang.ref.WeakReference(target))
            return
        }
        pendingImages[address] = mutableListOf(java.lang.ref.WeakReference(target))
        images.execute {
            var decoded: Bitmap? = null
            try {
                api.client.newCall(Request.Builder().url(url).header("User-Agent", "NeoIPTV/4.7").build())
                    .execute().use { response ->
                        val body = response.body ?: return@use
                        if (!response.isSuccessful || body.contentLength() > 3L * 1024 * 1024) return@use
                        val buffer = body.source()
                        if (buffer.request(3L * 1024 * 1024 + 1)) return@use
                        val bytes = buffer.readByteArray()
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                        if (bounds.outWidth <= 0 || bounds.outHeight <= 0 || bounds.outWidth > 20000 || bounds.outHeight > 20000) return@use
                        var sample = 1
                        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 850) sample *= 2
                        decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size,
                            BitmapFactory.Options().apply { inSampleSize = sample })
                    }
            } catch (_: Exception) { /* Artwork is optional. */ }
            finally {
                val ready = decoded
                if (ready != null) cacheImages.put(address, ready)
                runOnUiThread {
                    val targets = pendingImages.remove(address).orEmpty()
                    if (ready != null && !isDestroyed) targets.forEach { ref ->
                        ref.get()?.let { image -> if (image.tag == address) image.setImageBitmap(ready) }
                    }
                }
            }
        }
    }

    private fun freshCatalog(key: Kind): Boolean {
        val savedAt = catalogSavedAt[key] ?: return false
        val now = System.currentTimeMillis()
        return savedAt > 0L && now >= savedAt && now - savedAt < StoredCatalog.DAY_MS
    }

    private fun refreshDueCatalogs() {
        if (source == null || playing != null || !foreground) return
        // Refresh only catalogs which have been opened in this session.
        // M3U uses one shared catalog, while Xtream uses one per media kind.
        cache.keys.map { catalogKey(it) }.distinct().forEach { key ->
            if (!freshCatalog(key)) fetch(key, display = false)
        }
    }

    private data class PreparedCatalog(
        val snapshot: StoredCatalog,
        val lists: Map<Kind, List<Media>>,
        val live: Map<String, Media>?
    )

    private fun prepareCatalog(profile: Source, kind: Kind, snapshot: StoredCatalog): PreparedCatalog {
        val lists = if (profile.xtream) mapOf(kind to snapshot.items)
        else snapshot.items.groupBy { it.kind }.let { groups ->
            listOf(Kind.LIVE, Kind.MOVIE, Kind.SERIES).associateWith { k ->
                groups[if (k == Kind.SERIES) Kind.EPISODE else k].orEmpty()
            }
        }
        return PreparedCatalog(snapshot, lists, lists[Kind.LIVE]?.associateBy { it.id })
    }

    private fun installCatalog(key: Kind, prepared: PreparedCatalog) {
        cache.putAll(prepared.lists)
        if (prepared.live != null) liveIndex = prepared.live
        catalogSavedAt[key] = prepared.snapshot.savedAt
        prepared.lists.keys.forEach {
            invalidateSearchIndex(it.name)
            invalidateReleaseOrder(it)
        }
    }

    private fun resumeLastLiveIfNeeded(key: Kind) {
        if (key != Kind.LIVE || !launchLastChannel || !foreground ||
            page != Page.HOME || playing != null || !cache.containsKey(Kind.LIVE)) return
        launchLastChannel = false
        lastLive()?.let { startPlayer(it, 0L) }
    }

    private fun fetch(kind: Kind, force: Boolean = false, display: Boolean = true) {
        val selected = source ?: return
        val key = catalogKey(kind)
        fun renderVisible() {
            val visible = visibleCatalogKind()
            if (visible != null && catalogKey(visible) == key) render()
            else if (page == Page.HOME && key != Kind.LIVE && !catalogJobs.containsKey(key)) render()
        }
        if (catalogJobs.containsKey(key)) {
            if (display) render()
            return
        }
        // A fresh RAM catalog never triggers a provider call.
        if (!force && cache.containsKey(kind) && freshCatalog(key)) {
            if (display) render()
            resumeLastLiveIfNeeded(key)
            return
        }
        // Failed automatic requests are throttled; manual Refresh bypasses this.
        val lastAttempt = catalogAttempts[key]
        if (!force && lastAttempt != null &&
            SystemClock.elapsedRealtime() - lastAttempt < 15L * 60L * 1000L &&
            diskChecked.contains(key)) {
            if (display) render()
            return
        }
        val token = generation
        catalogErrors.remove(key)
        val download = lifecycleScope.launch(start = CoroutineStart.LAZY) {
            try {
                // First try the encrypted disk snapshot, even for a manual
                // refresh, so the previous list remains available on failure.
                if (!diskChecked.contains(key)) {
                    val stored = withContext(Dispatchers.IO) {
                        catalogStore.read(selected, key)?.let { prepareCatalog(selected, key, it) }
                    }
                    if (token != generation || source != selected) return@launch
                    diskChecked.add(key)
                    if (stored != null && !cache.containsKey(kind)) {
                        installCatalog(key, stored)
                        if (!force && stored.snapshot.fresh()) return@launch
                        renderVisible()
                        resumeLastLiveIfNeeded(key)
                    }
                }
                if (!force && cache.containsKey(kind) && freshCatalog(key)) return@launch
                catalogAttempts[key] = SystemClock.elapsedRealtime()
                val (prepared, saved) = withContext(Dispatchers.IO) {
                    val items = if (selected.xtream) api.load(selected, key)
                        else api.playlist(selected)
                    val snapshot = StoredCatalog(System.currentTimeMillis(), items)
                    val result = prepareCatalog(selected, key, snapshot)
                    result to catalogStore.write(selected, key, snapshot)
                }
                if (token != generation || source != selected) return@launch
                installCatalog(key, prepared)
                if (prepared.lists.keys.any { it != Kind.LIVE }) {
                    movieInfoCache.clear()
                    detailsRevision++
                }
                if (!saved) catalogErrors[key] =
                    "Liste açıldı ancak cihazda saklanamadı; sonraki açılışta tekrar yüklenebilir."
            } catch (e: CancellationException) { throw e }
              catch (_: Exception) {
                if (token == generation && source == selected) {
                    catalogErrors[key] = if (cache.containsKey(kind))
                        "Liste yenilenemedi; önceki liste gösteriliyor."
                    else "Yayın listesi yüklenemedi. Bağlantıyı ve hesap bilgilerini kontrol et."
                }
            } finally {
                if (token == generation && source == selected) {
                    catalogJobs.remove(key)
                    renderVisible()
                    refreshGlobalSearch?.invoke()
                    resumeLastLiveIfNeeded(key)
                }
            }
        }
        catalogJobs[key] = download
        renderVisible()
        download.start()
    }

    private fun fetchEpisodes(media: Media, force: Boolean = false, display: Boolean = true) {
        val selected = source ?: return
        val id = media.id
        if (episodeJobs.containsKey(id)) { if (display) render(); return }
        if (!force && episodeCache.containsKey(id)) {
            // Touch the entry so recently opened series are retained.
            episodeCache.remove(id)?.let { episodeCache[id] = it }
            if (display) render()
            refreshNextEpisode()
            return
        }
        val token = generation
        episodeErrors.remove(id)
        val download = lifecycleScope.launch(start = CoroutineStart.LAZY) {
            try {
                val list = withContext(Dispatchers.IO) { api.episodes(selected, media) }
                if (token != generation || source != selected) return@launch
                episodeCache.remove(id)
                if (episodeCache.size >= 20) {
                    episodeCache.keys.firstOrNull { it != series?.id }?.let { oldest ->
                        episodeCache.remove(oldest)
                        invalidateSearchIndex(oldest)
                    }
                }
                episodeCache[id] = list
                invalidateSearchIndex(id)
            } catch (e: CancellationException) { throw e }
              catch (_: Exception) {
                if (token == generation && source == selected) {
                    episodeErrors[id] = if (episodeCache.containsKey(id))
                        "Bölümler yenilenemedi; önceki liste gösteriliyor."
                    else "Dizi bölümleri yüklenemedi."
                }
            } finally {
                if (token == generation && source == selected) {
                    episodeJobs.remove(id)
                    if (series?.id == id && playing == null) render()
                    refreshNextEpisode()
                }
            }
        }
        episodeJobs[id] = download
        if (display) render()
        download.start()
    }

    private fun canView(media: Media): Boolean {
        val id = source?.id ?: return true
        if (media.kind != Kind.LIVE || id in unlockedProfiles) return true
        val locked = settings.lockedCategories(id)
        if (locked.isEmpty()) return true
        val latest = liveIndex[media.id] ?: return false
        return latest.category !in locked
    }

    private fun lastLive(): Media? {
        return recent.values.asSequence().filter { it.kind == Kind.LIVE }
            .mapNotNull { liveIndex[it.id] }.firstOrNull(::canView)
    }

    private fun settingsPage() {
        val inner = scrollBody()
        val heading = row()
        heading.addView(txt("Ayarlar", if (isTv) 27 else 23, WHITE, true),
            LinearLayout.LayoutParams(0, -2, 1f))
        heading.addView(button("‹ Geri") { closeSettings() })
        add(inner, heading, bottom = 12)
        fun option(label: String, value: String, detail: String = "", action: () -> Unit) {
            val card = col().apply {
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = selector(PANEL, 14)
                isFocusable = true
                isClickable = true
                contentDescription = "$label, $value"
                setOnClickListener { action() }
            }
            val header = row()
            header.addView(txt(label, 16, WHITE, true), LinearLayout.LayoutParams(0, -2, 1f))
            header.addView(txt("$value  ›", 14, LAVENDER, true))
            add(card, header)
            if (detail.isNotBlank()) {
                gap(card, 5)
                add(card, txt(detail, 12, MUTED))
            }
            add(inner, card, bottom = 9)
        }
        fun choices(title: String, labels: Array<String>, selected: Int, action: (Int) -> Unit) {
            AlertDialog.Builder(this).setTitle(title)
                .setSingleChoiceItems(labels, selected) { d, index ->
                    d.dismiss()
                    action(index)
                    render()
                }.setNegativeButton("İptal", null).show()
        }

        line(inner, "Görünüm", 18); gap(inner, 8)
        option("Renk teması", settings.theme.label) {
            val values = NeoTheme.values()
            choices("Renk teması", values.map { it.label }.toTypedArray(),
                values.indexOf(settings.theme)) { settings.theme = values[it] }
        }
        val modes = arrayOf("Orijinal", "Yakınlaştır", "Ekrana yay")
        option("Görüntü oranı", modes[settings.pictureMode]) {
            choices("Varsayılan görüntü oranı", modes, settings.pictureMode) { settings.pictureMode = it }
        }
        val seconds = listOf(3, 5, 8, 0)
        val delayLabels = arrayOf("3 saniye", "5 saniye", "8 saniye", "Gizleme")
        option("Kontrol çubuğu", delayLabels[seconds.indexOf(settings.controlSeconds)]) {
            choices("Kontrol çubuğunu gizle", delayLabels,
                seconds.indexOf(settings.controlSeconds)) { settings.controlSeconds = seconds[it] }
        }
        gap(inner, 8)
        line(inner, "Oynatma", 18); gap(inner, 8)
        option("Otomatik yeniden bağlan", if (settings.autoReconnect) "Açık" else "Kapalı",
            "Bağlantı hatası veya uzun yüklenmede en fazla üç deneme.") {
            settings.autoReconnect = !settings.autoReconnect
            render()
        }
        option("Otomatik sonraki bölüm", if (settings.autoNextEpisode) "Açık" else "Kapalı",
            "Bölüm tamamlandığında aynı dizinin sağlayıcıdaki sıradaki bölümüne geç.") {
            settings.autoNextEpisode = !settings.autoNextEpisode
            render()
        }
        if (settings.autoNextEpisode) {
            val nextDelays = listOf(5, 8, 15)
            option("Bölüm geçiş süresi", "${settings.autoNextSeconds} saniye",
                "Geri sayımda iptal edebilir veya hemen izleyebilirsin.") {
                choices("Sonraki bölüm geri sayımı", nextDelays.map { "$it saniye" }.toTypedArray(),
                    nextDelays.indexOf(settings.autoNextSeconds)) { settings.autoNextSeconds = nextDelays[it] }
            }
        }
        option("Tampon bellek", settings.buffer.label, "Yeni açılacak yayınlarda uygulanır.") {
            val values = NeoBuffer.values()
            choices("Tampon bellek", values.map { it.label }.toTypedArray(), values.indexOf(settings.buffer)) {
                settings.buffer = values[it]
            }
        }
        option("Son kanalla aç", if (settings.resumeLive) "Açık" else "Kapalı",
            "Uygulama ilk açıldığında son izlenen uygun canlı kanala dön.") {
            settings.resumeLive = !settings.resumeLive
            render()
        }
        gap(inner, 8)
        line(inner, "Ebeveyn kontrolü", 18); gap(inner, 8)
        val profile = source
        if (profile != null) {
            val locks = settings.lockedCategories(profile.id)
            option("Canlı TV kategori kilidi", "${locks.size} kategori",
                "Bu hesaptaki seçili canlı TV kategorilerini PIN ile gizle.") {
                parentalMenu(profile)
            }
            if (profile.id in unlockedProfiles) option("Kategorileri tekrar kilitle", "Kilitle") {
                unlockedProfiles.remove(profile.id)
                render()
            }
        } else {
            add(inner, txt("Kategori kilitlemek için bir yayın hesabı ekle.", 13, MUTED))
        }
        gap(inner, 12)
        add(inner, txt("NEO IPTV 4.7", 14, MUTED, true))
    }

    private fun pinInput(title: String, onPin: (String) -> Unit) {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            filters = arrayOf(android.text.InputFilter.LengthFilter(6))
            hint = "4–6 rakam"
            setSingleLine(true)
        }
        val holder = col().apply { setPadding(dp(20), dp(8), dp(20), 0); addView(input) }
        val dialog = AlertDialog.Builder(this).setTitle(title).setView(holder)
            .setNegativeButton("İptal", null).setPositiveButton("Tamam", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val pin = input.text.toString()
                if (!pin.matches(Regex("[0-9]{4,6}"))) {
                    input.error = "4–6 rakam gir."
                } else {
                    dialog.dismiss()
                    onPin(pin)
                }
            }
        }
        dialog.show()
    }

    private fun parentalMenu(profile: Source) {
        val key = "pin:${profile.id}"
        val stored = try { vault.get(key) } catch (_: Exception) {
            toast("PIN kaydı okunamadı."); return
        }
        if (stored == null && settings.lockedCategories(profile.id).isNotEmpty()) {
            toast("PIN kaydı eksik. Kategoriler güvenlik nedeniyle kilitli kalır.")
            return
        }
        if (stored == null) {
            pinInput("Yeni kategori PIN'i") { pin ->
                pinInput("PIN'i tekrar gir") { confirmation ->
                    if (confirmation != pin) toast("PIN'ler uyuşmuyor.")
                    else {
                        try {
                            vault.put(key, pin)
                            unlockedProfiles.add(profile.id)
                            selectLockedCategories(profile)
                        } catch (_: Exception) { toast("PIN kaydedilemedi.") }
                    }
                }
            }
            return
        }
        if (profile.id in unlockedProfiles) {
            selectLockedCategories(profile)
        } else pinInput("Kategori PIN'i") { pin ->
            if (pin == stored) {
                unlockedProfiles.add(profile.id)
                selectLockedCategories(profile)
            } else toast("Hatalı PIN.")
        }
    }

    private fun selectLockedCategories(profile: Source) {
        if (source?.id != profile.id) return
        val old = settings.lockedCategories(profile.id)
        val categories = (cache[Kind.LIVE].orEmpty().map { it.category } + old).distinct().sorted()
        if (categories.isEmpty()) {
            toast("Önce canlı TV listesi yüklenmeli.")
            fetch(Kind.LIVE)
            return
        }
        val selected = old.toMutableSet()
        val checked = categories.map { it in selected }.toBooleanArray()
        AlertDialog.Builder(this).setTitle("Gizlenecek canlı TV kategorileri")
            .setMultiChoiceItems(categories.toTypedArray(), checked) { _, i, enabled ->
                if (enabled) selected.add(categories[i]) else selected.remove(categories[i])
            }
            .setPositiveButton("Kaydet ve kilitle") { _, _ ->
                settings.setLockedCategories(profile.id, selected)
                unlockedProfiles.remove(profile.id)
                render()
            }
            .setNeutralButton("Bu oturumda aç") { _, _ ->
                unlockedProfiles.add(profile.id)
                render()
            }
            .setNegativeButton("İptal") { _, _ ->
                unlockedProfiles.remove(profile.id)
                render()
            }
            .setOnCancelListener {
                unlockedProfiles.remove(profile.id)
                render()
            }.show()
    }

    private fun cinemaDetails(media: Media) {
        movieInfoDialog?.dismiss()
        movieInfoJob?.cancel()

        val dialog = Dialog(this)
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        movieInfoDialog = dialog

        val frame = col().apply {
            background = shape(BG, 20, PANEL2)
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        val header = row()
        header.addView(txt(if (media.kind == Kind.SERIES) "Dizi bilgileri" else "İçerik bilgileri",
            if (isTv) 22 else 19, WHITE, true), LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(button("×") { dialog.dismiss() })
        add(frame, header, bottom = 10)

        val scroll = ScrollView(this).apply {
            isFillViewport = false
            isFocusable = true
        }
        val content = col().apply { setPadding(0, 0, 0, dp(10)) }
        scroll.addView(content)
        frame.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val banner = row().apply { gravity = Gravity.TOP }
        val cover = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = shape(PANEL2, 12)
            clipToOutline = true
            contentDescription = "İçerik afişi"
        }
        banner.addView(cover, LinearLayout.LayoutParams(dp(if (isTv) 148 else 104),
            dp(if (isTv) 218 else 154)).apply { marginEnd = dp(14) })

        val summary = col()
        val title = txt("", if (isTv) 26 else 20, WHITE, true)
        add(summary, title, bottom = 6)
        val facts = txt("", if (isTv) 15 else 13, MUTED)
        add(summary, facts, bottom = 10)
        val providerBadge = txt("", if (isTv) 20 else 16, WHITE, true).apply {
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = shape(0xFF70531B.toInt(), 10)
        }
        add(summary, providerBadge, bottom = 6)
        val sourceRating = txt("", 12, MUTED).apply { visibility = View.GONE }
        add(summary, sourceRating, bottom = 4)
        val ratingNote = txt("", 12, MUTED)
        add(summary, ratingNote)
        banner.addView(summary, LinearLayout.LayoutParams(0, -2, 1f))
        add(content, banner, bottom = 15)

        val loading = row()
        loading.addView(ProgressBar(this).apply { isIndeterminate = true },
            LinearLayout.LayoutParams(dp(28), dp(28)).apply { marginEnd = dp(10) })
        loading.addView(txt("Sağlayıcıdan bilgiler alınıyor…", 13, MUTED),
            LinearLayout.LayoutParams(0, -2, 1f))
        add(content, loading, bottom = 12)

        val details = col().apply {
            background = shape(PANEL, 14)
            setPadding(dp(14), dp(12), dp(14), dp(14))
        }
        add(details, txt("Konu", 18, WHITE, true), bottom = 7)
        val plot = txt("", if (isTv) 16 else 14, WHITE)
        plot.setLineSpacing(dp(2).toFloat(), 1.1f)
        add(details, plot, bottom = 12)
        val credits = col()
        add(details, credits)
        val status = txt("", 12, MUTED)
        add(details, status)
        add(content, details, bottom = 10)

        val entry = watchEntries[media.id]?.takeIf { it.resumable() }
        val position = if (media.url.isNotBlank()) resumePosition(media) else 0L
        if (position > 0L) {
            val progress = cardProgress(entry, position)
            add(content, progress, bottom = 8)
        }

        val actions = row()
        weighted(actions, button(
            if (media.kind == Kind.SERIES) "Bölümler" else if (position > 0L) "▶ Devam et" else "▶ İzle", true
        ) {
            dialog.dismiss()
            if (position > 0L && media.url.isNotBlank()) startPlayer(media, position) else openMedia(media)
        })
        weighted(actions, button(
            if (savedFavorites.containsKey(media.id)) "★ Favoriden çıkar" else "☆ Favori"
        ) {
            dialog.dismiss()
            toggleFavorite(media)
        }, 0)
        add(frame, actions)
        if (position > 0L && media.url.isNotBlank()) {
            gap(frame, 6)
            add(frame, button("↻ Baştan izle") { dialog.dismiss(); startPlayer(media, 0L) })
        }

        fun display(info: MovieInfo, pending: Boolean) {
            title.text = info.title.ifBlank { media.title }
            facts.text = listOf(info.year, info.duration, info.genre.ifBlank { media.category })
                .filter { it.isNotBlank() }.joinToString("  •  ")
            val score = ProviderScore.parse(info.providerRating)
            providerBadge.text = if (score != null) "★ Sağlayıcı  ${score.normalizedText()}/10"
                else if (pending) "Sağlayıcı puanı  —" else "Sağlayıcı puanı yok"
            val showOriginal = score != null && score.declaredScale != 10
            sourceRating.visibility = if (showOriginal) View.VISIBLE else View.GONE
            sourceRating.text = if (showOriginal) "Gelen değer: ${score?.sourceText().orEmpty()}" else ""
            ratingNote.text = when {
                score == null && pending -> "Puan bilgisi bekleniyor"
                score == null -> "Sağlayıcı geçerli puan bildirmedi."
                score.declaredScale == 5 -> "5 üzerinden gelen puan, karşılaştırma için 10 üzerinden gösteriliyor."
                score.declaredScale == null -> "Ölçek bildirilmedi; filtre için 10 üzerinden kabul edildi."
                else -> "Sağlayıcının gönderdiği puan"
            }
            plot.text = info.plot.take(5000).ifBlank {
                if (pending) "Konu yükleniyor…" else "Sağlayıcı konu açıklaması göndermedi."
            }
            credits.removeAllViews()
            fun credit(label: String, value: String) {
                if (value.isBlank()) return
                add(credits, txt(label, 13, LAVENDER, true), bottom = 3)
                add(credits, txt(value.take(1200), 14, WHITE), bottom = 9)
            }
            credit("Yönetmen", info.director)
            credit("Oyuncular", info.cast)
            status.text = when {
                pending -> ""
                info.providerError -> "Ayrıntı isteği başarısız oldu. Listedeki mevcut bilgiler gösteriliyor."
                else -> "Bilgi kaynağı: IPTV sağlayıcısı / M3U listesi"
            }
            status.visibility = if (status.text.isBlank()) View.GONE else View.VISIBLE
            loading.visibility = if (pending) View.VISIBLE else View.GONE
            if (info.poster.isNotBlank()) {
                cover.visibility = View.VISIBLE
                if (cover.tag != info.poster) loadImage(cover, info.poster)
            } else cover.visibility = View.GONE
        }

        dialog.setContentView(frame)
        dialog.setOnDismissListener {
            if (movieInfoDialog === dialog) {
                movieInfoJob?.cancel()
                movieInfoJob = null
                movieInfoDialog = null
            }
        }
        dialog.show()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        val width = (resources.displayMetrics.widthPixels * (if (isTv) 0.78f else 0.94f)).toInt()
        val height = (resources.displayMetrics.heightPixels * (if (isTv) 0.88f else 0.80f)).toInt()
        dialog.window?.setLayout(width, height)
        if (isTv) actions.getChildAt(0)?.requestFocus()

        val cached = movieInfoCache[media.id]
        if (cached != null && SystemClock.elapsedRealtime() - cached.first <
            (if (cached.second.providerError) 30000L else 300000L)) {
            display(cached.second, false)
            return
        }
        val profile = source
        val needsRequest = profile?.xtream == true && media.streamId.isNotBlank() &&
            media.kind in listOf(Kind.MOVIE, Kind.SERIES)
        display(MovieInfo.basic(media), needsRequest)
        if (!needsRequest) return

        movieInfoJob = lifecycleScope.launch {
            try {
                val info = withContext(Dispatchers.IO) { api.movieInfo(profile, media) }
                if (movieInfoCache.size >= 120) {
                    movieInfoCache.keys.firstOrNull()?.let { movieInfoCache.remove(it) }
                }
                if (source != profile) return@launch
                movieInfoCache[media.id] = SystemClock.elapsedRealtime() to info
                detailsRevision++
                adapter?.notifyDataSetChanged()
                if (movieInfoDialog === dialog && dialog.isShowing) display(info, false)
            } catch (e: CancellationException) { throw e }
              catch (_: Exception) {
                if (movieInfoDialog === dialog && dialog.isShowing)
                    display(MovieInfo.basic(media).copy(providerError = true), false)
            }
        }
    }

    private fun applyGuideText() {
        val now = System.currentTimeMillis()
        val live = playing?.kind == Kind.LIVE
        playerClock?.let {
            val time = playerClockFormat.format(java.util.Date(now))
            if (it.text.toString() != time) it.text = time
        }
        val programs = if (live && guideMediaId == playing?.id) guidePrograms else emptyList()
        val current = programs.firstOrNull { it.isNow(now) }
        val next = programs.filter { (it.startMs ?: 0L) > now }.minByOrNull { it.startMs ?: Long.MAX_VALUE }
        val text = when {
            current != null -> "Şimdi: ${current.title}" + (next?.let { "\nSonra: ${it.title}" } ?: "")
            next != null -> "Sıradaki: ${next.title}"
            live -> "Yayın rehberi bilgisi yok"
            else -> ""
        }
        playerGuide?.let {
            if (it.text.toString() != text) it.text = text
            it.visibility = if (text.isBlank()) View.GONE else View.VISIBLE
        }
        val progress = current?.progress(now)
        playerGuideProgress?.let {
            it.visibility = if (progress != null) View.VISIBLE else View.GONE
            if (progress != null) it.progress = progress
        }
        val timing = if (current != null) {
            val start = current.startMs?.let { playerClockFormat.format(java.util.Date(it)) }.orEmpty()
            val end = current.endMs?.let { playerClockFormat.format(java.util.Date(it)) }.orEmpty()
            val range = if (start.isNotBlank() && end.isNotBlank()) "$start – $end" else ""
            val remaining = if (progress != null) current.endMs?.let {
                "${((it - now).coerceAtLeast(0L) + 59_999L) / 60_000L} dk kaldı"
            }.orEmpty() else ""
            listOf(range, remaining).filter { it.isNotBlank() }.joinToString("  •  ")
        } else ""
        playerGuideTime?.let {
            if (it.text.toString() != timing) it.text = timing
            it.visibility = if (timing.isBlank()) View.GONE else View.VISIBLE
        }
    }

    private fun updateGuide(media: Media) {
        playerGuideJob?.cancel()
        guideCheckedAt = SystemClock.elapsedRealtime()
        if (guideMediaId != media.id) guidePrograms = emptyList()
        guideMediaId = media.id
        applyGuideText()
        val profile = source ?: return
        if (!profile.xtream || media.kind != Kind.LIVE || media.streamId.isBlank()) return
        fun display(programs: List<EpgProgram>) {
            if (source != profile || playing?.id != media.id || guideMediaId != media.id) return
            guidePrograms = programs
            applyGuideText()
        }
        val cached = guideCache[media.id]
        if (cached != null && SystemClock.elapsedRealtime() - cached.first < 120000L) {
            display(cached.second)
            return
        }
        playerGuideJob = lifecycleScope.launch {
            try {
                delay(700L)
                val programs = withContext(Dispatchers.IO) { api.epg(profile, media) }
                if (source != profile || playing?.id != media.id) return@launch
                if (guideCache.size >= 100) guideCache.keys.firstOrNull()?.let { guideCache.remove(it) }
                guideCache[media.id] = SystemClock.elapsedRealtime() to programs
                display(programs)
            } catch (e: CancellationException) { throw e }
              catch (_: Exception) { /* EPG yoksa video etkilenmez. */ }
        }
    }

    private fun monitorPlayback() {
        val p = player ?: return
        val media = playing ?: return
        if (!foreground && !inPictureMode()) return
        if (p.currentMediaItem?.mediaId != media.id) return
        val now = SystemClock.elapsedRealtime()
        if (p.isPlaying) {
            retryTask?.let(handler::removeCallbacks); retryTask = null
            bufferingSince = 0L
            if (stableSince == 0L) stableSince = now
            if (now - stableSince >= 30000L) retryCount = 0
            return
        }
        stableSince = 0L
        if (p.playWhenReady && p.playbackState == Player.STATE_BUFFERING) {
            if (bufferingSince == 0L) bufferingSince = now
            if (settings.autoReconnect && retryTask == null &&
                now - bufferingSince >= settings.buffer.stallMs) {
                bufferingSince = now
                if (retryCount < 3) scheduleRetry(p, media, "Yayın uzun süredir yükleniyor")
                else {
                    playerStatus?.text = "Yayın yüklenemedi • Yenile ile tekrar dene."
                    showControls(false)
                }
            }
        } else bufferingSince = 0L
    }

    private fun scheduleRetry(exo: ExoPlayer, media: Media, reason: String) {
        if (!foreground && !inPictureMode()) return
        if (!settings.autoReconnect || !exo.playWhenReady || retryCount >= 3) {
            playerStatus?.text = "$reason • Yenile ile tekrar dene."
            return
        }
        if (retryTask != null) return
        retryCount++
        stableSince = 0L
        playerStatus?.text = "$reason • $retryCount/3"
        val task = Runnable {
            retryTask = null
            if (player === exo && playing?.id == media.id && (foreground || inPictureMode()) &&
                exo.currentMediaItem?.mediaId == media.id && !isFinishing && !isDestroyed && exo.playWhenReady &&
                !(exo.playbackState == Player.STATE_READY && exo.playerError == null)) {
                bufferingSince = SystemClock.elapsedRealtime()
                val oldPosition = exo.currentPosition.coerceAtLeast(0L)
                exo.stop()
                if (media.kind == Kind.LIVE) exo.seekToDefaultPosition()
                else exo.seekTo(oldPosition)
                exo.prepare()
                exo.play()
            }
        }
        retryTask = task
        handler.postDelayed(task, retryCount * 2500L)
    }

    private fun profilePage() {
        val inner = scrollBody()
        line(inner, "Yayın hesapları", 24); gap(inner)
        add(inner, button("+ Yeni hesap", true) { pickSourceType() }, bottom = 12)
        add(inner, button(if (isTv) "▦  Telefonla hesap ekle" else "▦  TV’ye gönder", true) {
            if (isTv) showTvPairing() else scanTvQr()
        }, bottom = 12)
        if (profiles.isEmpty()) add(inner, txt("Henüz hesap yok.", 15, MUTED))
        profiles.forEach { profile ->
            val card = col().apply { background = shape(PANEL, 14); setPadding(dp(14), dp(12), dp(14), dp(12)) }
            add(card, txt(profile.name, 19, WHITE, true))
            add(card, txt(if (profile.xtream) "Xtream Codes" else "M3U / M3U8", 13, MUTED), bottom = 8)
            val actions = row()
            weighted(actions, button(if (source?.id == profile.id) "✓ Aktif" else "Seç", source?.id == profile.id) { activate(profile) })
            weighted(actions, button("Düzenle") { sourceForm(profile.xtream, profile) })
            weighted(actions, button("Sil") { removeProfile(profile) }, 0)
            add(card, actions)
            add(inner, card, bottom = 10)
        }
        add(inner, txt("Yalnızca erişim iznin olan yayınları ekle. HTTPS bağlantıları tercih et.", 13, MUTED), bottom = 12)
        add(inner, button("Listem / Favoriler") { go(Page.FAVORITES) }, bottom = 8)
        add(inner, button("İzlemeye devam et") { go(Page.CONTINUE) }, bottom = 8)
        add(inner, button("Son izlenenler") { go(Page.RECENT) }, bottom = 8)
        add(inner, button("TV Rehberi") { go(Page.GUIDE) }, bottom = 8)
        add(inner, button("Ayarlar") { go(Page.SETTINGS) }, bottom = 8)
    }

    private fun pickSourceType() {
        val options = if (isTv) arrayOf("Telefonla QR üzerinden ekle", "Xtream Codes", "M3U / M3U8 URL")
            else arrayOf("Xtream Codes", "M3U / M3U8 URL")
        AlertDialog.Builder(this).setTitle("Yayın kaynağı ekle")
            .setItems(options) { _, i ->
                if (isTv && i == 0) showTvPairing()
                else sourceForm(i == if (isTv) 1 else 0)
            }.show()
    }

    private fun scanTvQr() {
        if (isTv) return
        if (!packageManager.hasSystemFeature("android.hardware.camera") &&
            !packageManager.hasSystemFeature("android.hardware.camera.front")) {
            toast("Bu cihazda QR okuyabilecek kamera bulunamadı.")
            return
        }
        try {
            qrScanner.launch(ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                .setPrompt("Kendi TV’ndeki NEO IPTV QR kodunu okut")
                .setBeepEnabled(false).setOrientationLocked(false))
        } catch (_: Exception) {
            toast("Kamera açılamadı. Kamera iznini kontrol et.")
        }
    }

    private fun showTvPairing() {
        if (!isTv || pairDialog?.isShowing == true) return
        val content = col().apply {
            setPadding(dp(24), dp(12), dp(24), dp(12))
            gravity = Gravity.CENTER_HORIZONTAL
        }
        val hint = txt("QR hazırlanıyor…", 17, WHITE, true).apply {
            gravity = Gravity.CENTER
        }
        val image = ImageView(this).apply {
            visibility = View.GONE
            contentDescription = "Telefonla eşleştirme QR kodu"
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        val maxQr = (resources.displayMetrics.heightPixels * .48f).toInt()
        val qrSize = minOf(dp(320), maxQr)
        add(content, hint, bottom = 10)
        content.addView(image, LinearLayout.LayoutParams(qrSize, qrSize))
        add(content, txt("Telefonun normal kamerasıyla okut ve tarayıcıda hesabını gir. İstersen NEO IPTV → TV’ye gönder ile de okutabilirsin. Aynı yerel ağda olun.", 14, MUTED)
            .apply { gravity = Gravity.CENTER }, bottom = 6)
        val timer = txt("", 14, LAVENDER, true).apply { gravity = Gravity.CENTER }
        add(content, timer)
        val dialog = AlertDialog.Builder(this).setTitle("Telefonla hesap ekle")
            .setView(content).setNegativeButton("Kapat", null).create()
        pairDialog = dialog
        // Keep ownership even if the Activity is stopped while a socket is being opened.
        val opened = java.util.concurrent.atomic.AtomicReference<TvPairing.Server?>()
        dialog.setOnDismissListener {
            if (pairDialog === dialog) {
                pairDialog = null
                pairJob?.cancel()
                pairJob = null
            }
            opened.getAndSet(null)?.close()
        }
        dialog.show()
        dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        pairJob = lifecycleScope.launch {
            var countdown: Job? = null
            try {
                val server = withContext(Dispatchers.IO) {
                    val created = TvPairing.open(applicationContext)
                    opened.set(created)
                    created
                }
                if (!dialog.isShowing) return@launch
                val bitmap = withContext(Dispatchers.IO) { TvPairing.qrBitmap(server.ticket) }
                if (!dialog.isShowing) return@launch
                image.setImageBitmap(bitmap)
                image.visibility = View.VISIBLE
                hint.text = "Telefonunun kamerasıyla okut"
                val deadline = SystemClock.elapsedRealtime() + TvPairing.SESSION_SECONDS * 1000L
                countdown = launch {
                    while (dialog.isShowing) {
                        val seconds = ((deadline - SystemClock.elapsedRealtime() + 999L) / 1000L)
                            .coerceAtLeast(0L)
                        timer.text = "Kod süresi: %d:%02d".format(seconds / 60, seconds % 60)
                        if (seconds == 0L) {
                            server.close()
                            break
                        }
                        delay(1000L)
                    }
                }
                val profile = withContext(Dispatchers.IO) { server.awaitAccount() }
                if (!dialog.isShowing) return@launch
                // Detach the completed job before dismissing; no cancellation of confirmation.
                pairJob = null
                dialog.dismiss()
                if (profile == null) toast("Eşleştirme sona erdi. Yeni QR kod oluştur.")
                else confirmTvAccount(profile)
            } catch (e: CancellationException) { throw e }
              catch (_: Exception) {
                if (dialog.isShowing) {
                    hint.text = "Yerel ağ bağlantısı bulunamadı."
                    timer.text = "TV’yi Wi-Fi veya Ethernet ağına bağlayıp tekrar dene."
                    image.visibility = View.GONE
                }
            } finally {
                countdown?.cancel()
                opened.getAndSet(null)?.close()
            }
        }
    }

    private fun selectAccountForTv(ticket: PairTicket) {
        if (isTv) return
        val saved = profiles.toList()
        val labels = saved.map { p ->
            p.name + if (p.xtream) " • Xtream" else " • M3U"
        } + listOf("+ Yeni Xtream hesabı", "+ Yeni M3U / M3U8 URL")
        AlertDialog.Builder(this).setTitle("TV’ye hangi hesabı gönderelim?")
            .setItems(labels.toTypedArray()) { _, index ->
                if (index < saved.size) {
                    val profile = saved[index]
                    AlertDialog.Builder(this).setTitle("Hesabı TV’ye gönder?")
                        .setMessage("${profile.name}\nHesap bilgileri taradığın TV’ye şifreli olarak gönderilecek.")
                        .setNegativeButton("İptal", null)
                        .setPositiveButton("Gönder") { _, _ -> sendAccountToTv(ticket, profile) }.show()
                } else pairAccountForm(ticket, index == saved.size)
            }.setNegativeButton("İptal", null).show()
    }

    private fun pairAccountForm(ticket: PairTicket, xtream: Boolean) {
        val fields = col().apply { setPadding(dp(20), dp(12), dp(20), dp(8)) }
        fun field(label: String, initial: String, type: Int): EditText {
            add(fields, txt(label, 13, MUTED), bottom = 4)
            val input = EditText(this@MainActivity).apply {
                setSingleLine(true)
                inputType = type
                setText(initial)
                setTextColor(WHITE)
                background = selector(PANEL)
                setPadding(dp(10), dp(8), dp(10), dp(8))
            }
            add(fields, input, -1, dp(48), 10)
            return input
        }
        val name = field("Hesap adı", if (xtream) "IPTV hesabım" else "M3U listem", InputType.TYPE_CLASS_TEXT)
        val address = field(if (xtream) "Sunucu adresi" else "M3U / M3U8 URL", "",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI)
        val user = if (xtream) field("Kullanıcı adı", "", InputType.TYPE_CLASS_TEXT) else null
        val password = if (xtream) field("Şifre", "",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD) else null
        val scroll = ScrollView(this).apply { addView(fields) }
        val dialog = AlertDialog.Builder(this)
            .setTitle(if (xtream) "TV’ye Xtream gönder" else "TV’ye M3U / M3U8 gönder")
            .setView(scroll).setNegativeButton("İptal", null).setPositiveButton("Gönder", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val profile = Source(java.util.UUID.randomUUID().toString(),
                    name.text.toString().trim(), xtream, address.text.toString().trim(),
                    user?.text?.toString()?.trim().orEmpty(), password?.text?.toString().orEmpty())
                if (!TvPairing.validSource(profile)) {
                    toast("Alanları kontrol et. Adres http:// veya https:// ile başlamalı.")
                    return@setOnClickListener
                }
                dialog.dismiss()
                sendAccountToTv(ticket, profile)
            }
        }
        dialog.show()
    }

    private fun sendAccountToTv(ticket: PairTicket, profile: Source) {
        if (!TvPairing.validSource(profile)) {
            toast("Hesap bilgileri geçerli değil.")
            return
        }
        val dialog = AlertDialog.Builder(this).setTitle("TV’ye gönderiliyor…")
            .setMessage("Yerel ağ bağlantısı kuruluyor.").setCancelable(false).create()
        dialog.show()
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) { TvPairing.send(ticket, profile) }
                dialog.dismiss()
                if (!isFinishing && !isDestroyed) AlertDialog.Builder(this@MainActivity)
                    .setTitle("TV hesabı aldı")
                    .setMessage("Hesabı eklemek için televizyon ekranındaki onay düğmesine bas.")
                    .setPositiveButton("Tamam", null).show()
            } catch (e: CancellationException) { throw e }
              catch (_: Exception) {
                if (!isFinishing && !isDestroyed)
                    toast("Gönderilemedi. Aynı ağda olduğunuzu kontrol et ve TV’de yeni QR aç.")
            } finally { dialog.dismiss() }
        }
    }

    private fun confirmTvAccount(profile: Source) {
        val host = profile.address.toHttpUrlOrNull()?.host.orEmpty()
        val type = if (profile.xtream) "Xtream Codes" else "M3U / M3U8"
        val dialog = AlertDialog.Builder(this).setTitle("Telefondan hesap geldi")
            .setMessage("${profile.name}\n$type\n$host\n\nBu hesabı TV’ye ekleyip etkinleştirmek istiyor musun?")
            .setNegativeButton("Reddet", null).setPositiveButton("Onayla", null).create()
        pairConfirmation = dialog
        dialog.setOnDismissListener { if (pairConfirmation === dialog) pairConfirmation = null }
        dialog.setOnShowListener {
            val positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            positive.setOnClickListener {
                val existing = profiles.firstOrNull {
                    it.xtream == profile.xtream && it.address == profile.address &&
                        it.user == profile.user && it.password == profile.password
                }
                if (existing != null) {
                    dialog.dismiss()
                    activate(existing)
                    toast("Kayıtlı hesap etkinleştirildi.")
                    return@setOnClickListener
                }
                positive.isEnabled = false
                positive.text = "Kontrol ediliyor…"
                lifecycleScope.launch {
                    try {
                        val initial = withContext(Dispatchers.IO) {
                            api.verify(profile)
                            if (profile.xtream) null else api.playlist(profile)
                        }
                        if (!dialog.isShowing || !foreground) return@launch
                        profiles.add(profile)
                        try { saveProfiles() }
                        catch (_: Exception) {
                            profiles.remove(profile)
                            toast("Hesap güvenli şekilde kaydedilemedi.")
                            return@launch
                        }
                        val preloadedAt = if (initial != null) System.currentTimeMillis() else 0L
                        val preloadSaved = if (initial != null) withContext(Dispatchers.IO) {
                            catalogStore.write(profile, Kind.LIVE, StoredCatalog(preloadedAt, initial))
                        } else true
                        if (!isDestroyed) {
                            dialog.dismiss()
                            activate(profile, initial, preloadedAt)
                            toast(if (preloadSaved) "Hesap TV’ye eklendi." else "Hesap eklendi. Listeyi Yenile.")
                        }
                    } catch (e: CancellationException) { throw e }
                      catch (_: Exception) {
                        if (dialog.isShowing) toast("Sağlayıcı bağlantısı başarısız. Bilgileri kontrol et.")
                    } finally {
                        if (dialog.isShowing) {
                            positive.isEnabled = true
                            positive.text = "Onayla"
                        }
                    }
                }
            }
        }
        dialog.show()
    }

    private fun sourceForm(xtream: Boolean, original: Source? = null) {
        val fields = col().apply { setPadding(dp(20), dp(12), dp(20), dp(4)) }
        fun field(hint: String, value: String, type: Int = InputType.TYPE_CLASS_TEXT): EditText {
            add(fields, txt(hint, 12, MUTED), bottom = 3)
            val edit = EditText(this@MainActivity)
            edit.setSingleLine(true)
            edit.inputType = type
            edit.setText(value)
            edit.setTextColor(WHITE)
            edit.setPadding(dp(10), dp(8), dp(10), dp(8))
            edit.background = selector(PANEL)
            this@MainActivity.add(fields, edit, -1, dp(48), 10)
            return edit
        }
        val name = field("Hesap adı", original?.name ?: if (xtream) "IPTV hesabım" else "M3U listem")
        val address = field(if (xtream) "Sunucu adresi (https://…)" else "M3U/M3U8 URL",
            original?.address.orEmpty(), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI)
        val username = if (xtream) field("Kullanıcı adı", original?.user.orEmpty()) else null
        val password = if (xtream) field("Şifre", original?.password.orEmpty(),
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD) else null
        val scroll = ScrollView(this).apply { addView(fields) }
        val dialog = AlertDialog.Builder(this).setTitle(if (xtream) "Xtream Codes" else "M3U / M3U8")
            .setView(scroll).setNegativeButton("İptal", null).setPositiveButton("Bağlan", null).create()
        dialog.setOnShowListener {
            val positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            positive.setOnClickListener {
                val addressText = address.text.toString().trim()
                val parsed = addressText.toHttpUrlOrNull()
                if (name.text.toString().isBlank() || parsed == null ||
                    (xtream && (username?.text.isNullOrBlank() || password?.text.isNullOrBlank()))) {
                    toast("Tüm alanları doldur. Adres http:// veya https:// ile başlamalı.")
                    return@setOnClickListener
                }
                val profile = Source(original?.id ?: java.util.UUID.randomUUID().toString(),
                    name.text.toString().trim(), xtream, addressText,
                    username?.text?.toString()?.trim().orEmpty(), password?.text?.toString().orEmpty())
                positive.isEnabled = false; positive.text = "Kontrol ediliyor…"
                lifecycleScope.launch {
                    try {
                        val initial = withContext(Dispatchers.IO) {
                            api.verify(profile)
                            if (xtream) null else api.playlist(profile)
                        }
                        if (!dialog.isShowing) return@launch
                        val oldProfiles = profiles.toList()
                        profiles.removeAll { it.id == profile.id }; profiles.add(profile)
                        try { saveProfiles() }
                        catch (_: Exception) {
                            profiles.clear(); profiles.addAll(oldProfiles)
                            toast("Hesap cihazda güvenli şekilde kaydedilemedi.")
                            return@launch
                        }
                        if (original != null && (original.address != profile.address ||
                            original.user != profile.user || original.password != profile.password)) {
                            vault.remove("favorites:${profile.id}")
                            vault.remove("recent:${profile.id}")
                            vault.remove("watched:${profile.id}")
                        }
                        val preloadedAt = if (initial != null) System.currentTimeMillis() else 0L
                        val preloadSaved = if (initial != null) withContext(Dispatchers.IO) {
                            catalogStore.write(profile, Kind.LIVE, StoredCatalog(preloadedAt, initial))
                        } else true
                        dialog.dismiss()
                        activate(profile, initial, preloadedAt)
                        if (!preloadSaved) toast("Liste cihazda saklanamadı; Yenile ile tekrar dene.")
                    } catch (e: CancellationException) { throw e }
                      catch (_: Exception) { if (dialog.isShowing) toast("Bağlantı başarısız. Adres ve giriş bilgilerini kontrol et.") }
                    finally { positive.isEnabled = true; positive.text = "Bağlan" }
                }
            }
        }
        dialog.show()
    }

    private fun saveProfiles() {
        vault.put("profiles", JSONArray().apply { profiles.forEach { put(it.json()) } }.toString())
        catalogStore.setProfiles(profiles)
    }

    private fun activate(profile: Source, preloaded: List<Media>? = null, preloadedAt: Long = 0L) {
        if (source == profile && preloaded == null) {
            go(Page.HOME)
            return
        }
        clearCatalogSession()
        unlockedProfiles.clear(); guideCache.clear()
        source = profile; prefs.edit().putString("active", profile.id).apply()
        if (preloaded != null) {
            installCatalog(Kind.LIVE, prepareCatalog(profile, Kind.LIVE,
                StoredCatalog(preloadedAt, preloaded)))
            diskChecked.add(Kind.LIVE)
        }
        readSaved(); go(Page.HOME)
    }

    private fun removeProfile(profile: Source) {
        AlertDialog.Builder(this).setTitle("Hesabı sil?")
            .setMessage(profile.name)
            .setNegativeButton("İptal", null)
            .setPositiveButton("Sil") { _, _ ->
                val old = profiles.toList()
                profiles.removeAll { it.id == profile.id }
                try { saveProfiles() }
                catch (_: Exception) {
                    profiles.clear(); profiles.addAll(old); toast("Hesap silinemedi."); return@setPositiveButton
                }
                vault.remove("favorites:${profile.id}"); vault.remove("recent:${profile.id}")
                vault.remove("pin:${profile.id}")
                vault.remove("continue:${profile.id}")
                vault.remove("watched:${profile.id}")
                settings.setLockedCategories(profile.id, emptySet())
                unlockedProfiles.remove(profile.id)
                guideCache.clear()
                movieInfoCache.clear()
                detailsRevision++
                if (source?.id == profile.id) {
                    clearCatalogSession()
                    source = profiles.firstOrNull()
                    readSaved()
                    prefs.edit().putString("active", source?.id).apply()
                }
                go(Page.PROFILES)
            }.show()
    }

    private fun readSaved() {
        savedFavorites.clear(); recent.clear(); watchEntries.clear(); watchedEpisodes.clear()
        val s = source ?: return
        fun read(name: String, target: MutableMap<String, Media>) {
            runCatching {
                val array = JSONArray(vault.get("$name:${s.id}") ?: "[]")
                for (i in 0 until array.length()) Media.from(array.getJSONObject(i)).let { target[it.id] = it }
            }
        }
        read("favorites", savedFavorites); read("recent", recent)
        runCatching {
            val array = JSONArray(vault.get("watched:${s.id}") ?: "[]")
            for (i in 0 until array.length()) {
                val id = array.optString(i)
                if (id.startsWith("${s.id}:")) watchedEpisodes.add(id)
            }
        }
        val saved = runCatching { vault.get("continue:${s.id}") }.getOrNull()
        if (saved != null) {
            runCatching {
                val array = JSONArray(saved)
                val entries = (0 until array.length()).mapNotNull { i ->
                    runCatching { WatchEntry.from(array.getJSONObject(i)) }.getOrNull()
                }.filter { it.resumable() }.sortedByDescending { it.updated }.take(80)
                entries.forEach { watchEntries[it.media.id] = it }
            }
        } else {
            // Preserve resumable positions from previous NeoIPTV versions.
            recent.values.forEachIndexed { i, media ->
                val entry = WatchEntry(media, prefs.getLong("position:${media.id}", 0L),
                    0L, System.currentTimeMillis() - i)
                if (entry.resumable()) watchEntries[media.id] = entry
            }
            saveWatchEntries()
        }
    }

    private fun saveWatchEntries() {
        val profile = source ?: return
        runCatching {
            vault.put("continue:${profile.id}", JSONArray().apply {
                watchEntries.values.forEach { put(it.json()) }
            }.toString())
        }
    }

    private fun resumePosition(media: Media): Long {
        if (media.kind !in listOf(Kind.MOVIE, Kind.EPISODE)) return 0L
        return watchEntries[media.id]?.takeIf { it.resumable() }?.position
            ?: prefs.getLong("position:${media.id}", 0L).takeIf { it >= 30_000L } ?: 0L
    }

    private fun cardProgress(entry: WatchEntry?, position: Long): View = col().apply {
        background = shape(PANEL2, 12)
        setPadding(dp(12), dp(10), dp(12), dp(10))
        val title = if (entry != null) entry.label() else "Son izleme: ${playbackTime(position)}"
        add(this, txt(title, 14, WHITE, true), bottom = 4)
        entry?.percent()?.let { percent -> add(this, watchBar().apply { progress = percent }, -1, dp(6), 4) }
        entry?.remainingLabel()?.let { add(this, txt(it, 12, LAVENDER)) }
    }

    private fun resumeEntry(media: Media) {
        if (!canView(media)) { toast("Bu kategori kilitli."); return }
        val entry = watchEntries[media.id]
        if (entry == null || !entry.resumable() || media.url.isBlank()) {
            openMedia(media); return
        }
        startPlayer(media, entry.position)
    }

    private fun removeWatchEntry(media: Media) {
        watchEntries.remove(media.id)
        prefs.edit().remove("position:${media.id}").apply()
        saveWatchEntries()
        if (playing == null) render()
    }

    private fun saveItems(name: String, items: Collection<Media>) {
        val s = source ?: return
        runCatching {
            vault.put("$name:${s.id}", JSONArray().apply { items.forEach { put(it.json()) } }.toString())
        }.onFailure { toast("Cihazda kayıt yapılamadı.") }
    }

    private fun toggleFavorite(media: Media) {
        if (savedFavorites.remove(media.id) == null) { savedFavorites[media.id] = media; toast("Favorilere eklendi") }
        else toast("Favorilerden çıkarıldı")
        saveItems("favorites", savedFavorites.values)
        val current = playing
        if (current == null) render()
        else if (current.kind == Kind.LIVE) {
            playerFavorite?.text = if (savedFavorites.containsKey(current.id)) "★" else "☆"
            if (zapScope == LiveScope.FAVORITES) {
                clearChannelNumber()
                zapChannels = liveScopeItems(LiveScope.FAVORITES, allLiveChannels(current), current.category)
                refreshPlayerInfo()
            }
        }
    }

    private fun setEpisodeWatched(media: Media, watched: Boolean) {
        val profile = source ?: return
        if (media.kind != Kind.EPISODE || !media.id.startsWith("${profile.id}:")) return
        val changed = if (watched) {
            val added = watchedEpisodes.add(media.id)
            while (watchedEpisodes.size > 5000) watchedEpisodes.remove(watchedEpisodes.first())
            added
        } else watchedEpisodes.remove(media.id)
        if (watched) {
            prefs.edit().remove("position:${media.id}").apply()
            if (watchEntries.remove(media.id) != null) saveWatchEntries()
        }
        if (changed) runCatching {
            vault.put("watched:${profile.id}", JSONArray().apply {
                watchedEpisodes.forEach { put(it) }
            }.toString())
        }.onFailure { toast("İzleme durumu kaydedilemedi.") }
        if (playing == null) render()
    }

    private fun mediaOptions(media: Media) {
        val options = mutableListOf(if (media.kind == Kind.SERIES) "Bölümleri aç" else "Oynat",
            if (savedFavorites.containsKey(media.id)) "Favoriden çıkar" else "Favorilere ekle")
        if (media.kind == Kind.LIVE) options.add("Yayın rehberi")
        if (media.kind != Kind.LIVE) options.add("İçerik bilgisi")
        if (watchEntries.containsKey(media.id)) options.add("Devam listesinden kaldır")
        if (media.kind == Kind.EPISODE) options.add(if (media.id in watchedEpisodes) "İzlendi işaretini kaldır" else "İzlendi olarak işaretle")
        AlertDialog.Builder(this).setTitle(media.title).setItems(options.toTypedArray()) { _, index ->
            when (options[index]) {
                "Oynat", "Bölümleri aç" -> openMedia(media)
                "Favoriden çıkar", "Favorilere ekle" -> toggleFavorite(media)
                "Yayın rehberi" -> showEpg(media)
                "İçerik bilgisi" -> cinemaDetails(media)
                "Devam listesinden kaldır" -> removeWatchEntry(media)
                "İzlendi olarak işaretle" -> setEpisodeWatched(media, true)
                "İzlendi işaretini kaldır" -> setEpisodeWatched(media, false)
            }
        }.show()
    }

    private fun openMedia(media: Media) {
        if (!canView(media)) { toast("Bu kategori kilitli."); return }
        if (media.kind == Kind.SERIES) {
            if (source == null) return
            rememberBrowse()
            if (series == null) seriesOrigin = page
            launchLastChannel = false
            page = Page.SERIES; series = media; episodes = episodeCache[media.id].orEmpty()
            notice = ""; restoreBrowse()
            fetchEpisodes(media)
        } else if (media.url.isNotBlank()) {
            if (media.kind != Kind.LIVE) {
                val pos = resumePosition(media)
                if (pos > 0L) {
                    AlertDialog.Builder(this).setTitle(media.title)
                        .setItems(arrayOf("Kaldığın yerden devam et (${playbackTime(pos)})", "Baştan izle")) { _, i -> startPlayer(media, if (i == 0) pos else 0) }.show()
                    return
                }
            }
            startPlayer(media, 0)
        } else toast("Bu içerik için oynatma adresi bulunamadı.")
    }

    private fun epgTime(program: EpgProgram): String {
        val formatter = java.text.SimpleDateFormat("dd MMM HH:mm", java.util.Locale("tr", "TR"))
        val start = program.startMs?.let { formatter.format(java.util.Date(it)) } ?: program.startText
        val end = program.endMs?.let { formatter.format(java.util.Date(it)) } ?: program.endText
        return listOf(start, end).filter { it.isNotBlank() }.joinToString(" – ").ifBlank { "Saat bilgisi yok" }
    }

    private fun showEpg(media: Media) {
        if (!canView(media)) { toast("Bu kategori kilitli."); return }
        val profile = source ?: return
        if (!profile.xtream || media.streamId.isBlank()) {
            toast("Bu kaynaktan EPG bilgisi alınamıyor.")
            return
        }
        epgJob?.cancel()
        epgDialog?.dismiss()
        handler.removeCallbacks(hideControlsTask)
        val dialog = Dialog(this)
        val card = col()
        card.background = shape(0xFF12192B.toInt(), 20)
        card.setPadding(dp(18), dp(14), dp(18), dp(16))
        val header = row()
        val titles = col()
        add(titles, txt("Yayın rehberi", 12, LAVENDER, true), bottom = 4)
        add(titles, txt(media.title, if (isTv) 23 else 21, WHITE, true).apply {
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
        })
        header.addView(titles, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(button("×") { dialog.dismiss() })
        add(card, header, bottom = 12)
        val list = col()
        val scroll = ScrollView(this)
        scroll.isFillViewport = true
        scroll.addView(list)
        card.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        add(list, txt("Programlar yükleniyor…", 15, MUTED), bottom = 8)
        dialog.setContentView(card)
        epgDialog = dialog
        dialog.setOnDismissListener {
            if (epgDialog === dialog) {
                epgDialog = null
                epgJob?.cancel()
                epgJob = null
                if (playing != null && !inPictureMode()) showControls(false)
            }
        }
        dialog.show()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        val metrics = resources.displayMetrics
        dialog.window?.setLayout(minOf(dp(if (isTv) 760 else 560), (metrics.widthPixels * 0.92f).toInt()),
            (metrics.heightPixels * 0.87f).toInt())
        epgJob = lifecycleScope.launch {
            try {
                val programs = withContext(Dispatchers.IO) { api.epg(profile, media) }
                if (!dialog.isShowing) return@launch
                list.removeAllViews()
                if (programs.isEmpty()) {
                    add(list, txt("Sağlayıcı bu kanal için program bilgisi sunmuyor.", 15, MUTED))
                    return@launch
                }
                val now = System.currentTimeMillis()
                val currentIndex = programs.indexOfFirst { it.isNow(now) }
                val nextIndex = if (currentIndex >= 0) {
                    (currentIndex + 1).takeIf { it < programs.size } ?: -1
                } else programs.indexOfFirst { program -> (program.startMs ?: Long.MIN_VALUE) > now }
                if (currentIndex < 0 && nextIndex < 0) {
                    add(list, txt("Program saatleri sağlayıcıdan alınmıştır.", 12, MUTED), bottom = 8)
                }
                programs.forEachIndexed { index, program ->
                    val active = index == currentIndex
                    val item = col()
                    item.background = if (active) shape(0xFF302A57.toInt(), 14, LAVENDER) else shape(PANEL, 14)
                    item.setPadding(dp(13), dp(11), dp(13), dp(11))
                    val tag = when (index) {
                        currentIndex -> "● ŞİMDİ"
                        nextIndex -> "SONRA"
                        else -> ""
                    }
                    if (tag.isNotBlank()) add(item, txt(tag, 11, if (active) GREEN else LAVENDER, true), bottom = 4)
                    add(item, txt(epgTime(program), 12, MUTED), bottom = 4)
                    add(item, txt(program.title, 17, WHITE, true), bottom = 4)
                    val progress = program.progress(now)
                    if (active && progress != null) {
                        val progressBar = ProgressBar(this@MainActivity, null, android.R.attr.progressBarStyleHorizontal)
                        progressBar.max = 100
                        progressBar.progress = progress
                        progressBar.progressTintList = android.content.res.ColorStateList.valueOf(LAVENDER)
                        add(item, progressBar, -1, dp(8), 7)
                        val remaining = program.endMs?.let { ((it - now).coerceAtLeast(0L) + 59999L) / 60000L }
                        if (remaining != null) add(item, txt("Yaklaşık ${remaining} dk kaldı", 12, MUTED), bottom = 4)
                    }
                    if (program.description.isNotBlank()) {
                        val description = txt(program.description.take(1500), 13, MUTED)
                        description.maxLines = 5
                        description.ellipsize = android.text.TextUtils.TruncateAt.END
                        if (program.description.length > 100) {
                            description.isClickable = true
                            description.isFocusable = true
                            description.setOnClickListener {
                                description.maxLines = if (description.maxLines == 5) Int.MAX_VALUE else 5
                            }
                        }
                        add(item, description)
                    }
                    add(list, item, bottom = 8)
                }
                if (currentIndex > 0) list.getChildAt(currentIndex)?.let { current ->
                    scroll.post { scroll.smoothScrollTo(0, current.top) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (dialog.isShowing) {
                    list.removeAllViews()
                    add(list, txt("Yayın rehberi yüklenemedi.", 15, MUTED), bottom = 10)
                    add(list, button("Tekrar dene", true) { dialog.dismiss(); showEpg(media) })
                }
            }
        }
    }

    private fun pipSupported(): Boolean =
        !isTv && Build.VERSION.SDK_INT >= 26 &&
            packageManager.hasSystemFeature("android.software.picture_in_picture")

    private fun inPictureMode(): Boolean =
        Build.VERSION.SDK_INT >= 26 && isInPictureInPictureMode

    private fun enterSmallWindow() {
        if (!pipSupported() || Build.VERSION.SDK_INT < 26 || playing == null) {
            toast("Bu cihaz küçük pencere özelliğini desteklemiyor.")
            return
        }
        cancelAutoNext()
        clearChannelNumber()
        closeChannelPanel(false)
        hideControls()
        inPipTransition = true
        try {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9)).build()
            if (!enterPictureInPictureMode(params)) {
                inPipTransition = false
                showControls()
                toast("Küçük pencereye geçilemedi. Android ayarlarını kontrol et.")
            }
        } catch (_: Exception) {
            inPipTransition = false
            showControls()
            toast("Küçük pencereye izin verilmiyor.")
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        inPipTransition = false
        if (isInPictureInPictureMode) {
            cancelAutoNext()
            closeChannelPanel(false)
            hideControls()
            tapSurface?.isClickable = false
            handler.removeCallbacks(progressTask)
            handler.post(progressTask)
        } else if (playing != null) {
            tapSurface?.isClickable = true
            if (newConfig.orientation != playerLayoutOrientation) {
                playing?.let {
                    playerVideo?.player = null
                    showPlayerUi(it)
                }
            } else {
                showControls()
                handler.removeCallbacks(progressTask)
                handler.post(progressTask)
            }
        }
    }

    private fun openMultiScreen() {
        val current = playing ?: return
        if (current.kind != Kind.LIVE) return
        val channels = allLiveChannels(current)
        if (channels.size < 2) {
            toast("Çoklu ekran için en az iki kanal gerekir.")
            return
        }
        handler.removeCallbacks(hideControlsTask)
        AlertDialog.Builder(this)
            .setTitle("Çoklu ekran")
            .setMessage("İki canlı yayınla başlayacaksın. Hesabının eşzamanlı bağlantı izni olmalı. Dilersen dört ekrana geçebilirsin.")
            .setNegativeButton("İptal") { _, _ -> showControls(false) }
            .setPositiveButton("Başlat") { _, _ ->
                val p = player ?: return@setPositiveButton
                resumeAfterMulti = p.playWhenReady
                retryTask?.let(handler::removeCallbacks)
                retryTask = null
                p.stop()
                MultiScreenSession.put(current, channels)
                try {
                    startActivity(Intent(this, MultiScreenActivity::class.java))
                } catch (_: Exception) {
                    MultiScreenSession.clear()
                    resumeAfterMulti = false
                    p.seekToDefaultPosition()
                    p.prepare()
                    p.play()
                    toast("Çoklu ekran açılamadı.")
                }
            }.show()
    }

    private fun immersive(enabled: Boolean) {
        window.decorView.systemUiVisibility = if (enabled || isTv)
            View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        else 0
        if (enabled) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    // All scopes are built from the active provider catalog, not old URLs in history.
    // The current stream can remain visible while the catalog is being loaded.
    private fun allLiveChannels(media: Media): List<Media> =
        visibleMedia((cache[Kind.LIVE].orEmpty() + media)
            .filter { it.kind == Kind.LIVE && it.url.isNotBlank() }
            .distinctBy { it.id })

    private fun liveScopeItems(scope: LiveScope, available: List<Media>, group: String): List<Media> =
        when (scope) {
            LiveScope.ALL -> available
            LiveScope.CATEGORY -> available.filter { it.category == group }
            LiveScope.FAVORITES -> {
                val byId = available.associateBy { it.id }
                savedFavorites.keys.mapNotNull { byId[it] }
            }
            LiveScope.RECENT -> {
                val byId = available.associateBy { it.id }
                // LinkedHashMap preserves newest-first history. Movies and stale
                // saved streams cannot enter the live channel queue.
                recent.keys.mapNotNull { byId[it] }
            }
        }

    private fun initialZapList(media: Media): List<Media> {
        val all = allLiveChannels(media)
        val requested = when (page) {
            Page.FAVORITES -> LiveScope.FAVORITES
            Page.RECENT -> LiveScope.RECENT
            Page.LIVE -> if (category == "Tümü") LiveScope.ALL else LiveScope.CATEGORY
            else -> LiveScope.CATEGORY
        }
        val items = liveScopeItems(requested, all, media.category)
        zapScope = if (items.none { it.id == media.id } ||
            (requested == LiveScope.CATEGORY && items.size < 2)) LiveScope.ALL else requested
        return if (zapScope == requested) items else all
    }

    private fun latestZapChannel(media: Media): Media? {
        // If a catalog is loaded, use only its current URLs (except the stream
        // already playing). Fall back to the session queue during initial loading.
        val latest = liveIndex[media.id] ?: if (media.id == playing?.id ||
            !cache.containsKey(Kind.LIVE)) media else return null
        return latest.takeIf { it.kind == Kind.LIVE && it.url.isNotBlank() && canView(it) }
    }

    private fun zap(step: Int) {
        val current = playing ?: return
        if (current.kind != Kind.LIVE) return
        if (zapChannels.size < 2) {
            zapChannels = liveScopeItems(zapScope, allLiveChannels(current), current.category)
        }
        val queue = zapChannels
        if (queue.isNotEmpty()) {
            val index = (zapNumbers[current.id] ?: if (step > 0) 0 else queue.size + 1) - 1
            // Keep the chosen queue stable, including recent-channel order, until
            // another scope is selected. Skip unavailable or newly locked entries.
            for (offset in 1..queue.size) {
                val candidateIndex = ((index.toLong() + step.toLong() * offset) % queue.size + queue.size)
                    .toInt() % queue.size
                val candidate = latestZapChannel(queue[candidateIndex]) ?: continue
                if (candidate.id != current.id) {
                    switchLive(candidate)
                    return
                }
            }
        }
        toast("Bu listede değiştirilecek başka kanal yok.")
        scheduleHide()
    }

    private fun rememberMedia(media: Media) {
        val existing = recent.values.filter { it.id != media.id }.take(29)
        recent.clear(); recent[media.id] = media; existing.forEach { recent[it.id] = it }
        recentDirty = true
        handler.removeCallbacks(saveRecentTask)
        // Avoid serializing/encrypting the whole history on every remote press.
        handler.postDelayed(saveRecentTask, 900L)
    }

    private fun flushRecent() {
        handler.removeCallbacks(saveRecentTask)
        if (!recentDirty) return
        recentDirty = false
        saveItems("recent", recent.values)
    }

    private fun switchToLastChannel() {
        val current = playing ?: return
        if (current.kind != Kind.LIVE) return
        val last = recent.values.asSequence()
            .filter { it.kind == Kind.LIVE && it.id != current.id }
            .mapNotNull { saved ->
                liveIndex[saved.id] ?: zapChannels.firstOrNull { it.id == saved.id }
            }.mapNotNull(::latestZapChannel).firstOrNull()
        if (last == null) { toast("Henüz başka bir canlı kanal izlenmedi."); return }
        if (!zapNumbers.containsKey(last.id)) {
            // The explicit "Son kanal" shortcut may leave the current scope.
            val all = allLiveChannels(last)
            val sameGroup = all.filter { it.category == last.category }
            zapScope = if (sameGroup.size > 1) LiveScope.CATEGORY else LiveScope.ALL
            zapChannels = if (zapScope == LiveScope.CATEGORY) sameGroup else all
        }
        switchLive(last)
    }

    private fun clearChannelNumber() {
        handler.removeCallbacks(commitNumberTask)
        numberEntry = ""
        numberOverlay?.visibility = View.GONE
    }

    private fun enterChannelDigit(digit: Int) {
        if (playing?.kind != Kind.LIVE || inPictureMode() || inPipTransition || channelPanel != null) return
        // Accept a complete number even when it is invalid; never silently tune a truncated suffix.
        if (numberEntry.length >= 8) {
            clearChannelNumber()
            toast("Geçersiz kanal numarası.")
            scheduleHide()
            return
        }
        numberEntry += digit.toString()
        val number = numberEntry.toIntOrNull() ?: 0
        val candidate = zapChannels.getOrNull(number - 1)?.let(::latestZapChannel)
        numberOverlay?.let {
            it.text = "Kanal $numberEntry" + if (candidate != null) "\n${candidate.title}" else ""
            it.visibility = View.VISIBLE
        }
        handler.removeCallbacks(commitNumberTask)
        handler.removeCallbacks(hideControlsTask)
        handler.postDelayed(commitNumberTask, 1400L)
    }

    private fun commitChannelNumber() {
        val number = numberEntry.toIntOrNull()
        clearChannelNumber()
        if (number == null || playing?.kind != Kind.LIVE || channelPanel != null ||
            !foreground || inPictureMode() || inPipTransition) return
        val candidate = zapChannels.getOrNull(number - 1)?.let(::latestZapChannel)
        if (candidate != null) {
            if (candidate.id == playing?.id) showZapInfo() else switchLive(candidate)
        } else {
            toast("Bu listede $number numaralı kanal yok.")
            scheduleHide()
        }
    }

    private fun updatePlaybackLabels(media: Media) {
        playerTitle?.text = media.title
        playerLogo?.let {
            it.visibility = if (media.image.isBlank()) View.GONE else View.VISIBLE
            loadImage(it, media.image)
        }
        playerCategory?.text = media.episode?.let {
            listOf(it.seriesTitle, it.label()).filter { part -> part.isNotBlank() }.joinToString(" • ")
        }?.ifBlank { media.category } ?: media.category
        playerFavorite?.text = if (savedFavorites.containsKey(media.id)) "★" else "☆"
        playerStatus?.text = "Bağlanıyor…"
        playerQuality?.text = "—"
        playerStatus?.background = shape(0xD82B354B.toInt(), 7)
    }

    private fun episodeParent(media: Media): Media? {
        val profile = source ?: return null
        val link = media.episode ?: return null
        if (media.kind != Kind.EPISODE || !profile.xtream || link.seriesStreamId.isBlank() ||
            !media.id.startsWith("${profile.id}:EPISODE:")) return null
        return Media("${profile.id}:SERIES:${link.seriesStreamId}", link.seriesTitle,
            Kind.SERIES, image = media.image, streamId = link.seriesStreamId)
    }

    private fun enrichedEpisode(media: Media): Media {
        if (media.kind != Kind.EPISODE || media.episode != null) return media
        return episodeCache.values.asSequence().flatMap { it.asSequence() }
            .firstOrNull { it.id == media.id } ?: media
    }

    private fun nextEpisode(current: Media): Media? {
        val parent = episodeParent(current) ?: return null
        val link = current.episode ?: return null
        val season = link.season ?: return null
        val number = link.number ?: return null
        val entries = episodeCache[parent.id] ?: return null
        // Ambiguous duplicate numbering or unnumbered items must not be guessed.
        // Use the next explicitly numbered item from the same provider series only.
        if (entries.none { it.id == current.id && it.episode?.season == season &&
                it.episode?.number == number }) return null
        val candidates = entries.filter { it.episode?.seriesStreamId == link.seriesStreamId }
        if (candidates.any { it.episode?.season == null || it.episode?.number == null }) return null
        val groups = candidates.groupBy { it.episode?.season to it.episode?.number }
        if (groups.values.any { it.size > 1 }) return null
        return candidates.firstOrNull {
            val next = it.episode
            val nextSeason = next?.season
            val nextNumber = next?.number
            nextSeason != null && nextNumber != null &&
                (nextSeason > season || (nextSeason == season && nextNumber > number))
        }?.takeIf { it.url.isNotBlank() && canView(it) }
    }

    // Allow automatic playback only while the ended episode is still the active,
    // visible and focused player. No automatic playback from PiP or the background.
    private fun canAutoAdvance(exo: ExoPlayer, current: Media): Boolean =
        settings.autoNextEpisode && foreground && activityResumed && hasWindowFocus() &&
            !isFinishing && !isDestroyed && !inPictureMode() && !inPipTransition &&
            !controlsHidden && !seekDragging && autoNextPanel != null && channelPanel == null &&
            player === exo && playing?.id == current.id &&
            exo.currentMediaItem?.mediaId == current.id &&
            current.kind == Kind.EPISODE && positionPlayable &&
            exo.playbackState == Player.STATE_ENDED && exo.playerError == null &&
            (exo.duration <= 0L || exo.currentPosition >= exo.duration - 2000L) &&
            exo.playWhenReady

    private fun cancelAutoNext(restoreFocus: Boolean = true) {
        handler.removeCallbacks(autoNextTick)
        autoNextPending = null
        val panel = autoNextPanel ?: return
        if (panel.visibility == View.VISIBLE) {
            if (restoreFocus && isTv && panel.hasFocus() && !controlsHidden) primaryControl?.requestFocus()
            panel.visibility = View.GONE
        }
    }

    private fun beginAutoNext(exo: ExoPlayer, current: Media) {
        if (autoNextPending != null || autoNextOfferedEpisode == current.id || !canAutoAdvance(exo, current)) return
        val target = nextEpisode(current) ?: return
        val panel = autoNextPanel ?: return
        autoNextOfferedEpisode = current.id
        autoNextPending = AutoNextPending(current.id, target.id,
            SystemClock.elapsedRealtime() + settings.autoNextSeconds * 1000L)
        panel.visibility = View.VISIBLE
        handler.removeCallbacks(hideControlsTask)
        if (isTv) autoNextCancelButton?.requestFocus()
        handler.removeCallbacks(autoNextTick)
        autoNextTick.run()
    }

    private fun refreshNextEpisode() {
        val button = playerNextEpisode ?: return
        val current = playing
        val next = current?.let { nextEpisode(it) }
        if (autoNextPending?.let { it.episodeId != current?.id || it.targetId != next?.id } == true) {
            cancelAutoNext()
        }
        // Do not leave remote focus on a disappearing control.
        if (next == null && button.hasFocus()) primaryControl?.requestFocus()
        button.visibility = if (next != null) View.VISIBLE else View.GONE
        button.isEnabled = next != null
        button.contentDescription = next?.let {
            "Sonraki bölüm: ${it.episode?.label().orEmpty()} ${it.title}"
        } ?: "Sonraki bölüm"
    }

    private fun advanceEpisode(expectedId: String? = null) {
        val current = playing ?: return
        val exo = player ?: return
        val target = nextEpisode(current) ?: return
        if (expectedId != null && target.id != expectedId) return
        cancelAutoNext()
        savePosition()
        prepareMedia(exo, target, resumePosition(target))
        showControls()
    }

    private fun prepareMedia(exo: ExoPlayer, media: Media, position: Long) {
        cancelAutoNext()
        autoNextOfferedEpisode = null
        retryTask?.let(handler::removeCallbacks)
        retryTask = null
        retryCount = 0
        bufferingSince = 0L; stableSince = 0L
        positionPlayable = false
        lastPositionSave = SystemClock.elapsedRealtime()
        playing = media
        updatePlaybackLabels(media)
        updateGuide(media)
        rememberMedia(media)
        val item = MediaItem.Builder().setMediaId(media.id).setUri(media.url).apply {
            if (media.hls || media.url.toHttpUrlOrNull()?.encodedPath?.endsWith(".m3u8", true) == true)
                setMimeType(MimeTypes.APPLICATION_M3U8)
        }.build()
        exo.setMediaItem(item)
        if (position > 0 && media.kind != Kind.LIVE) exo.seekTo(position)
        exo.prepare(); exo.play()
        refreshNextEpisode()
        episodeParent(media)?.let { parent ->
            if (!episodeCache.containsKey(parent.id)) fetchEpisodes(parent, display = false)
        }
    }

    private fun switchLive(media: Media) {
        if (media.kind != Kind.LIVE || media.url.isBlank() || !canView(media)) return
        val exo = player ?: return
        if (playing?.id == media.id) return
        clearChannelNumber()
        // Keep one player/one selected stream; ExoPlayer replaces its media item.
        prepareMedia(exo, media, 0)
        showZapInfo()
    }

    private fun startPlayer(requestedMedia: Media, position: Long) {
        val media = enrichedEpisode(requestedMedia)
        homeHeroTask?.let(handler::removeCallbacks); homeHeroTask = null
        homeOrderJob?.cancel(); homeOrderJob = null
        if (!canView(media)) { toast("Bu kategori kilitli."); return }
        rememberBrowse()
        catalogSearchJob?.cancel()
        releasePlayer()
        controlsHidden = false
        pictureMode = settings.pictureMode
        zapChannels = if (media.kind == Kind.LIVE) initialZapList(media) else emptyList()
        playing = media
        val buffer = settings.buffer
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(buffer.minMs, buffer.maxMs, buffer.startMs, buffer.rebufferMs)
            .build()
        val exo = ExoPlayer.Builder(this).setLoadControl(loadControl).build()
        player = exo
        if (!isTv) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        showPlayerUi(media)
        exo.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                val current = playing ?: return
                if (player !== exo || exo.currentMediaItem?.mediaId != current.id) return
                if (state != Player.STATE_ENDED) cancelAutoNext()
                if (state == Player.STATE_READY) {
                    positionPlayable = true
                    retryTask?.let(handler::removeCallbacks); retryTask = null
                }
                if (state == Player.STATE_IDLE && exo.playerError != null) return
                playerStatus?.text = when (state) {
                    Player.STATE_BUFFERING -> if (retryCount > 0)
                        "Yeniden bağlanıyor • $retryCount/3" else "Bağlanıyor…"
                    Player.STATE_READY -> if (current.kind == Kind.LIVE) "CANLI" else "Oynatılıyor"
                    Player.STATE_ENDED -> "Yayın sona erdi"
                    else -> "Hazır"
                }
                playerStatus?.background = shape(
                    if (state == Player.STATE_READY && current.kind == Kind.LIVE)
                        0xFFC43251.toInt() else 0xD82B354B.toInt(), 7)
                refreshPlayerInfo()
                if (state == Player.STATE_ENDED) {
                    showControls()
                    if (current.kind == Kind.LIVE) scheduleRetry(exo, current, "Yayın sona erdi")
                    else {
                        savePosition()
                        if (current.kind == Kind.EPISODE && positionPlayable) {
                            setEpisodeWatched(current, true)
                            playerStatus?.text = "Bölüm tamamlandı"
                        }
                        refreshNextEpisode()
                        beginAutoNext(exo, current)
                    }
                } else scheduleHide()
            }
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (!playWhenReady) cancelAutoNext()
                refreshPlayerInfo()
                scheduleHide()
            }
            override fun onPlayerError(error: PlaybackException) {
                val current = playing ?: return
                if (player !== exo || exo.currentMediaItem?.mediaId != current.id) return
                cancelAutoNext()
                showControls()
                val http = generateSequence(error.cause) { it.cause }.take(10)
                    .filterIsInstance<androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException>()
                    .firstOrNull()?.responseCode
                when {
                    http == 401 || http == 403 -> playerStatus?.text = "Yayın erişimi reddedildi ($http)."
                    http == 404 || http == 410 -> playerStatus?.text = "Yayın bulunamadı ($http)."
                    http == 429 -> playerStatus?.text = "Sağlayıcı istek sınırı. Daha sonra yenile."
                    error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW && current.kind == Kind.LIVE ->
                        scheduleRetry(exo, current, "Canlı yayın konumu yenileniyor")
                    http != null && http in 500..599 -> scheduleRetry(exo, current, "Sağlayıcı yanıt vermiyor")
                    error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                        error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
                        error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED ->
                        scheduleRetry(exo, current, "Bağlantı kesildi")
                    else -> playerStatus?.text = "Yayın açılamadı (${error.errorCode}). Yenile ile tekrar dene."
                }
            }
        })
        prepareMedia(exo, media, position)
    }

    private fun playerGradient(top: Boolean): GradientDrawable =
        GradientDrawable(
            if (top) GradientDrawable.Orientation.TOP_BOTTOM
            else GradientDrawable.Orientation.BOTTOM_TOP,
            intArrayOf(0xF0121727.toInt(), 0xC0121727.toInt(), Color.TRANSPARENT)
        )

    private fun playerButton(label: String, description: String, primary: Boolean = false,
                             action: () -> Unit): TextView {
        val v = txt(label, if (isTv) 17 else 14, WHITE, true)
        v.gravity = Gravity.CENTER
        v.minHeight = dp(if (isTv) 52 else 44)
        v.minWidth = dp(44)
        v.setPadding(dp(10), dp(6), dp(10), dp(6))
        v.background = selector(if (primary) PURPLE else 0xBE222B40.toInt(), 14)
        v.contentDescription = description
        v.isFocusable = true
        v.isClickable = true
        v.setOnClickListener {
            cancelAutoNext()
            clearChannelNumber()
            showControls(false)
            action()
        }
        v.setOnFocusChangeListener { _, focused ->
            if (focused && !controlsHidden && channelPanel == null) scheduleHide()
        }
        return v
    }

    private fun scheduleHide() {
        if (autoNextPending != null) { handler.removeCallbacks(hideControlsTask); return }
        if (controlsHidden || numberEntry.isNotEmpty() || inPictureMode() || inPipTransition || epgDialog?.isShowing == true) return
        handler.removeCallbacks(hideControlsTask)
        if (settings.controlSeconds == 0) return
        val p = player ?: return
        if (channelPanel == null && p.playerError == null &&
            p.playbackState == Player.STATE_READY && p.playWhenReady) {
            handler.postDelayed(hideControlsTask, settings.controlSeconds * 1000L)
        }
    }

    private fun showControls(focus: Boolean = true) {
        if (playing == null || channelPanel != null || inPictureMode() || inPipTransition) return
        controlsHidden = false
        if (isTv) tapSurface?.isFocusable = false
        (overlayTop as? ViewGroup)?.descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
        overlayTop?.visibility = View.VISIBLE
        overlayBottom?.visibility = View.VISIBLE
        refreshPlayerInfo()
        if (isTv && focus) primaryControl?.requestFocus()
        scheduleHide()
    }

    private fun hideControls() {
        cancelAutoNext(restoreFocus = false)
        handler.removeCallbacks(hideControlsTask)
        if (channelPanel != null) return
        controlsHidden = true
        tapSurface?.isFocusable = true
        overlayTop?.visibility = View.GONE
        overlayBottom?.visibility = View.GONE
        if (isTv) tapSurface?.requestFocus()
    }

    private fun showZapInfo() {
        if (!controlsHidden) {
            showControls(false)
            return
        }
        if (inPictureMode() || inPipTransition || channelPanel != null) return
        // Keep DPAD focus on the video while only the information strip is visible.
        (overlayTop as? ViewGroup)?.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
        overlayTop?.visibility = View.VISIBLE
        overlayBottom?.visibility = View.GONE
        refreshPlayerInfo()
        handler.removeCallbacks(hideControlsTask)
        handler.postDelayed(hideControlsTask, 3500L)
    }

    private fun playbackTime(ms: Long): String {
        val seconds = ms.coerceAtLeast(0L) / 1000L
        val hours = seconds / 3600
        val minutes = (seconds / 60) % 60
        val remainder = seconds % 60
        return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, remainder)
        else "%02d:%02d".format(minutes, remainder)
    }

    private fun refreshPlayerInfo() {
        val p = player ?: return
        val media = playing ?: return
        val categoryLabel = if (media.kind == Kind.LIVE) {
            val number = zapNumbers[media.id] ?: 0
            val scopeName = when (zapScope) {
                LiveScope.FAVORITES -> "Favoriler"
                LiveScope.RECENT -> "Son kanallar"
                LiveScope.CATEGORY -> media.category
                LiveScope.ALL -> media.category
            }
            if (number > 0) "Kanal $number · $scopeName" else scopeName
        } else media.episode?.let {
            listOf(it.seriesTitle, it.label()).filter { part -> part.isNotBlank() }.joinToString(" • ")
        }?.ifBlank { media.category } ?: media.category
        playerCategory?.let { if (it.text.toString() != categoryLabel) it.text = categoryLabel }
        val sameMedia = p.currentMediaItem?.mediaId == media.id
        val height = if (sameMedia && p.playbackState == Player.STATE_READY && p.playerError == null) p.videoSize.height else 0
        val quality = if (height >= 2160) "4K" else if (height > 0) "${height}p" else "—"
        playerQuality?.let { if (it.text.toString() != quality) it.text = quality }
        if (media.kind == Kind.LIVE && overlayTop?.visibility == View.VISIBLE) applyGuideText()
        if (sameMedia && p.playbackState == Player.STATE_READY && p.playerError == null && retryTask == null) {
            val label = if (!p.playWhenReady) "Duraklatıldı" else if (media.kind == Kind.LIVE) "● CANLI" else "Oynatılıyor"
            playerStatus?.let { if (it.text.toString() != label) it.text = label }
        }
        if (media.kind == Kind.LIVE) return
        val active = p.playWhenReady && p.playbackState != Player.STATE_ENDED
        playerPlayPause?.text = if (active) "Ⅱ" else "▶"
        playerPlayPause?.contentDescription = if (active) "Duraklat" else "Oynat"
        val duration = p.duration
        val seekable = p.isCurrentMediaItemSeekable && duration > 0L
        playerSeek?.isEnabled = seekable
        if (!seekDragging && seekable) {
            playerSeek?.progress = ((p.currentPosition.coerceIn(0L, duration).toDouble() /
                duration.toDouble()) * 1000.0).toInt()
        }
        playerTime?.text = if (duration > 0L) {
            "${playbackTime(p.currentPosition)}  /  ${playbackTime(duration)}"
        } else playbackTime(p.currentPosition)
    }

    private fun togglePlayback() {
        cancelAutoNext()
        val p = player ?: return
        if (p.playbackState == Player.STATE_ENDED) {
            autoNextOfferedEpisode = null
            p.seekToDefaultPosition()
            p.play()
        } else if (p.playWhenReady) {
            retryTask?.let(handler::removeCallbacks); retryTask = null
            bufferingSince = 0L; stableSince = 0L
            p.pause()
        } else {
            if (p.playbackState == Player.STATE_ENDED) p.seekToDefaultPosition()
            if (p.playerError != null) p.prepare()
            p.play()
        }
        refreshPlayerInfo()
        scheduleHide()
    }

    private fun reloadPlayback() {
        cancelAutoNext()
        retryCount = 0
        bufferingSince = 0L; stableSince = 0L
        retryTask?.let(handler::removeCallbacks)
        retryTask = null
        player?.let { p ->
            val oldPosition = p.currentPosition.coerceAtLeast(0L)
            p.stop()
            if (playing?.kind == Kind.LIVE) p.seekToDefaultPosition()
            else p.seekTo(oldPosition)
            p.prepare()
            p.play()
        }
    }

    private fun changePictureMode() {
        pictureMode = (pictureMode + 1) % 3
        settings.pictureMode = pictureMode
        applyPictureMode()
        toast(when (pictureMode) {
            1 -> "Ekranı doldur • kırpabilir"
            2 -> "Uzat • oranı değiştirebilir"
            else -> "Orijinal görüntü oranı"
        })
    }

    private fun applyPictureMode() {
        playerVideo?.resizeMode = when (pictureMode) {
            1 -> androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            2 -> androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FILL
            else -> androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
        }
    }

    // Ayni oynatici hem dokunma hem kumanda ile kullanilir.
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (playing != null && player != null && channelPanel == null) {
            val key = event.keyCode
            val firstDown = event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0
            if (event.action == KeyEvent.ACTION_UP && consumedRevealKey == key) {
                consumedRevealKey = -1
                return true
            }

            if (playing?.kind == Kind.LIVE && !inPictureMode() && !inPipTransition) {
                if (isTv) {
                    val digit = when (key) {
                        in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> key - KeyEvent.KEYCODE_0
                        in KeyEvent.KEYCODE_NUMPAD_0..KeyEvent.KEYCODE_NUMPAD_9 -> key - KeyEvent.KEYCODE_NUMPAD_0
                        else -> -1
                    }
                    if (digit >= 0) {
                        if (firstDown) enterChannelDigit(digit)
                        return true
                    }
                    if (numberEntry.isNotEmpty() && key in listOf(KeyEvent.KEYCODE_DPAD_CENTER,
                            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_BACK)) {
                        if (firstDown) {
                            consumedRevealKey = key
                            if (key == KeyEvent.KEYCODE_BACK) { clearChannelNumber(); scheduleHide() }
                            else commitChannelNumber()
                        }
                        return true
                    }
                    if (key == KeyEvent.KEYCODE_LAST_CHANNEL) {
                        if (firstDown) { clearChannelNumber(); switchToLastChannel() }
                        return true
                    }
                }
                val delta = when (key) {
                    KeyEvent.KEYCODE_CHANNEL_UP -> 1
                    KeyEvent.KEYCODE_CHANNEL_DOWN -> -1
                    KeyEvent.KEYCODE_DPAD_UP -> if (isTv && controlsHidden) 1 else 0
                    KeyEvent.KEYCODE_DPAD_DOWN -> if (isTv && controlsHidden) -1 else 0
                    else -> 0
                }
                if (delta != 0) {
                    if (firstDown) {
                        consumedRevealKey = key
                        clearChannelNumber()
                        zap(delta)
                        // Tam ekranda art arda kanal degistirilebilir.
                        showZapInfo()
                    }
                    return true
                }
                if (isTv && key == KeyEvent.KEYCODE_MENU) {
                    if (firstDown) showChannelPicker()
                    return true
                }
            }
            if (key == KeyEvent.KEYCODE_MEDIA_NEXT && playing?.kind == Kind.EPISODE &&
                !inPictureMode() && !inPipTransition) {
                if (firstDown) {
                    cancelAutoNext()
                    advanceEpisode()
                }
                return true
            }
            if (key == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) {
                if (firstDown) togglePlayback()
                return true
            }
            if (isTv && controlsHidden && key in listOf(
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
                    KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
                    KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN)) {
                if (firstDown) {
                    consumedRevealKey = key
                    showControls()
                }
                return true
            }
            if (event.action == KeyEvent.ACTION_DOWN) scheduleHide()
        }
        return super.dispatchKeyEvent(event)
    }

    private fun showPlayerUi(media: Media) {
        cancelAutoNext(restoreFocus = false)
        autoNextPanel = null; autoNextText = null; autoNextCancelButton = null
        playerLayoutOrientation = resources.configuration.orientation
        clearChannelNumber()
        numberOverlay = null
        playerClock = null; playerGuideTime = null; playerGuideProgress = null
        handler.removeCallbacks(hideControlsTask)
        handler.removeCallbacks(progressTask)
        channelPanel = null
        seekDragging = false
        playerSeek = null
        playerTime = null
        playerPlayPause = null
        playerNextEpisode = null
        val container = FrameLayout(this)
        container.setBackgroundColor(Color.BLACK)
        playerFrame = container

        // Video her zaman ekranin tamaminda. Kontroller alan kaplamaz.
        val video = PlayerView(this)
        video.player = player
        video.useController = false
        video.setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
        video.setBackgroundColor(Color.BLACK)
        video.isFocusable = false
        playerVideo = video
        container.addView(video, FrameLayout.LayoutParams(-1, -1))
        applyPictureMode()

        // PlayerView kendi dokunma kontrolunu kapattigimizda da tiklama calissin.
        val surface = View(this)
        surface.isFocusable = true
        surface.isClickable = true
        surface.contentDescription = "Oynatıcı kontrollerini göster veya gizle"
        surface.setOnClickListener {
            if (autoNextPending != null) {
                cancelAutoNext()
                showControls(false)
            } else if (controlsHidden) showControls() else hideControls()
        }
        tapSurface = surface
        container.addView(surface, FrameLayout.LayoutParams(-1, -1))

        val margin = if (isTv) 28 else 14
        val top = col()
        top.background = playerGradient(true)
        top.setPadding(dp(margin), dp(if (isTv) 20 else 12), dp(margin), dp(34))
        val header = row()
        header.addView(playerButton("‹", "Oynatıcıdan çık") { closePlayer() })
        playerLogo = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            background = shape(PANEL, 10)
            visibility = if (media.image.isBlank()) View.GONE else View.VISIBLE
        }
        header.addView(playerLogo!!, LinearLayout.LayoutParams(dp(if (isTv) 60 else 44), dp(if (isTv) 48 else 36))
            .apply { marginStart = dp(8) })
        loadImage(playerLogo!!, media.image)
        val textBlock = col()
        textBlock.setPadding(dp(12), 0, dp(8), 0)
        playerCategory = txt(media.category, 12, LAVENDER, true)
        playerCategory?.maxLines = 1
        add(textBlock, playerCategory!!, bottom = 3)
        playerTitle = txt(media.title, if (isTv) 23 else 19, WHITE, true)
        playerTitle?.maxLines = 2
        playerTitle?.ellipsize = android.text.TextUtils.TruncateAt.END
        add(textBlock, playerTitle!!)
        header.addView(textBlock, LinearLayout.LayoutParams(0, -2, 1f))
        val favorite = playerButton(
            if (savedFavorites.containsKey(media.id)) "★" else "☆",
            "Favorilere ekle veya çıkar"
        ) {
            playing?.let {
                toggleFavorite(it)
                playerFavorite?.text = if (savedFavorites.containsKey(it.id)) "★" else "☆"
            }
        }
        playerFavorite = favorite
        if (media.kind == Kind.LIVE) {
            header.addView(playerButton("▣", "Çoklu ekran") { openMultiScreen() },
                LinearLayout.LayoutParams(-2, -2).apply { marginEnd = dp(6) })
        }
        if (pipSupported()) {
            header.addView(playerButton("PiP", "Resim içinde resim") { enterSmallWindow() },
                LinearLayout.LayoutParams(-2, -2).apply { marginEnd = dp(6) })
        }
        header.addView(favorite)
        add(top, header, bottom = 9)

        val metadata = row()
        playerStatus = txt("Bağlanıyor…", 11, WHITE, true)
        playerStatus?.setPadding(dp(9), dp(5), dp(9), dp(5))
        playerStatus?.background = shape(0xD82B354B.toInt(), 7)
        playerStatus?.maxLines = 2
        playerStatus?.maxWidth = dp(if (isTv) 390 else 230)
        metadata.addView(playerStatus!!, LinearLayout.LayoutParams(-2, -2))
        playerQuality = txt("—", 11, LAVENDER, true)
        playerQuality?.setPadding(dp(10), dp(5), dp(10), dp(5))
        playerQuality?.background = shape(0xC5222B40.toInt(), 7)
        metadata.addView(playerQuality!!, LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(7) })
        if (media.kind == Kind.LIVE) {
            metadata.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
            playerClock = txt("", 14, WHITE, true).apply { setPadding(dp(12), 0, 0, 0) }
            metadata.addView(playerClock!!)
        }
        add(top, metadata, bottom = 5)
        playerGuide = txt("", if (isTv) 15 else 12, WHITE).apply {
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
            visibility = View.GONE
        }
        add(top, playerGuide!!, bottom = 3)
        if (media.kind == Kind.LIVE) {
            playerGuideProgress = watchBar().apply {
                progressTintList = android.content.res.ColorStateList.valueOf(LAVENDER)
                visibility = View.GONE
            }
            add(top, playerGuideProgress!!, -1, dp(5), 3)
            playerGuideTime = txt("", 11, MUTED, true).apply { visibility = View.GONE }
            add(top, playerGuideTime!!)
        }
        applyGuideText()
        overlayTop = top
        container.addView(top, FrameLayout.LayoutParams(-1, -2, Gravity.TOP))

        val bottom = col()
        bottom.background = playerGradient(false)
        bottom.setPadding(dp(margin), dp(34), dp(margin), dp(if (isTv) 22 else 12))

        if (media.kind == Kind.LIVE) {
            val main = row()
            weighted(main, playerButton("‹", "Önceki kanal") { zap(-1) })
            val channels = playerButton("▦  Kanallar", "Kanal listesini aç", true) { showChannelPicker() }
            primaryControl = channels
            main.addView(channels, LinearLayout.LayoutParams(0, -2, 2f).apply { marginEnd = dp(6) })
            weighted(main, playerButton("›", "Sonraki kanal") { zap(1) })
            val lastButton = playerButton("↩ Son kanal",
                "Son izlenen kanala dön; uzun basınca son kanallar açılır") { switchToLastChannel() }
            lastButton.setOnLongClickListener {
                showChannelPicker(LiveScope.RECENT)
                true
            }
            weighted(main, lastButton, 0)
            add(bottom, main, bottom = 8)
        } else {
            val time = txt("00:00", 12, MUTED)
            time.gravity = Gravity.END
            playerTime = time
            add(bottom, time)
            val seek = SeekBar(this)
            seek.max = 1000
            seek.progressTintList = android.content.res.ColorStateList.valueOf(LAVENDER)
            seek.thumbTintList = android.content.res.ColorStateList.valueOf(WHITE)
            seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onStartTrackingTouch(bar: SeekBar) {
                    cancelAutoNext()
                    seekDragging = true
                    handler.removeCallbacks(hideControlsTask)
                }
                override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    cancelAutoNext()
                    val p = player ?: return
                    if (p.duration > 0 && p.isCurrentMediaItemSeekable) {
                        val target = (p.duration.toDouble() * progress / 1000.0).toLong()
                        playerTime?.text = "${playbackTime(target)} / ${playbackTime(p.duration)}"
                        // Kumandaya gelen degisiklikler dokunma baslangici olmadan gerceklesir.
                        if (!seekDragging) p.seekTo(target)
                    }
                }
                override fun onStopTrackingTouch(bar: SeekBar) {
                    val p = player
                    if (p != null && p.duration > 0 && p.isCurrentMediaItemSeekable) {
                        p.seekTo((p.duration.toDouble() * bar.progress / 1000.0).toLong())
                    }
                    seekDragging = false
                    scheduleHide()
                }
            })
            playerSeek = seek
            add(bottom, seek, bottom = 5)
            val transport = row()
            weighted(transport, playerButton("−10 sn", "10 saniye geri") {
                player?.let {
                    if (it.isCurrentMediaItemSeekable) it.seekTo((it.currentPosition - 10000L).coerceAtLeast(0L))
                }
            })
            val playPause = playerButton("Ⅱ", "Oynat veya duraklat", true) { togglePlayback() }
            playerPlayPause = playPause
            primaryControl = playPause
            weighted(transport, playPause)
            weighted(transport, playerButton("+10 sn", "10 saniye ileri") {
                player?.let {
                    if (it.isCurrentMediaItemSeekable && it.duration > 0L)
                        it.seekTo((it.currentPosition + 10000L).coerceAtMost(it.duration))
                }
            }, 0)
            if (media.kind == Kind.EPISODE) {
                val next = playerButton("Sonraki ▶", "Sonraki bölüm") { advanceEpisode() }
                playerNextEpisode = next
                next.visibility = View.GONE
                weighted(transport, next, 0)
            }
            add(bottom, transport, bottom = 8)
            if (media.kind == Kind.EPISODE) {
                // Compact preview; outside the transport row so the other player controls stay unchanged.
                val preview = row().apply {
                    setPadding(dp(10), dp(6), dp(8), dp(6))
                    background = shape(0xEE111F2E.toInt(), 12, LAVENDER)
                    visibility = View.GONE
                }
                val info = txt("", if (isTv) 15 else 12, WHITE, true).apply {
                    maxLines = 2
                    ellipsize = android.text.TextUtils.TruncateAt.END
                    setPadding(0, 0, dp(8), 0)
                }
                autoNextText = info
                preview.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
                val playNow = playerButton("Şimdi izle", "Sonraki bölümü şimdi izle", true) {
                    advanceEpisode()
                }
                preview.addView(playNow, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = dp(6) })
                val cancel = playerButton("İptal", "Otomatik bölüm geçişini iptal et") {
                    toast("Otomatik geçiş iptal edildi.")
                }
                autoNextCancelButton = cancel
                preview.addView(cancel)
                autoNextPanel = preview
                add(bottom, preview, bottom = 8)
            }
        }

        // Dört küçük ayar düğmesi ve ayrı ekran oranı seçimi.
        val actions = row()
        weighted(actions, playerButton("Ses", "Ses seçimi") { trackDialog(C.TRACK_TYPE_AUDIO) })
        weighted(actions, playerButton("Altyazı", "Altyazı seçimi") { trackDialog(C.TRACK_TYPE_TEXT) })
        weighted(actions, playerButton("↻", "Yayını yenile") { reloadPlayback() })
        if (media.kind == Kind.LIVE) {
            weighted(actions, playerButton("EPG", "Yayın rehberi") {
                playing?.let { showEpg(it) }
            })
        }
        weighted(actions, playerButton("⛶", "Görüntü oranını değiştir") { changePictureMode() }, 0)
        add(bottom, actions)
        overlayBottom = bottom
        container.addView(bottom, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
        if (media.kind == Kind.LIVE) {
            numberOverlay = txt("", if (isTv) 22 else 18, WHITE, true).apply {
                background = shape(0xEB111F2E.toInt(), 14, LAVENDER)
                setPadding(dp(18), dp(12), dp(18), dp(12))
                maxLines = 3; ellipsize = android.text.TextUtils.TruncateAt.END
                maxWidth = dp(if (isTv) 360 else 260)
                visibility = View.GONE
                isFocusable = false; isClickable = false
            }
            container.addView(numberOverlay!!, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER_VERTICAL or Gravity.END)
                .apply { marginEnd = dp(margin) })
        }

        setContentView(container)
        immersive(true)
        updatePlaybackLabels(media)
        refreshNextEpisode()
        val p = player
        if (p != null && p.playbackState == Player.STATE_ENDED && media.kind == Kind.EPISODE) {
            playerStatus?.text = "Bölüm tamamlandı"
        } else if (p != null && p.playbackState == Player.STATE_READY) {
            playerStatus?.text = if (media.kind == Kind.LIVE) "CANLI" else "Oynatılıyor"
            if (media.kind == Kind.LIVE) playerStatus?.background = shape(0xFFC43251.toInt(), 7)
        }
        showControls()
        handler.post(progressTask)
    }

    // Yayinin uzerinde acilan kanal paneli; Android'in gri secim penceresi kullanilmaz.
    private fun showChannelPicker(preferredScope: LiveScope? = null) {
        val current = playing ?: return
        if (current.kind != Kind.LIVE || channelPanel != null || player == null) return
        val frame = playerFrame ?: return
        if (allLiveChannels(current).isEmpty()) { toast("Kanal listesi boş."); return }
        val accountGeneration = generation
        var selectedScope = preferredScope ?: zapScope
        var baseItems: List<Media> = emptyList()
        var visibleItems: List<Media> = emptyList()
        var panelNumbers: Map<String, Int> = emptyMap()

        clearChannelNumber()
        hideControls()
        val layer = FrameLayout(this)
        layer.isClickable = true
        layer.setBackgroundColor(0x53000000)
        layer.setOnClickListener { closeChannelPanel() }

        val portrait = resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT && !isTv
        val panel = col()
        panel.isClickable = true
        panel.background = shape(PANEL, 20)
        panel.setPadding(dp(14), dp(12), dp(14), dp(10))

        val screenWidth = resources.displayMetrics.widthPixels
        val panelWidth = if (portrait) -1 else minOf(dp(if (isTv) 450 else 400),
            (screenWidth * 0.53f).toInt().coerceAtLeast(dp(220)))
        val params = FrameLayout.LayoutParams(panelWidth, -1, Gravity.END or Gravity.TOP)
        params.setMargins(dp(if (portrait) 8 else 0), dp(8), dp(8), dp(8))
        layer.addView(panel, params)

        val head = row()
        val headText = col()
        add(headText, txt("Kanallar", if (isTv) 25 else 22, WHITE, true))
        val count = txt("", 12, MUTED).apply { maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END }
        add(headText, count)
        head.addView(headText, LinearLayout.LayoutParams(0, -2, 1f))
        head.addView(playerButton("×", "Kanal panelini kapat") { closeChannelPanel() })
        add(panel, head, bottom = 8)

        val filter = row()
        val tabs = linkedMapOf<LiveScope, TextView>()
        LiveScope.entries.forEachIndexed { index, scope ->
            val tab = button(scope.shortLabel, scope == selectedScope) {}.apply {
                textSize = if (isTv) 14f else 12f
                minHeight = dp(if (isTv) 46 else 40)
                setPadding(dp(2), dp(4), dp(2), dp(4))
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                contentDescription = scope.label
            }
            tabs[scope] = tab
            weighted(filter, tab, if (index == LiveScope.entries.lastIndex) 0 else 4)
        }
        add(panel, filter, bottom = 6)

        val searchRow = row()
        val search = EditText(this).apply {
            hint = "Kanal adı veya numarası"
            setSingleLine(true)
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
            setTextColor(WHITE); setHintTextColor(MUTED); textSize = 13f
            background = selector(PANEL2)
            setPadding(dp(10), dp(5), dp(10), dp(5))
            minHeight = dp(40)
        }
        searchRow.addView(search, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(6) })
        searchRow.addView(button("×") { search.setText("") }.apply {
            minWidth = dp(40); minHeight = dp(40)
            setPadding(dp(5), dp(4), dp(5), dp(4))
            contentDescription = "Kanal aramasını temizle"
        })
        add(panel, searchRow, bottom = 5)
        val hint = txt(if (isTv) "OK tuşuna uzun bas: favori ekle/çıkar"
            else "Kanala uzun bas: favori ekle/çıkar", 11, MUTED)
        add(panel, hint, bottom = 6)

        val list = ListView(this).apply {
            divider = null; dividerHeight = dp(5)
            isFocusable = true
            setSelector(shape(0x354F4C9A, 12, LAVENDER))
            setDrawSelectorOnTop(true)
            descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
        }
        val itemsAdapter = object : BaseAdapter() {
            override fun getCount(): Int = visibleItems.size
            override fun getItem(position: Int): Media = visibleItems[position]
            override fun getItemId(position: Int): Long = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val item = getItem(position)
                val active = item.id == playing?.id
                val favorite = savedFavorites.containsKey(item.id)
                val itemView = (convertView as? LinearLayout) ?: row().apply {
                    setPadding(dp(8), dp(6), dp(8), dp(6))
                    minimumHeight = dp(if (isTv) 62 else 56)
                    val logo = ImageView(this@MainActivity).apply {
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        background = shape(PANEL2, 9)
                    }
                    addView(logo, LinearLayout.LayoutParams(dp(54), dp(38)).apply { marginEnd = dp(8) })
                    val details = col()
                    add(details, txt("", 14, WHITE, true).apply {
                        maxLines = 2; ellipsize = android.text.TextUtils.TruncateAt.END
                    })
                    add(details, txt("", 11, MUTED).apply {
                        maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
                    })
                    addView(details, LinearLayout.LayoutParams(0, -2, 1f))
                    addView(txt("", 13, LAVENDER, true), LinearLayout.LayoutParams(-2, -2)
                        .apply { marginStart = dp(5) })
                }
                itemView.background = if (active) shape(PANEL2, 12, LAVENDER) else shape(PANEL, 12)
                val logo = itemView.getChildAt(0) as ImageView
                val details = itemView.getChildAt(1) as LinearLayout
                val number = panelNumbers[item.id] ?: position + 1
                (details.getChildAt(0) as TextView).text = "$number. ${item.title}"
                (details.getChildAt(1) as TextView).text = item.category
                (itemView.getChildAt(2) as TextView).apply {
                    text = (if (favorite) "★" else "") + (if (active) " ●" else "")
                    setTextColor(if (active) GREEN else LAVENDER)
                }
                itemView.contentDescription = listOf("Kanal $number", item.title, item.category,
                    if (favorite) "Favori" else "", if (active) "Şu an izleniyor" else "")
                    .filter { it.isNotBlank() }.joinToString(", ")
                loadImage(logo, item.image)
                return itemView
            }
        }
        list.adapter = itemsAdapter
        panel.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        val empty = txt("", 14, MUTED).apply {
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(4), dp(8), dp(4))
            visibility = View.GONE
        }
        panel.addView(empty, LinearLayout.LayoutParams(-1, 0, 1f))

        fun refreshList(rebuild: Boolean = false, preferredId: String? = null,
                        immediate: Boolean = false, focusList: Boolean = false) {
            channelSearchJob?.cancel()
            if (rebuild) {
                val available = allLiveChannels(current)
                val fresh = liveScopeItems(selectedScope, available, current.category)
                baseItems = if (selectedScope == LiveScope.RECENT && zapScope == LiveScope.RECENT) {
                    val byId = fresh.associateBy { it.id }
                    val retained = zapChannels.mapNotNull { byId[it.id] }
                    val ids = retained.mapTo(hashSetOf()) { it.id }
                    retained + fresh.filter { it.id !in ids }
                } else fresh
                panelNumbers = baseItems.withIndex().associate { it.value.id to (it.index + 1) }
            }
            val term = search.text.toString().trim()
            val snapshot = baseItems
            val numbers = panelNumbers
            val scope = selectedScope
            val scopeLabel = if (scope == LiveScope.CATEGORY) current.category else scope.label
            tabs.forEach { (key, tab) ->
                tab.background = selector(if (key == scope) PURPLE else PANEL2, 9)
                tab.isSelected = key == scope
            }

            fun present(result: List<Media>) {
                if (channelPanel !== layer || generation != accountGeneration ||
                    scope != selectedScope || search.text.toString().trim() != term) return
                val previousPosition = list.selectedItemPosition
                val wasFocused = list.hasFocus()
                visibleItems = result
                count.text = "${result.size} kanal • $scopeLabel"
                itemsAdapter.notifyDataSetChanged()
                list.isEnabled = true
                if (result.isEmpty()) {
                    if (wasFocused && isTv) tabs[scope]?.requestFocus()
                    list.visibility = View.GONE
                    empty.text = if (term.isNotBlank()) "Aramana uygun kanal yok."
                    else when (scope) {
                        LiveScope.FAVORITES -> "Favori canlı kanal yok. Tümü listesinden uzun basarak ekle."
                        LiveScope.RECENT -> "Henüz kayıtlı son kanal yok."
                        else -> "Bu listede kanal yok."
                    }
                    empty.visibility = View.VISIBLE
                } else {
                    empty.visibility = View.GONE
                    list.visibility = View.VISIBLE
                    val found = preferredId?.let { id -> result.indexOfFirst { it.id == id } } ?: -1
                    if (preferredId != null || previousPosition < 0 || term.isNotBlank()) {
                        val fallback = if (term.isNotBlank()) 0 else previousPosition.coerceIn(0, result.lastIndex)
                        list.setSelection(if (found >= 0) found else fallback)
                    }
                    if (focusList && isTv) list.requestFocus()
                }
            }

            if (term.isBlank()) {
                present(snapshot)
                return
            }
            count.text = "$scopeLabel • Aranıyor…"
            list.isEnabled = false
            channelSearchJob = lifecycleScope.launch {
                try {
                    if (!immediate) delay(160)
                    val results = withContext(Dispatchers.Default) {
                        val words = searchKey(term).split(' ').filter { it.isNotBlank() }
                        val number = term.toIntOrNull()
                        val found = ArrayList<Media>()
                        snapshot.forEachIndexed { i, item ->
                            if (i % 256 == 0) ensureActive()
                            val normalized = searchKey(item.title + " " + item.category)
                            if ((words.isNotEmpty() && words.all { normalized.contains(it) }) ||
                                (number != null && numbers[item.id] == number)) found.add(item)
                        }
                        found
                    }
                    present(results)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    if (channelPanel === layer && generation == accountGeneration &&
                        scope == selectedScope && search.text.toString().trim() == term) {
                        present(emptyList())
                        count.text = "Arama yapılamadı. Tekrar dene."
                    }
                }
            }
        }

        tabs.forEach { (scope, tab) ->
            tab.setOnClickListener {
                selectedScope = scope
                refreshList(rebuild = true, preferredId = current.id, immediate = true)
            }
        }
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { refreshList() }
            override fun afterTextChanged(s: Editable?) {}
        })
        search.setOnEditorActionListener { view, action, _ ->
            if (action == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) {
                val keyboard = getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                keyboard.hideSoftInputFromWindow(view.windowToken, 0)
                refreshList(immediate = true, focusList = true)
                true
            } else false
        }
        list.setOnItemClickListener { _, _, position, _ ->
            if (!list.isEnabled || generation != accountGeneration || channelPanel !== layer) return@setOnItemClickListener
            val selected = visibleItems.getOrNull(position)?.let(::latestZapChannel)
            if (selected == null) {
                toast("Bu kanal artık listede bulunmuyor.")
                refreshList(rebuild = true, preferredId = current.id)
                return@setOnItemClickListener
            }
            // Search narrows the visible rows, not the numbering or zap queue.
            val latest = allLiveChannels(current).associateBy { it.id }
            zapScope = selectedScope
            zapChannels = baseItems.mapNotNull { latest[it.id] }
            closeChannelPanel()
            switchLive(selected)
            showControls()
        }
        list.setOnItemLongClickListener { _, _, position, _ ->
            if (list.isEnabled && generation == accountGeneration && channelPanel === layer) {
                visibleItems.getOrNull(position)?.let(::latestZapChannel)?.let { item ->
                    toggleFavorite(item)
                    refreshList(rebuild = true, preferredId = item.id, immediate = true)
                }
            }
            true
        }

        channelPanel = layer
        tapSurface?.isFocusable = false
        tapSurface?.isClickable = false
        frame.addView(layer, FrameLayout.LayoutParams(-1, -1))
        refreshList(rebuild = true, preferredId = current.id, immediate = true)
        if (isTv) {
            if (visibleItems.isNotEmpty()) list.requestFocus() else tabs[selectedScope]?.requestFocus()
        }
    }

    private fun closeChannelPanel(reveal: Boolean = true) {
        channelSearchJob?.cancel()
        channelSearchJob = null
        val panel = channelPanel ?: return
        val input = getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        input.hideSoftInputFromWindow(panel.windowToken, 0)
        playerFrame?.removeView(panel)
        channelPanel = null
        tapSurface?.isFocusable = true
        tapSurface?.isClickable = true
        immersive(true)
        if (reveal) showControls()
    }

    private fun trackDialog(type: Int) {
        val exo = player ?: return
        val selections = mutableListOf<Pair<androidx.media3.common.Tracks.Group, Int>>()
        val labels = mutableListOf(if (type == C.TRACK_TYPE_TEXT) "Kapalı" else "Otomatik")
        for (group in exo.currentTracks.groups) if (group.type == type) {
            for (i in 0 until group.length) if (group.isTrackSupported(i)) {
                val format = group.getTrackFormat(i)
                val label = format.label ?: format.language ?: "Parça ${labels.size}"
                labels.add((if (group.isTrackSelected(i)) "✓ " else "") + label)
                selections.add(group to i)
            }
        }
        if (selections.isEmpty()) { toast("Bu yayında seçilebilir parça bulunamadı."); return }
        AlertDialog.Builder(this).setTitle(if (type == C.TRACK_TYPE_AUDIO) "Ses seçimi" else "Altyazı seçimi")
            .setItems(labels.toTypedArray()) { _, index ->
                val builder = exo.trackSelectionParameters.buildUpon().clearOverridesOfType(type)
                if (index == 0) builder.setTrackTypeDisabled(type, type == C.TRACK_TYPE_TEXT)
                else {
                    val (group, track) = selections[index - 1]
                    builder.setTrackTypeDisabled(type, false)
                    builder.addOverride(TrackSelectionOverride(group.mediaTrackGroup, listOf(track)))
                }
                exo.trackSelectionParameters = builder.build()
            }.show()
    }

    private fun savePosition() {
        val media = playing ?: return
        val p = player ?: return
        if (!positionPlayable || p.currentMediaItem?.mediaId != media.id ||
            media.kind !in listOf(Kind.MOVIE, Kind.EPISODE)) return
        lastPositionSave = SystemClock.elapsedRealtime()
        val duration = p.duration.takeIf { it > 0 } ?: 0L
        val entry = WatchEntry(media, p.currentPosition.coerceAtLeast(0L),
            duration, System.currentTimeMillis())
        val resumable = p.playbackState != Player.STATE_ENDED && entry.resumable()
        prefs.edit().putLong("position:${media.id}", if (resumable) entry.position else 0L).apply()
        if (resumable) {
            val previous = watchEntries.values.filter { it.media.id != media.id }.take(79)
            watchEntries.clear()
            watchEntries[media.id] = entry
            previous.forEach { watchEntries[it.media.id] = it }
            saveWatchEntries()
        } else if (watchEntries.remove(media.id) != null) saveWatchEntries()
    }

    private fun releasePlayer() {
        cancelAutoNext(restoreFocus = false)
        autoNextOfferedEpisode = null
        autoNextPanel = null; autoNextText = null; autoNextCancelButton = null
        savePosition(); flushRecent(); retryTask?.let(handler::removeCallbacks); retryTask = null
        clearChannelNumber(); numberOverlay = null
        playerGuideJob?.cancel(); playerGuideJob = null
        guideMediaId = null; guidePrograms = emptyList(); guideCheckedAt = 0L
        playerGuide = null; playerLogo = null; playerGuideTime = null; playerGuideProgress = null; playerClock = null
        bufferingSince = 0L; stableSince = 0L
        handler.removeCallbacks(hideControlsTask)
        handler.removeCallbacks(progressTask)
        closeChannelPanel(false)
        playerFrame = null
        tapSurface = null
        overlayTop = null; overlayBottom = null; primaryControl = null
        playerCategory = null; playerQuality = null; playerPlayPause = null; playerNextEpisode = null
        playerSeek = null; playerTime = null; seekDragging = false
        consumedRevealKey = -1
        playerVideo?.player = null
        player?.release(); player = null; playerStatus = null
        positionPlayable = false
        playerVideo = null; playerTitle = null; playerFavorite = null
        zapScope = LiveScope.ALL
        zapChannels = emptyList()
    }

    private fun closePlayer() {
        releasePlayer(); playing = null; controlsHidden = false
        if (!isTv) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        immersive(false); render()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (::vault.isInitialized && !inPictureMode() && !inPipTransition) {
            if (playing == null) render()
            else if (newConfig.orientation != playerLayoutOrientation) {
                playing?.let {
                    closeChannelPanel(false)
                    playerVideo?.player = null
                    showPlayerUi(it)
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        when {
            numberEntry.isNotEmpty() -> { clearChannelNumber(); scheduleHide() }
            channelPanel != null -> closeChannelPanel()
            autoNextPending != null -> {
                cancelAutoNext()
                toast("Otomatik geçiş iptal edildi.")
            }
            playing != null && controlsHidden -> showControls()
            playing != null -> closePlayer()
            page == Page.SETTINGS -> closeSettings()
            series != null -> closeSeries()
            page != Page.HOME -> go(Page.HOME)
            else -> super.onBackPressed()
        }
    }

    override fun onResume() {
        super.onResume()
        activityResumed = true
    }

    override fun onPause() {
        activityResumed = false
        cancelAutoNext(restoreFocus = false)
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) cancelAutoNext(restoreFocus = false)
    }

    override fun onStop() {
        cancelAutoNext(restoreFocus = false)
        if (isTv) {
            pairDialog?.dismiss()
            pairConfirmation?.dismiss()
        }
        foreground = false
        clearChannelNumber(); flushRecent()
        handler.removeCallbacks(dailyCatalogCheck)
        bufferingSince = 0L; stableSince = 0L
        savePosition()
        handler.removeCallbacks(hideControlsTask)
        handler.removeCallbacks(progressTask)
        if (inPictureMode()) handler.post(progressTask)
        if (!inPictureMode()) {
            wasPlayingBeforeStop = resumeAfterMulti || player?.playWhenReady == true
            resumeAfterMulti = false
            retryTask?.let(handler::removeCallbacks)
            retryTask = null
            player?.pause()
        }
        super.onStop()
    }

    override fun onStart() {
        super.onStart()
        foreground = true
        if (isTv && source == null && !initialQrShown) {
            initialQrShown = true
            handler.post {
                if (foreground && source == null && !isFinishing && !isDestroyed) showTvPairing()
            }
        }
        resumeLastLiveIfNeeded(Kind.LIVE)
        scheduleDashboardLoads()
        refreshDueCatalogs()
        handler.removeCallbacks(dailyCatalogCheck)
        handler.postDelayed(dailyCatalogCheck, 15L * 60L * 1000L)
        if (wasPlayingBeforeStop) player?.let {
            if (it.playerError != null || it.playbackState == Player.STATE_IDLE) {
                if (playing?.kind == Kind.LIVE) it.seekToDefaultPosition()
                it.prepare()
            }
            it.play()
        }
        wasPlayingBeforeStop = false
        if (player != null && !inPictureMode()) {
            handler.removeCallbacks(progressTask)
            handler.post(progressTask)
            scheduleHide()
        }
    }

    override fun onDestroy() {
        homeHeroTask?.let(handler::removeCallbacks)
        homeHeroTask = null
        homeLoadJob?.cancel()
        globalSearchDialog?.dismiss()
        pairDialog?.dismiss()
        pairConfirmation?.dismiss()
        pairJob?.cancel()
        handler.removeCallbacks(dailyCatalogCheck)
        catalogSearchJob?.cancel()
        movieInfoJob?.cancel()
        movieInfoDialog?.dismiss()
        epgJob?.cancel()
        epgDialog?.dismiss()
        releasePlayer()
        clearCatalogSession()
        images.shutdownNow()
        pendingImages.clear()
        super.onDestroy()
    }
}
