package com.moneymanagement.app.data

import androidx.room.withTransaction
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class ProUsageSummary(
    val detectedSmsCount: Int = 0,
    val accountsCount: Int = 0,
    val goalsCount: Int = 0,
    val activeRecurringCount: Int = 0,
    val creditCardsCount: Int = 0,
    val transactionCount: Int = 0,
    val activeReminderCount: Int = 0,
    val debtsCount: Int = 0,
    val emergencyLocationsCount: Int = 0,
)

fun nowIso(): String = LocalDateTime.now().withNano(0).toString()

class MoneyRepository(private val db: AppDatabase) {
    private val accountDao = db.accountDao()
    private val categoryDao = db.categoryDao()
    private val transactionDao = db.transactionDao()
    private val recurringDao = db.recurringTransactionDao()
    private val savingsGoalDao = db.savingsGoalDao()
    private val smsInboxDao = db.smsInboxDao()
    private val creditCardDao = db.creditCardDao()
    private val emergencyFundDao = db.emergencyFundDao()
    private val debtDao = db.debtDao()
    private val budgetFrameworkDao = db.budgetFrameworkDao()
    private val frameworkBucketDao = db.frameworkBucketDao()
    private val categoryBucketMappingDao = db.categoryBucketMappingDao()
    private val paymentReminderDao = db.paymentReminderDao()
    private val frameworkInitMutex = Mutex()

    val accounts: Flow<List<Account>> = accountDao.observeAll()
    val categories: Flow<List<Category>> = categoryDao.observeAll()
    val transactions: Flow<List<TransactionRow>> = transactionDao.observeAll()
    val recurringTransactions: Flow<List<RecurringTransaction>> = recurringDao.observeAll()
    val savingsGoals: Flow<List<SavingsGoal>> = savingsGoalDao.observeAll()
    val pendingSms: Flow<List<SmsInbox>> = smsInboxDao.observePending()
    val pendingSmsCount: Flow<Int> = smsInboxDao.countPending()
    val detectedSmsCount: Flow<Int> = smsInboxDao.countDetectedNonDismissed()
    val creditCards: Flow<List<CreditCard>> = creditCardDao.observeAll()
    val upcomingCreditCardBills: Flow<List<CreditCard>> = creditCardDao.observeUpcomingBills()
    val emergencyFunds: Flow<List<EmergencyFundAllocation>> = emergencyFundDao.observeAll()
    val totalEmergencyFundSaved: Flow<Double?> = emergencyFundDao.observeTotalSaved()
    val debts: Flow<List<Debt>> = debtDao.observeAll()
    val budgetFrameworks: Flow<List<BudgetFramework>> = budgetFrameworkDao.observeAll()
    val frameworkBuckets: Flow<List<FrameworkBucket>> = frameworkBucketDao.observeAll()
    val categoryBucketMappings: Flow<List<CategoryBucketMapping>> = categoryBucketMappingDao.observeAll()
    val paymentReminders: Flow<List<PaymentReminder>> = paymentReminderDao.observeAll()


    suspend fun seedDefaultsIfNeeded() {
        if (accountDao.count() == 0) {
            addAccount("Bank Account", "bank", 0.0)
            addAccount("Cash", "cash", 0.0)
        }
        if (categoryDao.count() == 0) {
            addCategory("Salary", "income", null)
            addCategory("Other Income", "income", null)
            val defaults = listOf(
                "Food",
                "Transport",
                "Shopping",
                "Bills",
                "Entertainment",
                "Health",
                "Debt",
                "Other",
            )
            for (name in defaults) {
                addCategory(name, "expense", null)
            }
        }
        ensureFrameworksSeededAndMapped()
    }

    // --- Accounts ---
    suspend fun addAccount(name: String, type: String, initialBalance: Double): Long =
        accountDao.insert(Account(name = name, type = type, initialBalance = initialBalance, createdAt = nowIso()))

    suspend fun updateAccount(id: Long, name: String, type: String, initialBalance: Double) =
        accountDao.update(id, name, type, initialBalance)

    suspend fun deleteAccount(id: Long) = accountDao.delete(id)

    // --- Categories ---
    suspend fun addCategory(name: String, type: String, monthlyBudget: Double?): Long {
        val createdAt = nowIso()
        val id = categoryDao.insert(Category(name = name, type = type, monthlyBudget = monthlyBudget, createdAt = createdAt))
        if (type.equals("expense", ignoreCase = true)) {
            autoMapCategoryAcrossFrameworks(Category(id = id, name = name, type = type, monthlyBudget = monthlyBudget, createdAt = createdAt))
        }
        return id
    }

    suspend fun updateCategory(id: Long, name: String, type: String, monthlyBudget: Double?) {
        categoryDao.update(id, name, type, monthlyBudget)
        if (type.equals("expense", ignoreCase = true)) {
            autoMapCategoryAcrossFrameworks(Category(id = id, name = name, type = type, monthlyBudget = monthlyBudget, createdAt = nowIso()))
        } else {
            val frameworks = budgetFrameworkDao.getAll()
            for (fw in frameworks) {
                categoryBucketMappingDao.deleteForCategory(fw.id, id)
            }
        }
    }

    suspend fun deleteCategory(id: Long) = categoryDao.delete(id)

    // --- Transactions ---
    suspend fun addTransaction(
        accountId: Long?,
        type: String,
        amount: Double,
        txnDate: String,
        categoryId: Long?,
        toAccountId: Long?,
        creditCardId: Long? = null,
        note: String,
        tags: String = "",
    ): Long = db.withTransaction {
        val normalizedTags = formatTransactionTags(parseTransactionTags(tags))
        val id = transactionDao.insert(
            Transaction(
                accountId = accountId,
                toAccountId = toAccountId,
                categoryId = categoryId,
                creditCardId = creditCardId,
                type = type,
                amount = amount,
                note = note,
                txnDate = txnDate,
                createdAt = nowIso(),
                tags = normalizedTags,
            )
        )
        val deltas = Calculations.creditCardBalanceDeltas(
            oldTxn = null,
            newType = type,
            newAmount = amount,
            newCreditCardId = creditCardId,
        )
        for ((cardId, delta) in deltas) {
            creditCardDao.addToBalance(cardId, delta)
        }
        id
    }

    suspend fun updateTransaction(
        id: Long,
        accountId: Long?,
        type: String,
        amount: Double,
        txnDate: String,
        categoryId: Long?,
        toAccountId: Long?,
        creditCardId: Long? = null,
        note: String,
        tags: String = "",
    ) = db.withTransaction {
        val oldTxn = transactionDao.getById(id)
        transactionDao.update(
            id = id,
            accountId = accountId,
            toAccountId = toAccountId,
            categoryId = categoryId,
            creditCardId = creditCardId,
            type = type,
            amount = amount,
            note = note,
            txnDate = txnDate,
            tags = formatTransactionTags(parseTransactionTags(tags)),
        )
        val deltas = Calculations.creditCardBalanceDeltas(
            oldTxn = oldTxn,
            newType = type,
            newAmount = amount,
            newCreditCardId = creditCardId,
        )
        for ((cardId, delta) in deltas) {
            creditCardDao.addToBalance(cardId, delta)
        }
        Unit
    }

    suspend fun deleteTransaction(id: Long) = db.withTransaction {
        val oldTxn = transactionDao.getById(id)
        transactionDao.delete(id)
        val deltas = Calculations.creditCardBalanceDeltas(
            oldTxn = oldTxn,
            newType = "expense",
            newAmount = 0.0,
            newCreditCardId = null,
        )
        for ((cardId, delta) in deltas) {
            creditCardDao.addToBalance(cardId, delta)
        }
    }

    // --- Backup & Restore ---
    suspend fun getAllAccounts(): List<Account> = accountDao.getAll()
    suspend fun getAllCategories(): List<Category> = categoryDao.getAll()
    suspend fun getAllTransactions(): List<Transaction> = transactionDao.getAll()

    suspend fun getEarliestTransactionOrAccountCreatedAt(): String? =
        transactionDao.getEarliestCreatedAt()

    suspend fun getLatestTransactionCreatedAt(): String? =
        transactionDao.getLatestCreatedAt()

    suspend fun exportBackupJson(): String {
        return com.moneymanagement.app.data.backup.JsonBackupHelper.exportToJson(
            accounts = accountDao.getAll(),
            categories = categoryDao.getAll(),
            transactions = transactionDao.getAll(),
            emergencyFunds = emergencyFundDao.getAll(),
            trialStartedAtMs = com.moneymanagement.app.billing.EntitlementManager.trialStartedAtMs,
            budgetFrameworks = budgetFrameworkDao.getAll(),
            frameworkBuckets = frameworkBucketDao.getAll(),
            categoryBucketMappings = categoryBucketMappingDao.getAll(),
            creditCards = creditCardDao.getAll(),
            debts = debtDao.getAll(),
            recurringTransactions = recurringDao.getAll(),
            savingsGoals = savingsGoalDao.getAll(),
            paymentReminders = paymentReminderDao.getAll(),
            frameworkSettings = com.moneymanagement.app.settings.AppSettings.exportFrameworkBackupSettings(),
            smsTrackingEnabled = com.moneymanagement.app.settings.AppSettings.smsTrackingEnabled.value,
            autoApproveSms = com.moneymanagement.app.settings.AppSettings.autoApproveSms.value,
        )
    }

    suspend fun restoreBackupJson(jsonString: String, hasSmsPermission: Boolean = false) {
        val rawBackup = com.moneymanagement.app.data.backup.JsonBackupHelper.parseFromJson(jsonString)
        val backup = com.moneymanagement.app.data.backup.BackupRestoreSanitizer.sanitize(rawBackup)
        val restoredCardIds = backup.creditCards.mapTo(HashSet()) { it.id }
        db.withTransaction {
            // Clear all user & framework tables in FK-safe dependency order
            categoryBucketMappingDao.deleteAll()
            frameworkBucketDao.deleteAll()
            budgetFrameworkDao.deleteAll()
            paymentReminderDao.deleteAll()
            transactionDao.deleteAll()
            recurringDao.deleteAll()
            savingsGoalDao.deleteAll()
            emergencyFundDao.deleteAll()
            debtDao.deleteAll()
            creditCardDao.deleteAll()
            smsInboxDao.deleteAll()
            accountDao.deleteAll()
            categoryDao.deleteAll()

            // Re-insert parent entities before foreign-key dependents
            if (backup.accounts.isNotEmpty()) accountDao.insertAll(backup.accounts)
            if (backup.categories.isNotEmpty()) categoryDao.insertAll(backup.categories)
            if (backup.creditCards.isNotEmpty()) creditCardDao.insertAll(backup.creditCards)
            if (backup.transactions.isNotEmpty()) transactionDao.insertAll(backup.transactions)
            if (backup.recurringTransactions.isNotEmpty()) recurringDao.insertAll(backup.recurringTransactions)
            if (backup.savingsGoals.isNotEmpty()) savingsGoalDao.insertAll(backup.savingsGoals)
            if (backup.emergencyFunds.isNotEmpty()) emergencyFundDao.insertAll(backup.emergencyFunds)
            if (backup.debts.isNotEmpty()) debtDao.insertAll(backup.debts)
            if (backup.budgetFrameworks.isNotEmpty()) budgetFrameworkDao.insertAllReplace(backup.budgetFrameworks)
            if (backup.frameworkBuckets.isNotEmpty()) frameworkBucketDao.insertAll(backup.frameworkBuckets)
            if (backup.categoryBucketMappings.isNotEmpty()) categoryBucketMappingDao.upsertAll(backup.categoryBucketMappings)
            if (backup.paymentReminders.isNotEmpty()) paymentReminderDao.insertAll(backup.paymentReminders)
        }
        ensureFrameworksSeededAndMapped()

        val validFrameworkIds = budgetFrameworkDao.getAll().mapTo(HashSet()) { it.id }
        backup.frameworkSettings?.let { settings ->
            com.moneymanagement.app.settings.AppSettings.applyRestoredFrameworkSettings(settings, validFrameworkIds)
        }
        backup.autoApproveSms?.let { enabled ->
            com.moneymanagement.app.settings.AppSettings.setAutoApproveSms(enabled)
        }
        backup.smsTrackingEnabled?.let { enabled ->
            com.moneymanagement.app.settings.AppSettings.setSmsTrackingEnabled(enabled && hasSmsPermission)
        }
        com.moneymanagement.app.settings.AppSettings.reconcileLastUsedCreditCard(restoredCardIds)
        com.moneymanagement.app.settings.FormDraftStore.clearAllDrafts()

        val candidateTimestamps = buildList {
            backup.transactions.forEach { t ->
                com.moneymanagement.app.billing.EntitlementManager.parseIsoOrDateMillis(t.createdAt)?.let(::add)
                com.moneymanagement.app.billing.EntitlementManager.parseIsoOrDateMillis(t.txnDate)?.let(::add)
            }
            backup.accounts.forEach { a ->
                com.moneymanagement.app.billing.EntitlementManager.parseIsoOrDateMillis(a.createdAt)?.let(::add)
            }
            backup.creditCards.forEach { cc ->
                com.moneymanagement.app.billing.EntitlementManager.parseIsoOrDateMillis(cc.createdAt)?.let(::add)
            }
            backup.savingsGoals.forEach { g ->
                com.moneymanagement.app.billing.EntitlementManager.parseIsoOrDateMillis(g.createdAt)?.let(::add)
            }
        }
        val earliestMs = candidateTimestamps.minOrNull()
        com.moneymanagement.app.billing.EntitlementManager.onBackupRestored(
            earliestRecordMs = earliestMs,
            backupTrialStartMs = backup.trialStartedAtMs,
        )
    }

    suspend fun importTransactionsCsv(csvContent: String): Int {
        val rows = com.moneymanagement.app.data.backup.CsvHelper.parseCsv(csvContent)
        return importParsedTransactions(rows)
    }

    suspend fun importParsedTransactions(rows: List<com.moneymanagement.app.data.backup.CsvHelper.ParsedCsvRow>): Int {
        if (rows.isEmpty()) return 0

        val currentAccounts = accountDao.getAll().toMutableList()
        val currentCategories = categoryDao.getAll().toMutableList()
        val currentCards = creditCardDao.getAll().toMutableList()

        var count = 0
        for (row in rows) {
            var matchedCard: CreditCard? = null
            if (row.creditCardName.isNotBlank() && row.type == "expense") {
                matchedCard = currentCards.find { it.cardName.equals(row.creditCardName, ignoreCase = true) }
                if (matchedCard == null) {
                    val newCardId = addCreditCard(
                        cardName = row.creditCardName,
                        bankName = row.creditCardName.substringBefore(' ').ifBlank { "Bank" },
                        lastFourDigits = null,
                        creditLimit = 0.0,
                    )
                    matchedCard = CreditCard(
                        id = newCardId,
                        cardName = row.creditCardName,
                        bankName = row.creditCardName.substringBefore(' ').ifBlank { "Bank" },
                        createdAt = nowIso(),
                    )
                    currentCards.add(matchedCard)
                }
            }

            // Find or create account when not matched to a credit card
            var acc: Account? = null
            if (matchedCard == null) {
                val targetName = if (row.accountName.isBlank()) "Default" else row.accountName
                acc = currentAccounts.find { it.name.equals(targetName, ignoreCase = true) }
                if (acc == null) {
                    val newId = addAccount(targetName, "bank", 0.0)
                    acc = Account(id = newId, name = targetName, type = "bank", initialBalance = 0.0, createdAt = nowIso())
                    currentAccounts.add(acc)
                }
            }

            // Find or create toAccount (for transfer)
            var toAcc: Account? = null
            if (row.type == "transfer" && row.toAccountName.isNotBlank()) {
                toAcc = currentAccounts.find { it.name.equals(row.toAccountName, ignoreCase = true) }
                if (toAcc == null) {
                    val newId = addAccount(row.toAccountName, "bank", 0.0)
                    toAcc = Account(id = newId, name = row.toAccountName, type = "bank", initialBalance = 0.0, createdAt = nowIso())
                    currentAccounts.add(toAcc)
                }
            }

            // Find or create category
            var cat: Category? = null
            if (row.categoryName.isNotBlank()) {
                cat = currentCategories.find { it.name.equals(row.categoryName, ignoreCase = true) && it.type.equals(row.type, ignoreCase = true) }
                if (cat == null) {
                    val newId = addCategory(row.categoryName, row.type, null)
                    cat = Category(id = newId, name = row.categoryName, type = row.type, monthlyBudget = null, createdAt = nowIso())
                    currentCategories.add(cat)
                }
            }

            addTransaction(
                accountId = if (matchedCard != null) null else acc?.id,
                type = row.type,
                amount = row.amount,
                txnDate = row.txnDate,
                categoryId = cat?.id,
                toAccountId = toAcc?.id,
                creditCardId = matchedCard?.id,
                note = row.note,
                tags = row.tags,
            )
            count++
        }
        return count
    }


    // --- Recurring Transactions & Card EMIs ---
    suspend fun getAllRecurringTransactions(): List<RecurringTransaction> =
        recurringDao.getAll()

    suspend fun addRecurringTransaction(
        accountId: Long?,
        toAccountId: Long?,
        creditCardId: Long? = null,
        categoryId: Long?,
        type: String,
        amount: Double,
        frequency: String,
        scheduleKind: String = RecurringTransaction.SCHEDULE_KIND_STANDARD,
        totalInstallments: Int? = null,
        completedInstallments: Int = 0,
        principalAmount: Double? = null,
        interestRateApr: Double? = null,
        startDate: String,
        nextDueDate: String,
        note: String?,
        autoApply: Boolean = true,
        isActive: Boolean = true,
        blocksCardLimit: Boolean = false,
    ): Long = recurringDao.insert(
        RecurringTransaction(
            accountId = if (creditCardId != null) null else accountId,
            toAccountId = toAccountId,
            creditCardId = creditCardId,
            categoryId = categoryId,
            type = if (creditCardId != null) "expense" else type,
            amount = amount,
            frequency = frequency,
            scheduleKind = scheduleKind,
            totalInstallments = totalInstallments,
            completedInstallments = completedInstallments,
            principalAmount = principalAmount,
            interestRateApr = interestRateApr,
            startDate = startDate,
            nextDueDate = nextDueDate,
            note = note,
            autoApply = autoApply,
            isActive = isActive,
            blocksCardLimit = blocksCardLimit && scheduleKind.equals(RecurringTransaction.SCHEDULE_KIND_EMI, ignoreCase = true) && creditCardId != null,
            createdAt = nowIso(),
        )
    )

    suspend fun updateRecurringTransaction(
        id: Long,
        accountId: Long?,
        toAccountId: Long?,
        creditCardId: Long? = null,
        categoryId: Long?,
        type: String,
        amount: Double,
        frequency: String,
        scheduleKind: String = RecurringTransaction.SCHEDULE_KIND_STANDARD,
        totalInstallments: Int? = null,
        completedInstallments: Int = 0,
        principalAmount: Double? = null,
        interestRateApr: Double? = null,
        startDate: String,
        nextDueDate: String,
        note: String?,
        autoApply: Boolean,
        isActive: Boolean,
        blocksCardLimit: Boolean = false,
    ) = recurringDao.update(
        id = id,
        accountId = if (creditCardId != null) null else accountId,
        toAccountId = toAccountId,
        creditCardId = creditCardId,
        categoryId = categoryId,
        type = if (creditCardId != null) "expense" else type,
        amount = amount,
        frequency = frequency,
        scheduleKind = scheduleKind,
        totalInstallments = totalInstallments,
        completedInstallments = completedInstallments,
        principalAmount = principalAmount,
        interestRateApr = interestRateApr,
        startDate = startDate,
        nextDueDate = nextDueDate,
        note = note,
        autoApply = autoApply,
        isActive = isActive,
        blocksCardLimit = blocksCardLimit && scheduleKind.equals(RecurringTransaction.SCHEDULE_KIND_EMI, ignoreCase = true) && creditCardId != null,
    )

    suspend fun convertCardTransactionToEmi(
        transactionId: Long,
        creditCardId: Long,
        categoryId: Long?,
        monthlyAmount: Double,
        totalInstallments: Int,
        principalAmount: Double?,
        interestRateApr: Double?,
        firstDueDate: String,
        note: String?,
        autoApply: Boolean = true,
        blocksCardLimit: Boolean = true,
    ): Long = db.withTransaction {
        val oldTxn = transactionDao.getById(transactionId)
        if (oldTxn != null) {
            transactionDao.delete(transactionId)
            val deltas = Calculations.creditCardBalanceDeltas(
                oldTxn = oldTxn,
                newType = "expense",
                newAmount = 0.0,
                newCreditCardId = null,
            )
            for ((cardId, delta) in deltas) {
                creditCardDao.addToBalance(cardId, delta)
            }
        }
        recurringDao.insert(
            RecurringTransaction(
                accountId = null,
                toAccountId = null,
                creditCardId = creditCardId,
                categoryId = categoryId ?: oldTxn?.categoryId,
                type = Transaction.TYPE_EXPENSE,
                amount = monthlyAmount,
                frequency = "monthly",
                scheduleKind = RecurringTransaction.SCHEDULE_KIND_EMI,
                totalInstallments = totalInstallments,
                completedInstallments = 0,
                principalAmount = principalAmount ?: oldTxn?.amount,
                interestRateApr = interestRateApr,
                startDate = oldTxn?.txnDate?.take(10) ?: LocalDate.now().toString(),
                nextDueDate = firstDueDate,
                note = note?.trim()?.ifBlank { null } ?: oldTxn?.note?.takeIf { it.isNotBlank() },
                autoApply = autoApply,
                isActive = true,
                blocksCardLimit = blocksCardLimit,
                createdAt = nowIso(),
            )
        )
    }

    suspend fun toggleRecurringActive(id: Long, isActive: Boolean) =
        recurringDao.updateActive(id, isActive)

    suspend fun deleteRecurringTransaction(id: Long) =
        recurringDao.delete(id)

    suspend fun recordRecurringInstallmentNow(id: Long): Boolean = db.withTransaction {
        val item = recurringDao.getById(id) ?: return@withTransaction false
        if (item.accountId == null && item.creditCardId == null) return@withTransaction false
        if (item.isEmi && item.totalInstallments != null && item.completedInstallments >= item.totalInstallments) {
            recurringDao.updateActive(item.id, false)
            return@withTransaction false
        }
        val today = java.time.LocalDate.now().toString()
        val postingDate = if (item.nextDueDate <= today) item.nextDueDate else today
        applyRecurringOccurrence(item, postingDate = postingDate, logTransaction = true)
    }

    suspend fun processDueRecurringTransactions(): Int {
        if (!com.moneymanagement.app.billing.EntitlementManager.hasProAccess) return 0
        val today = java.time.LocalDate.now().toString()
        val dueList = recurringDao.getDueTransactions(today)
        var appliedCount = 0

        for (initialItem in dueList) {
            db.withTransaction {
                var current = recurringDao.getById(initialItem.id) ?: initialItem
                var guard = 0
                while (current.isActive && current.nextDueDate <= today && guard < 12) {
                    guard++
                    if (current.accountId == null && current.creditCardId == null) {
                        recurringDao.updateActive(current.id, false)
                        break
                    }
                    if (current.isEmi && current.totalInstallments != null && current.completedInstallments >= current.totalInstallments) {
                        recurringDao.updateActive(current.id, false)
                        break
                    }
                    val posted = applyRecurringOccurrence(
                        item = current,
                        postingDate = current.nextDueDate,
                        logTransaction = current.autoApply,
                    )
                    if (posted) appliedCount++
                    val nextDate = computeNextDueDate(current.nextDueDate, current.frequency)
                    val nextCompleted = if (current.isEmi) current.completedInstallments + 1 else current.completedInstallments
                    val stillActive = if (current.isEmi && current.totalInstallments != null) {
                        nextCompleted < current.totalInstallments
                    } else {
                        current.isActive
                    }
                    if (nextDate <= current.nextDueDate) break
                    current = current.copy(
                        nextDueDate = nextDate,
                        completedInstallments = nextCompleted,
                        isActive = stillActive,
                    )
                }
            }
        }
        return appliedCount
    }

    private suspend fun applyRecurringOccurrence(
        item: RecurringTransaction,
        postingDate: String,
        logTransaction: Boolean,
    ): Boolean {
        val totalInst = item.totalInstallments
        val nextIndex = item.completedInstallments + 1
        var posted = false
        if (logTransaction) {
            val baseLabel = item.note?.takeIf { it.isNotBlank() }
                ?: if (item.isEmi) "EMI" else "Auto recurring payment (${item.frequency})"
            val noteText = if (item.isEmi && totalInst != null && totalInst > 0) {
                "$baseLabel ($nextIndex/$totalInst)"
            } else {
                baseLabel
            }
            val tags = if (item.isEmi) "EMI" else ""
            val resolvedType = if (item.creditCardId != null) "expense" else item.type
            val resolvedAccountId = if (item.creditCardId != null) null else item.accountId
            addTransaction(
                accountId = resolvedAccountId,
                type = resolvedType,
                amount = item.amount,
                txnDate = postingDate,
                categoryId = item.categoryId,
                toAccountId = item.toAccountId,
                creditCardId = item.creditCardId,
                note = noteText,
                tags = tags,
            )
            posted = true
        }
        val nextDate = computeNextDueDate(item.nextDueDate, item.frequency)
        val updatedCompleted = if (item.isEmi) {
            val nextCount = item.completedInstallments + 1
            if (totalInst != null) nextCount.coerceAtMost(totalInst) else nextCount
        } else {
            item.completedInstallments
        }
        val stillActive = if (item.isEmi && totalInst != null) {
            updatedCompleted < totalInst
        } else {
            item.isActive
        }
        recurringDao.updateProgress(
            id = item.id,
            nextDueDate = nextDate,
            completedInstallments = updatedCompleted,
            isActive = stillActive,
        )
        return posted
    }

    // --- Savings Goals ---
    suspend fun addSavingsGoal(
        name: String,
        targetAmount: Double,
        currentAmount: Double = 0.0,
        targetDate: String? = null,
        colorHex: String = "#3B82F6",
    ): Long = savingsGoalDao.insert(
        SavingsGoal(
            name = name,
            targetAmount = targetAmount,
            currentAmount = currentAmount,
            targetDate = targetDate,
            colorHex = colorHex,
            createdAt = nowIso(),
        )
    )

    suspend fun updateSavingsGoal(
        id: Long,
        name: String,
        targetAmount: Double,
        currentAmount: Double,
        targetDate: String?,
        colorHex: String,
    ) = savingsGoalDao.update(id, name, targetAmount, currentAmount, targetDate, colorHex)

    suspend fun depositToSavingsGoal(id: Long, amount: Double) =
        savingsGoalDao.addAmount(id, amount)

    suspend fun deleteSavingsGoal(id: Long) =
        savingsGoalDao.delete(id)

    // --- SMS Inbox ---
    suspend fun addSmsInbox(sms: SmsInbox): Long =
        smsInboxDao.insert(sms)

    suspend fun addAllSmsInbox(list: List<SmsInbox>) =
        smsInboxDao.insertAll(list)

    suspend fun isSmsDuplicate(hash: String): Boolean =
        smsInboxDao.findByHash(hash) != null

    suspend fun isSmsDuplicate(
        sender: String,
        body: String,
        timestampMillis: Long,
        primaryHash: String,
    ): Boolean {
        val candidates = (listOf(primaryHash) +
            com.moneymanagement.app.sms.SmsParser.candidateSmsHashes(sender, body, timestampMillis)).distinct()
        return smsInboxDao.findFirstByHashes(candidates) != null
    }

    suspend fun approveSms(
        smsId: Long,
        accountId: Long?,
        categoryId: Long?,
        toAccountId: Long?,
        type: String,
        amount: Double,
        txnDate: String,
        note: String,
        creditCardId: Long? = null,
        tags: String = "",
    ): Long {
        val txnId = addTransaction(
            accountId = accountId,
            type = type,
            amount = amount,
            txnDate = txnDate,
            categoryId = categoryId,
            toAccountId = toAccountId,
            creditCardId = creditCardId,
            note = note,
            tags = tags,
        )
        smsInboxDao.updateStatus(smsId, "APPROVED")
        return txnId
    }

    suspend fun dismissSms(smsId: Long) {
        smsInboxDao.updateStatus(smsId, "DISMISSED")
    }

    suspend fun deleteSmsDraft(smsId: Long) {
        smsInboxDao.delete(smsId)
    }

    suspend fun clearResolvedSms() {
        smsInboxDao.deleteResolved()
    }

    // --- Credit Cards ---
    suspend fun getAllCreditCards(): List<CreditCard> = creditCardDao.getAll()

    suspend fun getProUsageSummary(): ProUsageSummary = ProUsageSummary(
        detectedSmsCount = smsInboxDao.countDetectedNonDismissedOnce(),
        accountsCount = accountDao.count(),
        goalsCount = savingsGoalDao.count(),
        activeRecurringCount = recurringDao.countActive(),
        creditCardsCount = creditCardDao.count(),
        transactionCount = transactionDao.count(),
        activeReminderCount = paymentReminderDao.countActive(),
        debtsCount = debtDao.count(),
        emergencyLocationsCount = emergencyFundDao.count(),
    )

    suspend fun getPendingCreditCardBills(): List<CreditCard> = creditCardDao.getPendingBills()

    suspend fun addCreditCard(
        cardName: String,
        bankName: String,
        lastFourDigits: String?,
        creditLimit: Double,
        currentBalance: Double = 0.0,
        totalDue: Double = 0.0,
        minDue: Double = 0.0,
        dueDate: String? = null,
        billingCycleDay: Int? = null,
        colorHex: String = "#1E293B",
        linkedAccountId: Long? = null,
    ): Long = creditCardDao.insert(
        CreditCard(
            cardName = cardName,
            bankName = bankName,
            lastFourDigits = lastFourDigits,
            creditLimit = creditLimit,
            currentBalance = currentBalance,
            totalDue = totalDue,
            minDue = minDue,
            dueDate = dueDate,
            isPaid = false,
            billingCycleDay = billingCycleDay,
            colorHex = colorHex,
            linkedAccountId = linkedAccountId,
            createdAt = nowIso(),
        )
    )

    suspend fun updateCreditCard(
        id: Long,
        cardName: String,
        bankName: String,
        lastFourDigits: String?,
        creditLimit: Double,
        currentBalance: Double,
        totalDue: Double,
        minDue: Double,
        dueDate: String?,
        isPaid: Boolean,
        billingCycleDay: Int?,
        colorHex: String,
        linkedAccountId: Long?,
    ) = creditCardDao.update(
        id, cardName, bankName, lastFourDigits, creditLimit, currentBalance, totalDue, minDue, dueDate, isPaid, billingCycleDay, colorHex, linkedAccountId
    )

    suspend fun updateCreditCardBillStatement(
        id: Long,
        totalDue: Double,
        minDue: Double,
        dueDate: String?,
    ) = creditCardDao.updateBillStatement(id, totalDue, minDue, dueDate)

    suspend fun updateCreditCardLastFour(id: Long, lastFourDigits: String?) =
        creditCardDao.updateLastFourDigits(id, lastFourDigits?.filter { it.isDigit() }?.takeLast(4)?.ifBlank { null })

    suspend fun markCreditCardBillPaid(
        cardId: Long,
        isPaid: Boolean,
        payFromAccountId: Long? = null,
        amount: Double? = null,
        settledEmiIds: List<Long> = emptyList(),
    ): Unit = db.withTransaction {
        val card = creditCardDao.getById(cardId)
        if (isPaid && payFromAccountId != null && amount != null && amount > 0 && card != null) {
            val outcome = Calculations.applyCreditCardBillPayment(card, amount)
            creditCardDao.updatePaymentProgress(
                id = cardId,
                currentBalance = outcome.newCurrentBalance,
                totalDue = outcome.newTotalDue,
                isPaid = outcome.newIsPaid,
            )
            val billCat = categoryDao.getAll().find { it.name.contains("Bill", ignoreCase = true) }
            addTransaction(
                accountId = payFromAccountId,
                type = Transaction.TYPE_CARD_PAYMENT,
                amount = amount,
                txnDate = java.time.LocalDate.now().toString(),
                categoryId = billCat?.id,
                toAccountId = null,
                creditCardId = cardId,
                note = "Bill Payment: ${card.cardName}",
                tags = "Card Payment",
            )
        } else if (isPaid && card != null) {
            val settleAmt = amount?.takeIf { it > 0.0 } ?: card.totalDue
            if (settleAmt > 0.0) {
                val outcome = Calculations.applyCreditCardBillPayment(card, settleAmt)
                creditCardDao.updatePaymentProgress(
                    id = cardId,
                    currentBalance = outcome.newCurrentBalance,
                    totalDue = outcome.newTotalDue,
                    isPaid = outcome.newIsPaid,
                )
            } else {
                creditCardDao.updatePaidStatus(cardId, true)
            }
        } else {
            creditCardDao.updatePaidStatus(cardId, isPaid)
        }

        if (isPaid && settledEmiIds.isNotEmpty()) {
            for (emiId in settledEmiIds.distinct()) {
                val emi = recurringDao.getById(emiId) ?: continue
                if (!emi.isActive || !emi.isEmi || emi.creditCardId != cardId) continue
                val nextCompleted = emi.completedInstallments + 1
                val stillActive = emi.totalInstallments?.let { nextCompleted < it } ?: emi.isActive
                val nextDate = computeNextDueDate(emi.nextDueDate, emi.frequency)
                recurringDao.updateProgress(
                    id = emi.id,
                    nextDueDate = nextDate,
                    completedInstallments = nextCompleted,
                    isActive = stillActive,
                )
            }
        }
        Unit
    }

    suspend fun deleteCreditCard(id: Long) = creditCardDao.delete(id)

    suspend fun findCreditCardByLastFour(last4: String): CreditCard? =
        creditCardDao.findByLastFour(last4)

    // --- Emergency Fund Allocations ---
    suspend fun addEmergencyFundAllocation(
        name: String,
        institution: String,
        storageType: String,
        amount: Double,
        returnRate: Double? = null,
        notes: String? = null,
        linkedAccountId: Long? = null,
    ): Long = emergencyFundDao.insert(
        EmergencyFundAllocation(
            name = name.trim(),
            institution = institution.trim(),
            storageType = storageType,
            amount = amount,
            returnRate = returnRate,
            notes = notes?.trim()?.ifBlank { null },
            linkedAccountId = linkedAccountId,
            createdAt = nowIso(),
            updatedAt = nowIso(),
        )
    )

    suspend fun updateEmergencyFundAllocation(
        id: Long,
        name: String,
        institution: String,
        storageType: String,
        amount: Double,
        returnRate: Double?,
        notes: String?,
        linkedAccountId: Long?,
    ) = emergencyFundDao.update(
        id = id,
        name = name.trim(),
        institution = institution.trim(),
        storageType = storageType,
        amount = amount,
        returnRate = returnRate,
        notes = notes?.trim()?.ifBlank { null },
        linkedAccountId = linkedAccountId,
        updatedAt = nowIso(),
    )

    suspend fun updateEmergencyFundAmount(id: Long, amount: Double) =
        emergencyFundDao.updateAmount(id, amount, nowIso())

    suspend fun adjustEmergencyFundAmount(id: Long, delta: Double) =
        emergencyFundDao.addToAmount(id, delta, nowIso())

    suspend fun deleteEmergencyFundAllocation(id: Long) =
        emergencyFundDao.delete(id)

    suspend fun getAllEmergencyFunds(): List<EmergencyFundAllocation> =
        emergencyFundDao.getAll()

    suspend fun seedStarterEmergencyFundsIfEmpty() {
        if (emergencyFundDao.count() == 0) {
            addEmergencyFundAllocation(
                name = "High-Interest Emergency Savings",
                institution = "Primary Bank",
                storageType = "bank_savings",
                amount = 50000.0,
                returnRate = 4.0,
                notes = "Instant ATM/UPI access for immediate emergencies",
            )
            addEmergencyFundAllocation(
                name = "Overnight / Liquid Mutual Fund",
                institution = "Liquid Asset Fund",
                storageType = "liquid_fund",
                amount = 75000.0,
                returnRate = 6.8,
                notes = "T+1 redemption up to ₹50,000 instant withdraw",
            )
            addEmergencyFundAllocation(
                name = "Emergency Cash on Hand",
                institution = "Physical Cash",
                storageType = "cash",
                amount = 15000.0,
                notes = "Home safe for network/banking outages",
            )
        }
    }

    // --- Debts & Loans ---
    suspend fun addDebt(
        name: String,
        debtType: String,
        balance: Double,
        interestRateApr: Double,
        minPayment: Double,
        linkedCreditCardId: Long? = null,
        colorHex: String = "#EF4444",
    ): Long = debtDao.insert(
        Debt(
            name = name,
            debtType = debtType,
            balance = balance,
            interestRateApr = interestRateApr,
            minPayment = minPayment,
            linkedCreditCardId = linkedCreditCardId,
            colorHex = colorHex,
            createdAt = nowIso(),
            updatedAt = nowIso(),
        )
    )

    suspend fun updateDebt(
        id: Long,
        name: String,
        debtType: String,
        balance: Double,
        interestRateApr: Double,
        minPayment: Double,
        linkedCreditCardId: Long? = null,
        colorHex: String = "#EF4444",
    ) = debtDao.update(
        id = id,
        name = name,
        debtType = debtType,
        balance = balance,
        interestRateApr = interestRateApr,
        minPayment = minPayment,
        linkedCreditCardId = linkedCreditCardId,
        colorHex = colorHex,
        updatedAt = nowIso(),
    )

    suspend fun updateDebtBalance(id: Long, balance: Double) =
        debtDao.updateBalance(id, balance, nowIso())

    suspend fun deleteDebt(id: Long) = debtDao.delete(id)

    suspend fun getAllDebts(): List<Debt> = debtDao.getAll()

    suspend fun syncDebtsFromCreditCards(): Int {
        val cards = creditCardDao.getAll()
        var syncedCount = 0
        for (card in cards) {
            if (card.currentBalance > 0.0) {
                val existing = debtDao.findByLinkedCard(card.id)
                val defaultMinPay = if (card.minDue > 0.0) card.minDue else (card.currentBalance * 0.05).coerceAtLeast(500.0)
                if (existing == null) {
                    addDebt(
                        name = card.cardName,
                        debtType = "credit_card",
                        balance = card.currentBalance,
                        interestRateApr = 42.0,
                        minPayment = defaultMinPay,
                        linkedCreditCardId = card.id,
                        colorHex = card.colorHex,
                    )
                    syncedCount++
                } else if (kotlin.math.abs(existing.balance - card.currentBalance) > 0.01) {
                    debtDao.updateBalance(existing.id, card.currentBalance, nowIso())
                    syncedCount++
                }
            }
        }
        return syncedCount
    }

    // --- Budgeting Frameworks & Category Mappings ---
    suspend fun ensureFrameworksSeededAndMapped() = frameworkInitMutex.withLock {
        val defs = FrameworkEngine.builtInFrameworks(nowIso())
        budgetFrameworkDao.insertAllIgnore(defs.map { it.framework })
        for (def in defs) {
            val existingBuckets = frameworkBucketDao.getForFramework(def.framework.id)
            if (existingBuckets.isEmpty()) {
                frameworkBucketDao.insertAll(def.buckets)
            } else {
                val existingKeys = existingBuckets.map { it.bucketKey }.toSet()
                val missing = def.buckets.filter { it.bucketKey !in existingKeys }
                if (missing.isNotEmpty()) {
                    frameworkBucketDao.insertAll(missing)
                }
            }
        }

        val allCategories = categoryDao.getAll()
        if (allCategories.isEmpty()) return@withLock

        val allFrameworks = budgetFrameworkDao.getAll()
        for (fw in allFrameworks) {
            val buckets = frameworkBucketDao.getForFramework(fw.id)
            val defaultMappings = FrameworkEngine.buildDefaultMappings(fw.id, allCategories, buckets)
            if (defaultMappings.isNotEmpty()) {
                categoryBucketMappingDao.insertMissing(defaultMappings)
            }
        }
    }

    private suspend fun autoMapCategoryAcrossFrameworks(category: Category) {
        val frameworks = budgetFrameworkDao.getAll()
        if (frameworks.isEmpty()) return
        val newMappings = frameworks.mapNotNull { fw ->
            val buckets = frameworkBucketDao.getForFramework(fw.id)
            val bucket = FrameworkEngine.suggestBucket(category, fw.id, buckets) ?: return@mapNotNull null
            CategoryBucketMapping(frameworkId = fw.id, categoryId = category.id, bucketId = bucket.id)
        }
        if (newMappings.isNotEmpty()) {
            categoryBucketMappingDao.insertMissing(newMappings)
        }
    }

    suspend fun getFrameworkBuckets(frameworkId: String): List<FrameworkBucket> =
        frameworkBucketDao.getForFramework(frameworkId)

    suspend fun getCategoryMappingsForFramework(frameworkId: String): List<CategoryBucketMapping> =
        categoryBucketMappingDao.getForFramework(frameworkId)

    /**
     * Observes a live [FrameworkMonthlySnapshot] for the current month using active framework settings.
     */
    fun observeCurrentMonthFrameworkSnapshot(): Flow<FrameworkMonthlySnapshot?> {
        val settingsFlow = combine(
            com.moneymanagement.app.settings.AppSettings.activeFrameworkId,
            com.moneymanagement.app.settings.AppSettings.monthlyIncomeOverride,
            com.moneymanagement.app.settings.AppSettings.safeToSpendCapByLiquidity,
            com.moneymanagement.app.settings.AppSettings.safeToSpendIncludeBills,
            com.moneymanagement.app.settings.AppSettings.countUnspentAsWealthBucket,
        ) { activeId, override, capLiq, incBills, countUnspent ->
            FrameworkSnapshotSettings(activeId, override, capLiq, incBills, countUnspent)
        }

        val coreFlow = combine(
            accounts,
            categories,
            transactions,
            recurringTransactions,
            creditCards,
        ) { accs, cats, txns, recs, cards ->
            FrameworkSnapshotCore(accs, cats, txns, recs, cards)
        }

        val fwFlow = combine(
            budgetFrameworks,
            frameworkBuckets,
            categoryBucketMappings,
        ) { fws, bks, maps ->
            Triple(fws, bks, maps)
        }

        return combine(settingsFlow, coreFlow, fwFlow) { settings, core, fwTriple ->
            val (frameworks, allBuckets, mappings) = fwTriple
            val activeFramework = frameworks.find { it.id == settings.activeFrameworkId }
                ?: frameworks.firstOrNull()
                ?: return@combine null
            val buckets = allBuckets.filter { it.frameworkId == activeFramework.id }
            if (buckets.isEmpty()) return@combine null

            val today = LocalDate.now()
            Calculations.evaluateFrameworkMonth(
                framework = activeFramework,
                buckets = buckets,
                mappings = mappings,
                categories = core.categories,
                txns = core.transactions,
                recurringTransactions = core.recurring,
                creditCards = core.creditCards,
                accounts = core.accounts,
                year = today.year,
                month = today.monthValue,
                referenceDate = today,
                incomeOverride = settings.incomeOverride,
                includeUpcomingBills = settings.includeBills,
                capByLiquidity = settings.capByLiquidity,
                countUnspentAsWealthBucket = settings.countUnspentAsWealth,
            )
        }
            .flowOn(Dispatchers.Default)
            .distinctUntilChanged()
    }

    private data class FrameworkSnapshotSettings(
        val activeFrameworkId: String,
        val incomeOverride: Double,
        val capByLiquidity: Boolean,
        val includeBills: Boolean,
        val countUnspentAsWealth: Boolean,
    )

    private data class FrameworkSnapshotCore(
        val accounts: List<Account>,
        val categories: List<Category>,
        val transactions: List<TransactionRow>,
        val recurring: List<RecurringTransaction>,
        val creditCards: List<CreditCard>,
    )

    suspend fun setCategoryBucketMapping(frameworkId: String, categoryId: Long, bucketId: Long) {
        categoryBucketMappingDao.upsert(
            CategoryBucketMapping(
                frameworkId = frameworkId,
                categoryId = categoryId,
                bucketId = bucketId,
            )
        )
    }

    suspend fun seedStarterCategoriesForFramework(frameworkId: String): Int {
        val starters = FrameworkEngine.starterCategoriesForFramework(frameworkId)
        if (starters.isEmpty()) return 0
        val existingExpenseNames = categoryDao.getAll()
            .filter { it.type.equals("expense", ignoreCase = true) }
            .map { it.name.trim().lowercase() }
            .toSet()

        var added = 0
        for ((name, budget) in starters) {
            if (name.trim().lowercase() !in existingExpenseNames) {
                addCategory(name, "expense", budget)
                added++
            }
        }
        return added
    }

    suspend fun createCustomFramework(
        name: String,
        description: String,
        buckets: List<FrameworkBucket>,
    ): String {
        val validation = FrameworkEngine.validateBuckets(buckets)
        require(validation.isValid) { validation.errorMessage ?: "Invalid framework configuration" }

        val fwId = "${FrameworkEngine.CUSTOM_FRAMEWORK_PREFIX}${UUID.randomUUID().toString().take(8)}"
        budgetFrameworkDao.insert(
            BudgetFramework(
                id = fwId,
                name = name.trim(),
                description = description.trim(),
                isBuiltIn = false,
                createdAt = nowIso(),
            )
        )
        val normalizedBuckets = buckets.mapIndexed { idx, bucket ->
            bucket.copy(
                id = 0L,
                frameworkId = fwId,
                bucketKey = bucket.bucketKey.ifBlank { "bucket_$idx" },
                name = bucket.name.trim(),
                subtitle = bucket.subtitle.trim(),
                sortOrder = idx,
            )
        }
        frameworkBucketDao.insertAll(normalizedBuckets)

        val insertedBuckets = frameworkBucketDao.getForFramework(fwId)
        val categories = categoryDao.getAll()
        val mappings = FrameworkEngine.buildDefaultMappings(fwId, categories, insertedBuckets)
        if (mappings.isNotEmpty()) {
            categoryBucketMappingDao.upsertAll(mappings)
        }
        return fwId
    }

    suspend fun updateCustomFramework(
        frameworkId: String,
        name: String,
        description: String,
        buckets: List<FrameworkBucket>,
    ) {
        val validation = FrameworkEngine.validateBuckets(buckets)
        require(validation.isValid) { validation.errorMessage ?: "Invalid framework configuration" }

        val existingBuckets = frameworkBucketDao.getForFramework(frameworkId)
        val existingMappings = categoryBucketMappingDao.getForFramework(frameworkId)
        val oldBucketKeyById = existingBuckets.associate { it.id to it.bucketKey }
        val mappedKeyByCategoryId = existingMappings.mapNotNull { m ->
            oldBucketKeyById[m.bucketId]?.let { key -> m.categoryId to key }
        }.toMap()

        budgetFrameworkDao.update(frameworkId, name.trim(), description.trim())
        frameworkBucketDao.deleteByFramework(frameworkId)

        val updatedBuckets = buckets.mapIndexed { idx, bucket ->
            bucket.copy(
                id = 0L,
                frameworkId = frameworkId,
                bucketKey = bucket.bucketKey.ifBlank { "bucket_$idx" },
                name = bucket.name.trim(),
                subtitle = bucket.subtitle.trim(),
                sortOrder = idx,
            )
        }
        frameworkBucketDao.insertAll(updatedBuckets)

        val insertedBuckets = frameworkBucketDao.getForFramework(frameworkId)
        val bucketByKey = insertedBuckets.associateBy { it.bucketKey }
        val categories = categoryDao.getAll()

        val preservedAndDefaultMappings = categories.mapNotNull { cat ->
            if (!cat.type.equals("expense", ignoreCase = true)) return@mapNotNull null
            val preservedKey = mappedKeyByCategoryId[cat.id]
            val targetBucket = (preservedKey?.let { bucketByKey[it] })
                ?: FrameworkEngine.suggestBucket(cat, frameworkId, insertedBuckets)
                ?: return@mapNotNull null
            CategoryBucketMapping(frameworkId = frameworkId, categoryId = cat.id, bucketId = targetBucket.id)
        }
        if (preservedAndDefaultMappings.isNotEmpty()) {
            categoryBucketMappingDao.upsertAll(preservedAndDefaultMappings)
        }
    }

    suspend fun deleteCustomFramework(frameworkId: String) {
        if (frameworkId == FrameworkEngine.FRAMEWORK_VEDIC_ID || frameworkId == FrameworkEngine.FRAMEWORK_50_30_20_ID) {
            return
        }
        budgetFrameworkDao.delete(frameworkId)
    }

    suspend fun resetAllData() {
        // Clear all tables in dependency-safe order
        categoryBucketMappingDao.deleteAll()
        frameworkBucketDao.deleteAll()
        budgetFrameworkDao.deleteAll()
        paymentReminderDao.deleteAll()
        transactionDao.deleteAll()
        recurringDao.deleteAll()
        savingsGoalDao.deleteAll()
        emergencyFundDao.deleteAll()
        debtDao.deleteAll()
        creditCardDao.deleteAll()
        smsInboxDao.deleteAll()
        accountDao.deleteAll()
        categoryDao.deleteAll()

        com.moneymanagement.app.settings.AppSettings.reconcileLastUsedCreditCard(emptySet())
        com.moneymanagement.app.settings.FormDraftStore.clearAllDrafts()

        // Restore clean baseline defaults
        seedDefaultsIfNeeded()
    }

    // ── Payment Reminders ───────────────────────────────────────────────────

    suspend fun getActivePaymentReminders(): List<PaymentReminder> =
        paymentReminderDao.getActive()

    suspend fun getPaymentReminderById(id: Long): PaymentReminder? =
        paymentReminderDao.getById(id)

    suspend fun upsertPaymentReminder(reminder: PaymentReminder): Long {
        return if (reminder.id == 0L) {
            paymentReminderDao.insert(reminder)
        } else {
            paymentReminderDao.update(reminder)
            reminder.id
        }
    }

    suspend fun deletePaymentReminder(id: Long) {
        paymentReminderDao.delete(id)
    }

    suspend fun togglePaymentReminderActive(id: Long, isActive: Boolean) {
        val existing = paymentReminderDao.getById(id) ?: return
        paymentReminderDao.update(existing.copy(isActive = isActive))
    }

    suspend fun updatePaymentReminderNotifiedDate(id: Long, date: String) {
        paymentReminderDao.updateLastNotifiedDate(id, date)
    }

    suspend fun snoozePaymentReminder(id: Long, days: Int) {
        val snoozeDate = LocalDate.now().plusDays(days.toLong().coerceAtLeast(1)).toString()
        paymentReminderDao.updateSnoozedUntil(id, snoozeDate)
    }

    suspend fun markPaymentReminderPaid(
        id: Long,
        paidAmount: Double? = null,
        accountId: Long? = null,
        creditCardId: Long? = null,
        logTransaction: Boolean = true,
    ): Boolean {
        val today = LocalDate.now().toString()
        return db.withTransaction {
            val reminder = paymentReminderDao.getById(id) ?: return@withTransaction false
            val effectiveAmount = paidAmount ?: reminder.amount ?: 0.0
            val resolvedAccountId = if (creditCardId != null) null else (accountId ?: reminder.accountId)
            val resolvedCardId = creditCardId ?: reminder.creditCardId

            if (logTransaction && effectiveAmount > 0.0 && (resolvedAccountId != null || resolvedCardId != null)) {
                addTransaction(
                    accountId = resolvedAccountId,
                    type = Transaction.TYPE_EXPENSE,
                    amount = effectiveAmount,
                    txnDate = today,
                    categoryId = reminder.categoryId,
                    toAccountId = null,
                    creditCardId = resolvedCardId,
                    note = reminder.title,
                )
            }

            val isOnce = reminder.frequency.equals(PaymentReminder.FREQUENCY_ONCE, ignoreCase = true)
            val nextDue = if (isOnce) {
                reminder.nextDueDate
            } else {
                advancePaymentReminderDueDate(
                    currentDueDate = reminder.nextDueDate,
                    frequency = reminder.frequency,
                    dueDayOfMonth = reminder.dueDayOfMonth,
                )
            }
            paymentReminderDao.update(
                reminder.copy(
                    nextDueDate = nextDue,
                    lastPaidDate = today,
                    snoozedUntil = null,
                    isActive = !isOnce,
                )
            )
            true
        }
    }
}



fun computeNextDueDate(currentDue: String, frequency: String): String {
    val date = runCatching { java.time.LocalDate.parse(currentDue) }.getOrNull() ?: java.time.LocalDate.now()
    val next = when (frequency.lowercase()) {
        "daily" -> date.plusDays(1)
        "weekly" -> date.plusWeeks(1)
        "yearly" -> date.plusYears(1)
        else -> date.plusMonths(1)
    }
    return next.toString()
}
