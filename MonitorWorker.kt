package com.robloxleak.monitor.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.robloxleak.monitor.MainActivity
import com.robloxleak.monitor.data.DiscordWebhookNotifier
import com.robloxleak.monitor.data.RobloxApiClient
import com.robloxleak.monitor.data.SnapshotRepository
import com.robloxleak.monitor.domain.ChangeKind
import com.robloxleak.monitor.domain.CheckOutcome
import com.robloxleak.monitor.domain.FlagChange
import com.robloxleak.monitor.domain.FlagDiffer
import com.robloxleak.monitor.domain.MonitorException
import com.robloxleak.monitor.domain.PlatformSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

object MonitorExecutor {

    const val CHANNEL_ID = "roblox_leak_alerts"
    private const val WORK_NAME = "roblox_leak_periodic_check"
    private val checkMutex = Mutex()
    private val VERSION_BINARIES = listOf("WindowsPlayer", "WindowsStudio64", "MacPlayer")

    suspend fun runCheck(context: Context): CheckOutcome = withContext(Dispatchers.IO) {
        checkMutex.withLock {
            val repo = SnapshotRepository(context)
            val settings = repo.loadSettings()
            val api = RobloxApiClient()
            val now = System.currentTimeMillis()
            val muted = repo.loadMuted()

            val sources = PlatformSource.entries.filter { settings.enabledSources.contains(it.id) }
            var anyBaseline = false
            val detected = mutableListOf<FlagChange>()
            val errors = mutableListOf<String>()

            for (source in sources) {
                try {
                    val previous = repo.loadSnapshot(source)
                    val current = api.fetchSettings(source, settings.channel)
                    if (previous == null) {
                        anyBaseline = true
                    } else {
                        detected += FlagDiffer.compute(source, previous, current, now)
                    }
                    repo.saveSnapshot(source, current)
                } catch (e: MonitorException) {
                    errors += "${source.label}: ${e.message ?: "error de red"}"
                }
            }

            if (settings.trackClientVersions) {
                for (binary in VERSION_BINARIES) {
                    val currentVer = api.fetchClientVersion(binary, settings.channel) ?: continue
                    val prevVer = repo.loadClientVersion(binary)
                    if (prevVer != null && prevVer != currentVer) {
                        detected += FlagChange(
                            key = "ClientVersion_$binary",
                            kind = ChangeKind.MODIFIED,
                            source = if (binary == "MacPlayer") PlatformSource.MAC else PlatformSource.PC,
                            oldValue = prevVer,
                            newValue = currentVer,
                            timestampMillis = now
                        )
                    }
                    repo.saveClientVersion(binary, currentVer)
                }
            }

            val filtered = FlagDiffer.filterByKeywords(detected, settings.keywords)
                .filterNot { muted.contains(it.key) }

            repo.saveLastCheckMillis(now)

            if (filtered.isNotEmpty()) {
                repo.appendHistory(filtered)
                showGroupedNotification(context, filtered, now)
                if (settings.discordWebhookUrl.isNotBlank()) {
                    try {
                        DiscordWebhookNotifier().sendChanges(settings.discordWebhookUrl, filtered)
                    } catch (e: MonitorException) {
                        errors += e.message ?: "No se pudo notificar a Discord."
                    }
                }
            }

            CheckOutcome(
                isBaseline = anyBaseline && filtered.isEmpty(),
                changes = filtered,
                errors = errors,
                checkedAtMillis = now
            )
        }
    }

    fun syncSchedule(context: Context, enabled: Boolean, intervalMinutes: Int = 60) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(WORK_NAME)
            return
        }
        val safeMinutes = intervalMinutes.coerceAtLeast(15).toLong()
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<MonitorWorker>(safeMinutes, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        wm.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Alertas de FFlags de Roblox",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Notifica cuando Roblox agrega, modifica o elimina FFlags o versiones."
        }
        manager.createNotificationChannel(channel)
    }

    private fun showGroupedNotification(context: Context, changes: List<FlagChange>, nowMillis: Long) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val inbox = NotificationCompat.InboxStyle()
            .setBigContentTitle("${changes.size} cambio(s) en Roblox")
        changes.take(6).forEach { c ->
            val icon = when (c.kind) {
                ChangeKind.ADDED -> "+"
                ChangeKind.MODIFIED -> "~"
                ChangeKind.REMOVED -> "-"
            }
            val star = if (c.isImportant) "⭐ " else ""
            inbox.addLine("$star$icon [${c.source.label}] ${c.key}")
        }
        if (changes.size > 6) {
            inbox.setSummaryText("y ${changes.size - 6} cambio(s) más en la app")
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("${changes.size} cambio(s) nuevo(s) en Roblox")
            .setContentText(changes.first().key)
            .setStyle(inbox)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val notificationId = ((nowMillis / 1000L) % Int.MAX_VALUE).toInt().coerceAtLeast(1001)
        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }
}

class MonitorWorker(appContext: Context, params: WorkerParameters) :
    CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val outcome = MonitorExecutor.runCheck(applicationContext)
        return if (outcome.errors.isNotEmpty() && outcome.changes.isEmpty()) Result.retry() else Result.success()
    }
}
