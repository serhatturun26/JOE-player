package com.st.player.ui

import com.st.player.model.LiveStream
import com.st.player.network.M3uEntry

data class ChannelSelectionResult(
    val liveStream: LiveStream? = null,
    val m3uEntry: M3uEntry? = null,
    val errorMessage: String? = null
)

object ChannelSelectionHelper {
    fun selectLiveByNumber(
        streams: List<LiveStream>,
        number: Int
    ): ChannelSelectionResult {
        val match = streams.firstOrNull { it.num == number }
        return if (match != null) {
            ChannelSelectionResult(liveStream = match)
        } else {
            ChannelSelectionResult(errorMessage = "Kanal #$number bu listede bulunamadı.")
        }
    }

    fun selectM3uByNumber(
        entries: List<M3uEntry>,
        number: Int
    ): ChannelSelectionResult {
        val match = entries.firstOrNull { it.number == number }
        return if (match != null) {
            ChannelSelectionResult(m3uEntry = match)
        } else {
            ChannelSelectionResult(errorMessage = "Kanal #$number bu M3U listesinde bulunamadı.")
        }
    }

    fun nextLiveStream(
        streams: List<LiveStream>,
        current: LiveStream?,
        delta: Int
    ): LiveStream? {
        if (streams.isEmpty() || current == null) return null
        val index = streams.indexOfFirst { it.streamId == current.streamId }
        if (index == -1) return null
        val targetIndex = (index + delta + streams.size) % streams.size
        return streams[targetIndex]
    }

    fun nextM3uEntry(
        entries: List<M3uEntry>,
        current: M3uEntry?,
        delta: Int
    ): M3uEntry? {
        if (entries.isEmpty() || current == null) return null
        val index = entries.indexOfFirst { it.url == current.url }
        if (index == -1) return null
        val targetIndex = (index + delta + entries.size) % entries.size
        return entries[targetIndex]
    }
}
