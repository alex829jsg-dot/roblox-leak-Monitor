package com.robloxleak.monitor.data

import com.robloxleak.monitor.domain.MonitorException
import com.robloxleak.monitor.domain.PlatformSource
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class RobloxApiClient(
    private val timeoutMillis: Int = 15_000,
    private val maxRetries: Int = 2
) {
    fun fetchSettings(source: PlatformSource, channel: String = "live"): Map<String, String> {
        val endpoint = source.endpointUrl(channel)
        val raw = requestWithRetry(endpoint, source.label)
        return parseSettings(raw, source.label)
    }

    fun fetchClientVersion(binaryType: String, channel: String = "live"): String? {
        val base = "https://clientsettingscdn.roblox.com/v2/client-version/$binaryType"
        val url = if (channel.isBlank() || channel == "live") base else "$base/channel/$channel"
        return runCatching {
            val raw = requestWithRetry(url, binaryType)
            val json = JSONObject(raw)
            json.optString("clientVersionUpload").ifBlank { null }
        }.getOrNull()
    }

    private fun requestWithRetry(endpoint: String, label: String): String {
        var lastError: Throwable? = null
        val attempts = maxRetries + 1
        repeat(attempts) {
            try {
                return requestJson(endpoint)
            } catch (e: MonitorException) {
                throw e
            } catch (e: IOException) {
                lastError = e
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw MonitorException(
            message = "No se pudo conectar con Roblox ($label).",
            technicalDetail = lastError?.toString().orEmpty(),
            cause = lastError
        )
    }

    private fun requestJson(endpoint: String): String {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = timeoutMillis
            readTimeout = timeoutMillis
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "RobloxLeakMonitor-Android/1.2")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw MonitorException(
                    message = "Roblox devolvió HTTP $code.",
                    technicalDetail = "url=$endpoint status=$code"
                )
            }
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun parseSettings(raw: String, sourceLabel: String): Map<String, String> {
        val root = JSONObject(raw)
        val settingsObj = if (root.has("applicationSettings")) {
            root.optJSONObject("applicationSettings")
                ?: throw MonitorException(
                    message = "Formato inesperado en respuesta de $sourceLabel.",
                    technicalDetail = "applicationSettings no es un objeto JSON"
                )
        } else {
            root
        }

        val result = LinkedHashMap<String, String>(settingsObj.length())
        val keys = settingsObj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = settingsObj.opt(key)
            result[key] = if (value == null || value === JSONObject.NULL) "" else value.toString()
        }
        return result
    }
}
