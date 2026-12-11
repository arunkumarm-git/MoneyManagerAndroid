package com.moneymanagement.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

import androidx.room.migration.Migration

@Database(
    entities = [
        Account::class,
        Category::class,
        Transaction::class,
        RecurringTransaction::class,
        SavingsGoal::class,
        SmsInbox::class,
        CreditCard::class,
        EmergencyFundAllocation::class,
        Debt::class,
        BudgetFramework::class,
        FrameworkBucket::class,
        CategoryBucketMapping::class,
        PaymentReminder::class,
    ],
    version = 17,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun recurringTransactionDao(): RecurringTransactionDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun smsInboxDao(): SmsInboxDao
    abstract fun creditCardDao(): CreditCardDao
    abstract fun emergencyFundDao(): EmergencyFundDao
    abstract fun debtDao(): DebtDao
    abstract fun budgetFrameworkDao(): BudgetFrameworkDao
    abstract fun frameworkBucketDao(): FrameworkBucketDao
    abstract fun categoryBucketMappingDao(): CategoryBucketMappingDao
    abstract fun paymentReminderDao(): PaymentReminderDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recurring_transactions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `accountId` INTEGER NOT NULL,
                        `toAccountId` INTEGER,
                        `categoryId` INTEGER,
                        `type` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `frequency` TEXT NOT NULL,
                        `startDate` TEXT NOT NULL,
                        `nextDueDate` TEXT NOT NULL,
                        `note` TEXT,
                        `autoApply` INTEGER NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `createdAt` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `savings_goals` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `targetAmount` REAL NOT NULL,
                        `currentAmount` REAL NOT NULL,
                        `targetDate` TEXT,
                        `colorHex` TEXT NOT NULL,
                        `createdAt` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sms_inbox` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `sender` TEXT NOT NULL,
                        `rawBody` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `type` TEXT NOT NULL,
                        `suggestedCategory` TEXT,
                        `suggestedAccountId` INTEGER,
                        `merchantOrNote` TEXT,
                        `accountReference` TEXT,
                        `txnDate` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `smsHash` TEXT NOT NULL,
                        `createdAt` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE UNIQUE INDEX IF NOT EXISTS `index_sms_inbox_smsHash` ON `sms_inbox` (`smsHash`)
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `credit_cards` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `cardName` TEXT NOT NULL,
                        `bankName` TEXT NOT NULL,
                        `lastFourDigits` TEXT,
                        `creditLimit` REAL NOT NULL,
                        `currentBalance` REAL NOT NULL,
                        `totalDue` REAL NOT NULL,
                        `minDue` REAL NOT NULL,
                        `dueDate` TEXT,
                        `isPaid` INTEGER NOT NULL,
                        `billingCycleDay` INTEGER,
                        `colorHex` TEXT NOT NULL,
                        `linkedAccountId` INTEGER,
                        `createdAt` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS `index_credit_cards_lastFourDigits` ON `credit_cards` (`lastFourDigits`)
                    """.trimIndent()
                )
            }
        }
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Drop any temporary table from previously failed attempts
                db.execSQL("DROP TABLE IF EXISTS `transactions_new`")

                // Recreate transactions with nullable accountId + new creditCardId column
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `transactions_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `accountId` INTEGER,
                        `toAccountId` INTEGER,
                        `categoryId` INTEGER,
                        `creditCardId` INTEGER,
                        `type` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `note` TEXT,
                        `txnDate` TEXT NOT NULL,
                        `createdAt` TEXT NOT NULL,
                        FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`toAccountId`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(`creditCardId`) REFERENCES `credit_cards`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("INSERT INTO `transactions_new` SELECT `id`, `accountId`, `toAccountId`, `categoryId`, NULL, `type`, `amount`, `note`, `txnDate`, `createdAt` FROM `transactions`")
                db.execSQL("DROP TABLE `transactions`")
                db.execSQL("ALTER TABLE `transactions_new` RENAME TO `transactions`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_accountId` ON `transactions`(`accountId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_toAccountId` ON `transactions`(`toAccountId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_categoryId` ON `transactions`(`categoryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_creditCardId` ON `transactions`(`creditCardId`)")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `emergency_funds` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `institution` TEXT NOT NULL,
                        `storageType` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `returnRate` REAL,
                        `notes` TEXT,
                        `linkedAccountId` INTEGER,
                        `createdAt` TEXT NOT NULL,
                        `updatedAt` TEXT NOT NULL,
                        FOREIGN KEY(`linkedAccountId`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS `index_emergency_funds_linkedAccountId` ON `emergency_funds` (`linkedAccountId`)
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `debts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `debtType` TEXT NOT NULL,
                        `balance` REAL NOT NULL,
                        `interestRateApr` REAL NOT NULL,
                        `minPayment` REAL NOT NULL,
                        `linkedCreditCardId` INTEGER,
                        `colorHex` TEXT NOT NULL,
                        `createdAt` TEXT NOT NULL,
                        `updatedAt` TEXT NOT NULL,
                        FOREIGN KEY(`linkedCreditCardId`) REFERENCES `credit_cards`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS `index_debts_linkedCreditCardId` ON `debts` (`linkedCreditCardId`)
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `budget_frameworks` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `isBuiltIn` INTEGER NOT NULL,
                        `createdAt` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `framework_buckets` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `frameworkId` TEXT NOT NULL,
                        `bucketKey` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `subtitle` TEXT NOT NULL,
                        `targetPercent` REAL NOT NULL,
                        `role` TEXT NOT NULL,
                        `colorHex` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        FOREIGN KEY(`frameworkId`) REFERENCES `budget_frameworks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS `index_framework_buckets_frameworkId` ON `framework_buckets` (`frameworkId`)
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE UNIQUE INDEX IF NOT EXISTS `index_framework_buckets_frameworkId_bucketKey` ON `framework_buckets` (`frameworkId`, `bucketKey`)
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `category_bucket_mappings` (
                        `frameworkId` TEXT NOT NULL,
                        `categoryId` INTEGER NOT NULL,
                        `bucketId` INTEGER NOT NULL,
                        PRIMARY KEY(`frameworkId`, `categoryId`),
                        FOREIGN KEY(`frameworkId`) REFERENCES `budget_frameworks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`bucketId`) REFERENCES `framework_buckets`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS `index_category_bucket_mappings_frameworkId` ON `category_bucket_mappings` (`frameworkId`)
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS `index_category_bucket_mappings_categoryId` ON `category_bucket_mappings` (`categoryId`)
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS `index_category_bucket_mappings_bucketId` ON `category_bucket_mappings` (`bucketId`)
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `tags` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `sms_inbox` ADD COLUMN `suggestedCreditCardId` INTEGER")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `sms_inbox` ADD COLUMN `suggestedTags` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    INSERT INTO categories (name, type, monthlyBudget, createdAt)
                    SELECT 'Debt', 'expense', NULL, COALESCE(datetime('now'), '')
                    WHERE NOT EXISTS (
                        SELECT 1 FROM categories
                        WHERE LOWER(TRIM(name)) = 'debt' AND LOWER(type) = 'expense'
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    UPDATE transactions
                    SET categoryId = (
                        SELECT id FROM categories
                        WHERE LOWER(TRIM(name)) = 'debt' AND LOWER(type) = 'expense'
                        ORDER BY id ASC LIMIT 1
                    )
                    WHERE LOWER(type) = 'expense'
                      AND (',' || LOWER(REPLACE(tags, ' ', '')) || ',') LIKE '%,debt,%'
                      AND (
                          categoryId IS NULL
                          OR categoryId IN (
                              SELECT id FROM categories WHERE LOWER(TRIM(name)) IN ('other', 'others')
                          )
                      )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_txnDate` ON `transactions` (`txnDate`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sms_inbox_status` ON `sms_inbox` (`status`)")
            }
        }

        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `recurring_transactions_new`")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recurring_transactions_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `accountId` INTEGER,
                        `toAccountId` INTEGER,
                        `creditCardId` INTEGER,
                        `categoryId` INTEGER,
                        `type` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `frequency` TEXT NOT NULL,
                        `scheduleKind` TEXT NOT NULL,
                        `totalInstallments` INTEGER,
                        `completedInstallments` INTEGER NOT NULL,
                        `principalAmount` REAL,
                        `interestRateApr` REAL,
                        `startDate` TEXT NOT NULL,
                        `nextDueDate` TEXT NOT NULL,
                        `note` TEXT,
                        `autoApply` INTEGER NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `createdAt` TEXT NOT NULL,
                        FOREIGN KEY(`creditCardId`) REFERENCES `credit_cards`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `recurring_transactions_new` (
                        `id`, `accountId`, `toAccountId`, `creditCardId`, `categoryId`, `type`, `amount`,
                        `frequency`, `scheduleKind`, `totalInstallments`, `completedInstallments`,
                        `principalAmount`, `interestRateApr`, `startDate`, `nextDueDate`, `note`,
                        `autoApply`, `isActive`, `createdAt`
                    )
                    SELECT
                        `id`, `accountId`, `toAccountId`, NULL, `categoryId`, `type`, `amount`,
                        `frequency`, 'standard', NULL, 0,
                        NULL, NULL, `startDate`, `nextDueDate`, `note`,
                        `autoApply`, `isActive`, `createdAt`
                    FROM `recurring_transactions`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `recurring_transactions`")
                db.execSQL("ALTER TABLE `recurring_transactions_new` RENAME TO `recurring_transactions`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_transactions_creditCardId` ON `recurring_transactions` (`creditCardId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_transactions_nextDueDate` ON `recurring_transactions` (`nextDueDate`)")
            }
        }

        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `recurring_transactions` ADD COLUMN `blocksCardLimit` INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `payment_reminders` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `amount` REAL,
                        `accountId` INTEGER,
                        `creditCardId` INTEGER,
                        `categoryId` INTEGER,
                        `frequency` TEXT NOT NULL DEFAULT 'monthly',
                        `dueDayOfMonth` INTEGER,
                        `nextDueDate` TEXT NOT NULL,
                        `remindDaysBefore` TEXT NOT NULL DEFAULT '3,1,0',
                        `snoozedUntil` TEXT,
                        `lastNotifiedDate` TEXT,
                        `lastPaidDate` TEXT,
                        `isActive` INTEGER NOT NULL DEFAULT 1,
                        `note` TEXT,
                        `createdAt` TEXT NOT NULL,
                        FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(`creditCardId`) REFERENCES `credit_cards`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_payment_reminders_accountId` ON `payment_reminders` (`accountId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_payment_reminders_categoryId` ON `payment_reminders` (`categoryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_payment_reminders_creditCardId` ON `payment_reminders` (`creditCardId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_payment_reminders_nextDueDate` ON `payment_reminders` (`nextDueDate`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_payment_reminders_isActive` ON `payment_reminders` (`isActive`)")
            }
        }

        val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    UPDATE categories
                    SET monthlyBudget = NULL
                    WHERE type = 'expense'
                      AND (
                        (LOWER(TRIM(name)) = 'food' AND ABS(monthlyBudget - 6000.0) < 0.01) OR
                        (LOWER(TRIM(name)) = 'transport' AND ABS(monthlyBudget - 2000.0) < 0.01) OR
                        (LOWER(TRIM(name)) = 'shopping' AND ABS(monthlyBudget - 3000.0) < 0.01) OR
                        (LOWER(TRIM(name)) = 'bills' AND ABS(monthlyBudget - 4000.0) < 0.01) OR
                        (LOWER(TRIM(name)) = 'entertainment' AND ABS(monthlyBudget - 1500.0) < 0.01) OR
                        (LOWER(TRIM(name)) = 'health' AND ABS(monthlyBudget - 2000.0) < 0.01)
                      )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "money_manager.db",
                )
                .addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                    MIGRATION_7_8,
                    MIGRATION_8_9,
                    MIGRATION_9_10,
                    MIGRATION_10_11,
                    MIGRATION_11_12,
                    MIGRATION_12_13,
                    MIGRATION_13_14,
                    MIGRATION_14_15,
                    MIGRATION_15_16,
                    MIGRATION_16_17,
                )
                .fallbackToDestructiveMigration()
                .addCallback(object : Callback() {
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        db.execSQL("PRAGMA foreign_keys = ON")
                    }
                }).build().also { instance = it }
            }
    }
}


