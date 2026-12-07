package com.moneymanagement.app.data.backup

import com.moneymanagement.app.data.Transaction
import com.moneymanagement.app.data.TransactionRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvHelperTest {

    @Test
    fun testSampleCsvContentParsesSuccessfully() {
        val preview = CsvHelper.generateImportPreview(CsvHelper.SAMPLE_CSV_CONTENT)

        assertEquals(4, preview.totalRows)
        assertEquals(4, preview.validRows.size)
        assertEquals(2, preview.expenseCount)
        assertEquals(1, preview.incomeCount)
        assertEquals(1, preview.transferCount)
        assertEquals(370.50, preview.totalExpenseAmount, 0.001)
        assertEquals(50000.00, preview.totalIncomeAmount, 0.001)
        assertEquals(0, preview.skippedRowsCount)
    }

    @Test
    fun testFlexibleHeaderMapping() {
        val customCsv = """
            Amount,Date,Txn_Type,Category,Account,Description
            1500.00,2026-08-18,Expense,Groceries,HDFC Bank,Supermarket bill
            3000.00,2026-08-19,Credit,Bonus,SBI,Performance bonus
        """.trimIndent()

        val preview = CsvHelper.generateImportPreview(customCsv)

        assertEquals(2, preview.totalRows)
        assertEquals(2, preview.validRows.size)
        assertEquals(1, preview.expenseCount)
        assertEquals(1, preview.incomeCount)

        val first = preview.validRows[0]
        assertEquals("2026-08-18", first.txnDate)
        assertEquals(1500.00, first.amount, 0.001)
        assertEquals("expense", first.type)
        assertEquals("Groceries", first.categoryName)
        assertEquals("HDFC Bank", first.accountName)
        assertEquals("Supermarket bill", first.note)

        val second = preview.validRows[1]
        assertEquals("2026-08-19", second.txnDate)
        assertEquals(3000.00, second.amount, 0.001)
        assertEquals("income", second.type)
    }

    @Test
    fun testSkippedRowsDetected() {
        val faultyCsv = """
            Date,Type,Amount,Category,Account,ToAccount,Note
            2026-08-18,expense,250.00,Food,Cash,,Valid row
            ,expense,100.00,Food,Cash,,Missing date
            2026-08-19,expense,0.0,Food,Cash,,Zero amount
            2026-08-20,expense,invalid_num,Food,Cash,,Invalid amount text
        """.trimIndent()

        val preview = CsvHelper.generateImportPreview(faultyCsv)

        assertEquals(4, preview.totalRows)
        assertEquals(1, preview.validRows.size)
        assertEquals(3, preview.skippedRowsCount)
        assertEquals(250.00, preview.totalExpenseAmount, 0.001)
    }

    @Test
    fun testMaxFileSizeConstantIsFiveMb() {
        assertEquals(5 * 1024 * 1024L, CsvHelper.MAX_FILE_SIZE_BYTES)
        assertEquals("5 MB", CsvHelper.MAX_FILE_SIZE_MB_DISPLAY)
    }

    @Test
    fun testCsvExportAndImportPreservesTags() {
        val csv = """
            Date,Type,Amount,Category,Account,ToAccount,Note,Tags
            2026-11-15,expense,12000.00,Bills,Bank Account,,Card EMI,"Debt, EMI"
            2026-11-16,expense,350.00,Food,Cash,,Lunch,
        """.trimIndent()

        val rows = CsvHelper.parseCsv(csv)
        assertEquals(2, rows.size)
        assertEquals("Debt, EMI", rows[0].tags)
        assertEquals("", rows[1].tags)

        val exported = CsvHelper.exportToCsv(
            listOf(
                TransactionRow(
                    txn = Transaction(
                        id = 1L,
                        accountId = 1L,
                        toAccountId = null,
                        categoryId = 1L,
                        type = "expense",
                        amount = 12000.0,
                        note = "Card EMI",
                        txnDate = "2026-11-15",
                        createdAt = "2026-11-15T10:00:00",
                        tags = "Debt, EMI",
                    ),
                    categoryName = "Bills",
                    accountName = "Bank Account",
                    toAccountName = null,
                )
            )
        )
        val reimported = CsvHelper.parseCsv(exported)
        assertEquals(1, reimported.size)
        assertEquals("Debt, EMI", reimported[0].tags)
    }

    @Test
    fun testCsvExportAndImportPreservesCreditCardColumnAndBackwardsCompatibility() {
        val exported = CsvHelper.exportToCsv(
            listOf(
                TransactionRow(
                    txn = Transaction(
                        id = 2L,
                        accountId = null,
                        toAccountId = null,
                        categoryId = 1L,
                        creditCardId = 7L,
                        type = "expense",
                        amount = 2499.0,
                        note = "Amazon order",
                        txnDate = "2026-12-05",
                        createdAt = "2026-12-05T14:00:00",
                        tags = "Credit Card",
                    ),
                    categoryName = "Shopping",
                    accountName = null,
                    toAccountName = null,
                    creditCardName = "Tata neu ••8378",
                )
            )
        )
        val reimported = CsvHelper.parseCsv(exported)
        assertEquals(1, reimported.size)
        assertEquals("Tata neu ••8378", reimported[0].creditCardName)
        assertEquals("Credit Card", reimported[0].tags)
        assertEquals("", reimported[0].accountName)

        // Legacy 7-column CSV without Tags or CreditCard continues to import cleanly
        val legacyCsv = """
            Date,Type,Amount,Category,Account,ToAccount,Note
            2026-10-01,expense,199.00,Food,Cash,,Tea
        """.trimIndent()
        val legacyRows = CsvHelper.parseCsv(legacyCsv)
        assertEquals(1, legacyRows.size)
        assertEquals("", legacyRows[0].creditCardName)
        assertEquals("", legacyRows[0].tags)
    }
}
