package com.moneymanagement.app.ui.common

import com.moneymanagement.app.data.Account
import com.moneymanagement.app.data.BucketHealthStatus
import com.moneymanagement.app.data.BucketRole
import com.moneymanagement.app.data.BucketStatus
import com.moneymanagement.app.data.BudgetFramework
import com.moneymanagement.app.data.BudgetStatusRow
import com.moneymanagement.app.data.Calculations
import com.moneymanagement.app.data.FrameworkBucket
import com.moneymanagement.app.data.FrameworkMonthlySnapshot
import com.moneymanagement.app.data.IncomeBasisResult
import com.moneymanagement.app.data.IncomeBasisSource
import com.moneymanagement.app.data.SafeToSpendStatus
import com.moneymanagement.app.data.SafeToSpendSummary
import com.moneymanagement.app.data.Transaction
import com.moneymanagement.app.data.TransactionRow
import com.moneymanagement.app.data.preferredDefaultAccount
import com.moneymanagement.app.sms.SmsParser
import com.moneymanagement.app.ui.dashboard.buildBudgetWatchItems
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormattingAndDashboardTest {

    @Test
    fun testFormatMoneyWithSymbolPositive() {
        val result = formatMoneyWithSymbol(53974.80, 2)
        assertEquals("₹ 53,974.80", result)
    }

    @Test
    fun testFormatMoneyWithSymbolNegative() {
        val result = formatMoneyWithSymbol(-53974.80, 2)
        assertEquals("-₹ 53,974.80", result)
    }

    @Test
    fun testFormatSignedMoneyWithSymbol() {
        assertEquals("+₹ 152,917.00", formatSignedMoneyWithSymbol(152917.0, 2))
        assertEquals("-₹ 207,659.00", formatSignedMoneyWithSymbol(-207659.0, 2))
        assertEquals("₹ 0.00", formatSignedMoneyWithSymbol(0.0, 2))
    }

    @Test
    fun testDeficitBalanceCalculation() {
        val account = Account(id = 1L, name = "Bank Account", type = "bank", initialBalance = 0.0, createdAt = "2026-08-01T00:00:00Z")
        val txns = listOf(
            TransactionRow(
                txn = Transaction(id = 1, accountId = 1, toAccountId = null, categoryId = 1, type = "income", amount = 152917.0, note = "Income", txnDate = "2026-08-01", createdAt = "2026-08-01T10:00:00Z"),
                categoryName = "Salary",
                accountName = "Bank Account",
                toAccountName = null,
            ),
            TransactionRow(
                txn = Transaction(id = 2, accountId = 1, toAccountId = null, categoryId = 2, type = "expense", amount = 207659.0, note = "Bills and Shopping", txnDate = "2026-08-05", createdAt = "2026-08-05T10:00:00Z"),
                categoryName = "Bills",
                accountName = "Bank Account",
                toAccountName = null,
            )
        )

        val balance = Calculations.accountBalance(account, txns)
        assertEquals(-54742.0, balance, 0.001)

        val (income, expense) = Calculations.monthSummary(txns, 2026, 8)
        assertEquals(152917.0, income, 0.001)
        assertEquals(207659.0, expense, 0.001)

        val netSavings = income - expense
        val isDeficit = expense > income
        assertEquals(-54742.0, netSavings, 0.001)
        assertTrue(isDeficit)

        // Verify formatting of negative balance
        assertEquals("-₹ 54,742.00", formatMoneyWithSymbol(balance, 2))
    }

    @Test
    fun testDisambiguateCreditSmsWithTxnWords() {
        val body = "Your A/c ending 1234 is credited with INR 5,000.00 on 10-Aug for UPI txn of refund from Store"
        val parsed = SmsParser.parse("AD-HDFCBK", body)
        assertTrue(parsed.isFinancial)
        assertEquals("income", parsed.type)
        assertEquals(5000.0, parsed.amount, 0.001)
    }

    @Test
    fun testDisambiguateDebitSmsWithCreditWords() {
        val body = "Your A/c ending 1234 is debited by INR 1,500.00 on 10-Aug for credit card bill payment"
        val parsed = SmsParser.parse("AD-HDFCBK", body)
        assertTrue(parsed.isFinancial)
        assertEquals("expense", parsed.type)
        assertEquals(1500.0, parsed.amount, 0.001)
    }

    @Test
    fun testAccountBalanceWithNegativeAmountHandling() {
        val account = Account(id = 1L, name = "Bank Account", type = "bank", initialBalance = 10000.0, createdAt = "2026-08-01T00:00:00Z")
        val txns = listOf(
            TransactionRow(
                txn = Transaction(id = 1, accountId = 1, toAccountId = null, categoryId = 1, type = "expense", amount = -2500.0, note = "Expense with negative amount", txnDate = "2026-08-02", createdAt = "2026-08-02T10:00:00Z"),
                categoryName = "Food",
                accountName = "Bank Account",
                toAccountName = null,
            )
        )

        val balance = Calculations.accountBalance(account, txns)
        // Should subtract 2500, resulting in 7500, not add 2500
        assertEquals(7500.0, balance, 0.001)

        val (income, expense) = Calculations.monthSummary(txns, 2026, 8)
        assertEquals(0.0, income, 0.001)
        assertEquals(2500.0, expense, 0.001)
    }

    @Test
    fun testPreferredDefaultAccountPrefersBankOverCash() {
        val cash = Account(id = 1L, name = "Cash", type = "cash", initialBalance = 0.0, createdAt = "2026-08-01T00:00:00Z")
        val customBank = Account(id = 2L, name = "HDFC Salary", type = "bank", initialBalance = 0.0, createdAt = "2026-08-01T00:00:00Z")
        val bankNamed = Account(id = 3L, name = "Main Bank", type = "other", initialBalance = 0.0, createdAt = "2026-08-01T00:00:00Z")
        val wallet = Account(id = 4L, name = "Paytm", type = "wallet", initialBalance = 0.0, createdAt = "2026-08-01T00:00:00Z")

        assertEquals(customBank.id, preferredDefaultAccount(listOf(cash, customBank))?.id)
        assertEquals(bankNamed.id, preferredDefaultAccount(listOf(cash, bankNamed))?.id)
        assertEquals(cash.id, preferredDefaultAccount(listOf(cash, wallet))?.id)
        assertNull(preferredDefaultAccount(emptyList()))
    }

    @Test
    fun testResolveTransactionSourceLabelAndJoinDisplayPartsNeverLeaveDanglingDot() {
        val baseCardTxn = Transaction(
            id = 1L,
            accountId = null,
            toAccountId = null,
            categoryId = 1L,
            creditCardId = 8L,
            type = "expense",
            amount = 1690.0,
            note = "ASSPL",
            txnDate = "2026-12-11T09:07:14",
            createdAt = "2026-12-11T09:07:14",
            tags = Transaction.TAG_CREDIT_CARD,
        )
        val rowWithCard = TransactionRow(
            txn = baseCardTxn,
            categoryName = "Shopping",
            accountName = null,
            toAccountName = null,
            creditCardName = "HDFC Card 8348",
        )
        val cardSource = resolveTransactionSourceLabel(
            row = rowWithCard,
            localizedAccountName = { it },
            cardPaymentSubtitleFormatter = { acc, card -> "$acc -> $card" },
            fallbackAccountLabel = "Account",
            fallbackCardLabel = "Credit Card",
        )
        assertEquals("HDFC Card 8348", cardSource)
        assertEquals("Today · HDFC Card 8348", joinDisplayParts("Today", cardSource))

        // Deleted / unlinked transaction with no account, card, or tag should return null and never emit "Today · "
        val plainNoSource = TransactionRow(
            txn = baseCardTxn.copy(creditCardId = null, tags = ""),
            categoryName = "Health",
            accountName = null,
            toAccountName = null,
            creditCardName = null,
        )
        val nullSource = resolveTransactionSourceLabel(
            row = plainNoSource,
            localizedAccountName = { it },
            cardPaymentSubtitleFormatter = { acc, card -> "$acc -> $card" },
            fallbackAccountLabel = "Account",
            fallbackCardLabel = "Credit Card",
        )
        assertNull(nullSource)
        assertEquals("Today", joinDisplayParts("Today", nullSource))

        // Orphaned credit-card-tagged txn after card deletion falls back cleanly to "Credit Card"
        val orphanCardTxn = TransactionRow(
            txn = baseCardTxn.copy(creditCardId = null, tags = Transaction.TAG_CREDIT_CARD),
            categoryName = "Shopping",
            accountName = null,
            toAccountName = null,
            creditCardName = null,
        )
        val orphanSource = resolveTransactionSourceLabel(
            row = orphanCardTxn,
            localizedAccountName = { it },
            cardPaymentSubtitleFormatter = { acc, card -> "$acc -> $card" },
            fallbackAccountLabel = "Account",
            fallbackCardLabel = "Credit Card",
        )
        assertEquals("Credit Card", orphanSource)
        assertEquals("Today · Credit Card", joinDisplayParts("Today", orphanSource))
    }

    @Test
    fun testBuildBudgetWatchItemsRespectsSpendableFrameworkPillarsAndIgnoresProtectedFulfilledGoals() {
        val fw = BudgetFramework(id = "vedic", name = "Vedic", description = "", isBuiltIn = true, createdAt = "2026-12-01")
        val arthaBucket = FrameworkBucket(id = 1L, frameworkId = "vedic", bucketKey = "artha", name = "Artha", subtitle = "", targetPercent = 30.0, role = BucketRole.WEALTH_SAVINGS.wireValue, colorHex = "#10B981", sortOrder = 1)
        val kamaBucket = FrameworkBucket(id = 2L, frameworkId = "vedic", bucketKey = "kama", name = "Kama", subtitle = "", targetPercent = 20.0, role = BucketRole.DISCRETIONARY.wireValue, colorHex = "#F59E0B", sortOrder = 2)

        val incomeBasis = IncomeBasisResult(
            amount = 31_115.0,
            source = IncomeBasisSource.ACTUAL_MONTH_INCOME,
            actualMonthIncome = 31_115.0,
            expectedRecurringIncome = 0.0,
            trailingThreeMonthAverage = 0.0,
        )
        val safeSummary = SafeToSpendSummary(
            effectiveMonthlyIncome = 31_115.0,
            incomeBasisSource = IncomeBasisSource.ACTUAL_MONTH_INCOME,
            spendableMonthlyPool = 20_225.0,
            protectedTargetAmount = 10_890.0,
            spentFromSpendable = 6_158.0,
            unmappedExpenseAmount = 0.0,
            upcomingRecurringBills = 0.0,
            unpaidCreditCardBillsDue = 0.0,
            frameworkRemaining = 14_067.0,
            liquidAccountsBalance = 20_000.0,
            liquidityAvailableAfterBills = 20_000.0,
            effectiveMonthlySafeToSpend = 14_067.0,
            dailySafeToSpend = 670.0,
            discretionaryRemaining = 1_905.0,
            discretionaryDailySafeToSpend = 191.0,
            daysRemainingInMonth = 21,
            isLiquidityConstrained = false,
            status = SafeToSpendStatus.COMFORTABLE,
        )

        val arthaStatus = BucketStatus(
            bucket = arthaBucket,
            role = BucketRole.WEALTH_SAVINGS,
            targetAmount = 9334.0,
            trackedSpendAmount = 10000.0,
            retainedSurplusAmount = 0.0,
            actualAmount = 10000.0,
            upcomingCommittedAmount = 0.0,
            remainingAmount = 0.0,
            actualPercentOfIncome = 32.1,
            utilizationRatio = 1.07,
            mappedCategories = emptyList(),
            health = BucketHealthStatus.FULFILLED,
        )
        val kamaHealthy = BucketStatus(
            bucket = kamaBucket,
            role = BucketRole.DISCRETIONARY,
            targetAmount = 6223.0,
            trackedSpendAmount = 4318.0,
            retainedSurplusAmount = 0.0,
            actualAmount = 4318.0,
            upcomingCommittedAmount = 0.0,
            remainingAmount = 1905.0,
            actualPercentOfIncome = 13.8,
            utilizationRatio = 0.69,
            mappedCategories = emptyList(),
            health = BucketHealthStatus.ON_TRACK,
        )

        // Scenario 1: Artha 107% fulfilled (protected), Kama 69% (4318 / 6223), no category limit -> zero warnings!
        val healthySnapshot = FrameworkMonthlySnapshot(
            framework = fw,
            year = 2026,
            month = 12,
            incomeBasis = incomeBasis,
            bucketStatuses = listOf(arthaStatus, kamaHealthy),
            unmappedCategories = emptyList(),
            unmappedExpenseAmount = 0.0,
            safeToSpend = safeSummary,
        )
        assertTrue(buildBudgetWatchItems(listOf(BudgetStatusRow(3L, "Shopping", 4318.0, null)), healthySnapshot).isEmpty())

        // Scenario 2: Kama reaches 84% (5227 / 6223) + custom category cap hit 90% -> both surfaced sorted by ratio desc
        val warningSnapshot = healthySnapshot.copy(
            bucketStatuses = listOf(
                arthaStatus,
                kamaHealthy.copy(
                    trackedSpendAmount = 5227.0,
                    actualAmount = 5227.0,
                    remainingAmount = 996.0,
                    utilizationRatio = 0.84,
                    health = BucketHealthStatus.NEAR_LIMIT,
                ),
            ),
        )
        val items = buildBudgetWatchItems(
            listOf(BudgetStatusRow(4L, "Coffee", 900.0, 1000.0)),
            warningSnapshot,
        )
        assertEquals(2, items.size)
        assertEquals("cat-4", items[0].key)
        assertEquals("pillar-vedic-2", items[1].key)
        assertTrue(items[1].isPillar)
        assertEquals(6223.0, items[1].limit, 0.001)
    }
}
