package com.example.security

import android.content.Context
import android.os.Build
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class PasswordStrengthResult(
    val hasMinLength: Boolean,
    val hasUppercase: Boolean,
    val hasLowercase: Boolean,
    val hasDigit: Boolean,
    val hasSpecialChar: Boolean
) {
    val satisfiedCount: Int
        get() = listOf(hasMinLength, hasUppercase, hasLowercase, hasDigit, hasSpecialChar).count { it }

    val isStrong: Boolean
        get() = satisfiedCount == 5

    val label: String
        get() = when (satisfiedCount) {
            0, 1, 2 -> "Weak"
            3 -> "Fair"
            4 -> "Almost Strong"
            else -> "Strong"
        }
}

sealed class VerifyAttemptResult {
    data object Success : VerifyAttemptResult()
    data class Invalid(val remainingAttempts: Int) : VerifyAttemptResult()
    data class LockedOut(val remainingSeconds: Long) : VerifyAttemptResult()
}

class AdminPasscodeManager(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "lastchance_admin_vault"
        private const val ITERATIONS = 120_000
        private const val KEY_LENGTH_BITS = 256
        private const val SALT_BYTES = 16
        private const val MAX_FAILED_ATTEMPTS = 5
        private const val LOCKOUT_DURATION_MS = 30_000L

        fun evaluateStrength(password: String): PasswordStrengthResult {
            return PasswordStrengthResult(
                hasMinLength = password.length >= 8,
                hasUppercase = password.any { it.isUpperCase() },
                hasLowercase = password.any { it.isLowerCase() },
                hasDigit = password.any { it.isDigit() },
                hasSpecialChar = password.any { !it.isLetterOrDigit() && !it.isWhitespace() }
            )
        }
    }

    private fun hashKey(uid: String) = "admin_hash_$uid"
    private fun failedKey(uid: String) = "admin_failed_$uid"
    private fun lockoutKey(uid: String) = "admin_lockout_$uid"

    fun hasPasscodeSet(uid: String): Boolean {
        if (uid.isBlank()) return false
        return !prefs.getString(hashKey(uid), null).isNullOrBlank()
    }

    fun getLockoutRemainingSeconds(uid: String): Long {
        val until = prefs.getLong(lockoutKey(uid), 0L)
        val remainingMs = until - System.currentTimeMillis()
        return if (remainingMs > 0L) (remainingMs + 999L) / 1000L else 0L
    }

    fun saveStrongPasscode(uid: String, password: String): Result<Unit> {
        val strength = evaluateStrength(password)
        if (!strength.isStrong) {
            return Result.failure(
                IllegalArgumentException(
                    "Password must be at least 8 characters and include uppercase, lowercase, number, and special symbol."
                )
            )
        }
        val chars = password.toCharArray()
        return try {
            val salt = ByteArray(SALT_BYTES)
            SecureRandom().nextBytes(salt)
            val algo = preferredAlgorithm()
            val derived = deriveKey(chars, salt, algo)
            val encodedSalt = Base64.encodeToString(salt, Base64.NO_WRAP)
            val encodedHash = Base64.encodeToString(derived, Base64.NO_WRAP)
            prefs.edit()
                .putString(hashKey(uid), "$algo|$encodedSalt|$encodedHash")
                .remove(failedKey(uid))
                .remove(lockoutKey(uid))
                .apply()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            chars.fill('\u0000')
        }
    }

    fun verifyPasscode(uid: String, password: String): VerifyAttemptResult {
        val lockoutSec = getLockoutRemainingSeconds(uid)
        if (lockoutSec > 0L) {
            return VerifyAttemptResult.LockedOut(lockoutSec)
        }

        val stored = prefs.getString(hashKey(uid), null)
        if (stored.isNullOrBlank()) {
            return VerifyAttemptResult.Invalid(MAX_FAILED_ATTEMPTS)
        }
        val parts = stored.split("|")
        if (parts.size != 3) {
            return VerifyAttemptResult.Invalid(MAX_FAILED_ATTEMPTS)
        }

        val algo = parts[0]
        val salt = Base64.decode(parts[1], Base64.NO_WRAP)
        val expectedHash = Base64.decode(parts[2], Base64.NO_WRAP)
        val chars = password.toCharArray()

        return try {
            val candidateHash = deriveKey(chars, salt, algo)
            if (MessageDigest.isEqual(expectedHash, candidateHash)) {
                prefs.edit()
                    .remove(failedKey(uid))
                    .remove(lockoutKey(uid))
                    .apply()
                VerifyAttemptResult.Success
            } else {
                val failed = prefs.getInt(failedKey(uid), 0) + 1
                if (failed >= MAX_FAILED_ATTEMPTS) {
                    val lockUntil = System.currentTimeMillis() + LOCKOUT_DURATION_MS
                    prefs.edit()
                        .putInt(failedKey(uid), 0)
                        .putLong(lockoutKey(uid), lockUntil)
                        .apply()
                    VerifyAttemptResult.LockedOut(LOCKOUT_DURATION_MS / 1000L)
                } else {
                    prefs.edit().putInt(failedKey(uid), failed).apply()
                    VerifyAttemptResult.Invalid(MAX_FAILED_ATTEMPTS - failed)
                }
            }
        } finally {
            chars.fill('\u0000')
        }
    }

    fun clearPasscode(uid: String) {
        prefs.edit()
            .remove(hashKey(uid))
            .remove(failedKey(uid))
            .remove(lockoutKey(uid))
            .apply()
    }

    private fun preferredAlgorithm(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            "PBKDF2WithHmacSHA256"
        } else {
            "PBKDF2WithHmacSHA1"
        }
    }

    private fun deriveKey(password: CharArray, salt: ByteArray, algorithm: String): ByteArray {
        val spec = PBEKeySpec(password, salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(algorithm).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
