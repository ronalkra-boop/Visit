package com.example.visits.util

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHasher {
    private const val PREFIX = "pbkdf2$"
    private const val ITERATIONS = 32_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    fun isHashed(storedValue: String): Boolean = storedValue.startsWith(PREFIX)

    fun hash(password: String): String {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val derived = deriveKey(password, salt, ITERATIONS)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashB64 = Base64.encodeToString(derived, Base64.NO_WRAP)
        return "$PREFIX$ITERATIONS$$saltB64$$hashB64"
    }

    fun verify(password: String, storedValue: String): Boolean {
        if (!isHashed(storedValue)) {
            // Compatibilidad con cuentas creadas en la versión 1.x antes de migrar su hash
            return storedValue == password
        }
        val parts = storedValue.removePrefix(PREFIX).split("$")
        if (parts.size != 3) return false
        val iterations = parts[0].toIntOrNull() ?: return false
        val salt = try {
            Base64.decode(parts[1], Base64.NO_WRAP)
        } catch (_: Exception) {
            return false
        }
        val expected = try {
            Base64.decode(parts[2], Base64.NO_WRAP)
        } catch (_: Exception) {
            return false
        }
        val actual = deriveKey(password, salt, iterations)
        return MessageDigest.isEqual(actual, expected)
    }

    private fun deriveKey(password: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
