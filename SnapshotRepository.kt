package com.robloxleak.monitor.data

import android.content.Context
import com.robloxleak.monitor.domain.ChangeKind
import com.robloxleak.monitor.domain.DevForumPost
import com.robloxleak.monitor.domain.FlagChange
import com.robloxleak.monitor.domain.LiveFlagEntry
import com.robloxleak.monitor.domain.MonitorSettings
import com.robloxleak.monitor.domain.PlatformSource
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

class SnapshotRepository(context: Context) {

    private val prefs = context.getSharedPreferences("roblox_leak_prefs", Context.MODE_PRIVATE)
    private val snapshotDir = File(context.filesDir, "snapshots").apply { mkdirs() }
    private val historyFile = File(context.filesDir, "history.json")
    private val newsFile = File(context.filesDir, "news_cache.json")

    fun loadSnapshot(source: PlatformSource): Map<String, String>? {
        val gzFile = File(snapshotDir, "${source.id}.json.gz")
        val legacyFile = File(snapshotDir, "${source.id}.json")
        val raw = when {
            gzFile.exists() -> GZIPInputStream(gzFile.inputStream()).bufferedReader(Charsets.UTF_8).use { it.readText() }
            legacyFile.exists() -> legacyFile.readText(Charsets.UTF_8)
            else -> return null
        }
        val obj = JSONObject(raw)
        val map = LinkedHashMap<String, String>(obj.length())
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            map[k] = obj.optString(k, "")
        }
        return map
    }

    fun saveSnapshot(source: PlatformSource, data: Map<String, String>) {
        val obj = JSONObject()
        for ((k, v) in data) obj.put(k, v)
        val gzFile = File(snapshotDir, "${source.id}.json.gz")
        GZIPOutputStream(gzFile.outputStream()).bufferedWriter(Charsets.UTF_8).use {
            it.write(obj.toString())
        }
        val legacyFile = File(snapshotDir, "${source.id}.json")
        if (legacyFile.exists()) legacyFile.delete()
    }

    fun searchLiveSnapshots(query: String, sourceFilter: PlatformSource?, limit: Int = 80): List<LiveFlagEntry> {
        val q = query.trim().lowercase()
        val sources = if (sourceFilter != null) listOf(sourceFilter) else PlatformSource.entries
        val results = mutableListOf<LiveFlagEntry>()
        for (source in sources) {
            val map = runCatching { loadSnapshot(source) }.getOrNull() ?: continue
            for ((k, v) in map) {
                if (q.isEmpty() || k.lowercase().contains(q) || v.lowercase().contains(q)) {
                    results += LiveFlagEntry(key = k, value = v, source = source)
                    if (results.size >= limit) return results
                }
            }
        }
        return results
    }

    fun loadNews(): List<DevForumPost> {
        if (!newsFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(newsFile.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val tagsArr = o.optJSONArray("tags")
                    val tags = buildList {
                        if (tagsArr != null) {
                            for (j in 0 until tagsArr.length()) add(tagsArr.optString(j))
                        }
                    }
                    add(
                        DevForumPost(
                            id = o.optLong("id"),
                            title = o.optString("title"),
                            slug = o.optString("slug"),
                            publishedAt = o.optString("publishedAt"),
                            views = o.optInt("views"),
                            replies = o.optInt("replies"),
                            tags = tags
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveNews(posts: List<DevForumPost>) {
        val arr = JSONArray()
        posts.forEach { p ->
            val tagsArr = JSONArray().apply { p.tags.forEach { put(it) } }
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("title", p.title)
                    .put("slug", p.slug)
                    .put("publishedAt", p.publishedAt)
                    .put("views", p.views)
                    .put("replies", p.replies)
                    .put("tags", tagsArr)
            )
        }
        newsFile.writeText(arr.toString(), Charsets.UTF_8)
    }

    fun loadClientVersion(binaryType: String): String? = prefs.getString("ver_$binaryType", null)
    fun saveClientVersion(binaryType: String, version: String) {
        prefs.edit().putString("ver_$binaryType", version).apply()
    }

    fun loadHistory(): List<FlagChange> {
        if (!historyFile.exists()) return emptyList()
        val array = JSONArray(historyFile.readText(Charsets.UTF_8))
        val list = mutableListOf<FlagChange>()
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            val source = PlatformSource.entries.firstOrNull { it.id == o.optString("source") } ?: continue
            val kind = ChangeKind.entries.firstOrNull { it.name == o.optString("kind") } ?: continue
            list += FlagChange(
                key = o.optString("key"),
                kind = kind,
                source = source,
                oldValue = if (o.isNull("oldValue")) null else o.optString("oldValue"),
                newValue = if (o.isNull("newValue")) null else o.optString("newValue"),
                timestampMillis = o.optLong("timestampMillis")
            )
        }
        return list
    }

    fun appendHistory(newChanges: List<FlagChange>, maxItems: Int = 1000) {
        if (newChanges.isEmpty()) return
        val combined = (newChanges + loadHistory()).take(maxItems)
        val array = JSONArray()
        for (c in combined) {
            array.put(
                JSONObject()
                    .put("key", c.key)
                    .put("kind", c.kind.name)
                    .put("source", c.source.id)
                    .put("oldValue", c.oldValue ?: JSONObject.NULL)
                    .put("newValue", c.newValue ?: JSONObject.NULL)
                    .put("timestampMillis", c.timestampMillis)
            )
        }
        historyFile.writeText(array.toString(), Charsets.UTF_8)
    }

    fun loadSettings(): MonitorSettings {
        val kwRaw = prefs.getString("keywords", "").orEmpty()
        val keywords = kwRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val savedSources = prefs.getStringSet("enabled_sources", null)?.toSet()
        val fallbackSources = buildSet {
            if (prefs.getBoolean("monitor_pc", true)) add(PlatformSource.PC.id)
            if (prefs.getBoolean("monitor_android", true)) add(PlatformSource.ANDROID.id)
        }.ifEmpty { setOf(PlatformSource.PC.id, PlatformSource.ANDROID.id) }

        return MonitorSettings(
            autoCheckEnabled = prefs.getBoolean("auto_check", true),
            checkIntervalMinutes = prefs.getInt("check_interval_min", 60),
            channel = prefs.getString("channel", "live").orEmpty().ifBlank { "live" },
            trackClientVersions = prefs.getBoolean("track_versions", true),
            enabledSources = savedSources ?: fallbackSources,
            discordWebhookUrl = prefs.getString("discord_webhook", "").orEmpty(),
            keywords = keywords
        )
    }

    fun saveSettings(settings: MonitorSettings) {
        prefs.edit()
            .putBoolean("auto_check", settings.autoCheckEnabled)
            .putInt("check_interval_min", settings.checkIntervalMinutes)
            .putString("channel", settings.channel)
            .putBoolean("track_versions", settings.trackClientVersions)
            .putStringSet("enabled_sources", settings.enabledSources)
            .putString("discord_webhook", settings.discordWebhookUrl.trim())
            .putString("keywords", settings.keywords.joinToString(","))
            .apply()
    }

    fun loadLastCheckMillis(): Long = prefs.getLong("last_check_ms", 0L)
    fun saveLastCheckMillis(millis: Long) = prefs.edit().putLong("last_check_ms", millis).apply()

    fun loadBookmarks(): Set<String> = prefs.getStringSet("bookmarks", emptySet())?.toSet() ?: emptySet()
    fun toggleBookmark(flagKey: String): Set<String> {
        val next = loadBookmarks().toMutableSet()
        if (!next.add(flagKey)) next.remove(flagKey)
        prefs.edit().putStringSet("bookmarks", next).apply()
        return next
    }

    fun loadMuted(): Set<String> = prefs.getStringSet("muted", emptySet())?.toSet() ?: emptySet()
    fun muteFlag(flagKey: String): Set<String> {
        val next = loadMuted().toMutableSet().apply { add(flagKey) }
        prefs.edit().putStringSet("muted", next).apply()
        return next
    }
    fun unmuteFlag(flagKey: String): Set<String> {
        val next = loadMuted().toMutableSet().apply { remove(flagKey) }
        prefs.edit().putStringSet("muted", next).apply()
        return next
    }

    fun loadDismissedUpdateVersion(): String = prefs.getString("dismissed_update", "").orEmpty()
    fun saveDismissedUpdateVersion(version: String) = prefs.edit().putString("dismissed_update", version).apply()

    fun loadRecentSearches(): List<String> =
        prefs.getString("recent_searches", "").orEmpty().split("\n").filter { it.isNotBlank() }

    fun addRecentSearch(query: String): List<String> {
        val clean = query.trim()
        if (clean.isEmpty()) return loadRecentSearches()
        val next = (listOf(clean) + loadRecentSearches().filterNot { it.equals(clean, true) }).take(10)
        prefs.edit().putString("recent_searches", next.joinToString("\n")).apply()
        return next
    }

    fun clearRecentSearches() = prefs.edit().remove("recent_searches").apply()
}
