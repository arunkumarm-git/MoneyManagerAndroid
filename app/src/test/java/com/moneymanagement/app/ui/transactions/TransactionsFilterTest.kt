package com.moneymanagement.app.ui.transactions

import com.moneymanagement.app.data.Calculations
import com.moneymanagement.app.data.DEFAULT_TRANSACTION_TAGS
import com.moneymanagement.app.data.TimeRangePreset
import com.moneymanagement.app.data.Transaction
import com.moneymanagement.app.data.TransactionRow
import com.moneymanagement.app.data.formatTransactionTags
import com.moneymanagement.app.data.hasTransactionTag
import com.moneymanagement.app.data.parseTransactionTags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionsFilterTest {

    private val sampleRows = listOf(
        TransactionRow(
            txn = Transaction(
                id = 1L,
                accountId = 10L,
                toAccountId = null,
                categoryId = 100L,
                creditCardId = null,
                type = "expense",
                amount = 450.0,
                note = "Swiggy dinner",
                txnDate = "2026-11-28",
                createdAt = "2026-11-28T20:00:00",
            ),
            categoryName = "Food",
            accountName = "HDFC Bank",
            toAccountName = null,
            creditCardName = null,
        ),
        TransactionRow(
            txn = Transaction(
                id = 2L,
                accountId = null,
                toAccountId = null,
                categoryId = 101L,
                creditCardId = 20L,
                type = "expense",
                amount = 2499.0,
                note = "Flight ticket",
                txnDate = "2026-11-20",
                createdAt = "2026-11-20T10:00:00",
                tags = "Debt, Travel",
            ),
            categoryName = "Transport",
            accountName = null,
            toAccountName = null,
            creditCardName = "Axis Ace",
        ),
        TransactionRow(
            txn = Transaction(
                id = 3L,
                accountId = 10L,
                toAccountId = null,
                categoryId = 102L,
                creditCardId = null,
                type = "income",
                amount = 50000.0,
                note = "Monthly salary",
                txnDate = "2026-11-01",
                createdAt = "2026-11-01T09:00:00",
                tags = "Work",
            ),
            categoryName = "Salary",
            accountName = "HDFC Bank",
            toAccountName = null,
            creditCardName = null,
        ),
        TransactionRow(
            txn = Transaction(
                id = 4L,
                accountId = 10L,
                toAccountId = 11L,
                categoryId = null,
                creditCardId = null,
                type = "transfer",
                amount = 5000.0,
                note = "Legacy transfer",
                txnDate = "2026-11-25",
                createdAt = "2026-11-25T11:00:00",
            ),
            categoryName = null,
            accountName = "HDFC Bank",
            toAccountName = "Cash",
            creditCardName = null,
        ),
    )

    @Test
    fun applyTransactionFiltersHidesTransfersAndSortsNewestFirstByDefault() {
        val result = applyTransactionFilters(sampleRows, TransactionFilterOptions())
        assertEquals(listOf(1L, 2L, 3L), result.map { it.txn.id })
    }

    @Test
    fun applyTransactionFiltersSupportsCreditCardAndCardNameSearch() {
        val byCard = applyTransactionFilters(
            sampleRows,
            TransactionFilterOptions(creditCardId = 20L),
        )
        assertEquals(listOf(2L), byCard.map { it.txn.id })

        val bySearch = applyTransactionFilters(
            sampleRows,
            TransactionFilterOptions(searchQuery = "axis"),
        )
        assertEquals(listOf(2L), bySearch.map { it.txn.id })
    }

    @Test
    fun applyTransactionFiltersSupportsCustomDateRangeCategoryAndAmountSort() {
        val filtered = applyTransactionFilters(
            sampleRows,
            TransactionFilterOptions(
                typeFilter = "Expense",
                timeRangePreset = TimeRangePreset.CUSTOM,
                customStartDate = "2026-11-15",
                customEndDate = "2026-11-28",
                sortOption = TransactionSortOption.AMOUNT_DESC,
            ),
        )
        assertEquals(listOf(2L, 1L), filtered.map { it.txn.id })

        val byCategory = applyTransactionFilters(
            sampleRows,
            TransactionFilterOptions(categoryId = 100L),
        )
        assertEquals(listOf(1L), byCategory.map { it.txn.id })
    }

    @Test
    fun filterTransactionsAcceptsLowercaseSortKeys() {
        val sortedAsc = Calculations.filterTransactions(
            txns = sampleRows.filter { it.txn.type != "transfer" },
            sortBy = "amount_asc",
        )
        assertEquals(listOf(1L, 2L, 3L), sortedAsc.map { it.txn.id })
    }

    @Test
    fun transactionFilterOptionsCountsActiveFiltersAndAmountSorting() {
        val defaultOptions = TransactionFilterOptions()
        assertEquals(0, defaultOptions.activeOptionCount)
        assertFalse(defaultOptions.hasAnyActiveFilter)
        assertFalse(defaultOptions.isAmountSorted)

        val customized = TransactionFilterOptions(
            typeFilter = "Expense",
            timeRangePreset = TimeRangePreset.LAST_30_DAYS,
            categoryId = 100L,
            accountId = 10L,
            searchQuery = "swiggy",
            sortOption = TransactionSortOption.AMOUNT_DESC,
        )
        assertEquals(5, customized.activeOptionCount)
        assertEquals(4, customized.sheetFilterCount)
        assertTrue(customized.hasAnyActiveFilter)
        assertTrue(customized.isAmountSorted)

        val searchAndTypeOnly = TransactionFilterOptions(
            typeFilter = "Income",
            searchQuery = "salary",
        )
        assertEquals(1, searchAndTypeOnly.activeOptionCount)
        assertEquals(0, searchAndTypeOnly.sheetFilterCount)
        assertTrue(searchAndTypeOnly.hasAnyActiveFilter)
    }

    @Test
    fun transactionTagHelpersNormalizeDeduplicateAndCollectAvailableTags() {
        assertEquals(listOf("debt", "EMI"), parseTransactionTags(" debt , EMI, DEBT , "))
        assertEquals("debt, EMI", formatTransactionTags(listOf("debt", "EMI", "Debt")))
        assertTrue(hasTransactionTag("Debt, Travel", "debt"))
        assertFalse(hasTransactionTag("Travel", "Debt"))

        assertEquals(emptyList<String>(), Calculations.collectAvailableTags(emptyList()))
        assertEquals(
            listOf("Debt", "Travel", "Work"),
            Calculations.collectAvailableTags(sampleRows),
        )
    }

    @Test
    fun applyTransactionFiltersSupportsDebtTagFilterAndTagSearch() {
        val debtFiltered = applyTransactionFilters(
            sampleRows,
            TransactionFilterOptions(tagFilter = "Debt"),
        )
        assertEquals(listOf(2L), debtFiltered.map { it.txn.id })
        assertEquals(1, TransactionFilterOptions(tagFilter = "Debt").activeOptionCount)
        assertEquals(1, TransactionFilterOptions(tagFilter = "Debt").sheetFilterCount)
        assertTrue(TransactionFilterOptions(tagFilter = "Debt").hasAnyActiveFilter)

        val searchedByTag = applyTransactionFilters(
            sampleRows,
            TransactionFilterOptions(searchQuery = "debt"),
        )
        assertEquals(listOf(2L), searchedByTag.map { it.txn.id })
    }

    @Test
    fun applyTransactionFiltersShowsCardPaymentInAllAndHidesFromExpenseOnly() {
        val cardPaymentRow = TransactionRow(
            txn = Transaction(
                id = 99L,
                accountId = 1L,
                toAccountId = null,
                categoryId = null,
                creditCardId = 5L,
                type = Transaction.TYPE_CARD_PAYMENT,
                amount = 10_000.0,
                note = "Card Bill",
                txnDate = "2026-12-10",
                createdAt = "2026-12-10T10:00:00",
            ),
            categoryName = null,
            accountName = "Bank",
            toAccountName = null,
            creditCardName = "HDFC",
        )
        val combined = sampleRows + cardPaymentRow

        val allFiltered = applyTransactionFilters(combined, TransactionFilterOptions(typeFilter = "All"))
        assertTrue(allFiltered.any { it.txn.id == 99L })

        val expenseOnly = applyTransactionFilters(combined, TransactionFilterOptions(typeFilter = "Expense"))
        assertFalse(expenseOnly.any { it.txn.id == 99L })
    }
}
