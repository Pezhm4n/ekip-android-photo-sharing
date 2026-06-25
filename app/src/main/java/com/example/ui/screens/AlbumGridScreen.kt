package com.example.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.CustomTopBar
import com.example.ui.components.HifiImage
import com.example.ui.theme.EkipTheme
import com.example.localization.localizedString
import com.example.R

@Composable
fun AlbumGridView(
    isPersian: Boolean,
    albumName: String,
    photoUrls: List<String>,
    isSortedLatest: Boolean,
    onSortToggle: () -> Unit,
    onBack: () -> Unit,
    onPhotoClick: () -> Unit
) {
    var selectedSeg by remember { mutableStateOf(0) } // 0: Grid, 1: Timeline, 2: Map
    Column(modifier = Modifier.fillMaxSize()) {
        // Styled Custom header
        CustomTopBar(
            title = albumName,
            actionText = localizedString(R.string.sort_action, isPersian),
            onBack = onBack,
            onActionClick = onSortToggle
        )
        // Custom segmented control
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp, 12.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(EkipTheme.colors.bg2)
                .padding(3.dp)
        ) {
            val tabs = listOf(
                localizedString(R.string.grid_tab, isPersian),
                localizedString(R.string.timeline_tab, isPersian),
                localizedString(R.string.map_tab, isPersian)
            )
            tabs.forEachIndexed { index, label ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (selectedSeg == index) EkipTheme.colors.card else Color.Transparent)
                        .clickable { selectedSeg = index }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        color = if (selectedSeg == index) EkipTheme.colors.t1 else EkipTheme.colors.t2,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (selectedSeg) {
                0 -> {
                    // GRID MODE
                    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        // Featured Row with first photo if available
                        if (photoUrls.isNotEmpty()) {
                            Row(modifier = Modifier.fillMaxWidth().height(175.dp).padding(bottom = 2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Box(modifier = Modifier.weight(2f).clickable { onPhotoClick() }) {
                                    HifiImage(photoUrls.first(), Modifier.fillMaxSize())
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(8.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.Black.copy(alpha = 0.45f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(localizedString(R.string.featured_badge, isPersian), color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    val top2 = photoUrls.drop(1).take(2)
                                    if (top2.isNotEmpty()) {
                                        HifiImage(top2[0], Modifier.weight(1f).clickable { onPhotoClick() })
                                    } else {
                                        Box(modifier = Modifier.weight(1f).background(EkipTheme.colors.bg3))
                                    }
                                    if (top2.size > 1) {
                                        HifiImage(top2[1], Modifier.weight(1f).clickable { onPhotoClick() })
                                    } else {
                                        Box(modifier = Modifier.weight(1f).background(EkipTheme.colors.bg3))
                                    }
                                }
                            }
                        }
                        // Remaining photos in 3-column Grid
                        val gridPhotos = if (photoUrls.size > 3) photoUrls.drop(3) else photoUrls
                        ChunkedGrid(gridPhotos, onPhotoClick)
                    }
                }
                1 -> {
                    // TIMELINE MODE
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        val groupedTimeline = listOf(
                            Pair(localizedString(R.string.timeline_today, isPersian), photoUrls.take(3)),
                            Pair(localizedString(R.string.timeline_yesterday, isPersian), photoUrls.drop(3).take(3)),
                            Pair(localizedString(R.string.timeline_last_week, isPersian), photoUrls.drop(6))
                        )

                        groupedTimeline.forEachIndexed { groupIndex, (dateStr, photos) ->
                            if (photos.isNotEmpty()) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    // Timeline vertical bar indicator column
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.width(32.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(EkipTheme.colors.fill)
                                                .border(2.dp, EkipTheme.colors.card, CircleShape)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(2.dp)
                                                .height(130.dp)
                                                .background(EkipTheme.colors.t4)
                                        )
                                    }

                                    // Content Column
                                    Column(modifier = Modifier.weight(1f).padding(bottom = 20.dp)) {
                                        Text(
                                            text = dateStr,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = EkipTheme.colors.t1,
                                            modifier = Modifier.padding(bottom = 8.dp)
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxWidth().height(80.dp)
                                        ) {
                                            photos.forEach { url ->
                                                Card(
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxHeight()
                                                        .clickable { onPhotoClick() }
                                                ) {
                                                    HifiImage(url, Modifier.fillMaxSize())
                                                }
                                            }
                                            if (photos.size < 3) {
                                                Spacer(modifier = Modifier.weight((3 - photos.size).toFloat()))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    // MAP MODE
                    Box(modifier = Modifier.fillMaxSize()) {
                        HifiImage(
                            url = "https://images.unsplash.com/photo-1524661135-423995f22d0b?w=800",
                            modifier = Modifier.fillMaxSize(),
                            opacity = 0.85f
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(14.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.Black.copy(alpha = 0.72f))
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                String.format(localizedString(R.string.map_pinned_desc, isPersian), 3),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Map Pins
                        MapPhotoPin(
                            url = photoUrls.firstOrNull() ?: "",
                            offsetY = (-100).dp,
                            offsetX = (-50).dp,
                            label = localizedString(R.string.pin_marjan_beach, isPersian),
                            onClick = onPhotoClick
                        )

                        MapPhotoPin(
                            url = photoUrls.getOrNull(1) ?: "",
                            offsetY = 50.dp,
                            offsetX = 80.dp,
                            label = localizedString(R.string.pin_greek_ship, isPersian),
                            onClick = onPhotoClick
                        )

                        MapPhotoPin(
                            url = photoUrls.getOrNull(2) ?: "",
                            offsetY = 120.dp,
                            offsetX = (-90).dp,
                            label = localizedString(R.string.pin_downtown, isPersian),
                            onClick = onPhotoClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MapPhotoPin(url: String, offsetY: Dp, offsetX: Dp, label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .offset(x = offsetX, y = offsetY),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.clickable { onClick() }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF34C759).copy(alpha = 0.35f))
                )
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .border(2.dp, Color.White, CircleShape)
                ) {
                    HifiImage(url, Modifier.fillMaxSize())
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(label, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
fun ChunkedGrid(photos: List<String>, onPhotoClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        photos.chunked(3).forEach { rowPhotos ->
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth().aspectRatio(3f)) {
                rowPhotos.forEach { url ->
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().clickable { onPhotoClick() }) {
                        HifiImage(url, Modifier.fillMaxSize())
                    }
                }
                if (rowPhotos.size < 3) {
                    Spacer(modifier = Modifier.weight((3 - rowPhotos.size).toFloat()))
                }
            }
        }
    }
}
