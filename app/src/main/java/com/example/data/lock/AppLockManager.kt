package com.example.data.lock

import android.content.Context
import android.os.SystemClock
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class PatternValidationResult {
    VALID,
    TOO_SHORT,
    REUSED_NODE
}

sealed class PatternCheckResult {
    data object Success : PatternCheckResult()
    data class TooShort(val minNodes: Int = 4) : PatternCheckResult()
    data class Wrong(val failedAttempts: Int) : PatternCheckResult()
    data class LockedOut(val remainingSeconds: Long) : PatternCheckResult()
    data object NotConfigured : PatternCheckResult()
}

/**
 * Handles App Lock pattern hashing (PBKDF2-HMAC-SHA256, 210k iterations, 16-byte salt),
 * Keystore-backed HMAC wrapping, and monotonic elapsed-realtime attempt limiting.
 */
class AppLockManager(
    context: Context,
    private val clock: () -> Long = { SystemClock.elapsedRealtime() },
    private val useKeystore: Boolean = true
) {
    private val prefs = context.getSharedPreferences("pheran_lock", Context.MODE_PRIVATE)

    private val _isEnabled = MutableStateFlow(prefs.getBoolean(KEY_ENABLED, false))
    val isEnabled: StateFlow<Boolean> = _isEnabled.asStateFlow()

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEYSTORE_ALIAS = "pheran_app_lock_hmac"
        private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
        const val PBKDF2_ITERATIONS = 210_000
        const val SALT_BYTES = 16
        const val HASH_BYTES = 32
        const val MIN_PATTERN_NODES = 4

        private const val KEY_ENABLED = "lock_enabled"
        private const val KEY_SALT = "lock_salt"
        private const val KEY_HASH = "lock_hash"
        private const val KEY_HMAC = "lock_hmac"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        private const val KEY_LOCKOUT_UNTIL_ELAPSED = "lockout_until_elapsed"
        private const val KEY_LOCKOUT_DURATION_MS = "lockout_duration_ms"

        fun validatePattern(nodes: List<Int>): PatternValidationResult {
            if (nodes.any { it !in 0..8 }) return PatternValidationResult.REUSED_NODE
            if (nodes.distinct().size != nodes.size) return PatternValidationResult.REUSED_NODE
            if (nodes.size < MIN_PATTERN_NODES) return PatternValidationResult.TOO_SHORT
            return PatternValidationResult.VALID
        }

        fun lockoutDurationSecondsForFailures(totalFailures: Int): Long {
            return when {
                totalFailures < 5 -> 0L
                totalFailures % 5 != 0 -> 0L
                totalFailures == 5 -> 30L
                totalFailures == 10 -> 60L
                else -> 300L
            }
        }
    }

    fun isLockConfigured(): Boolean = _isEnabled.value && prefs.contains(KEY_HASH)

    fun remainingLockoutSeconds(): Long {
        val until = prefs.getLong(KEY_LOCKOUT_UNTIL_ELAPSED, 0L)
        if (until <= 0L) return 0L
        val now = clock()
        // If device rebooted, elapsedRealtime restarted below stored timestamp; preserve configured lockout duration safely
        if (now < until) {
            val diffMs = until - now
            val maxStoredMs = prefs.getLong(KEY_LOCKOUT_DURATION_MS, 300_000L)
            if (diffMs > maxStoredMs) {
                // Device rebooted: reset anchor to now + maxStoredMs
                val newUntil = now + maxStoredMs
                prefs.edit().putLong(KEY_LOCKOUT_UNTIL_ELAPSED, newUntil).apply()
                return ((maxStoredMs + 999L) / 1000L)
            }
            return ((diffMs + 999L) / 1000L)
        }
        return 0L
    }

    suspend fun setPattern(nodes: List<Int>): PatternValidationResult = withContext(Dispatchers.Default) {
        val validation = validatePattern(nodes)
        if (validation != PatternValidationResult.VALID) return@withContext validation

        val chars = patternToChars(nodes)
        val salt = ByteArray(SALT_BYTES).apply { SecureRandom().nextBytes(this) }
        try {
            val hash = pbkdf2(chars, salt)
            val payload = salt + hash
            val hmac = computeHmac(payload)

            prefs.edit()
                .putBoolean(KEY_ENABLED, true)
                .putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
                .putString(KEY_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
                .putString(KEY_HMAC, Base64.encodeToString(hmac, Base64.NO_WRAP))
                .putInt(KEY_FAILED_ATTEMPTS, 0)
                .putLong(KEY_LOCKOUT_UNTIL_ELAPSED, 0L)
                .putLong(KEY_LOCKOUT_DURATION_MS, 0L)
                .apply()

            hash.fill(0)
            _isEnabled.value = true
        } finally {
            chars.fill('\u0000')
            salt.fill(0)
        }
        PatternValidationResult.VALID
    }

    suspend fun verifyPattern(nodes: List<Int>): PatternCheckResult = withContext(Dispatchers.Default) {
        if (!isLockConfigured()) return@withContext PatternCheckResult.NotConfigured

        val remaining = remainingLockoutSeconds()
        if (remaining > 0L) {
            return@withContext PatternCheckResult.LockedOut(remaining)
        }

        if (validatePattern(nodes) == PatternValidationResult.TOO_SHORT) {
            return@withContext PatternCheckResult.TooShort(MIN_PATTERN_NODES)
        }

        val saltStr = prefs.getString(KEY_SALT, null)
        val hashStr = prefs.getString(KEY_HASH, null)
        val hmacStr = prefs.getString(KEY_HMAC, null)
        if (saltStr == null || hashStr == null || hmacStr == null) {
            return@withContext PatternCheckResult.NotConfigured
        }

        val salt = Base64.decode(saltStr, Base64.NO_WRAP)
        val storedHash = Base64.decode(hashStr, Base64.NO_WRAP)
        val storedHmac = Base64.decode(hmacStr, Base64.NO_WRAP)

        // Verify Keystore HMAC integrity first
        val expectedHmac = computeHmac(salt + storedHash)
        if (!MessageDigest.isEqual(storedHmac, expectedHmac)) {
            return@withContext recordFailure()
        }

        val chars = patternToChars(nodes)
        val candidateHash = pbkdf2(chars, salt)
        return@withContext try {
            if (MessageDigest.isEqual(storedHash, candidateHash)) {
                prefs.edit()
                    .putInt(KEY_FAILED_ATTEMPTS, 0)
                    .putLong(KEY_LOCKOUT_UNTIL_ELAPSED, 0L)
                    .putLong(KEY_LOCKOUT_DURATION_MS, 0L)
                    .apply()
                PatternCheckResult.Success
            } else {
                recordFailure()
            }
        } finally {
            chars.fill('\u0000')
            candidateHash.fill(0)
            storedHash.fill(0)
            salt.fill(0)
        }
    }

    private fun recordFailure(): PatternCheckResult {
        val attempts = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
        val lockoutSec = lockoutDurationSecondsForFailures(attempts)
        val editor = prefs.edit().putInt(KEY_FAILED_ATTEMPTS, attempts)
        if (lockoutSec > 0L) {
            val durationMs = lockoutSec * 1000L
            editor.putLong(KEY_LOCKOUT_UNTIL_ELAPSED, clock() + durationMs)
            editor.putLong(KEY_LOCKOUT_DURATION_MS, durationMs)
            editor.apply()
            return PatternCheckResult.LockedOut(lockoutSec)
        }
        editor.apply()
        return PatternCheckResult.Wrong(attempts)
    }

    fun removeAppLock() {
        prefs.edit().clear().apply()
        _isEnabled.value = false
    }

    private fun patternToChars(nodes: List<Int>): CharArray {
        val arr = CharArray(nodes.size)
        for (i in nodes.indices) {
            arr[i] = ('0' + nodes[i])
        }
        return arr
    }

    private fun pbkdf2(password: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password, salt, PBKDF2_ITERATIONS, HASH_BYTES * 8)
        return try {
            val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun computeHmac(data: ByteArray): ByteArray {
        if (!useKeystore) {
            // Deterministic JVM test fallback when AndroidKeyStore is unavailable
            val mac = Mac.getInstance("HmacSHA256")
            val key = javax.crypto.spec.SecretKeySpec("pheran_test_hmac_key_32bytes_min".toByteArray(), "HmacSHA256")
            mac.init(key)
            return mac.doFinal(data)
        }
        val key = getOrCreateKeystoreHmacKey()
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(key)
        return mac.doFinal(data)
    }

    private fun getOrCreateKeystoreHmacKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getKey(KEYSTORE_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, KEYSTORE_PROVIDER)
        kg.init(
            KeyGenParameterSpec.Builder(KEYSTORE_ALIAS, KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY)
                .setUserAuthenticationRequired(false)
                .build()
        )
        return kg.generateKey()
    }
}
