package com.ekip.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ekip.app.data.remote.GroupRepository
import com.ekip.app.ui.theme.EkipTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InviteFriendDialog(
    groupId: String,
    isPersian: Boolean,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val groupRepo = remember { GroupRepository() }

    var inviteUrl by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var copied by remember { mutableStateOf(false) }

    // Generate invite link on dialog open
    LaunchedEffect(groupId) {
        isLoading = true
        val result = groupRepo.generateInviteLink(groupId)
        result.fold(
            onSuccess = { invite ->
                inviteUrl = "ekip://join/${invite.token}"
                isLoading = false
            },
            onFailure = { e ->
                error = e.message ?: "Failed to generate link"
                isLoading = false
            }
        )
    }

    EkipBottomSheet(
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (isPersian) "دعوت دوستان" else "Invite Friends",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = EkipTheme.colors.t1
            )

            Spacer(modifier = Modifier.height(16.dp))

            // QR Placeholder
            Box(
                modifier = Modifier
                    .size(180.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(EkipTheme.colors.bg3),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.QrCode,
                    contentDescription = null,
                    tint = EkipTheme.colors.t3,
                    modifier = Modifier.size(80.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            when {
                isLoading -> {
                    CircularProgressIndicator(color = EkipTheme.colors.primary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isPersian) "در حال ایجاد لینک..." else "Generating link...",
                        fontSize = 13.sp,
                        color = EkipTheme.colors.t3
                    )
                }

                error != null -> {
                    Text(
                        text = error ?: "",
                        fontSize = 13.sp,
                        color = EkipTheme.colors.error
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = {
                        isLoading = true
                        error = null
                        scope.launch {
                            val result = groupRepo.generateInviteLink(groupId)
                            result.fold(
                                onSuccess = { invite ->
                                    inviteUrl = "ekip://join/${invite.token}"
                                    isLoading = false
                                },
                                onFailure = { e ->
                                    error = e.message ?: "Failed to generate link"
                                    isLoading = false
                                }
                            )
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isPersian) "تلاش مجدد" else "Retry",
                            color = EkipTheme.colors.primary
                        )
                    }
                }

                else -> {
                    // Invite URL read-only field
                    OutlinedTextField(
                        value = inviteUrl,
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EkipTheme.colors.bg3,
                            unfocusedBorderColor = EkipTheme.colors.bg3,
                            focusedContainerColor = EkipTheme.colors.surface,
                            unfocusedContainerColor = EkipTheme.colors.surface,
                            focusedTextColor = EkipTheme.colors.t1,
                            unfocusedTextColor = EkipTheme.colors.t1
                        ),
                        shape = RoundedCornerShape(12.dp),
                        trailingIcon = {
                            IconButton(onClick = {
                                clipboardManager.setText(AnnotatedString(inviteUrl))
                                copied = true
                            }) {
                                Icon(
                                    imageVector = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                    contentDescription = if (isPersian) "کپی" else "Copy",
                                    tint = if (copied) EkipTheme.colors.green else EkipTheme.colors.t3
                                )
                            }
                        }
                    )

                    if (copied) {
                        Text(
                            text = if (isPersian) "کپی شد!" else "Copied!",
                            fontSize = 12.sp,
                            color = EkipTheme.colors.green,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Share button
                    Button(
                        onClick = {
                            val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(android.content.Intent.EXTRA_TEXT, inviteUrl)
                            }
                            context.startActivity(android.content.Intent.createChooser(shareIntent, "Share"))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EkipTheme.colors.primary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isPersian) "اشتراک‌گذاری لینک" else "Share Link",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
