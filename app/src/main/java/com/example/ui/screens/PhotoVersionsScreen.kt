package com.example.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.components.CustomTopBar
import com.example.ui.theme.EkipTheme
import com.example.localization.Strings
import com.example.localization.localizedString
import com.example.R

@Composable
fun PhotoVersionsView(isPersian: Boolean, activeVersion: Int, onVersionSelect: (Int) -> Unit, onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        CustomTopBar(title = localizedString(R.string.photo_versions_title, isPersian), actionText = "", onBack = onBack, onActionClick = {})
        Column(modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
            // Live filtered photo preview
            val matrix = remember(activeVersion) {
                ColorMatrix().apply {
                    if (activeVersion == 3) setToSaturation(0f) // Black & White
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(272.dp)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                AsyncImage(
                    model = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=400",
                    contentDescription = "Version",
                    contentScale = ContentScale.Crop,
                    colorFilter = ColorFilter.colorMatrix(matrix),
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.5f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = when (activeVersion) {
                            1 -> "v1 · " + Strings.original.get(isPersian)
                            2 -> "v2 · " + Strings.cropped.get(isPersian)
                            else -> "v3 · " + Strings.bwFilter.get(isPersian)
                        },
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(localizedString(R.string.photo_versions_count, isPersian, 3), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = EkipTheme.colors.t3)
            Spacer(modifier = Modifier.height(12.dp))

            // Version scroll thumbnails
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VersionThumbnail(activeVersion == 1, title = "v1 · " + Strings.original.get(isPersian), author = "Ali · Jun 15", onClick = { onVersionSelect(1) })
                VersionThumbnail(activeVersion == 2, title = "v2 · " + Strings.cropped.get(isPersian), author = "Sara · Jun 16", onClick = { onVersionSelect(2) }, applyGrayscale = false)
                VersionThumbnail(activeVersion == 3, title = "v3 · " + Strings.bwFilter.get(isPersian), author = "Reza · Jun 16", onClick = { onVersionSelect(3) }, applyGrayscale = true)
            }

            Spacer(modifier = Modifier.height(14.dp))
            // Detail info card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = EkipTheme.colors.card),
                border = BorderStroke(1.dp, EkipTheme.colors.sep)
            ) {
                Column(modifier = Modifier.padding(16.dp, 18.dp)) {
                    Text(Strings.original.get(isPersian), color = EkipTheme.colors.t1, fontWeight = FontWeight.Bold)
                    Divider(color = EkipTheme.colors.sep, modifier = Modifier.padding(vertical = 10.dp))
                    Text(
                        localizedString(R.string.photo_versions_desc, isPersian),
                        fontSize = 13.sp,
                        color = EkipTheme.colors.t2,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}

@Composable
fun VersionThumbnail(isActive: Boolean, title: String, author: String, onClick: () -> Unit, applyGrayscale: Boolean = false) {
    Column(
        modifier = Modifier
            .width(96.dp)
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .height(76.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .border(BorderStroke(if (isActive) 2.5.dp else 0.dp, EkipTheme.colors.t1), RoundedCornerShape(12.dp))
        ) {
            AsyncImage(
                model = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=100",
                contentDescription = "Thumb",
                contentScale = ContentScale.Crop,
                colorFilter = if (applyGrayscale) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null,
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(title, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (isActive) EkipTheme.colors.t1 else EkipTheme.colors.t3)
        Text(author, fontSize = 9.sp, color = EkipTheme.colors.t3)
    }
}
