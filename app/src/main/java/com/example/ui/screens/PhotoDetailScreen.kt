package com.example.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CommentItem
import com.example.ui.components.HifiImage
import com.example.ui.theme.EkipTheme
import com.example.localization.Strings
import com.example.localization.localizedString
import com.example.R

@Composable
fun PhotoDetailView(
    isPersian: Boolean,
    isLiked: Boolean,
    likesCount: Int,
    onLikeToggle: () -> Unit,
    comments: List<CommentItem>,
    onAddComment: (String) -> Unit,
    onBack: () -> Unit,
    onOptionsClick: () -> Unit,
    onViewVersions: () -> Unit
) {
    var commentText by remember { mutableStateOf("") }
    
    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxWidth().height(380.dp)) {
            HifiImage("https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=600", Modifier.fillMaxSize())
            // Transparent top bar
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Glassmorphic back button
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.85f))
                        .clickable { onBack() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("←", color = Color.Black, fontWeight = FontWeight.Bold)
                }
                Text(localizedString(R.string.album_name_kish, isPersian), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                // Options dot
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.85f))
                        .clickable { onOptionsClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("•••", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
            // Dots slider indicators
            Row(modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(modifier = Modifier.size(20.dp, 3.dp).clip(CircleShape).background(Color.White))
                Box(modifier = Modifier.size(6.dp, 3.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.45f)))
                Box(modifier = Modifier.size(6.dp, 3.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.45f)))
            }
        }
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            // Interaction Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.clickable { onLikeToggle() }) {
                    Text(if (isLiked) "❤️" else "🖤", fontSize = 20.sp)
                    Text("$likesCount", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (isLiked) Color(0xFFFF3B30) else EkipTheme.colors.t2)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("💬", fontSize = 20.sp)
                    Text("${comments.size}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = EkipTheme.colors.t2)
                }
                Text("📤", fontSize = 20.sp)
                Spacer(modifier = Modifier.weight(1f))
                Text("🔖", fontSize = 20.sp)
            }
            Divider(color = EkipTheme.colors.sep)

            // Caption Area
            Row(modifier = Modifier.padding(20.dp, 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(Color(0xFFD4C5B5)), contentAlignment = Alignment.Center) {
                    Text("A", color = Color(0xFF8A6A5A), fontWeight = FontWeight.Bold)
                }
                Column {
                    Text(localizedString(R.string.creator_ali_karimi, isPersian), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = EkipTheme.colors.t1)
                    Text(
                        localizedString(R.string.caption_sunset, isPersian),
                        fontSize = 14.sp,
                        color = EkipTheme.colors.t1,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    Text("#kish #sunset #summer2026 #iran", fontSize = 13.sp, color = EkipTheme.colors.blue, modifier = Modifier.padding(top = 5.dp))
                    Text(localizedString(R.string.caption_date_loc, isPersian), fontSize = 12.sp, color = EkipTheme.colors.t3, modifier = Modifier.padding(top = 5.dp))
                }
            }

            // Dynamic Comments lists
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = String.format(localizedString(R.string.comments_count_format, isPersian), comments.size),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = EkipTheme.colors.t1
                )
                comments.forEach { comment ->
                    CommentBubble(
                        isPersian = isPersian,
                        sender = if (isPersian) comment.senderFa else comment.sender,
                        text = if (isPersian) comment.textFa else comment.textEn
                    )
                }
            }

            // Collaborative Edit Banner
            Box(
                modifier = Modifier
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(EkipTheme.colors.blue.copy(alpha = 0.07f))
                    .border(1.dp, EkipTheme.colors.blue.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                    .clickable { onViewVersions() }
                    .padding(14.dp, 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ℹ️", color = EkipTheme.colors.blue)
                    Text(
                        localizedString(R.string.banner_edited_versions, isPersian),
                        fontSize = 12.sp,
                        color = EkipTheme.colors.blue,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Bottom comment inputs with real BasicTextField
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(EkipTheme.colors.card)
                .border(BorderStroke(1.dp, EkipTheme.colors.sep))
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(modifier = Modifier.size(32.dp).clip(CircleShape).background(Color(0xFFE0D4C8)), contentAlignment = Alignment.Center) {
                Text("P", color = Color(0xFF8A6A5A), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(100.dp))
                    .background(EkipTheme.colors.bg2)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                BasicTextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    textStyle = TextStyle(color = EkipTheme.colors.t1, fontSize = 14.sp),
                    decorationBox = { innerTextField ->
                        if (commentText.isEmpty()) {
                            Text(Strings.addCommentPlaceholder.get(isPersian), color = EkipTheme.colors.t4, fontSize = 14.sp)
                        }
                        innerTextField()
                    }
                )
            }
            Button(
                onClick = {
                    if (commentText.isNotEmpty()) {
                        onAddComment(commentText)
                        commentText = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.fill),
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier.height(34.dp),
                enabled = commentText.isNotEmpty()
            ) {
                Text(Strings.sendComment.get(isPersian), color = EkipTheme.colors.fillText, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun CommentBubble(isPersian: Boolean, sender: String, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(modifier = Modifier.size(32.dp).clip(CircleShape).background(Color(0xFFC5D4D0)), contentAlignment = Alignment.Center) {
            Text(sender.first().toString(), color = Color(0xFF507A70), fontWeight = FontWeight.Bold)
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(EkipTheme.colors.bg2)
                .padding(11.dp, 14.dp)
        ) {
            Text(sender, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = EkipTheme.colors.t1)
            Text(text, fontSize = 14.sp, color = EkipTheme.colors.t1, modifier = Modifier.padding(top = 3.dp))
        }
    }
}
