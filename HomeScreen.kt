package com.robloxleak.monitor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robloxleak.monitor.domain.ChangeKind
import com.robloxleak.monitor.domain.DevForumPost
import com.robloxleak.monitor.domain.FlagChange
import com.robloxleak.monitor.ui.components.DevForumNewsCarousel
import com.robloxleak.monitor.ui.components.FlagChangeRow
import com.robloxleak.monitor.ui.theme.LeakPalette

enum class HomeFilter(val label: String) {
    ALL("Todas"),
    IMPORTANT("Top"),
    ADDED("Nuevas"),
    MODIFIED("Modificadas"),
    REMOVED("Eliminadas"),
    PC("PC"),
    ANDROID("Android")
}

@Composable
fun HomeScreen(
    changes: List<FlagChange>,
    news: List<DevForumPost>,
    allChangesCount: Int,
    selectedFilter: HomeFilter,
    onSelectFilter: (HomeFilter) -> Unit,
    errorBanner: String?,
    onOpenSettings: () -> Unit,
    onOpenDetail: (FlagChange) -> Unit,
    onOpenMenu: (FlagChange) -> Unit,
    onSwipeBookmark: (FlagChange) -> Unit,
    onSwipeMute: (FlagChange) -> Unit,
    onOpenNews: (DevForumPost) -> Unit
) {
    val addedCount = changes.count { it.kind == ChangeKind.ADDED }
    val modifiedCount = changes.count { it.kind == ChangeKind.MODIFIED }
    val removedCount = changes.count { it.kind == ChangeKind.REMOVED }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(LeakPalette.PureBlack).statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 180.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(20.dp))
                        .background(LeakPalette.AccentBlue.copy(alpha = 0.28f))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text("MONITOR '26", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape)
                        .background(LeakPalette.SurfaceCard)
                        .border(1.dp, LeakPalette.GlassBorder, CircleShape)
                        .clickable(onClick = onOpenSettings),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Ajustes", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(HomeFilter.entries) { filter ->
                    val active = filter == selectedFilter
                    Box(
                        modifier = Modifier.clip(RoundedCornerShape(14.dp))
                            .background(if (active) Color.White else LeakPalette.SurfaceCard)
                            .clickable { onSelectFilter(filter) }
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                    ) {
                        Text(filter.label, color = if (active) Color.Black else Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (!errorBanner.isNullOrBlank()) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(14.dp)).background(LeakPalette.RemovedRed.copy(alpha = 0.16f)).padding(12.dp)
                ) {
                    Text(errorBanner, color = LeakPalette.RemovedRed, fontSize = 12.sp)
                }
            }
        }

        item {
            Text(
                "Resumen", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 10.dp)
            )
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    SummaryHeroCard(
                        "CAMBIOS REGISTRADOS", "$allChangesCount",
                        "+$addedCount nuevas • ~$modifiedCount mod. • -$removedCount elim.",
                        listOf(Color(0xFF28205A), Color(0xFF121216))
                    )
                }
                item {
                    SummaryHeroCard(
                        "NUEVAS EN FILTRO", "$addedCount",
                        "Posibles funciones próximas en Roblox",
                        listOf(Color(0xFF0E3D2A), Color(0xFF121216))
                    )
                }
            }
        }

        item {
            DevForumNewsCarousel(posts = news, onOpenPost = onOpenNews)
        }

        item {
            Text(
                "Recientes", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 16.dp, top = 22.dp, bottom = 6.dp)
            )
        }

        if (changes.isEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Sin cambios todavía", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Toca el botón de actualizar abajo para guardar tu copia base o buscar FFlags nuevas.",
                        color = LeakPalette.TextSecondary, fontSize = 13.sp
                    )
                }
            }
        } else {
            items(changes, key = { "${it.stableId}:${it.timestampMillis}" }) { change ->
                FlagChangeRow(
                    change = change,
                    onOpenDetail = { onOpenDetail(change) },
                    onOpenMenu = { onOpenMenu(change) },
                    onSwipeBookmark = { onSwipeBookmark(change) },
                    onSwipeMute = { onSwipeMute(change) }
                )
            }
        }
    }
}

@Composable
private fun SummaryHeroCard(eyebrow: String, bigNumber: String, subtitle: String, gradientColors: List<Color>) {
    Column(
        modifier = Modifier.width(260.dp).clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(gradientColors))
            .border(1.dp, LeakPalette.GlassBorder, RoundedCornerShape(22.dp))
            .padding(18.dp)
    ) {
        Text(eyebrow, color = LeakPalette.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(10.dp))
        Text(bigNumber, color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, color = LeakPalette.TextSecondary, fontSize = 12.sp)
    }
}
