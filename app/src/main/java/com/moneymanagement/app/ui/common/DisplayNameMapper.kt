package com.moneymanagement.app.ui.common

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.moneymanagement.app.R
import com.moneymanagement.app.data.BudgetFramework
import com.moneymanagement.app.data.BucketRole
import com.moneymanagement.app.data.DebtPayoffStrategy
import com.moneymanagement.app.data.EmergencyHealthStatus
import com.moneymanagement.app.data.FrameworkBucket
import com.moneymanagement.app.data.FrameworkEngine
import com.moneymanagement.app.data.IncomeBasisSource
import com.moneymanagement.app.data.TimeRangePreset
import com.moneymanagement.app.data.Transaction
import java.util.Locale

/**
 * Resolves canonical database keys and built-in seed names into localized UI labels
 * without altering the stored English identifiers used by Room queries, SMS matching,
 * or CSV portability.
 */
object DisplayNameMapper {

    private val accountNameResMap: Map<String, Int> = mapOf(
        "bank account" to R.string.seed_account_bank,
        "cash" to R.string.seed_account_cash,
        "default" to R.string.seed_account_default,
    )

    private val categoryNameResMap: Map<String, Int> = mapOf(
        "salary" to R.string.seed_cat_salary,
        "other income" to R.string.seed_cat_other_income,
        "food" to R.string.seed_cat_food,
        "transport" to R.string.seed_cat_transport,
        "shopping" to R.string.seed_cat_shopping,
        "bills" to R.string.seed_cat_bills,
        "entertainment" to R.string.seed_cat_entertainment,
        "health" to R.string.seed_cat_health,
        "other" to R.string.seed_cat_other,
        "investments & sip" to R.string.seed_cat_investments,
        "learning & gifts" to R.string.seed_cat_learning,
        "charity / dāna" to R.string.seed_cat_charity,
        "debt" to R.string.seed_cat_debt,
    )

    private val builtInBucketNameResMap: Map<String, Int> = mapOf(
        "swajana" to R.string.bucket_swajana_name,
        "artha" to R.string.bucket_artha_name,
        "kama" to R.string.bucket_kama_name,
        "yashas" to R.string.bucket_yashas_name,
        "donation" to R.string.bucket_donation_name,
        "needs" to R.string.bucket_needs_name,
        "wants" to R.string.bucket_wants_name,
        "savings" to R.string.bucket_savings_name,
    )

    private val builtInBucketSubtitleResMap: Map<String, Int> = mapOf(
        "swajana" to R.string.bucket_swajana_subtitle,
        "artha" to R.string.bucket_artha_subtitle,
        "kama" to R.string.bucket_kama_subtitle,
        "yashas" to R.string.bucket_yashas_subtitle,
        "donation" to R.string.bucket_donation_subtitle,
        "needs" to R.string.bucket_needs_subtitle,
        "wants" to R.string.bucket_wants_subtitle,
        "savings" to R.string.bucket_savings_subtitle,
    )

    fun accountName(context: Context, name: String): String =
        accountUiText(name).resolve(context)

    fun accountUiText(name: String): UiText {
        val resId = accountNameResMap[name.trim().lowercase(Locale.ROOT)]
        return if (resId != null) UiText.Res(resId) else UiText.Plain(name)
    }

    fun categoryName(context: Context, name: String): String =
        categoryUiText(name).resolve(context)

    fun categoryUiText(name: String): UiText {
        val resId = categoryNameResMap[name.trim().lowercase(Locale.ROOT)]
        return if (resId != null) UiText.Res(resId) else UiText.Plain(name)
    }

    fun tagName(context: Context, tag: String): String =
        tagUiText(tag).resolve(context)

    fun tagUiText(tag: String): UiText =
        if (tag.trim().equals("debt", ignoreCase = true)) {
            UiText.Res(R.string.tag_debt)
        } else {
            UiText.Plain(tag)
        }

    fun frameworkName(context: Context, framework: BudgetFramework): String =
        frameworkNameUiText(framework).resolve(context)

    fun frameworkNameUiText(framework: BudgetFramework): UiText = when (framework.id) {
        FrameworkEngine.FRAMEWORK_VEDIC_ID -> UiText.Res(R.string.framework_vedic_name)
        FrameworkEngine.FRAMEWORK_50_30_20_ID -> UiText.Res(R.string.framework_modern_name)
        else -> UiText.Plain(framework.name)
    }

    fun frameworkDescription(context: Context, framework: BudgetFramework): String = when (framework.id) {
        FrameworkEngine.FRAMEWORK_VEDIC_ID -> context.getString(R.string.framework_vedic_desc)
        FrameworkEngine.FRAMEWORK_50_30_20_ID -> context.getString(R.string.framework_modern_desc)
        else -> framework.description
    }

    fun bucketName(context: Context, bucket: FrameworkBucket): String =
        bucketNameUiText(bucket).resolve(context)

    fun bucketNameUiText(bucket: FrameworkBucket): UiText {
        if (bucket.frameworkId == FrameworkEngine.FRAMEWORK_VEDIC_ID ||
            bucket.frameworkId == FrameworkEngine.FRAMEWORK_50_30_20_ID
        ) {
            builtInBucketNameResMap[bucket.bucketKey.lowercase(Locale.ROOT)]?.let {
                return UiText.Res(it)
            }
        }
        return UiText.Plain(bucket.name)
    }

    fun bucketSubtitle(context: Context, bucket: FrameworkBucket): String =
        bucketSubtitleUiText(bucket).resolve(context)

    fun bucketSubtitleUiText(bucket: FrameworkBucket): UiText {
        if (bucket.frameworkId == FrameworkEngine.FRAMEWORK_VEDIC_ID ||
            bucket.frameworkId == FrameworkEngine.FRAMEWORK_50_30_20_ID
        ) {
            builtInBucketSubtitleResMap[bucket.bucketKey.lowercase(Locale.ROOT)]?.let {
                return UiText.Res(it)
            }
        }
        return UiText.Plain(bucket.subtitle)
    }

    @StringRes
    fun transactionTypeRes(type: String): Int = when (type.trim().lowercase(Locale.ROOT)) {
        "income" -> R.string.type_income
        "expense" -> R.string.type_expense
        "transfer" -> R.string.type_transfer
        Transaction.TYPE_CARD_PAYMENT -> R.string.type_card_payment
        else -> R.string.type_other
    }

    @StringRes
    fun accountTypeRes(type: String): Int = when (type.trim().lowercase(Locale.ROOT)) {
        "bank" -> R.string.account_type_bank
        "cash" -> R.string.account_type_cash
        "card" -> R.string.account_type_card
        "wallet" -> R.string.account_type_wallet
        else -> R.string.account_type_other
    }

    @StringRes
    fun frequencyRes(frequency: String): Int = when (frequency.trim().lowercase(Locale.ROOT)) {
        "daily" -> R.string.freq_daily
        "weekly" -> R.string.freq_weekly
        "yearly" -> R.string.freq_yearly
        else -> R.string.freq_monthly
    }

    @StringRes
    fun debtTypeRes(debtType: String): Int = when (debtType.trim().lowercase(Locale.ROOT)) {
        "credit_card" -> R.string.debt_type_credit_card
        "personal_loan" -> R.string.debt_type_personal_loan
        "auto_loan" -> R.string.debt_type_auto_loan
        "student_loan" -> R.string.debt_type_student_loan
        "mortgage" -> R.string.debt_type_mortgage
        else -> R.string.debt_type_other
    }

    @StringRes
    fun storageTypeRes(storageType: String): Int = when (storageType.trim().lowercase(Locale.ROOT)) {
        "bank_savings" -> R.string.storage_bank_savings
        "liquid_fund" -> R.string.storage_liquid_fund
        "fixed_deposit" -> R.string.storage_fixed_deposit
        "cash" -> R.string.storage_cash
        else -> R.string.storage_other
    }

    fun accountTypeLabel(context: Context, type: String): String =
        context.getString(accountTypeRes(type))

    fun transactionTypeLabel(context: Context, type: String): String =
        context.getString(transactionTypeRes(type))

    fun frequencyLabel(context: Context, frequency: String): String =
        context.getString(frequencyRes(frequency))

    fun debtTypeLabel(context: Context, debtType: String): String =
        context.getString(debtTypeRes(debtType))

    fun storageTypeLabel(context: Context, storageType: String): String =
        context.getString(storageTypeRes(storageType))
}

@Composable
fun localizedAccountName(name: String): String {
    LocalConfiguration.current
    return DisplayNameMapper.accountName(LocalContext.current, name)
}

@Composable
fun localizedCategoryName(name: String): String {
    LocalConfiguration.current
    return DisplayNameMapper.categoryName(LocalContext.current, name)
}

@Composable
fun localizedTagName(tag: String): String {
    LocalConfiguration.current
    return DisplayNameMapper.tagName(LocalContext.current, tag)
}

@Composable
fun localizedFrameworkName(framework: BudgetFramework): String {
    LocalConfiguration.current
    return DisplayNameMapper.frameworkName(LocalContext.current, framework)
}

@Composable
fun localizedFrameworkDescription(framework: BudgetFramework): String {
    LocalConfiguration.current
    return DisplayNameMapper.frameworkDescription(LocalContext.current, framework)
}

@Composable
fun localizedBucketName(bucket: FrameworkBucket): String {
    LocalConfiguration.current
    return DisplayNameMapper.bucketName(LocalContext.current, bucket)
}

@Composable
fun localizedBucketSubtitle(bucket: FrameworkBucket): String {
    LocalConfiguration.current
    return DisplayNameMapper.bucketSubtitle(LocalContext.current, bucket)
}

@Composable
fun localizedTransactionType(type: String): String {
    LocalConfiguration.current
    return DisplayNameMapper.transactionTypeLabel(LocalContext.current, type)
}

@Composable
fun localizedAccountType(type: String): String {
    LocalConfiguration.current
    return DisplayNameMapper.accountTypeLabel(LocalContext.current, type)
}

@Composable
fun localizedFrequency(frequency: String): String {
    LocalConfiguration.current
    return DisplayNameMapper.frequencyLabel(LocalContext.current, frequency)
}

@Composable
fun localizedDebtType(debtType: String): String {
    LocalConfiguration.current
    return DisplayNameMapper.debtTypeLabel(LocalContext.current, debtType)
}

@Composable
fun localizedStorageType(storageType: String): String {
    LocalConfiguration.current
    return DisplayNameMapper.storageTypeLabel(LocalContext.current, storageType)
}

@get:StringRes
val TimeRangePreset.labelRes: Int
    get() = when (this) {
        TimeRangePreset.THIS_MONTH -> R.string.range_this_month
        TimeRangePreset.LAST_30_DAYS -> R.string.range_last_30_days
        TimeRangePreset.LAST_3_MONTHS -> R.string.range_last_3_months
        TimeRangePreset.LAST_6_MONTHS -> R.string.range_last_6_months
        TimeRangePreset.THIS_YEAR -> R.string.range_this_year
        TimeRangePreset.ALL_TIME -> R.string.range_all_time
        TimeRangePreset.CUSTOM -> R.string.range_custom
    }

@get:StringRes
val BucketRole.labelRes: Int
    get() = when (this) {
        BucketRole.ESSENTIAL -> R.string.bucket_role_essential
        BucketRole.DISCRETIONARY -> R.string.bucket_role_discretionary
        BucketRole.WEALTH_SAVINGS -> R.string.bucket_role_wealth
        BucketRole.GIVING -> R.string.bucket_role_giving
    }

@get:StringRes
val IncomeBasisSource.labelRes: Int
    get() = when (this) {
        IncomeBasisSource.CUSTOM_OVERRIDE -> R.string.income_basis_custom
        IncomeBasisSource.ACTUAL_MONTH_INCOME -> R.string.income_basis_actual
        IncomeBasisSource.RECURRING_INCOME -> R.string.income_basis_recurring
        IncomeBasisSource.RECENT_AVERAGE -> R.string.income_basis_recent_avg
        IncomeBasisSource.NONE -> R.string.income_basis_none
    }

@get:StringRes
val EmergencyHealthStatus.labelRes: Int
    get() = when (this) {
        EmergencyHealthStatus.SECURE -> R.string.ef_health_secure
        EmergencyHealthStatus.STRONG -> R.string.ef_health_strong
        EmergencyHealthStatus.BUILDING -> R.string.ef_health_building
    }

@get:StringRes
val EmergencyHealthStatus.descriptionRes: Int
    get() = when (this) {
        EmergencyHealthStatus.SECURE -> R.string.ef_health_secure_desc
        EmergencyHealthStatus.STRONG -> R.string.ef_health_strong_desc
        EmergencyHealthStatus.BUILDING -> R.string.ef_health_building_desc
    }

@get:StringRes
val DebtPayoffStrategy.labelRes: Int
    get() = when (this) {
        DebtPayoffStrategy.AVALANCHE -> R.string.debt_strategy_avalanche_label
        DebtPayoffStrategy.SNOWBALL -> R.string.debt_strategy_snowball_label
    }

@get:StringRes
val DebtPayoffStrategy.taglineRes: Int
    get() = when (this) {
        DebtPayoffStrategy.AVALANCHE -> R.string.debt_strategy_avalanche_tagline
        DebtPayoffStrategy.SNOWBALL -> R.string.debt_strategy_snowball_tagline
    }

@get:StringRes
val DebtPayoffStrategy.whatItDoesRes: Int
    get() = when (this) {
        DebtPayoffStrategy.AVALANCHE -> R.string.debt_strategy_avalanche_what
        DebtPayoffStrategy.SNOWBALL -> R.string.debt_strategy_snowball_what
    }

@get:StringRes
val DebtPayoffStrategy.whyUsefulRes: Int
    get() = when (this) {
        DebtPayoffStrategy.AVALANCHE -> R.string.debt_strategy_avalanche_why
        DebtPayoffStrategy.SNOWBALL -> R.string.debt_strategy_snowball_why
    }
