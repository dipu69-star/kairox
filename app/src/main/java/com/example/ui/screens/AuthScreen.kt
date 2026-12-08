package com.example.ui.screens

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.remote.onGoogleSignInClicked
import com.example.data.remote.registerWithEmail
import com.example.data.remote.sendPasswordResetEmail
import com.example.data.remote.signInWithEmail
import com.example.ui.theme.KairoxAccent

private enum class AuthView { WELCOME, LOGIN, REGISTER }

/**
 * Auth (1.9.0, AnimeX theme): a Welcome view — KaiRox sky K logo mark,
 * wordmark, Log In / Create Account / Continue as Guest — switching to
 * Login and Register views in the theme's form design. Both views
 * carry the theme's email + password form wired to Firebase Auth
 * (signInWithEmail / registerWithEmail — Email/Password is enabled on
 * the project) AND the Google flow ([onGoogleSignInClicked]) the
 * previous screen used, with its exact loading, error and
 * cancellation handling; login also offers password reset. Continue
 * as Guest simply leaves the screen via the back dispatcher — guests
 * were never forced to sign in, and dismissing this screen without
 * auth is exactly what the system back button did before.
 *
 * 1.9.1: this screen is ALSO the app's entry gate (the AnimeX theme
 * opens Splash → Welcome → Login/Register). In that role there is no
 * back stack to pop, so the host passes [onGuestContinue] — Continue
 * as Guest then enters the shell directly instead of dispatching a
 * back press that would finish the activity.
 */
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onOpenAbout: () -> Unit,
    onGuestContinue: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    var view by remember { mutableStateOf(AuthView.WELCOME) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    val startEmailAuth: (String, String, String) -> Unit = { name, email, password ->
        isLoading = true
        errorMessage = null
        infoMessage = null
        if (view == AuthView.REGISTER) {
            registerWithEmail(
                displayName = name,
                email = email,
                password = password,
                scope = scope,
                onAuthSuccess = {
                    isLoading = false
                    onAuthSuccess()
                },
                onAuthError = { msg ->
                    isLoading = false
                    errorMessage = msg
                }
            )
        } else {
            signInWithEmail(
                email = email,
                password = password,
                scope = scope,
                onAuthSuccess = {
                    isLoading = false
                    onAuthSuccess()
                },
                onAuthError = { msg ->
                    isLoading = false
                    errorMessage = msg
                }
            )
        }
    }

    val forgotPassword: (String) -> Unit = { email ->
        if (email.isBlank()) {
            errorMessage = "Enter your email above first, then tap Forgot password."
        } else {
            errorMessage = null
            sendPasswordResetEmail(email, scope) { msg -> infoMessage = msg }
        }
    }

    val startGoogleAuth: () -> Unit = {
        isLoading = true
        errorMessage = null
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isLoading = false
                errorMessage = "Sign-in was cancelled. Select a Google account to continue."
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_splash_backdrop),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.28f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xBB0B0B0E),
                            Color(0xEE0B0B0E),
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onOpenAbout,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("auth_about_button")
                ) {
                    Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("About")
                }
            }

            when (view) {
                AuthView.WELCOME -> AuthWelcomeView(
                    onLogin = { errorMessage = null; view = AuthView.LOGIN },
                    onRegister = { errorMessage = null; view = AuthView.REGISTER },
                    onGuest = {
                        if (onGuestContinue != null) {
                            onGuestContinue()
                        } else {
                            backDispatcher?.onBackPressed()
                        }
                    }
                )

                AuthView.LOGIN, AuthView.REGISTER -> AuthFormView(
                    isRegistrationMode = view == AuthView.REGISTER,
                    isLoading = isLoading,
                    errorMessage = errorMessage,
                    infoMessage = infoMessage,
                    onBack = { errorMessage = null; infoMessage = null; view = AuthView.WELCOME },
                    onEmailAuth = startEmailAuth,
                    onForgotPassword = forgotPassword,
                    onGoogleAuth = startGoogleAuth,
                    onSwitchMode = {
                        errorMessage = null
                        infoMessage = null
                        view = if (view == AuthView.LOGIN) AuthView.REGISTER else AuthView.LOGIN
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Powered by KaiRox & Firebase Auth",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** AnimeX LogoMark, KaiRox edition: the sky K logo in a rounded square. */
@Composable
private fun KaiRoxLogoMark(size: Int = 84) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape((size / 4).dp))
            .background(
                Brush.linearGradient(listOf(Color(0xFF0A1120), Color(0xFF0C4A6E)))
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_anifam_logo),
            contentDescription = "KaiRox Logo",
            modifier = Modifier
                .size((size - 12).dp)
                .clip(RoundedCornerShape(((size / 4) - 4).dp))
        )
    }
}

@Composable
private fun AuthWelcomeView(
    onLogin: () -> Unit,
    onRegister: () -> Unit,
    onGuest: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.height(40.dp))
        KaiRoxLogoMark(104)
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "KaiRox",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Black,
            fontSize = 34.sp,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Welcome to KaiRox",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Discover, stream and share anime with the KaiRox community. " +
                "Guests can explore everything — sign in to sync your Watchlist, " +
                "Favorites and Episode Progress across devices.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = onLogin,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Log In", fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = onRegister,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Create Account")
        }
        TextButton(onClick = onGuest) { Text("Continue as Guest") }
    }
}

@Composable
private fun AuthFormView(
    isRegistrationMode: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    infoMessage: String?,
    onBack: () -> Unit,
    onEmailAuth: (String, String, String) -> Unit,
    onForgotPassword: (String) -> Unit,
    onGoogleAuth: () -> Unit,
    onSwitchMode: () -> Unit
) {
    var name by remember(isRegistrationMode) { mutableStateOf("") }
    var email by remember(isRegistrationMode) { mutableStateOf("") }
    var password by remember(isRegistrationMode) { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxWidth()) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Spacer(modifier = Modifier.height(12.dp))
        KaiRoxLogoMark(64)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = if (isRegistrationMode) "Create Account" else "Log In",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = if (isRegistrationMode) {
                "Create your KaiRox account to sync your Watchlist, Favorites, and Episode Progress across devices."
            } else {
                "Welcome back to KaiRox. Sign in to sync your personal library."
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(24.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            AuthBenefitRow("Sync Watch History & Continue Watching")
            AuthBenefitRow("Personal Watchlist & Favorite Anime")
            AuthBenefitRow("Adaptive HLS Playback & Subtitles")
        }

        Spacer(modifier = Modifier.height(24.dp))

        val shownError = localError ?: errorMessage
        if (shownError != null) {
            Surface(
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
            ) {
                Text(
                    text = shownError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        if (infoMessage != null) {
            Surface(
                color = KairoxAccent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
            ) {
                Text(
                    text = infoMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // AnimeX email form (name only when registering).
        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            focusedBorderColor = KairoxAccent,
            unfocusedBorderColor = Color.Transparent
        )
        if (isRegistrationMode) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Display Name") },
                singleLine = true,
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_name_field")
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            singleLine = true,
            enabled = !isLoading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_email_field")
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            singleLine = true,
            enabled = !isLoading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = if (passwordVisible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) {
                            Icons.Filled.VisibilityOff
                        } else {
                            Icons.Filled.Visibility
                        },
                        contentDescription = if (passwordVisible) "Hide password" else "Show password"
                    )
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_password_field")
        )

        if (!isRegistrationMode) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = { onForgotPassword(email) }) {
                    Text("Forgot password?", color = KairoxAccent)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = {
                localError = when {
                    isRegistrationMode && name.isBlank() -> "Please enter a display name."
                    email.isBlank() || !email.contains("@") -> "Please enter a valid email address."
                    password.length < 6 -> "Password must be at least 6 characters."
                    else -> null
                }
                if (localError == null) onEmailAuth(name, email, password)
            },
            enabled = !isLoading,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("auth_email_submit_button")
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = Color.White,
                    strokeWidth = 2.5.dp
                )
            } else {
                Text(
                    text = if (isRegistrationMode) "Create Account" else "Log In",
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Text(
                text = "OR",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onGoogleAuth,
            enabled = !isLoading,
            colors = ButtonDefaults.buttonColors(
                containerColor = KairoxAccent,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("google_sign_in_button")
        ) {
            Icon(
                imageVector = Icons.Filled.AccountCircle,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = if (isRegistrationMode) "Register with Google" else "Sign in with Google",
                style = MaterialTheme.typography.titleMedium
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                onClick = onSwitchMode,
                modifier = Modifier.testTag(
                    if (isRegistrationMode) "auth_mode_login" else "auth_mode_register"
                )
            ) {
                Text(if (isRegistrationMode) "Already have an account? Log in" else "Create account")
            }
        }
    }
}

@Composable
private fun AuthBenefitRow(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = KairoxAccent,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
