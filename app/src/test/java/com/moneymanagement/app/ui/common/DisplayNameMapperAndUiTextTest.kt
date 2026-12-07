package com.moneymanagement.app.ui.common

import com.moneymanagement.app.R
import com.moneymanagement.app.data.BudgetFramework
import com.moneymanagement.app.data.FrameworkBucket
import com.moneymanagement.app.data.FrameworkEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DisplayNameMapperAndUiTextTest {

    @Test
    fun accountUiTextMapsSeedAccountsAndPreservesCustomNames() {
        assertEquals(UiText.Res(R.string.seed_account_bank), DisplayNameMapper.accountUiText("Bank Account"))
        assertEquals(UiText.Res(R.string.seed_account_bank), DisplayNameMapper.accountUiText("  bank account "))
        assertEquals(UiText.Res(R.string.seed_account_cash), DisplayNameMapper.accountUiText("Cash"))
        assertEquals(UiText.Res(R.string.seed_account_default), DisplayNameMapper.accountUiText("Default"))
        assertEquals(UiText.Plain("HDFC Savings"), DisplayNameMapper.accountUiText("HDFC Savings"))
    }

    @Test
    fun categoryAndTagUiTextMapBuiltInsAndPreserveCustomEntries() {
        assertEquals(UiText.Res(R.string.seed_cat_food), DisplayNameMapper.categoryUiText("Food"))
        assertEquals(UiText.Res(R.string.seed_cat_investments), DisplayNameMapper.categoryUiText("Investments & SIP"))
        assertEquals(UiText.Res(R.string.seed_cat_charity), DisplayNameMapper.categoryUiText("Charity / Dāna"))
        assertEquals(UiText.Res(R.string.seed_cat_debt), DisplayNameMapper.categoryUiText("Debt"))
        assertEquals(UiText.Res(R.string.seed_cat_debt), DisplayNameMapper.categoryUiText("  debt "))
        assertEquals(UiText.Plain("Pet Care"), DisplayNameMapper.categoryUiText("Pet Care"))

        assertEquals(UiText.Res(R.string.tag_debt), DisplayNameMapper.tagUiText("debt"))
        assertEquals(UiText.Res(R.string.tag_debt), DisplayNameMapper.tagUiText(" DEBT "))
        assertEquals(UiText.Plain("travel"), DisplayNameMapper.tagUiText("travel"))
    }

    @Test
    fun frameworkAndBucketUiTextMapBuiltInsAndPreserveCustomFrameworks() {
        val vedic = BudgetFramework(
            id = FrameworkEngine.FRAMEWORK_VEDIC_ID,
            name = "Vedic Wealth (5-Bucket)",
            description = "Ancient model",
            isBuiltIn = true,
            createdAt = "2026-01-01",
        )
        val modern = BudgetFramework(
            id = FrameworkEngine.FRAMEWORK_50_30_20_ID,
            name = "50 / 30 / 20 Rule",
            description = "Modern rule",
            isBuiltIn = true,
            createdAt = "2026-01-01",
        )
        val custom = BudgetFramework(
            id = "custom_123",
            name = "Aggressive FIRE",
            description = "Custom plan",
            isBuiltIn = false,
            createdAt = "2026-01-01",
        )

        assertEquals(UiText.Res(R.string.framework_vedic_name), DisplayNameMapper.frameworkNameUiText(vedic))
        assertEquals(UiText.Res(R.string.framework_modern_name), DisplayNameMapper.frameworkNameUiText(modern))
        assertEquals(UiText.Plain("Aggressive FIRE"), DisplayNameMapper.frameworkNameUiText(custom))

        val vedicBucket = FrameworkBucket(
            id = 1,
            frameworkId = FrameworkEngine.FRAMEWORK_VEDIC_ID,
            bucketKey = "swajana",
            name = "Swajana",
            subtitle = "Essentials",
            targetPercent = 50.0,
            role = "ESSENTIAL",
            colorHex = "#3B82F6",
        )
        val customBucketWithSameKey = FrameworkBucket(
            id = 2,
            frameworkId = "custom_123",
            bucketKey = "swajana",
            name = "My Essentials",
            subtitle = "Household",
            targetPercent = 40.0,
            role = "ESSENTIAL",
            colorHex = "#3B82F6",
        )

        assertEquals(UiText.Res(R.string.bucket_swajana_name), DisplayNameMapper.bucketNameUiText(vedicBucket))
        assertEquals(UiText.Res(R.string.bucket_swajana_subtitle), DisplayNameMapper.bucketSubtitleUiText(vedicBucket))
        assertEquals(UiText.Plain("My Essentials"), DisplayNameMapper.bucketNameUiText(customBucketWithSameKey))
        assertEquals(UiText.Plain("Household"), DisplayNameMapper.bucketSubtitleUiText(customBucketWithSameKey))
    }

    @Test
    fun typeResourceMappingsReturnExpectedResourcesAndFallbacks() {
        assertEquals(R.string.type_income, DisplayNameMapper.transactionTypeRes("income"))
        assertEquals(R.string.type_expense, DisplayNameMapper.transactionTypeRes("EXPENSE"))
        assertEquals(R.string.type_other, DisplayNameMapper.transactionTypeRes("unknown"))

        assertEquals(R.string.account_type_bank, DisplayNameMapper.accountTypeRes("bank"))
        assertEquals(R.string.account_type_card, DisplayNameMapper.accountTypeRes("card"))
        assertEquals(R.string.account_type_other, DisplayNameMapper.accountTypeRes("crypto"))

        assertEquals(R.string.freq_daily, DisplayNameMapper.frequencyRes("daily"))
        assertEquals(R.string.freq_monthly, DisplayNameMapper.frequencyRes("monthly"))

        assertEquals(R.string.debt_type_credit_card, DisplayNameMapper.debtTypeRes("credit_card"))
        assertEquals(R.string.debt_type_other, DisplayNameMapper.debtTypeRes("other"))

        assertEquals(R.string.storage_liquid_fund, DisplayNameMapper.storageTypeRes("liquid_fund"))
        assertEquals(R.string.storage_other, DisplayNameMapper.storageTypeRes("unknown"))
    }

    @Test
    fun uiTextStructuralEqualityHandlesNestedArgs() {
        val nested1 = UiText.Res(R.string.billing_unavail_network, UiText.Res(R.string.billing_plan_lifetime))
        val nested2 = UiText.Res(R.string.billing_unavail_network, UiText.Res(R.string.billing_plan_lifetime))
        val nestedDiff = UiText.Res(R.string.billing_unavail_network, UiText.Res(R.string.billing_plan_annual))

        assertEquals(nested1, nested2)
        assertEquals(nested1.hashCode(), nested2.hashCode())
        assertNotEquals(nested1, nestedDiff)
    }
}
