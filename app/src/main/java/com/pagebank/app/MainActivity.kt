package com.pagebank.app

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import com.pagebank.app.data.model.DefaultCollections
import com.pagebank.app.data.security.SecurityManager
import com.pagebank.app.data.security.SecuritySettings
import com.pagebank.app.data.util.UrlExtractor
import com.pagebank.app.ui.MainViewModel
import com.pagebank.app.ui.PageBankScreen
import com.pagebank.app.ui.PendingIncomingLink
import com.pagebank.app.ui.components.PageBankSplashScreen
import com.pagebank.app.ui.components.VaultLockScreen
import com.pagebank.app.ui.theme.PageBankTheme

private enum class AppGateState {
    SPLASH,
    LOCKED,
    READY
}

class MainActivity : FragmentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory((application as PageBankApp).repository)
    }

    private lateinit var securityManager: SecurityManager
    private var securitySettings by mutableStateOf(SecuritySettings())
    private var hasPassword by mutableStateOf(false)
    private var deviceSupportsBiometric by mutableStateOf(false)
    private var biometricStatusText by mutableStateOf("")
    private var showSplash by mutableStateOf(true)
    private var isUnlocked by mutableStateOf(false)
    private var lockError by mutableStateOf<String?>(null)
    private var showOnboardingOnFirstOpen by mutableStateOf(false)
    private var biometricPromptInFlight = false

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        securityManager = SecurityManager(this)
        refreshSecurityState()
        isUnlocked = !securitySettings.isLockEnabled
        showOnboardingOnFirstOpen = !securitySettings.hasSeenInstructions

        handleIncomingIntent(intent)

        setContent {
            PageBankTheme {
                val gate = when {
                    showSplash -> AppGateState.SPLASH
                    securitySettings.isLockEnabled && !isUnlocked -> AppGateState.LOCKED
                    else -> AppGateState.READY
                }

                AnimatedContent(
                    targetState = gate,
                    transitionSpec = { fadeIn(tween(320)) togetherWith fadeOut(tween(240)) },
                    label = "app_gate"
                ) { currentGate ->
                    when (currentGate) {
                        AppGateState.SPLASH -> {
                            PageBankSplashScreen(
                                onFinished = { showSplash = false }
                            )
                        }

                        AppGateState.LOCKED -> {
                            VaultLockScreen(
                                biometricEnabled = securitySettings.isBiometricEnabled,
                                biometricAvailable = deviceSupportsBiometric,
                                isLegacyPassword = securitySettings.isLegacyPassword,
                                errorMessage = lockError,
                                onUnlockWithPin = { input ->
                                    val valid = securityManager.verifyPin(input)
                                    if (valid) {
                                        securityManager.cancelActivePrompt()
                                        biometricPromptInFlight = false
                                        lockError = null
                                        isUnlocked = true
                                    } else {
                                        lockError = if (securitySettings.isLegacyPassword) {
                                            "Incorrect PIN or password"
                                        } else {
                                            "Incorrect 6-digit PIN"
                                        }
                                    }
                                    valid
                                },
                                onRequestBiometric = { triggerBiometricUnlock() },
                                onClearError = { lockError = null }
                            )
                        }

                        AppGateState.READY -> {
                            PageBankScreen(
                                viewModel = viewModel,
                                securitySettings = securitySettings,
                                hasPassword = hasPassword,
                                deviceSupportsBiometric = deviceSupportsBiometric,
                                biometricStatusText = biometricStatusText,
                                showOnboardingOnFirstOpen = showOnboardingOnFirstOpen,
                                onOnboardingDismissed = {
                                    securityManager.markInstructionsSeen()
                                    showOnboardingOnFirstOpen = false
                                    refreshSecurityState()
                                },
                                onSetPin = { pin ->
                                    securityManager.setPin(pin)
                                    isUnlocked = true
                                    refreshSecurityState()
                                },
                                onDisableLock = { currentPin ->
                                    val valid = securityManager.verifyPin(currentPin)
                                    if (valid) {
                                        securityManager.disableAndClearLock()
                                        isUnlocked = true
                                        refreshSecurityState()
                                    }
                                    valid
                                },
                                onToggleBiometric = { enabled ->
                                    securityManager.setBiometricEnabled(enabled)
                                    refreshSecurityState()
                                },
                                onToggleLockOnResume = { enabled ->
                                    securityManager.setLockOnResume(enabled)
                                    refreshSecurityState()
                                },
                                onSetLockDelayMinutes = { minutes ->
                                    securityManager.setLockDelayMinutes(minutes)
                                    refreshSecurityState()
                                },
                                onToggleHideInRecents = { enabled ->
                                    securityManager.setHideInRecents(enabled)
                                    refreshSecurityState()
                                },
                                onLockNow = {
                                    if (securitySettings.isLockEnabled) {
                                        securityManager.cancelActivePrompt()
                                        securityManager.clearBackgroundTimestamp()
                                        biometricPromptInFlight = false
                                        lockError = null
                                        isUnlocked = false
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (::securityManager.isInitialized) {
            val lastBg = securityManager.getLastBackgroundTimestamp()
            if (isUnlocked && SecurityManager.shouldRelock(
                    lockEnabled = securitySettings.isLockEnabled,
                    lockOnResume = securitySettings.lockOnResume,
                    delayMinutes = securitySettings.lockDelayMinutes,
                    lastBackgroundAtMs = lastBg,
                    nowMs = System.currentTimeMillis()
                )
            ) {
                isUnlocked = false
                lockError = null
            }
            securityManager.clearBackgroundTimestamp()
        }
    }

    override fun onStop() {
        super.onStop()
        if (!biometricPromptInFlight && securitySettings.isLockEnabled && securitySettings.lockOnResume && isUnlocked) {
            if (securitySettings.lockDelayMinutes <= 0) {
                isUnlocked = false
                securityManager.clearBackgroundTimestamp()
            } else {
                securityManager.recordBackgroundTimestamp(System.currentTimeMillis())
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::securityManager.isInitialized) {
            refreshSecurityState()
        }
    }

    override fun onDestroy() {
        if (::securityManager.isInitialized) {
            securityManager.cancelActivePrompt()
        }
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun refreshSecurityState() {
        securitySettings = securityManager.loadSettings()
        hasPassword = securityManager.hasPasswordSet()
        deviceSupportsBiometric = securityManager.canUseBiometrics(this)
        biometricStatusText = securityManager.getBiometricStatusText(this)
        if (securitySettings.isLockEnabled && securitySettings.hideInRecents) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    private fun triggerBiometricUnlock() {
        refreshSecurityState()
        if (!securitySettings.isBiometricEnabled) return
        if (!deviceSupportsBiometric) {
            lockError = biometricStatusText
            return
        }
        // Always allow retrying cleanly instead of getting stuck on stale in-flight flags
        biometricPromptInFlight = true
        lockError = null
        securityManager.showBiometricPrompt(
            activity = this,
            onSuccess = {
                biometricPromptInFlight = false
                lockError = null
                isUnlocked = true
            },
            onCancelled = {
                biometricPromptInFlight = false
                lockError = null
            },
            onSoftFailure = { msg ->
                lockError = msg
            },
            onError = { msg ->
                biometricPromptInFlight = false
                lockError = msg
            }
        )
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                if (intent.type?.startsWith("text/") == true) {
                    val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
                    val sharedSubject = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty()
                    val url = UrlExtractor.extractUrl(sharedText) ?: UrlExtractor.normalizeInputUrl(sharedText)
                    if (url != null) {
                        val cleanedNote = sharedText.replace(url, "").trim()
                            .takeIf { it.isNotBlank() && it != sharedSubject }
                            .orEmpty()
                        viewModel.setPendingIncomingLink(
                            PendingIncomingLink(
                                url = url,
                                suggestedTitle = sharedSubject,
                                suggestedNote = cleanedNote
                            )
                        )
                    }
                    intent.action = Intent.ACTION_MAIN
                    intent.removeExtra(Intent.EXTRA_TEXT)
                    intent.removeExtra(Intent.EXTRA_SUBJECT)
                }
            }

            Intent.ACTION_VIEW -> {
                val data = intent.data ?: return
                if (data.scheme == "pagebank" && data.host == "save") {
                    val targetUrl = data.getQueryParameter("url")?.let { UrlExtractor.normalizeInputUrl(it) }
                    if (targetUrl != null) {
                        viewModel.setPendingIncomingLink(
                            PendingIncomingLink(
                                url = targetUrl,
                                suggestedTitle = data.getQueryParameter("title").orEmpty(),
                                suggestedNote = data.getQueryParameter("note").orEmpty(),
                                suggestedCollection = data.getQueryParameter("collection")
                                    ?.takeIf { it.isNotBlank() }
                                    ?: DefaultCollections.WATCH_LATER
                            )
                        )
                    }
                    intent.action = Intent.ACTION_MAIN
                    intent.data = null
                }
            }
        }
    }
}
