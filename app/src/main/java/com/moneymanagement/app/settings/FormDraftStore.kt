package com.moneymanagement.app.settings

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject

data class TransactionFormDraft(
    val type: String = "expense",
    val amountText: String = "",
    val note: String = "",
    val txnDate: String = "",
    val accountId: Long? = null,
    val categoryId: Long? = null,
    val paySource: String? = null,
    val creditCardId: Long? = null,
    val tags: String = "",
) {
    fun hasMeaningfulContent(): Boolean =
        amountText.isNotBlank() || note.isNotBlank() || tags.isNotBlank()
}

data class CreditCardFormDraft(
    val cardName: String = "",
    val bankName: String = "",
    val last4: String = "",
    val billingCycleDayText: String = "",
    val limitText: String = "",
    val balanceText: String = "",
    val totalDueText: String = "",
    val minDueText: String = "",
    val dueDate: String = "",
    val linkedAccountId: Long? = null,
    val colorHex: String = "#1E293B",
) {
    fun hasMeaningfulContent(): Boolean =
        cardName.isNotBlank() ||
            bankName.isNotBlank() ||
            last4.isNotBlank() ||
            billingCycleDayText.isNotBlank() ||
            limitText.isNotBlank() ||
            balanceText.isNotBlank() ||
            totalDueText.isNotBlank() ||
            minDueText.isNotBlank() ||
            dueDate.isNotBlank() ||
            linkedAccountId != null
}

/**
 * Persists in-progress form drafts across Back presses, sheet dismissals, screen switches,
 * and process/configuration recreation so entered details are never lost unexpectedly.
 */
object FormDraftStore {
    private const val PREFS_NAME = "form_drafts"
    private const val PREFIX_TXN = "txn_"
    private const val PREFIX_CARD = "card_"

    private var prefs: SharedPreferences? = null
    private val memoryStore = mutableMapOf<String, String>()

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    fun getTransactionDraft(key: String): TransactionFormDraft? {
        val raw = readRaw("$PREFIX_TXN$key") ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            TransactionFormDraft(
                type = obj.optString("type", "expense"),
                amountText = obj.optString("amountText", ""),
                note = obj.optString("note", ""),
                txnDate = obj.optString("txnDate", ""),
                accountId = if (!obj.has("accountId") || obj.isNull("accountId")) null else obj.optLong("accountId"),
                categoryId = if (!obj.has("categoryId") || obj.isNull("categoryId")) null else obj.optLong("categoryId"),
                paySource = if (!obj.has("paySource") || obj.isNull("paySource")) null else obj.optString("paySource"),
                creditCardId = if (!obj.has("creditCardId") || obj.isNull("creditCardId")) null else obj.optLong("creditCardId"),
                tags = obj.optString("tags", ""),
            )
        }.getOrNull()
    }

    fun saveTransactionDraft(key: String, draft: TransactionFormDraft) {
        if (!draft.hasMeaningfulContent()) {
            clearTransactionDraft(key)
            return
        }
        val obj = JSONObject().apply {
            put("type", draft.type)
            put("amountText", draft.amountText)
            put("note", draft.note)
            put("txnDate", draft.txnDate)
            if (draft.accountId != null) put("accountId", draft.accountId) else put("accountId", JSONObject.NULL)
            if (draft.categoryId != null) put("categoryId", draft.categoryId) else put("categoryId", JSONObject.NULL)
            if (draft.paySource != null) put("paySource", draft.paySource) else put("paySource", JSONObject.NULL)
            if (draft.creditCardId != null) put("creditCardId", draft.creditCardId) else put("creditCardId", JSONObject.NULL)
            put("tags", draft.tags)
        }
        writeRaw("$PREFIX_TXN$key", obj.toString())
    }

    fun clearTransactionDraft(key: String) {
        removeRaw("$PREFIX_TXN$key")
    }

    fun getCreditCardDraft(key: String = "add"): CreditCardFormDraft? {
        val raw = readRaw("$PREFIX_CARD$key") ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            CreditCardFormDraft(
                cardName = obj.optString("cardName", ""),
                bankName = obj.optString("bankName", ""),
                last4 = obj.optString("last4", ""),
                billingCycleDayText = obj.optString("billingCycleDayText", ""),
                limitText = obj.optString("limitText", ""),
                balanceText = obj.optString("balanceText", ""),
                totalDueText = obj.optString("totalDueText", ""),
                minDueText = obj.optString("minDueText", ""),
                dueDate = obj.optString("dueDate", ""),
                linkedAccountId = if (!obj.has("linkedAccountId") || obj.isNull("linkedAccountId")) null else obj.optLong("linkedAccountId"),
                colorHex = obj.optString("colorHex", "#1E293B"),
            )
        }.getOrNull()
    }

    fun saveCreditCardDraft(key: String = "add", draft: CreditCardFormDraft) {
        if (!draft.hasMeaningfulContent()) {
            clearCreditCardDraft(key)
            return
        }
        val obj = JSONObject().apply {
            put("cardName", draft.cardName)
            put("bankName", draft.bankName)
            put("last4", draft.last4)
            put("billingCycleDayText", draft.billingCycleDayText)
            put("limitText", draft.limitText)
            put("balanceText", draft.balanceText)
            put("totalDueText", draft.totalDueText)
            put("minDueText", draft.minDueText)
            put("dueDate", draft.dueDate)
            if (draft.linkedAccountId != null) put("linkedAccountId", draft.linkedAccountId) else put("linkedAccountId", JSONObject.NULL)
            put("colorHex", draft.colorHex)
        }
        writeRaw("$PREFIX_CARD$key", obj.toString())
    }

    fun clearCreditCardDraft(key: String = "add") {
        removeRaw("$PREFIX_CARD$key")
    }

    fun clearAllDrafts() {
        memoryStore.clear()
        prefs?.edit()?.clear()?.apply()
    }

    @Synchronized
    private fun readRaw(fullKey: String): String? =
        memoryStore[fullKey] ?: prefs?.getString(fullKey, null)?.also { memoryStore[fullKey] = it }

    @Synchronized
    private fun writeRaw(fullKey: String, value: String) {
        memoryStore[fullKey] = value
        prefs?.edit()?.putString(fullKey, value)?.apply()
    }

    @Synchronized
    private fun removeRaw(fullKey: String) {
        memoryStore.remove(fullKey)
        prefs?.edit()?.remove(fullKey)?.apply()
    }
}
