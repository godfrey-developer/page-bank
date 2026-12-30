package com.pagebank.app.data.security

import android.content.Context
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.MessageDigest
import java.security.SecureRandom

data class SecuritySettings(
    val isLockEnabled: Boolean = false,
    val isBiometricEnabled: Boolean = false,
    val lockOnResume: Boolean = true,
    val lockDelayMinutes: Int = 0,
    val hideInRecents: Boolean = true,
    val hasSeenInstructions: Boolean = false,
    val isLegacyPassword: Boolean = false
)

class SecurityManager(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private var activePrompt: BiometricPrompt? = null

    fun loadSettings(): SecuritySettings {
        val hasSecret = hasPasswordSet()
        val isSixDigit = prefs.getBoolean(KEY_PIN_IS_SIX_DIGIT, false)
        return SecuritySettings(
            isLockEnabled = prefs.getBoolean(KEY_LOCK_ENABLED, false) && hasSecret,
            isBiometricEnabled = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false),
            lockOnResume = prefs.getBoolean(KEY_LOCK_ON_RESUME, true),
            lockDelayMinutes = prefs.getInt(KEY_LOCK_DELAY_MINUTES, 0),
            hideInRecents = prefs.getBoolean(KEY_HIDE_IN_RECENTS, true),
            hasSeenInstructions = prefs.getBoolean(KEY_SEEN_INSTRUCTIONS, false),
            isLegacyPassword = hasSecret && !isSixDigit
        )
    }

    fun hasPasswordSet(): Boolean =
        !prefs.getString(KEY_PASSWORD_HASH, null).isNullOrBlank() &&
            !prefs.getString(KEY_PASSWORD_SALT, null).isNullOrBlank()

    fun setPin(pin: String) {
        require(isValidPin(pin)) { "PIN must be exactly 6 digits (0-9)" }
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val salt = Base64.encodeToString(saltBytes, Base64.NO_WRAP)
        val hash = hashSecret(pin, saltBytes)
        prefs.edit()
            .putString(KEY_PASSWORD_SALT, salt)
            .putString(KEY_PASSWORD_HASH, hash)
            .putBoolean(KEY_PIN_IS_SIX_DIGIT, true)
            .putBoolean(KEY_LOCK_ENABLED, true)
            .apply()
    }

    fun verifyPin(input: String): Boolean {
        val savedSalt = prefs.getString(KEY_PASSWORD_SALT, null) ?: return false
        val savedHash = prefs.getString(KEY_PASSWORD_HASH, null) ?: return false
        val saltBytes = runCatching { Base64.decode(savedSalt, Base64.NO_WRAP) }.getOrNull() ?: return false
        val candidateHash = hashSecret(input.trim(), saltBytes)
        return MessageDigest.isEqual(
            savedHash.toByteArray(Charsets.UTF_8),
            candidateHash.toByteArray(Charsets.UTF_8)
        )
    }

    fun disableAndClearLock() {
        prefs.edit()
            .putBoolean(KEY_LOCK_ENABLED, false)
            .putBoolean(KEY_BIOMETRIC_ENABLED, false)
            .putBoolean(KEY_PIN_IS_SIX_DIGIT, false)
            .remove(KEY_PASSWORD_HASH)
            .remove(KEY_PASSWORD_SALT)
            .remove(KEY_LAST_BACKGROUND_AT)
            .apply()
    }

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
    }

    fun setLockOnResume(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LOCK_ON_RESUME, enabled).apply()
    }

    fun setLockDelayMinutes(minutes: Int) {
        prefs.edit().putInt(KEY_LOCK_DELAY_MINUTES, minutes.coerceAtLeast(0)).apply()
    }

    fun setHideInRecents(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HIDE_IN_RECENTS, enabled).apply()
    }

    fun recordBackgroundTimestamp(timestampMs: Long) {
        prefs.edit().putLong(KEY_LAST_BACKGROUND_AT, timestampMs).apply()
    }

    fun getLastBackgroundTimestamp(): Long =
        prefs.getLong(KEY_LAST_BACKGROUND_AT, 0L)

    fun clearBackgroundTimestamp() {
        prefs.edit().remove(KEY_LAST_BACKGROUND_AT).apply()
    }

    fun markInstructionsSeen() {
        prefs.edit().putBoolean(KEY_SEEN_INSTRUCTIONS, true).apply()
    }

    private fun supportedAuthenticators(): Int =
        BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK

    fun canUseBiometrics(context: Context): Boolean {
        val manager = BiometricManager.from(context)
        return manager.canAuthenticate(supportedAuthenticators()) == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun getBiometricStatusText(context: Context): String {
        val manager = BiometricManager.from(context)
        return when (manager.canAuthenticate(supportedAuthenticators())) {
            BiometricManager.BIOMETRIC_SUCCESS -> "Unlock faster with your fingerprint"
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> "Add a fingerprint in Android Settings first"
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> "No fingerprint sensor on this device"
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> "Fingerprint sensor is temporarily unavailable"
            else -> "Biometric unlock unavailable on this device"
        }
    }

    fun cancelActivePrompt() {
        runCatching { activePrompt?.cancelAuthentication() }
        activePrompt = null
    }

    fun showBiometricPrompt(
        activity: FragmentActivity,
        title: String = "Unlock Pages Bank",
        subtitle: String = "Use your fingerprint to access your saved links",
        onSuccess: () -> Unit,
        onCancelled: () -> Unit,
        onSoftFailure: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val authenticators = supportedAuthenticators()
        val manager = BiometricManager.from(activity)
        val status = manager.canAuthenticate(authenticators)
        if (status != BiometricManager.BIOMETRIC_SUCCESS) {
            onError(getBiometricStatusText(activity))
            return
        }

        // Cancel any lingering prompt before starting a fresh one
        cancelActivePrompt()

        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                activePrompt = null
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                activePrompt = null
                when (errorCode) {
                    BiometricPrompt.ERROR_USER_CANCELED,
                    BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                    BiometricPrompt.ERROR_CANCELED -> onCancelled()
                    else -> onError(errString.toString().ifBlank { "Fingerprint unlock failed. Use your 6-digit PIN." })
                }
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                // Dialog remains open; do NOT clear in-flight state here
                onSoftFailure("Fingerprint not recognized. Try again.")
            }
        }

        val prompt = BiometricPrompt(activity, executor, callback)
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(authenticators)
            .setNegativeButtonText("Use PIN")
            .build()

        activePrompt = prompt
        runCatching {
            prompt.authenticate(info)
        }.onFailure { err ->
            activePrompt = null
            onError(err.message ?: "Could not open fingerprint prompt. Use your 6-digit PIN.")
        }
    }

    private fun hashSecret(secret: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        val hashed = digest.digest(secret.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(hashed, Base64.NO_WRAP)
    }

    companion object {
        const val PIN_LENGTH = 6
        val LOCK_DELAY_OPTIONS = listOf(0, 1, 5, 15)

        private const val PREFS_NAME = "page_bank_security"
        private const val KEY_LOCK_ENABLED = "lock_enabled"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_LOCK_ON_RESUME = "lock_on_resume"
        private const val KEY_LOCK_DELAY_MINUTES = "lock_delay_minutes"
        private const val KEY_HIDE_IN_RECENTS = "hide_in_recents"
        private const val KEY_LAST_BACKGROUND_AT = "last_background_at"
        private const val KEY_PASSWORD_HASH = "password_hash"
        private const val KEY_PASSWORD_SALT = "password_salt"
        private const val KEY_PIN_IS_SIX_DIGIT = "pin_is_six_digit_v2"
        private const val KEY_SEEN_INSTRUCTIONS = "seen_instructions_v1"

        fun isValidPin(pin: String): Boolean =
            pin.length == PIN_LENGTH && pin.all { it.isDigit() }

        fun filterPinDigits(input: String): String =
            input.filter { it.isDigit() }.take(PIN_LENGTH)

        fun shouldRelock(
            lockEnabled: Boolean,
            lockOnResume: Boolean,
            delayMinutes: Int,
            lastBackgroundAtMs: Long,
            nowMs: Long
        ): Boolean {
            if (!lockEnabled || !lockOnResume) return false
            if (lastBackgroundAtMs <= 0L) return false
            if (delayMinutes <= 0) return true
            val elapsedMs = (nowMs - lastBackgroundAtMs).coerceAtLeast(0L)
            return elapsedMs >= delayMinutes * 60_000L
        }
    }
}
