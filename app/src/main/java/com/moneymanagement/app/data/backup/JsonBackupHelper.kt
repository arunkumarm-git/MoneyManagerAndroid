package com.moneymanagement.app.data.backup

import com.moneymanagement.app.data.Account
import com.moneymanagement.app.data.BudgetFramework
import com.moneymanagement.app.data.Category
import com.moneymanagement.app.data.CategoryBucketMapping
import com.moneymanagement.app.data.CreditCard
import com.moneymanagement.app.data.Debt
import com.moneymanagement.app.data.EmergencyFundAllocation
import com.moneymanagement.app.data.FrameworkBucket
import com.moneymanagement.app.data.PaymentReminder
import com.moneymanagement.app.data.RecurringTransaction
import com.moneymanagement.app.data.SavingsGoal
import com.moneymanagement.app.data.Transaction
import com.moneymanagement.app.data.formatTransactionTags
import com.moneymanagement.app.data.hasTransactionTag
import com.moneymanagement.app.data.parseTransactionTags
import kotlin.math.abs
import org.json.JSONArray
import org.json.JSONObject

data class BackupFrameworkSettings(
    val activeFrameworkId: String = "vedic",
    val isFrameworkConfigured: Boolean = false,
    val monthlyIncomeOverride: Double = 0.0,
    val safeToSpendCapByLiquidity: Boolean = true,
    val safeToSpendIncludeBills: Boolean = true,
    val countUnspentAsWealthBucket: Boolean = true,
)

data class DatabaseBackup(
    val version: Int,
    val exportedAt: String,
    val accounts: List<Account>,
    val categories: List<Category>,
    val transactions: List<Transaction>,
    val emergencyFunds: List<EmergencyFundAllocation> = emptyList(),
    val trialStartedAtMs: Long? = null,
    val budgetFrameworks: List<BudgetFramework> = emptyList(),
    val frameworkBuckets: List<FrameworkBucket> = emptyList(),
    val categoryBucketMappings: List<CategoryBucketMapping> = emptyList(),
    val creditCards: List<CreditCard> = emptyList(),
    val debts: List<Debt> = emptyList(),
    val recurringTransactions: List<RecurringTransaction> = emptyList(),
    val savingsGoals: List<SavingsGoal> = emptyList(),
    val paymentReminders: List<PaymentReminder> = emptyList(),
    val frameworkSettings: BackupFrameworkSettings? = null,
    val smsTrackingEnabled: Boolean? = null,
    val autoApproveSms: Boolean? = null,
)

object JsonBackupHelper {

    fun exportToJson(
        accounts: List<Account>,
        categories: List<Category>,
        transactions: List<Transaction>,
        emergencyFunds: List<EmergencyFundAllocation> = emptyList(),
        trialStartedAtMs: Long? = null,
        budgetFrameworks: List<BudgetFramework> = emptyList(),
        frameworkBuckets: List<FrameworkBucket> = emptyList(),
        categoryBucketMappings: List<CategoryBucketMapping> = emptyList(),
        creditCards: List<CreditCard> = emptyList(),
        debts: List<Debt> = emptyList(),
        recurringTransactions: List<RecurringTransaction> = emptyList(),
        savingsGoals: List<SavingsGoal> = emptyList(),
        paymentReminders: List<PaymentReminder> = emptyList(),
        frameworkSettings: BackupFrameworkSettings? = null,
        smsTrackingEnabled: Boolean? = null,
        autoApproveSms: Boolean? = null,
    ): String {
        val root = JSONObject()
        root.put("version", 7)
        root.put("exportedAt", java.time.LocalDateTime.now().toString())
        if (trialStartedAtMs != null && trialStartedAtMs > 0L) {
            root.put("trialStartedAtMs", trialStartedAtMs)
        }

        // Accounts
        val accArr = JSONArray()
        for (acc in accounts) {
            val obj = JSONObject()
            obj.put("id", acc.id)
            obj.put("name", acc.name)
            obj.put("type", acc.type)
            obj.put("initialBalance", acc.initialBalance)
            obj.put("createdAt", acc.createdAt)
            accArr.put(obj)
        }
        root.put("accounts", accArr)

        // Categories
        val catArr = JSONArray()
        for (cat in categories) {
            val obj = JSONObject()
            obj.put("id", cat.id)
            obj.put("name", cat.name)
            obj.put("type", cat.type)
            if (cat.monthlyBudget != null) {
                obj.put("monthlyBudget", cat.monthlyBudget)
            } else {
                obj.put("monthlyBudget", JSONObject.NULL)
            }
            obj.put("createdAt", cat.createdAt)
            catArr.put(obj)
        }
        root.put("categories", catArr)

        // Transactions
        val txnArr = JSONArray()
        for (txn in transactions) {
            val obj = JSONObject()
            obj.put("id", txn.id)
            if (txn.accountId != null) obj.put("accountId", txn.accountId) else obj.put("accountId", JSONObject.NULL)
            if (txn.toAccountId != null) obj.put("toAccountId", txn.toAccountId) else obj.put("toAccountId", JSONObject.NULL)
            if (txn.categoryId != null) obj.put("categoryId", txn.categoryId) else obj.put("categoryId", JSONObject.NULL)
            if (txn.creditCardId != null) obj.put("creditCardId", txn.creditCardId) else obj.put("creditCardId", JSONObject.NULL)
            obj.put("type", txn.type)
            obj.put("amount", txn.amount)
            if (txn.note != null) obj.put("note", txn.note) else obj.put("note", JSONObject.NULL)
            obj.put("txnDate", txn.txnDate)
            obj.put("createdAt", txn.createdAt)
            obj.put("tags", txn.tags)
            txnArr.put(obj)
        }
        root.put("transactions", txnArr)

        // Emergency Funds
        val efArr = JSONArray()
        for (ef in emergencyFunds) {
            val obj = JSONObject()
            obj.put("id", ef.id)
            obj.put("name", ef.name)
            obj.put("institution", ef.institution)
            obj.put("storageType", ef.storageType)
            obj.put("amount", ef.amount)
            if (ef.returnRate != null) obj.put("returnRate", ef.returnRate) else obj.put("returnRate", JSONObject.NULL)
            if (ef.notes != null) obj.put("notes", ef.notes) else obj.put("notes", JSONObject.NULL)
            if (ef.linkedAccountId != null) obj.put("linkedAccountId", ef.linkedAccountId) else obj.put("linkedAccountId", JSONObject.NULL)
            obj.put("createdAt", ef.createdAt)
            obj.put("updatedAt", ef.updatedAt)
            efArr.put(obj)
        }
        root.put("emergencyFunds", efArr)

        // Budget Frameworks
        val fwArr = JSONArray()
        for (fw in budgetFrameworks) {
            val obj = JSONObject()
            obj.put("id", fw.id)
            obj.put("name", fw.name)
            obj.put("description", fw.description)
            obj.put("isBuiltIn", fw.isBuiltIn)
            obj.put("createdAt", fw.createdAt)
            fwArr.put(obj)
        }
        root.put("budgetFrameworks", fwArr)

        // Framework Buckets
        val bucketArr = JSONArray()
        for (b in frameworkBuckets) {
            val obj = JSONObject()
            obj.put("id", b.id)
            obj.put("frameworkId", b.frameworkId)
            obj.put("bucketKey", b.bucketKey)
            obj.put("name", b.name)
            obj.put("subtitle", b.subtitle)
            obj.put("targetPercent", b.targetPercent)
            obj.put("role", b.role)
            obj.put("colorHex", b.colorHex)
            obj.put("sortOrder", b.sortOrder)
            bucketArr.put(obj)
        }
        root.put("frameworkBuckets", bucketArr)

        // Category Bucket Mappings
        val mapArr = JSONArray()
        for (m in categoryBucketMappings) {
            val obj = JSONObject()
            obj.put("frameworkId", m.frameworkId)
            obj.put("categoryId", m.categoryId)
            obj.put("bucketId", m.bucketId)
            mapArr.put(obj)
        }
        root.put("categoryBucketMappings", mapArr)

        // Credit Cards
        val ccArr = JSONArray()
        for (cc in creditCards) {
            val obj = JSONObject()
            obj.put("id", cc.id)
            obj.put("cardName", cc.cardName)
            obj.put("bankName", cc.bankName)
            if (cc.lastFourDigits != null) obj.put("lastFourDigits", cc.lastFourDigits) else obj.put("lastFourDigits", JSONObject.NULL)
            obj.put("creditLimit", cc.creditLimit)
            obj.put("currentBalance", cc.currentBalance)
            obj.put("totalDue", cc.totalDue)
            obj.put("minDue", cc.minDue)
            if (cc.dueDate != null) obj.put("dueDate", cc.dueDate) else obj.put("dueDate", JSONObject.NULL)
            obj.put("isPaid", cc.isPaid)
            if (cc.billingCycleDay != null) obj.put("billingCycleDay", cc.billingCycleDay) else obj.put("billingCycleDay", JSONObject.NULL)
            obj.put("colorHex", cc.colorHex)
            if (cc.linkedAccountId != null) obj.put("linkedAccountId", cc.linkedAccountId) else obj.put("linkedAccountId", JSONObject.NULL)
            obj.put("createdAt", cc.createdAt)
            ccArr.put(obj)
        }
        root.put("creditCards", ccArr)

        // Debts
        val debtArr = JSONArray()
        for (d in debts) {
            val obj = JSONObject()
            obj.put("id", d.id)
            obj.put("name", d.name)
            obj.put("debtType", d.debtType)
            obj.put("balance", d.balance)
            obj.put("interestRateApr", d.interestRateApr)
            obj.put("minPayment", d.minPayment)
            if (d.linkedCreditCardId != null) obj.put("linkedCreditCardId", d.linkedCreditCardId) else obj.put("linkedCreditCardId", JSONObject.NULL)
            obj.put("colorHex", d.colorHex)
            obj.put("createdAt", d.createdAt)
            obj.put("updatedAt", d.updatedAt)
            debtArr.put(obj)
        }
        root.put("debts", debtArr)

        // Recurring Transactions
        val recArr = JSONArray()
        for (r in recurringTransactions) {
            val obj = JSONObject()
            obj.put("id", r.id)
            if (r.accountId != null) obj.put("accountId", r.accountId) else obj.put("accountId", JSONObject.NULL)
            if (r.toAccountId != null) obj.put("toAccountId", r.toAccountId) else obj.put("toAccountId", JSONObject.NULL)
            if (r.creditCardId != null) obj.put("creditCardId", r.creditCardId) else obj.put("creditCardId", JSONObject.NULL)
            if (r.categoryId != null) obj.put("categoryId", r.categoryId) else obj.put("categoryId", JSONObject.NULL)
            obj.put("type", r.type)
            obj.put("amount", r.amount)
            obj.put("frequency", r.frequency)
            obj.put("scheduleKind", r.scheduleKind)
            if (r.totalInstallments != null) obj.put("totalInstallments", r.totalInstallments) else obj.put("totalInstallments", JSONObject.NULL)
            obj.put("completedInstallments", r.completedInstallments)
            if (r.principalAmount != null) obj.put("principalAmount", r.principalAmount) else obj.put("principalAmount", JSONObject.NULL)
            if (r.interestRateApr != null) obj.put("interestRateApr", r.interestRateApr) else obj.put("interestRateApr", JSONObject.NULL)
            obj.put("startDate", r.startDate)
            obj.put("nextDueDate", r.nextDueDate)
            if (r.note != null) obj.put("note", r.note) else obj.put("note", JSONObject.NULL)
            obj.put("autoApply", r.autoApply)
            obj.put("isActive", r.isActive)
            obj.put("blocksCardLimit", r.blocksCardLimit)
            obj.put("createdAt", r.createdAt)
            recArr.put(obj)
        }
        root.put("recurringTransactions", recArr)

        // Savings Goals
        val goalArr = JSONArray()
        for (g in savingsGoals) {
            val obj = JSONObject()
            obj.put("id", g.id)
            obj.put("name", g.name)
            obj.put("targetAmount", g.targetAmount)
            obj.put("currentAmount", g.currentAmount)
            if (g.targetDate != null) obj.put("targetDate", g.targetDate) else obj.put("targetDate", JSONObject.NULL)
            obj.put("colorHex", g.colorHex)
            obj.put("createdAt", g.createdAt)
            goalArr.put(obj)
        }
        root.put("savingsGoals", goalArr)

        // Payment Reminders
        val prArr = JSONArray()
        for (pr in paymentReminders) {
            val obj = JSONObject()
            obj.put("id", pr.id)
            obj.put("title", pr.title)
            if (pr.amount != null) obj.put("amount", pr.amount) else obj.put("amount", JSONObject.NULL)
            if (pr.accountId != null) obj.put("accountId", pr.accountId) else obj.put("accountId", JSONObject.NULL)
            if (pr.creditCardId != null) obj.put("creditCardId", pr.creditCardId) else obj.put("creditCardId", JSONObject.NULL)
            if (pr.categoryId != null) obj.put("categoryId", pr.categoryId) else obj.put("categoryId", JSONObject.NULL)
            obj.put("frequency", pr.frequency)
            if (pr.dueDayOfMonth != null) obj.put("dueDayOfMonth", pr.dueDayOfMonth) else obj.put("dueDayOfMonth", JSONObject.NULL)
            obj.put("nextDueDate", pr.nextDueDate)
            obj.put("remindDaysBefore", pr.remindDaysBefore)
            if (pr.snoozedUntil != null) obj.put("snoozedUntil", pr.snoozedUntil) else obj.put("snoozedUntil", JSONObject.NULL)
            if (pr.lastNotifiedDate != null) obj.put("lastNotifiedDate", pr.lastNotifiedDate) else obj.put("lastNotifiedDate", JSONObject.NULL)
            if (pr.lastPaidDate != null) obj.put("lastPaidDate", pr.lastPaidDate) else obj.put("lastPaidDate", JSONObject.NULL)
            obj.put("isActive", pr.isActive)
            if (pr.note != null) obj.put("note", pr.note) else obj.put("note", JSONObject.NULL)
            obj.put("createdAt", pr.createdAt)
            prArr.put(obj)
        }
        root.put("paymentReminders", prArr)

        if (frameworkSettings != null) {
            val fwSettingsObj = JSONObject()
            fwSettingsObj.put("activeFrameworkId", frameworkSettings.activeFrameworkId)
            fwSettingsObj.put("isFrameworkConfigured", frameworkSettings.isFrameworkConfigured)
            fwSettingsObj.put("monthlyIncomeOverride", frameworkSettings.monthlyIncomeOverride)
            fwSettingsObj.put("safeToSpendCapByLiquidity", frameworkSettings.safeToSpendCapByLiquidity)
            fwSettingsObj.put("safeToSpendIncludeBills", frameworkSettings.safeToSpendIncludeBills)
            fwSettingsObj.put("countUnspentAsWealthBucket", frameworkSettings.countUnspentAsWealthBucket)
            root.put("frameworkSettings", fwSettingsObj)
        }
        if (smsTrackingEnabled != null) {
            root.put("smsTrackingEnabled", smsTrackingEnabled)
        }
        if (autoApproveSms != null) {
            root.put("autoApproveSms", autoApproveSms)
        }

        return root.toString(2)
    }

    private fun JSONObject.optNullablePositiveLong(key: String): Long? =
        if (!has(key) || isNull(key)) null else optLong(key, 0L).takeIf { it > 0L }

    fun parseFromJson(jsonString: String): DatabaseBackup {
        val root = JSONObject(jsonString)
        val version = root.optInt("version", 1)
        val exportedAt = root.optString("exportedAt", "")
        val trialStartedAtMs = if (root.has("trialStartedAtMs") && !root.isNull("trialStartedAtMs")) {
            root.optLong("trialStartedAtMs", 0L).takeIf { it > 0L }
        } else null

        val accList = mutableListOf<Account>()
        val accArr = root.optJSONArray("accounts") ?: JSONArray()
        for (i in 0 until accArr.length()) {
            val obj = accArr.getJSONObject(i)
            accList.add(
                Account(
                    id = obj.optLong("id", 0),
                    name = obj.getString("name"),
                    type = obj.getString("type"),
                    initialBalance = obj.optDouble("initialBalance", 0.0),
                    createdAt = obj.optString("createdAt", ""),
                )
            )
        }

        val catList = mutableListOf<Category>()
        val catArr = root.optJSONArray("categories") ?: JSONArray()
        for (i in 0 until catArr.length()) {
            val obj = catArr.getJSONObject(i)
            val budget = if (obj.isNull("monthlyBudget")) null else obj.optDouble("monthlyBudget")
            catList.add(
                Category(
                    id = obj.optLong("id", 0),
                    name = obj.getString("name"),
                    type = obj.getString("type"),
                    monthlyBudget = budget,
                    createdAt = obj.optString("createdAt", ""),
                )
            )
        }

        val txnList = mutableListOf<Transaction>()
        val txnArr = root.optJSONArray("transactions") ?: JSONArray()
        for (i in 0 until txnArr.length()) {
            val obj = txnArr.getJSONObject(i)
            val accId = obj.optNullablePositiveLong("accountId")
            val toAccId = obj.optNullablePositiveLong("toAccountId")
            val catId = obj.optNullablePositiveLong("categoryId")
            val ccId = obj.optNullablePositiveLong("creditCardId")
            val note = if (!obj.has("note") || obj.isNull("note")) null else obj.optString("note")
            val tags = if (!obj.has("tags") || obj.isNull("tags")) "" else formatTransactionTags(parseTransactionTags(obj.optString("tags", "")))
            txnList.add(
                Transaction(
                    id = obj.optLong("id", 0),
                    accountId = accId,
                    toAccountId = toAccId,
                    categoryId = catId,
                    creditCardId = ccId,
                    type = obj.getString("type"),
                    amount = obj.getDouble("amount"),
                    note = note,
                    txnDate = obj.getString("txnDate"),
                    createdAt = obj.optString("createdAt", ""),
                    tags = tags,
                )
            )
        }

        val efList = mutableListOf<EmergencyFundAllocation>()
        val efArr = root.optJSONArray("emergencyFunds") ?: JSONArray()
        for (i in 0 until efArr.length()) {
            val obj = efArr.getJSONObject(i)
            val returnRate = if (obj.isNull("returnRate")) null else obj.optDouble("returnRate")
            val notes = if (obj.isNull("notes")) null else obj.optString("notes")
            val linkedAccountId = obj.optNullablePositiveLong("linkedAccountId")
            efList.add(
                EmergencyFundAllocation(
                    id = obj.optLong("id", 0),
                    name = obj.getString("name"),
                    institution = obj.optString("institution", ""),
                    storageType = obj.optString("storageType", "other"),
                    amount = obj.optDouble("amount", 0.0),
                    returnRate = returnRate,
                    notes = notes,
                    linkedAccountId = linkedAccountId,
                    createdAt = obj.optString("createdAt", ""),
                    updatedAt = obj.optString("updatedAt", ""),
                )
            )
        }

        val fwList = mutableListOf<BudgetFramework>()
        val fwArr = root.optJSONArray("budgetFrameworks") ?: JSONArray()
        for (i in 0 until fwArr.length()) {
            val obj = fwArr.getJSONObject(i)
            fwList.add(
                BudgetFramework(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    description = obj.optString("description", ""),
                    isBuiltIn = obj.optBoolean("isBuiltIn", false),
                    createdAt = obj.optString("createdAt", ""),
                )
            )
        }

        val bucketList = mutableListOf<FrameworkBucket>()
        val bucketArr = root.optJSONArray("frameworkBuckets") ?: JSONArray()
        for (i in 0 until bucketArr.length()) {
            val obj = bucketArr.getJSONObject(i)
            bucketList.add(
                FrameworkBucket(
                    id = obj.optLong("id", 0),
                    frameworkId = obj.getString("frameworkId"),
                    bucketKey = obj.getString("bucketKey"),
                    name = obj.getString("name"),
                    subtitle = obj.optString("subtitle", ""),
                    targetPercent = obj.optDouble("targetPercent", 0.0),
                    role = obj.optString("role", "DISCRETIONARY"),
                    colorHex = obj.optString("colorHex", "#3B82F6"),
                    sortOrder = obj.optInt("sortOrder", 0),
                )
            )
        }

        val mappingList = mutableListOf<CategoryBucketMapping>()
        val mapArr = root.optJSONArray("categoryBucketMappings") ?: JSONArray()
        for (i in 0 until mapArr.length()) {
            val obj = mapArr.getJSONObject(i)
            mappingList.add(
                CategoryBucketMapping(
                    frameworkId = obj.getString("frameworkId"),
                    categoryId = obj.getLong("categoryId"),
                    bucketId = obj.getLong("bucketId"),
                )
            )
        }

        val ccList = mutableListOf<CreditCard>()
        val ccArr = root.optJSONArray("creditCards") ?: JSONArray()
        for (i in 0 until ccArr.length()) {
            val obj = ccArr.getJSONObject(i)
            val last4 = if (!obj.has("lastFourDigits") || obj.isNull("lastFourDigits")) null else obj.optString("lastFourDigits")
            val dueDate = if (!obj.has("dueDate") || obj.isNull("dueDate")) null else obj.optString("dueDate")
            val billingDay = if (!obj.has("billingCycleDay") || obj.isNull("billingCycleDay")) null else obj.optInt("billingCycleDay")
            val linkedAcc = obj.optNullablePositiveLong("linkedAccountId")
            ccList.add(
                CreditCard(
                    id = obj.optLong("id", 0),
                    cardName = obj.getString("cardName"),
                    bankName = obj.optString("bankName", ""),
                    lastFourDigits = last4,
                    creditLimit = obj.optDouble("creditLimit", 0.0),
                    currentBalance = obj.optDouble("currentBalance", 0.0),
                    totalDue = obj.optDouble("totalDue", 0.0),
                    minDue = obj.optDouble("minDue", 0.0),
                    dueDate = dueDate,
                    isPaid = obj.optBoolean("isPaid", false),
                    billingCycleDay = billingDay,
                    colorHex = obj.optString("colorHex", "#1E293B"),
                    linkedAccountId = linkedAcc,
                    createdAt = obj.optString("createdAt", ""),
                )
            )
        }

        val debtList = mutableListOf<Debt>()
        val debtArr = root.optJSONArray("debts") ?: JSONArray()
        for (i in 0 until debtArr.length()) {
            val obj = debtArr.getJSONObject(i)
            val linkedCcId = obj.optNullablePositiveLong("linkedCreditCardId")
            debtList.add(
                Debt(
                    id = obj.optLong("id", 0),
                    name = obj.getString("name"),
                    debtType = obj.optString("debtType", "other"),
                    balance = obj.optDouble("balance", 0.0),
                    interestRateApr = obj.optDouble("interestRateApr", 0.0),
                    minPayment = obj.optDouble("minPayment", 0.0),
                    linkedCreditCardId = linkedCcId,
                    colorHex = obj.optString("colorHex", "#3B82F6"),
                    createdAt = obj.optString("createdAt", ""),
                    updatedAt = obj.optString("updatedAt", ""),
                )
            )
        }

        val recList = mutableListOf<RecurringTransaction>()
        val recArr = root.optJSONArray("recurringTransactions") ?: JSONArray()
        for (i in 0 until recArr.length()) {
            val obj = recArr.getJSONObject(i)
            val accId = obj.optNullablePositiveLong("accountId")
            val toAccId = obj.optNullablePositiveLong("toAccountId")
            val ccId = obj.optNullablePositiveLong("creditCardId")
            val catId = obj.optNullablePositiveLong("categoryId")
            val totalInst = if (!obj.has("totalInstallments") || obj.isNull("totalInstallments")) null else obj.optInt("totalInstallments")
            val principalAmt = if (!obj.has("principalAmount") || obj.isNull("principalAmount")) null else obj.optDouble("principalAmount")
            val apr = if (!obj.has("interestRateApr") || obj.isNull("interestRateApr")) null else obj.optDouble("interestRateApr")
            val note = if (!obj.has("note") || obj.isNull("note")) null else obj.optString("note")
            val kind = obj.optString("scheduleKind", RecurringTransaction.SCHEDULE_KIND_STANDARD)
                .ifBlank { RecurringTransaction.SCHEDULE_KIND_STANDARD }
            recList.add(
                RecurringTransaction(
                    id = obj.optLong("id", 0),
                    accountId = accId,
                    toAccountId = toAccId,
                    creditCardId = ccId,
                    categoryId = catId,
                    type = obj.getString("type"),
                    amount = obj.getDouble("amount"),
                    frequency = obj.optString("frequency", "monthly"),
                    scheduleKind = kind,
                    totalInstallments = totalInst,
                    completedInstallments = obj.optInt("completedInstallments", 0),
                    principalAmount = principalAmt,
                    interestRateApr = apr,
                    startDate = obj.optString("startDate", ""),
                    nextDueDate = obj.optString("nextDueDate", ""),
                    note = note,
                    autoApply = obj.optBoolean("autoApply", true),
                    isActive = obj.optBoolean("isActive", true),
                    blocksCardLimit = obj.optBoolean("blocksCardLimit", false),
                    createdAt = obj.optString("createdAt", ""),
                )
            )
        }

        val goalList = mutableListOf<SavingsGoal>()
        val goalArr = root.optJSONArray("savingsGoals") ?: JSONArray()
        for (i in 0 until goalArr.length()) {
            val obj = goalArr.getJSONObject(i)
            val targetDate = if (!obj.has("targetDate") || obj.isNull("targetDate")) null else obj.optString("targetDate")
            goalList.add(
                SavingsGoal(
                    id = obj.optLong("id", 0),
                    name = obj.getString("name"),
                    targetAmount = obj.optDouble("targetAmount", 0.0),
                    currentAmount = obj.optDouble("currentAmount", 0.0),
                    targetDate = targetDate,
                    colorHex = obj.optString("colorHex", "#3B82F6"),
                    createdAt = obj.optString("createdAt", ""),
                )
            )
        }

        val prList = mutableListOf<PaymentReminder>()
        val prArr = root.optJSONArray("paymentReminders") ?: JSONArray()
        for (i in 0 until prArr.length()) {
            val obj = prArr.getJSONObject(i)
            val amt = if (!obj.has("amount") || obj.isNull("amount")) null else obj.optDouble("amount")
            val accId = obj.optNullablePositiveLong("accountId")
            val ccId = obj.optNullablePositiveLong("creditCardId")
            val catId = obj.optNullablePositiveLong("categoryId")
            val dueDom = if (!obj.has("dueDayOfMonth") || obj.isNull("dueDayOfMonth")) null else obj.optInt("dueDayOfMonth")
            prList.add(
                PaymentReminder(
                    id = obj.optLong("id"),
                    title = obj.optString("title", ""),
                    amount = amt,
                    accountId = accId,
                    creditCardId = ccId,
                    categoryId = catId,
                    frequency = obj.optString("frequency", PaymentReminder.FREQUENCY_MONTHLY),
                    dueDayOfMonth = dueDom,
                    nextDueDate = obj.optString("nextDueDate", ""),
                    remindDaysBefore = obj.optString("remindDaysBefore", "3,1,0"),
                    snoozedUntil = obj.optString("snoozedUntil", "").takeIf { it.isNotEmpty() },
                    lastNotifiedDate = obj.optString("lastNotifiedDate", "").takeIf { it.isNotEmpty() },
                    lastPaidDate = obj.optString("lastPaidDate", "").takeIf { it.isNotEmpty() },
                    isActive = obj.optBoolean("isActive", true),
                    note = obj.optString("note", "").takeIf { it.isNotEmpty() },
                    createdAt = obj.optString("createdAt", ""),
                )
            )
        }

        val frameworkSettings = root.optJSONObject("frameworkSettings")?.let { obj ->
            val parsedIncome = obj.optDouble("monthlyIncomeOverride", 0.0)
            BackupFrameworkSettings(
                activeFrameworkId = obj.optString("activeFrameworkId", "vedic").ifBlank { "vedic" },
                isFrameworkConfigured = obj.optBoolean("isFrameworkConfigured", false),
                monthlyIncomeOverride = if (parsedIncome.isNaN() || parsedIncome < 0.0) 0.0 else parsedIncome,
                safeToSpendCapByLiquidity = obj.optBoolean("safeToSpendCapByLiquidity", true),
                safeToSpendIncludeBills = obj.optBoolean("safeToSpendIncludeBills", true),
                countUnspentAsWealthBucket = obj.optBoolean("countUnspentAsWealthBucket", true),
            )
        }
        val smsTrackingEnabled = if (root.has("smsTrackingEnabled") && !root.isNull("smsTrackingEnabled")) {
            root.optBoolean("smsTrackingEnabled")
        } else null
        val autoApproveSms = if (root.has("autoApproveSms") && !root.isNull("autoApproveSms")) {
            root.optBoolean("autoApproveSms")
        } else null

        return DatabaseBackup(
            version = version,
            exportedAt = exportedAt,
            accounts = accList,
            categories = catList,
            transactions = txnList,
            emergencyFunds = efList,
            trialStartedAtMs = trialStartedAtMs,
            budgetFrameworks = fwList,
            frameworkBuckets = bucketList,
            categoryBucketMappings = mappingList,
            creditCards = ccList,
            debts = debtList,
            recurringTransactions = recList,
            savingsGoals = goalList,
            paymentReminders = prList,
            frameworkSettings = frameworkSettings,
            smsTrackingEnabled = smsTrackingEnabled,
            autoApproveSms = autoApproveSms,
        )
    }
}

object BackupRestoreSanitizer {
    val LEGACY_SEEDED_CATEGORY_BUDGETS: Map<String, Double> = mapOf(
        "food" to 6000.0,
        "transport" to 2000.0,
        "shopping" to 3000.0,
        "bills" to 4000.0,
        "entertainment" to 1500.0,
        "health" to 2000.0,
    )

    fun isLegacySeededPlaceholderBudget(name: String, type: String, monthlyBudget: Double?): Boolean {
        if (type != "expense" || monthlyBudget == null) return false
        val legacyDefault = LEGACY_SEEDED_CATEGORY_BUDGETS[name.trim().lowercase()] ?: return false
        return abs(monthlyBudget - legacyDefault) < 0.01
    }

    fun sanitize(backup: DatabaseBackup): DatabaseBackup {
        val safeCategories = if (backup.version <= 6) {
            backup.categories.map { cat ->
                if (isLegacySeededPlaceholderBudget(cat.name, cat.type, cat.monthlyBudget)) {
                    cat.copy(monthlyBudget = null)
                } else {
                    cat
                }
            }
        } else {
            backup.categories
        }

        val accountIds = backup.accounts.mapTo(HashSet()) { it.id }
        val categoryIds = safeCategories.mapTo(HashSet()) { it.id }
        val cardIds = backup.creditCards.mapTo(HashSet()) { it.id }
        val frameworkIds = backup.budgetFrameworks.mapTo(HashSet()) { it.id }

        val safeCreditCards = backup.creditCards.map { cc ->
            cc.copy(linkedAccountId = cc.linkedAccountId?.takeIf { it in accountIds })
        }
        val safeEmergencyFunds = backup.emergencyFunds.map { ef ->
            ef.copy(linkedAccountId = ef.linkedAccountId?.takeIf { it in accountIds })
        }
        val safeDebts = backup.debts.map { d ->
            d.copy(linkedCreditCardId = d.linkedCreditCardId?.takeIf { it in cardIds })
        }
        val safeBuckets = backup.frameworkBuckets.filter { it.frameworkId in frameworkIds }
        val bucketIds = safeBuckets.mapTo(HashSet()) { it.id }
        val safeMappings = backup.categoryBucketMappings.filter {
            it.frameworkId in frameworkIds && it.categoryId in categoryIds && it.bucketId in bucketIds
        }

        val safeTransactions = backup.transactions.map { txn ->
            val safeAccId = txn.accountId?.takeIf { it in accountIds }
            val safeToAccId = txn.toAccountId?.takeIf { it in accountIds }
            val safeCatId = txn.categoryId?.takeIf { it in categoryIds }
            val directCardId = txn.creditCardId?.takeIf { it in cardIds }
            val resolvedCardId = directCardId ?: recoverOrphanedCardId(
                txn = txn,
                safeAccId = safeAccId,
                creditCards = safeCreditCards,
            )
            txn.copy(
                accountId = safeAccId,
                toAccountId = safeToAccId,
                categoryId = safeCatId,
                creditCardId = resolvedCardId,
            )
        }

        val safeRecurring = backup.recurringTransactions.map { rec ->
            val safeAccId = rec.accountId?.takeIf { it in accountIds }
            val safeToAccId = rec.toAccountId?.takeIf { it in accountIds }
            val safeCardId = rec.creditCardId?.takeIf { it in cardIds }
            val safeCatId = rec.categoryId?.takeIf { it in categoryIds }
            val lostSource = (rec.creditCardId != null && safeCardId == null) ||
                (rec.accountId != null && safeAccId == null)
            rec.copy(
                accountId = safeAccId,
                toAccountId = safeToAccId,
                creditCardId = safeCardId,
                categoryId = safeCatId,
                isActive = if (lostSource) false else rec.isActive,
            )
        }

        val safeReminders = backup.paymentReminders.map { rem ->
            rem.copy(
                accountId = rem.accountId?.takeIf { it in accountIds },
                creditCardId = rem.creditCardId?.takeIf { it in cardIds },
                categoryId = rem.categoryId?.takeIf { it in categoryIds },
            )
        }

        return backup.copy(
            categories = safeCategories,
            transactions = safeTransactions,
            emergencyFunds = safeEmergencyFunds,
            frameworkBuckets = safeBuckets,
            categoryBucketMappings = safeMappings,
            creditCards = safeCreditCards,
            debts = safeDebts,
            recurringTransactions = safeRecurring,
            paymentReminders = safeReminders,
        )
    }

    private fun recoverOrphanedCardId(
        txn: Transaction,
        safeAccId: Long?,
        creditCards: List<CreditCard>,
    ): Long? {
        if (creditCards.isEmpty()) return null
        val isTaggedCard = hasTransactionTag(txn.tags, Transaction.TAG_CREDIT_CARD)
        val isCardPayment = txn.type == Transaction.TYPE_CARD_PAYMENT
        val note = txn.note.orEmpty()
        if (note.isNotBlank() && (isTaggedCard || isCardPayment || safeAccId == null)) {
            val matchedByDigits = creditCards.filter { cc ->
                val digits = cc.lastFourDigits?.trim().orEmpty()
                digits.length == 4 && Regex("\\b${Regex.escape(digits)}\\b").containsMatchIn(note)
            }
            if (matchedByDigits.size == 1) return matchedByDigits.single().id

            val lowerNote = note.lowercase()
            val matchedByName = creditCards.filter { cc ->
                val cardName = cc.cardName.trim().lowercase()
                val bankName = cc.bankName.trim().lowercase()
                (cardName.length >= 3 && lowerNote.contains(cardName)) ||
                    (bankName.length >= 3 && lowerNote.contains(bankName))
            }
            if (matchedByName.size == 1) return matchedByName.single().id
        }
        if ((isTaggedCard || isCardPayment) && creditCards.size == 1) {
            return creditCards.single().id
        }
        return null
    }
}
