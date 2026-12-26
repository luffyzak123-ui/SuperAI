package com.example.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private const val NEWS_STORE_TAG = "NewsBriefingStore"

class NewsBriefingStore(context: Context) {
    private val storeFile = File(context.applicationContext.filesDir, "superai_news_cache.json")
    private val mutex = Mutex()

    private val _caches = MutableStateFlow(loadFromDisk())
    val caches: StateFlow<Map<NewsCategory, NewsBriefingCache>> = _caches.asStateFlow()

    private fun loadFromDisk(): Map<NewsCategory, NewsBriefingCache> {
        if (!storeFile.exists()) return emptyMap()
        return try {
            val root = JSONObject(storeFile.readText())
            buildMap {
                NewsCategory.entries.forEach { cat ->
                    val obj = root.optJSONObject(cat.id) ?: return@forEach
                    val itemsArr = obj.optJSONArray("items") ?: JSONArray()
                    val items = buildList {
                        for (i in 0 until itemsArr.length()) {
                            val o = itemsArr.optJSONObject(i) ?: continue
                            val title = o.optString("title").trim()
                            val summary = o.optString("summary").trim()
                            if (title.isNotEmpty() && summary.isNotEmpty()) {
                                add(
                                    NewsHeadline(
                                        id = o.optString("id", "${cat.id}_$i"),
                                        title = title,
                                        summary = summary,
                                        dateLabel = o.optString("dateLabel", ""),
                                        sourceName = o.optString("sourceName", ""),
                                        sourceUrl = o.optString("sourceUrl", "")
                                    )
                                )
                            }
                        }
                    }
                    if (items.isNotEmpty()) {
                        put(
                            cat,
                            NewsBriefingCache(
                                category = cat,
                                items = items,
                                fetchedAtMillis = obj.optLong("fetchedAtMillis", 0L),
                                isLiveGrounded = obj.optBoolean("isLiveGrounded", false)
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(NEWS_STORE_TAG, "Failed to read cached news: ${e.message}")
            emptyMap()
        }
    }

    suspend fun saveBriefing(cache: NewsBriefingCache) {
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val updated = _caches.value + (cache.category to cache)
                val root = JSONObject()
                updated.forEach { (cat, entry) ->
                    val arr = JSONArray()
                    entry.items.forEach { item ->
                        arr.put(
                            JSONObject()
                                .put("id", item.id)
                                .put("title", item.title)
                                .put("summary", item.summary)
                                .put("dateLabel", item.dateLabel)
                                .put("sourceName", item.sourceName)
                                .put("sourceUrl", item.sourceUrl)
                        )
                    }
                    root.put(
                        cat.id,
                        JSONObject()
                            .put("fetchedAtMillis", entry.fetchedAtMillis)
                            .put("isLiveGrounded", entry.isLiveGrounded)
                            .put("items", arr)
                    )
                }
                GuestSessionManager.writeAtomic(storeFile, root.toString())
                _caches.value = updated
            }
        }
    }
}
