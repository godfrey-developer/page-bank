package com.pagebank.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pagebank.app.data.security.SecuritySettings
import kotlinx.coroutines.delay

@Composable
fun PageBankSplashScreen(
    onFinished: () -> Unit
) {
    val logoScale = remember { Animatable(0.65f) }
    val textAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        logoScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
        textAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 420)
        )
        delay(850)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1A2250),
                        Color(0xFF283580),
                        Color(0xFF161C3D)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Box(modifier = Modifier.scale(logoScale.value)) {
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    shadowElevation = 12.dp
                ) {
                    Box(modifier = Modifier.padding(14.dp)) {
                        PageBankLogoMark(size = 84.dp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.alpha(textAlpha.value)
            ) {
                Text(
                    text = "Page Bank",
                    color = Color.White,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.6).sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Save  •  Preview  •  Share",
                    color = Color.White.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.bodyMedium,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(28.dp))
                LinearProgressIndicator(
                    modifier = Modifier
                        .width(120.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(50)),
                    color = Color(0xFFFF6B70),
                    trackColor = Color.White.copy(alpha = 0.18f)
                )
            }
        }

        Text(
            text = "Your personal link vault",
            color = Color.White.copy(alpha = 0.55f),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 26.dp)
                .alpha(textAlpha.value)
        )
    }
}

private data class GuideStep(
    val title: String,
    val subtitle: String,
    val tips: List<String>,
    val icon: ImageVector,
    val accent: Color
)

private val guideSteps = listOf(
    GuideStep(
        title = "Save links from any app",
        subtitle = "Keep YouTube, TikTok, Instagram, and web links in one place.",
        tips = listOf(
            "Open any video or post on YouTube, TikTok, or Instagram.",
            "Tap Share → More → Page Bank.",
            "Or tap Save Link (+) inside Page Bank to paste a copied URL."
        ),
        icon = Icons.Rounded.BookmarkAdd,
        accent = Color(0xFF2B3A8C)
    ),
    GuideStep(
        title = "Automatic website sorting",
        subtitle = "Every website you save gets its own live counter at the top.",
        tips = listOf(
            "YouTube, TikTok, and Instagram are detected automatically.",
            "Links from other sites (like Reddit, GitHub, Facebook, or news sites) automatically create a filter pill showing how many links you saved from that site.",
            "Tap any pill to view only links from that website."
        ),
        icon = Icons.Rounded.Language,
        accent = Color(0xFF0E7C7B)
    ),
    GuideStep(
        title = "Organize, preview & search",
        subtitle = "Come back to any saved post in seconds.",
        tips = listOf(
            "Page Bank fetches titles, creators, and thumbnails automatically.",
            "Add personal notes, move links into Collections, and star Favorites.",
            "Switch between full preview cards and the compact 2-column grid."
        ),
        icon = Icons.Rounded.FolderSpecial,
        accent = Color(0xFFDD2A7B)
    ),
    GuideStep(
        title = "Share links with others",
        subtitle = "Send one gem or an entire collection board.",
        tips = listOf(
            "Tap the Share icon on any card to send a formatted message & link.",
            "Choose 'Page Bank direct-save link' so other Page Bank users can import it in one tap.",
            "Open Collections and tap Share to send a numbered digest."
        ),
        icon = Icons.Rounded.Share,
        accent = Color(0xFFFF5A5F)
    ),
    GuideStep(
        title = "Protect with Password or Fingerprint",
        subtitle = "Keep your saved links private whenever you want.",
        tips = listOf(
            "Tap the Settings/Tools icon in the top bar and open Security & App Lock.",
            "Set a Password or PIN (4+ characters) and turn on Fingerprint Unlock.",
            "Use the Lock button anytime to instantly lock your Page Bank."
        ),
        icon = Icons.Rounded.Security,
        accent = Color(0xFF5D46C4)
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HowToUseSheet(
    isFirstLaunch: Boolean,
    onOpenSecurity: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var stepIndex by remember { mutableIntStateOf(0) }
    val step = guideSteps[stepIndex]

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 26.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isFirstLaunch) "Welcome to Page Bank" else "How to Use Page Bank",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                TextButton(onClick = onDismiss) {
                    Text(if (stepIndex == guideSteps.lastIndex) "Close" else "Skip")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            AnimatedContent(
                targetState = stepIndex,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "guide_step"
            ) { index ->
                val current = guideSteps[index]
                Column(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = current.accent.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = current.accent,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = current.icon,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(25.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = current.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = current.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    current.tips.forEachIndexed { idx, tip ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = current.accent.copy(alpha = 0.16f),
                                modifier = Modifier.size(24.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = current.accent
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = tip,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Page indicator dots
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                guideSteps.indices.forEach { idx ->
                    val active = idx == stepIndex
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(7.dp)
                            .width(if (active) 22.dp else 7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (active) step.accent else MaterialTheme.colorScheme.outlineVariant
                            )
                            .clickable { stepIndex = idx }
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (stepIndex > 0) {
                    OutlinedButton(
                        onClick = { stepIndex -= 1 },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(0.45f)
                    ) {
                        Text("Back")
                    }
                }
                if (stepIndex == guideSteps.lastIndex) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenSecurity()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(0.55f)
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Set Lock")
                    }
                }
                Button(
                    onClick = {
                        if (stepIndex < guideSteps.lastIndex) {
                            stepIndex += 1
                        } else {
                            onDismiss()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (stepIndex < guideSteps.lastIndex) "Next" else "Get Started")
                }
            }
        }
    }
}

@Composable
fun VaultLockScreen(
    biometricAvailable: Boolean,
    errorMessage: String?,
    onUnlockWithPassword: (String) -> Unit,
    onRequestBiometric: () -> Unit,
    onClearError: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    LaunchedEffect(biometricAvailable) {
        if (biometricAvailable) {
            onRequestBiometric()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.40f)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PageBankLogoMark(size = 64.dp)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Page Bank Locked",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (biometricAvailable) {
                    "Enter your password/PIN or use your fingerprint to unlock your saved links."
                } else {
                    "Enter your password/PIN to unlock your saved links."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(26.dp))

            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    onClearError()
                },
                label = { Text("Password or PIN") },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (password.isNotBlank()) onUnlockWithPassword(password)
                    }
                ),
                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = "Toggle password visibility"
                        )
                    }
                },
                isError = !errorMessage.isNullOrBlank(),
                supportingText = errorMessage?.let { msg -> { Text(msg) } },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = { onUnlockWithPassword(password) },
                enabled = password.isNotBlank(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Unlock Page Bank")
            }

            if (biometricAvailable) {
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedButton(
                    onClick = onRequestBiometric,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Unlock with Fingerprint")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecuritySettingsSheet(
    settings: SecuritySettings,
    hasPassword: Boolean,
    deviceSupportsBiometric: Boolean,
    onSetPassword: (String) -> Unit,
    onDisableLock: (currentPassword: String) -> Boolean,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleLockOnResume: (Boolean) -> Unit,
    onLockNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showSetPasswordForm by remember { mutableStateOf(!hasPassword) }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var disablePassword by remember { mutableStateOf("") }
    var showDisableConfirm by remember { mutableStateOf(false) }
    var showChars by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
                .navigationBarsPadding()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("Security & App Lock", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Protect Page Bank with a password/PIN or fingerprint",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (settings.isLockEnabled) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (settings.isLockEnabled) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        contentDescription = null,
                        tint = if (settings.isLockEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (settings.isLockEnabled) "App Lock is ON" else "App Lock is OFF",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = if (settings.isLockEnabled) {
                                "Your saved links require authentication to open."
                            } else {
                                "Set a password or PIN below to lock Page Bank."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (settings.isLockEnabled) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (deviceSupportsBiometric) onToggleBiometric(!settings.isBiometricEnabled)
                        }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Fingerprint / Biometric unlock", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = if (deviceSupportsBiometric) {
                                    "Unlock faster with your fingerprint"
                                } else {
                                    "No biometric enrolled on this device"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = settings.isBiometricEnabled && deviceSupportsBiometric,
                        onCheckedChange = { onToggleBiometric(it) },
                        enabled = deviceSupportsBiometric
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleLockOnResume(!settings.lockOnResume) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Lock when returning to app", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Require unlock after switching away from Page Bank",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.lockOnResume,
                        onCheckedChange = onToggleLockOnResume
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onLockNow,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Lock Now")
                    }
                    OutlinedButton(
                        onClick = {
                            showSetPasswordForm = !showSetPasswordForm
                            showDisableConfirm = false
                            errorText = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Change Password")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = {
                        showDisableConfirm = !showDisableConfirm
                        showSetPasswordForm = false
                        errorText = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(if (showDisableConfirm) "Cancel turning off lock" else "Turn off App Lock")
                }

                if (showDisableConfirm) {
                    OutlinedTextField(
                        value = disablePassword,
                        onValueChange = {
                            disablePassword = it
                            errorText = null
                        },
                        label = { Text("Enter current password/PIN to turn off") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    errorText?.let {
                        Text(
                            text = it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val ok = onDisableLock(disablePassword)
                            if (ok) {
                                disablePassword = ""
                                showDisableConfirm = false
                            } else {
                                errorText = "Incorrect password/PIN"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Confirm Turn Off")
                    }
                }
            }

            if (showSetPasswordForm) {
                if (settings.isLockEnabled) {
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(12.dp))
                }
                Text(
                    text = if (hasPassword) "Set a new Password / PIN" else "Create a Password / PIN",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = {
                        newPassword = it
                        errorText = null
                    },
                    label = { Text("Password or PIN (min 4 characters)") },
                    singleLine = true,
                    visualTransformation = if (showChars) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showChars = !showChars }) {
                            Icon(
                                imageVector = if (showChars) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Show characters"
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                        errorText = null
                    },
                    label = { Text("Confirm password or PIN") },
                    singleLine = true,
                    visualTransformation = if (showChars) VisualTransformation.None else PasswordVisualTransformation(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                errorText?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        when {
                            newPassword.trim().length < 4 ->
                                errorText = "Use at least 4 characters or digits"
                            newPassword != confirmPassword ->
                                errorText = "Passwords do not match"
                            else -> {
                                onSetPassword(newPassword.trim())
                                newPassword = ""
                                confirmPassword = ""
                                showSetPasswordForm = false
                                errorText = null
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(if (hasPassword) "Update Password & Keep Lock On" else "Enable App Lock")
                }
            }
        }
    }
}
