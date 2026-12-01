package com.moneymanagement.app.billing

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts and persists [TrialRecord] in app-internal storage using an AndroidKeyStore AES-GCM key.
 * Excluded from Auto Backup via backup_rules.xml / data_extraction_rules.xml.
 */
class TrialStore(context: Context) {

    private val file = File(context.filesDir, FILE_NAME)
    private val tmpFile = File(context.filesDir, "$FILE_NAME.tmp")

    @Synchronized
    fun read(): TrialRecord? {
        if (!file.exists()) return null
        return try {
            val payload = file.readBytes()
            if (payload.size <= GCM_IV_LENGTH) return null

            val iv = payload.copyOfRange(0, GCM_IV_LENGTH)
            val ciphertext = payload.copyOfRange(GCM_IV_LENGTH, payload.size)

            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            val json = String(cipher.doFinal(ciphertext), Charsets.UTF_8)
            fromJson(JSONObject(json))
        } catch (_: Exception) {
            null
        }
    }

    @Synchronized
    fun write(record: TrialRecord) {
        try {
            val plaintext = toJson(record).toString().toByteArray(Charsets.UTF_8)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plaintext)

            val combined = ByteArray(iv.size + encrypted.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)

            tmpFile.writeBytes(combined)
            if (!tmpFile.renameTo(file)) {
                file.writeBytes(combined)
                tmpFile.delete()
            }
        } catch (_: Exception) {
            // Fail gracefully if Keystore is temporarily unavailable
        }
    }

    @Synchronized
    fun clear() {
        runCatching { file.delete() }
        runCatching { tmpFile.delete() }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun toJson(r: TrialRecord): JSONObject = JSONObject().apply {
        put("trialStartMs", r.trialStartMs)
        put("maxSeenTimeMs", r.maxSeenTimeMs)
        put("lastElapsedRealtimeMs", r.lastElapsedRealtimeMs)
        put("accumulatedTamperElapsedMs", r.accumulatedTamperElapsedMs)
        put("trialConsumed", r.trialConsumed)
        put("clockTampered", r.clockTampered)
        put("cachedProOwned", r.cachedProOwned)
        put("expirySheetShown", r.expirySheetShown)
        put("legacyMigrated", r.legacyMigrated)
        put("cachedPlanType", r.cachedPlanType.name)
    }

    private fun fromJson(obj: JSONObject): TrialRecord {
        val rawPlan = obj.optString("cachedPlanType", UnlockedPlanType.LIFETIME.name)
        val cachedPlan = runCatching { UnlockedPlanType.valueOf(rawPlan) }
            .getOrDefault(UnlockedPlanType.LIFETIME)
        return TrialRecord(
            trialStartMs = obj.getLong("trialStartMs"),
            maxSeenTimeMs = obj.getLong("maxSeenTimeMs"),
            lastElapsedRealtimeMs = obj.optLong("lastElapsedRealtimeMs", 0L),
            accumulatedTamperElapsedMs = obj.optLong("accumulatedTamperElapsedMs", 0L),
            trialConsumed = obj.optBoolean("trialConsumed", false),
            clockTampered = obj.optBoolean("clockTampered", false),
            cachedProOwned = obj.optBoolean("cachedProOwned", false),
            expirySheetShown = obj.optBoolean("expirySheetShown", false),
            legacyMigrated = obj.optBoolean("legacyMigrated", false),
            cachedPlanType = cachedPlan,
        )
    }

    private companion object {
        const val FILE_NAME = "trial_meta.bin"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "aura_trial_aes_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_IV_LENGTH = 12
        const val GCM_TAG_BITS = 128
    }
}
