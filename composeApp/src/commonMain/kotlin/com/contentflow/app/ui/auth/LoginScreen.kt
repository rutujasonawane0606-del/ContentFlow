package com.contentflow.app.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.contentflow.app.ui.account.AccountSyncViewModel
import com.contentflow.app.ui.account.AuthFormCard
import com.contentflow.app.ui.components.CreatorIcons
import com.contentflow.app.ui.theme.CreatorColors
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onContinueOffline: () -> Unit,
    viewModel: AccountSyncViewModel = koinViewModel()
) {
    val user by viewModel.currentUser.collectAsStateWithLifecycle()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Automatically advance to Home once authentication & initial cloud sync finish
    LaunchedEffect(user, state.isBusy) {
        if (user != null && !state.isBusy) {
            onLoginSuccess()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        CreatorColors.ScreenBgTop,
                        CreatorColors.ObsidianBg,
                        CreatorColors.SpotlightEnd
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(6.dp))

            // Brand Header
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = RoundedCornerShape(18.dp),
                        ambientColor = CreatorColors.BrandLogoStart,
                        spotColor = CreatorColors.BrandLogoEnd
                    )
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(CreatorColors.BrandLogoStart, CreatorColors.BrandLogoEnd)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = CreatorIcons.PlayMark,
                    contentDescription = "ContentFlow",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Welcome to ContentFlow",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = CreatorColors.TextPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Sign in to sync your scripts, captions, ideas & schedule across devices.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CreatorColors.TextSecondary,
                    textAlign = TextAlign.Center
                )
            }

            if (!viewModel.isFirebaseConfigured) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CreatorColors.SpotlightStart),
                    border = BorderStroke(1.dp, CreatorColors.IndigoPrimary.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Offline Local Mode Ready",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = CreatorColors.IndigoDeep
                        )
                        Text(
                            text = "Firebase Cloud Sync runs on Android. On Desktop or offline devices, tap Continue without signing in below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CreatorColors.TextSecondary
                        )
                    }
                }
            }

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

            state.errorMessage?.let { msg ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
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
                    modifier = Modifier.fillMaxWidth(),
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

            TextButton(
                onClick = onContinueOffline,
                enabled = !state.isBusy
            ) {
                Text(
                    text = "Continue without signing in →",
                    style = MaterialTheme.typography.labelLarge,
                    color = CreatorColors.TextSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
