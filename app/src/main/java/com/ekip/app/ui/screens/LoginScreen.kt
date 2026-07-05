package com.ekip.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.ekip.app.ui.theme.EkipTheme
import com.ekip.app.ui.viewmodels.AuthViewModel
import com.ekip.app.util.UiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LoginView(
    isPersian: Boolean,
    onNavigateToRegister: () -> Unit,
    onLoggedIn: () -> Unit,
    authViewModel: AuthViewModel
) {
    val uiState by authViewModel.uiState.collectAsState()
    val loginState = uiState.loginState
    val isLoggedIn = uiState.isLoggedIn
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val shakeAnimation = remember { Animatable(0f) }

    LaunchedEffect(loginState) {
        when (loginState) {
            is UiState.Error -> {
                errorMessage = (loginState as UiState.Error).message
                // Trigger shake animation
                shakeAnimation.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 0)
                )
                shakeAnimation.snapTo(1f)
                for (i in 0..3) {
                    shakeAnimation.animateTo(
                        targetValue = -10f,
                        animationSpec = tween(durationMillis = 50)
                    )
                    shakeAnimation.animateTo(
                        targetValue = 10f,
                        animationSpec = tween(durationMillis = 50)
                    )
                }
                shakeAnimation.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 50)
                )
                delay(3000)
                errorMessage = null
                authViewModel.resetState()
            }
            is UiState.Success -> {
                if (isLoggedIn) {
                    onLoggedIn()
                }
            }
            else -> {}
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF111113))
            .imePadding()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Row with "Enter Demo" Button aligned to the top right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Demo Mode Button (Right side)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(EkipTheme.colors.card)
                    .clickable {
                        authViewModel.loginDemo()
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (isPersian) "ورود به دمو" else "Enter Demo",
                    color = EkipTheme.colors.blue,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Camera/photo icon at top
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(EkipTheme.colors.card),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.CameraAlt,
                contentDescription = "Camera icon",
                tint = EkipTheme.colors.t1,
                modifier = Modifier.size(40.dp)
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // White Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .then(
                    if (errorMessage != null) {
                        Modifier.offset { IntOffset(shakeAnimation.value.dp.toPx().roundToInt(), 0) }
                    } else {
                        Modifier
                    }
                ),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = EkipTheme.colors.card)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isPersian) "ورود" else "Login",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = EkipTheme.colors.t1
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Email or Username field
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; errorMessage = null },
                    label = { Text(if (isPersian) "ایمیل یا نام کاربری" else "Email or Username") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EkipTheme.colors.blue,
                        unfocusedBorderColor = EkipTheme.colors.sep,
                        focusedLabelColor = EkipTheme.colors.blue,
                        unfocusedLabelColor = EkipTheme.colors.t3,
                        cursorColor = EkipTheme.colors.blue,
                        focusedTextColor = EkipTheme.colors.t1,
                        unfocusedTextColor = EkipTheme.colors.t1
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Password field
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; errorMessage = null },
                    label = { Text(if (isPersian) "رمز عبور" else "Password") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            authViewModel.login(email, password)
                        }
                    ),
                    trailingIcon = {
                        IconButton(
                            onClick = { passwordVisible = !passwordVisible }
                        ) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                tint = EkipTheme.colors.t3
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EkipTheme.colors.blue,
                        unfocusedBorderColor = EkipTheme.colors.sep,
                        focusedLabelColor = EkipTheme.colors.blue,
                        unfocusedLabelColor = EkipTheme.colors.t3,
                        cursorColor = EkipTheme.colors.blue,
                        focusedTextColor = EkipTheme.colors.t1,
                        unfocusedTextColor = EkipTheme.colors.t1
                    )
                )

                // Error message
                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = EkipTheme.colors.red.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(12.dp)
                    ) {
                        Text(
                            text = errorMessage ?: "",
                            color = EkipTheme.colors.red,
                            fontSize = 14.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Action link to revert/enter demo mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val context = com.ekip.app.EkipApplication.instance
                                    val prefs = context.getSharedPreferences("ekip_prefs", android.content.Context.MODE_PRIVATE)
                                    prefs.edit()
                                        .remove("supabase_url")
                                        .remove("supabase_anon_key")
                                        .apply()
                                    com.ekip.app.data.remote.SupabaseClientProvider.resetClient()
                                    errorMessage = null
                                    // Log in instantly using demo credentials
                                    authViewModel.login("demo@ekip.com", "password")
                                }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isPersian) "⚠️ ورود فوری به حالت دمو (بدون نیاز به دیتابیس)" else "⚠️ Enter Demo Mode Instantly",
                                color = EkipTheme.colors.blue,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Login button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(EkipTheme.colors.fill)
                        .clickable(enabled = loginState !is UiState.Loading) {
                            focusManager.clearFocus()
                            authViewModel.login(email, password)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (loginState is UiState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = EkipTheme.colors.fillText,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = if (isPersian) "ورود" else "Login",
                            color = EkipTheme.colors.fillText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Register link
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (isPersian) "حساب کاربری ندارید؟" else "Don't have an account?",
                        color = EkipTheme.colors.t3,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isPersian) "ثبت‌نام" else "Register",
                        color = EkipTheme.colors.blue,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { onNavigateToRegister() }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}
