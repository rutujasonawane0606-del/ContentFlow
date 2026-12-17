package com.contentflow.app.ui.account

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.contentflow.app.domain.model.AuthUser
import com.contentflow.app.platform.DateFormatter
import com.contentflow.app.ui.components.CreatorIcons
import com.contentflow.app.ui.theme.CreatorColors
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSyncScreen(
    onBack: () -> Unit,
    viewModel: AccountSyncViewModel = koinViewModel()
) {
    val user by viewModel.currentUser.collectAsStateWithLifecycle()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = CreatorColors.ObsidianBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CreatorColors.GlassSurface,
                    titleContentColor = CreatorColors.TextPrimary
                ),
                title = {
                    Text(
                        text = "Creator Account & Sync",
                        style = MaterialTheme.typography.titleMedium,
                        color = CreatorColors.TextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            CreatorIcons.ArrowBack,
                            contentDescription = "Back",
                            tint = CreatorColors.TextPrimary
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(CreatorColors.ScreenBgTop, CreatorColors.ObsidianBg)
                    )
                )
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Firebase Configuration Banner if google-services.json not yet added
            if (!viewModel.isFirebaseConfigured) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CreatorColors.SpotlightStart),
                    border = BorderStroke(1.dp, CreatorColors.IndigoPrimary.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Offline Local Mode Active",
                            style = MaterialTheme.typography.titleMedium,
                            color = CreatorColors.IndigoDeep
                        )
                        Text(
                            text = "To activate Firebase Email/Google Login & Cloud Firestore sync on Android:\n" +
                                "1. Enable Email/Password & Google Sign-In in Firebase Console.\n" +
                                "2. Enable Cloud Firestore Database.\n" +
                                "3. Place google-services.json inside androidApp/ and rebuild.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CreatorColors.TextSecondary
                        )
                    }
                }
            }

            if (user != null) {
                SignedInAccountCard(
                    user = user!!,
                    state = state,
                    onSyncNow = viewModel::syncNow,
                    onSignOut = viewModel::signOut
                )
            } else {
                AuthFormCard(
                    state = state,
                    isFirebaseConfigured = viewModel.isFirebaseConfigured,
                    onToggleMode = viewModel::setSignUpMode,
                    onNameChange = viewModel::updateName,
                    onEmailChange = viewModel::updateEmail,
                    onPasswordChange = viewModel::updatePassword,
                    onSubmitEmail = viewModel::submitEmailAuth,
                    onGoogleSignIn = viewModel::signInWithGoogle,
                    onForgotPassword = viewModel::sendPasswordReset
                )
            }

            state.errorMessage?.let { msg ->
                Surface(
                    color = CreatorColors.DangerRed.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CreatorColors.DangerRed.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = msg,
                        color = CreatorColors.DangerRed,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            state.statusMessage?.let { msg ->
                Surface(
                    color = CreatorColors.MintGreen.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CreatorColors.MintGreen.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            CreatorIcons.Check,
                            contentDescription = null,
                            tint = CreatorColors.MintGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = msg,
                            color = CreatorColors.TextPrimary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SignedInAccountCard(
    user: AuthUser,
    state: AccountSyncUiState,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CreatorColors.GlassSurface),
        border = BorderStroke(1.dp, CreatorColors.GlassBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(CreatorColors.IndigoPrimary, CreatorColors.CoralAccent)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = user.initials,
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = user.displayName.ifBlank { "Creator Account" },
                        style = MaterialTheme.typography.titleLarge,
                        color = CreatorColors.TextPrimary
                    )
                    Text(
                        text = user.email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CreatorColors.TextSecondary
                    )
                    Surface(
                        color = CreatorColors.MintGreen.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "Cloud Sync Active",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF047857),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            state.lastSyncReport?.let { report ->
                Text(
                    text = "Last synced: ${DateFormatter.formatDateTime(report.timestampMillis)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CreatorColors.TextMuted
                )
            }

            Button(
                onClick = onSyncNow,
                enabled = !state.isBusy,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CreatorColors.IndigoPrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text("Sync Now (Upload & Download)", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onSignOut,
                enabled = !state.isBusy,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Sign Out", color = CreatorColors.DangerRed)
            }
        }
    }
}

@Composable
private fun AuthFormCard(
    state: AccountSyncUiState,
    isFirebaseConfigured: Boolean,
    onToggleMode: (Boolean) -> Unit,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmitEmail: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onForgotPassword: () -> Unit
) {
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = CreatorColors.GlassSurface,
        unfocusedContainerColor = CreatorColors.GlassSurface,
        focusedBorderColor = CreatorColors.IndigoPrimary,
        unfocusedBorderColor = CreatorColors.GlassBorder
    )

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CreatorColors.GlassSurface),
        border = BorderStroke(1.dp, CreatorColors.GlassBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Sign In / Create Account Switcher
            Surface(
                color = CreatorColors.ChipSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CreatorColors.GlassBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(false to "Sign In", true to "Create Account").forEach { (signUpFlag, label) ->
                        val selected = state.isSignUpMode == signUpFlag
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .then(
                                    if (selected) {
                                        Modifier.background(
                                            Brush.horizontalGradient(
                                                listOf(CreatorColors.IndigoPrimary, CreatorColors.CoralAccent)
                                            )
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { onToggleMode(signUpFlag) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.White else CreatorColors.TextSecondary
                            )
                        }
                    }
                }
            }

            if (state.isSignUpMode) {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = onNameChange,
                    label = { Text("Creator Name") },
                    placeholder = { Text("उदा. Rutuja Sonawane") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors
                )
            }

            OutlinedTextField(
                value = state.email,
                onValueChange = onEmailChange,
                label = { Text("Email") },
                placeholder = { Text("creator@example.com") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors
            )

            OutlinedTextField(
                value = state.password,
                onValueChange = onPasswordChange,
                label = { Text("Password") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors
            )

            if (!state.isSignUpMode) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onForgotPassword, enabled = !state.isBusy) {
                        Text("Forgot Password?", color = CreatorColors.IndigoDeep)
                    }
                }
            }

            Button(
                onClick = onSubmitEmail,
                enabled = !state.isBusy,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CreatorColors.IndigoPrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                if (state.isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = if (state.isSignUpMode) "Create Account" else "Sign In with Email",
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onGoogleSignIn,
                enabled = !state.isBusy,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CreatorColors.GlassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = if (isFirebaseConfigured) "G   Continue with Google" else "G   Continue with Google (Setup Needed)",
                    color = CreatorColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
