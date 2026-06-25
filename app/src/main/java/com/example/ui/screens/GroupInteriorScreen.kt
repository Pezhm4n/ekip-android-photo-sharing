package com.example.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AlbumItem
import com.example.model.GroupItem
import com.example.ui.components.CustomTopBar
import com.example.ui.components.HifiImage
import com.example.ui.components.StackedAvatars
import com.example.ui.theme.EkipTheme
import com.example.localization.Strings
import com.example.localization.localizedString
import com.example.R

@Composable
fun GroupInteriorView(
    isPersian: Boolean,
    group: GroupItem,
    albums: List<AlbumItem>,
    onBack: () -> Unit,
    onMembersClick: () -> Unit,
    onAlbumClick: (Int) -> Unit,
    onNewAlbumClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onCopyInviteClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        CustomTopBar(
            title = if (isPersian) group.nameFa else group.nameEn,
            actionText = Strings.members.get(isPersian).lowercase(),
            onBack = onBack,
            onActionClick = onMembersClick,
            onSettingsClick = onSettingsClick
        )
        // Cover strip
        Box(modifier = Modifier.fillMaxWidth().height(86.dp)) {
            HifiImage(group.imgUrl, Modifier.fillMaxSize())
            Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f)))))
            Row(modifier = Modifier.align(Alignment.BottomStart).padding(bottom = 10.dp, start = 20.dp, end = 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StackedAvatars()
                Text(
                    text = String.format(localizedString(R.string.members_count_format, isPersian), group.currentMembers, group.maxMembers),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp).verticalScroll(rememberScrollState())) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(Strings.albums.get(isPersian), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = EkipTheme.colors.t1)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(EkipTheme.colors.bg2)
                        .border(1.dp, EkipTheme.colors.sep, RoundedCornerShape(100.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(String.format(localizedString(R.string.albums_count_format, isPersian), albums.size), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = EkipTheme.colors.t2)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            // Collage Albums Grid
            Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                albums.chunked(2).forEach { rowAlbums ->
                    Row(horizontalArrangement = Arrangement.spacedBy(11.dp), modifier = Modifier.fillMaxWidth()) {
                        rowAlbums.forEach { album ->
                            Card(
                                modifier = Modifier.weight(1f).clickable { onAlbumClick(album.id) },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = EkipTheme.colors.card)
                            ) {
                                CollagePreview()
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(if (isPersian) album.nameFa else album.nameEn, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = EkipTheme.colors.t1)
                                    Text(String.format(localizedString(R.string.photos_count_date_format, isPersian), album.count, if (isPersian) album.dateFa else album.dateEn), fontSize = 11.sp, color = EkipTheme.colors.t3, modifier = Modifier.padding(top = 2.dp))
                                }
                            }
                        }
                        if (rowAlbums.size == 1) {
                            // New Album Placeholder
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(BorderStroke(2.dp, EkipTheme.colors.t4), RoundedCornerShape(16.dp))
                                    .clickable { onNewAlbumClick() },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .border(BorderStroke(2.dp, EkipTheme.colors.t4), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Add", tint = EkipTheme.colors.t4)
                                    }
                                    Spacer(modifier = Modifier.height(9.dp))
                                    Text(localizedString(R.string.create_album, isPersian), color = EkipTheme.colors.t3, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
                if (albums.size % 2 == 0) {
                    Row(horizontalArrangement = Arrangement.spacedBy(11.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(80.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(BorderStroke(2.dp, EkipTheme.colors.t4), RoundedCornerShape(16.dp))
                                .clickable { onNewAlbumClick() },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .border(BorderStroke(2.dp, EkipTheme.colors.t4), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Add", tint = EkipTheme.colors.t4, modifier = Modifier.size(12.dp))
                                }
                                Text(localizedString(R.string.create_album, isPersian), color = EkipTheme.colors.t3, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            // Invite link row matching mock
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(EkipTheme.colors.bg2)
                    .padding(14.dp, 16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🔗", fontSize = 14.sp)
                    Text(localizedString(R.string.invite_link_title, isPersian), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = EkipTheme.colors.t2)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(EkipTheme.colors.card)
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text("photoshare.app/join/XKZY7", color = EkipTheme.colors.t3, fontSize = 12.sp)
                    }
                    Button(
                        onClick = onCopyInviteClick,
                        colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.fill),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Text(localizedString(R.string.btn_copy, isPersian), color = EkipTheme.colors.fillText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun CollagePreview() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .background(EkipTheme.colors.bg3),
        verticalArrangement = Arrangement.spacedBy(1.5.dp)
    ) {
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(1.5.dp)) {
            HifiImage("https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=100", Modifier.weight(1f))
            HifiImage("https://images.unsplash.com/photo-1495616811223-4d98c6e9c869?w=100", Modifier.weight(1f))
        }
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(1.5.dp)) {
            HifiImage("https://images.unsplash.com/photo-1505118380757-91f5f5632de0?w=100", Modifier.weight(1f))
            HifiImage("https://images.unsplash.com/photo-1529156069898-49953e39b3ac?w=100", Modifier.weight(1f))
        }
    }
}
