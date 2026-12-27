package com.robloxleak.monitor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robloxleak.monitor.domain.FlagChange
import com.robloxleak.monitor.domain.LiveFlagEntry
import com.robloxleak.monitor.domain.PlatformSource
import com.robloxleak.monitor.ui.components.FlagChangeRow
import com.robloxleak.monitor.ui.theme.LeakPalette

enum class SearchScope(val label: String, val source: PlatformSource?) {
    ALL("Todas", null),
    PC("PC", PlatformSource.PC),
    ANDROID("Android", PlatformSource.ANDROID)
}

enum class SearchMode(val label: String) {
    HISTORY("Historial"),
    LIVE("Snapshot vivo")
}

@Composable
fun SearchScreen(
    query: String,
    scope: SearchScope,
    mode: SearchMode,
    results: List<FlagChange>,
    liveResults: List<LiveFlagEntry>,
    recentSearches: List<String>,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: (String) -> Unit,
    onScopeChange: (SearchScope) -> Unit,
    onModeChange: (SearchMode) -> Unit,
    onClearHistory: () -> Unit,
    onOpenDetail: (FlagChange) -> Unit,
    onOpenMenu: (FlagChange) -> Unit,
    onCopyKey: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LeakPalette.PureBlack)
            .statusBarsPadding()
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = {
                Text(
                    if (mode == SearchMode.LIVE) "Buscar en todo el snapshot actual..." else "Buscar en cambios recientes...",
                    color = LeakPalette.TextMuted
                )
            },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = LeakPalette.TextSecondary) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Limpiar", tint = Color.White)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(26.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = LeakPalette.SurfaceCard,
                unfocusedContainerColor = LeakPalette.SurfaceCard,
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )

        SegmentedPillRow(
            options = SearchMode.entries.map { it.label },
            selectedIndex = SearchMode.entries.indexOf(mode),
            onSelect = { onModeChange(SearchMode.entries[it]) },
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(8.dp))
        SegmentedPillRow(
            options = SearchScope.entries.map { it.label },
            selectedIndex = SearchScope.entries.indexOf(scope),
            onSelect = { onScopeChange(SearchScope.entries[it]) },
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(10.dp))

        LazyColumn(contentPadding = PaddingValues(bottom = 180.dp)) {
            if (mode == SearchMode.LIVE) {
                items(liveResults, key = { "${it.source.id}:${it.key}" }) { entry ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onCopyKey(entry.key) }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(entry.key, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${entry.source.label} • ${entry.value}", color = LeakPalette.TextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else if (query.isBlank() && recentSearches.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Búsquedas recientes", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text("Borrar", color = LeakPalette.TextSecondary, fontSize = 13.sp, modifier = Modifier.clickable(onClick = onClearHistory))
                    }
                }
                items(recentSearches) { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onSubmitQuery(item) }.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item, color = Color.White, fontSize = 14.sp)
                    }
                }
            } else {
                items(results, key = { "${it.stableId}:${it.timestampMillis}" }) { change ->
                    FlagChangeRow(
                        change = change,
                        onOpenDetail = {
                            if (query.isNotBlank()) onSubmitQuery(query)
                            onOpenDetail(change)
                        },
                        onOpenMenu = { onOpenMenu(change) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SegmentedPillRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(LeakPalette.SurfaceDark)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val active = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (active) LeakPalette.PillActive else Color.Transparent)
                    .clickable { onSelect(idx) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (active) Color.White else LeakPalette.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}
