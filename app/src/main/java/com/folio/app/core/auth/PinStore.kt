/**
 * Secure persistent storage for backup in-app PIN using salted PBKDF2 hashing.
 * Supports API 24-25 via PBKDF2WithHmacSHA1 fallback and API 26+ via PBKDF2WithHmacSHA256.
 */
package com.folio.app.core.auth

import android.content.Context
import android.os.Build
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class PinStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("folio_auth", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_PIN_SALT = "pin_salt"
        private const val KEY_PIN_ALGO = "pin_algo"
        private const val ITERATIONS = 12_000
        private const val KEY_LENGTH_BITS = 256
        private const val ALGO_SHA256 = "PBKDF2WithHmacSHA256"
        private const val ALGO_SHA1 = "PBKDF2WithHmacSHA1"
    }

    fun hasPin(): Boolean {
        return prefs.contains(KEY_PIN_HASH) && prefs.contains(KEY_PIN_SALT)
    }

    fun savePin(pin: String): Boolean {
        if (pin.length !in 4..6 || !pin.all { it.isDigit() }) return false

        val algorithm = defaultAlgorithm()
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)

        val pinChars = pin.toCharArray()
        val hash = try {
            hashPin(pinChars, salt, algorithm)
        } finally {
            pinChars.fill('\u0000')
        }

        val saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashBase64 = Base64.encodeToString(hash, Base64.NO_WRAP)
        hash.fill(0)

        return prefs.edit()
            .putString(KEY_PIN_SALT, saltBase64)
            .putString(KEY_PIN_HASH, hashBase64)
            .putString(KEY_PIN_ALGO, algorithm)
            .commit()
    }

    fun verifyPin(enteredPin: String): Boolean {
        if (enteredPin.isEmpty()) return false
        val saltBase64 = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val storedHashBase64 = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val algorithm = prefs.getString(KEY_PIN_ALGO, null) ?: defaultAlgorithm()

        val salt = try {
            Base64.decode(saltBase64, Base64.NO_WRAP)
        } catch (_: IllegalArgumentException) {
            return false
        }
        val storedHash = try {
            Base64.decode(storedHashBase64, Base64.NO_WRAP)
        } catch (_: IllegalArgumentException) {
            return false
        }

        val pinChars = enteredPin.toCharArray()
        val enteredHash = try {
            hashPin(pinChars, salt, algorithm)
        } catch (_: Exception) {
            return false
        } finally {
            pinChars.fill('\u0000')
        }

        return try {
            MessageDigest.isEqual(enteredHash, storedHash)
        } finally {
            enteredHash.fill(0)
            storedHash.fill(0)
        }
    }

    fun clearPin() {
        prefs.edit()
            .remove(KEY_PIN_HASH)
            .remove(KEY_PIN_SALT)
            .remove(KEY_PIN_ALGO)
            .apply()
    }

    private fun defaultAlgorithm(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ALGO_SHA256
        } else {
            ALGO_SHA1
        }
    }

    private fun hashPin(pinChars: CharArray, salt: ByteArray, algorithm: String): ByteArray {
        val spec = PBEKeySpec(pinChars, salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(algorithm)
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}