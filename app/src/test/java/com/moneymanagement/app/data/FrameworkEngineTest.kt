package com.moneymanagement.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FrameworkEngineTest {

    private val defaultCategories = listOf(
        Category(id = 1L, name = "Salary", type = "income", monthlyBudget = null, createdAt = "2026-11-01T00:00:00"),
        Category(id = 2L, name = "Food", type = "expense", monthlyBudget = 6000.0, createdAt = "2026-11-01T00:00:00"),
        Category(id = 3L, name = "Transport", type = "expense", monthlyBudget = 2000.0, createdAt = "2026-11-01T00:00:00"),
        Category(id = 4L, name = "Bills", type = "expense", monthlyBudget = 4000.0, createdAt = "2026-11-01T00:00:00"),
        Category(id = 5L, name = "Health", type = "expense", monthlyBudget = 2000.0, createdAt = "2026-11-01T00:00:00"),
        Category(id = 6L, name = "Shopping", type = "expense", monthlyBudget = 3000.0, createdAt = "2026-11-01T00:00:00"),
        Category(id = 7L, name = "Entertainment", type = "expense", monthlyBudget = 1500.0, createdAt = "2026-11-01T00:00:00"),
        Category(id = 8L, name = "Other", type = "expense", monthlyBudget = null, createdAt = "2026-11-01T00:00:00"),
        Category(id = 9L, name = "Investments & SIP", type = "expense", monthlyBudget = null, createdAt = "2026-11-01T00:00:00"),
        Category(id = 10L, name = "Learning & Gifts", type = "expense", monthlyBudget = null, createdAt = "2026-11-01T00:00:00"),
        Category(id = 11L, name = "Charity / Dāna", type = "expense", monthlyBudget = null, createdAt = "2026-11-01T00:00:00"),
        Category(id = 12L, name = "Debt", type = "expense", monthlyBudget = null, createdAt = "2026-11-01T00:00:00"),
    )

    private fun builtInWithIds(frameworkId: String): Pair<BudgetFramework, List<FrameworkBucket>> {
        val def = FrameworkEngine.builtInFrameworks("2026-11-01T00:00:00")
            .first { it.framework.id == frameworkId }
        val numberedBuckets = def.buckets.mapIndexed { idx, bucket -> bucket.copy(id = (idx + 1).toLong()) }
        return def.framework to numberedBuckets
    }

    @Test
    fun testBuiltInPresetsSumTo100Percent() {
        val defs = FrameworkEngine.builtInFrameworks()
        assertEquals(2, defs.size)

        val vedic = defs.first { it.framework.id == FrameworkEngine.FRAMEWORK_VEDIC_ID }
        assertEquals(5, vedic.buckets.size)
        assertEquals(35.0, vedic.buckets.first { it.bucketKey == "swajana" }.targetPercent, 0.001)
        assertEquals(30.0, vedic.buckets.first { it.bucketKey == "artha" }.targetPercent, 0.001)
        assertEquals(20.0, vedic.buckets.first { it.bucketKey == "kama" }.targetPercent, 0.001)
        assertEquals(10.0, vedic.buckets.first { it.bucketKey == "yashas" }.targetPercent, 0.001)
        assertEquals(5.0, vedic.buckets.first { it.bucketKey == "donation" }.targetPercent, 0.001)
        assertTrue(FrameworkEngine.validateBuckets(vedic.buckets).isValid)

        val modern = defs.first { it.framework.id == FrameworkEngine.FRAMEWORK_50_30_20_ID }
        assertEquals(3, modern.buckets.size)
        assertEquals(50.0, modern.buckets.first { it.bucketKey == "needs" }.targetPercent, 0.001)
        assertEquals(30.0, modern.buckets.first { it.bucketKey == "wants" }.targetPercent, 0.001)
        assertEquals(20.0, modern.buckets.first { it.bucketKey == "savings" }.targetPercent, 0.001)
        assertTrue(FrameworkEngine.validateBuckets(modern.buckets).isValid)
    }

    @Test
    fun testVedicAutoMappingAssignsAllExpenseCategories() {
        val (fw, buckets) = builtInWithIds(FrameworkEngine.FRAMEWORK_VEDIC_ID)
        val mappings = FrameworkEngine.buildDefaultMappings(fw.id, defaultCategories, buckets)
        val bucketKeyByCatName = mappings.associate { m ->
            val cat = defaultCategories.first { it.id == m.categoryId }
            val bucket = buckets.first { it.id == m.bucketId }
            cat.name to bucket.bucketKey
        }

        // Income category must not be mapped
        assertNull(bucketKeyByCatName["Salary"])

        assertEquals("swajana", bucketKeyByCatName["Food"])
        assertEquals("swajana", bucketKeyByCatName["Transport"])
        assertEquals("swajana", bucketKeyByCatName["Bills"])
        assertEquals("swajana", bucketKeyByCatName["Health"])
        assertEquals("kama", bucketKeyByCatName["Shopping"])
        assertEquals("kama", bucketKeyByCatName["Entertainment"])
        assertEquals("kama", bucketKeyByCatName["Other"])
        assertEquals("artha", bucketKeyByCatName["Investments & SIP"])
        assertEquals("artha", bucketKeyByCatName["Debt"])
        assertEquals("yashas", bucketKeyByCatName["Learning & Gifts"])
        assertEquals("donation", bucketKeyByCatName["Charity / Dāna"])
    }

    @Test
    fun testModern503020AutoMapping() {
        val (fw, buckets) = builtInWithIds(FrameworkEngine.FRAMEWORK_50_30_20_ID)
        val mappings = FrameworkEngine.buildDefaultMappings(fw.id, defaultCategories, buckets)
        val bucketKeyByCatName = mappings.associate { m ->
            val cat = defaultCategories.first { it.id == m.categoryId }
            val bucket = buckets.first { it.id == m.bucketId }
            cat.name to bucket.bucketKey
        }

        assertEquals("needs", bucketKeyByCatName["Food"])
        assertEquals("needs", bucketKeyByCatName["Bills"])
        assertEquals("wants", bucketKeyByCatName["Shopping"])
        assertEquals("wants", bucketKeyByCatName["Entertainment"])
        assertEquals("savings", bucketKeyByCatName["Investments & SIP"])
        assertEquals("savings", bucketKeyByCatName["Debt"])
    }

    @Test
    fun testCustomFrameworkValidationAndAutoBalance() {
        val customBuckets = listOf(
            FrameworkBucket(1, "custom_1", "essentials", "Essentials", "", 40.0, BucketRole.ESSENTIAL.wireValue, "#3B82F6", 0),
            FrameworkBucket(2, "custom_1", "invest", "Invest", "", 40.0, BucketRole.WEALTH_SAVINGS.wireValue, "#10B981", 1),
            FrameworkBucket(3, "custom_1", "fun", "Fun", "", 40.0, BucketRole.DISCRETIONARY.wireValue, "#F59E0B", 2),
        )

        val invalid = FrameworkEngine.validateBuckets(customBuckets)
        assertFalse(invalid.isValid)
        assertEquals(120.0, invalid.totalPercent, 0.001)

        val balanced = FrameworkEngine.normalizePercentagesTo100(customBuckets)
        assertTrue(FrameworkEngine.validateBuckets(balanced).isValid)
        assertEquals(100.0, balanced.sumOf { it.targetPercent }, 0.001)
    }

    @Test
    fun testIncomeBasisUsesRecurringOrTrailingAverageBeforePayday() {
        val prevMonthTxns = listOf(
            TransactionRow(
                txn = Transaction(1, 1L, null, 1L, null, "income", 80000.0, "Salary", "2026-10-01", "2026-10-01T10:00:00"),
                categoryName = "Salary",
                accountName = "Bank",
                toAccountName = null,
            ),
            TransactionRow(
                txn = Transaction(2, 1L, null, 1L, null, "income", 70000.0, "Salary", "2026-09-01", "2026-09-01T10:00:00"),
                categoryName = "Salary",
                accountName = "Bank",
                toAccountName = null,
            ),
        )

        // Day 1 of November before salary arrives -> falls back to 3-month trailing avg (75k)
        val avgBasis = FrameworkEngine.resolveMonthlyIncomeBasis(
            txns = prevMonthTxns,
            recurringTransactions = emptyList(),
            year = 2026,
            month = 11,
        )
        assertEquals(75000.0, avgBasis.amount, 0.001)
        assertEquals(IncomeBasisSource.RECENT_AVERAGE, avgBasis.source)

        // With scheduled monthly salary recurring -> prefers scheduled recurring income (90k)
        val recurringSalary = RecurringTransaction(
            id = 1L,
            accountId = 1L,
            toAccountId = null,
            categoryId = 1L,
            type = "income",
            amount = 90000.0,
            frequency = "monthly",
            startDate = "2026-01-01",
            nextDueDate = "2026-11-05",
            note = "Salary",
            createdAt = "2026-01-01T00:00:00",
        )
        val recBasis = FrameworkEngine.resolveMonthlyIncomeBasis(
            txns = prevMonthTxns,
            recurringTransactions = listOf(recurringSalary),
            year = 2026,
            month = 11,
        )
        assertEquals(90000.0, recBasis.amount, 0.001)
        assertEquals(IncomeBasisSource.RECURRING_INCOME, recBasis.source)

        // Explicit custom override wins over everything
        val overrideBasis = FrameworkEngine.resolveMonthlyIncomeBasis(
            txns = prevMonthTxns,
            recurringTransactions = listOf(recurringSalary),
            year = 2026,
            month = 11,
            incomeOverride = 120000.0,
        )
        assertEquals(120000.0, overrideBasis.amount, 0.001)
        assertEquals(IncomeBasisSource.CUSTOM_OVERRIDE, overrideBasis.source)
    }

    @Test
    fun testVedicSafeToSpendWithUpcomingBillsAndProtectedBuckets() {
        val (fw, buckets) = builtInWithIds(FrameworkEngine.FRAMEWORK_VEDIC_ID)
        val mappings = FrameworkEngine.buildDefaultMappings(fw.id, defaultCategories, buckets)
        val accounts = listOf(
            Account(id = 1L, name = "Bank", type = "bank", initialBalance = 150000.0, createdAt = "2026-11-01T00:00:00"),
        )
        val txns = listOf(
            // ₹100,000 income
            TransactionRow(
                txn = Transaction(1, 1L, null, 1L, null, "income", 100000.0, "Salary", "2026-11-01", "2026-11-01T09:00:00"),
                categoryName = "Salary",
                accountName = "Bank",
                toAccountName = null,
            ),
            // ₹20,000 Swajana (Food + Bills)
            TransactionRow(
                txn = Transaction(2, 1L, null, 2L, null, "expense", 12000.0, "Groceries", "2026-11-05", "2026-11-05T10:00:00"),
                categoryName = "Food",
                accountName = "Bank",
                toAccountName = null,
            ),
            TransactionRow(
                txn = Transaction(3, 1L, null, 4L, null, "expense", 8000.0, "Electricity", "2026-11-08", "2026-11-08T10:00:00"),
                categoryName = "Bills",
                accountName = "Bank",
                toAccountName = null,
            ),
            // ₹5,000 Kama (Shopping)
            TransactionRow(
                txn = Transaction(4, 1L, null, 6L, null, "expense", 5000.0, "Shoes", "2026-11-10", "2026-11-10T14:00:00"),
                categoryName = "Shopping",
                accountName = "Bank",
                toAccountName = null,
            ),
            // ₹15,000 Artha (SIP)
            TransactionRow(
                txn = Transaction(5, 1L, null, 9L, null, "expense", 15000.0, "Mutual Fund SIP", "2026-11-12", "2026-11-12T08:00:00"),
                categoryName = "Investments & SIP",
                accountName = "Bank",
                toAccountName = null,
            ),
        )

        // Upcoming recurring Swajana bill due on Nov 25: ₹5,000
        val upcomingRent = RecurringTransaction(
            id = 1L,
            accountId = 1L,
            toAccountId = null,
            categoryId = 4L, // Bills -> Swajana
            type = "expense",
            amount = 5000.0,
            frequency = "monthly",
            startDate = "2026-01-25",
            nextDueDate = "2026-11-25",
            note = "Broadband & Water",
            createdAt = "2026-01-25T00:00:00",
        )

        val refDate = LocalDate.of(2026, 11, 21) // 10 days remaining in Nov (21..30)
        val snapshot = Calculations.evaluateFrameworkMonth(
            framework = fw,
            buckets = buckets,
            mappings = mappings,
            categories = defaultCategories,
            txns = txns,
            recurringTransactions = listOf(upcomingRent),
            creditCards = emptyList(),
            accounts = accounts,
            year = 2026,
            month = 11,
            referenceDate = refDate,
        )

        val sts = snapshot.safeToSpend
        assertEquals(100000.0, sts.effectiveMonthlyIncome, 0.001)
        // Spendable pool = Swajana (35k) + Kama (20k) + Yashas (10k) = 65k
        assertEquals(65000.0, sts.spendableMonthlyPool, 0.001)
        // Protected = Artha (30k) + Donation (5k) = 35k
        assertEquals(35000.0, sts.protectedTargetAmount, 0.001)
        // Spent from spendable = 20k (Swajana) + 5k (Kama) = 25k
        assertEquals(25000.0, sts.spentFromSpendable, 0.001)
        // Upcoming recurring = 5k
        assertEquals(5000.0, sts.upcomingRecurringBills, 0.001)
        // Remaining = 65k - 25k - 5k = 35k
        assertEquals(35000.0, sts.frameworkRemaining, 0.001)
        assertFalse(sts.isLiquidityConstrained)
        assertEquals(10, sts.daysRemainingInMonth)
        assertEquals(35000.0, sts.effectiveMonthlySafeToSpend, 0.001)
        assertEquals(3500.0, sts.dailySafeToSpend, 0.001)
        assertEquals(SafeToSpendStatus.COMFORTABLE, sts.status)

        // Verify Artha tracked (15k) + retained surplus (15k) = 30k fulfilled!
        val artha = snapshot.bucketStatuses.first { it.bucket.bucketKey == "artha" }
        assertEquals(15000.0, artha.trackedSpendAmount, 0.001)
        assertEquals(15000.0, artha.retainedSurplusAmount, 0.001)
        assertEquals(30000.0, artha.actualAmount, 0.001)
        assertEquals(BucketHealthStatus.FULFILLED, artha.health)
    }

    @Test
    fun testLiquidityCapConstrainsSafeToSpendWhenBankBalanceIsLow() {
        val (fw, buckets) = builtInWithIds(FrameworkEngine.FRAMEWORK_50_30_20_ID)
        val mappings = FrameworkEngine.buildDefaultMappings(fw.id, defaultCategories, buckets)
        // Bank balance after income is only ₹18,000, with ₹10,000 unpaid credit card bill due Nov 25
        val accounts = listOf(
            Account(id = 1L, name = "Bank", type = "bank", initialBalance = -42000.0, createdAt = "2026-11-01T00:00:00"),
        )
        val txns = listOf(
            TransactionRow(
                txn = Transaction(1, 1L, null, 1L, null, "income", 60000.0, "Salary", "2026-11-01", "2026-11-01T09:00:00"),
                categoryName = "Salary",
                accountName = "Bank",
                toAccountName = null,
            ),
        )
        val cardBill = CreditCard(
            id = 1L,
            cardName = "HDFC Millennia",
            bankName = "HDFC",
            totalDue = 10000.0,
            dueDate = "2026-11-25",
            isPaid = false,
            createdAt = "2026-10-01T00:00:00",
        )

        val snapshot = Calculations.evaluateFrameworkMonth(
            framework = fw,
            buckets = buckets,
            mappings = mappings,
            categories = defaultCategories,
            txns = txns,
            creditCards = listOf(cardBill),
            accounts = accounts,
            year = 2026,
            month = 11,
            referenceDate = LocalDate.of(2026, 11, 21), // 10 days left
        )

        val sts = snapshot.safeToSpend
        // Framework 50/30/20 allows 80% of 60k = 48k, but bank balance is 18k - 10k bill = 8k!
        assertEquals(48000.0, sts.frameworkRemaining, 0.001)
        assertEquals(18000.0, sts.liquidAccountsBalance, 0.001)
        assertEquals(10000.0, sts.unpaidCreditCardBillsDue, 0.001)
        assertEquals(8000.0, sts.liquidityAvailableAfterBills, 0.001)
        assertTrue(sts.isLiquidityConstrained)
        assertEquals(8000.0, sts.effectiveMonthlySafeToSpend, 0.001)
        assertEquals(800.0, sts.dailySafeToSpend, 0.001)
        assertEquals(SafeToSpendStatus.CASH_CONSTRAINED, sts.status)
    }

    @Test
    fun testLifestyleOverspendReducesRetainedWealthAndGeneratesInsights() {
        val (fw, buckets) = builtInWithIds(FrameworkEngine.FRAMEWORK_VEDIC_ID)
        val mappings = FrameworkEngine.buildDefaultMappings(fw.id, defaultCategories, buckets)
        val accounts = listOf(
            Account(id = 1L, name = "Bank", type = "bank", initialBalance = 50000.0, createdAt = "2026-11-01T00:00:00"),
        )
        val txns = listOf(
            TransactionRow(
                txn = Transaction(1, 1L, null, 1L, null, "income", 100000.0, "Salary", "2026-11-01", "2026-11-01T09:00:00"),
                categoryName = "Salary",
                accountName = "Bank",
                toAccountName = null,
            ),
            // Heavy shopping on Credit Card (35k vs 20k Kama target) + uncategorized cash spend (5k)
            TransactionRow(
                txn = Transaction(2, null, null, 6L, 1L, "expense", 35000.0, "Gadget", "2026-11-10", "2026-11-10T10:00:00"),
                categoryName = "Shopping",
                accountName = null,
                toAccountName = null,
                creditCardName = "Card",
            ),
            TransactionRow(
                txn = Transaction(3, 1L, null, null, null, "expense", 5000.0, "Misc", "2026-11-11", "2026-11-11T10:00:00"),
                categoryName = null,
                accountName = "Bank",
                toAccountName = null,
            ),
        )

        val snapshot = Calculations.evaluateFrameworkMonth(
            framework = fw,
            buckets = buckets,
            mappings = mappings,
            categories = defaultCategories,
            txns = txns,
            accounts = accounts,
            year = 2026,
            month = 11,
            referenceDate = LocalDate.of(2026, 11, 21),
        )

        val kama = snapshot.bucketStatuses.first { it.bucket.bucketKey == "kama" }
        assertEquals(BucketHealthStatus.EXCEEDED, kama.health)
        assertEquals(35000.0, kama.actualAmount, 0.001)

        // Spendable remaining = 65k - 35k (Kama) - 5k (unmapped) = 25k
        assertEquals(5000.0, snapshot.unmappedExpenseAmount, 0.001)
        assertEquals(25000.0, snapshot.safeToSpend.frameworkRemaining, 0.001)

        // Non-wealth committed: Swajana (35k target) + Kama (35k actual > 20k target) + Yashas (10k target) + Donation (5k target) + 5k unmapped = 90k
        // Retained Artha = 100k - 90k = 10k (< 30k target)
        val artha = snapshot.bucketStatuses.first { it.bucket.bucketKey == "artha" }
        assertEquals(10000.0, artha.retainedSurplusAmount, 0.001)
        assertEquals(BucketHealthStatus.UNDER_ALLOCATED, artha.health)

        val insights = Calculations.generateFrameworkInsights(snapshot)
        assertTrue(insights.any { it.id.startsWith("framework_bucket_over_kama") })
        assertTrue(insights.any { it.id.startsWith("framework_wealth_artha") && it.isPositive == false })
    }

    @Test
    fun testEvaluateFrameworkPeriodWithAndWithoutIncome() {
        val (fw, buckets) = builtInWithIds(FrameworkEngine.FRAMEWORK_VEDIC_ID)
        val mappings = FrameworkEngine.buildDefaultMappings(fw.id, defaultCategories, buckets)
        val txns = listOf(
            TransactionRow(
                txn = Transaction(1, 1L, null, 1L, null, "income", 100000.0, "Salary", "2026-10-01", "2026-10-01T09:00:00"),
                categoryName = "Salary",
                accountName = "Bank",
                toAccountName = null,
            ),
            TransactionRow(
                txn = Transaction(2, 1L, null, 2L, null, "expense", 25000.0, "Food", "2026-10-10", "2026-10-10T10:00:00"),
                categoryName = "Food",
                accountName = "Bank",
                toAccountName = null,
            ),
            TransactionRow(
                txn = Transaction(3, 1L, null, 6L, null, "expense", 15000.0, "Shopping", "2026-10-15", "2026-10-15T10:00:00"),
                categoryName = "Shopping",
                accountName = "Bank",
                toAccountName = null,
            ),
        )

        // Full month with income -> percentages relative to 100k income
        val mixWithIncome = Calculations.evaluateFrameworkPeriod(
            framework = fw,
            buckets = buckets,
            mappings = mappings,
            txns = txns,
            startDate = "2026-10-01",
            endDate = "2026-10-31",
        )
        assertFalse(mixWithIncome.usesExpenseDenominator)
        assertEquals(25.0, mixWithIncome.rows.first { it.bucket.bucketKey == "swajana" }.actualPercent, 0.001)
        assertEquals(15.0, mixWithIncome.rows.first { it.bucket.bucketKey == "kama" }.actualPercent, 0.001)
        assertEquals(30.0, mixWithIncome.rows.first { it.bucket.bucketKey == "artha" }.actualPercent, 0.001)

        // Sub-range with expenses only (no salary credit) -> usesExpenseDenominator = true
        val mixExpenseOnly = Calculations.evaluateFrameworkPeriod(
            framework = fw,
            buckets = buckets,
            mappings = mappings,
            txns = txns,
            startDate = "2026-10-05",
            endDate = "2026-10-20",
        )
        assertTrue(mixExpenseOnly.usesExpenseDenominator)
        assertEquals(62.5, mixExpenseOnly.rows.first { it.bucket.bucketKey == "swajana" }.actualPercent, 0.001)
        assertEquals(37.5, mixExpenseOnly.rows.first { it.bucket.bucketKey == "kama" }.actualPercent, 0.001)
        assertEquals(0.0, mixExpenseOnly.rows.first { it.bucket.bucketKey == "artha" }.actualPercent, 0.001)
    }

    @Test
    fun testUpcomingEmiInstallmentsRespectRemainingTenureCap() {
        val (fw, buckets) = builtInWithIds(FrameworkEngine.FRAMEWORK_VEDIC_ID)
        val mappings = FrameworkEngine.buildDefaultMappings(fw.id, defaultCategories, buckets)
        val accounts = listOf(
            Account(id = 1L, name = "Bank", type = "bank", initialBalance = 100000.0, createdAt = "2026-11-01T00:00:00"),
        )
        val txns = listOf(
            TransactionRow(
                txn = Transaction(1, 1L, null, 1L, null, "income", 100000.0, "Salary", "2026-11-01", "2026-11-01T09:00:00"),
                categoryName = "Salary",
                accountName = "Bank",
                toAccountName = null,
            ),
        )

        // Completed EMI (6/6) -> 0 upcoming bills reserved even if nextDueDate is in window
        val finishedCardEmi = RecurringTransaction(
            id = 2L,
            accountId = null,
            creditCardId = 5L,
            categoryId = 4L, // Bills -> Swajana
            type = "expense",
            amount = 4000.0,
            frequency = "monthly",
            scheduleKind = RecurringTransaction.SCHEDULE_KIND_EMI,
            totalInstallments = 6,
            completedInstallments = 6,
            startDate = "2026-06-15",
            nextDueDate = "2026-11-20",
            note = "Completed Phone EMI",
            createdAt = "2026-06-15T00:00:00",
        )

        // Active weekly-frequency EMI with 1 installment remaining -> capped at 1x amount (3000) instead of multiple weeks
        val finalInstallmentEmi = RecurringTransaction(
            id = 3L,
            accountId = null,
            creditCardId = 5L,
            categoryId = 4L,
            type = "expense",
            amount = 3000.0,
            frequency = "weekly",
            scheduleKind = RecurringTransaction.SCHEDULE_KIND_EMI,
            totalInstallments = 4,
            completedInstallments = 3,
            startDate = "2026-11-01",
            nextDueDate = "2026-11-22",
            note = "Final Installment",
            createdAt = "2026-11-01T00:00:00",
        )

        val snapshot = Calculations.evaluateFrameworkMonth(
            framework = fw,
            buckets = buckets,
            mappings = mappings,
            categories = defaultCategories,
            txns = txns,
            recurringTransactions = listOf(finishedCardEmi, finalInstallmentEmi),
            accounts = accounts,
            year = 2026,
            month = 11,
            referenceDate = LocalDate.of(2026, 11, 21),
        )
        assertEquals(3000.0, snapshot.safeToSpend.upcomingRecurringBills, 0.001)
    }

    @Test
    fun evaluateFrameworkMonth_skipsCardBillSettlementFromExpensesAndSafeToSpend() {
        val fw = defaultFrameworks().first()
        val buckets = defaultBucketsForFramework(fw.id)
        val mappings = listOf(
            CategoryBucketMapping(frameworkId = fw.id, categoryId = 2L, bucketId = buckets.first().id),
        )
        val accounts = listOf(
            Account(id = 1L, name = "Bank", type = "bank", initialBalance = 40_000.0, createdAt = "2026-11-01"),
        )
        val txns = listOf(
            TransactionRow(
                txn = Transaction(1L, 1L, null, 1L, null, "income", 50_000.0, null, "2026-11-01", "2026-11-01"),
                categoryName = "Salary",
                accountName = "Bank",
                toAccountName = null,
            ),
            TransactionRow(
                txn = Transaction(2L, null, null, 2L, 5L, "expense", 4_000.0, null, "2026-11-05", "2026-11-05"),
                categoryName = "Food",
                accountName = null,
                toAccountName = null,
                creditCardName = "HDFC",
            ),
            TransactionRow(
                txn = Transaction(3L, 1L, null, null, 5L, Transaction.TYPE_CARD_PAYMENT, 4_000.0, null, "2026-11-10", "2026-11-10"),
                categoryName = null,
                accountName = "Bank",
                toAccountName = null,
                creditCardName = "HDFC",
            ),
        )

        val snapshot = Calculations.evaluateFrameworkMonth(
            framework = fw,
            buckets = buckets,
            mappings = mappings,
            categories = defaultCategories,
            txns = txns,
            accounts = accounts,
            year = 2026,
            month = 11,
            referenceDate = LocalDate.of(2026, 11, 20),
        )
        assertEquals(4_000.0, snapshot.totalExpense, 0.001)
    }
}
