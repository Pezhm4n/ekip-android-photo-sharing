package com.example.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
fun ExploreView(
    isPersian: Boolean,
    joinedTravel: Boolean,
    joinedTehran: Boolean,
    travelMembers: Int,
    tehranMembers: Int,
    onJoinTravelClick: () -> Unit,
    onJoinTehranClick: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf(0) }
    val categories = listOf(
        localizedString(R.string.cat_all, isPersian),
        localizedString(R.string.cat_travel, isPersian),
        localizedString(R.string.cat_family, isPersian),
        localizedString(R.string.cat_events, isPersian),
        localizedString(R.string.cat_nature, isPersian)
    )
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text(
            Strings.explore.get(isPersian),
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            color = EkipTheme.colors.t1,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
        )
        // Category scroll chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEachIndexed { index, cat ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(if (selectedCategory == index) EkipTheme.colors.fill else EkipTheme.colors.bg2)
                        .clickable { selectedCategory = index }
                        .padding(horizontal = 16.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = cat,
                        color = if (selectedCategory == index) EkipTheme.colors.fillText else EkipTheme.colors.t2,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }
        // Public Groups list
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                Strings.featuredGroups.get(isPersian),
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = EkipTheme.colors.t1
            )
            
            // First group: Travel Iran 2026
            val statsTravel = localizedString(R.string.explore_group_stats, isPersian, travelMembers, 214)
            FeaturedExploreCard(
                isPersian = isPersian,
                imgUrl = "https://images.unsplash.com/photo-1555400038-63f5ba517a47?w=300",
                title = localizedString(R.string.explore_travel_iran, isPersian),
                stats = statsTravel,
                isJoined = joinedTravel,
                onJoinClick = onJoinTravelClick
            )
            
            // Second group: Tehran Nights
            val statsTehran = localizedString(R.string.explore_group_stats, isPersian, tehranMembers, 89)
            FeaturedExploreCard(
                isPersian = isPersian,
                imgUrl = "https://images.unsplash.com/photo-1519501025264-65ba15a82390?w=300",
                title = localizedString(R.string.explore_tehran_nights, isPersian),
                stats = statsTehran,
                isJoined = joinedTehran,
                onJoinClick = onJoinTehranClick
            )
        }
    }
}

@Composable
fun FeaturedExploreCard(
    isPersian: Boolean,
    imgUrl: String,
    title: String,
    stats: String,
    isJoined: Boolean,
    onJoinClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = EkipTheme.colors.card),
        border = BorderStroke(1.dp, EkipTheme.colors.sep)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HifiImage(imgUrl, Modifier.size(80.dp).clip(RoundedCornerShape(12.dp)))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = EkipTheme.colors.t1)
                Spacer(modifier = Modifier.height(4.dp))
                Box(modifier = Modifier.clip(RoundedCornerShape(100.dp)).background(Color(0x1A34C759)).padding(horizontal = 8.dp, vertical = 3.dp)) {
                    Text(localizedString(R.string.public_label, isPersian), color = Color(0xFF34C759), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(stats, fontSize = 12.sp, color = EkipTheme.colors.t3)
            }
            Button(
                onClick = onJoinClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isJoined) EkipTheme.colors.bg3 else EkipTheme.colors.fill
                ),
                shape = RoundedCornerShape(100.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Text(
                    text = if (isJoined) {
                        Strings.joined.get(isPersian)
                    } else {
                        Strings.join.get(isPersian)
                    },
                    color = if (isJoined) EkipTheme.colors.t1 else EkipTheme.colors.fillText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
