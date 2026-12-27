package com.robloxleak.monitor.data

import com.robloxleak.monitor.domain.DevForumPost
import com.robloxleak.monitor.domain.MonitorException
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class DevForumNewsClient {

    fun fetchAnnouncements(limit: Int = 15): List<DevForumPost> {
        val conn = (URL(ANNOUNCEMENTS_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "RobloxLeaksMonitor/1.3.0")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw MonitorException(
                    message = "No se pudieron cargar anuncios del DevForum (HTTP $code).",
                    technicalDetail = "GET $ANNOUNCEMENTS_URL -> HTTP $code"
                )
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            return parseTopics(body, limit)
        } catch (e: MonitorException) {
            throw e
        } catch (e: Exception) {
            throw MonitorException(
                message = "Error al conectar con el DevForum de Roblox.",
                technicalDetail = e.message.orEmpty(),
                cause = e
            )
        } finally {
            conn.disconnect()
        }
    }

    private fun parseTopics(rawJson: String, limit: Int): List<DevForumPost> {
        val topicList = JSONObject(rawJson).optJSONObject("topic_list") ?: return emptyList()
        val topics = topicList.optJSONArray("topics") ?: return emptyList()
        val results = mutableListOf<DevForumPost>()

        for (i in 0 until topics.length()) {
            val t = topics.optJSONObject(i) ?: continue
            val pinned = t.optBoolean("pinned", false)
            val title = t.optString("title", "").trim()
            if (pinned || title.isBlank() || title.startsWith("About the Announcements", ignoreCase = true)) {
                continue
            }
            val id = t.optLong("id", 0L)
            val slug = t.optString("slug", "").ifBlank { "topic" }
            if (id <= 0L) continue

            val tagsJson = t.optJSONArray("tags")
            val tags = buildList {
                if (tagsJson != null) {
                    for (j in 0 until tagsJson.length()) {
                        val tag = tagsJson.optString(j).trim()
                        if (tag.isNotEmpty()) add(tag)
                    }
                }
            }
            results += DevForumPost(
                id = id,
                title = title,
                slug = slug,
                publishedAt = t.optString("created_at", "").ifBlank { t.optString("last_posted_at", "") },
                views = t.optInt("views", 0),
                replies = t.optInt("reply_count", (t.optInt("posts_count", 1) - 1).coerceAtLeast(0)),
                tags = tags.take(3)
            )
            if (results.size >= limit) break
        }
        return results
    }

    companion object {
        private const val ANNOUNCEMENTS_URL = "https://devforum.roblox.com/c/updates/announcements/36.json"
    }
}
