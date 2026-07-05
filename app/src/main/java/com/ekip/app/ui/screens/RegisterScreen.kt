package com.ekip.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ekip.app.ui.theme.EkipTheme
import com.ekip.app.ui.viewmodels.AuthViewModel
import com.ekip.app.util.UiState
import kotlinx.coroutines.delay

private val avatarColors = listOf(
    Color(0xFFFF6B6B), // Red
    Color(0xFF4ECDC4), // Teal
    Color(0xFFFFD93D), // Yellow
    Color(0xFF6BCB77), // Green
    Color(0xFF4D96FF), // Blue
    Color(0xFF9B59B6)  // Purple
)

private val letters = listOf(
    "A", "B", "C", "D", "E", "F",
    "G", "H", "I", "J", "K", "L",
    "M", "N", "O", "P", "Q", "R",
    "S", "T", "U", "V", "W", "X",
    "Y", "Z"
)

@Composable
fun RegisterView(
    isPersian: Boolean,
    onNavigateToLogin: () -> Unit,
    onRegistered: () -> Unit,
    authViewModel: AuthViewModel
) {
    val uiState by authViewModel.uiState.collectAsState()
    val registerState = uiState.registerState
    val focusManager = LocalFocusManager.current

    var currentStep by remember { mutableStateOf(0) }
    var displayName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var selectedLetter by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val usernameValid = username.matches(Regex("^[a-z0-9_]+$"))
    val emailValid = email.contains("@") && email.contains(".")
    val passwordsMatch = password == confirmPassword && password.isNotEmpty()
    val step1Valid = displayName.isNotBlank() && usernameValid && emailValid && passwordsMatch && password.length >= 6

    LaunchedEffect(registerState) {
        when (registerState) {
            is UiState.Error -> {
                errorMessage = (registerState as UiState.Error).message
                delay(3000)
                errorMessage = null
                authViewModel.resetState()
            }
            is UiState.Success -> {
                onRegistered()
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
        Spacer(modifier = Modifier.height(48.dp))

        // Back button Row
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                if (currentStep == 0) onNavigateToLogin() else currentStep = 0
            }) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = if (isPersian) "بازگشت" else "Back",
                    tint = EkipTheme.colors.t1
                )
            }
        }

        // Progress indicator
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (currentStep >= 0) EkipTheme.colors.blue else EkipTheme.colors.sep)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (currentStep >= 1) EkipTheme.colors.blue else EkipTheme.colors.sep)
            )
            Text(
                text = "${currentStep + 1}/2",
                color = EkipTheme.colors.t3,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Title
        Text(
            text = if (isPersian) "ایجاد حساب کاربری" else "Create Account",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = EkipTheme.colors.t1,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = EkipTheme.colors.card)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
                    .animateContentSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (currentStep == 0) {
                    // Step 1: Account Info
                    Step1Content(
                        isPersian = isPersian,
                        displayName = displayName,
                        onDisplayNameChange = { displayName = it; errorMessage = null },
                        username = username,
                        onUsernameChange = { username = it.lowercase().filter { c -> c.isLetterOrDigit() || c == '_' }; errorMessage = null },
                        email = email,
                        onEmailChange = { email = it; errorMessage = null },
                        password = password,
                        onPasswordChange = { password = it; errorMessage = null },
                        confirmPassword = confirmPassword,
                        onConfirmPasswordChange = { confirmPassword = it; errorMessage = null },
                        passwordVisible = passwordVisible,
                        onPasswordVisibilityToggle = { passwordVisible = !passwordVisible },
                        usernameValid = username.isEmpty() || usernameValid,
                        emailValid = email.isEmpty() || emailValid,
                        passwordsMatch = confirmPassword.isEmpty() || passwordsMatch,
                        passwordLengthValid = password.isEmpty() || password.length >= 6
                    )
                } else {
                    // Step 2: Profile Setup - Avatar letter picker
                    Step2Content(
                        isPersian = isPersian,
                        selectedLetter = selectedLetter,
                        onLetterSelected = { selectedLetter = it }
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Error message
                if (errorMessage != null) {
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
                    Spacer(modifier = Modifier.height(16.dp))
                }

                if (currentStep == 0) {
                    // Next button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (step1Valid) EkipTheme.colors.fill else EkipTheme.colors.sep)
                            .clickable(enabled = step1Valid) {
                                focusManager.clearFocus()
                                currentStep = 1
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isPersian) "بعدی" else "Next",
                            color = if (step1Valid) EkipTheme.colors.fillText else EkipTheme.colors.t3,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    // Create Account button
                    val canCreate = selectedLetter.isNotEmpty()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (canCreate) EkipTheme.colors.fill else EkipTheme.colors.sep)
                            .clickable(enabled = canCreate && registerState !is UiState.Loading) {
                                focusManager.clearFocus()
                                authViewModel.register(email, password, username, displayName, selectedLetter)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (registerState is UiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = EkipTheme.colors.fillText,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = if (isPersian) "ایجاد حساب" else "Create Account",
                                color = if (canCreate) EkipTheme.colors.fillText else EkipTheme.colors.t3,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Login link
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (isPersian) "قبلاً ثبت‌نام کرده‌اید؟" else "Already have an account?",
                        color = EkipTheme.colors.t3,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isPersian) "ورود" else "Login",
                        color = EkipTheme.colors.blue,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { onNavigateToLogin() }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun Step1Content(
    isPersian: Boolean,
    displayName: String,
    onDisplayNameChange: (String) -> Unit,
    username: String,
    onUsernameChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    confirmPassword: String,
    onConfirmPasswordChange: (String) -> Unit,
    passwordVisible: Boolean,
    onPasswordVisibilityToggle: () -> Unit,
    usernameValid: Boolean,
    emailValid: Boolean,
    passwordsMatch: Boolean,
    passwordLengthValid: Boolean
) {
    // Display Name
    OutlinedTextField(
        value = displayName,
        onValueChange = onDisplayNameChange,
        label = { Text(if (isPersian) "نام نمایشی" else "Display Name") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        colors = fieldColors()
    )

    Spacer(modifier = Modifier.height(12.dp))

    // Username
    OutlinedTextField(
        value = username,
        onValueChange = onUsernameChange,
        label = { Text(if (isPersian) "نام کاربری" else "Username") },
        prefix = { Text("@", color = EkipTheme.colors.t3) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        isError = username.isNotEmpty() && !usernameValid,
        supportingText = if (username.isNotEmpty() && !usernameValid) {
            { Text(if (isPersian) "فقط حروف کوچک، اعداد و زیرخط" else "Only lowercase letters, numbers, and underscore") }
        } else null,
        trailingIcon = {
            AnimatedVisibility(visible = username.isNotEmpty() && usernameValid) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Valid",
                    tint = EkipTheme.colors.green,
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
        },
        colors = fieldColors()
    )

    Spacer(modifier = Modifier.height(12.dp))

    // Email
    OutlinedTextField(
        value = email,
        onValueChange = onEmailChange,
        label = { Text(if (isPersian) "ایمیل" else "Email") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next
        ),
        isError = email.isNotEmpty() && !emailValid,
        trailingIcon = {
            AnimatedVisibility(visible = email.isNotEmpty() && emailValid) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Valid",
                    tint = EkipTheme.colors.green,
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
        },
        colors = fieldColors()
    )

    Spacer(modifier = Modifier.height(12.dp))

    // Password
    OutlinedTextField(
        value = password,
        onValueChange = onPasswordChange,
        label = { Text(if (isPersian) "رمز عبور" else "Password") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Next
        ),
        isError = password.isNotEmpty() && !passwordLengthValid,
        supportingText = if (password.isNotEmpty() && !passwordLengthValid) {
            { Text(if (isPersian) "حداقل ۶ کاراکتر" else "At least 6 characters") }
        } else null,
        trailingIcon = {
            Row {
                AnimatedVisibility(visible = password.length >= 6) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Valid",
                        tint = EkipTheme.colors.green,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                }
                IconButton(onClick = onPasswordVisibilityToggle) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = if (passwordVisible) "Hide password" else "Show password",
                        tint = EkipTheme.colors.t3
                    )
                }
            }
        },
        colors = fieldColors()
    )

    Spacer(modifier = Modifier.height(12.dp))

    // Confirm Password
    OutlinedTextField(
        value = confirmPassword,
        onValueChange = onConfirmPasswordChange,
        label = { Text(if (isPersian) "تکرار رمز عبور" else "Confirm Password") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done
        ),
        isError = confirmPassword.isNotEmpty() && !passwordsMatch,
        trailingIcon = {
            AnimatedVisibility(visible = confirmPassword.isNotEmpty() && passwordsMatch) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Valid",
                    tint = EkipTheme.colors.green,
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
        },
        colors = fieldColors()
    )
}

@Composable
private fun Step2Content(
    isPersian: Boolean,
    selectedLetter: String,
    onLetterSelected: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (isPersian) "انتخاب حرف آواتار" else "Choose Avatar Letter",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = EkipTheme.colors.t1
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (isPersian) "یک حرف برای آواتار خود انتخاب کنید" else "Pick a letter for your avatar",
            fontSize = 14.sp,
            color = EkipTheme.colors.t3
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Selected letter preview
        if (selectedLetter.isNotEmpty()) {
            val colorIndex = letters.indexOf(selectedLetter) % avatarColors.size
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(avatarColors[colorIndex]),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = selectedLetter,
                    color = Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
        }

        // Color circles with first letter
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            avatarColors.forEachIndexed { index, color ->
                val letter = letters.getOrElse(index) { letters[index % letters.size] }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(color)
                        .then(
                            if (selectedLetter == letter) {
                                Modifier.border(3.dp, Color.White, CircleShape)
                            } else Modifier
                        )
                        .clickable { onLetterSelected(letter) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = letter,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Scrollable letter grid for remaining letters
        val remainingLetters = letters.drop(avatarColors.size)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            remainingLetters.take(6).forEach { letter ->
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .padding(4.dp)
                        .clip(CircleShape)
                        .background(EkipTheme.colors.sep)
                        .then(
                            if (selectedLetter == letter) {
                                Modifier.border(2.dp, EkipTheme.colors.blue, CircleShape)
                            } else Modifier
                        )
                        .clickable { onLetterSelected(letter) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = letter,
                        color = EkipTheme.colors.t1,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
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
    unfocusedTextColor = EkipTheme.colors.t1,
    errorBorderColor = EkipTheme.colors.red,
    errorLabelColor = EkipTheme.colors.red
)
