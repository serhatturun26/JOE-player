package com.st.player.ui

import com.st.player.model.EpgListing

class EpgCacheHelper(
    private val maxEntries: Int = 200
) {
    private val cache = LinkedHashMap<Int, List<EpgListing>>(64, 0.75f, true)

    @Synchronized
    fun put(streamId: Int, listings: List<EpgListing>) {
        if (listings.isEmpty()) return
        cache[streamId] = listings.take(2)
        if (cache.size > maxEntries) {
            val eldestKey = cache.entries.firstOrNull()?.key
            if (eldestKey != null) cache.remove(eldestKey)
        }
    }

    @Synchronized
    fun get(streamId: Int): List<EpgListing> = cache[streamId].orEmpty()
}
