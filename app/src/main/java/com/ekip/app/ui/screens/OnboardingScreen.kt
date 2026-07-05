package com.ekip.app.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ekip.app.ui.components.HifiImage
import com.ekip.app.localization.Strings
import com.ekip.app.localization.localizedString
import com.ekip.app.R
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingView(isPersian: Boolean, onContinue: () -> Unit) {
    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { 3 })
    
    val pageTitlesEn = listOf(
        "Share Memories,\nWith Close Friends.",
        "Collaborative\nAlbums.",
        "Keep Every Detail\nIn Original Quality."
    )
    val pageTitlesFa = listOf(
        "اشتراک خاطرات،\nبا دوستان نزدیک.",
        "آلبوم‌های گروهی\nو مشترک.",
        "حفظ جزئیات عکس\nبا کیفیت اصلی."
    )

    val pageSubtitlesEn = listOf(
        "Create a private space for your family, travel buddies, or close friends. Share life's best moments securely with the people who matter most.",
        "Organize your trips, family gatherings, or daily life into shared albums. Anyone in the group can add photos, comment, and like them.",
        "Upload and download your photos in full resolution without any automatic compression. Revert cropped or modified photos to their original state anytime."
    )
    val pageSubtitlesFa = listOf(
        "یک فضای خصوصی برای خانواده، همسفران یا دوستان نزدیک خود بسازید. بهترین لحظات زندگی را به صورت امن با کسانی که بیشتر اهمیت دارند به اشتراک بگذارید.",
        "سفرها، جمع‌های خانوادگی یا زندگی روزمره خود را در آلبوم‌های مشترک دسته‌بندی کنید. هر کسی در گروه می‌تواند عکس اضافه کند، نظر بگذارد و آن‌ها را لایک کند.",
        "عکس‌های خود را با رزولوشن کامل و بدون فشرده‌سازی خودکار آپلود و دانلود کنید. هر زمان که خواستید، عکس‌های ویرایش شده را به حالت اولیه برگردانید."
    )

    val pageBadgesEn = listOf(
        "Private & Secure",
        "Group Albums",
        "Original Quality"
    )
    val pageBadgesFa = listOf(
        "خصوصی و امن",
        "آلبوم‌های گروهی",
        "کیفیت اصلی و کامل"
    )

    val pageIcons = listOf(
        Icons.Default.Lock,
        Icons.Default.PhotoAlbum,
        Icons.Default.History
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF111113))
            .padding(top = 40.dp, bottom = 48.dp)
    ) {
        // Skip Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isPersian) "رد شدن" else "Skip",
                color = Color.White.copy(alpha = 0.4f),
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onContinue() }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Pager containing the high-fidelity mockups, titles, and descriptions
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(2.2f)
                .fillMaxWidth()
        ) { page ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Interactive Visual Mockup
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.3f)
                        .padding(bottom = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when (page) {
                        0 -> OnboardingPageOneVisual()
                        1 -> OnboardingPageTwoVisual()
                        2 -> OnboardingPageThreeVisual()
                    }
                }

                // Badge Tag
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF1C1C1E))
                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = pageIcons[page],
                            contentDescription = "Badge Icon",
                            tint = Color(0xFF6C63FF),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isPersian) pageBadgesFa[page] else pageBadgesEn[page],
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Title Area inside Pager
                Text(
                    text = if (isPersian) pageTitlesFa[page] else pageTitlesEn[page],
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    lineHeight = 36.sp,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Subtitle Area inside Pager
                Text(
                    text = if (isPersian) pageSubtitlesFa[page] else pageSubtitlesEn[page],
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
        }

        // Indicator and Buttons Area
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Progress dots
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(3) { index ->
                    val isActive = pagerState.currentPage == index
                    val width by animateDpAsState(
                        targetValue = if (isActive) 24.dp else 8.dp,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "dot_width"
                    )
                    val color by animateColorAsState(
                        targetValue = if (isActive) Color.White else Color.White.copy(alpha = 0.22f),
                        label = "dot_color"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(width = width, height = 8.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Primary action button
            Button(
                onClick = {
                    if (pagerState.currentPage < 2) {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    } else {
                        onContinue()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(
                    text = if (pagerState.currentPage < 2) {
                        if (isPersian) "بعدی" else "Next"
                    } else {
                        Strings.onboardingButton.get(isPersian)
                    },
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

@Composable
fun OnboardingPageOneVisual() {
    // Elegant 3-column private photos grid
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
            .background(Color(0xFF151518))
            .padding(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HifiImage("https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=200", Modifier.weight(1f).height(100.dp), 0.85f)
                HifiImage("https://images.unsplash.com/photo-1529156069898-49953e39b3ac?w=200", Modifier.weight(1f).height(100.dp), 0.85f)
                HifiImage("https://images.unsplash.com/photo-1495616811223-4d98c6e9c869?w=200", Modifier.weight(1f).height(100.dp), 0.85f)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HifiImage("https://images.unsplash.com/photo-1448375240586-882707db888b?w=200", Modifier.weight(1f).height(100.dp), 0.85f)
                HifiImage("https://images.unsplash.com/photo-1495474472287-4d71bcdd2085?w=200", Modifier.weight(1f).height(100.dp), 0.85f)
                HifiImage("https://images.unsplash.com/photo-1477959858617-67f85cf4f1df?w=200", Modifier.weight(1f).height(100.dp), 0.85f)
            }
        }
    }
}

@Composable
fun OnboardingPageTwoVisual() {
    // Beautiful collaborative group cards with custom styling and avatar stacks
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp),
        contentAlignment = Alignment.Center
    ) {
        // Rear album card (tilted)
        Box(
            modifier = Modifier
                .width(220.dp)
                .height(160.dp)
                .offset(x = (-30).dp, y = (-15).dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF2C2C2E).copy(alpha = 0.5f))
                .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF9500).copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("🏕️", fontSize = 18.sp)
                }
                Spacer(modifier = Modifier.weight(1f))
                Text("Summer Camp", color = Color.White.copy(alpha = 0.4f), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("12 Photos", color = Color.White.copy(alpha = 0.2f), fontSize = 11.sp)
            }
        }

        // Middle album card (tilted opposite)
        Box(
            modifier = Modifier
                .width(220.dp)
                .height(160.dp)
                .offset(x = 30.dp, y = (-5).dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF2C2C2E).copy(alpha = 0.7f))
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF30B0C7).copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("☕", fontSize = 18.sp)
                }
                Spacer(modifier = Modifier.weight(1f))
                Text("Coffee Buddies", color = Color.White.copy(alpha = 0.6f), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("48 Photos", color = Color.White.copy(alpha = 0.3f), fontSize = 11.sp)
            }
        }

        // Foreground primary album card
        Box(
            modifier = Modifier
                .width(230.dp)
                .height(170.dp)
                .offset(y = 15.dp)
                .shadow(16.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF2C2C3E), Color(0xFF1C1C2E))
                    )
                )
                .border(1.dp, Color(0xFF6C63FF).copy(alpha = 0.3f), RoundedCornerShape(24.dp))
                .padding(18.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF6C63FF).copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("✈️", fontSize = 20.sp)
                    }
                    
                    // Contributors stack mockup
                    Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                        listOf(Color(0xFFFF5252), Color(0xFF4CAF50), Color(0xFF2196F3)).forEachIndexed { i, c ->
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(1.5.dp, Color(0xFF1C1C2E), CircleShape)
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.weight(1f))
                
                Text("Paris 2026", color = Color.White, fontWeight = FontWeight.Black, fontSize = 17.sp)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("128 Shared Photos", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF6C63FF).copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Active", color = Color(0xFF8F8AFF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun OnboardingPageThreeVisual() {
    // Elegant interactive version comparison mock (Side-by-side with slider handle in the center)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(24.dp))
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(24.dp))
            .background(Color(0xFF151518))
    ) {
        // Original image preview
        Box(modifier = Modifier.fillMaxSize()) {
            HifiImage(
                url = "https://images.unsplash.com/photo-1501555088652-021faa106b9b?q=80&w=400",
                modifier = Modifier.fillMaxSize()
            )
            
            // Left Original label
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text("Original", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        
        // Right comparison overlay (cropped and black-and-white styled mockup box)
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.45f)
                .align(Alignment.CenterEnd)
                .background(Color(0xFF2C2C2E).copy(alpha = 0.82f))
                .border(width = 1.5.dp, brush = Brush.verticalGradient(listOf(Color(0xFF6C63FF), Color.Transparent)), shape = RoundedCornerShape(topStart = 0.dp, bottomStart = 0.dp))
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(14.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF6C63FF))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text("B&W / Restorable", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        
        // Center slider line & handle
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .align(Alignment.Center)
                .offset(x = 10.dp)
        ) {
            // vertical slider line
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(Color(0xFF6C63FF))
            )
            // handle icon knob
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .align(Alignment.Center)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(2.dp, Color(0xFF6C63FF), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = "Slider Knob",
                    tint = Color(0xFF6C63FF),
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}
