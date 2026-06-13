package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FirebaseManager
import com.example.ui.theme.*

enum class AuthMode {
    SIGN_IN, SIGN_UP, FORGOT_PASSWORD
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    var mode by remember { mutableStateOf(AuthMode.SIGN_IN) }
    val context = LocalContext.current
    
    // Form States
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    
    // Local Error States
    var emailError by remember { mutableStateOf("") }
    var passwordError by remember { mutableStateOf("") }
    var usernameError by remember { mutableStateOf("") }

    // Clear errors on tab or status shift
    LaunchedEffect(mode) {
        emailError = ""
        passwordError = ""
        usernameError = ""
        password = ""
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        // Decorative Ambient Background Gradients
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(350.dp)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            PrimaryIndigo.copy(alpha = 0.18f),
                            Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(300.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AccentPurple.copy(alpha = 0.12f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .statusBarsPadding()
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(20.dp))
            
            // Icon Logo
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(PrimaryIndigo, AccentPurple)
                        ),
                        shape = RoundedCornerShape(20.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MonetizationOn,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(36.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            GradientTitle(text = "Reward Cash")
            Text(
                text = "Premium Earnings Dashboard",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(32.dp))

            GlassCard {
                Text(
                    text = when (mode) {
                        AuthMode.SIGN_IN -> "Welcome Back"
                        AuthMode.SIGN_UP -> "Create Account"
                        AuthMode.FORGOT_PASSWORD -> "Reset Password"
                    },
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Text(
                    text = when (mode) {
                        AuthMode.SIGN_IN -> "Enter your workspace credentials to access dashboard"
                        AuthMode.SIGN_UP -> "Join the network to start generating and tracking premium ads rewards"
                        AuthMode.FORGOT_PASSWORD -> "Enter your email addresses to deliver secure password recovery links"
                    },
                    color = TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(bottom = 24.dp)
                )

                if (mode == AuthMode.SIGN_UP) {
                    PremiumTextField(
                        value = username,
                        onValueChange = {
                            username = it
                            usernameError = ""
                        },
                        label = "Username",
                        placeholder = "e.g. John Doe",
                        leadingIcon = {
                            Icon(Icons.Default.Person, contentDescription = null, tint = TextSecondary)
                        },
                        isError = usernameError.isNotEmpty(),
                        errorMessage = usernameError
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                PremiumTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        emailError = ""
                    },
                    label = "Email Address",
                    placeholder = "john@example.com",
                    leadingIcon = {
                        Icon(Icons.Default.Email, contentDescription = null, tint = TextSecondary)
                    },
                    isError = emailError.isNotEmpty(),
                    errorMessage = emailError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )

                if (mode != AuthMode.FORGOT_PASSWORD) {
                    Spacer(modifier = Modifier.height(16.dp))
                    PremiumTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            passwordError = ""
                        },
                        label = "Password",
                        placeholder = "••••••••",
                        leadingIcon = {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = TextSecondary)
                        },
                        trailingIcon = {
                            val tint = if (showPassword) PrimaryIndigo else TextSecondary
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = "Toggle password visibility",
                                    tint = tint
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        isError = passwordError.isNotEmpty(),
                        errorMessage = passwordError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )
                }

                if (mode == AuthMode.SIGN_IN) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Text(
                            text = "Forgot Password?",
                            color = PrimaryIndigo,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clickable { mode = AuthMode.FORGOT_PASSWORD }
                                .padding(vertical = 4.dp, horizontal = 8.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                PremiumButton(
                    text = when (mode) {
                        AuthMode.SIGN_IN -> "Sign In to Workspace"
                        AuthMode.SIGN_UP -> "Sign Up & Start Earning"
                        AuthMode.FORGOT_PASSWORD -> "Send Recovery Link"
                    },
                    onClick = {
                        // Validation
                        var valid = true
                        if (email.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                            emailError = "Please specify a valid email address."
                            valid = false
                        }
                        if (mode != AuthMode.FORGOT_PASSWORD && password.length < 6) {
                            passwordError = "Password must consist of at least 6 characters."
                            valid = false
                        }
                        if (mode == AuthMode.SIGN_UP && username.isBlank()) {
                            usernameError = "Username is required."
                            valid = false
                        }

                        if (!valid) return@PremiumButton

                        isLoading = true
                        when (mode) {
                            AuthMode.SIGN_IN -> {
                                FirebaseManager.loginUser(email.trim(), password,
                                    onSuccess = {
                                        isLoading = false
                                        Toast.makeText(context, "Successfully Logged In!", Toast.LENGTH_SHORT).show()
                                        onAuthSuccess()
                                    },
                                    onFailure = { err ->
                                        isLoading = false
                                        // Specific Firebase Error handling explicitly mapping
                                        if (err.contains("Password", ignoreCase = true) || err.contains("credit", ignoreCase = true) || err.contains("wrong", ignoreCase = true)) {
                                            passwordError = "Incorrect Password. Please try again."
                                        } else if (err.contains("User", ignoreCase = true) || err.contains("exist", ignoreCase = true) || err.contains("no user", ignoreCase = true)) {
                                            emailError = "No account found matching this email."
                                        } else if (err.contains("Email", ignoreCase = true) || err.contains("invalid", ignoreCase = true)) {
                                            emailError = "Invalid email format."
                                        } else {
                                            Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                        }
                                    }
                                )
                            }
                            AuthMode.SIGN_UP -> {
                                FirebaseManager.registerUser(username.trim(), email.trim(), password,
                                    onSuccess = {
                                        isLoading = false
                                        Toast.makeText(context, "Account Successfully Created! Welcome aboard.", Toast.LENGTH_LONG).show()
                                        onAuthSuccess()
                                    },
                                    onFailure = { err ->
                                        isLoading = false
                                        if (err.contains("already", ignoreCase = true) || err.contains("use", ignoreCase = true)) {
                                            emailError = "Email address already registered."
                                        } else {
                                            Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                        }
                                    }
                                )
                            }
                            AuthMode.FORGOT_PASSWORD -> {
                                FirebaseManager.resetPassword(email.trim(),
                                    onSuccess = {
                                        isLoading = false
                                        Toast.makeText(context, "Password reset link sent to your email!", Toast.LENGTH_LONG).show()
                                        mode = AuthMode.SIGN_IN
                                    },
                                    onFailure = { err ->
                                        isLoading = false
                                        if (err.contains("not found", ignoreCase = true) || err.contains("no user", ignoreCase = true)) {
                                            emailError = "No user found matching this address."
                                        } else {
                                            Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                        }
                                    }
                                )
                            }
                        }
                    },
                    isLoading = isLoading,
                    backgroundColor = PrimaryIndigo
                )

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when (mode) {
                            AuthMode.SIGN_IN -> "Don't have an account? Sign Up"
                            AuthMode.SIGN_UP -> "Already have an account? Sign In"
                            AuthMode.FORGOT_PASSWORD -> "Remember credentials? Back to Sign In"
                        },
                        color = TextSecondary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clickable {
                                mode = when (mode) {
                                    AuthMode.SIGN_IN -> AuthMode.SIGN_UP
                                    AuthMode.SIGN_UP -> AuthMode.SIGN_IN
                                    AuthMode.FORGOT_PASSWORD -> AuthMode.SIGN_IN
                                }
                            }
                            .padding(8.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}
