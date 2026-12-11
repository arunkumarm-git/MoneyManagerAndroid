package com.moneymanagement.app.notifications

import com.moneymanagement.app.data.PaymentReminder
import com.moneymanagement.app.data.advancePaymentReminderDueDate
import com.moneymanagement.app.data.parseReminderOffsets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class PaymentReminderLogicTest {

    private fun sampleReminder(
        nextDueDate: String = "2026-03-10",
        frequency: String = PaymentReminder.FREQUENCY_MONTHLY,
        dueDayOfMonth: Int? = null,
        remindDaysBefore: String = "3,1,0",
        snoozedUntil: String? = null,
        lastNotifiedDate: String? = null,
        isActive: Boolean = true,
    ) = PaymentReminder(
        id = 1L,
        title = "House Rent",
        amount = 15000.0,
        frequency = frequency,
        dueDayOfMonth = dueDayOfMonth,
        nextDueDate = nextDueDate,
        remindDaysBefore = remindDaysBefore,
        snoozedUntil = snoozedUntil,
        lastNotifiedDate = lastNotifiedDate,
        isActive = isActive,
        createdAt = "2026-01-01T00:00:00",
    )

    @Test
    fun parseReminderOffsets_parsesAndSortsUniqueNonNegative() {
        assertEquals(listOf(7, 3, 1, 0), parseReminderOffsets("1, 3, 0, 7, 3, -1"))
        assertEquals(listOf(0), parseReminderOffsets(""))
    }

    @Test
    fun advancePaymentReminderDueDate_clampsMonthEndWithAnchorDay() {
        val feb = advancePaymentReminderDueDate("2026-01-31", PaymentReminder.FREQUENCY_MONTHLY, dueDayOfMonth = 31)
        assertEquals("2026-02-28", feb)
        val mar = advancePaymentReminderDueDate(feb, PaymentReminder.FREQUENCY_MONTHLY, dueDayOfMonth = 31)
        assertEquals("2026-03-31", mar)
    }

    @Test
    fun shouldNotifyToday_matchesOffsetsAndOverdue() {
        val rem = sampleReminder(nextDueDate = "2026-03-10", remindDaysBefore = "3,1,0")
        assertNull(PaymentReminderEvaluator.shouldNotifyToday(rem, LocalDate.of(2026, 3, 6)))
        assertEquals(3L, PaymentReminderEvaluator.shouldNotifyToday(rem, LocalDate.of(2026, 3, 7)))
        assertNull(PaymentReminderEvaluator.shouldNotifyToday(rem, LocalDate.of(2026, 3, 8)))
        assertEquals(1L, PaymentReminderEvaluator.shouldNotifyToday(rem, LocalDate.of(2026, 3, 9)))
        assertEquals(0L, PaymentReminderEvaluator.shouldNotifyToday(rem, LocalDate.of(2026, 3, 10)))
        assertEquals(-2L, PaymentReminderEvaluator.shouldNotifyToday(rem, LocalDate.of(2026, 3, 12)))
    }

    @Test
    fun shouldNotifyToday_respectsSnoozeAndSameDayDedupe() {
        val snoozed = sampleReminder(nextDueDate = "2026-03-10", snoozedUntil = "2026-03-11")
        assertNull(PaymentReminderEvaluator.shouldNotifyToday(snoozed, LocalDate.of(2026, 3, 10)))
        assertEquals(-1L, PaymentReminderEvaluator.shouldNotifyToday(snoozed, LocalDate.of(2026, 3, 11)))

        val alreadyNotified = sampleReminder(nextDueDate = "2026-03-10", lastNotifiedDate = "2026-03-10")
        assertNull(PaymentReminderEvaluator.shouldNotifyToday(alreadyNotified, LocalDate.of(2026, 3, 10)))
    }
}
