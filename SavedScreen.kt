package com.robloxleak.monitor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robloxleak.monitor.domain.DayActivity
import com.robloxleak.monitor.ui.theme.LeakPalette

private val KEYWORD_PRESETS = listOf(
    "Moderación" to listOf("ban", "appeal", "moderation", "secondchance"),
    "Voz / Chat" to listOf("voice", "chat", "mic"),
    "Avatares" to listOf("avatar", "layered", "bundle"),
    "Gráficos" to listOf("render", "shadow", "fps")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SavedScreen(
    bookmarks: Set<String>,
    mutedFlags: Set<String>,
    keywords: List<String>,
    activity: List<DayActivity>,
    totalChanges: Int,
    onRemoveBookmark: (String) -> Unit,
    onUnmuteFlag: (String) -> Unit,
    onAddKeyword: (String) -> Unit,
    onRemoveKeyword: (String) -> Unit
) {
    var keywordInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(LeakPalette.PureBlack)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Guardados", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF231B4A), Color(0xFF141418))))
                    .border(1.dp, LeakPalette.GlassBorder, RoundedCornerShape(22.dp))
                    .padding(20.dp)
            ) {
                Text("ACTIVIDAD (7 DÍAS)", color = LeakPalette.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(Modifier.height(6.dp))
                Text("$totalChanges cambios", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(14.dp))
                MiniBarChart(activity)
            }
        }

        item {
            Text("Filtros rápidos", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KEYWORD_PRESETS.forEach { (label, words) ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(LeakPalette.AccentBlue.copy(alpha = 0.22f))
                            .border(1.dp, LeakPalette.GlassBorder, RoundedCornerShape(16.dp))
                            .clickable { words.forEach(onAddKeyword) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text("+ $label", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item {
            Text("Palabras clave vigiladas", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = keywordInput,
                    onValueChange = { keywordInput = it },
                    placeholder = { Text("Ej. ban, appeal, secondchance", color = LeakPalette.TextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = LeakPalette.GlassBorder,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = LeakPalette.SurfaceCard,
                        unfocusedContainerColor = LeakPalette.SurfaceCard
                    ),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .clickable {
                            val clean = keywordInput.trim()
                            if (clean.isNotEmpty()) {
                                onAddKeyword(clean)
                                keywordInput = ""
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Añadir", tint = Color.Black)
                }
            }
            Spacer(Modifier.height(10.dp))
            if (keywords.isEmpty()) {
                Text("Sin filtros activos: recibirás avisos de cualquier cambio.", color = LeakPalette.TextSecondary, fontSize = 12.sp)
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    keywords.forEach { kw ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(LeakPalette.SurfaceCard)
                                .border(1.dp, LeakPalette.GlassBorder, RoundedCornerShape(18.dp))
                                .clickable { onRemoveKeyword(kw) }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(kw, color = Color.White, fontSize = 13.sp)
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Rounded.Close, contentDescription = "Quitar", tint = LeakPalette.TextSecondary, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }

        item {
            Text("FFlags favoritas", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        if (bookmarks.isEmpty()) {
            item {
                Text("Desliza a la derecha una fila en Inicio o usa ⋮ para guardarla.", color = LeakPalette.TextSecondary, fontSize = 13.sp)
            }
        } else {
            items(bookmarks.sorted()) { key ->
                SavedFlagRow(key = key, icon = { Icon(Icons.Rounded.Bookmark, null, tint = LeakPalette.AccentPurple) }) {
                    onRemoveBookmark(key)
                }
            }
        }

        if (mutedFlags.isNotEmpty()) {
            item {
                Text("Silenciadas (toca para restaurar)", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            items(mutedFlags.sorted()) { key ->
                SavedFlagRow(key = key, icon = { Icon(Icons.Rounded.VolumeUp, null, tint = LeakPalette.TextSecondary) }) {
                    onUnmuteFlag(key)
                }
            }
        }
    }
}

@Composable
private fun MiniBarChart(activity: List<DayActivity>) {
    val maxCount = (activity.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    Row(
        modifier = Modifier.fillMaxWidth().height(92.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        activity.forEach { day ->
            val ratio = (day.count.toFloat() / maxCount.toFloat()).coerceIn(0.08f, 1f)
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .height((64f * ratio).dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (day.count > 0) LeakPalette.AddedGreen else Color.White.copy(alpha = 0.14f))
                )
                Spacer(Modifier.height(6.dp))
                Text(day.label, color = LeakPalette.TextSecondary, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun SavedFlagRow(key: String, icon: @Composable () -> Unit, onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(LeakPalette.SurfaceCard)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Spacer(Modifier.width(12.dp))
        Text(key, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
        IconButton(onClick = onRemove) {
            Icon(Icons.Rounded.Close, contentDescription = "Quitar", tint = LeakPalette.TextSecondary)
        }
    }
}
