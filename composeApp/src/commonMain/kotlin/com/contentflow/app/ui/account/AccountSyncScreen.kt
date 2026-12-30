package com.contentflow.app.ui.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.contentflow.app.domain.model.AuthUser
import com.contentflow.app.platform.CloudSyncStatus
import com.contentflow.app.platform.DateFormatter
import com.contentflow.app.ui.components.CreatorIcons
import com.contentflow.app.ui.theme.CreatorColors
import com.contentflow.app.ui.theme.creatorSwitchColors
import org.koin.compose.viewmodel.koinViewModel

private enum class AccountSectionOption {
    DARK_MODE,
    ACCOUNT,
    FEEDBACK
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSyncScreen(
    onBack: () -> Unit,
    viewModel: AccountSyncViewModel = koinViewModel()
) {
    val user by viewModel.currentUser.collectAsStateWithLifecycle()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val cloudSyncStatus by viewModel.cloudSyncStatus.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()
    var expandedOption by remember { mutableStateOf<AccountSectionOption?>(null) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(user?.uid, pendingSyncCount) {
        if (user != null && pendingSyncCount > 0) {
            viewModel.syncPendingIfNeeded()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = CreatorColors.ObsidianBg,
        topBar = {
            Column {
                TopAppBar(
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = CreatorColors.ScreenBgTop,
                        titleContentColor = CreatorColors.TextPrimary
                    ),
                    title = {
                        Text(
                            text = "Creator Account & Sync",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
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
                HorizontalDivider(
                    thickness = 1.dp,
                    color = CreatorColors.GlassBorder.copy(alpha = 0.7f)
                )
            }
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
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Option 1: Dark Mode / Appearance
            AccountOptionRowCard(
                title = "Dark Mode",
                subtitle = if (isDarkMode) "Dark Neon Studio (On)" else "Vibrant Aurora Light (Off)",
                icon = CreatorIcons.DarkMode,
                badgeColor = CreatorColors.IndigoPrimary,
                expanded = expandedOption == AccountSectionOption.DARK_MODE,
                onClick = {
                    expandedOption = if (expandedOption == AccountSectionOption.DARK_MODE) {
                        null
                    } else {
                        AccountSectionOption.DARK_MODE
                    }
                }
            )
            if (expandedOption == AccountSectionOption.DARK_MODE) {
                AppearanceThemeCard(
                    isDarkMode = isDarkMode,
                    onToggleDarkMode = viewModel::setDarkMode
                )
            }

            // Option 2: Creator Account & Cloud Sync
            AccountOptionRowCard(
                title = "Account",
                subtitle = user?.let { "${it.displayName.ifBlank { it.email }} • Signed In" }
                    ?: if (viewModel.isFirebaseConfigured) "For Backup"
                    else "Offline Local Mode • Backup",
                icon = CreatorIcons.Person,
                badgeColor = if (user != null) CreatorColors.MintGreen else CreatorColors.IndigoPrimary,
                expanded = expandedOption == AccountSectionOption.ACCOUNT,
                onClick = {
                    expandedOption = if (expandedOption == AccountSectionOption.ACCOUNT) {
                        null
                    } else {
                        AccountSectionOption.ACCOUNT
                    }
                }
            )
            if (expandedOption == AccountSectionOption.ACCOUNT) {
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
                        cloudSyncStatus = cloudSyncStatus,
                        pendingSyncCount = pendingSyncCount,
                        onSyncNow = viewModel::syncNow,
                        onSignOut = { showSignOutDialog = true },
                        onDeleteAccount = { showDeleteAccountDialog = true }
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
            }

            // Option 3: Feedback & Feature Requests
            AccountOptionRowCard(
                title = "Feedback & Feature Requests",
                subtitle = "Share ideas, bug reports or requests • v${ContentFlowSupportConfig.APP_VERSION}",
                icon = CreatorIcons.Ideas,
                badgeColor = CreatorColors.CoralAccent,
                expanded = expandedOption == AccountSectionOption.FEEDBACK,
                onClick = {
                    expandedOption = if (expandedOption == AccountSectionOption.FEEDBACK) {
                        null
                    } else {
                        AccountSectionOption.FEEDBACK
                    }
                }
            )
            if (expandedOption == AccountSectionOption.FEEDBACK) {
                InlineFeedbackBox(
                    supportEmail = ContentFlowSupportConfig.SUPPORT_EMAIL,
                    onSendEmail = { category, message ->
                        viewModel.sendFeedbackViaEmail(category, message)
                    }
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

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            containerColor = CreatorColors.GlassSurface,
            titleContentColor = CreatorColors.TextPrimary,
            textContentColor = CreatorColors.TextSecondary,
            title = {
                Text(
                    text = "Delete Cloud Account?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "This permanently deletes your Firebase account and synced cloud backup. Your local scripts saved on this device will remain untouched."
                )
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) {
                    Text("Cancel", color = CreatorColors.TextSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAccountDialog = false
                        viewModel.deleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CreatorColors.DangerRed,
                        contentColor = Color.White
                    )
                ) {
                    Text("Delete Account", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            containerColor = CreatorColors.GlassSurface,
            titleContentColor = CreatorColors.TextPrimary,
            textContentColor = CreatorColors.TextSecondary,
            title = {
                Text(
                    text = "Sign Out?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Your synced scripts stay backed up in the cloud. Choose whether to keep an offline copy on this phone or clear local device data."
                    )
                    Button(
                        onClick = {
                            showSignOutDialog = false
                            viewModel.signOut(clearLocalData = false)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CreatorColors.ButtonPrimary,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Sign Out & Keep Local Copy", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            showSignOutDialog = false
                            viewModel.signOut(clearLocalData = true)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CreatorColors.DangerRed.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = CreatorColors.DangerRed
                        )
                    ) {
                        Text("Sign Out & Clear Device Data", fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Cancel", color = CreatorColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SignedInAccountCard(
    user: AuthUser,
    state: AccountSyncUiState,
    cloudSyncStatus: CloudSyncStatus,
    pendingSyncCount: Int,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val badgeBg: Color
    val badgeColor: Color
    val badgeText: String
    val showRetryAction: Boolean
    when {
        cloudSyncStatus.isSyncing || state.isBusy -> {
            badgeBg = CreatorColors.SkyBlue.copy(alpha = 0.14f)
            badgeColor = CreatorColors.SkyBlue
            badgeText = "Backing up automatically..."
            showRetryAction = false
        }
        cloudSyncStatus.lastError != null -> {
            badgeBg = CreatorColors.DangerRed.copy(alpha = 0.14f)
            badgeColor = CreatorColors.DangerRed
            badgeText = "Backup paused (offline / retry)"
            showRetryAction = true
        }
        pendingSyncCount > 0 -> {
            badgeBg = CreatorColors.AmberGold.copy(alpha = 0.14f)
            badgeColor = CreatorColors.AmberGold
            badgeText = "Auto-backup in progress..."
            showRetryAction = false
        }
        else -> {
            badgeBg = CreatorColors.MintGreen.copy(alpha = 0.14f)
            badgeColor = CreatorColors.MintGreen
            badgeText = "Auto-Backup On ✓"
            showRetryAction = false
        }
    }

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

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = badgeBg,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelMedium,
                                color = badgeColor,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        if (showRetryAction && !state.isBusy) {
                            Text(
                                text = "Retry",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = CreatorColors.IndigoPrimary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onSyncNow)
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            cloudSyncStatus.lastError?.let { syncErr ->
                Surface(
                    color = CreatorColors.DangerRed.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CreatorColors.DangerRed.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = syncErr,
                        style = MaterialTheme.typography.bodySmall,
                        color = CreatorColors.DangerRed,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            val lastSyncMillis = state.lastSyncReport?.timestampMillis ?: cloudSyncStatus.lastSyncedAtMillis
            Text(
                text = if (lastSyncMillis != null) {
                    "Scripts & studio assets back up automatically • ${DateFormatter.formatDateTime(lastSyncMillis)}"
                } else {
                    "Scripts & studio assets back up automatically whenever online"
                },
                style = MaterialTheme.typography.labelMedium,
                color = CreatorColors.TextMuted
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onSignOut,
                    enabled = !state.isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Sign Out", color = CreatorColors.TextPrimary)
                }
                OutlinedButton(
                    onClick = onDeleteAccount,
                    enabled = !state.isBusy,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CreatorColors.DangerRed.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Delete Account", color = CreatorColors.DangerRed)
                }
            }
        }
    }
}

@Composable
internal fun AuthFormCard(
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
        focusedBorderColor = CreatorColors.InputFocusOutline,
        unfocusedBorderColor = CreatorColors.GlassBorder,
        focusedLabelColor = CreatorColors.InputFocusOutline,
        cursorColor = CreatorColors.InputFocusOutline
    )
    var passwordVisible by remember { mutableStateOf(false) }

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
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) CreatorIcons.VisibilityOff else CreatorIcons.Visibility,
                            contentDescription = if (passwordVisible) "Hide password" else "Show password",
                            tint = CreatorColors.TextSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                },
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
                    containerColor = CreatorColors.ButtonPrimary,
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


@Composable
private fun AccountOptionRowCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeColor: Color,
    expanded: Boolean,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (expanded) CreatorColors.GlassElevated else CreatorColors.GlassSurface
        ),
        border = BorderStroke(
            width = if (expanded) 1.2.dp else 1.dp,
            color = if (expanded) badgeColor.copy(alpha = 0.55f) else CreatorColors.GlassBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = badgeColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = CreatorColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = CreatorColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = CreatorIcons.ChevronRight,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = if (expanded) badgeColor else CreatorColors.TextMuted,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(if (expanded) 90f else 0f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InlineFeedbackBox(
    supportEmail: String,
    onSendEmail: (category: String, message: String) -> Unit
) {
    val categories = listOf("Feature Request", "Video Recorder", "Bug Report")
    var selectedCategory by remember { mutableStateOf(categories.first()) }
    var message by remember { mutableStateOf("") }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CreatorColors.GlassSurface),
        border = BorderStroke(1.dp, CreatorColors.CoralAccent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Send Feedback or Feature Idea",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = CreatorColors.TextPrimary
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { cat ->
                    val selected = selectedCategory == cat
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = cat },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = CreatorColors.ChipSurface,
                            labelColor = CreatorColors.TextSecondary,
                            selectedContainerColor = CreatorColors.ButtonPrimary,
                            selectedLabelColor = Color.White
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = CreatorColors.GlassBorder,
                            selectedBorderColor = CreatorColors.ButtonPrimary
                        ),
                        label = { Text(cat) }
                    )
                }
            }

            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                label = { Text("Your idea or feedback") },
                placeholder = { Text("e.g. Add landscape mode in Video Recorder or Hindi templates...") },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CreatorColors.ObsidianBg,
                    unfocusedContainerColor = CreatorColors.ObsidianBg,
                    focusedBorderColor = CreatorColors.InputFocusOutline,
                    unfocusedBorderColor = CreatorColors.GlassBorder,
                    focusedLabelColor = CreatorColors.InputFocusOutline,
                    cursorColor = CreatorColors.InputFocusOutline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 110.dp, max = 175.dp)
            )

            Button(
                onClick = {
                    val text = message
                    message = ""
                    onSendEmail(selectedCategory, text)
                },
                enabled = message.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CreatorColors.ButtonPrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Text(
                    text = "Send Email",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            Text(
                text = "Support: $supportEmail",
                style = MaterialTheme.typography.labelSmall,
                color = CreatorColors.TextMuted
            )
        }
    }
}

@Composable
private fun AppearanceThemeCard(
    isDarkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CreatorColors.GlassSurface),
        border = BorderStroke(
            width = 1.2.dp,
            color = if (isDarkMode) CreatorColors.ButtonPrimary.copy(alpha = 0.45f) else CreatorColors.GlassBorder
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            CreatorColors.SpotlightStart.copy(alpha = 0.65f),
                            CreatorColors.GlassSurface
                        )
                    )
                )
                .clickable(onClick = { onToggleDarkMode(!isDarkMode) })
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        color = CreatorColors.ButtonPrimary.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, CreatorColors.ButtonPrimary.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "APPEARANCE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = CreatorColors.CoralAccent,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "Dark Studio Mode",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = CreatorColors.TextPrimary
                    )
                    Text(
                        text = if (isDarkMode) {
                            "Active: Dark Neon Studio (ideal for shooting & night)"
                        } else {
                            "Active: Vibrant Aurora Light (ideal for bright daytime)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = CreatorColors.TextSecondary
                    )
                }

                Switch(
                    checked = isDarkMode,
                    onCheckedChange = onToggleDarkMode,
                    colors = creatorSwitchColors()
                )
            }
        }
    }
}
