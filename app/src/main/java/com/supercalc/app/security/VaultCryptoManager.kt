package com.supercalc.app.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.File
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Hardware-backed encryption manager for Safe Space and optional Metals API key.
 * - Wrapping key stored inside AndroidKeyStore (AES-256-GCM, non-exportable).
 * - Random 256-bit Data Encryption Key (DEK) wrapped by BOTH:
 *   (a) PBKDF2-HMAC-SHA256 derived from user PIN/password
 *   (b) PBKDF2-HMAC-SHA256 derived from one-time Recovery Code
 *   (c) AndroidKeyStore key (only used for optional BiometricPrompt quick unlock)
 * - Plaintext credentials are never stored.
 */
class VaultCryptoManager(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("safe_space_prefs", Context.MODE_PRIVATE)
    private val vaultDir = File(appContext.filesDir, "safe_space").apply { mkdirs() }
    private val rng = SecureRandom()

    @Volatile
    private var unlockedDek: ByteArray? = null

    companion object {
        private const val KEYSTORE_ALIAS = "supercalc_vault_master_v1"
        private const val API_KEY_ALIAS = "supercalc_api_wrap_v1"
        private const val ANDROID_KS = "AndroidKeyStore"
        private const val PBKDF2_ITERATIONS = 120_000
        private const val GCM_TAG_BITS = 128
        private const val MAX_FREE_ATTEMPTS = 5
    }

    val isConfigured: Boolean
        get() = prefs.contains("wrapped_dek_cred") && prefs.contains("cred_salt")

    val isUnlocked: Boolean
        get() = unlockedDek != null

    val hasMetalsApiKey: Boolean
        get() = prefs.contains("enc_metals_key")

    fun remainingLockoutSeconds(): Long {
        val until = prefs.getLong("lockout_until_ms", 0L)
        val diff = until - System.currentTimeMillis()
        return if (diff > 0) (diff / 1000L) + 1L else 0L
    }

    /** Creates a new vault credential, generates random DEK, wraps it, returns one-time Recovery Code. */
    fun setupVault(credential: String): String {
        val dek = ByteArray(32).also { rng.nextBytes(it) }
        val credSalt = ByteArray(16).also { rng.nextBytes(it) }
        val credKey = deriveKey(credential, credSalt)
        val wrappedByCred = aesGcmEncrypt(dek, credKey)

        val recoveryCode = generateRecoveryCode()
        val recSalt = ByteArray(16).also { rng.nextBytes(it) }
        val recKey = deriveKey(recoveryCode.replace("-", "").uppercase(), recSalt)
        val wrappedByRec = aesGcmEncrypt(dek, recKey)

        val ksKey = getOrCreateKeystoreKey(KEYSTORE_ALIAS)
        val wrappedByKs = aesGcmEncryptKeystore(dek, ksKey)

        prefs.edit()
            .putString("cred_salt", b64(credSalt))
            .putString("wrapped_dek_cred", b64(wrappedByCred))
            .putString("rec_salt", b64(recSalt))
            .putString("wrapped_dek_rec", b64(wrappedByRec))
            .putString("wrapped_dek_ks", b64(wrappedByKs))
            .putInt("failed_attempts", 0)
            .putLong("lockout_until_ms", 0L)
            .apply()

        unlockedDek = dek
        return recoveryCode
    }

    fun unlockWithCredential(credential: String): Boolean {
        if (remainingLockoutSeconds() > 0L) return false
        val salt = prefs.getString("cred_salt", null)?.let { unb64(it) } ?: return false
        val wrapped = prefs.getString("wrapped_dek_cred", null)?.let { unb64(it) } ?: return false
        return try {
            val key = deriveKey(credential, salt)
            val dek = aesGcmDecrypt(wrapped, key)
            unlockedDek = dek
            prefs.edit().putInt("failed_attempts", 0).putLong("lockout_until_ms", 0L).apply()
            true
        } catch (_: Throwable) {
            recordFailure()
            false
        }
    }

    fun unlockWithRecoveryCode(code: String): Boolean {
        val salt = prefs.getString("rec_salt", null)?.let { unb64(it) } ?: return false
        val wrapped = prefs.getString("wrapped_dek_rec", null)?.let { unb64(it) } ?: return false
        return try {
            val normalized = code.trim().replace("-", "").replace(" ", "").uppercase()
            val key = deriveKey(normalized, salt)
            val dek = aesGcmDecrypt(wrapped, key)
            unlockedDek = dek
            prefs.edit().putInt("failed_attempts", 0).putLong("lockout_until_ms", 0L).apply()
            true
        } catch (_: Throwable) {
            recordFailure()
            false
        }
    }

    /** Called ONLY after successful platform BiometricPrompt authentication. */
    fun unlockAfterBiometric(): Boolean {
        val wrapped = prefs.getString("wrapped_dek_ks", null)?.let { unb64(it) } ?: return false
        return try {
            val ksKey = getOrCreateKeystoreKey(KEYSTORE_ALIAS)
            unlockedDek = aesGcmDecryptKeystore(wrapped, ksKey)
            prefs.edit().putInt("failed_attempts", 0).putLong("lockout_until_ms", 0L).apply()
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun lock() {
        unlockedDek?.fill(0)
        unlockedDek = null
    }

    fun resetAndWipe() {
        lock()
        vaultDir.listFiles()?.forEach { secureDeleteFile(it) }
        prefs.edit()
            .remove("cred_salt")
            .remove("wrapped_dek_cred")
            .remove("rec_salt")
            .remove("wrapped_dek_rec")
            .remove("wrapped_dek_ks")
            .remove("failed_attempts")
            .remove("lockout_until_ms")
            .apply()
    }

    fun encryptText(plain: String): String {
        val dek = checkNotNull(unlockedDek) { "Vault is locked" }
        return b64(aesGcmEncrypt(plain.toByteArray(Charsets.UTF_8), dek))
    }

    fun decryptText(cipherB64: String): String {
        val dek = checkNotNull(unlockedDek) { "Vault is locked" }
        return String(aesGcmDecrypt(unb64(cipherB64), dek), Charsets.UTF_8)
    }

    fun writeEncryptedBlob(plainBytes: ByteArray): String {
        val dek = checkNotNull(unlockedDek) { "Vault is locked" }
        val fileName = "v_${System.nanoTime()}_${rng.nextInt(99999)}.enc"
        val enc = aesGcmEncrypt(plainBytes, dek)
        File(vaultDir, fileName).writeBytes(enc)
        return fileName
    }

    fun readEncryptedBlob(fileName: String): ByteArray {
        val dek = checkNotNull(unlockedDek) { "Vault is locked" }
        val enc = File(vaultDir, fileName).readBytes()
        return aesGcmDecrypt(enc, dek)
    }

    fun deleteEncryptedBlob(fileName: String) {
        val f = File(vaultDir, fileName)
        if (f.exists()) secureDeleteFile(f)
    }

    // Encrypted optional user API key for Metals/Commodities (AndroidKeyStore)
    fun saveMetalsApiKey(rawKey: String) {
        if (rawKey.isBlank()) {
            prefs.edit().remove("enc_metals_key").apply()
            return
        }
        val ksKey = getOrCreateKeystoreKey(API_KEY_ALIAS)
        val enc = aesGcmEncryptKeystore(rawKey.trim().toByteArray(Charsets.UTF_8), ksKey)
        prefs.edit().putString("enc_metals_key", b64(enc)).apply()
    }

    fun getMetalsApiKey(): String? {
        val enc = prefs.getString("enc_metals_key", null) ?: return null
        return try {
            val ksKey = getOrCreateKeystoreKey(API_KEY_ALIAS)
            String(aesGcmDecryptKeystore(unb64(enc), ksKey), Charsets.UTF_8)
        } catch (_: Throwable) {
            null
        }
    }

    private fun recordFailure() {
        val fails = prefs.getInt("failed_attempts", 0) + 1
        val lockMs = if (fails >= MAX_FREE_ATTEMPTS) {
            val exp = (fails - MAX_FREE_ATTEMPTS).coerceAtMost(5)
            System.currentTimeMillis() + (30_000L shl exp)
        } else 0L
        prefs.edit().putInt("failed_attempts", fails).putLong("lockout_until_ms", lockMs).apply()
    }

    private fun secureDeleteFile(file: File) {
        try {
            val len = file.length().toInt().coerceAtMost(1024 * 1024)
            if (len > 0) {
                val zeros = ByteArray(len)
                file.writeBytes(zeros)
            }
        } catch (_: Throwable) {
        }
        file.delete()
    }

    private fun deriveKey(secret: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(secret.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded
    }

    private fun aesGcmEncrypt(plain: ByteArray, keyBytes: ByteArray): ByteArray {
        val iv = ByteArray(12).also { rng.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        val ct = cipher.doFinal(plain)
        return iv + ct
    }

    private fun aesGcmDecrypt(blob: ByteArray, keyBytes: ByteArray): ByteArray {
        require(blob.size > 12)
        val iv = blob.copyOfRange(0, 12)
        val ct = blob.copyOfRange(12, blob.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ct)
    }

    private fun getOrCreateKeystoreKey(alias: String): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KS).apply { load(null) }
        val existing = ks.getKey(alias, null) as? SecretKey
        if (existing != null) return existing
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KS)
        gen.init(
            KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    private fun aesGcmEncryptKeystore(plain: ByteArray, key: SecretKey): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ct = cipher.doFinal(plain)
        return byteArrayOf(iv.size.toByte()) + iv + ct
    }

    private fun aesGcmDecryptKeystore(blob: ByteArray, key: SecretKey): ByteArray {
        val ivLen = blob[0].toInt() and 0xFF
        val iv = blob.copyOfRange(1, 1 + ivLen)
        val ct = blob.copyOfRange(1 + ivLen, blob.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ct)
    }

    private fun generateRecoveryCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val groups = (0 until 4).map {
            (0 until 4).map { alphabet[rng.nextInt(alphabet.length)] }.joinToString("")
        }
        return groups.joinToString("-")
    }

    private fun b64(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)
    private fun unb64(str: String): ByteArray = Base64.decode(str, Base64.NO_WRAP)
}
