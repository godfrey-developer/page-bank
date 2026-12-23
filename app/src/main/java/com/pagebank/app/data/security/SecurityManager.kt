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
    val hasSeenInstructions: Boolean = false
)

class SecurityManager(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(): SecuritySettings = SecuritySettings(
        isLockEnabled = prefs.getBoolean(KEY_LOCK_ENABLED, false) && hasPasswordSet(),
        isBiometricEnabled = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false),
        lockOnResume = prefs.getBoolean(KEY_LOCK_ON_RESUME, true),
        hasSeenInstructions = prefs.getBoolean(KEY_SEEN_INSTRUCTIONS, false)
    )

    fun hasPasswordSet(): Boolean =
        !prefs.getString(KEY_PASSWORD_HASH, null).isNullOrBlank() &&
            !prefs.getString(KEY_PASSWORD_SALT, null).isNullOrBlank()

    fun setPassword(password: String) {
        val trimmed = password.trim()
        require(trimmed.length >= 4) { "Password or PIN must be at least 4 characters" }
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val salt = Base64.encodeToString(saltBytes, Base64.NO_WRAP)
        val hash = hashPassword(trimmed, saltBytes)
        prefs.edit()
            .putString(KEY_PASSWORD_SALT, salt)
            .putString(KEY_PASSWORD_HASH, hash)
            .putBoolean(KEY_LOCK_ENABLED, true)
            .apply()
    }

    fun verifyPassword(input: String): Boolean {
        val savedSalt = prefs.getString(KEY_PASSWORD_SALT, null) ?: return false
        val savedHash = prefs.getString(KEY_PASSWORD_HASH, null) ?: return false
        val saltBytes = runCatching { Base64.decode(savedSalt, Base64.NO_WRAP) }.getOrNull() ?: return false
        val candidateHash = hashPassword(input.trim(), saltBytes)
        return MessageDigest.isEqual(
            savedHash.toByteArray(Charsets.UTF_8),
            candidateHash.toByteArray(Charsets.UTF_8)
        )
    }

    fun setLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LOCK_ENABLED, enabled && hasPasswordSet()).apply()
    }

    fun disableAndClearLock() {
        prefs.edit()
            .putBoolean(KEY_LOCK_ENABLED, false)
            .putBoolean(KEY_BIOMETRIC_ENABLED, false)
            .remove(KEY_PASSWORD_HASH)
            .remove(KEY_PASSWORD_SALT)
            .apply()
    }

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
    }

    fun setLockOnResume(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LOCK_ON_RESUME, enabled).apply()
    }

    fun markInstructionsSeen() {
        prefs.edit().putBoolean(KEY_SEEN_INSTRUCTIONS, true).apply()
    }

    fun canUseBiometrics(context: Context): Boolean {
        val manager = BiometricManager.from(context)
        return manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }

    fun showBiometricPrompt(
        activity: FragmentActivity,
        title: String = "Unlock Page Bank",
        subtitle: String = "Use your fingerprint or face to view your saved links",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                    errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                    errorCode != BiometricPrompt.ERROR_CANCELED
                ) {
                    onError(errString.toString())
                }
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                onError("Fingerprint not recognized. Try again.")
            }
        }

        val prompt = BiometricPrompt(activity, executor, callback)
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText("Use Password")
            .build()

        runCatching { prompt.authenticate(info) }
            .onFailure { onError("Biometric prompt unavailable on this device.") }
    }

    private fun hashPassword(password: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        val hashed = digest.digest(password.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(hashed, Base64.NO_WRAP)
    }

    companion object {
        private const val PREFS_NAME = "page_bank_security"
        private const val KEY_LOCK_ENABLED = "lock_enabled"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_LOCK_ON_RESUME = "lock_on_resume"
        private const val KEY_PASSWORD_HASH = "password_hash"
        private const val KEY_PASSWORD_SALT = "password_salt"
        private const val KEY_SEEN_INSTRUCTIONS = "seen_instructions_v1"
    }
}
