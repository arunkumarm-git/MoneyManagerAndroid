package com.moneymanagement.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Insert
    suspend fun insert(account: Account): Long

    @Query("UPDATE accounts SET name=:name, type=:type, initialBalance=:initialBalance WHERE id=:id")
    suspend fun update(id: Long, name: String, type: String, initialBalance: Double)

    @Query("DELETE FROM accounts WHERE id=:id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM accounts ORDER BY id")
    fun observeAll(): Flow<List<Account>>

    @Query("SELECT * FROM accounts ORDER BY id")
    suspend fun getAll(): List<Account>

    @Insert
    suspend fun insertAll(accounts: List<Account>)

    @Query("DELETE FROM accounts")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM accounts")
    suspend fun count(): Int
}

@Dao
interface CategoryDao {
    @Insert
    suspend fun insert(category: Category): Long

    @Query("UPDATE categories SET name=:name, type=:type, monthlyBudget=:monthlyBudget WHERE id=:id")
    suspend fun update(id: Long, name: String, type: String, monthlyBudget: Double?)

    @Query("DELETE FROM categories WHERE id=:id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM categories ORDER BY type, name")
    fun observeAll(): Flow<List<Category>>

    @Query("SELECT * FROM categories ORDER BY id")
    suspend fun getAll(): List<Category>

    @Insert
    suspend fun insertAll(categories: List<Category>)

    @Query("DELETE FROM categories")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int
}

@Dao
interface TransactionDao {
    @Insert
    suspend fun insert(transaction: Transaction): Long

    @Query(
        """
        UPDATE transactions
        SET accountId=:accountId, toAccountId=:toAccountId, categoryId=:categoryId,
            creditCardId=:creditCardId, type=:type, amount=:amount, note=:note, txnDate=:txnDate,
            tags=:tags
        WHERE id=:id
        """
    )
    suspend fun update(
        id: Long,
        accountId: Long?,
        toAccountId: Long?,
        categoryId: Long?,
        creditCardId: Long?,
        type: String,
        amount: Double,
        note: String?,
        txnDate: String,
        tags: String,
    )

    @Query("DELETE FROM transactions WHERE id=:id")
    suspend fun delete(id: Long)

    @Query(
        """
        SELECT t.*, c.name AS categoryName, a.name AS accountName, ta.name AS toAccountName,
               cc.cardName AS creditCardName
        FROM transactions t
        LEFT JOIN categories c ON c.id = t.categoryId
        LEFT JOIN accounts a ON a.id = t.accountId
        LEFT JOIN accounts ta ON ta.id = t.toAccountId
        LEFT JOIN credit_cards cc ON cc.id = t.creditCardId
        ORDER BY t.txnDate DESC, t.id DESC
        """
    )
    fun observeAll(): Flow<List<TransactionRow>>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): Transaction?

    @Query("SELECT * FROM transactions ORDER BY id")
    suspend fun getAll(): List<Transaction>

    @Insert
    suspend fun insertAll(transactions: List<Transaction>)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun count(): Int

    @Query("SELECT MIN(createdAt) FROM transactions")
    suspend fun getEarliestCreatedAt(): String?

    @Query("SELECT MAX(createdAt) FROM transactions")
    suspend fun getLatestCreatedAt(): String?
}

@Dao
interface RecurringTransactionDao {
    @Insert
    suspend fun insert(recurring: RecurringTransaction): Long

    @Query("SELECT * FROM recurring_transactions WHERE id=:id LIMIT 1")
    suspend fun getById(id: Long): RecurringTransaction?

    @Query(
        "UPDATE recurring_transactions SET accountId=:accountId, toAccountId=:toAccountId, creditCardId=:creditCardId, " +
            "categoryId=:categoryId, type=:type, amount=:amount, frequency=:frequency, scheduleKind=:scheduleKind, " +
            "totalInstallments=:totalInstallments, completedInstallments=:completedInstallments, " +
            "principalAmount=:principalAmount, interestRateApr=:interestRateApr, startDate=:startDate, " +
            "nextDueDate=:nextDueDate, note=:note, autoApply=:autoApply, isActive=:isActive, blocksCardLimit=:blocksCardLimit WHERE id=:id"
    )
    suspend fun update(
        id: Long,
        accountId: Long?,
        toAccountId: Long?,
        creditCardId: Long?,
        categoryId: Long?,
        type: String,
        amount: Double,
        frequency: String,
        scheduleKind: String,
        totalInstallments: Int?,
        completedInstallments: Int,
        principalAmount: Double?,
        interestRateApr: Double?,
        startDate: String,
        nextDueDate: String,
        note: String?,
        autoApply: Boolean,
        isActive: Boolean,
        blocksCardLimit: Boolean = false,
    )

    @Query("UPDATE recurring_transactions SET nextDueDate=:nextDueDate, completedInstallments=:completedInstallments, isActive=:isActive WHERE id=:id")
    suspend fun updateProgress(
        id: Long,
        nextDueDate: String,
        completedInstallments: Int,
        isActive: Boolean,
    )

    @Query("UPDATE recurring_transactions SET nextDueDate=:nextDueDate WHERE id=:id")
    suspend fun updateNextDueDate(id: Long, nextDueDate: String)

    @Query("UPDATE recurring_transactions SET isActive=:isActive WHERE id=:id")
    suspend fun updateActive(id: Long, isActive: Boolean)

    @Query("DELETE FROM recurring_transactions WHERE id=:id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM recurring_transactions ORDER BY nextDueDate ASC")
    fun observeAll(): Flow<List<RecurringTransaction>>

    @Query("SELECT * FROM recurring_transactions WHERE isActive=1 AND nextDueDate <= :date")
    suspend fun getDueTransactions(date: String): List<RecurringTransaction>

    @Query("SELECT * FROM recurring_transactions ORDER BY id")
    suspend fun getAll(): List<RecurringTransaction>

    @Query("SELECT COUNT(*) FROM recurring_transactions WHERE isActive = 1")
    suspend fun countActive(): Int

    @Insert
    suspend fun insertAll(list: List<RecurringTransaction>)

    @Query("DELETE FROM recurring_transactions")
    suspend fun deleteAll()
}

@Dao
interface SavingsGoalDao {
    @Insert
    suspend fun insert(goal: SavingsGoal): Long

    @Query("UPDATE savings_goals SET name=:name, targetAmount=:targetAmount, currentAmount=:currentAmount, targetDate=:targetDate, colorHex=:colorHex WHERE id=:id")
    suspend fun update(id: Long, name: String, targetAmount: Double, currentAmount: Double, targetDate: String?, colorHex: String)

    @Query("UPDATE savings_goals SET currentAmount = currentAmount + :delta WHERE id=:id")
    suspend fun addAmount(id: Long, delta: Double)

    @Query("DELETE FROM savings_goals WHERE id=:id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM savings_goals ORDER BY id ASC")
    fun observeAll(): Flow<List<SavingsGoal>>

    @Query("SELECT * FROM savings_goals ORDER BY id ASC")
    suspend fun getAll(): List<SavingsGoal>

    @Query("SELECT COUNT(*) FROM savings_goals")
    suspend fun count(): Int

    @Insert
    suspend fun insertAll(list: List<SavingsGoal>)

    @Query("DELETE FROM savings_goals")
    suspend fun deleteAll()
}

@Dao
interface SmsInboxDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(sms: SmsInbox): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(list: List<SmsInbox>)

    @Query("UPDATE sms_inbox SET status=:status WHERE id=:id")
    suspend fun updateStatus(id: Long, status: String)

    @Query("DELETE FROM sms_inbox WHERE id=:id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM sms_inbox WHERE status != 'PENDING'")
    suspend fun deleteResolved()

    @Query("SELECT * FROM sms_inbox WHERE status = 'PENDING' ORDER BY txnDate DESC, id DESC")
    fun observePending(): Flow<List<SmsInbox>>

    @Query("SELECT COUNT(*) FROM sms_inbox WHERE status = 'PENDING'")
    fun countPending(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sms_inbox WHERE status != 'DISMISSED'")
    fun countDetectedNonDismissed(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sms_inbox WHERE status != 'DISMISSED'")
    suspend fun countDetectedNonDismissedOnce(): Int

    @Query("SELECT * FROM sms_inbox ORDER BY id")
    suspend fun getAll(): List<SmsInbox>

    @Query("SELECT * FROM sms_inbox WHERE smsHash = :hash LIMIT 1")
    suspend fun findByHash(hash: String): SmsInbox?

    @Query("SELECT * FROM sms_inbox WHERE smsHash IN (:hashes) LIMIT 1")
    suspend fun findFirstByHashes(hashes: List<String>): SmsInbox?

    @Query("DELETE FROM sms_inbox")
    suspend fun deleteAll()
}

@Dao
interface CreditCardDao {
    @Insert
    suspend fun insert(card: CreditCard): Long

    @Insert
    suspend fun insertAll(list: List<CreditCard>)

    @Query("UPDATE credit_cards SET cardName=:cardName, bankName=:bankName, lastFourDigits=:lastFourDigits, creditLimit=:creditLimit, currentBalance=:currentBalance, totalDue=:totalDue, minDue=:minDue, dueDate=:dueDate, isPaid=:isPaid, billingCycleDay=:billingCycleDay, colorHex=:colorHex, linkedAccountId=:linkedAccountId WHERE id=:id")
    suspend fun update(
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
    )

    @Query("UPDATE credit_cards SET totalDue=:totalDue, minDue=:minDue, dueDate=:dueDate, isPaid=0 WHERE id=:id")
    suspend fun updateBillStatement(id: Long, totalDue: Double, minDue: Double, dueDate: String?)

    @Query("UPDATE credit_cards SET isPaid=:isPaid WHERE id=:id")
    suspend fun updatePaidStatus(id: Long, isPaid: Boolean)

    @Query("UPDATE credit_cards SET lastFourDigits=:lastFourDigits WHERE id=:id")
    suspend fun updateLastFourDigits(id: Long, lastFourDigits: String?)

    @Query("UPDATE credit_cards SET currentBalance = MAX(0.0, currentBalance + :delta) WHERE id=:id")
    suspend fun addToBalance(id: Long, delta: Double)

    @Query("UPDATE credit_cards SET currentBalance=:currentBalance, totalDue=:totalDue, isPaid=:isPaid WHERE id=:id")
    suspend fun updatePaymentProgress(id: Long, currentBalance: Double, totalDue: Double, isPaid: Boolean)

    @Query("SELECT * FROM credit_cards WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CreditCard?

    @Query("DELETE FROM credit_cards WHERE id=:id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM credit_cards ORDER BY id ASC")
    fun observeAll(): Flow<List<CreditCard>>

    @Query("SELECT * FROM credit_cards WHERE isPaid = 0 AND totalDue > 0 AND dueDate IS NOT NULL ORDER BY dueDate ASC")
    fun observeUpcomingBills(): Flow<List<CreditCard>>

    @Query("SELECT * FROM credit_cards ORDER BY id ASC")
    suspend fun getAll(): List<CreditCard>

    @Query("SELECT COUNT(*) FROM credit_cards")
    suspend fun count(): Int

    @Query("SELECT * FROM credit_cards WHERE lastFourDigits = :last4 LIMIT 1")
    suspend fun findByLastFour(last4: String): CreditCard?

    @Query("SELECT * FROM credit_cards WHERE isPaid = 0 AND totalDue > 0 AND dueDate IS NOT NULL ORDER BY dueDate ASC")
    suspend fun getPendingBills(): List<CreditCard>

    @Query("DELETE FROM credit_cards")
    suspend fun deleteAll()
}

@Dao
interface EmergencyFundDao {
    @Insert
    suspend fun insert(allocation: EmergencyFundAllocation): Long

    @Insert
    suspend fun insertAll(list: List<EmergencyFundAllocation>)

    @Query(
        """
        UPDATE emergency_funds
        SET name=:name, institution=:institution, storageType=:storageType,
            amount=:amount, returnRate=:returnRate, notes=:notes,
            linkedAccountId=:linkedAccountId, updatedAt=:updatedAt
        WHERE id=:id
        """
    )
    suspend fun update(
        id: Long,
        name: String,
        institution: String,
        storageType: String,
        amount: Double,
        returnRate: Double?,
        notes: String?,
        linkedAccountId: Long?,
        updatedAt: String,
    )

    @Query("UPDATE emergency_funds SET amount=:amount, updatedAt=:updatedAt WHERE id=:id")
    suspend fun updateAmount(id: Long, amount: Double, updatedAt: String)

    @Query("UPDATE emergency_funds SET amount = amount + :delta, updatedAt=:updatedAt WHERE id=:id")
    suspend fun addToAmount(id: Long, delta: Double, updatedAt: String)

    @Query("DELETE FROM emergency_funds WHERE id=:id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM emergency_funds ORDER BY amount DESC, id ASC")
    fun observeAll(): Flow<List<EmergencyFundAllocation>>

    @Query("SELECT * FROM emergency_funds ORDER BY id ASC")
    suspend fun getAll(): List<EmergencyFundAllocation>

    @Query("SELECT SUM(amount) FROM emergency_funds")
    fun observeTotalSaved(): Flow<Double?>

    @Query("DELETE FROM emergency_funds")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM emergency_funds")
    suspend fun count(): Int
}

@Dao
interface DebtDao {
    @Insert
    suspend fun insert(debt: Debt): Long

    @Insert
    suspend fun insertAll(list: List<Debt>)

    @Query(
        """
        UPDATE debts
        SET name=:name, debtType=:debtType, balance=:balance, interestRateApr=:interestRateApr,
            minPayment=:minPayment, linkedCreditCardId=:linkedCreditCardId, colorHex=:colorHex, updatedAt=:updatedAt
        WHERE id=:id
        """
    )
    suspend fun update(
        id: Long,
        name: String,
        debtType: String,
        balance: Double,
        interestRateApr: Double,
        minPayment: Double,
        linkedCreditCardId: Long?,
        colorHex: String,
        updatedAt: String,
    )

    @Query("UPDATE debts SET balance=:balance, updatedAt=:updatedAt WHERE id=:id")
    suspend fun updateBalance(id: Long, balance: Double, updatedAt: String)

    @Query("DELETE FROM debts WHERE id=:id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM debts ORDER BY balance DESC, id ASC")
    fun observeAll(): Flow<List<Debt>>

    @Query("SELECT * FROM debts ORDER BY id ASC")
    suspend fun getAll(): List<Debt>

    @Query("SELECT * FROM debts WHERE linkedCreditCardId = :cardId LIMIT 1")
    suspend fun findByLinkedCard(cardId: Long): Debt?

    @Query("DELETE FROM debts")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM debts")
    suspend fun count(): Int
}

@Dao
interface BudgetFrameworkDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(framework: BudgetFramework)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(frameworks: List<BudgetFramework>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllReplace(frameworks: List<BudgetFramework>)

    @Query("UPDATE budget_frameworks SET name=:name, description=:description WHERE id=:id")
    suspend fun update(id: String, name: String, description: String)

    @Query("DELETE FROM budget_frameworks WHERE id=:id")
    suspend fun delete(id: String)

    @Query("SELECT * FROM budget_frameworks ORDER BY isBuiltIn DESC, createdAt ASC")
    fun observeAll(): Flow<List<BudgetFramework>>

    @Query("SELECT * FROM budget_frameworks ORDER BY isBuiltIn DESC, createdAt ASC")
    suspend fun getAll(): List<BudgetFramework>

    @Query("SELECT * FROM budget_frameworks WHERE id=:id LIMIT 1")
    suspend fun getById(id: String): BudgetFramework?

    @Query("SELECT COUNT(*) FROM budget_frameworks")
    suspend fun count(): Int

    @Query("DELETE FROM budget_frameworks")
    suspend fun deleteAll()
}

@Dao
interface FrameworkBucketDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bucket: FrameworkBucket): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(buckets: List<FrameworkBucket>)

    @Query(
        """
        UPDATE framework_buckets
        SET bucketKey=:bucketKey, name=:name, subtitle=:subtitle, targetPercent=:targetPercent,
            role=:role, colorHex=:colorHex, sortOrder=:sortOrder
        WHERE id=:id
        """
    )
    suspend fun update(
        id: Long,
        bucketKey: String,
        name: String,
        subtitle: String,
        targetPercent: Double,
        role: String,
        colorHex: String,
        sortOrder: Int,
    )

    @Query("DELETE FROM framework_buckets WHERE frameworkId=:frameworkId")
    suspend fun deleteByFramework(frameworkId: String)

    @Query("DELETE FROM framework_buckets WHERE id=:id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM framework_buckets ORDER BY frameworkId ASC, sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<FrameworkBucket>>

    @Query("SELECT * FROM framework_buckets WHERE frameworkId=:frameworkId ORDER BY sortOrder ASC, id ASC")
    fun observeForFramework(frameworkId: String): Flow<List<FrameworkBucket>>

    @Query("SELECT * FROM framework_buckets WHERE frameworkId=:frameworkId ORDER BY sortOrder ASC, id ASC")
    suspend fun getForFramework(frameworkId: String): List<FrameworkBucket>

    @Query("SELECT * FROM framework_buckets ORDER BY id ASC")
    suspend fun getAll(): List<FrameworkBucket>

    @Query("DELETE FROM framework_buckets")
    suspend fun deleteAll()
}

@Dao
interface CategoryBucketMappingDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(mapping: CategoryBucketMapping)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(mappings: List<CategoryBucketMapping>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissing(mappings: List<CategoryBucketMapping>)

    @Query("DELETE FROM category_bucket_mappings WHERE frameworkId=:frameworkId AND categoryId=:categoryId")
    suspend fun deleteForCategory(frameworkId: String, categoryId: Long)

    @Query("DELETE FROM category_bucket_mappings WHERE frameworkId=:frameworkId")
    suspend fun deleteForFramework(frameworkId: String)

    @Query("SELECT * FROM category_bucket_mappings")
    fun observeAll(): Flow<List<CategoryBucketMapping>>

    @Query("SELECT * FROM category_bucket_mappings WHERE frameworkId=:frameworkId")
    fun observeForFramework(frameworkId: String): Flow<List<CategoryBucketMapping>>

    @Query("SELECT * FROM category_bucket_mappings WHERE frameworkId=:frameworkId")
    suspend fun getForFramework(frameworkId: String): List<CategoryBucketMapping>

    @Query("SELECT * FROM category_bucket_mappings")
    suspend fun getAll(): List<CategoryBucketMapping>

    @Query("DELETE FROM category_bucket_mappings")
    suspend fun deleteAll()
}

@Dao
interface PaymentReminderDao {
    @Insert
    suspend fun insert(reminder: PaymentReminder): Long

    @Insert
    suspend fun insertAll(list: List<PaymentReminder>)

    @Update
    suspend fun update(reminder: PaymentReminder)

    @Query("DELETE FROM payment_reminders WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM payment_reminders")
    suspend fun deleteAll()

    @Query("SELECT * FROM payment_reminders ORDER BY isActive DESC, nextDueDate ASC, id ASC")
    fun observeAll(): Flow<List<PaymentReminder>>

    @Query("SELECT * FROM payment_reminders WHERE isActive = 1 AND nextDueDate <= :untilDate ORDER BY nextDueDate ASC")
    fun observeUpcoming(untilDate: String): Flow<List<PaymentReminder>>

    @Query("SELECT * FROM payment_reminders WHERE id = :id")
    suspend fun getById(id: Long): PaymentReminder?

    @Query("SELECT * FROM payment_reminders WHERE isActive = 1 ORDER BY nextDueDate ASC")
    suspend fun getActive(): List<PaymentReminder>

    @Query("SELECT COUNT(*) FROM payment_reminders WHERE isActive = 1")
    suspend fun countActive(): Int

    @Query("SELECT * FROM payment_reminders ORDER BY id ASC")
    suspend fun getAll(): List<PaymentReminder>

    @Query("UPDATE payment_reminders SET lastNotifiedDate = :date WHERE id = :id")
    suspend fun updateLastNotifiedDate(id: Long, date: String)

    @Query("UPDATE payment_reminders SET snoozedUntil = :snoozedUntil WHERE id = :id")
    suspend fun updateSnoozedUntil(id: Long, snoozedUntil: String?)
}



