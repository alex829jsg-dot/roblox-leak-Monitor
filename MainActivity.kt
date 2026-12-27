package com.robloxleak.monitor

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.robloxleak.monitor.ui.components.AppTab
import com.robloxleak.monitor.ui.components.FloatingBottomChrome
import com.robloxleak.monitor.ui.screens.FlagDetailSheet
import com.robloxleak.monitor.ui.screens.FlagMenuSheet
import com.robloxleak.monitor.ui.screens.HomeScreen
import com.robloxleak.monitor.ui.screens.SavedScreen
import com.robloxleak.monitor.ui.screens.SearchScreen
import com.robloxleak.monitor.ui.screens.SettingsSheet
import com.robloxleak.monitor.ui.screens.UpdateDialog
import com.robloxleak.monitor.ui.theme.LeakPalette
import com.robloxleak.monitor.ui.theme.RobloxLeakTheme
import com.robloxleak.monitor.worker.MonitorExecutor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        MonitorExecutor.ensureChannel(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            RobloxLeakTheme {
                val state by vm.state.collectAsState()
                val lastLabel = if (state.lastCheckMillis == 0L) {
                    "Sin revisar aún"
                } else {
                    val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
                    "Última revisión: ${fmt.format(Date(state.lastCheckMillis))}"
                }

                Box(modifier = Modifier.fillMaxSize().background(LeakPalette.PureBlack)) {
                    when (state.tab) {
                        AppTab.HOME -> HomeScreen(
                            changes = vm.filteredHomeChanges(state),
                            news = state.news,
                            allChangesCount = state.history.size,
                            selectedFilter = state.homeFilter,
                            onSelectFilter = vm::selectHomeFilter,
                            errorBanner = state.errorBanner,
                            onOpenSettings = { vm.setShowSettings(true) },
                            onOpenDetail = { vm.setDetailTarget(it) },
                            onOpenMenu = { vm.setMenuTarget(it) },
                            onSwipeBookmark = { vm.toggleBookmark(it.key) },
                            onSwipeMute = { vm.muteFlag(it.key) },
                            onOpenNews = vm::openNewsPost
                        )

                        AppTab.SAVED -> SavedScreen(
                            bookmarks = state.bookmarks,
                            mutedFlags = state.muted,
                            keywords = state.settings.keywords,
                            activity = vm.activity7Days(state),
                            totalChanges = state.history.size,
                            onRemoveBookmark = vm::toggleBookmark,
                            onUnmuteFlag = vm::unmuteFlag,
                            onAddKeyword = vm::addKeyword,
                            onRemoveKeyword = vm::removeKeyword
                        )

                        AppTab.SEARCH -> SearchScreen(
                            query = state.searchQuery,
                            scope = state.searchScope,
                            mode = state.searchMode,
                            results = vm.filteredSearchChanges(state),
                            liveResults = state.liveResults,
                            recentSearches = state.recentSearches,
                            onQueryChange = vm::setSearchQuery,
                            onSubmitQuery = vm::submitSearch,
                            onScopeChange = vm::setSearchScope,
                            onModeChange = vm::setSearchMode,
                            onClearHistory = vm::clearRecentSearches,
                            onOpenDetail = { vm.setDetailTarget(it) },
                            onOpenMenu = { vm.setMenuTarget(it) },
                            onCopyKey = vm::copyFlagName
                        )
                    }

                    FloatingBottomChrome(
                        selectedTab = state.tab,
                        onSelectTab = vm::selectTab,
                        lastCheckLabel = lastLabel,
                        statusSubtitle = state.statusMessage,
                        isRefreshing = state.isRefreshing,
                        onRefreshClick = vm::refreshNow,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )

                    if (state.showSettings) {
                        SettingsSheet(
                            current = state.settings,
                            currentVersion = vm.appVersionName,
                            onDismiss = { vm.setShowSettings(false) },
                            onSave = vm::saveSettings,
                            onTestDiscord = vm::testDiscordWebhook,
                            onCheckUpdates = { vm.checkForUpdates(manual = true) },
                            onOpenBatterySettings = vm::openBatterySettings
                        )
                    }

                    state.menuTarget?.let { target ->
                        FlagMenuSheet(
                            change = target,
                            isBookmarked = state.bookmarks.contains(target.key),
                            onDismiss = { vm.setMenuTarget(null) },
                            onBookmark = { vm.toggleBookmark(target.key) },
                            onCopy = { vm.copyFlagName(target.key) },
                            onShare = { vm.shareChange(target) },
                            onDetail = { vm.setDetailTarget(target) },
                            onMute = { vm.muteFlag(target.key) }
                        )
                    }

                    state.detailTarget?.let { detail ->
                        FlagDetailSheet(change = detail, onDismiss = { vm.setDetailTarget(null) })
                    }

                    state.availableUpdate?.let { release ->
                        UpdateDialog(
                            release = release,
                            isDownloading = state.isDownloadingUpdate,
                            downloadProgress = state.updateDownloadProgress,
                            statusNote = state.updateStatusNote,
                            onDownloadNow = vm::downloadAndInstallUpdate,
                            onRemindLater = vm::dismissUpdate
                        )
                    }
                }
            }
        }
    }
}
