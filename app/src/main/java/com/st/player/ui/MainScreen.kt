package com.st.player.ui

import android.util.Base64
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.st.player.data.PrefsStorage
import com.st.player.model.EpgListing
import com.st.player.model.EpisodeItem
import com.st.player.model.LiveCategory
import com.st.player.model.LiveStream
import com.st.player.model.SeriesCategory
import com.st.player.model.SeriesItem
import com.st.player.model.VodCategory
import com.st.player.model.VodStream
import com.st.player.model.XtreamCredentials
import com.st.player.network.M3uEntry
import com.st.player.network.M3uParser
import com.st.player.network.XtreamApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class SectionTab(val label: String) {
    LIVE("Canlı TV"),
    VOD("Filmler"),
    SERIES("Diziler"),
    FAVORITES("Favoriler"),
    M3U("M3U")
}

private fun decodeEpgTitle(raw: String?): String {
    val text = raw?.trim().orEmpty()
    if (text.isEmpty()) return ""
    val looksLikeBase64 = text.length >= 8 &&
        text.length % 4 == 0 &&
        text.matches(Regex("^[A-Za-z0-9+/=]+$"))
    if (!looksLikeBase64) return text
    return runCatching {
        val decoded = String(Base64.decode(text, Base64.DEFAULT), Charsets.UTF_8).trim()
        if (decoded.isNotEmpty() && decoded.none { it.code < 32 && it != '\n' && it != '\t' }) {
            decoded
        } else {
            text
        }
    }.getOrDefault(text)
}

@Composable
fun MainScreen(
    prefs: PrefsStorage,
    initialCredentials: XtreamCredentials?
) {
    val scope = rememberCoroutineScope()
    val epgCache = remember { EpgCacheHelper() }
    val categoryListFocus = remember { FocusRequester() }
    val channelListFocus = remember { FocusRequester() }
    val fullScreenBackFocus = remember { FocusRequester() }
    val channelListState = rememberLazyListState()

    var credentials by remember { mutableStateOf<XtreamCredentials?>(initialCredentials) }
    var savedAccounts by remember { mutableStateOf(prefs.getSavedAccounts()) }
    var serverInput by remember { mutableStateOf(initialCredentials?.serverUrl.orEmpty()) }
    var userInput by remember { mutableStateOf(initialCredentials?.username.orEmpty()) }
    var passInput by remember { mutableStateOf(initialCredentials?.password.orEmpty()) }
    var m3uInput by remember { mutableStateOf(prefs.getM3uUrl()) }
    var showLogin by remember { mutableStateOf(initialCredentials == null && prefs.getM3uUrl().isBlank()) }
    var accountSummary by remember { mutableStateOf<String?>(null) }

    var activeTab by remember {
        mutableStateOf(
            if (initialCredentials == null && prefs.getM3uUrl().isNotBlank()) SectionTab.M3U
            else SectionTab.LIVE
        )
    }
    var searchQuery by remember { mutableStateOf("") }
    var statusMessage by remember {
        mutableStateOf<String?>(
            if (initialCredentials == null && prefs.getM3uUrl().isBlank()) {
                "Xtream hesabı veya M3U URL girip bağlan."
            } else null
        )
    }

    var favorites by remember { mutableStateOf<Set<Int>>(prefs.getFavorites()) }
    var m3uFavorites by remember { mutableStateOf<Set<String>>(prefs.getM3uFavorites()) }
    val lastStreamId: Int? = remember { prefs.getLastLiveStreamId() }

    var liveCategories by remember { mutableStateOf<List<LiveCategory>>(emptyList()) }
    var liveStreams by remember { mutableStateOf<List<LiveStream>>(emptyList()) }
    var favoriteLiveStreams by remember { mutableStateOf<List<LiveStream>>(emptyList()) }
    var selectedLiveCategoryId by remember { mutableStateOf<String?>(null) }
    var selectedLiveStream by remember { mutableStateOf<LiveStream?>(null) }
    var currentEpg by remember { mutableStateOf<List<EpgListing>>(emptyList()) }

    val cachedM3u = remember { prefs.getM3uCache() }
    var m3uEntries by remember { mutableStateOf<List<M3uEntry>>(cachedM3u) }
    var selectedM3uGroup by remember { mutableStateOf("Tümü") }
    var selectedM3uEntry by remember { mutableStateOf<M3uEntry?>(cachedM3u.firstOrNull()) }

    var vodCategories by remember { mutableStateOf<List<VodCategory>>(emptyList()) }
    var vodStreams by remember { mutableStateOf<List<VodStream>>(emptyList()) }
    var selectedVodCategoryId by remember { mutableStateOf<String?>(null) }
    var selectedVodUrl by remember { mutableStateOf("") }
    var selectedVodTitle by remember { mutableStateOf("") }

    var seriesCategories by remember { mutableStateOf<List<SeriesCategory>>(emptyList()) }
    var seriesList by remember { mutableStateOf<List<SeriesItem>>(emptyList()) }
    var selectedSeriesCategoryId by remember { mutableStateOf<String?>(null) }
    var activeSeriesTitle by remember { mutableStateOf<String?>(null) }
    val episodesBySeason = remember { mutableStateMapOf<Int, List<EpisodeItem>>() }
    var selectedSeason by remember { mutableIntStateOf(1) }
    var selectedEpisodeTitle by remember { mutableStateOf("") }
    var selectedEpisodeUrl by remember { mutableStateOf("") }

    var isFullScreen by remember { mutableStateOf(false) }

    val api = remember(credentials) { credentials?.let { XtreamApi(it) } }

    LaunchedEffect(isFullScreen) {
        if (!isFullScreen && !showLogin) {
            runCatching { channelListFocus.requestFocus() }
        }
    }

    LaunchedEffect(api, showLogin) {
        if (api != null && showLogin) {
            runCatching { accountSummary = api.getAccountSummary() }
                .onFailure { accountSummary = "Hesap bilgisi alınamadı: ${it.message}" }
        }
    }

    fun refreshFavoritesList(targetApi: XtreamApi?, cats: List<LiveCategory>, favIds: Set<Int>) {
        if (targetApi == null || favIds.isEmpty()) {
            favoriteLiveStreams = emptyList()
            return
        }
        scope.launch {
            val pool = linkedMapOf<Int, LiveStream>()
            liveStreams.filter { favIds.contains(it.streamId) }.forEach { pool[it.streamId] = it }
            cats.take(15).forEach { cat ->
                val list = runCatching { targetApi.getLiveStreams(cat.categoryId) }.getOrDefault(emptyList())
                list.filter { favIds.contains(it.streamId) }.forEach { pool[it.streamId] = it }
            }
            favoriteLiveStreams = pool.values.toList()
        }
    }

    fun loadM3uPlaylist(url: String) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) {
            val cached = prefs.getM3uCache()
            if (cached.isNotEmpty()) {
                m3uEntries = cached
                val lastUrl = prefs.getLastM3uUrl()
                selectedM3uEntry = cached.firstOrNull { it.url == lastUrl } ?: cached.firstOrNull()
                statusMessage = "Önbellekten M3U yüklendi (${cached.size} kanal)."
            } else {
                statusMessage = "M3U URL boş."
            }
            return
        }
        prefs.saveM3uUrl(cleanUrl)
        scope.launch {
            statusMessage = "M3U listesi yükleniyor..."
            runCatching {
                val parsed = M3uParser.fetchEntries(cleanUrl)
                m3uEntries = parsed
                prefs.saveM3uCache(parsed)
                selectedM3uGroup = "Tümü"
                val lastUrl = prefs.getLastM3uUrl()
                selectedM3uEntry = parsed.firstOrNull { it.url == lastUrl }
                    ?: parsed.firstOrNull()
                statusMessage = if (parsed.isEmpty()) "M3U içinde yayın bulunamadı." else null
            }.onFailure { err ->
                val cached = prefs.getM3uCache()
                if (cached.isNotEmpty()) {
                    m3uEntries = cached
                    if (selectedM3uEntry == null) {
                        val lastUrl = prefs.getLastM3uUrl()
                        selectedM3uEntry = cached.firstOrNull { it.url == lastUrl } ?: cached.firstOrNull()
                    }
                    statusMessage = "Ağ hatası (${err.message}); önbellek gösteriliyor."
                } else {
                    statusMessage = "M3U hatası: ${err.message ?: "Bilinmeyen hata"}"
                }
            }
        }
    }

    fun loadTabData(targetApi: XtreamApi?, tab: SectionTab) {
        if (tab == SectionTab.M3U) {
            loadM3uPlaylist(m3uInput.ifBlank { prefs.getM3uUrl() })
            return
        }
        if (targetApi == null) return
        scope.launch {
            statusMessage = "Yükleniyor..."
            try {
                when (tab) {
                    SectionTab.LIVE, SectionTab.FAVORITES -> {
                        val cats = targetApi.getLiveCategories()
                        liveCategories = cats
                        val catId = selectedLiveCategoryId ?: cats.firstOrNull()?.categoryId
                        if (catId != null) {
                            selectedLiveCategoryId = catId
                            val loaded = targetApi.getLiveStreams(catId)
                            liveStreams = loaded
                            if (selectedLiveStream == null) {
                                selectedLiveStream = loaded.firstOrNull { it.streamId == lastStreamId }
                                    ?: loaded.firstOrNull()
                            }
                        }
                        if (tab == SectionTab.FAVORITES) {
                            refreshFavoritesList(targetApi, cats, favorites)
                        }
                        statusMessage = if (cats.isEmpty()) "Canlı kategori bulunamadı." else null
                    }
                    SectionTab.VOD -> {
                        val cats = targetApi.getVodCategories()
                        vodCategories = cats
                        val catId = selectedVodCategoryId ?: cats.firstOrNull()?.categoryId
                        if (catId != null) {
                            selectedVodCategoryId = catId
                            vodStreams = targetApi.getVodStreams(catId)
                        }
                        statusMessage = if (cats.isEmpty()) "Film kategorisi bulunamadı." else null
                    }
                    SectionTab.SERIES -> {
                        val cats = targetApi.getSeriesCategories()
                        seriesCategories = cats
                        val catId = selectedSeriesCategoryId ?: cats.firstOrNull()?.categoryId
                        if (catId != null) {
                            selectedSeriesCategoryId = catId
                            seriesList = targetApi.getSeriesList(catId)
                        }
                        statusMessage = if (cats.isEmpty()) "Dizi kategorisi bulunamadı." else null
                    }
                    SectionTab.M3U -> Unit
                }
            } catch (e: Exception) {
                statusMessage = "Bağlantı hatası: ${e.message ?: "Bilinmeyen hata"}"
            }
        }
    }

    LaunchedEffect(api, activeTab) {
        if (activeTab == SectionTab.M3U) {
            if (m3uEntries.isEmpty() || prefs.getM3uUrl().isNotBlank()) {
                loadM3uPlaylist(prefs.getM3uUrl())
            }
        } else if (api != null) {
            loadTabData(api, activeTab)
        }
        if (!showLogin && !isFullScreen) {
            runCatching { channelListFocus.requestFocus() }
        }
    }

    LaunchedEffect(api, selectedLiveStream?.streamId) {
        val streamId: Int? = selectedLiveStream?.streamId
        if (streamId == null) {
            currentEpg = emptyList()
            return@LaunchedEffect
        }
        prefs.saveLastLiveStreamId(streamId)
        val idx = liveStreams.indexOfFirst { it.streamId == streamId }
        if (idx >= 0) {
            runCatching { channelListState.animateScrollToItem(idx) }
        }
        val cached = epgCache.get(streamId)
        if (cached.isNotEmpty()) {
            currentEpg = cached
        }
        if (api != null) {
            while (true) {
                val fetched = runCatching { api.getShortEpg(streamId, limit = 2) }.getOrDefault(emptyList())
                if (fetched.isNotEmpty()) {
                    epgCache.put(streamId, fetched)
                    currentEpg = fetched
                } else if (cached.isEmpty()) {
                    currentEpg = emptyList()
                }
                delay(5 * 60 * 1000L)
            }
        }
    }

    LaunchedEffect(selectedM3uEntry?.url) {
        val entryUrl = selectedM3uEntry?.url
        if (!entryUrl.isNullOrBlank()) {
            prefs.saveLastM3uUrl(entryUrl)
        }
    }

    val canGoBackFromLogin = api != null || prefs.getM3uUrl().isNotBlank() || prefs.getM3uCache().isNotEmpty()

    BackHandler(enabled = showLogin && canGoBackFromLogin) {
        showLogin = false
        statusMessage = null
    }

    if (showLogin || (api == null && activeTab != SectionTab.M3U)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0F1A))
                .statusBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .width(500.dp)
                    .background(Color(0xFF121B2B), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFF00E5FF), RoundedCornerShape(10.dp))
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ST PLAYER • HESAP & M3U",
                        color = Color(0xFF00E5FF),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (canGoBackFromLogin) {
                        Box(
                            modifier = Modifier
                                .background(Color(0xFF162236), RoundedCornerShape(6.dp))
                                .border(1.dp, Color(0xFF263248), RoundedCornerShape(6.dp))
                                .clickable {
                                    if (api == null && activeTab == SectionTab.M3U && m3uEntries.isEmpty()) {
                                        val cached = prefs.getM3uCache()
                                        if (cached.isNotEmpty()) {
                                            m3uEntries = cached
                                            val lastUrl = prefs.getLastM3uUrl()
                                            selectedM3uEntry = cached.firstOrNull { it.url == lastUrl } ?: cached.firstOrNull()
                                        }
                                    }
                                    showLogin = false
                                    statusMessage = null
                                }
                                .focusable()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "← Geri",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (accountSummary != null) {
                    Text(
                        text = accountSummary.orEmpty(),
                        color = Color(0xFFFFD54F),
                        fontSize = 12.sp
                    )
                }

                if (savedAccounts.isNotEmpty()) {
                    Text(
                        text = "Kayıtlı Hesaplar",
                        color = Color(0xFFB0BEC5),
                        fontSize = 12.sp
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(savedAccounts) { acc ->
                            Row(
                                modifier = Modifier
                                    .background(Color(0xFF1A2942), RoundedCornerShape(6.dp))
                                    .border(1.dp, Color(0xFF263248), RoundedCornerShape(6.dp))
                                    .clickable {
                                        serverInput = acc.serverUrl
                                        userInput = acc.username
                                        passInput = acc.password
                                        prefs.saveCredentials(acc)
                                        savedAccounts = prefs.getSavedAccounts()
                                        credentials = acc
                                        selectedLiveStream = null
                                        activeTab = SectionTab.LIVE
                                        showLogin = false
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${acc.username} @ ${acc.serverUrl.removePrefix("http://").removePrefix("https://")}",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "×",
                                    color = Color(0xFFFF6B6B),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable {
                                        savedAccounts = prefs.removeAccount(acc)
                                        credentials = prefs.loadCredentials()
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = serverInput,
                    onValueChange = { serverInput = it },
                    label = { Text("Sunucu URL (http://...:8080)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = userInput,
                    onValueChange = { userInput = it },
                    label = { Text("Kullanıcı Adı") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = passInput,
                    onValueChange = { passInput = it },
                    label = { Text("Şifre") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = m3uInput,
                    onValueChange = { m3uInput = it },
                    label = { Text("Alternatif M3U / M3U8 URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                val currentStatus = statusMessage
                if (currentStatus != null) {
                    Text(text = currentStatus, color = Color(0xFFFF6B6B), fontSize = 13.sp)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val raw = serverInput.trim()
                            if (raw.isNotEmpty()) {
                                val normalizedUrl = if (raw.startsWith("http")) raw else "http://$raw"
                                val creds = XtreamCredentials(normalizedUrl, userInput.trim(), passInput.trim())
                                prefs.saveCredentials(creds)
                                savedAccounts = prefs.getSavedAccounts()
                                credentials = creds
                                selectedLiveStream = null
                                activeTab = SectionTab.LIVE
                                showLogin = false
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Xtream Bağlan")
                    }
                    Button(
                        onClick = {
                            if (m3uInput.isNotBlank()) {
                                activeTab = SectionTab.M3U
                                showLogin = false
                                loadM3uPlaylist(m3uInput)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("M3U Yükle")
                    }
                }
            }
        }
        return
    }

    val isLiveTab = activeTab == SectionTab.LIVE || activeTab == SectionTab.FAVORITES || activeTab == SectionTab.M3U
    val activePlayUrl = when (activeTab) {
        SectionTab.LIVE, SectionTab.FAVORITES -> selectedLiveStream?.let { api?.buildLiveStreamUrl(it.streamId) }.orEmpty()
        SectionTab.M3U -> selectedM3uEntry?.url.orEmpty()
        SectionTab.VOD -> selectedVodUrl
        SectionTab.SERIES -> selectedEpisodeUrl
    }
    val activePlayTitle = when (activeTab) {
        SectionTab.LIVE, SectionTab.FAVORITES -> selectedLiveStream?.name.orEmpty()
        SectionTab.M3U -> selectedM3uEntry?.name.orEmpty()
        SectionTab.VOD -> selectedVodTitle
        SectionTab.SERIES -> selectedEpisodeTitle
    }
    val activeChannelNum: Int? = when (activeTab) {
        SectionTab.LIVE, SectionTab.FAVORITES -> selectedLiveStream?.num
        SectionTab.M3U -> selectedM3uEntry?.number
        else -> null
    }
    val epgSubtitle = PlaylistSyncHelper.formatEpgSubtitle(
        isM3u = activeTab == SectionTab.M3U,
        group = selectedM3uEntry?.group,
        epg = currentEpg,
        decoder = ::decodeEpgTitle
    )

    val mediaResumeKey = when (activeTab) {
        SectionTab.VOD -> "vod_$selectedVodTitle"
        SectionTab.SERIES -> "series_$selectedEpisodeTitle"
        else -> ""
    }
    val resumePositionMs = if (!isLiveTab) prefs.getPlaybackPosition(mediaResumeKey) else 0L

    val m3uGroups = remember(m3uEntries, m3uFavorites) {
        PlaylistSyncHelper.buildM3uGroups(m3uEntries, m3uFavorites)
    }
    val visibleM3uEntries = remember(m3uEntries, selectedM3uGroup, searchQuery, m3uFavorites) {
        PlaylistSyncHelper.filterM3uEntries(
            entries = m3uEntries,
            selectedGroup = selectedM3uGroup,
            query = searchQuery,
            favorites = m3uFavorites
        )
    }

    LaunchedEffect(visibleM3uEntries, activeTab) {
        if (activeTab == SectionTab.M3U) {
            selectedM3uEntry = PlaylistSyncHelper.reconcileSelectedM3u(visibleM3uEntries, selectedM3uEntry)
        }
    }

    val isCurrentFavorite = when (activeTab) {
        SectionTab.LIVE, SectionTab.FAVORITES -> selectedLiveStream?.let { favorites.contains(it.streamId) } ?: false
        SectionTab.M3U -> selectedM3uEntry?.let { m3uFavorites.contains(it.url) } ?: false
        else -> false
    }

    fun toggleCurrentFavorite() {
        when (activeTab) {
            SectionTab.LIVE, SectionTab.FAVORITES -> {
                val streamId: Int = selectedLiveStream?.streamId ?: return
                favorites = prefs.toggleFavorite(streamId)
                favoriteLiveStreams = favoriteLiveStreams.filter { favorites.contains(it.streamId) }
                statusMessage = if (favorites.contains(streamId)) "Favorilere eklendi." else "Favorilerden çıkarıldı."
            }
            SectionTab.M3U -> {
                val url = selectedM3uEntry?.url ?: return
                m3uFavorites = prefs.toggleM3uFavorite(url)
                val added = m3uFavorites.contains(url)
                if (selectedM3uGroup == "Favoriler") {
                    val updated = PlaylistSyncHelper.filterM3uEntries(
                        entries = m3uEntries,
                        selectedGroup = selectedM3uGroup,
                        query = searchQuery,
                        favorites = m3uFavorites
                    )
                    selectedM3uEntry = PlaylistSyncHelper.reconcileSelectedM3u(updated, selectedM3uEntry)
                }
                statusMessage = if (added) "Favorilere eklendi." else "Favorilerden çıkarıldı."
            }
            else -> Unit
        }
    }

    fun zapLive(delta: Int) {
        if (activeTab == SectionTab.M3U) {
            val list = visibleM3uEntries.ifEmpty { m3uEntries }
            selectedM3uEntry = ChannelSelectionHelper.nextM3uEntry(list, selectedM3uEntry, delta)
            return
        }
        val pool = if (activeTab == SectionTab.FAVORITES && favoriteLiveStreams.isNotEmpty()) favoriteLiveStreams else liveStreams
        selectedLiveStream = ChannelSelectionHelper.nextLiveStream(pool, selectedLiveStream, delta)
    }

    fun selectChannelByNumber(num: Int) {
        if (activeTab == SectionTab.M3U) {
            val result = ChannelSelectionHelper.selectM3uByNumber(m3uEntries, num)
            if (result.m3uEntry != null) {
                selectedM3uEntry = result.m3uEntry
                statusMessage = null
            } else {
                statusMessage = result.errorMessage
            }
            return
        }
        val result = ChannelSelectionHelper.selectLiveByNumber(liveStreams, num)
        if (result.liveStream != null) {
            selectedLiveStream = result.liveStream
            statusMessage = null
        } else {
            statusMessage = result.errorMessage
        }
    }

    if (isFullScreen && activePlayUrl.isNotEmpty()) {
        BackHandler {
            isFullScreen = false
        }
        VideoPlayer(
            streamUrl = activePlayUrl,
            title = activePlayTitle,
            epgSubtitle = epgSubtitle,
            channelNumber = activeChannelNum,
            isLiveStream = isLiveTab,
            initialPositionMs = resumePositionMs,
            onSavePosition = { pos -> prefs.savePlaybackPosition(mediaResumeKey, pos) },
            enableRemoteZapping = isLiveTab,
            showOsdInitially = true,
            onZapPrev = { zapLive(-1) },
            onZapNext = { zapLive(1) },
            onSelectChannelNumber = { num: Int -> selectChannelByNumber(num) },
            onExitFullScreen = { isFullScreen = false },
            modifier = Modifier.focusRequester(fullScreenBackFocus)
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0F1A))
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .background(Color(0xFF101828))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("ST PLAYER", color = Color(0xFF00E5FF), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                SectionTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    Box(
                        modifier = Modifier
                            .background(
                                if (selected) Color(0xFF1E3A5F) else Color(0xFF162236),
                                RoundedCornerShape(6.dp)
                            )
                            .border(
                                if (selected) 1.dp else 0.dp,
                                if (selected) Color(0xFF00E5FF) else Color.Transparent,
                                RoundedCornerShape(6.dp)
                            )
                            .clickable {
                                activeTab = tab
                                loadTabData(api, tab)
                            }
                            .focusable()
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(tab.label, color = Color.White, fontSize = 12.sp)
                    }
                }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Ara...", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier
                        .width(150.dp)
                        .height(48.dp)
                )
                if (searchQuery.isNotEmpty()) {
                    Text(
                        text = "×",
                        color = Color(0xFFFF6B6B),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable { searchQuery = "" }
                            .padding(horizontal = 4.dp)
                    )
                }
                if (isLiveTab && (selectedLiveStream != null || selectedM3uEntry != null)) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF162236), RoundedCornerShape(6.dp))
                            .clickable { toggleCurrentFavorite() }
                            .focusable()
                            .padding(horizontal = 10.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = if (isCurrentFavorite) "★ Favori" else "☆ Favori",
                            color = Color(0xFFFFD54F),
                            fontSize = 12.sp
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .background(Color(0xFF162236), RoundedCornerShape(6.dp))
                        .clickable { loadTabData(api, activeTab) }
                        .focusable()
                        .padding(horizontal = 10.dp, vertical = 9.dp)
                ) {
                    Text("Yenile", color = Color(0xFF00E5FF), fontSize = 12.sp)
                }
                Box(
                    modifier = Modifier
                        .background(Color(0xFF1E3A5F), RoundedCornerShape(6.dp))
                        .clickable { showLogin = true }
                        .focusable()
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Text("Hesap", color = Color.White, fontSize = 12.sp)
                }
            }

            val currentStatus = statusMessage
            if (currentStatus != null) {
                Text(
                    text = currentStatus,
                    color = Color(0xFF00E5FF),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(0.24f)
                        .fillMaxHeight()
                        .focusRequester(categoryListFocus)
                        .onKeyEvent { event ->
                            val native = event.nativeKeyEvent
                            if (native.action == KeyEvent.ACTION_DOWN && native.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                                runCatching { channelListFocus.requestFocus() }
                                true
                            } else false
                        }
                        .background(Color(0xFF121B2B), RoundedCornerShape(8.dp))
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    when (activeTab) {
                        SectionTab.M3U -> {
                            items(m3uGroups, key = { it }) { group ->
                                val count = when (group) {
                                    "Tümü" -> m3uEntries.size
                                    "Favoriler" -> m3uEntries.count { m3uFavorites.contains(it.url) }
                                    else -> m3uEntries.count { it.group.ifBlank { "Genel" } == group }
                                }
                                FocusRow(
                                    title = "$group ($count)",
                                    selected = group == selectedM3uGroup,
                                    onClick = { selectedM3uGroup = group }
                                )
                            }
                        }
                        SectionTab.LIVE, SectionTab.FAVORITES -> {
                            items(liveCategories, key = { it.categoryId }) { cat ->
                                FocusRow(
                                    title = cat.categoryName,
                                    selected = cat.categoryId == selectedLiveCategoryId,
                                    onClick = {
                                        selectedLiveCategoryId = cat.categoryId
                                        scope.launch {
                                            runCatching { liveStreams = api?.getLiveStreams(cat.categoryId).orEmpty() }
                                                .onFailure { statusMessage = "Kanal hatası: ${it.message}" }
                                        }
                                    }
                                )
                            }
                        }
                        SectionTab.VOD -> {
                            items(vodCategories, key = { it.categoryId }) { cat ->
                                FocusRow(
                                    title = cat.categoryName,
                                    selected = cat.categoryId == selectedVodCategoryId,
                                    onClick = {
                                        selectedVodCategoryId = cat.categoryId
                                        scope.launch {
                                            runCatching { vodStreams = api?.getVodStreams(cat.categoryId).orEmpty() }
                                                .onFailure { statusMessage = "Film hatası: ${it.message}" }
                                        }
                                    }
                                )
                            }
                        }
                        SectionTab.SERIES -> {
                            items(seriesCategories, key = { it.categoryId }) { cat ->
                                FocusRow(
                                    title = cat.categoryName,
                                    selected = cat.categoryId == selectedSeriesCategoryId,
                                    onClick = {
                                        selectedSeriesCategoryId = cat.categoryId
                                        scope.launch {
                                            runCatching { seriesList = api?.getSeriesList(cat.categoryId).orEmpty() }
                                                .onFailure { statusMessage = "Dizi hatası: ${it.message}" }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                LazyColumn(
                    state = channelListState,
                    modifier = Modifier
                        .weight(0.36f)
                        .fillMaxHeight()
                        .focusRequester(channelListFocus)
                        .onKeyEvent { event ->
                            val native = event.nativeKeyEvent
                            if (native.action == KeyEvent.ACTION_DOWN && native.keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                                runCatching { categoryListFocus.requestFocus() }
                                true
                            } else false
                        }
                        .background(Color(0xFF121B2B), RoundedCornerShape(8.dp))
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val q = searchQuery.trim().lowercase()
                    when (activeTab) {
                        SectionTab.M3U -> {
                            if (visibleM3uEntries.isEmpty()) {
                                item {
                                    EmptyFilterNotice(
                                        hasQuery = q.isNotEmpty(),
                                        onClear = { searchQuery = "" }
                                    )
                                }
                            } else {
                                items(
                                    items = visibleM3uEntries,
                                    key = { "${it.number}_${it.url.hashCode()}" }
                                ) { entry ->
                                    val isSelected = entry.url == selectedM3uEntry?.url
                                    val isFav = m3uFavorites.contains(entry.url)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                if (isSelected) Color(0xFF1E3A5F) else Color.Transparent,
                                                RoundedCornerShape(6.dp)
                                            )
                                            .clickable {
                                                if (isSelected) {
                                                    isFullScreen = true
                                                } else {
                                                    selectedM3uEntry = entry
                                                }
                                            }
                                            .focusable()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AsyncImage(
                                            model = entry.logo,
                                            contentDescription = null,
                                            modifier = Modifier.size(30.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "${entry.number} ${entry.name}",
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = if (isFav) "★" else "☆",
                                            color = Color(0xFFFFD54F),
                                            fontSize = 18.sp,
                                            modifier = Modifier
                                                .clickable { m3uFavorites = prefs.toggleM3uFavorite(entry.url) }
                                                .padding(horizontal = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                        SectionTab.LIVE, SectionTab.FAVORITES -> {
                            val sourceList = if (activeTab == SectionTab.FAVORITES) {
                                (favoriteLiveStreams + liveStreams.filter { favorites.contains(it.streamId) })
                                    .distinctBy { it.streamId }
                            } else {
                                liveStreams
                            }
                            val filtered = sourceList.filter { q.isEmpty() || it.name.lowercase().contains(q) }

                            if (filtered.isEmpty()) {
                                item {
                                    EmptyFilterNotice(
                                        hasQuery = q.isNotEmpty(),
                                        onClear = { searchQuery = "" }
                                    )
                                }
                            } else {
                                items(filtered, key = { it.streamId }) { stream ->
                                    val isFav = favorites.contains(stream.streamId)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                if (stream.streamId == selectedLiveStream?.streamId) Color(0xFF1E3A5F) else Color.Transparent,
                                                RoundedCornerShape(6.dp)
                                            )
                                            .clickable {
                                                if (selectedLiveStream?.streamId == stream.streamId) {
                                                    isFullScreen = true
                                                } else {
                                                    selectedLiveStream = stream
                                                }
                                            }
                                            .focusable()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AsyncImage(
                                            model = stream.streamIcon,
                                            contentDescription = null,
                                            modifier = Modifier.size(30.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "${stream.num} ${stream.name}",
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = if (isFav) "★" else "☆",
                                            color = Color(0xFFFFD54F),
                                            fontSize = 18.sp,
                                            modifier = Modifier
                                                .clickable {
                                                    favorites = prefs.toggleFavorite(stream.streamId)
                                                    favoriteLiveStreams = favoriteLiveStreams.filter { favorites.contains(it.streamId) }
                                                }
                                                .padding(horizontal = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                        SectionTab.VOD -> {
                            val filtered = vodStreams.filter { q.isEmpty() || it.name.lowercase().contains(q) }
                            items(filtered, key = { it.streamId }) { vod ->
                                FocusRow(
                                    title = vod.name,
                                    selected = selectedVodTitle == vod.name,
                                    onClick = {
                                        selectedVodTitle = vod.name
                                        selectedVodUrl = api?.buildVodStreamUrl(vod.streamId, vod.containerExtension).orEmpty()
                                        isFullScreen = true
                                    }
                                )
                            }
                        }
                        SectionTab.SERIES -> {
                            val filtered = seriesList.filter { q.isEmpty() || it.name.lowercase().contains(q) }
                            items(filtered, key = { it.seriesId }) { item ->
                                FocusRow(
                                    title = item.name,
                                    selected = activeSeriesTitle == item.name,
                                    onClick = {
                                        val currentApi = api ?: return@FocusRow
                                        scope.launch {
                                            statusMessage = "Bölümler yükleniyor..."
                                            runCatching {
                                                val info = currentApi.getSeriesInfo(item.seriesId)
                                                episodesBySeason.clear()
                                                info.episodes.orEmpty().forEach { (k, list) ->
                                                    val seasonNum = k.toIntOrNull() ?: 1
                                                    episodesBySeason[seasonNum] = list
                                                }
                                                selectedSeason = episodesBySeason.keys.minOrNull() ?: 1
                                                activeSeriesTitle = item.name
                                                statusMessage = null
                                            }.onFailure {
                                                statusMessage = "Dizi detayı alınamadı: ${it.message}"
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(0.40f)
                        .fillMaxHeight()
                        .background(Color(0xFF121B2B), RoundedCornerShape(8.dp))
                        .border(1.dp, Color(0xFF263248), RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(Color.Black, RoundedCornerShape(6.dp))
                            .clickable {
                                if (activePlayUrl.isNotEmpty()) isFullScreen = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (activePlayUrl.isNotEmpty()) {
                            VideoPlayer(
                                streamUrl = activePlayUrl,
                                title = activePlayTitle,
                                epgSubtitle = epgSubtitle,
                                channelNumber = activeChannelNum,
                                isLiveStream = isLiveTab,
                                showOsdInitially = false
                            )
                        } else {
                            Text(
                                text = "Önizleme için yayın seçin\n(Tekrar OK ile tam ekran)",
                                color = Color.Gray,
                                fontSize = 14.sp
                            )
                        }
                    }

                    if (activePlayTitle.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = activeChannelNum?.let { "#$it  $activePlayTitle" } ?: activePlayTitle,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (activePlayUrl.isNotEmpty()) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Tam Ekran",
                                    color = Color(0xFF00E5FF),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .background(Color(0xFF162236), RoundedCornerShape(6.dp))
                                        .border(1.dp, Color(0xFF263248), RoundedCornerShape(6.dp))
                                        .clickable { isFullScreen = true }
                                        .focusable()
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    if (epgSubtitle.isNotBlank()) {
                        Text(
                            text = epgSubtitle,
                            color = Color(0xFFFFD54F),
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        val currentSeriesTitle = activeSeriesTitle
        val seasonsList: List<Int> = episodesBySeason.keys.sorted()
        val seasonEpisodes: List<EpisodeItem> = episodesBySeason[selectedSeason].orEmpty()

        if (currentSeriesTitle != null && seasonsList.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xCC000000))
                    .clickable { activeSeriesTitle = null },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .width(560.dp)
                        .height(440.dp)
                        .background(Color(0xFF101828), RoundedCornerShape(10.dp))
                        .border(1.dp, Color(0xFF00E5FF), RoundedCornerShape(10.dp))
                        .clickable(enabled = false) {}
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = currentSeriesTitle,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "KAPAT",
                            color = Color(0xFF00E5FF),
                            modifier = Modifier
                                .clickable { activeSeriesTitle = null }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(seasonsList) { seasonNum: Int ->
                            val isSelected = seasonNum == selectedSeason
                            Box(
                                modifier = Modifier
                                    .background(
                                        if (isSelected) Color(0xFF1E3A5F) else Color(0xFF1A2436),
                                        RoundedCornerShape(6.dp)
                                    )
                                    .clickable { selectedSeason = seasonNum }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Sezon $seasonNum", color = Color.White, fontSize = 13.sp)
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(seasonEpisodes, key = { ep: EpisodeItem -> ep.id }) { ep: EpisodeItem ->
                            val episodeIdInt = ep.id.toIntOrNull() ?: 0
                            FocusRow(
                                title = "Bölüm ${ep.episodeNum}: ${ep.title.ifBlank { "Bölüm ${ep.episodeNum}" }}",
                                selected = false,
                                onClick = {
                                    val currentApi = api ?: return@FocusRow
                                    selectedEpisodeTitle = "$currentSeriesTitle - S${selectedSeason}E${ep.episodeNum}"
                                    selectedEpisodeUrl = currentApi.buildSeriesStreamUrl(episodeIdInt, ep.containerExtension)
                                    activeSeriesTitle = null
                                    isFullScreen = true
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyFilterNotice(
    hasQuery: Boolean,
    onClear: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = if (hasQuery) "Aramaya uygun yayın bulunamadı." else "Bu kategoride yayın yok.",
            color = Color(0xFFB0BEC5),
            fontSize = 13.sp
        )
        if (hasQuery) {
            Text(
                text = "Aramayı Temizle",
                color = Color(0xFF00E5FF),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(Color(0xFF162236), RoundedCornerShape(6.dp))
                    .clickable(onClick = onClear)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun FocusRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            .border(
                width = if (focused) 2.dp else 0.dp,
                color = if (focused) Color(0xFF00E5FF) else Color.Transparent,
                shape = RoundedCornerShape(6.dp)
            )
            .background(
                color = when {
                    focused -> Color(0xFF1E3A5F)
                    selected -> Color(0xFF1A2942)
                    else -> Color.Transparent
                },
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .focusable()
            .padding(horizontal = 12.dp, vertical = 11.dp)
    ) {
        Text(
            text = title,
            color = if (focused || selected) Color.White else Color(0xFFB0BEC5),
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
