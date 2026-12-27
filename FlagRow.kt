package com.robloxleak.monitor.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChangeHistory
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robloxleak.monitor.domain.ChangeKind
import com.robloxleak.monitor.domain.FlagChange
import com.robloxleak.monitor.domain.FlagExplainer
import com.robloxleak.monitor.ui.theme.LeakPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlagChangeRow(
    change: FlagChange,
    onOpenDetail: () -> Unit,
    onOpenMenu: () -> Unit,
    onSwipeBookmark: (() -> Unit)? = null,
    onSwipeMute: (() -> Unit)? = null
) {
    val content: @Composable () -> Unit = {
        FlagRowBody(change = change, onOpenDetail = onOpenDetail, onOpenMenu = onOpenMenu)
    }

    if (onSwipeBookmark == null && onSwipeMute == null) {
        content()
        return
    }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onSwipeBookmark?.invoke()
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onSwipeMute?.invoke()
                    true
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = onSwipeBookmark != null,
        enableDismissFromEndToStart = onSwipeMute != null,
        backgroundContent = {
            val isStart = dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd
            val bg = if (isStart) LeakPalette.AccentPurple.copy(alpha = 0.25f) else LeakPalette.RemovedRed.copy(alpha = 0.22f)
            val align = if (isStart) Alignment.CenterStart else Alignment.CenterEnd
            val icon = if (isStart) Icons.Rounded.Bookmark else Icons.Rounded.VolumeOff
            val tint = if (isStart) LeakPalette.AccentPurple else LeakPalette.RemovedRed
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bg)
                    .padding(horizontal = 24.dp),
                contentAlignment = align
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = tint)
            }
        },
        content = { content() }
    )
}

@Composable
private fun FlagRowBody(
    change: FlagChange,
    onOpenDetail: () -> Unit,
    onOpenMenu: () -> Unit
) {
    val badgeColor = when (change.kind) {
        ChangeKind.ADDED -> LeakPalette.AddedGreen
        ChangeKind.MODIFIED -> LeakPalette.ModifiedAmber
        ChangeKind.REMOVED -> LeakPalette.RemovedRed
    }
    val badgeIcon = when (change.kind) {
        ChangeKind.ADDED -> Icons.Rounded.Add
        ChangeKind.MODIFIED -> Icons.Rounded.ChangeHistory
        ChangeKind.REMOVED -> Icons.Rounded.Remove
    }
    val relTime = FlagExplainer.formatRelativeTime(change.timestampMillis)
    val timePrefix = if (relTime.isNotEmpty()) " • $relTime" else ""
    val subtitle = when (change.kind) {
        ChangeKind.ADDED -> "${change.source.label}$timePrefix • Nuevo: ${change.newValue.orEmpty()}"
        ChangeKind.REMOVED -> "${change.source.label}$timePrefix • Eliminado"
        ChangeKind.MODIFIED -> "${change.source.label}$timePrefix • ${change.oldValue.orEmpty()} → ${change.newValue.orEmpty()}"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(LeakPalette.PureBlack)
            .clickable(onClick = onOpenDetail)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(badgeColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = badgeIcon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = change.key,
                    color = LeakPalette.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (change.isImportant) {
                    TagBadge("TOP", LeakPalette.ModifiedAmber)
                } else if (change.isPublicText) {
                    TagBadge("TXT", LeakPalette.AccentBlue)
                }
            }
            Text(
                text = subtitle,
                color = LeakPalette.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onOpenMenu) {
            Icon(imageVector = Icons.Rounded.MoreVert, contentDescription = "Opciones", tint = Color.White.copy(alpha = 0.7f))
        }
    }
}

@Composable
private fun TagBadge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.22f))
            .padding(horizontal = 5.dp, vertical = 1.dp)
    ) {
        Text(text = text, color = color, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}
