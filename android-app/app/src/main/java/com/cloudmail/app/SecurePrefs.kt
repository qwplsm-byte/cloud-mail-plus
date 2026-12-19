package com.cloudmail.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * 用 Android Keystore 的 AES/GCM 密钥加密后存 SharedPreferences。
 * 解密本身不绑定指纹（锁屏密码认证无法和 CryptoObject 组合），由调用方先做用户验证。
 */
internal class SecurePrefs(private val prefName: String) {
    fun save(ctx: Context, value: String): Boolean {
        if (value.isEmpty()) return false
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key())
            val data = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
            ctx.getSharedPreferences(prefName, Context.MODE_PRIVATE).edit()
                .putString(K_VALUE, Base64.encodeToString(data, Base64.NO_WRAP))
                .putString(K_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
                .commit()
            true
        } catch (e: Exception) {
            false
        }
    }

    fun has(ctx: Context): Boolean =
        ctx.getSharedPreferences(prefName, Context.MODE_PRIVATE).contains(K_VALUE)

    fun read(ctx: Context): String? {
        return try {
            val prefs = ctx.getSharedPreferences(prefName, Context.MODE_PRIVATE)
            val data = prefs.getString(K_VALUE, null)
            val iv = prefs.getString(K_IV, null)
            if (data == null || iv == null) {
                null
            } else {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)))
                String(cipher.doFinal(Base64.decode(data, Base64.NO_WRAP)), Charsets.UTF_8)
            }
        } catch (e: Exception) {
            null
        }
    }

    fun clear(ctx: Context) {
        ctx.getSharedPreferences(prefName, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    companion object {
        private const val ALIAS = "cloudmail_login_token"
        private const val K_VALUE = "token"
        private const val K_IV = "iv"
    }
}

internal val bioStore = SecurePrefs("cm_secure")
internal val syncStore = SecurePrefs("cm_secure_sync")
