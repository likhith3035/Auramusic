package com.my.kizzy.rpc

internal object ArtworkCache {
    private const val MAX_ENTRIES = 256
    private val cache = object : LinkedHashMap<String, String>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean =
            size > MAX_ENTRIES
    }

    suspend fun getOrFetch(key: String, fetch: suspend () -> String?): String? {
        synchronized(cache) {
            cache[key]?.let { return it }
        }
        return fetch()?.also { resolved ->
            synchronized(cache) {
                cache[key] = resolved
            }
        }
    }
}
