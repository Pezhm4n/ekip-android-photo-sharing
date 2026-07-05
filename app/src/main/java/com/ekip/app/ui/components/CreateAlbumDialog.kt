package com.ekip.app.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ekip.app.ui.theme.EkipTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateAlbumSheet(
    isPersian: Boolean,
    groupName: String,
    onCreateAlbum: (name: String, description: String, visibility: String) -> Unit,
    onDismiss: () -> Unit
) {
    var albumName by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var visibilityIndex by remember { mutableStateOf(0) }
    val visibilityOptions = if (isPersian) listOf("همه اعضا", "انتخاب اعضا") else listOf("All Members", "Select Members")
    val canCreate = albumName.isNotBlank()

    EkipBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState())
                .animateContentSize()
        ) {
            Text(
                text = if (isPersian) "آلبوم جدید" else "New Album",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = EkipTheme.colors.t1
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = if (isPersian) "داخل: $groupName" else "Inside: $groupName",
                fontSize = 14.sp,
                color = EkipTheme.colors.t3
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Album Name field (required)
            OutlinedTextField(
                value = albumName,
                onValueChange = { albumName = it },
                label = { Text(if (isPersian) "نام آلبوم *" else "Album Name *") },
                placeholder = {
                    Text(
                        if (isPersian) "مثلاً: کیش ۱۴۰۵" else "e.g. Kish 2026",
                        color = EkipTheme.colors.t4
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                colors = fieldColors()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Description field (optional, multiline)
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(if (isPersian) "توضیحات (اختیاری)" else "Description (optional)") },
                placeholder = {
                    Text(
                        if (isPersian) "توضیحی درباره این آلبوم..." else "Describe this album...",
                        color = EkipTheme.colors.t4
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp),
                maxLines = 3,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                ),
                colors = fieldColors()
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Visibility segmented control
            Text(
                text = if (isPersian) "قابلیت مشاهده" else "Visibility",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = EkipTheme.colors.t2
            )

            Spacer(modifier = Modifier.height(8.dp))

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                visibilityOptions.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = visibilityIndex == index,
                        onClick = { visibilityIndex = index },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = visibilityOptions.size
                        ),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = EkipTheme.colors.blue,
                            activeContentColor = EkipTheme.colors.t1,
                            inactiveContainerColor = EkipTheme.colors.sep,
                            inactiveContentColor = EkipTheme.colors.t3
                        )
                    ) {
                        Text(text = label, fontSize = 13.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Info box
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(EkipTheme.colors.sep.copy(alpha = 0.5f))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = if (isPersian) "اطلاعات" else "Info",
                    tint = EkipTheme.colors.t3,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isPersian) "قابلیت مشاهده را می‌توان برای هر عکس تنظیم کرد"
                    else "Visibility can be set per-photo",
                    fontSize = 12.sp,
                    color = EkipTheme.colors.t3
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Save + Create Album button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (canCreate) EkipTheme.colors.fill else EkipTheme.colors.sep)
                    .then(
                        if (canCreate) Modifier.clickable {
                            onCreateAlbum(
                                albumName,
                                description,
                                if (visibilityIndex == 0) "all" else "selected"
                            )
                            onDismiss()
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isPersian) "ذخیره و ایجاد آلبوم" else "Save + Create Album",
                    color = if (canCreate) EkipTheme.colors.fillText else EkipTheme.colors.t3,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = EkipTheme.colors.blue,
    unfocusedBorderColor = EkipTheme.colors.sep,
    focusedLabelColor = EkipTheme.colors.blue,
    unfocusedLabelColor = EkipTheme.colors.t3,
    cursorColor = EkipTheme.colors.blue,
    focusedTextColor = EkipTheme.colors.t1,
    unfocusedTextColor = EkipTheme.colors.t1
)
