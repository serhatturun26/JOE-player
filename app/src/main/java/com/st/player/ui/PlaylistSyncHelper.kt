package com.st.player.ui

import com.st.player.model.EpgListing
import com.st.player.network.M3uEntry

object PlaylistSyncHelper {
    fun buildM3uGroups(
        entries: List<M3uEntry>,
        favorites: Set<String>
    ): List<String> {
        val base = listOf("Tümü") + entries
            .map { it.group.ifBlank { "Genel" } }
            .distinct()
            .sorted()
        return if (favorites.isNotEmpty()) base + "Favoriler" else base
    }

    fun filterM3uEntries(
        entries: List<M3uEntry>,
        selectedGroup: String,
        query: String,
        favorites: Set<String>
    ): List<M3uEntry> {
        val q = query.trim().lowercase()
        return entries
            .filter { entry ->
                when (selectedGroup) {
                    "Tümü" -> true
                    "Favoriler" -> favorites.contains(entry.url)
                    else -> entry.group.ifBlank { "Genel" } == selectedGroup
                }
            }
            .filter { entry ->
                q.isEmpty() ||
                    entry.name.lowercase().contains(q) ||
                    entry.group.lowercase().contains(q)
            }
    }

    fun reconcileSelectedM3u(
        visibleEntries: List<M3uEntry>,
        current: M3uEntry?
    ): M3uEntry? {
        if (visibleEntries.isEmpty()) return null
        return current?.let { cur -> visibleEntries.firstOrNull { it.url == cur.url } }
            ?: visibleEntries.first()
    }

    fun formatEpgSubtitle(
        isM3u: Boolean,
        group: String?,
        epg: List<EpgListing>,
        decoder: (String?) -> String
    ): String {
        if (isM3u) {
            return group?.takeIf { it.isNotBlank() }?.let { "Grup: $it" }.orEmpty()
        }
        val nowTitle = decoder(epg.firstOrNull()?.title)
        val nextTitle = decoder(epg.getOrNull(1)?.title)
        return when {
            nowTitle.isNotEmpty() && nextTitle.isNotEmpty() -> "Şimdi: $nowTitle  |  Sonraki: $nextTitle"
            nowTitle.isNotEmpty() -> "Şimdi: $nowTitle"
            else -> ""
        }
    }
}
