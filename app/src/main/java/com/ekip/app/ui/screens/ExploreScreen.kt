package com.ekip.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ekip.app.data.model.Group
import com.ekip.app.ui.components.EkipEmptyState
import com.ekip.app.ui.components.GroupCardSkeleton
import com.ekip.app.ui.components.ProfileItem
import com.ekip.app.ui.components.StackedAvatars
import com.ekip.app.ui.theme.EkipTheme
import com.ekip.app.ui.viewmodels.ExploreViewModel
import com.ekip.app.util.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreView(
    isPersian: Boolean,
    onGroupClick: (String) -> Unit,
    onBack: () -> Unit
) {
    val vm = remember { ExploreViewModel() }

    val categories = if (isPersian) {
        listOf("همه", "سفر", "غذا", "هنر", "موسیقی", "ورزش", "طبیعت")
    } else {
        listOf("All", "Travel", "Food", "Art", "Music", "Sports", "Nature")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EkipTheme.colors.background)
    ) {
        TopAppBar(
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = if (isPersian) "بازگشت" else "Back",
                        tint = EkipTheme.colors.t1
                    )
                }
            },
            title = {
                Text(
                    text = if (isPersian) "اکتشاف" else "Explore",
                    fontWeight = FontWeight.Bold,
                    color = EkipTheme.colors.t1
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = EkipTheme.colors.background
            )
        )

        // Search bar
        OutlinedTextField(
            value = vm.searchQuery,
            onValueChange = { vm.onSearchQueryChanged(it) },
            placeholder = {
                Text(
                    text = if (isPersian) "جستجوی گروه‌ها..." else "Search groups...",
                    color = EkipTheme.colors.t3
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = EkipTheme.colors.t3
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = EkipTheme.colors.primary,
                unfocusedBorderColor = EkipTheme.colors.bg3,
                focusedContainerColor = EkipTheme.colors.surface,
                unfocusedContainerColor = EkipTheme.colors.surface
            ),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        // Category chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 4.dp)
        ) {
            itemsIndexed(categories) { index, category ->
                val isSelected = when (isPersian) {
                    true -> {
                        when (index) {
                            0 -> vm.selectedCategory == "All"
                            1 -> vm.selectedCategory == "Travel"
                            2 -> vm.selectedCategory == "Food"
                            3 -> vm.selectedCategory == "Art"
                            4 -> vm.selectedCategory == "Music"
                            5 -> vm.selectedCategory == "Sports"
                            6 -> vm.selectedCategory == "Nature"
                            else -> false
                        }
                    }
                    else -> vm.selectedCategory == category
                }
                val englishCategory = when (category) {
                    "همه" -> "All"
                    "سفر" -> "Travel"
                    "غذا" -> "Food"
                    "هنر" -> "Art"
                    "موسیقی" -> "Music"
                    "ورزش" -> "Sports"
                    "طبیعت" -> "Nature"
                    else -> category
                }

                AssistChip(
                    onClick = { vm.selectCategory(englishCategory) },
                    label = {
                        Text(
                            text = category,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (isSelected) {
                            EkipTheme.colors.primary.copy(alpha = 0.15f)
                        } else {
                            EkipTheme.colors.surface
                        },
                        labelColor = if (isSelected) EkipTheme.colors.primary else EkipTheme.colors.t2
                    ),
                    shape = RoundedCornerShape(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        when (val channelsState = vm.channelsState) {
            is UiState.Loading -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(4) {
                        GroupCardSkeleton()
                    }
                }
            }

            is UiState.Success -> {
                val groups = channelsState.data
                if (groups.isEmpty()) {
                    EkipEmptyState(
                        emoji = "🔍",
                        title = if (isPersian) "نتیجه‌ای یافت نشد" else "No results",
                        description = if (isPersian) "گروهی با این مشخصات یافت نشد" else "No groups found matching your search",
                        isPersian = isPersian
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(groups, key = { it.id }) { group ->
                            ExploreGroupCard(
                                group = group,
                                isPersian = isPersian,
                                onClick = { onGroupClick(group.id) }
                            )
                        }
                    }
                }
            }

            is UiState.Error -> {
                EkipEmptyState(
                    emoji = "⚠️",
                    title = if (isPersian) "خطا" else "Error",
                    description = channelsState.message,
                    isPersian = isPersian,
                    ctaText = if (isPersian) "تلاش مجدد" else "Retry",
                    onCtaClick = { vm.fetchPublicGroups() }
                )
            }

            is UiState.Empty -> {
                EkipEmptyState(
                    emoji = "🌍",
                    title = if (isPersian) "اکتشاف" else "Explore",
                    description = if (isPersian) "گروه‌های عمومی را کاوش کنید" else "Discover public groups",
                    isPersian = isPersian
                )
            }
        }
    }
}

@Composable
private fun ExploreGroupCard(
    group: Group,
    isPersian: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = EkipTheme.colors.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Group thumbnail
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(EkipTheme.colors.bg3),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = group.name.take(2).uppercase(),
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = EkipTheme.colors.t3
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.name,
                    fontWeight = FontWeight.Bold,
                    color = EkipTheme.colors.t1,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 15.sp
                )
                if (group.description.isNotBlank()) {
                    Text(
                        text = group.description,
                        fontSize = 12.sp,
                        color = EkipTheme.colors.t3,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        tint = EkipTheme.colors.t3,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${group.memberCount} ${if (isPersian) "عضو" else "members"}",
                        fontSize = 11.sp,
                        color = EkipTheme.colors.t3
                    )
                    if (group.category.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(EkipTheme.colors.primary.copy(alpha = 0.1f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = group.category,
                                fontSize = 10.sp,
                                color = EkipTheme.colors.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
