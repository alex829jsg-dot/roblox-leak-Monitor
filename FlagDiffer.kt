package com.robloxleak.monitor.domain

/** Lógica pura de comparación y filtrado de FFlags (sin dependencias de Android). */
object FlagDiffer {

    fun compute(
        source: PlatformSource,
        previous: Map<String, String>?,
        current: Map<String, String>,
        timestampMillis: Long
    ): List<FlagChange> {
        if (previous == null) return emptyList()

        val changes = mutableListOf<FlagChange>()

        for ((key, newVal) in current) {
            val oldVal = previous[key]
            if (oldVal == null) {
                changes += FlagChange(key, ChangeKind.ADDED, source, null, newVal, timestampMillis)
            } else if (oldVal != newVal) {
                changes += FlagChange(key, ChangeKind.MODIFIED, source, oldVal, newVal, timestampMillis)
            }
        }

        for ((key, oldVal) in previous) {
            if (!current.containsKey(key)) {
                changes += FlagChange(key, ChangeKind.REMOVED, source, oldVal, null, timestampMillis)
            }
        }

        return changes.sortedBy { it.key }
    }

    fun filterByKeywords(
        changes: List<FlagChange>,
        keywords: List<String>
    ): List<FlagChange> {
        val cleaned = keywords.map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) return changes
        return changes.filter { change ->
            val haystack = buildString {
                append(change.key)
                append(' ')
                append(change.oldValue.orEmpty())
                append(' ')
                append(change.newValue.orEmpty())
            }.lowercase()
            cleaned.any { haystack.contains(it) }
        }
    }
}
