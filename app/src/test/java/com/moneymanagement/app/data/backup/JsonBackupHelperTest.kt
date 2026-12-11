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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonBackupHelperTest {

    @Test
    fun exportAndParseV5RoundTripsCreditCardsNullableAccountAndFullEntities() {
        val accounts = listOf(
            Account(id = 1L, name = "Bank Account", type = "bank", initialBalance = 50_000.0, createdAt = "2026-12-01T10:00:00"),
        )
        val categories = listOf(
            Category(id = 2L, name = "Shopping", type = "expense", monthlyBudget = 15_000.0, createdAt = "2026-12-01T10:00:00"),
        )
        val creditCards = listOf(
            CreditCard(
                id = 7L,
                cardName = "Tata neu",
                bankName = "HDFC",
                lastFourDigits = "8378",
                creditLimit = 150_000.0,
                currentBalance = 54_023.0,
                totalDue = 12_000.0,
                minDue = 600.0,
                dueDate = "2026-12-25",
                isPaid = false,
                billingCycleDay = 12,
                colorHex = "#7C3AED",
                linkedAccountId = 1L,
                createdAt = "2026-12-01T10:00:00",
            ),
        )
        val transactions = listOf(
            Transaction(
                id = 10L,
                accountId = null,
                toAccountId = null,
                categoryId = 2L,
                creditCardId = 7L,
                type = "expense",
                amount = 2_499.0,
                note = "Amazon order",
                txnDate = "2026-12-06",
                createdAt = "2026-12-06T11:00:00",
                tags = "Credit Card",
            ),
        )
        val debts = listOf(
            Debt(
                id = 3L,
                name = "Tata neu",
                debtType = "credit_card",
                balance = 54_023.0,
                interestRateApr = 42.0,
                minPayment = 600.0,
                linkedCreditCardId = 7L,
                colorHex = "#EF4444",
                createdAt = "2026-12-01T10:00:00",
                updatedAt = "2026-12-06T10:00:00",
            ),
        )
        val recurring = listOf(
            RecurringTransaction(
                id = 4L,
                accountId = 1L,
                toAccountId = null,
                categoryId = 2L,
                type = "expense",
                amount = 649.0,
                frequency = "monthly",
                startDate = "2026-12-01",
                nextDueDate = "2027-01-01",
                note = "Streaming",
                autoApply = true,
                isActive = true,
                createdAt = "2026-12-01T10:00:00",
            ),
            RecurringTransaction(
                id = 5L,
                accountId = null,
                toAccountId = null,
                creditCardId = 7L,
                categoryId = 2L,
                type = "expense",
                amount = 4_250.0,
                frequency = "monthly",
                scheduleKind = RecurringTransaction.SCHEDULE_KIND_EMI,
                totalInstallments = 12,
                completedInstallments = 4,
                principalAmount = 48_000.0,
                interestRateApr = 12.0,
                startDate = "2026-08-15",
                nextDueDate = "2026-12-15",
                note = "Laptop EMI",
                autoApply = true,
                isActive = true,
                blocksCardLimit = true,
                createdAt = "2026-08-15T10:00:00",
            ),
        )
        val goals = listOf(
            SavingsGoal(
                id = 5L,
                name = "Emergency Vacation",
                targetAmount = 100_000.0,
                currentAmount = 25_000.0,
                targetDate = "2027-06-01",
                colorHex = "#3B82F6",
                createdAt = "2026-12-01T10:00:00",
            ),
        )

        val json = JsonBackupHelper.exportToJson(
            accounts = accounts,
            categories = categories,
            transactions = transactions,
            creditCards = creditCards,
            debts = debts,
            recurringTransactions = recurring,
            savingsGoals = goals,
        )
        val parsed = JsonBackupHelper.parseFromJson(json)

        assertEquals(7, parsed.version)
        assertEquals(1, parsed.creditCards.size)
        val restoredCard = parsed.creditCards[0]
        assertEquals("Tata neu", restoredCard.cardName)
        assertEquals("HDFC", restoredCard.bankName)
        assertEquals("8378", restoredCard.lastFourDigits)
        assertEquals(150_000.0, restoredCard.creditLimit, 0.001)
        assertEquals(54_023.0, restoredCard.currentBalance, 0.001)
        assertEquals(12_000.0, restoredCard.totalDue, 0.001)
        assertEquals(600.0, restoredCard.minDue, 0.001)
        assertEquals("2026-12-25", restoredCard.dueDate)
        assertFalse(restoredCard.isPaid)
        assertEquals(12, restoredCard.billingCycleDay)
        assertEquals(1L, restoredCard.linkedAccountId)

        assertEquals(1, parsed.transactions.size)
        val restoredTxn = parsed.transactions[0]
        assertNull(restoredTxn.accountId)
        assertEquals(7L, restoredTxn.creditCardId)
        assertEquals("Credit Card", restoredTxn.tags)

        assertEquals(1, parsed.debts.size)
        assertEquals(7L, parsed.debts[0].linkedCreditCardId)
        assertEquals(2, parsed.recurringTransactions.size)
        val restoredStandard = parsed.recurringTransactions[0]
        assertEquals(1L, restoredStandard.accountId)
        assertNull(restoredStandard.creditCardId)
        assertEquals(RecurringTransaction.SCHEDULE_KIND_STANDARD, restoredStandard.scheduleKind)
        assertFalse(restoredStandard.blocksCardLimit)
        val restoredEmi = parsed.recurringTransactions[1]
        assertNull(restoredEmi.accountId)
        assertEquals(7L, restoredEmi.creditCardId)
        assertEquals(RecurringTransaction.SCHEDULE_KIND_EMI, restoredEmi.scheduleKind)
        assertEquals(12, restoredEmi.totalInstallments)
        assertEquals(4, restoredEmi.completedInstallments)
        assertEquals(48_000.0, restoredEmi.principalAmount ?: 0.0, 0.001)
        assertEquals(12.0, restoredEmi.interestRateApr ?: 0.0, 0.001)
        assertTrue(restoredEmi.blocksCardLimit)
        assertEquals(1, parsed.savingsGoals.size)
    }

    @Test
    fun parseLegacyV4BackupWithoutCreditCardsRemainsCompatible() {
        val legacyJson = """
            {
              "version": 4,
              "exportedAt": "2026-10-01T10:00:00",
              "accounts": [
                { "id": 1, "name": "Bank Account", "type": "bank", "initialBalance": 10000.0, "createdAt": "2026-10-01T10:00:00" }
              ],
              "categories": [
                { "id": 1, "name": "Food", "type": "expense", "monthlyBudget": null, "createdAt": "2026-10-01T10:00:00" }
              ],
              "transactions": [
                { "id": 1, "accountId": 1, "toAccountId": null, "categoryId": 1, "type": "expense", "amount": 250.0, "note": "Lunch", "txnDate": "2026-10-01", "createdAt": "2026-10-01T12:00:00" }
              ]
            }
        """.trimIndent()

        val parsed = JsonBackupHelper.parseFromJson(legacyJson)
        assertEquals(4, parsed.version)
        assertTrue(parsed.creditCards.isEmpty())
        assertTrue(parsed.debts.isEmpty())
        assertTrue(parsed.recurringTransactions.isEmpty())
        assertTrue(parsed.savingsGoals.isEmpty())
        assertEquals(1, parsed.transactions.size)
        assertEquals(1L, parsed.transactions[0].accountId)
        assertNull(parsed.transactions[0].creditCardId)
    }

    @Test
    fun exportAndParseV7RoundTripsFrameworkAndSmsSettingsAndNormalizesZeroIds() {
        val accounts = listOf(
            Account(id = 1L, name = "Bank Account", type = "bank", initialBalance = 10_000.0, createdAt = "2026-12-01T10:00:00"),
        )
        val categories = listOf(
            Category(id = 3L, name = "Shopping", type = "expense", monthlyBudget = null, createdAt = "2026-12-01T10:00:00"),
        )
        val fwSettings = BackupFrameworkSettings(
            activeFrameworkId = "vedic",
            isFrameworkConfigured = true,
            monthlyIncomeOverride = 31_114.0,
            safeToSpendCapByLiquidity = false,
            safeToSpendIncludeBills = false,
            countUnspentAsWealthBucket = false,
        )

        val exported = JsonBackupHelper.exportToJson(
            accounts = accounts,
            categories = categories,
            transactions = emptyList(),
            frameworkSettings = fwSettings,
            smsTrackingEnabled = true,
            autoApproveSms = false,
        )
        val parsed = JsonBackupHelper.parseFromJson(exported)
        assertEquals(7, parsed.version)
        assertEquals(fwSettings, parsed.frameworkSettings)
        assertEquals(true, parsed.smsTrackingEnabled)
        assertEquals(false, parsed.autoApproveSms)

        // Zero / negative optional foreign keys in dirty JSON must normalize to null
        val zeroFkJson = """
            {
              "version": 6,
              "exportedAt": "2026-12-11T10:00:00",
              "accounts": [],
              "categories": [],
              "transactions": [
                { "id": 10, "accountId": 0, "toAccountId": -1, "categoryId": 0, "creditCardId": 0, "type": "expense", "amount": 500.0, "txnDate": "2026-12-11" }
              ],
              "paymentReminders": [
                { "id": 11, "title": "Bill", "accountId": 0, "creditCardId": -2, "categoryId": 0, "nextDueDate": "2026-12-20" }
              ]
            }
        """.trimIndent()
        val parsedZero = JsonBackupHelper.parseFromJson(zeroFkJson)
        assertNull(parsedZero.transactions[0].accountId)
        assertNull(parsedZero.transactions[0].toAccountId)
        assertNull(parsedZero.transactions[0].categoryId)
        assertNull(parsedZero.transactions[0].creditCardId)
        assertNull(parsedZero.paymentReminders[0].accountId)
        assertNull(parsedZero.paymentReminders[0].creditCardId)
        assertNull(parsedZero.paymentReminders[0].categoryId)
    }

    @Test
    fun backupRestoreSanitizerStripsLegacySeededPlaceholdersAndRecoversOrphanCardLinks() {
        val hdfcCard = CreditCard(
            id = 5L,
            cardName = "Millennia",
            bankName = "HDFC Bank",
            lastFourDigits = "8348",
            creditLimit = 100_000.0,
            currentBalance = 1690.0,
            createdAt = "2026-12-01T10:00:00",
        )
        val rawV6 = DatabaseBackup(
            version = 6,
            exportedAt = "2026-12-11T10:00:00",
            accounts = listOf(
                Account(id = 1L, name = "Bank Account", type = "bank", initialBalance = 20_000.0, createdAt = "2026-12-01T10:00:00"),
            ),
            categories = listOf(
                Category(id = 1L, name = "Shopping", type = "expense", monthlyBudget = 3000.0, createdAt = "2026-12-01T10:00:00"),
                Category(id = 2L, name = "Food", type = "expense", monthlyBudget = 8500.0, createdAt = "2026-12-01T10:00:00"), // user-customized
            ),
            transactions = listOf(
                // Orphaned card transaction (creditCardId missing / invalid, tagged Credit Card)
                Transaction(
                    id = 101L,
                    accountId = null,
                    toAccountId = null,
                    categoryId = 1L,
                    creditCardId = null,
                    type = "expense",
                    amount = 1690.0,
                    note = "ASSPL Card 8348",
                    txnDate = "2026-12-11T09:07:14",
                    createdAt = "2026-12-11T09:08:00",
                    tags = Transaction.TAG_CREDIT_CARD,
                ),
                // Transaction pointing at deleted account/category
                Transaction(
                    id = 102L,
                    accountId = 999L,
                    toAccountId = 888L,
                    categoryId = 777L,
                    creditCardId = 999L,
                    type = "expense",
                    amount = 200.0,
                    note = "Coffee",
                    txnDate = "2026-12-11",
                    createdAt = "2026-12-11T10:00:00",
                ),
            ),
            emergencyFunds = listOf(
                EmergencyFundAllocation(
                    id = 1L,
                    name = "Savings",
                    amount = 10_000.0,
                    linkedAccountId = 999L,
                    createdAt = "2026-12-01",
                    updatedAt = "2026-12-01",
                ),
            ),
            budgetFrameworks = listOf(
                BudgetFramework(id = "vedic", name = "Vedic", description = "", isBuiltIn = true, createdAt = "2026-12-01"),
            ),
            frameworkBuckets = listOf(
                FrameworkBucket(id = 10L, frameworkId = "vedic", bucketKey = "kama", name = "Kama", subtitle = "", targetPercent = 20.0, role = "DISCRETIONARY", colorHex = "#F59E0B", sortOrder = 1),
                FrameworkBucket(id = 11L, frameworkId = "deleted_fw", bucketKey = "x", name = "X", subtitle = "", targetPercent = 10.0, role = "DISCRETIONARY", colorHex = "#000000", sortOrder = 2),
            ),
            categoryBucketMappings = listOf(
                CategoryBucketMapping(frameworkId = "vedic", categoryId = 1L, bucketId = 10L),
                CategoryBucketMapping(frameworkId = "vedic", categoryId = 999L, bucketId = 10L),
                CategoryBucketMapping(frameworkId = "deleted_fw", categoryId = 1L, bucketId = 11L),
            ),
            creditCards = listOf(hdfcCard),
            debts = listOf(
                Debt(id = 1L, name = "Old Card Debt", balance = 5000.0, linkedCreditCardId = 999L, createdAt = "2026-12-01", updatedAt = "2026-12-01"),
            ),
            recurringTransactions = listOf(
                RecurringTransaction(
                    id = 1L,
                    accountId = 999L,
                    creditCardId = null,
                    categoryId = 1L,
                    type = "expense",
                    amount = 100.0,
                    frequency = "monthly",
                    startDate = "2026-12-01",
                    nextDueDate = "2027-01-01",
                    isActive = true,
                    createdAt = "2026-12-01",
                ),
            ),
            paymentReminders = listOf(
                PaymentReminder(id = 1L, title = "Bill", accountId = 999L, creditCardId = 5L, categoryId = 999L, nextDueDate = "2026-12-20"),
            ),
        )

        val sanitized = BackupRestoreSanitizer.sanitize(rawV6)
        // Legacy 3000.0 placeholder on Shopping cleared; custom 8500.0 on Food kept
        assertNull(sanitized.categories.first { it.id == 1L }.monthlyBudget)
        assertEquals(8500.0, sanitized.categories.first { it.id == 2L }.monthlyBudget!!, 0.001)

        // Orphaned credit card txn re-linked to HDFC card 5L
        assertEquals(5L, sanitized.transactions.first { it.id == 101L }.creditCardId)
        // Dangling FKs nulled out safely
        val txn102 = sanitized.transactions.first { it.id == 102L }
        assertNull(txn102.accountId)
        assertNull(txn102.toAccountId)
        assertNull(txn102.categoryId)
        assertNull(txn102.creditCardId)

        assertNull(sanitized.emergencyFunds[0].linkedAccountId)
        assertNull(sanitized.debts[0].linkedCreditCardId)
        assertEquals(1, sanitized.frameworkBuckets.size)
        assertEquals(1, sanitized.categoryBucketMappings.size)
        assertFalse(sanitized.recurringTransactions[0].isActive)
        assertNull(sanitized.recurringTransactions[0].accountId)
        assertNull(sanitized.paymentReminders[0].accountId)
        assertEquals(5L, sanitized.paymentReminders[0].creditCardId)
        assertNull(sanitized.paymentReminders[0].categoryId)

        // v7 backup keeps deliberate 3000.0 category budget intact
        val v7Keep = BackupRestoreSanitizer.sanitize(rawV6.copy(version = 7))
        assertEquals(3000.0, v7Keep.categories.first { it.id == 1L }.monthlyBudget!!, 0.001)
    }
}
