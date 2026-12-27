package com.robloxleak.monitor

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.robloxleak.monitor.data.*
import com.robloxleak.monitor.domain.*
import com.robloxleak.monitor.ui.components.AppTab
import com.robloxleak.monitor.ui.screens.HomeFilter
import com.robloxleak.monitor.ui.screens.SearchMode
import com.robloxleak.monitor.ui.screens.SearchScope
import com.robloxleak.monitor.worker.MonitorExecutor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MainUiState(
    val tab: AppTab = AppTab.HOME,
    val homeFilter: HomeFilter = HomeFilter.ALL,
    val searchQuery: String = "",
    val searchScope: SearchScope = SearchScope.ALL,
    val searchMode: SearchMode = SearchMode.HISTORY,
    val liveResults: List<LiveFlagEntry> = emptyList(),
    val history: List<FlagChange> = emptyList(),
    val news: List<DevForumPost> = emptyList(),
    val bookmarks: Set<String> = emptySet(),
    val muted: Set<String> = emptySet(),
    val recentSearches: List<String> = emptyList(),
    val settings: MonitorSettings = MonitorSettings(),
    val lastCheckMillis: Long = 0L,
    val isRefreshing: Boolean = false,
    val statusMessage: String = "Listo para revisar FFlags",
    val errorBanner: String? = null,
    val showSettings: Boolean = false,
    val menuTarget: FlagChange? = null,
    val detailTarget: FlagChange? = null,
    val availableUpdate: ReleaseInfo? = null,
    val isDownloadingUpdate: Boolean = false,
    val updateDownloadProgress: Float = 0f,
    val updateStatusNote: String? = null
)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = SnapshotRepository(app)
    private val newsClient = DevForumNewsClient()
    private val _state = MutableStateFlow(MainUiState())
    val state: StateFlow<MainUiState> = _state.asStateFlow()
    private var liveSearchJob: Job? = null

    val appVersionName: String = runCatching {
        app.packageManager.getPackageInfo(app.packageName, 0).versionName ?: "1.3.0"
    }.getOrDefault("1.3.0")

    init {
        val loadedSettings = repo.loadSettings()
        _state.value = MainUiState(
            history = repo.loadHistory(),
            news = repo.loadNews(),
            bookmarks = repo.loadBookmarks(),
            muted = repo.loadMuted(),
            recentSearches = repo.loadRecentSearches(),
            settings = loadedSettings,
            lastCheckMillis = repo.loadLastCheckMillis()
        )
        MonitorExecutor.syncSchedule(app, loadedSettings.autoCheckEnabled, loadedSettings.checkIntervalMinutes)
        refreshNews()
        checkForUpdates(manual = false)
    }

    fun selectTab(tab: AppTab) = _state.update { it.copy(tab = tab) }
    fun selectHomeFilter(filter: HomeFilter) = _state.update { it.copy(homeFilter = filter) }
    fun setShowSettings(visible: Boolean) = _state.update { it.copy(showSettings = visible) }
    fun setMenuTarget(target: FlagChange?) = _state.update { it.copy(menuTarget = target) }
    fun setDetailTarget(target: FlagChange?) = _state.update { it.copy(detailTarget = target) }

    fun setSearchQuery(query: String) { _state.update { it.copy(searchQuery = query) }; refreshLiveSearchIfActive() }

    fun setSearchScope(scope: SearchScope) { _state.update { it.copy(searchScope = scope) }; refreshLiveSearchIfActive() }

    fun setSearchMode(mode: SearchMode) { _state.update { it.copy(searchMode = mode) }; refreshLiveSearchIfActive() }

    private fun refreshLiveSearchIfActive() {
        val current = _state.value
        if (current.searchMode != SearchMode.LIVE) return
        liveSearchJob?.cancel()
        liveSearchJob = viewModelScope.launch {
            val entries = withContext(Dispatchers.IO) {
                repo.searchLiveSnapshots(current.searchQuery, current.searchScope.source)
            }
            _state.update { it.copy(liveResults = entries) }
        }
    }

    fun refreshNews() {
        viewModelScope.launch {
            val posts = withContext(Dispatchers.IO) {
                runCatching { newsClient.fetchAnnouncements() }.getOrNull()
            } ?: return@launch
            repo.saveNews(posts)
            _state.update { it.copy(news = posts) }
        }
    }

    fun openNewsPost(post: DevForumPost) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(post.url)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching { getApplication<Application>().startActivity(intent) }
    }

    fun submitSearch(query: String) {
        val updated = repo.addRecentSearch(query)
        _state.update { it.copy(searchQuery = query, recentSearches = updated) }
        refreshLiveSearchIfActive()
    }

    fun clearRecentSearches() {
        repo.clearRecentSearches()
        _state.update { it.copy(recentSearches = emptyList()) }
    }

    fun toggleBookmark(flagKey: String) {
        val next = repo.toggleBookmark(flagKey)
        val note = if (next.contains(flagKey)) "Guardada en favoritos" else "Quitada de favoritos"
        _state.update { it.copy(bookmarks = next, statusMessage = note) }
    }

    fun muteFlag(flagKey: String) = _state.update {
        it.copy(muted = repo.muteFlag(flagKey), statusMessage = "Silenciada: $flagKey")
    }

    fun unmuteFlag(flagKey: String) = _state.update { it.copy(muted = repo.unmuteFlag(flagKey)) }

    fun addKeyword(keyword: String) {
        val current = _state.value.settings
        if (current.keywords.any { it.equals(keyword, ignoreCase = true) }) return
        saveSettings(current.copy(keywords = current.keywords + keyword))
    }

    fun removeKeyword(keyword: String) {
        val current = _state.value.settings
        saveSettings(current.copy(keywords = current.keywords.filterNot { it == keyword }))
    }

    fun saveSettings(next: MonitorSettings) {
        repo.saveSettings(next)
        MonitorExecutor.syncSchedule(getApplication(), next.autoCheckEnabled, next.checkIntervalMinutes)
        _state.update { it.copy(settings = next, statusMessage = "Ajustes guardados") }
    }

    fun testDiscordWebhook(url: String) {
        _state.update { it.copy(statusMessage = "Probando webhook de Discord...", errorBanner = null) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { DiscordWebhookNotifier().sendTestMessage(url) } }
            result.onSuccess {
                _state.update { it.copy(statusMessage = "Discord conectado correctamente") }
            }.onFailure { err ->
                _state.update { it.copy(errorBanner = err.message ?: "Error al probar Discord") }
            }
        }
    }

    fun openBatterySettings() {
        val app = getApplication<Application>()
        val direct = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
        val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", app.packageName, null)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching { app.startActivity(direct) }.onFailure { runCatching { app.startActivity(fallback) } }
    }

    fun checkForUpdates(manual: Boolean) {
        if (manual) _state.update { it.copy(statusMessage = "Buscando actualizaciones...") }
        viewModelScope.launch {
            val release = withContext(Dispatchers.IO) { AppUpdater.checkForUpdate(appVersionName) }
            val dismissed = repo.loadDismissedUpdateVersion()
            if (release != null && (manual || release.versionName != dismissed)) {
                _state.update { it.copy(availableUpdate = release, updateStatusNote = null, updateDownloadProgress = 0f) }
            } else if (manual) {
                _state.update { it.copy(statusMessage = "Tienes la última versión (v$appVersionName)") }
            }
        }
    }

    fun dismissUpdate() {
        _state.value.availableUpdate?.let { repo.saveDismissedUpdateVersion(it.versionName) }
        _state.update { it.copy(availableUpdate = null, isDownloadingUpdate = false, updateStatusNote = null) }
    }

    fun downloadAndInstallUpdate() {
        val release = _state.value.availableUpdate ?: return
        if (_state.value.isDownloadingUpdate) return
        _state.update { it.copy(isDownloadingUpdate = true, updateDownloadProgress = 0f, updateStatusNote = null) }
        viewModelScope.launch {
            try {
                val apkFile = withContext(Dispatchers.IO) {
                    AppUpdater.downloadApk(getApplication(), release) { progress ->
                        _state.update { it.copy(updateDownloadProgress = progress) }
                    }
                }
                val launched = AppUpdater.launchInstaller(getApplication(), apkFile)
                val note = if (launched) "Confirma 'Actualizar' en el cuadro de Android."
                else "Activa 'Instalar apps desconocidas' y vuelve a tocar Descargar ahora."
                _state.update { it.copy(isDownloadingUpdate = false, updateStatusNote = note) }
            } catch (e: MonitorException) {
                _state.update { it.copy(isDownloadingUpdate = false, updateStatusNote = e.message) }
            } catch (_: Exception) {
                _state.update { it.copy(isDownloadingUpdate = false, updateStatusNote = "Error al descargar la actualización.") }
            }
        }
    }

    fun refreshNow() {
        if (_state.value.isRefreshing) return
        _state.update { it.copy(isRefreshing = true, errorBanner = null, statusMessage = "Consultando Roblox...") }
        refreshNews()
        viewModelScope.launch {
            val outcome = MonitorExecutor.runCheck(getApplication())
            val msg = when {
                outcome.isBaseline -> "Copia base guardada"
                outcome.changes.isNotEmpty() -> "${outcome.changes.size} cambio(s) nuevo(s)"
                outcome.errors.isNotEmpty() -> "Revisión con errores"
                else -> "Sin cambios nuevos"
            }
            _state.update {
                it.copy(
                    isRefreshing = false,
                    history = repo.loadHistory(),
                    lastCheckMillis = outcome.checkedAtMillis,
                    statusMessage = msg,
                    errorBanner = outcome.errors.joinToString("\n").ifBlank { null }
                )
            }
            refreshLiveSearchIfActive()
        }
    }

    fun activity7Days(s: MainUiState): List<DayActivity> = FlagExplainer.build7DayActivity(s.history)

    fun filteredHomeChanges(s: MainUiState): List<FlagChange> = s.history
        .filterNot { s.muted.contains(it.key) }
        .filter { change ->
            when (s.homeFilter) {
                HomeFilter.ALL -> true
                HomeFilter.IMPORTANT -> change.isImportant
                HomeFilter.ADDED -> change.kind == ChangeKind.ADDED
                HomeFilter.MODIFIED -> change.kind == ChangeKind.MODIFIED
                HomeFilter.REMOVED -> change.kind == ChangeKind.REMOVED
                HomeFilter.PC -> change.source == PlatformSource.PC
                HomeFilter.ANDROID -> change.source == PlatformSource.ANDROID
            }
        }

    fun filteredSearchChanges(s: MainUiState): List<FlagChange> {
        val q = s.searchQuery.trim().lowercase()
        return s.history
            .filterNot { s.muted.contains(it.key) }
            .filter { s.searchScope.source == null || it.source == s.searchScope.source }
            .filter {
                q.isEmpty() || it.key.lowercase().contains(q) ||
                    it.oldValue.orEmpty().lowercase().contains(q) ||
                    it.newValue.orEmpty().lowercase().contains(q)
            }
    }

    fun copyFlagName(key: String) {
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("FFlag", key))
        _state.update { it.copy(statusMessage = "Copiado: $key") }
    }

    fun shareChange(change: FlagChange) {
        val text = "[${change.source.label}] ${change.key}: ${change.oldValue ?: "∅"} -> ${change.newValue ?: "∅"}"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        getApplication<Application>().startActivity(
            Intent.createChooser(intent, "Compartir cambio").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
