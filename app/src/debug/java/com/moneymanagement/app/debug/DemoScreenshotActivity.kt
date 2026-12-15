package com.moneymanagement.app.debug

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.moneymanagement.app.MainActivity
import com.moneymanagement.app.MoneyManagerApplication
import com.moneymanagement.app.data.MoneyRepository
import com.moneymanagement.app.data.SmsInbox
import com.moneymanagement.app.data.Transaction
import com.moneymanagement.app.data.nowIso
import com.moneymanagement.app.settings.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Debug-only helper activity used to seed deterministic, non-personal demo data
 * and jump directly to target routes for clean store screenshot captures.
 */
class DemoScreenshotActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val shouldSeed = intent.getBooleanExtra("seed", false)
        val targetRoute = intent.getStringExtra("route") ?: "dashboard"
        val themeMode = intent.getStringExtra("theme")
        val currencySymbol = intent.getStringExtra("currency")

        lifecycleScope.launch {
            if (shouldSeed) {
                withContext(Dispatchers.IO) {
                    // Let Application startup coroutine settle before resetting & seeding.
                    delay(350)
                    val repository = (application as MoneyManagerApplication).repository
                    seedDemoDataset(repository)
                }
            }

            if (!themeMode.isNullOrBlank()) {
                AppSettings.setThemeMode(themeMode)
            }
            if (!currencySymbol.isNullOrBlank()) {
                AppSettings.setCurrencySymbol(currencySymbol)
            }

            // Dismiss any wrapped prompt for current month so dashboard stays clean unless requested.
            val today = LocalDate.now()
            val prevMonth = today.minusMonths(1)
            AppSettings.dismissWrappedForMonth("${prevMonth.year}-${prevMonth.monthValue.toString().padStart(2, '0')}")

            val mainIntent = Intent(this@DemoScreenshotActivity, MainActivity::class.java).apply {
                putExtra("navigate_to", targetRoute)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            startActivity(mainIntent)
            finish()
        }
    }

    private suspend fun seedDemoDataset(repository: MoneyRepository) {
        repository.resetAllData()

        // Configure clean UI state (no onboarding, no walkthrough overlays, no WhatsNew popup)
        AppSettings.setHasCompletedOnboarding(true)
        AppSettings.skipAllWalkthrough()
        AppSettings.markWhatsNewSeen()
        AppSettings.setPrivacyModeEnabled(false)
        AppSettings.setBiometricLockEnabled(false)
        AppSettings.setSmsTrackingEnabled(true)
        AppSettings.setCurrencySymbol("₹")
        AppSettings.setActiveFrameworkId("modern_50_30_20", markConfigured = true)
        AppSettings.setEmergencyTargetMonths(6)

        val today = LocalDate.now()
        for (daysAgo in 0L..5L) {
            AppSettings.recordNoSpendCheckIn(today.minusDays(daysAgo))
        }

        // Update baseline accounts & add realistic multi-account mix
        val baseAccounts = repository.getAllAccounts()
        val bankAcc = baseAccounts.firstOrNull { it.type == "bank" }
        val cashAcc = baseAccounts.firstOrNull { it.type == "cash" }

        val hdfcId = if (bankAcc != null) {
            repository.updateAccount(bankAcc.id, "HDFC Savings", "bank", 132000.0)
            bankAcc.id
        } else {
            repository.addAccount("HDFC Savings", "bank", 132000.0)
        }
        val iciciId = repository.addAccount("ICICI Salary", "bank", 54500.0)
        val upiWalletId = repository.addAccount("UPI Lite Wallet", "wallet", 6800.0)
        if (cashAcc != null) {
            repository.updateAccount(cashAcc.id, "Cash Wallet", "cash", 4200.0)
        }

        // Configure monthly category budgets
        val categories = repository.getAllCategories().associateBy { it.name }.toMutableMap()
        suspend fun setBudget(name: String, budget: Double) {
            categories[name]?.let { cat ->
                repository.updateCategory(cat.id, cat.name, cat.type, budget)
            }
        }
        setBudget("Food", 12000.0)
        setBudget("Transport", 5000.0)
        setBudget("Shopping", 8000.0)
        setBudget("Bills", 22000.0)
        setBudget("Entertainment", 4000.0)
        setBudget("Health", 4000.0)
        setBudget("Debt", 15000.0)
        setBudget("Other", 3000.0)
        val investId = repository.addCategory("Investments & SIP", "expense", 20000.0)

        fun catId(name: String): Long? = categories[name]?.id

        // Credit Cards
        val hdfcCardId = repository.addCreditCard(
            cardName = "HDFC Regalia",
            bankName = "HDFC Bank",
            lastFourDigits = "4821",
            creditLimit = 200000.0,
            currentBalance = 24800.0,
            totalDue = 18450.0,
            minDue = 1200.0,
            dueDate = today.plusDays(6).toString(),
            billingCycleDay = 15,
            colorHex = "#1E293B",
            linkedAccountId = hdfcId,
        )
        repository.addCreditCard(
            cardName = "Axis Ace",
            bankName = "Axis Bank",
            lastFourDigits = "9034",
            creditLimit = 100000.0,
            currentBalance = 8400.0,
            totalDue = 6200.0,
            minDue = 500.0,
            dueDate = today.plusDays(14).toString(),
            billingCycleDay = 22,
            colorHex = "#7C3AED",
            linkedAccountId = iciciId,
        )

        // 6 months of clean transactions for rich Reports trends & current-month breakdown
        val salaryCatId = catId("Salary")
        val otherIncomeCatId = catId("Other Income")
        val foodId = catId("Food")
        val transportId = catId("Transport")
        val shoppingId = catId("Shopping")
        val billsId = catId("Bills")
        val entertainmentId = catId("Entertainment")
        val healthId = catId("Health")
        val debtCatId = catId("Debt")

        for (monthsBack in 5 downTo 1) {
            val mDate = today.minusMonths(monthsBack.toLong()).withDayOfMonth(1)
            val mEnd = mDate.lengthOfMonth()
            fun day(d: Int) = mDate.withDayOfMonth(d.coerceAtMost(mEnd)).toString()

            repository.addTransaction(iciciId, Transaction.TYPE_INCOME, 118000.0, day(1), salaryCatId, null, note = "Monthly Salary")
            if (monthsBack % 2 == 0) {
                repository.addTransaction(hdfcId, Transaction.TYPE_INCOME, 12500.0, day(14), otherIncomeCatId, null, note = "Consulting Bonus")
            }
            repository.addTransaction(hdfcId, Transaction.TYPE_EXPENSE, 16500.0, day(5), billsId, null, note = "House Rent")
            repository.addTransaction(hdfcId, Transaction.TYPE_EXPENSE, 2350.0 + monthsBack * 120, day(8), billsId, null, note = "Electricity & Fiber")
            repository.addTransaction(hdfcId, Transaction.TYPE_EXPENSE, 15000.0, day(10), investId, null, note = "Index Fund SIP")
            repository.addTransaction(hdfcId, Transaction.TYPE_EXPENSE, 6800.0 + monthsBack * 350, day(12), foodId, null, note = "Groceries & Dining")
            repository.addTransaction(upiWalletId, Transaction.TYPE_EXPENSE, 2900.0 + monthsBack * 180, day(16), transportId, null, note = "Metro & Fuel")
            repository.addTransaction(null, Transaction.TYPE_EXPENSE, 4200.0 + monthsBack * 400, day(19), shoppingId, null, creditCardId = hdfcCardId, note = "Apparel & Essentials", tags = Transaction.TAG_CREDIT_CARD)
            repository.addTransaction(hdfcId, Transaction.TYPE_EXPENSE, 1800.0 + monthsBack * 150, day(22), entertainmentId, null, note = "Movies & OTT")
            repository.addTransaction(hdfcId, Transaction.TYPE_EXPENSE, 1400.0, day(25), healthId, null, note = "Pharmacy & Wellness")
        }

        // Current month transactions (dated safely <= today)
        val firstOfMonth = today.withDayOfMonth(1)
        fun currentMonthDate(targetDay: Int): String {
            val d = firstOfMonth.withDayOfMonth(targetDay.coerceAtMost(today.dayOfMonth))
            return d.toString()
        }

        repository.addTransaction(iciciId, Transaction.TYPE_INCOME, 118000.0, firstOfMonth.toString(), salaryCatId, null, note = "Monthly Salary")
        repository.addTransaction(hdfcId, Transaction.TYPE_INCOME, 8500.0, currentMonthDate(4), otherIncomeCatId, null, note = "Freelance Design")
        repository.addTransaction(hdfcId, Transaction.TYPE_EXPENSE, 16500.0, currentMonthDate(5), billsId, null, note = "House Rent")
        repository.addTransaction(hdfcId, Transaction.TYPE_EXPENSE, 15000.0, currentMonthDate(6), investId, null, note = "Nifty 50 Index SIP")
        repository.addTransaction(hdfcId, Transaction.TYPE_EXPENSE, 2450.0, currentMonthDate(7), billsId, null, note = "Electricity & Fiber WiFi")
        repository.addTransaction(hdfcId, Transaction.TYPE_EXPENSE, 6500.0, currentMonthDate(8), debtCatId, null, note = "Education Loan EMI")
        repository.addTransaction(upiWalletId, Transaction.TYPE_EXPENSE, 2850.0, today.minusDays(4).toString(), foodId, null, note = "Fresh Market Groceries")
        repository.addTransaction(null, Transaction.TYPE_EXPENSE, 3299.0, today.minusDays(3).toString(), shoppingId, null, creditCardId = hdfcCardId, note = "Running Shoes", tags = Transaction.TAG_CREDIT_CARD)
        repository.addTransaction(upiWalletId, Transaction.TYPE_EXPENSE, 1420.0, today.minusDays(2).toString(), foodId, null, note = "Blue Tokai & Dinner")
        repository.addTransaction(upiWalletId, Transaction.TYPE_EXPENSE, 1240.0, today.minusDays(1).toString(), transportId, null, note = "Metro Pass & Cab")
        repository.addTransaction(hdfcId, Transaction.TYPE_EXPENSE, 890.0, today.toString(), healthId, null, note = "Apollo Pharmacy")
        repository.addTransaction(upiWalletId, Transaction.TYPE_EXPENSE, 640.0, today.toString(), entertainmentId, null, note = "IMAX Tickets")

        // Emergency Safety Net Allocations (Total ₹4,20,000 across 4 storage tiers)
        repository.addEmergencyFundAllocation(
            name = "High-Yield Savings",
            institution = "HDFC Bank",
            storageType = "bank_savings",
            amount = 115000.0,
            returnRate = 4.0,
            notes = "Instant UPI & ATM liquidity",
            linkedAccountId = hdfcId,
        )
        repository.addEmergencyFundAllocation(
            name = "Liquid Mutual Fund",
            institution = "Parag Parikh MF",
            storageType = "liquid_fund",
            amount = 165000.0,
            returnRate = 6.9,
            notes = "T+1 instant redemption up to ₹50K",
        )
        repository.addEmergencyFundAllocation(
            name = "Sweep-In Fixed Deposit",
            institution = "SBI Bank",
            storageType = "fixed_deposit",
            amount = 120000.0,
            returnRate = 7.25,
            notes = "Zero lock-in emergency FD",
        )
        repository.addEmergencyFundAllocation(
            name = "Home Cash Reserve",
            institution = "Physical Cash",
            storageType = "cash",
            amount = 20000.0,
            notes = "Offline outage backup",
        )

        // Debts (for Avalanche vs Snowball planner)
        repository.addDebt(
            name = "HDFC Regalia Card",
            debtType = "credit_card",
            balance = 24800.0,
            interestRateApr = 36.0,
            minPayment = 2500.0,
            linkedCreditCardId = hdfcCardId,
            colorHex = "#F43F5E",
        )
        repository.addDebt(
            name = "Two-Wheeler Loan",
            debtType = "auto_loan",
            balance = 42000.0,
            interestRateApr = 11.5,
            minPayment = 3200.0,
            colorHex = "#F59E0B",
        )
        repository.addDebt(
            name = "Education Loan",
            debtType = "student_loan",
            balance = 145000.0,
            interestRateApr = 8.9,
            minPayment = 6500.0,
            colorHex = "#6366F1",
        )

        // Savings Goals
        repository.addSavingsGoal(
            name = "Japan Autumn Trip",
            targetAmount = 150000.0,
            currentAmount = 96000.0,
            targetDate = today.plusDays(150).toString(),
            colorHex = "#6366F1",
        )
        repository.addSavingsGoal(
            name = "MacBook Pro Upgrade",
            targetAmount = 180000.0,
            currentAmount = 112000.0,
            targetDate = today.plusDays(210).toString(),
            colorHex = "#10B981",
        )
        repository.addSavingsGoal(
            name = "Home Downpayment",
            targetAmount = 800000.0,
            currentAmount = 340000.0,
            targetDate = today.plusDays(540).toString(),
            colorHex = "#06B6D4",
        )

        // Recurring Bills & Salary
        repository.addRecurringTransaction(
            accountId = iciciId,
            toAccountId = null,
            categoryId = salaryCatId,
            type = Transaction.TYPE_INCOME,
            amount = 118000.0,
            frequency = "monthly",
            startDate = firstOfMonth.toString(),
            nextDueDate = firstOfMonth.plusMonths(1).toString(),
            note = "Monthly Salary",
        )
        repository.addRecurringTransaction(
            accountId = hdfcId,
            toAccountId = null,
            categoryId = billsId,
            type = Transaction.TYPE_EXPENSE,
            amount = 16500.0,
            frequency = "monthly",
            startDate = firstOfMonth.toString(),
            nextDueDate = today.plusDays(5).toString(),
            note = "House Rent",
        )
        repository.addRecurringTransaction(
            accountId = hdfcId,
            toAccountId = null,
            categoryId = investId,
            type = Transaction.TYPE_EXPENSE,
            amount = 15000.0,
            frequency = "monthly",
            startDate = firstOfMonth.toString(),
            nextDueDate = today.plusDays(8).toString(),
            note = "Nifty 50 Index SIP",
        )
        repository.addRecurringTransaction(
            accountId = upiWalletId,
            toAccountId = null,
            categoryId = billsId,
            type = Transaction.TYPE_EXPENSE,
            amount = 999.0,
            frequency = "monthly",
            startDate = firstOfMonth.toString(),
            nextDueDate = today.plusDays(11).toString(),
            note = "Fiber Broadband",
        )

        // Pending Bank & UPI SMS Inbox items
        val createdNow = nowIso()
        repository.addAllSmsInbox(
            listOf(
                SmsInbox(
                    sender = "HDFCBK",
                    rawBody = "Rs. 640.00 debited from A/c **4821 on ${today} to VPA swiggy@okaxis (UPI Ref 432198765412).",
                    amount = 640.0,
                    type = Transaction.TYPE_EXPENSE,
                    suggestedCategory = "Food",
                    suggestedAccountId = hdfcId,
                    merchantOrNote = "Swiggy Order",
                    accountReference = "4821",
                    txnDate = today.toString(),
                    status = "PENDING",
                    smsHash = "demo_sms_1_${today}",
                    createdAt = createdNow,
                ),
                SmsInbox(
                    sender = "ICICIB",
                    rawBody = "Spent Rs. 1,299.00 on ICICI Bank Card **9034 at AMAZON INDIA on ${today}. Avl Lmt Rs. 91,600.",
                    amount = 1299.0,
                    type = Transaction.TYPE_EXPENSE,
                    suggestedCategory = "Shopping",
                    suggestedAccountId = iciciId,
                    merchantOrNote = "Amazon India",
                    accountReference = "9034",
                    txnDate = today.toString(),
                    status = "PENDING",
                    smsHash = "demo_sms_2_${today}",
                    createdAt = createdNow,
                ),
                SmsInbox(
                    sender = "SBIINB",
                    rawBody = "Your A/c X3109 is credited by Rs. 4,500.00 on ${today.minusDays(1)} towards Equity Dividend.",
                    amount = 4500.0,
                    type = Transaction.TYPE_INCOME,
                    suggestedCategory = "Other Income",
                    suggestedAccountId = hdfcId,
                    merchantOrNote = "Equity Dividend",
                    accountReference = "3109",
                    txnDate = today.minusDays(1).toString(),
                    status = "PENDING",
                    smsHash = "demo_sms_3_${today}",
                    createdAt = createdNow,
                ),
                SmsInbox(
                    sender = "AXISBK",
                    rawBody = "INR 385.00 debited from A/c XX7712 via UPI/Uber India on ${today.minusDays(1)}.",
                    amount = 385.0,
                    type = Transaction.TYPE_EXPENSE,
                    suggestedCategory = "Transport",
                    suggestedAccountId = upiWalletId,
                    merchantOrNote = "Uber Ride",
                    accountReference = "7712",
                    txnDate = today.minusDays(1).toString(),
                    status = "PENDING",
                    smsHash = "demo_sms_4_${today}",
                    createdAt = createdNow,
                ),
            )
        )
    }
}
