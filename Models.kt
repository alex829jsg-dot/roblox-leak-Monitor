package com.robloxleak.monitor.domain

enum class ChangeKind {
    ADDED,
    MODIFIED,
    REMOVED
}

enum class PlatformSource(val id: String, val label: String) {
    PC("PCDesktopClient", "PC"),
    ANDROID("AndroidApp", "Android"),
    STUDIO("PCStudioApp", "Studio"),
    MAC("MacDesktopClient", "Mac"),
    IOS("iOSApp", "iOS"),
    XBOX("XboxClient", "Xbox"),
    PLAYSTATION("PlayStationClient", "PS");

    fun endpointUrl(channel: String = "live"): String {
        val base = "https://clientsettingscdn.roblox.com/v2/settings/application/$id"
        return if (channel.isBlank() || channel == "live") base else "$base/bucket/$channel"
    }
}

val AVAILABLE_CHANNELS = listOf("live", "zcanary", "zbeta", "zlive", "zintegration")
val AVAILABLE_INTERVAL_MINUTES = listOf(15, 30, 60, 180, 360)

data class FlagChange(
    val key: String,
    val kind: ChangeKind,
    val source: PlatformSource,
    val oldValue: String?,
    val newValue: String?,
    val timestampMillis: Long
) {
    val stableId: String get() = "${source.id}:$key:${kind.name}"
    val isImportant: Boolean get() = FlagExplainer.isHighImpact(key)
    val isPublicText: Boolean get() = FlagExplainer.isPublicTextFlag(key)
}

data class LiveFlagEntry(
    val key: String,
    val value: String,
    val source: PlatformSource
)

data class DayActivity(
    val label: String,
    val count: Int
)

data class DevForumPost(
    val id: Long,
    val title: String,
    val slug: String,
    val publishedAt: String,
    val views: Int,
    val replies: Int,
    val tags: List<String>
) {
    val url: String get() = "https://devforum.roblox.com/t/$slug/$id"
}

data class MonitorSettings(
    val autoCheckEnabled: Boolean = true,
    val checkIntervalMinutes: Int = 60,
    val channel: String = "live",
    val trackClientVersions: Boolean = true,
    val enabledSources: Set<String> = setOf(PlatformSource.PC.id, PlatformSource.ANDROID.id),
    val discordWebhookUrl: String = "",
    val keywords: List<String> = emptyList()
)

data class CheckOutcome(
    val isBaseline: Boolean,
    val changes: List<FlagChange>,
    val errors: List<String>,
    val checkedAtMillis: Long
)

class MonitorException(
    message: String,
    val technicalDetail: String = "",
    cause: Throwable? = null
) : Exception(message, cause)
