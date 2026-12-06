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
