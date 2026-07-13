package com.anto426.glo.data.display

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.anto426.glo.sdk.model.DeviceId
import com.anto426.glo.sdk.model.DisplaySlot
import java.nio.charset.StandardCharsets
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores encrypted display-message drafts separately for each paired device.
 *
 * A draft is intentionally kept until the device reports the same value. This prevents a local
 * save from being presented as a successful hardware write while the signed upload protocol is
 * not available yet. Legacy plaintext values are replaced with AES-GCM ciphertext when read.
 */
class DisplayMessageRepository(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val encryptionKey: SecretKey by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        loadOrCreateEncryptionKey()
    }

    fun loadDrafts(deviceId: DeviceId): Map<DisplaySlot, String> =
        DisplaySlot.entries.mapNotNull { slot ->
            val key = storageKey(deviceId, slot)
            if (!preferences.contains(key)) null else readDraft(key)?.let { slot to it }
        }.toMap()

    fun saveDraft(deviceId: DeviceId, slot: DisplaySlot, text: String) {
        val key = storageKey(deviceId, slot)
        preferences.edit().putString(key, encrypt(key, text)).apply()
    }

    /** Removes drafts that have subsequently been confirmed by a fresh device read. */
    fun reconcile(
        deviceId: DeviceId,
        deviceMessages: Map<DisplaySlot, String>,
    ): Map<DisplaySlot, String> {
        val drafts = loadDrafts(deviceId).toMutableMap()
        val confirmed = drafts.filter { (slot, text) -> deviceMessages[slot] == text }.keys
        if (confirmed.isNotEmpty()) {
            preferences.edit().apply {
                confirmed.forEach { slot -> remove(storageKey(deviceId, slot)) }
            }.apply()
            confirmed.forEach(drafts::remove)
        }
        return drafts
    }

    private fun readDraft(key: String): String? {
        val stored = preferences.getString(key, null) ?: return null
        if (!stored.startsWith(ENCRYPTED_VALUE_PREFIX)) {
            val migrated = encrypt(key, stored)
            check(preferences.edit().putString(key, migrated).commit()) {
                "Unable to migrate display draft storage"
            }
            return stored
        }

        val decrypted = decryptOrNull(key, stored)
        if (decrypted == null) {
            // Fail closed if the ciphertext is damaged or belongs to a Keystore key that no
            // longer exists. Never expose the encoded value as if it were display text.
            preferences.edit().remove(key).apply()
        }
        return decrypted
    }

    private fun encrypt(key: String, plaintext: String): String {
        val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, encryptionKey)
        cipher.updateAAD(key.toByteArray(StandardCharsets.UTF_8))
        val ciphertext = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
        val encodedIv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val encodedCiphertext = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        return "$ENCRYPTED_VALUE_PREFIX$encodedIv:$encodedCiphertext"
    }

    private fun decryptOrNull(key: String, stored: String): String? = try {
        val encoded = stored.removePrefix(ENCRYPTED_VALUE_PREFIX)
        val separator = encoded.indexOf(':')
        require(separator > 0 && separator < encoded.lastIndex) { "Invalid encrypted draft" }
        val iv = Base64.decode(encoded.substring(0, separator), Base64.NO_WRAP)
        val ciphertext = Base64.decode(encoded.substring(separator + 1), Base64.NO_WRAP)
        val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            encryptionKey,
            GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv),
        )
        cipher.updateAAD(key.toByteArray(StandardCharsets.UTF_8))
        String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
    } catch (_: GeneralSecurityException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun loadOrCreateEncryptionKey(): SecretKey = synchronized(KEYSTORE_LOCK) {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return@synchronized it }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        keyGenerator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_SIZE_BITS)
                .setRandomizedEncryptionRequired(true)
                .build(),
        )
        keyGenerator.generateKey()
    }

    private fun storageKey(deviceId: DeviceId, slot: DisplaySlot): String {
        val encodedDeviceId = Base64.encodeToString(
            deviceId.value.toByteArray(StandardCharsets.UTF_8),
            Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING,
        )
        return "device_${encodedDeviceId}_${slot.name}"
    }

    private companion object {
        const val PREFERENCES_NAME = "display_message_drafts"
        const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        const val KEY_ALIAS = "glow_display_message_drafts_v1"
        const val CIPHER_TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEY_SIZE_BITS = 256
        const val GCM_TAG_LENGTH_BITS = 128
        const val ENCRYPTED_VALUE_PREFIX = "__glow_encrypted_display_v1__:"
        val KEYSTORE_LOCK = Any()
    }
}
