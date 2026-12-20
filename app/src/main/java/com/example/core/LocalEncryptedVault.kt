package com.example.core

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

interface VaultCipherProvider {
    fun encrypt(plainBytes: ByteArray): ByteArray
    fun decrypt(cipherBytes: ByteArray): ByteArray
}

/**
 * Hardware-backed Android Keystore AES-256-GCM cipher for protecting sensitive offline medical
 * memories, health summaries, and pending record drafts on the device.
 */
class AndroidKeystoreVaultCipher(
    private val keyAlias: String = "MaaSeeCareMedicalVaultKey"
) : VaultCipherProvider {

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(keyAlias, null) as? SecretKey
        if (existing != null) return existing

        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }

    override fun encrypt(plainBytes: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plainBytes)
        return byteArrayOf(iv.size.toByte()) + iv + encrypted
    }

    override fun decrypt(cipherBytes: ByteArray): ByteArray {
        require(cipherBytes.size > 13) { "Corrupted encrypted payload" }
        val ivLen = cipherBytes[0].toInt() and 0xFF
        val iv = cipherBytes.copyOfRange(1, 1 + ivLen)
        val payload = cipherBytes.copyOfRange(1 + ivLen, cipherBytes.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(payload)
    }
}

/**
 * Pure JVM AES-256-GCM cipher used in local automated unit tests when AndroidKeyStore is absent.
 */
class InMemoryAesGcmCipher(keyBytes: ByteArray? = null) : VaultCipherProvider {
    private val key: SecretKey = if (keyBytes != null) {
        SecretKeySpec(keyBytes, "AES")
    } else {
        ByteArray(32).also { SecureRandom().nextBytes(it) }.let { SecretKeySpec(it, "AES") }
    }

    override fun encrypt(plainBytes: ByteArray): ByteArray {
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(plainBytes)
        return byteArrayOf(iv.size.toByte()) + iv + encrypted
    }

    override fun decrypt(cipherBytes: ByteArray): ByteArray {
        val ivLen = cipherBytes[0].toInt() and 0xFF
        val iv = cipherBytes.copyOfRange(1, 1 + ivLen)
        val payload = cipherBytes.copyOfRange(1 + ivLen, cipherBytes.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return cipher.doFinal(payload)
    }
}

data class EncryptedSensitiveBundle(
    val userId: String,
    val memories: List<Pair<String, String>>,
    val latestSummaryText: String,
    val offlineNoticeTimestamp: String
)

/**
 * Encrypted local store for medical memories and summaries scoped strictly by UID.
 */
class LocalEncryptedVault(
    private val storageDir: File,
    private val cipherProvider: VaultCipherProvider = AndroidKeystoreVaultCipher()
) {
    constructor(context: Context) : this(
        storageDir = context.applicationContext.filesDir,
        cipherProvider = AndroidKeystoreVaultCipher()
    )

    private fun vaultFile(uid: String): File {
        val safeUid = uid.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(storageDir, "msc_vault_$safeUid.enc")
    }

    private fun escapeField(value: String): String =
        value.replace("\\", "\\\\")
            .replace("\n", "\\n")
            .replace("|", "\\p")

    private fun unescapeField(encoded: String): String {
        val sb = StringBuilder(encoded.length)
        var i = 0
        while (i < encoded.length) {
            val ch = encoded[i]
            if (ch == '\\' && i + 1 < encoded.length) {
                when (encoded[i + 1]) {
                    '\\' -> { sb.append('\\'); i += 2 }
                    'n' -> { sb.append('\n'); i += 2 }
                    'p' -> { sb.append('|'); i += 2 }
                    else -> { sb.append(ch); i++ }
                }
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString()
    }

    fun writeSensitiveBundle(uid: String, bundle: EncryptedSensitiveBundle): Boolean {
        if (uid.isBlank()) return false
        return try {
            if (!storageDir.exists()) storageDir.mkdirs()
            val payload = buildString {
                appendLine(escapeField(uid))
                appendLine(escapeField(bundle.latestSummaryText))
                appendLine(escapeField(bundle.offlineNoticeTimestamp))
                bundle.memories.forEach { (k, v) ->
                    append(escapeField(k)).append('|').append(escapeField(v)).append('\n')
                }
            }
            val encryptedBytes = cipherProvider.encrypt(payload.toByteArray(Charsets.UTF_8))
            vaultFile(uid).writeText(toHex(encryptedBytes))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun readSensitiveBundle(uid: String): EncryptedSensitiveBundle? {
        if (uid.isBlank()) return null
        val file = vaultFile(uid)
        if (!file.exists()) return null
        return try {
            val encoded = file.readText().trim()
            val cipherBytes = fromHex(encoded)
            val plain = String(cipherProvider.decrypt(cipherBytes), Charsets.UTF_8)
            val lines = plain.lines()
            if (lines.size < 3) return null
            val storedUid = unescapeField(lines[0])
            if (storedUid != uid) return null
            val latestSummary = unescapeField(lines[1])
            val offlineTs = unescapeField(lines[2])
            val pairs = lines.drop(3).filter { it.isNotEmpty() }.mapNotNull { line ->
                val idx = line.indexOf('|')
                if (idx >= 0) {
                    unescapeField(line.substring(0, idx)) to unescapeField(line.substring(idx + 1))
                } else null
            }
            EncryptedSensitiveBundle(
                userId = uid,
                memories = pairs,
                latestSummaryText = latestSummary,
                offlineNoticeTimestamp = offlineTs
            )
        } catch (_: Exception) {
            null
        }
    }

    fun wipeUserVault(uid: String): Boolean {
        if (uid.isBlank()) return false
        val file = vaultFile(uid)
        return if (file.exists()) file.delete() else true
    }

    private fun toHex(bytes: ByteArray): String =
        bytes.joinToString("") { "%02x".format(it.toInt() and 0xFF) }

    private fun fromHex(hex: String): ByteArray {
        require(hex.length % 2 == 0) { "Invalid hex length" }
        return ByteArray(hex.length / 2) { i ->
            hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }
}
