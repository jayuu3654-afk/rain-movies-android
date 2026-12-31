package com.rainmovies.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.rainmovies.app.data.model.MediaSummary
import com.rainmovies.app.ui.theme.GlassBorder
import com.rainmovies.app.ui.theme.RainAmber
import com.rainmovies.app.ui.theme.RainBlue
import com.rainmovies.app.ui.theme.TextPrimary
import com.rainmovies.app.ui.theme.TextSecondary

data class NavTab(val route: String, val label: String, val icon: ImageVector)

val RAIN_NAV_TABS = listOf(
    NavTab("home", "Home", Icons.Rounded.Home),
    NavTab("browse", "Browse", Icons.Rounded.Explore),
    NavTab("world", "World", Icons.Rounded.Public),
    NavTab("library", "Library", Icons.Rounded.Bookmark),
    NavTab("settings", "Settings", Icons.Rounded.Settings),
)

// Echo Music-style Floating Pill Navigation Toolbar
@Composable
fun RainFloatingNavBar(
    currentRoute: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(Color(0xE014141A))
                .border(1.dp, GlassBorder, RoundedCornerShape(30.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RAIN_NAV_TABS.forEach { tab ->
                val selected = currentRoute == tab.route
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (selected) Color(0x26FFFFFF) else Color.Transparent)
                        .clickable { onSelect(tab.route) }
                        .padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (selected) Color.White else Color(0x99FFFFFF),
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) Color.White else Color(0x88FFFFFF),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun PosterCard(
    item: MediaSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 128.dp,
    progressFraction: Float? = null,
) {
    Column(
        modifier = modifier
            .width(cardWidth)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF141418))
                .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(16.dp)),
        ) {
            if (!item.poster.isNullOrBlank()) {
                val ctx = LocalContext.current
                val fastPoster = item.poster
                    .replace("/poster/large/", "/poster/small/")
                    .replace("/poster/medium/", "/poster/small/")
                AsyncImage(
                    model = ImageRequest.Builder(ctx)
                        .data(fastPoster)
                        .size(200, 300)
                        .crossfade(false)
                        .build(),
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = item.name,
                        color = TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            if (!item.imdbRating.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(7.dp)
                        .clip(CircleShape)
                        .background(Color(0xB8000000))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = RainAmber,
                        modifier = Modifier.size(10.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = item.imdbRating,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            if (progressFraction != null && progressFraction > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color(0x44FFFFFF)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction.coerceIn(0.04f, 1f))
                            .height(3.dp)
                            .background(RainBlue),
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = item.name,
            color = TextPrimary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = listOf(item.type.replaceFirstChar { it.uppercase() }, item.year)
                .filter { it.isNotBlank() }
                .joinToString(" · "),
            color = TextSecondary,
            fontSize = 10.5.sp,
            maxLines = 1,
        )
    }
}

@Composable
fun MediaRail(
    title: String,
    items: List<MediaSummary>,
    onItemClick: (MediaSummary) -> Unit,
    subtitle: String? = null,
    progressMap: Map<String, Float> = emptyMap(),
) {
    if (items.isEmpty()) return
    Column(modifier = Modifier.padding(vertical = 10.dp)) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(text = title, style = MaterialTheme.typography.headlineSmall)
            if (!subtitle.isNullOrBlank()) {
                Text(text = subtitle, color = TextSecondary, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(items, key = { "${it.type}-${it.id}" }) { item ->
                PosterCard(
                    item = item,
                    onClick = { onItemClick(item) },
                    progressFraction = progressMap[item.id],
                )
            }
        }
    }
}

// Echo Music-style horizontal ChipsRow
@Composable
fun RainChipsRow(
    chips: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(chips) { chip ->
            val isSelected = chip == selected
            Surface(
                shape = CircleShape,
                color = if (isSelected) Color.White else Color(0x14FFFFFF),
                modifier = Modifier
                    .border(
                        1.dp,
                        if (isSelected) Color.White else Color(0x1AFFFFFF),
                        CircleShape,
                    )
                    .clickable { onSelect(chip) },
            ) {
                Text(
                    text = chip,
                    color = if (isSelected) Color.Black else Color(0xCCFFFFFF),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
        }
    }
}

@Composable
fun TopSearchBarHeader(
    title: String,
    onSearchClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = title, style = MaterialTheme.typography.displaySmall)
        Surface(
            shape = CircleShape,
            color = Color(0x1AFFFFFF),
            modifier = Modifier
                .border(1.dp, GlassBorder, CircleShape)
                .clickable(onClick = onSearchClick),
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search",
                tint = Color.White,
                modifier = Modifier.padding(10.dp).size(20.dp),
            )
        }
    }
}
