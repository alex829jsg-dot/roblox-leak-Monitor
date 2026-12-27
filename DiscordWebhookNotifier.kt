package com.robloxleak.monitor.data

import com.robloxleak.monitor.domain.ChangeKind
import com.robloxleak.monitor.domain.FlagChange
import com.robloxleak.monitor.domain.MonitorException
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class DiscordWebhookNotifier(private val timeoutMillis: Int = 10_000) {

    fun validateUrl(rawUrl: String): String {
        val clean = rawUrl.trim()
        val allowed = clean.startsWith("https://discord.com/api/webhooks/") ||
            clean.startsWith("https://discordapp.com/api/webhooks/")
        if (!allowed) {
            throw MonitorException(
                message = "El webhook debe ser una URL válida de Discord (https://discord.com/api/webhooks/...).",
                technicalDetail = "webhook_host_invalido"
            )
        }
        return clean
    }

    fun sendTestMessage(webhookUrl: String) {
        val cleanUrl = validateUrl(webhookUrl)
        val embed = JSONObject()
            .put("title", "Roblox Leaks v1.2.0 conectado")
            .put("description", "Los embeds enriquecidos de Discord están activos y funcionando.")
            .put("color", 0x30D158)
            .put("footer", JSONObject().put("text", "Roblox Leaks Monitor"))
        postPayload(cleanUrl, JSONObject().put("embeds", JSONArray().put(embed)))
    }

    fun sendChanges(webhookUrl: String, changes: List<FlagChange>) {
        if (webhookUrl.isBlank() || changes.isEmpty()) return
        val cleanUrl = validateUrl(webhookUrl)
        val embeds = buildEmbeds(changes)
        postPayload(cleanUrl, JSONObject().put("embeds", embeds))
    }

    private fun buildEmbeds(changes: List<FlagChange>): JSONArray {
        val added = changes.filter { it.kind == ChangeKind.ADDED }
        val modified = changes.filter { it.kind == ChangeKind.MODIFIED }
        val removed = changes.filter { it.kind == ChangeKind.REMOVED }
        val array = JSONArray()

        if (added.isNotEmpty()) {
            array.put(makeGroupEmbed("Nuevas FFlags (${added.size})", 0x30D158, added))
        }
        if (modified.isNotEmpty()) {
            array.put(makeGroupEmbed("Modificadas (${modified.size})", 0xFFD60A, modified))
        }
        if (removed.isNotEmpty()) {
            array.put(makeGroupEmbed("Eliminadas (${removed.size})", 0xFF453A, removed))
        }
        return array
    }

    private fun makeGroupEmbed(title: String, color: Int, items: List<FlagChange>): JSONObject {
        val fields = JSONArray()
        for (item in items.take(8)) {
            val star = if (item.isImportant) "⭐ " else ""
            val valueText = when (item.kind) {
                ChangeKind.ADDED -> "`${truncate(item.newValue.orEmpty())}`"
                ChangeKind.REMOVED -> "antes `${truncate(item.oldValue.orEmpty())}`"
                ChangeKind.MODIFIED -> "`${truncate(item.oldValue.orEmpty())}` → `${truncate(item.newValue.orEmpty())}`"
            }
            fields.put(
                JSONObject()
                    .put("name", "$star[${item.source.label}] ${item.key}".take(250))
                    .put("value", valueText)
                    .put("inline", false)
            )
        }
        val extra = items.size - 8
        val embed = JSONObject()
            .put("title", title)
            .put("color", color)
            .put("fields", fields)
            .put("footer", JSONObject().put("text", "Roblox Leaks v1.2.0"))
        if (extra > 0) {
            embed.put("description", "... y $extra cambio(s) adicional(es) en la app.")
        }
        return embed
    }

    private fun postPayload(cleanUrl: String, json: JSONObject) {
        val payload = json.toString().toByteArray(Charsets.UTF_8)
        val conn = (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = timeoutMillis
            readTimeout = timeoutMillis
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("User-Agent", "RobloxLeakMonitor-Android/1.2")
        }
        try {
            conn.outputStream.use { it.write(payload) }
            val code = conn.responseCode
            if (code == 429) {
                throw MonitorException(
                    message = "Discord limitó temporalmente los mensajes (HTTP 429).",
                    technicalDetail = "discord_rate_limit"
                )
            }
            if (code !in 200..299) {
                throw MonitorException(
                    message = "Discord rechazó el embed (HTTP $code).",
                    technicalDetail = "discord_status=$code"
                )
            }
        } catch (e: IOException) {
            throw MonitorException(
                message = "No se pudo enviar el embed a Discord.",
                technicalDetail = e.toString(),
                cause = e
            )
        } finally {
            conn.disconnect()
        }
    }

    private fun truncate(raw: String, max: Int = 80): String {
        val clean = raw.replace("`", "'").replace("\n", " ")
        return if (clean.length <= max) clean else clean.take(max - 3) + "..."
    }
}
