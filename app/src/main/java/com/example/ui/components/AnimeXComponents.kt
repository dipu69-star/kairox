package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Anime
import kotlin.math.abs

/**
 * Shared building blocks of the AnimeX theme (1.9.0), ported from the
 * AnimeX preview app's components and adapted to KaiRox's real catalog
 * models. Poster art follows the theme exactly — a two-tone gradient
 * with a giant initial and the title set in the corner — with the
 * catalog's real poster/backdrop image laid over it when one exists.
 */

private val XGradientPairs: List<Pair<Long, Long>> = listOf(
    0xFF7C2D12L to 0xFF0F172AL,
    0xFF134E4AL to 0xFF7F1D1DL,
    0xFF312E81L to 0xFF831843L,
    0xFF0369A1L to 0xFFF59E0BL,
    0xFFF97316L to 0xFF1E3A8AL,
    0xFF111827L to 0xFF991B1BL,
    0xFFB45309L to 0xFF374151L,
    0xFF065F46L to 0xFFF9A8D4L,
    0xFF9A3412L to 0xFF111827L,
    0xFF4C1D95L to 0xFF0EA5E9L,
    0xFF0F766EL to 0xFFE7E5E4L,
    0xFF1E40AFL to 0xFF78716CL,
    0xFF2563EBL to 0xFFF472B6L,
    0xFF0D9488L to 0xFFFDE68AL,
    0xFF16A34AL to 0xFFFACC15L,
    0xFF7C3AEDL to 0xFF22D3EEL,
    0xFF334155L to 0xFF38BDF8L
)

fun xGradientFor(seed: String): Pair<Color, Color> {
    val pair = XGradientPairs[abs(seed.hashCode()) % XGradientPairs.size]
    return Color(pair.first) to Color(pair.second)
}

@Composable
fun XPosterArt(
    anime: Anime,
    modifier: Modifier = Modifier,
    showTitle: Boolean = true
) {
    val (a, b) = xGradientFor(anime.title.ifBlank { anime.id })
    Box(modifier = modifier.background(Brush.linearGradient(listOf(a, b)))) {
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .size(90.dp)
                .background(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.20f), Color.Transparent)
                    ),
                    CircleShape
                )
        )
        Text(
            text = anime.title.take(1).uppercase(),
            color = Color.White.copy(alpha = 0.16f),
            fontSize = 84.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.align(Alignment.Center)
        )
        if (showTitle) {
            Text(
                text = anime.title,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
            )
        }
        if (anime.posterUrl.isNotBlank()) {
            AnifamAsyncImage(
                url = anime.posterUrl,
                contentDescription = anime.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}

/** Wide art for hero/backdrop slots: banner image when the catalog has
 *  one, poster otherwise, over the theme gradient. */
@Composable
fun XBackdropArt(
    anime: Anime,
    modifier: Modifier = Modifier
) {
    val (a, b) = xGradientFor(anime.title.ifBlank { anime.id })
    Box(modifier = modifier.background(Brush.linearGradient(listOf(a, b)))) {
        Text(
            text = anime.title.take(1).uppercase(),
            color = Color.White.copy(alpha = 0.14f),
            fontSize = 120.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.align(Alignment.Center)
        )
        val url = anime.bannerUrl.ifBlank { anime.posterUrl }
        if (url.isNotBlank()) {
            AnifamAsyncImage(
                url = url,
                contentDescription = anime.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}

@Composable
fun XSmallBadge(text: String, accent: Boolean = false) {
    Box(
        Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(
                if (accent) MaterialTheme.colorScheme.primary
                else Color.Black.copy(alpha = 0.55f)
            )
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Text(
            text,
            color = if (accent) MaterialTheme.colorScheme.onPrimary else Color.White,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun XAnimeCard(
    anime: Anime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Int = 118
) {
    Column(modifier = modifier.width(width.dp).clickable { onClick() }) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.70f)
                .clip(RoundedCornerShape(12.dp))
        ) {
            XPosterArt(anime, Modifier.fillMaxSize())
            if (anime.type.isNotBlank()) {
                Box(Modifier.align(Alignment.TopEnd).padding(6.dp)) {
                    XSmallBadge(anime.type.uppercase())
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            anime.title,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.Star, null,
                tint = Color(0xFFFACC15),
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(2.dp))
            Text(
                buildString {
                    if (anime.rating > 0.0) append("${anime.rating} · ")
                    if (anime.releaseYear > 0L) append("${anime.releaseYear} · ")
                    append(anime.status.replaceFirstChar { it.uppercase() })
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
fun XSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(4.dp, 18.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.primary)
        )
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(
                action,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clickable { onAction() }.padding(4.dp)
            )
        }
    }
}

@Composable
fun XAnimeRail(title: String, items: List<Anime>, onOpen: (Anime) -> Unit) {
    if (items.isEmpty()) return
    XSectionHeader(title)
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(items, key = { it.id }) { XAnimeCard(it, onClick = { onOpen(it) }) }
    }
    Spacer(Modifier.height(14.dp))
}

@Composable
fun XAvatarCircle(
    name: String,
    size: Int = 40,
    online: Boolean? = null,
    photoUrl: String = ""
) {
    val seed = abs(name.hashCode())
    val c1 = Color(0xFF000000 or (seed.toLong() and 0xFFFFFF) or 0xFF303050)
    Box(Modifier.size(size.dp)) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(Color(0xFF38BDF8), c1))),
            contentAlignment = Alignment.Center
        ) {
            Text(
                name.take(1).uppercase(),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = (size * 0.42).sp
            )
        }
        if (photoUrl.isNotBlank()) {
            AnifamAsyncImage(
                url = photoUrl,
                contentDescription = name,
                modifier = Modifier.fillMaxSize().clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        }
        if (online != null) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size((size * 0.28).dp)
                    .clip(CircleShape)
                    .background(if (online) Color(0xFF22C55E) else Color(0xFF64748B))
            )
        }
    }
}

@Composable
fun XSkeletonRow() {
    val transition = rememberInfiniteTransition(label = "sk")
    val alpha by transition.animateFloat(
        0.35f, 0.75f,
        infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "a"
    )
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(5) {
            Column(Modifier.width(118.dp)) {
                Box(
                    Modifier.fillMaxWidth().aspectRatio(0.70f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha))
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier.fillMaxWidth(0.8f).height(12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha))
                )
            }
        }
    }
}

@Composable
fun XRateStars(current: Int, onRate: (Int) -> Unit) {
    Row {
        (1..5).forEach { i ->
            Icon(
                Icons.Filled.Star,
                contentDescription = "Rate $i",
                tint = if (i <= current) Color(0xFFFACC15)
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(30.dp).clickable { onRate(i) }.padding(2.dp)
            )
        }
    }
}

@Composable
fun XChip(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (active) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            label,
            color = if (active) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
fun XEmptyState(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * AnimeX sub-screen header (1.9.1): the theme's pushed screens carry a
 * plain row — back arrow + bold title — never a Material TopAppBar.
 * [actions] renders at the end of the row (search toggles, refresh…).
 */
@Composable
fun XScreenHeader(
    title: String,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back"
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .weight(1f)
                .padding(start = if (onBack == null) 8.dp else 0.dp)
        )
        actions()
    }
}
