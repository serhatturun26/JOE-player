    val isLiveTab = activeTab == SectionTab.LIVE || activeTab == SectionTab.FAVORITES
    val mediaResumeKey = when (activeTab) {
        SectionTab.VOD -> "vod_$selectedVodTitle"
        SectionTab.SERIES -> "series_$selectedEpisodeTitle"
        else -> ""
    }
    val resumePositionMs = if (!isLiveTab) prefs.getPlaybackPosition(mediaResumeKey) else 0L

    if (isFullScreen && activePlayUrl.isNotEmpty()) {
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
            onSelectChannelNumber = { selectChannelByNumber(it) },
            onExitFullScreen = { isFullScreen = false }
        )
        return
    }
