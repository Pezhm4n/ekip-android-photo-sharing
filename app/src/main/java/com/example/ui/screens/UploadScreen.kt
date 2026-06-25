package com.example.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.HifiImage
import com.example.ui.theme.EkipTheme
import com.example.localization.Strings
import com.example.localization.localizedString
import com.example.R

@Composable
fun UploadView(isPersian: Boolean, onBack: () -> Unit, onSelectVisibility: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("×", fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onBack() }, color = EkipTheme.colors.t1)
            Text(localizedString(R.string.new_post_title, isPersian), fontWeight = FontWeight.Bold, fontSize = 17.sp, color = EkipTheme.colors.t1)
            Text(localizedString(R.string.btn_share, isPersian), color = EkipTheme.colors.blue, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onBack() })
        }
        Column(modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
            // Upload zone with thumbnails preview
            Box(modifier = Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(16.dp))) {
                HifiImage("https://images.unsplash.com/photo-1495616811223-4d98c6e9c869?w=400", Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.5f))
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(String.format(localizedString(R.string.upload_photos_fraction_format, isPersian), 1, 10), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            // Input Fields
            Text(Strings.selectAlbum.get(isPersian), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = EkipTheme.colors.t3)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(EkipTheme.colors.bg2)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Kish 2026", color = EkipTheme.colors.t1, fontWeight = FontWeight.Bold)
                Text("›", fontSize = 16.sp, color = EkipTheme.colors.t1)
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(localizedString(R.string.visibility_label, isPersian), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = EkipTheme.colors.t3)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(EkipTheme.colors.bg2)
                    .clickable { onSelectVisibility() }
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(localizedString(R.string.visibility_all_members, isPersian), color = EkipTheme.colors.t1, fontWeight = FontWeight.Bold)
                Text("›", fontSize = 16.sp, color = EkipTheme.colors.t1)
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(localizedString(R.string.caption_label, isPersian), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = EkipTheme.colors.t3)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .padding(vertical = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(EkipTheme.colors.bg2)
                    .padding(16.dp)
            ) {
                Text(localizedString(R.string.caption_sunset, isPersian), color = EkipTheme.colors.t1)
            }

            Spacer(modifier = Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(Strings.cancel.get(isPersian), color = EkipTheme.colors.t1)
                }
                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.fill),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(2f)
                ) {
                    Text(localizedString(R.string.btn_share_now, isPersian), color = EkipTheme.colors.fillText, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
