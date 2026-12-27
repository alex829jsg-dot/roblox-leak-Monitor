package com.robloxleak.monitor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robloxleak.monitor.domain.*
import com.robloxleak.monitor.ui.theme.LeakPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlagMenuSheet(
    change: FlagChange,
    isBookmarked: Boolean,
    onDismiss: () -> Unit,
    onBookmark: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDetail: () -> Unit,
    onMute: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = LeakPalette.SurfaceCard) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)) {
            Text(change.key, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(change.source.label, color = LeakPalette.TextSecondary, fontSize = 12.sp)
            Spacer(Modifier.height(14.dp))
            SheetActionRow(Icons.Rounded.Bookmark, if (isBookmarked) "Quitar de Guardados" else "Guardar FFlag") { onBookmark(); onDismiss() }
            SheetActionRow(Icons.Rounded.ContentCopy, "Copiar nombre") { onCopy(); onDismiss() }
            SheetActionRow(Icons.Rounded.Share, "Compartir") { onShare(); onDismiss() }
            SheetActionRow(Icons.Rounded.Info, "Ver detalle y explicación") { onDetail(); onDismiss() }
            SheetActionRow(Icons.Rounded.VolumeOff, "Silenciar esta FFlag") { onMute(); onDismiss() }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlagDetailSheet(change: FlagChange, onDismiss: () -> Unit) {
    val explanations = remember(change.key) { FlagExplainer.explain(change.key) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = LeakPalette.SurfaceCard) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(change.key, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(
                "${change.source.id} • ${change.kind.name} • ${FlagExplainer.formatRelativeTime(change.timestampMillis)}",
                color = LeakPalette.TextSecondary,
                fontSize = 12.sp
            )
            if (change.oldValue != null) {
                Box(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(LeakPalette.RemovedRed.copy(alpha = 0.14f)).padding(12.dp)
                ) {
                    Text("- ${change.oldValue}", color = LeakPalette.RemovedRed, fontSize = 13.sp, textDecoration = TextDecoration.LineThrough)
                }
            }
            if (change.newValue != null) {
                Box(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(LeakPalette.AddedGreen.copy(alpha = 0.14f)).padding(12.dp)
                ) {
                    Text("+ ${change.newValue}", color = LeakPalette.AddedGreen, fontSize = 13.sp)
                }
            }
            if (explanations.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text("¿Qué significa?", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                explanations.forEach { info ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.06f)).padding(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(info.badge, color = LeakPalette.ModifiedAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(10.dp))
                        Text(info.detail, color = LeakPalette.TextSecondary, fontSize = 12.sp)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    current: MonitorSettings,
    currentVersion: String,
    onDismiss: () -> Unit,
    onSave: (MonitorSettings) -> Unit,
    onTestDiscord: (String) -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenBatterySettings: () -> Unit
) {
    var autoCheck by remember { mutableStateOf(current.autoCheckEnabled) }
    var intervalMin by remember { mutableStateOf(current.checkIntervalMinutes) }
    var channel by remember { mutableStateOf(current.channel) }
    var trackVersions by remember { mutableStateOf(current.trackClientVersions) }
    var enabledSources by remember { mutableStateOf(current.enabledSources) }
    var webhook by remember { mutableStateOf(current.discordWebhookUrl) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = LeakPalette.SurfaceCard) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Ajustes", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("v$currentVersion", color = LeakPalette.TextSecondary, fontSize = 12.sp)
            }

            SettingToggle("Revisión automática", autoCheck) { autoCheck = it }

            Text("Intervalo de revisión", color = LeakPalette.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AVAILABLE_INTERVAL_MINUTES.forEach { mins ->
                    val label = if (mins < 60) "${mins}m" else "${mins / 60}h"
                    SelectableChip(label = label, selected = intervalMin == mins) { intervalMin = mins }
                }
            }

            Text("Canal de Roblox", color = LeakPalette.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AVAILABLE_CHANNELS.forEach { ch ->
                    SelectableChip(label = ch, selected = channel == ch) { channel = ch }
                }
            }

            Text("Plataformas vigiladas", color = LeakPalette.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PlatformSource.entries.forEach { source ->
                    val active = enabledSources.contains(source.id)
                    SelectableChip(label = source.label, selected = active) {
                        val next = if (active) enabledSources - source.id else enabledSources + source.id
                        if (next.isNotEmpty()) enabledSources = next
                    }
                }
            }

            SettingToggle("Vigilar versión del cliente", trackVersions) { trackVersions = it }

            OutlinedTextField(
                value = webhook,
                onValueChange = { webhook = it },
                label = { Text("Webhook de Discord (opcional)", color = LeakPalette.TextSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = LeakPalette.GlassBorder
                ),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(onClick = onOpenBatterySettings, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Text("Optimización de batería (evitar cortes)", color = Color.White, fontSize = 12.sp)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onTestDiscord(webhook.trim()) },
                    enabled = webhook.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("Probar Discord", color = Color.White, fontSize = 12.sp) }
                OutlinedButton(
                    onClick = { onCheckUpdates(); onDismiss() },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("Buscar updates", color = Color.White, fontSize = 12.sp) }
            }

            Button(
                onClick = {
                    onSave(
                        current.copy(
                            autoCheckEnabled = autoCheck,
                            checkIntervalMinutes = intervalMin,
                            channel = channel,
                            trackClientVersions = trackVersions,
                            enabledSources = enabledSources,
                            discordWebhookUrl = webhook.trim()
                        )
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Guardar ajustes", fontWeight = FontWeight.SemiBold) }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun SelectableChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color.White else LeakPalette.PureBlack.copy(alpha = 0.45f))
            .border(1.dp, if (selected) Color.White else LeakPalette.GlassBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(text = label, color = if (selected) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SheetActionRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(vertical = 13.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color.White)
        Spacer(Modifier.width(14.dp))
        Text(label, color = Color.White, fontSize = 15.sp)
    }
}

@Composable
private fun SettingToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color.White, fontSize = 14.sp)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
