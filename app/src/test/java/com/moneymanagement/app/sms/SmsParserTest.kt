package com.moneymanagement.app.sms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsParserTest {

    @Test
    fun testHdfcDebitSms() {
        val body = "Rs. 1,499.00 debited from HDFC Bank A/c xx1234 on 18-AUG-26 to ZOMATO. Avail Bal: Rs 45,200.00"
        val result = SmsParser.parse("AD-HDFCBK", body)

        assertTrue(result.isFinancial)
        assertEquals(1499.0, result.amount, 0.001)
        assertEquals("expense", result.type)
        assertEquals("Food", result.suggestedCategory)
        assertTrue(result.merchantOrNote?.contains("ZOMATO", ignoreCase = true) == true)
        assertEquals("XX1234", result.accountReference)
    }

    @Test
    fun testSbiCreditSms() {
        val body = "Your A/c *9876 is credited with Rs 50,000.00 on 01-AUG-26 by Salary transfer. Avail Bal Rs 62,500."
        val result = SmsParser.parse("VK-SBIINB", body)

        assertTrue(result.isFinancial)
        assertEquals(50000.0, result.amount, 0.001)
        assertEquals("income", result.type)
        assertEquals("Salary", result.suggestedCategory)
        assertEquals("XX9876", result.accountReference)
    }

    @Test
    fun testIciciUpiDebit() {
        val body = "Dear Customer, your Acct ending 4321 has been debited for INR 350.00 on 18-Aug-26 towards SWIGGY. UPI Ref: 623456789."
        val result = SmsParser.parse("BZ-ICICIB", body)

        assertTrue(result.isFinancial)
        assertEquals(350.0, result.amount, 0.001)
        assertEquals("expense", result.type)
        assertEquals("Food", result.suggestedCategory)
        assertEquals("XX4321", result.accountReference)
    }

    @Test
    fun testAxisUberTransport() {
        val body = "Alert: Rs.420.50 spent on your Axis Bank Card ending in 5566 at UBER TRIP on 15-Aug-26."
        val result = SmsParser.parse("AX-AXISBK", body)

        assertTrue(result.isFinancial)
        assertEquals(420.50, result.amount, 0.001)
        assertEquals("expense", result.type)
        assertEquals("Transport", result.suggestedCategory)
        assertEquals("XX5566", result.accountReference)
    }

    @Test
    fun testAmazonShopping() {
        val body = "Rs 2,999.00 paid to AMAZON PAY INDIA on 10-Aug-26 from a/c *8888. Ref no 123456"
        val result = SmsParser.parse("AD-HDFCBK", body)

        assertTrue(result.isFinancial)
        assertEquals(2999.0, result.amount, 0.001)
        assertEquals("expense", result.type)
        assertEquals("Shopping", result.suggestedCategory)
        assertEquals("XX8888", result.accountReference)
    }

    @Test
    fun testOtpMessageIsIgnored() {
        val body = "123456 is your secret OTP for transaction of Rs 500.00 on HDFC card. Do not share with anyone."
        val result = SmsParser.parse("AD-HDFCBK", body)

        assertFalse("OTP messages must not be classified as financial transactions", result.isFinancial)
    }

    @Test
    fun testSpamPromoIsIgnored() {
        val body = "Congratulations! You have won Rs 50,000 cashback! Claim your loan offer now: http://spam.link"
        val result = SmsParser.parse("VK-PROMO", body)

        assertFalse("Promotional messages must not be classified as financial transactions", result.isFinancial)
    }

    @Test
    fun testBillDueNoticeIsIgnored() {
        val body = "Your Credit Card Statement is ready. Total due Rs 12,450.00, Minimum due Rs 1,000. Due date 25-Aug."
        val result = SmsParser.parse("AD-HDFCBK", body)

        assertFalse("Bill statement reminders without debit should be ignored for expenses", result.isFinancial)
    }

    @Test
    fun testHdfcCreditCardStatementBill() {
        val body = "Your HDFC Bank Credit Card statement for Card ending 1234 is generated. Total Amt Due: Rs 14,500.00, Min Amt Due: Rs 1,500.00, Payment Due Date: 25-AUG-2026."
        val bill = SmsParser.parseCreditCardBill("AD-HDFCBK", body)

        assertTrue(bill.isBillStatement)
        assertEquals(14500.0, bill.totalDue, 0.001)
        assertEquals(1500.0, bill.minDue, 0.001)
        assertEquals("1234", bill.cardLast4)
        assertEquals("2026-08-25", bill.dueDate)
        assertEquals("HDFC Bank", bill.bankName)
    }

    @Test
    fun testSbiCreditCardStatementBill() {
        val body = "Dear Customer, SBI Card ending in 9876 Total Due: Rs 8,250.50, Min Due: Rs 500, Due Date: 20/09/2026. Pay now."
        val bill = SmsParser.parseCreditCardBill("VK-SBIINB", body)

        assertTrue(bill.isBillStatement)
        assertEquals(8250.50, bill.totalDue, 0.001)
        assertEquals(500.0, bill.minDue, 0.001)
        assertEquals("9876", bill.cardLast4)
        assertEquals("2026-09-20", bill.dueDate)
    }

    @Test
    fun testIciciCreditCardStatementBill() {
        val body = "ICICI Bank Credit Card XX4321 Statement: Total Due Rs. 22,100, Due Date: 02-Oct-2026. Pay now to avoid charges."
        val bill = SmsParser.parseCreditCardBill("BZ-ICICIB", body)

        assertTrue(bill.isBillStatement)
        assertEquals(22100.0, bill.totalDue, 0.001)
        assertEquals("4321", bill.cardLast4)
        assertEquals("2026-10-02", bill.dueDate)
    }

    @Test
    fun testIobDebitSms() {
        val body = "Your a/c XXXXX12 debited for payee Muthukumar A for Rs. 1000.00 on 2026-08-18, ref 110034272801.If not you, report to your bank immediately-IOB."
        val result = SmsParser.parse("BV-IOBCHN-S", body)

        assertTrue(result.isFinancial)
        assertEquals(1000.0, result.amount, 0.001)
        assertEquals("expense", result.type)
        assertEquals("Other", result.suggestedCategory)
        assertEquals("Muthukumar A", result.merchantOrNote)
        assertEquals("XX12", result.accountReference)
    }

    @Test
    fun testVariousAmountFormats() {
        val sms1 = SmsParser.parse("AD-HDFCBK", "Rs. 1000.00 debited from A/c XX1234 to Store")
        assertEquals(1000.0, sms1.amount, 0.001)

        val sms2 = SmsParser.parse("AD-HDFCBK", "INR 10000.00 debited from A/c XX1234 to Store")
        assertEquals(10000.0, sms2.amount, 0.001)

        val sms3 = SmsParser.parse("AD-HDFCBK", "Rs 1,00,000.00 credited to A/c XX1234 by Salary")
        assertEquals(100000.0, sms3.amount, 0.001)

        val sms4 = SmsParser.parse("AD-HDFCBK", "₹ 500 debited from A/c XX1234 to Store")
        assertEquals(500.0, sms4.amount, 0.001)
    }

    @Test
    fun testHathwayPromotionalSmsIsIgnored() {
        val body = "Dear Customer, Activate UPI AutoPay for Hathway A/C 1322080092 and receive Rs.25 cashback(one time). Register now: https://hway.in/HATHWY/25d6d7"
        val result = SmsParser.parse("JD-HATHWY-P", body)

        assertFalse("Hathway promotional AutoPay cashback offer must NOT be treated as a transaction", result.isFinancial)
    }

    @Test
    fun testPromotionalRechargeOfferIsIgnored() {
        val body = "Recharge with Rs 299 to get 1.5GB/day and receive Rs 50 cashback. Offer valid till tomorrow!"
        val result = SmsParser.parse("AD-AIRTEL", body)

        assertFalse("Promotional recharge and cashback offers must be ignored", result.isFinancial)
    }

    @Test
    fun testUpiTxnCreditedIsIncome() {
        val body = "UPI txn of INR 100,000.00 credited to your A/c XX1234 on 01-Aug-2026 ref 123456789"
        val result = SmsParser.parse("VK-SBIINB", body)

        assertTrue(result.isFinancial)
        assertEquals(100000.0, result.amount, 0.001)
        assertEquals("income", result.type)
        assertEquals("XX1234", result.accountReference)
    }

    @Test
    fun testInterAccountTransferToYourAccountIsIncome() {
        val body = "INR 25,000.00 transferred to your A/c XX9999 from Rahul ref 987654"
        val result = SmsParser.parse("AD-HDFCBK", body)

        assertTrue(result.isFinancial)
        assertEquals(25000.0, result.amount, 0.001)
        assertEquals("income", result.type)
        assertEquals("XX9999", result.accountReference)
    }

    @Test
    fun testVedicStarterCategoryInference() {
        val sipSms = SmsParser.parse("AD-HDFCBK", "Rs. 5,000.00 debited from A/c XX1234 to ZERODHA BROKING on 10-Nov-26")
        assertTrue(sipSms.isFinancial)
        assertEquals("Investments & SIP", sipSms.suggestedCategory)

        val exactSipWordSms = SmsParser.parse("AD-HDFCBK", "Rs. 2,500.00 debited from A/c XX1234 for MONTHLY SIP on 10-Nov-26")
        assertTrue(exactSipWordSms.isFinancial)
        assertEquals("Investments & SIP", exactSipWordSms.suggestedCategory)

        val courseSms = SmsParser.parse("AD-HDFCBK", "Rs. 799.00 spent on card XX1234 at UDEMY ONLINE on 12-Nov-26")
        assertTrue(courseSms.isFinancial)
        assertEquals("Learning & Gifts", courseSms.suggestedCategory)

        val charitySms = SmsParser.parse("AD-HDFCBK", "Rs. 1,100.00 paid to MILAAP CHARITY from A/c XX1234 on 14-Nov-26")
        assertTrue(charitySms.isFinancial)
        assertEquals("Charity / Dāna", charitySms.suggestedCategory)

        // Ensure substring "sip" inside "Gossip" does not falsely trigger Investments & SIP
        val gossipSms = SmsParser.parse("AD-HDFCBK", "Rs. 300.00 paid to GOSSIP CORNER from A/c XX1234 on 14-Nov-26")
        assertTrue(gossipSms.isFinancial)
        assertEquals("Other", gossipSms.suggestedCategory)
    }
}


