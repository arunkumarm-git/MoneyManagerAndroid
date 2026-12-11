package com.moneymanagement.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class Account(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String,
    val initialBalance: Double,
    val createdAt: String,
)

/**
 * Selects the user's preferred default account: Bank account first, then any account whose
 * name references a bank, then falls back to the first available account.
 */
fun preferredDefaultAccount(accounts: List<Account>): Account? =
    accounts.firstOrNull { it.type.equals("bank", ignoreCase = true) }
        ?: accounts.firstOrNull { it.name.contains("bank", ignoreCase = true) }
        ?: accounts.firstOrNull()

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String,
    val monthlyBudget: Double?,
    val createdAt: String,
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(entity = Account::class, parentColumns = ["id"], childColumns = ["accountId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Account::class, parentColumns = ["id"], childColumns = ["toAccountId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = Category::class, parentColumns = ["id"], childColumns = ["categoryId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = CreditCard::class, parentColumns = ["id"], childColumns = ["creditCardId"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [
        Index("accountId"),
        Index("toAccountId"),
        Index("categoryId"),
        Index("creditCardId"),
        Index("txnDate"),
    ],
)
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val accountId: Long?,       // null when paid by credit card
    val toAccountId: Long?,
    val categoryId: Long?,
    val creditCardId: Long? = null,    // set when expense is charged to a credit card
    val type: String,
    val amount: Double,
    val note: String?,
    val txnDate: String,
    val createdAt: String,
    val tags: String = "",
) {
    val isCardBillSettlement: Boolean
        get() = type.equals(TYPE_CARD_PAYMENT, ignoreCase = true)

    companion object {
        const val TYPE_EXPENSE = "expense"
        const val TYPE_INCOME = "income"
        const val TYPE_TRANSFER = "transfer"
        const val TYPE_CARD_PAYMENT = "card_payment"
        const val TAG_CREDIT_CARD = "Credit Card"
    }
}

val DEFAULT_TRANSACTION_TAGS = emptyList<String>()

/**
 * Parses a raw comma-separated tag string into normalized, case-insensitively unique tag labels.
 */
fun parseTransactionTags(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    val seenLower = HashSet<String>()
    val result = mutableListOf<String>()
    for (part in raw.split(',')) {
        val trimmed = part.trim()
        if (trimmed.isEmpty()) continue
        val canonical = DEFAULT_TRANSACTION_TAGS.firstOrNull { it.equals(trimmed, ignoreCase = true) } ?: trimmed
        val key = canonical.lowercase()
        if (seenLower.add(key)) {
            result.add(canonical)
        }
    }
    return result
}

/**
 * Formats normalized unique tags into a canonical comma-separated storage string.
 */
fun formatTransactionTags(tags: Iterable<String>): String =
    parseTransactionTags(tags.joinToString(",")).joinToString(", ")

/**
 * Returns true if the raw tag string contains [tag] (case-insensitive).
 */
fun hasTransactionTag(raw: String?, tag: String): Boolean {
    val needle = tag.trim()
    if (needle.isEmpty()) return false
    return parseTransactionTags(raw).any { it.equals(needle, ignoreCase = true) }
}

@Entity(
    tableName = "recurring_transactions",
    foreignKeys = [
        ForeignKey(
            entity = CreditCard::class,
            parentColumns = ["id"],
            childColumns = ["creditCardId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [
        Index("creditCardId"),
        Index("nextDueDate"),
    ],
)
data class RecurringTransaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val accountId: Long? = null, // null when paid via credit card
    val toAccountId: Long? = null,
    val creditCardId: Long? = null,
    val categoryId: Long?,
    val type: String,
    val amount: Double,
    val frequency: String, // "daily", "weekly", "monthly", "yearly"
    val scheduleKind: String = SCHEDULE_KIND_STANDARD, // "standard" or "emi"
    val totalInstallments: Int? = null,
    val completedInstallments: Int = 0,
    val principalAmount: Double? = null,
    val interestRateApr: Double? = null,
    val startDate: String,
    val nextDueDate: String,
    val note: String?,
    val autoApply: Boolean = true,
    val isActive: Boolean = true,
    val blocksCardLimit: Boolean = false,
    val createdAt: String,
) {
    val isEmi: Boolean
        get() = scheduleKind.equals(SCHEDULE_KIND_EMI, ignoreCase = true)

    val remainingInstallments: Int
        get() = totalInstallments?.let { (it - completedInstallments).coerceAtLeast(0) } ?: 0

    companion object {
        const val SCHEDULE_KIND_STANDARD = "standard"
        const val SCHEDULE_KIND_EMI = "emi"
    }
}

@Entity(tableName = "savings_goals")
data class SavingsGoal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetAmount: Double,
    val currentAmount: Double = 0.0,
    val targetDate: String? = null,
    val colorHex: String = "#3B82F6",
    val createdAt: String,
)

@Entity(
    tableName = "sms_inbox",
    indices = [Index(value = ["smsHash"], unique = true), Index("status")],
)
data class SmsInbox(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sender: String,
    val rawBody: String,
    val amount: Double,
    val type: String, // "expense" or "income"
    val suggestedCategory: String?,
    val suggestedAccountId: Long?,
    val suggestedCreditCardId: Long? = null,
    val suggestedTags: String = "",
    val merchantOrNote: String?,
    val accountReference: String?,
    val txnDate: String,
    val status: String = "PENDING", // "PENDING", "APPROVED", "DISMISSED"
    val smsHash: String,
    val createdAt: String,
)

@Entity(
    tableName = "credit_cards",
    indices = [Index(value = ["lastFourDigits"])],
)
data class CreditCard(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cardName: String,
    val bankName: String,
    val lastFourDigits: String? = null,
    val creditLimit: Double = 0.0,
    val currentBalance: Double = 0.0,
    val totalDue: Double = 0.0,
    val minDue: Double = 0.0,
    val dueDate: String? = null, // e.g. "2026-08-25"
    val isPaid: Boolean = false,
    val billingCycleDay: Int? = null,
    val colorHex: String = "#1E293B",
    val linkedAccountId: Long? = null,
    val createdAt: String,
)

@Entity(
    tableName = "emergency_funds",
    foreignKeys = [
        ForeignKey(entity = Account::class, parentColumns = ["id"], childColumns = ["linkedAccountId"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index("linkedAccountId")],
)
data class EmergencyFundAllocation(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,                    // e.g. "HDFC High-Interest Savings", "Parag Parikh Liquid Fund", "Cash in locker"
    val institution: String,             // e.g. "HDFC Bank", "Mutual Fund AMC", "Cash", "SBI Bank"
    val storageType: String,             // "bank_savings", "liquid_fund", "fixed_deposit", "cash", "other"
    val amount: Double,                  // Amount stored
    val returnRate: Double? = null,      // e.g. 7.1% p.a.
    val notes: String? = null,           // e.g. "Instant ATM/UPI access", "T+1 redemption limit", "Home safe"
    val linkedAccountId: Long? = null,   // Optional reference to an Account in the app
    val createdAt: String,
    val updatedAt: String,
)

@Entity(
    tableName = "debts",
    foreignKeys = [
        ForeignKey(
            entity = CreditCard::class,
            parentColumns = ["id"],
            childColumns = ["linkedCreditCardId"],
            onDelete = ForeignKey.SET_NULL,
        )
    ],
    indices = [Index("linkedCreditCardId")],
)
data class Debt(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val debtType: String, // "credit_card", "personal_loan", "auto_loan", "student_loan", "mortgage", "other"
    val balance: Double,
    val interestRateApr: Double = 42.0, // Annual Percentage Rate (default 42% for credit cards)
    val minPayment: Double = 0.0,
    val linkedCreditCardId: Long? = null,
    val colorHex: String = "#EF4444",
    val createdAt: String,
    val updatedAt: String,
)

@Entity(tableName = "budget_frameworks")
data class BudgetFramework(
    @PrimaryKey val id: String, // "vedic", "modern_50_30_20", or "custom_<uuid>"
    val name: String,
    val description: String,
    val isBuiltIn: Boolean = false,
    val createdAt: String,
)

@Entity(
    tableName = "framework_buckets",
    foreignKeys = [
        ForeignKey(
            entity = BudgetFramework::class,
            parentColumns = ["id"],
            childColumns = ["frameworkId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [
        Index("frameworkId"),
        Index(value = ["frameworkId", "bucketKey"], unique = true),
    ],
)
data class FrameworkBucket(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val frameworkId: String,
    val bucketKey: String,          // e.g. "swajana", "artha", "kama", "yashas", "donation"
    val name: String,
    val subtitle: String,
    val targetPercent: Double,
    val role: String,               // "ESSENTIAL", "DISCRETIONARY", "WEALTH_SAVINGS", "GIVING"
    val colorHex: String,
    val sortOrder: Int = 0,
)

@Entity(
    tableName = "category_bucket_mappings",
    primaryKeys = ["frameworkId", "categoryId"],
    foreignKeys = [
        ForeignKey(
            entity = BudgetFramework::class,
            parentColumns = ["id"],
            childColumns = ["frameworkId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = FrameworkBucket::class,
            parentColumns = ["id"],
            childColumns = ["bucketId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("frameworkId"),
        Index("categoryId"),
        Index("bucketId"),
    ],
)
data class CategoryBucketMapping(
    val frameworkId: String,
    val categoryId: Long,
    val bucketId: Long,
)

@Entity(
    tableName = "payment_reminders",
    foreignKeys = [
        ForeignKey(
            entity = Account::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = CreditCard::class,
            parentColumns = ["id"],
            childColumns = ["creditCardId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index("accountId"),
        Index("categoryId"),
        Index("creditCardId"),
        Index("nextDueDate"),
        Index("isActive"),
    ],
)
data class PaymentReminder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Double? = null, // null when bill amount varies (e.g. electricity)
    val accountId: Long? = null,
    val creditCardId: Long? = null,
    val categoryId: Long? = null,
    val frequency: String = FREQUENCY_MONTHLY, // "once", "weekly", "monthly", "yearly"
    val dueDayOfMonth: Int? = null, // 1..31 for monthly schedules to preserve anchor day across short months
    val nextDueDate: String, // ISO YYYY-MM-DD
    val remindDaysBefore: String = "3,1,0", // Comma-separated day offsets before due date
    val snoozedUntil: String? = null, // ISO YYYY-MM-DD
    val lastNotifiedDate: String? = null, // ISO YYYY-MM-DD
    val lastPaidDate: String? = null, // ISO YYYY-MM-DD
    val isActive: Boolean = true,
    val note: String? = null,
    val createdAt: String,
) {
    companion object {
        const val FREQUENCY_ONCE = "once"
        const val FREQUENCY_WEEKLY = "weekly"
        const val FREQUENCY_MONTHLY = "monthly"
        const val FREQUENCY_YEARLY = "yearly"
    }
}

/**
 * Parses comma-separated reminder day offsets (e.g., "3,1,0") into sorted unique non-negative ints.
 */
fun parseReminderOffsets(raw: String?): List<Int> {
    if (raw.isNullOrBlank()) return listOf(0)
    val parsed = raw.split(',')
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it >= 0 }
        .distinct()
        .sortedDescending()
    return parsed.ifEmpty { listOf(0) }
}

/**
 * Advances a payment reminder due date according to its frequency, clamping to month-end
 * when [dueDayOfMonth] is 29, 30, or 31 (so e.g. Jan 31 -> Feb 28/29 -> Mar 31).
 */
fun advancePaymentReminderDueDate(
    currentDueDate: String,
    frequency: String,
    dueDayOfMonth: Int? = null,
): String {
    val date = runCatching { java.time.LocalDate.parse(currentDueDate) }.getOrNull()
        ?: java.time.LocalDate.now()
    val next = when (frequency.lowercase()) {
        PaymentReminder.FREQUENCY_WEEKLY -> date.plusWeeks(1)
        PaymentReminder.FREQUENCY_YEARLY -> date.plusYears(1)
        PaymentReminder.FREQUENCY_MONTHLY -> {
            val nextMonth = date.plusMonths(1)
            val anchorDay = (dueDayOfMonth ?: date.dayOfMonth).coerceIn(1, 31)
            val clampedDay = anchorDay.coerceAtMost(nextMonth.lengthOfMonth())
            nextMonth.withDayOfMonth(clampedDay)
        }
        else -> date
    }
    return next.toString()
}





