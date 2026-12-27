package com.robloxleak.monitor.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robloxleak.monitor.domain.DevForumPost
import com.robloxleak.monitor.ui.theme.LeakPalette

@Composable
fun DevForumNewsCarousel(
    posts: List<DevForumPost>,
    onOpenPost: (DevForumPost) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Anuncios de Roblox",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "DevForum",
                color = LeakPalette.AccentBlue,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (posts.isEmpty()) {
            Text(
                text = "Toca actualizar abajo para cargar los anuncios recientes.",
                color = LeakPalette.TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(posts, key = { it.id }) { post ->
                    NewsCard(post = post, onClick = { onOpenPost(post) })
                }
            }
        }
    }
}

@Composable
private fun NewsCard(post: DevForumPost, onClick: () -> Unit) {
    val dateShort = post.publishedAt.take(10).ifBlank { "Reciente" }
    val tagText = post.tags.firstOrNull()?.uppercase() ?: "OFICIAL"

    Column(
        modifier = Modifier
            .width(248.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF142138), Color(0xFF111216))))
            .border(1.dp, LeakPalette.GlassBorder, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(LeakPalette.AccentBlue.copy(alpha = 0.24f))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(text = tagText, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.weight(1f))
            Icon(
                imageVector = Icons.Rounded.OpenInNew,
                contentDescription = "Abrir anuncio",
                tint = LeakPalette.TextSecondary,
                modifier = Modifier.size(14.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = post.title,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "$dateShort • ${post.replies} resp. • ${post.views} vistas",
            color = LeakPalette.TextSecondary,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
