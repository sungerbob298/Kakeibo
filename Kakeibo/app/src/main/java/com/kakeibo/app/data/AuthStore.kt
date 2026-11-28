package com.kakeibo.app.data

import android.content.Context
import android.util.Base64
import java.security.SecureRandom
import java.security.MessageDigest
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Şifre ve uygulama ayarları. Şifrenin kendisi değil, tuzlanmış PBKDF2 özeti saklanır.
 */
class AuthStore(context: Context) {

    private val prefs = context.getSharedPreferences("kakeibo_auth", Context.MODE_PRIVATE)

    val hasAccount: Boolean get() = prefs.contains("hash")

    fun create(password: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        prefs.edit()
            .putString("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString("hash", Base64.encodeToString(hash(password, salt), Base64.NO_WRAP))
            .apply()
    }

    fun verify(password: String): Boolean {
        val salt = prefs.getString("salt", null)?.let { Base64.decode(it, Base64.NO_WRAP) } ?: return false
        val stored = prefs.getString("hash", null)?.let { Base64.decode(it, Base64.NO_WRAP) } ?: return false
        return MessageDigest.isEqual(stored, hash(password, salt))
    }

    fun change(old: String, new: String): Boolean {
        if (!verify(old)) return false
        create(new)
        return true
    }

    fun wipe() = prefs.edit().clear().apply()

    // ----- Ayarlar -----
    /** 0 = sistem, 1 = açık, 2 = koyu */
    var themeMode: Int
        get() = prefs.getInt("themeMode", 0)
        set(v) = prefs.edit().putInt("themeMode", v).apply()

    var biometric: Boolean
        get() = prefs.getBoolean("biometric", false)
        set(v) = prefs.edit().putBoolean("biometric", v).apply()

    var autoLock: Boolean
        get() = prefs.getBoolean("autoLock", true)
        set(v) = prefs.edit().putBoolean("autoLock", v).apply()

    private fun hash(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, 20_000, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }
}
