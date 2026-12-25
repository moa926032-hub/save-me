package com.mo.saveme.data

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Local-only sign-in: a name, a PIN hashed with PBKDF2, and an optional fingerprint
 * unlock. No server, no account, nothing leaves the phone — an emergency app has to
 * work with no network.
 */
class AuthStore(context: Context) {

    private val sp = context.applicationContext.getSharedPreferences("saveme_auth", Context.MODE_PRIVATE)

    /** Kept in memory only, so killing the app locks it again. */
    var unlocked: Boolean = false

    val hasPin: Boolean
        get() = sp.contains("pin_hash") && sp.contains("pin_salt")

    var biometricEnabled: Boolean
        get() = sp.getBoolean("biometric_enabled", false)
        set(value) = sp.edit().putBoolean("biometric_enabled", value).apply()

    var pinLength: Int
        get() = sp.getInt("pin_length", 4)
        private set

    fun setPin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = hash(pin, salt)
        sp.edit()
            .putString("pin_salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString("pin_hash", Base64.encodeToString(hash, Base64.NO_WRAP))
            .putInt("pin_length", pin.length)
            .apply()
    }

    fun checkPin(pin: String): Boolean {
        val salt = sp.getString("pin_salt", null) ?: return false
        val stored = sp.getString("pin_hash", null) ?: return false
        val saltBytes = Base64.decode(salt, Base64.NO_WRAP)
        val candidate = Base64.encodeToString(hash(pin, saltBytes), Base64.NO_WRAP)
        return candidate == stored
    }

    fun clear() {
        sp.edit().clear().apply()
        unlocked = false
    }

    private fun hash(pin: String, salt: ByteArray): ByteArray {
        return try {
            val spec = PBEKeySpec(pin.toCharArray(), salt, 60_000, 256)
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } catch (e: Exception) {
            MessageDigest.getInstance("SHA-256").digest(salt + pin.toByteArray())
        }
    }
}
