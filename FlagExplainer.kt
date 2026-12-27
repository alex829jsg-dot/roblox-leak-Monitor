package com.robloxleak.monitor.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Explica prefijos/sufijos, detecta flags de alto impacto y arma actividad de 7 días. */
object FlagExplainer {

    data class Explanation(val badge: String, val detail: String)

    private val HIGH_IMPACT_WORDS = listOf(
        "ban", "appeal", "moderation", "secondchance", "unban",
        "robux", "payment", "voice", "safety", "event", "ai"
    )

    private val TEXT_KEYWORDS = listOf(
        "string", "message", "text", "label", "title", "prompt", "localization"
    )

    fun isHighImpact(flagKey: String): Boolean {
        val lower = flagKey.lowercase()
        return HIGH_IMPACT_WORDS.any { lower.contains(it) }
    }

    fun isPublicTextFlag(flagKey: String): Boolean {
        val lower = flagKey.lowercase()
        return flagKey.startsWith("FString") ||
            flagKey.startsWith("DFString") ||
            TEXT_KEYWORDS.any { lower.contains(it) }
    }

    fun explain(flagKey: String): List<Explanation> {
        val items = mutableListOf<Explanation>()

        when {
            flagKey.startsWith("DFFlag") -> items += Explanation("DFFlag", "Interruptor dinámico: Roblox puede cambiarlo en caliente sin reiniciar.")
            flagKey.startsWith("SFFlag") -> items += Explanation("SFFlag", "Interruptor del servidor que se sincroniza con todos los clientes.")
            flagKey.startsWith("FFlag") -> items += Explanation("FFlag", "Interruptor fijo (sí/no) cargado al iniciar Roblox.")
            flagKey.startsWith("DFInt") || flagKey.startsWith("FInt") -> items += Explanation("Int", "Parámetro numérico (límites, tiempos, porcentajes o tamaños).")
            flagKey.startsWith("DFString") || flagKey.startsWith("FString") -> items += Explanation("String", "Texto público (mensajes, títulos, URLs o reglas internas).")
            flagKey.startsWith("FLog") -> items += Explanation("FLog", "Nivel de registro interno para depuración.")
        }

        if (isHighImpact(flagKey)) {
            items += Explanation("DESTACADA", "Contiene palabras clave de alto impacto (moderación, seguridad, pagos, voz o eventos).")
        }
        if (flagKey.endsWith("_IXP")) {
            items += Explanation("IXP", "Prueba A/B: solo afecta a ciertos usuarios seleccionados por experimento.")
        }
        if (flagKey.endsWith("_Staged")) {
            items += Explanation("Staged", "Despliegue gradual por fases y fechas programadas.")
        }
        if (flagKey.endsWith("_PlaceFilter")) {
            items += Explanation("PlaceFilter", "Regla limitada solo a lugares (juegos) específicos.")
        }
        if (flagKey.endsWith("_UniverseFilter")) {
            items += Explanation("UniverseFilter", "Regla limitada a experiencias (universos) específicos.")
        }
        if (flagKey.endsWith("_DataCenterFilter")) {
            items += Explanation("DataCenter", "Aplicada solo en ciertos centros de datos de Roblox.")
        }
        return items
    }

    fun formatRelativeTime(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        if (timestampMillis <= 0L) return ""
        val diffSeconds = ((nowMillis - timestampMillis) / 1000L).coerceAtLeast(0L)
        return when {
            diffSeconds < 60L -> "ahora"
            diffSeconds < 3600L -> "hace ${diffSeconds / 60L} min"
            diffSeconds < 86400L -> "hace ${diffSeconds / 3600L} h"
            else -> "hace ${diffSeconds / 86400L} d"
        }
    }

    fun build7DayActivity(history: List<FlagChange>, nowMillis: Long = System.currentTimeMillis()): List<DayActivity> {
        val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val labelFmt = SimpleDateFormat("E", Locale.forLanguageTag("es"))
        val countsByDay = history.groupingBy { dayFmt.format(Date(it.timestampMillis)) }.eachCount()

        val result = mutableListOf<DayActivity>()
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        cal.add(Calendar.DAY_OF_YEAR, -6)
        repeat(7) {
            val key = dayFmt.format(cal.time)
            val label = labelFmt.format(cal.time).replace(".", "").take(3).uppercase()
            result += DayActivity(label = label, count = countsByDay[key] ?: 0)
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return result
    }
}
