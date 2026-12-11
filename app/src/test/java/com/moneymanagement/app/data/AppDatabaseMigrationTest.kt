package com.moneymanagement.app.data

import androidx.sqlite.db.SupportSQLiteDatabase
import java.lang.reflect.Proxy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppDatabaseMigrationTest {

    @Test
    fun migration12To13_createsExpectedPerformanceIndices() {
        val executedSql = mutableListOf<String>()
        val fakeDb = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty() && args[0] is String) {
                executedSql.add(args[0] as String)
            }
            null
        } as SupportSQLiteDatabase

        assertEquals(12, AppDatabase.MIGRATION_12_13.startVersion)
        assertEquals(13, AppDatabase.MIGRATION_12_13.endVersion)

        AppDatabase.MIGRATION_12_13.migrate(fakeDb)

        assertTrue(
            executedSql.any {
                it.contains("CREATE INDEX IF NOT EXISTS") &&
                    it.contains("index_transactions_txnDate") &&
                    it.contains("transactions")
            }
        )
        assertTrue(
            executedSql.any {
                it.contains("CREATE INDEX IF NOT EXISTS") &&
                    it.contains("index_sms_inbox_status") &&
                    it.contains("sms_inbox")
            }
        )
    }

    @Test
    fun migration13To14_migratesRecurringTableWithCreditCardAndEmiColumns() {
        val executedSql = mutableListOf<String>()
        val fakeDb = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty() && args[0] is String) {
                executedSql.add(args[0] as String)
            }
            null
        } as SupportSQLiteDatabase

        assertEquals(13, AppDatabase.MIGRATION_13_14.startVersion)
        assertEquals(14, AppDatabase.MIGRATION_13_14.endVersion)

        AppDatabase.MIGRATION_13_14.migrate(fakeDb)

        val createTableSql = executedSql.firstOrNull { it.contains("CREATE TABLE IF NOT EXISTS `recurring_transactions_new`") }
            ?: error("Expected recurring_transactions_new CREATE TABLE statement")
        assertTrue(createTableSql.contains("`creditCardId` INTEGER"))
        assertTrue(createTableSql.contains("`scheduleKind` TEXT NOT NULL"))
        assertTrue(createTableSql.contains("`totalInstallments` INTEGER"))
        assertTrue(createTableSql.contains("`completedInstallments` INTEGER NOT NULL"))
        assertTrue(createTableSql.contains("`principalAmount` REAL"))
        assertTrue(createTableSql.contains("`interestRateApr` REAL"))
        assertTrue(createTableSql.contains("FOREIGN KEY(`creditCardId`) REFERENCES `credit_cards`(`id`)"))
        assertTrue(executedSql.any { it.contains("ALTER TABLE `recurring_transactions_new` RENAME TO `recurring_transactions`") })
        assertTrue(executedSql.any { it.contains("index_recurring_transactions_creditCardId") })
        assertTrue(executedSql.any { it.contains("index_recurring_transactions_nextDueDate") })
    }

    @Test
    fun migration14To15_addsBlocksCardLimitColumn() {
        val executedSql = mutableListOf<String>()
        val fakeDb = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty() && args[0] is String) {
                executedSql.add(args[0] as String)
            }
            null
        } as SupportSQLiteDatabase

        assertEquals(14, AppDatabase.MIGRATION_14_15.startVersion)
        assertEquals(15, AppDatabase.MIGRATION_14_15.endVersion)

        AppDatabase.MIGRATION_14_15.migrate(fakeDb)

        assertTrue(
            executedSql.any {
                it.contains("ALTER TABLE `recurring_transactions` ADD COLUMN `blocksCardLimit` INTEGER NOT NULL DEFAULT 0") ||
                    it.contains("ALTER TABLE recurring_transactions ADD COLUMN blocksCardLimit INTEGER NOT NULL DEFAULT 0")
            }
        )
    }

    @Test
    fun migration16To17_clearsUnmodifiedLegacySeededCategoryPlaceholderBudgets() {
        val executedSql = mutableListOf<String>()
        val fakeDb = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty() && args[0] is String) {
                executedSql.add(args[0] as String)
            }
            null
        } as SupportSQLiteDatabase

        assertEquals(16, AppDatabase.MIGRATION_16_17.startVersion)
        assertEquals(17, AppDatabase.MIGRATION_16_17.endVersion)

        AppDatabase.MIGRATION_16_17.migrate(fakeDb)

        val updateSql = executedSql.firstOrNull { it.contains("UPDATE categories") }
            ?: error("Expected UPDATE categories SQL statement")
        assertTrue(updateSql.contains("SET monthlyBudget = NULL"))
        assertTrue(updateSql.contains("'shopping'") && updateSql.contains("3000.0"))
        assertTrue(updateSql.contains("'food'") && updateSql.contains("6000.0"))
        assertTrue(updateSql.contains("ABS(monthlyBudget"))
    }
}
