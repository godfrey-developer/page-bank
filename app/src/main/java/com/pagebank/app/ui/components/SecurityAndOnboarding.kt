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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pagebank.app.data.security.SecurityManager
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
                    text = "Pages Bank",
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
            "Tap Share → More → Pages Bank.",
            "Or tap Save Link (+) inside Pages Bank to paste a copied URL."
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
            "Pages Bank fetches titles, creators, and thumbnails automatically.",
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
            "Choose 'Pages Bank direct-save link' so other Pages Bank users can import it in one tap.",
            "Open Collections and tap Share to send a numbered digest."
        ),
        icon = Icons.Rounded.Share,
        accent = Color(0xFFFF5A5F)
    ),
    GuideStep(
        title = "Share & scan QR codes",
        subtitle = "Turn any link into a scannable barcode or scan one in seconds.",
        tips = listOf(
            "Tap the QR icon on any card (or inside Share / Details) to show a code in Direct Link or Pages Bank Save mode.",
            "Tap Share QR Code Image to send a branded PNG card, or Save to Gallery to keep it in Pictures/Pages Bank.",
            "Tap the Scan button beside Save Link to scan QR codes live (with flashlight) or pick a QR image from Gallery."
        ),
        icon = Icons.Rounded.QrCode2,
        accent = Color(0xFF1E88E5)
    ),
    GuideStep(
        title = "Scan text links with camera",
        subtitle = "Capture printed or on-screen URLs without typing.",
        tips = listOf(
            "Tap the Scan button and switch to Text Link, or tap the scanner icon inside Save Link.",
            "Point your camera at a web link on a poster, laptop, TV, or book — OCR works offline automatically.",
            "Tap Pause to pick when multiple links appear, tap any detected link to save, or use Scan from Gallery for screenshots."
        ),
        icon = Icons.Rounded.DocumentScanner,
        accent = Color(0xFF00897B)
    ),
    GuideStep(
        title = "Protect with 6-digit PIN or Fingerprint",
        subtitle = "Keep your saved links private whenever you want.",
        tips = listOf(
            "Tap the Settings/Tools icon in the top bar and open Security & App Lock.",
            "Set a 6-digit number PIN, turn on Fingerprint Unlock, and pick an Auto-Lock delay (Now, 1m, 5m, or 15m).",
            "Keep Hide screen in Recents & screenshots ON, and use the Lock button anytime."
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
                .verticalScroll(rememberScrollState())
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
                        text = if (isFirstLaunch) "Welcome to Pages Bank" else "How to Use Pages Bank",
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

            if (stepIndex == guideSteps.lastIndex) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { stepIndex -= 1 },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Text("Back", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onOpenSecurity()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Set PIN", maxLines = 1)
                        }
                    }
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text("Get Started", maxLines = 1, style = MaterialTheme.typography.labelLarge)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (stepIndex > 0) {
                        OutlinedButton(
                            onClick = { stepIndex -= 1 },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Back", maxLines = 1)
                        }
                    }
                    Button(
                        onClick = { stepIndex += 1 },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Next", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun VaultLockScreen(
    biometricEnabled: Boolean,
    biometricAvailable: Boolean,
    isLegacyPassword: Boolean,
    errorMessage: String?,
    onUnlockWithPin: (String) -> Boolean,
    onRequestBiometric: () -> Unit,
    onClearError: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var pin by remember { mutableStateOf("") }
    var useLegacyInput by remember { mutableStateOf(false) }
    var legacyPassword by remember { mutableStateOf("") }
    var showLegacyChars by remember { mutableStateOf(false) }

    // Wait briefly so the activity window has focus before presenting BiometricPrompt
    LaunchedEffect(biometricEnabled, biometricAvailable) {
        if (biometricEnabled && biometricAvailable) {
            delay(280)
            onRequestBiometric()
        }
    }

    fun appendDigit(digit: String) {
        if (pin.length >= SecurityManager.PIN_LENGTH) return
        onClearError()
        val next = pin + digit
        pin = next
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (next.length == SecurityManager.PIN_LENGTH) {
            val unlocked = onUnlockWithPin(next)
            if (!unlocked) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                pin = ""
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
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
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            PageBankLogoMark(size = 60.dp)
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Pages Bank Locked",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = when {
                    useLegacyInput -> "Enter your previous password to unlock."
                    biometricEnabled && biometricAvailable -> "Enter your 6-digit PIN or use your fingerprint"
                    else -> "Enter your 6-digit PIN"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            if (useLegacyInput) {
                OutlinedTextField(
                    value = legacyPassword,
                    onValueChange = {
                        legacyPassword = it
                        onClearError()
                    },
                    label = { Text("Previous password") },
                    singleLine = true,
                    visualTransformation = if (showLegacyChars) VisualTransformation.None else PasswordVisualTransformation(),
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { showLegacyChars = !showLegacyChars }) {
                            Icon(
                                imageVector = if (showLegacyChars) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Toggle visibility"
                            )
                        }
                    },
                    isError = !errorMessage.isNullOrBlank(),
                    supportingText = errorMessage?.let { msg -> { Text(msg) } },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        val unlocked = onUnlockWithPin(legacyPassword)
                        if (!unlocked) legacyPassword = ""
                    },
                    enabled = legacyPassword.isNotBlank(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Unlock Pages Bank")
                }
            } else {
                // 6 PIN dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(SecurityManager.PIN_LENGTH) { index ->
                        val filled = index < pin.length
                        val hasErr = !errorMessage.isNullOrBlank() && pin.isEmpty()
                        Surface(
                            modifier = Modifier.size(if (filled) 17.dp else 15.dp),
                            shape = CircleShape,
                            color = when {
                                filled -> MaterialTheme.colorScheme.primary
                                hasErr -> MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            border = BorderStroke(
                                width = 1.5.dp,
                                color = when {
                                    filled -> MaterialTheme.colorScheme.primary
                                    hasErr -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.outline
                                }
                            )
                        ) {}
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Box(modifier = Modifier.height(22.dp), contentAlignment = Alignment.Center) {
                    if (!errorMessage.isNullOrBlank()) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        Text(
                            text = "${pin.length} / ${SecurityManager.PIN_LENGTH} digits",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.78f),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Numeric keypad
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            row.forEach { digit ->
                                PinPadButton(
                                    label = digit,
                                    onClick = { appendDigit(digit) }
                                )
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left bottom slot: Fingerprint button
                        if (biometricEnabled && biometricAvailable) {
                            Surface(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        onClearError()
                                        onRequestBiometric()
                                    },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Fingerprint,
                                        contentDescription = "Unlock with fingerprint",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.size(72.dp))
                        }

                        PinPadButton(
                            label = "0",
                            onClick = { appendDigit("0") }
                        )

                        // Right bottom slot: Backspace (matches fingerprint button background)
                        Surface(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .clickable(enabled = pin.isNotEmpty()) {
                                    if (pin.isNotEmpty()) {
                                        pin = pin.dropLast(1)
                                        onClearError()
                                    }
                                },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = "Delete digit",
                                    tint = if (pin.isNotEmpty()) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.55f)
                                    },
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (biometricEnabled && biometricAvailable) {
                Spacer(modifier = Modifier.height(18.dp))
                TextButton(
                    onClick = {
                        onClearError()
                        onRequestBiometric()
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Tap to unlock with Fingerprint",
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }

            if (isLegacyPassword) {
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = {
                        useLegacyInput = !useLegacyInput
                        pin = ""
                        legacyPassword = ""
                        onClearError()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.onBackground
                    )
                ) {
                    Text(
                        text = if (useLegacyInput) "Use 6-digit PIN keypad" else "Use previous password",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun PinPadButton(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecuritySettingsSheet(
    settings: SecuritySettings,
    hasPassword: Boolean,
    deviceSupportsBiometric: Boolean,
    biometricStatusText: String,
    onSetPin: (String) -> Unit,
    onDisableLock: (currentPin: String) -> Boolean,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleLockOnResume: (Boolean) -> Unit,
    onSetLockDelayMinutes: (Int) -> Unit,
    onToggleHideInRecents: (Boolean) -> Unit,
    onLockNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showSetPinForm by remember { mutableStateOf(!hasPassword || settings.isLegacyPassword) }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var disablePin by remember { mutableStateOf("") }
    var showDisableConfirm by remember { mutableStateOf(false) }
    var showDigits by remember { mutableStateOf(false) }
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
                        text = "Protect Pages Bank with a 6-digit PIN or fingerprint",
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
                            text = when {
                                settings.isLegacyPassword -> "Upgrade your old password to a 6-digit number PIN below."
                                settings.isLockEnabled -> "Your saved links require your 6-digit PIN or fingerprint."
                                else -> "Set a 6-digit number PIN below to lock Pages Bank."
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
                            Text("Fingerprint unlock", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = biometricStatusText,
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
                            text = "Require unlock after switching away from Pages Bank",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.lockOnResume,
                        onCheckedChange = onToggleLockOnResume
                    )
                }

                if (settings.lockOnResume) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Auto-lock delay",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SecurityManager.LOCK_DELAY_OPTIONS.forEach { minutes ->
                            val label = if (minutes == 0) "Now" else "${minutes}m"
                            FilterChip(
                                selected = settings.lockDelayMinutes == minutes,
                                onClick = { onSetLockDelayMinutes(minutes) },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleHideInRecents(!settings.hideInRecents) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hide screen in Recents & screenshots", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Blanks app preview on the task page when locked",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.hideInRecents,
                        onCheckedChange = onToggleHideInRecents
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
                            showSetPinForm = !showSetPinForm
                            showDisableConfirm = false
                            errorText = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Change PIN")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = {
                        showDisableConfirm = !showDisableConfirm
                        showSetPinForm = false
                        errorText = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(if (showDisableConfirm) "Cancel turning off lock" else "Turn off App Lock")
                }

                if (showDisableConfirm) {
                    OutlinedTextField(
                        value = disablePin,
                        onValueChange = { raw ->
                            disablePin = if (settings.isLegacyPassword) raw else SecurityManager.filterPinDigits(raw)
                            errorText = null
                        },
                        label = {
                            Text(if (settings.isLegacyPassword) "Enter current password to turn off" else "Enter current 6-digit PIN")
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (settings.isLegacyPassword) KeyboardType.Password else KeyboardType.NumberPassword
                        ),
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
                            val ok = onDisableLock(disablePin)
                            if (ok) {
                                disablePin = ""
                                showDisableConfirm = false
                            } else {
                                errorText = "Incorrect PIN"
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

            if (showSetPinForm) {
                if (settings.isLockEnabled) {
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(12.dp))
                }
                Text(
                    text = if (hasPassword && !settings.isLegacyPassword) "Set a new 6-digit PIN" else "Create a 6-digit number PIN",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { raw ->
                        newPin = SecurityManager.filterPinDigits(raw)
                        errorText = null
                    },
                    label = { Text("6-digit PIN (numbers only)") },
                    supportingText = { Text("${newPin.length} / ${SecurityManager.PIN_LENGTH} digits") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = if (showDigits) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showDigits = !showDigits }) {
                            Icon(
                                imageVector = if (showDigits) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Show digits"
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { raw ->
                        confirmPin = SecurityManager.filterPinDigits(raw)
                        errorText = null
                    },
                    label = { Text("Confirm 6-digit PIN") },
                    supportingText = { Text("${confirmPin.length} / ${SecurityManager.PIN_LENGTH} digits") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = if (showDigits) VisualTransformation.None else PasswordVisualTransformation(),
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
                            !SecurityManager.isValidPin(newPin) ->
                                errorText = "PIN must be exactly 6 numbers (0-9)"
                            newPin != confirmPin ->
                                errorText = "PINs do not match"
                            else -> {
                                onSetPin(newPin)
                                newPin = ""
                                confirmPin = ""
                                showSetPinForm = false
                                errorText = null
                            }
                        }
                    },
                    enabled = newPin.length == SecurityManager.PIN_LENGTH && confirmPin.length == SecurityManager.PIN_LENGTH,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(if (hasPassword && !settings.isLegacyPassword) "Update 6-digit PIN" else "Enable App Lock")
                }
            }
        }
    }
}
