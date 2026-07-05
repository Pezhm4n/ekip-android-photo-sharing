package com.ekip.app.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ekip.app.ui.components.HifiImage
import com.ekip.app.localization.Strings
import com.ekip.app.localization.localizedString
import com.ekip.app.R

@Composable
fun OnboardingView(isPersian: Boolean, onContinue: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF111113))
            .padding(top = 54.dp, bottom = 48.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Text(
                text = localizedString(R.string.skip_label, isPersian),
                color = Color.White.copy(alpha = 0.4f),
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onContinue() }
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        // 3-col preview photo grid
        Box(modifier = Modifier.padding(horizontal = 28.dp).clip(RoundedCornerShape(16.dp))) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    HifiImage("https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=200", Modifier.weight(1f).height(82.dp), 0.75f)
                    HifiImage("https://images.unsplash.com/photo-1529156069898-49953e39b3ac?w=200", Modifier.weight(1f).height(82.dp), 0.75f)
                    HifiImage("https://images.unsplash.com/photo-1495616811223-4d98c6e9c869?w=200", Modifier.weight(1f).height(82.dp), 0.75f)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    HifiImage("https://images.unsplash.com/photo-1448375240586-882707db888b?w=200", Modifier.weight(1f).height(82.dp), 0.75f)
                    HifiImage("https://images.unsplash.com/photo-1495474472287-4d71bcdd2085?w=200", Modifier.weight(1f).height(82.dp), 0.75f)
                    HifiImage("https://images.unsplash.com/photo-1477959858617-67f85cf4f1df?w=200", Modifier.weight(1f).height(82.dp), 0.75f)
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF1C1C1E))
                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Lock, contentDescription = "Lock", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
                Text(
                    text = localizedString(R.string.onboarding_badge, isPersian),
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        Text("📸", fontSize = 72.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = Strings.onboardingTitle.get(isPersian),
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = Strings.onboardingSubtitle.get(isPersian),
            color = Color.White.copy(alpha = 0.5f),
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 40.dp)
        )
        Spacer(modifier = Modifier.weight(1f))
        // Dots indicator
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(22.dp, 8.dp).clip(CircleShape).background(Color.White))
            Spacer(modifier = Modifier.width(6.dp))
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)))
            Spacer(modifier = Modifier.width(6.dp))
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)))
        }
        Spacer(modifier = Modifier.height(28.dp))
        Button(
            onClick = onContinue,
            colors = ButtonDefaults.buttonColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(54.dp)
        ) {
            Text(
                text = Strings.onboardingButton.get(isPersian),
                color = Color.Black,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }
    }
}
