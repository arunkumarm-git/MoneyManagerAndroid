package com.moneymanagement.app.sms

import com.moneymanagement.app.data.CreditCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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

    @Test
    fun testNumericReferenceNotUsedAsMerchantAndCardMatchingWorks() {
        val numericSms = SmsParser.parse(
            "JD-IOBCHN-T",
            "Rs 10,000.00 debited from A/c XX8312 for payee 670510 on 05-Dec-26",
        )
        assertTrue(numericSms.isFinancial)
        assertEquals("SMS Txn (IOB)", numericSms.merchantOrNote)
        assertFalse(numericSms.isCardLikely)

        val ccSms = SmsParser.parse(
            "AD-HDFCBK",
            "Spent Rs.2,450.00 On HDFC Credit Card ending 8378 at AMAZON on 05-Dec-26",
        )
        assertTrue(ccSms.isFinancial)
        assertTrue(ccSms.isCardLikely)
        assertEquals("XX8378", ccSms.accountReference)

        val debitCardSms = SmsParser.parse(
            "AD-HDFCBK",
            "Rs.500.00 spent on your Debit Card ending 8378 at COFFEE SHOP",
        )
        assertTrue(debitCardSms.isFinancial)
        assertFalse(debitCardSms.isCardLikely)

        val tataNeu = CreditCard(
            id = 7L,
            cardName = "Tata neu",
            bankName = "HDFC",
            lastFourDigits = "8378",
            creditLimit = 150_000.0,
            currentBalance = 54_023.0,
            createdAt = "2026-12-01T10:00:00",
        )
        assertEquals(
            tataNeu,
            SmsParser.findMatchingCreditCard(
                creditCards = listOf(tataNeu),
                accountReference = "XX8378",
                rawBody = "Spent Rs.2,450.00 On HDFC Credit Card ending 8378 at AMAZON",
                type = "expense",
            ),
        )
        assertNull(
            SmsParser.findMatchingCreditCard(
                creditCards = listOf(tataNeu),
                accountReference = "XX8378",
                rawBody = "Rs.500 spent on Debit Card ending 8378",
                type = "expense",
            ),
        )
        assertNull(
            SmsParser.findMatchingCreditCard(
                creditCards = listOf(tataNeu),
                accountReference = "XX8378",
                rawBody = "Refund credited on Card ending 8378",
                type = "income",
            ),
        )
    }

    @Test
    fun testIndianCardSmsPhrasingsTagsAndBillDueDates() {
        val icici = SmsParser.parse(
            "VM-ICICIB",
            "Your ICICI Bank Credit Card XX4321 has been used for a transaction of Rs. 2,499.00 on 06-Dec-26. Info: AMAZON.",
        )
        assertTrue(icici.isFinancial)
        assertEquals("expense", icici.type)
        assertEquals(2499.0, icici.amount, 0.01)
        assertEquals("AMAZON", icici.merchantOrNote)
        assertEquals("Shopping", icici.suggestedCategory)
        assertTrue(icici.isCardLikely)
        assertTrue(icici.suggestedTags.contains("Credit Card"))

        val sbiFuel = SmsParser.parse(
            "VK-SBICRD",
            "Thank you for using your SBI Card ending 9876 for Rs. 1,500.00 at HPCL PETROL PUMP on 06-Dec-26. Avl Lmt Rs. 48,500.",
        )
        assertTrue(sbiFuel.isFinancial)
        assertEquals("expense", sbiFuel.type)
        assertEquals("Transport", sbiFuel.suggestedCategory)
        assertTrue(sbiFuel.isCardLikely)
        assertTrue(sbiFuel.suggestedTags.contains("Credit Card"))
        assertTrue(sbiFuel.suggestedTags.contains("Fuel"))

        val upiFood = SmsParser.parse(
            "AD-HDFCBK",
            "Txn of Rs.450.00 on HDFC Credit Card XX8378 at SWIGGY via UPI. Avl Limit: Rs 95000",
        )
        assertTrue(upiFood.isFinancial)
        assertEquals("Food", upiFood.suggestedCategory)
        assertTrue(upiFood.suggestedTags.contains("Credit Card"))
        assertTrue(upiFood.suggestedTags.contains("UPI"))

        // Bank/Card name fallback when SMS omits last 4 digits
        val regalia = CreditCard(
            id = 11L,
            cardName = "Regalia Gold",
            bankName = "Axis",
            lastFourDigits = "1122",
            creditLimit = 200_000.0,
            currentBalance = 12_000.0,
            createdAt = "2026-12-01T10:00:00",
        )
        val matchedByBank = SmsParser.findMatchingCreditCard(
            creditCards = listOf(regalia),
            accountReference = null,
            rawBody = "Spent INR 999 on your Axis Bank Credit Card at ZOMATO",
            type = "expense",
        )
        assertEquals(regalia, matchedByBank)

        // ISO due date parsing in credit card bill statement
        val bill = SmsParser.parseCreditCardBill(
            sender = "VK-SBICRD",
            body = "SBI Card Statement: Total Due Rs. 12,450.00, Min Due Rs. 625.00, Payment Due Date: 2026-12-25.",
        )
        assertTrue(bill.isBillStatement)
        assertEquals(12450.0, bill.totalDue, 0.01)
        assertEquals(625.0, bill.minDue, 0.01)
        assertEquals("2026-12-25", bill.dueDate)
    }

    @Test
    fun testConflictingCardLast4NeverMatchesWrongCardAndDebtCategoryInferred() {
        val hdfcTataNeu = CreditCard(
            id = 7L,
            cardName = "Tata neu",
            bankName = "HDFC",
            lastFourDigits = "8378",
            creditLimit = 150_000.0,
            currentBalance = 54_023.0,
            createdAt = "2026-12-01T10:00:00",
        )

        // Bank account XX8312 must NOT match Tata neu ••8378 (even with stale suggestion id)
        assertNull(
            SmsParser.findMatchingCreditCard(
                creditCards = listOf(hdfcTataNeu),
                accountReference = "XX8312",
                rawBody = "Rs 10,000.00 debited from A/c XX8312 for payee 670510",
                type = "expense",
                suggestedCreditCardId = 7L,
            ),
        )

        // Another HDFC card XX1111 must NOT fall back to HDFC bank name match for Tata neu ••8378
        assertNull(
            SmsParser.findMatchingCreditCard(
                creditCards = listOf(hdfcTataNeu),
                accountReference = "XX1111",
                rawBody = "Spent Rs 950.00 on HDFC Bank Credit Card XX1111 at SWIGGY",
                type = "expense",
                suggestedCreditCardId = 7L,
            ),
        )

        // Exact XX8378 matches cleanly
        assertEquals(
            hdfcTataNeu,
            SmsParser.findMatchingCreditCard(
                creditCards = listOf(hdfcTataNeu),
                accountReference = "XX8378",
                rawBody = "Spent Rs 950.00 on HDFC Bank Credit Card XX8378 at SWIGGY",
                type = "expense",
            ),
        )

        // Debt / EMI SMS category detection + false-positive guard
        val emiSms = SmsParser.parse(
            "AD-HDFCBK",
            "Rs. 8,500.00 debited from A/c XX8312 towards Bajaj Finserv Loan EMI.",
        )
        assertTrue(emiSms.isFinancial)
        assertEquals("Debt", emiSms.suggestedCategory)

        val nonEmiWordSms = SmsParser.parse(
            "AD-HDFCBK",
            "Rs. 450.00 paid to Premier Studio from A/c XX8312.",
        )
        assertTrue(nonEmiWordSms.isFinancial)
        assertEquals("Other", nonEmiWordSms.suggestedCategory)
    }

    @Test
    fun testHdfcMultilineCardUpiSmsWithoutOfOrMerchantDetectedCleanly() {
        val hdfcTataNeu = CreditCard(
            id = 7L,
            cardName = "Tata neu",
            bankName = "HDFC",
            lastFourDigits = "8378",
            creditLimit = 150_000.0,
            currentBalance = 54_023.0,
            createdAt = "2026-12-01T10:00:00",
        )

        val smsNa = """
            Txn Rs.2427.00
            On HDFC Bank Card 8378
            At NA 
            by UPI 6340
            On 06-12
            Not You?
            Call 18002586161/SMS BLOCK CC 8378 to 7308080808
        """.trimIndent()

        val parsed = SmsParser.parse("JX-HDFCBK-S", smsNa)
        assertTrue("Multiline HDFC Txn Rs Card/UPI SMS must be detected", parsed.isFinancial)
        assertEquals("expense", parsed.type)
        assertEquals(2427.0, parsed.amount, 0.001)
        assertEquals("XX8378", parsed.accountReference)
        assertTrue(parsed.isCardLikely)
        assertEquals("UPI Payment (HDFC Bank)", parsed.merchantOrNote)
        assertEquals(
            hdfcTataNeu,
            SmsParser.findMatchingCreditCard(
                creditCards = listOf(hdfcTataNeu),
                accountReference = parsed.accountReference,
                rawBody = smsNa,
                type = parsed.type,
            ),
        )

        val smsWithMerchant = """
            Txn Rs.450.00
            On HDFC Bank Card 8378
            At SWIGGY
            by UPI 6340
            On 06-12
            Not You?
            Call 18002586161/SMS BLOCK CC 8378 to 7308080808
        """.trimIndent()
        val parsedMerchant = SmsParser.parse("JX-HDFCBK-S", smsWithMerchant)
        assertTrue(parsedMerchant.isFinancial)
        assertEquals("SWIGGY", parsedMerchant.merchantOrNote)
        assertEquals("Food", parsedMerchant.suggestedCategory)
        assertEquals("XX8378", parsedMerchant.accountReference)
    }

    @Test
    fun testHdfcSpentAssplCard8348SmsWithInlineIsoTimestampAndMinusPSender() {
        val hdfcCard = CreditCard(
            id = 9L,
            cardName = "HDFC Millennia",
            bankName = "HDFC Bank",
            lastFourDigits = "8348",
            creditLimit = 100_000.0,
            currentBalance = 0.0,
            createdAt = "2026-12-01T10:00:00",
        )
        val smsBody =
            "Spent Rs.1690 On HDFC Bank Card 8348 At ASSPL On 2026-12-11:09:07:14.Not You? To Block+Reissue Call 1806161/SMS BLOCK CC 8348 to 73080808"

        for (sender in listOf("AD-HDFCBK", "JX-HDFCBK-S", "AX-HDFCBK-P")) {
            val parsed = SmsParser.parse(sender, smsBody, 1_796_980_000_000L)
            assertTrue("SMS from $sender must be detected", parsed.isFinancial)
            assertEquals("expense", parsed.type)
            assertEquals(1690.0, parsed.amount, 0.001)
            assertEquals("XX8348", parsed.accountReference)
            assertTrue(parsed.isCardLikely)
            assertEquals("ASSPL", parsed.merchantOrNote)
            assertEquals("Shopping", parsed.suggestedCategory)
            assertEquals("2026-12-11T09:07:14", parsed.txnDate)
            assertEquals(
                hdfcCard,
                SmsParser.findMatchingCreditCard(
                    creditCards = listOf(hdfcCard),
                    accountReference = parsed.accountReference,
                    rawBody = smsBody,
                    type = parsed.type,
                ),
            )
        }

        // Pure promotional -P SMS without explicit alert still remains ignored
        val promoMinusP = SmsParser.parse(
            "VM-HDFCBK-P",
            "Exclusive offer! Get 10% cashback when you spend Rs.1000 on your HDFC Bank Card today. Click https://example.com",
        )
        assertFalse(promoMinusP.isFinancial)

        // Candidate minute hashes span bucket -1, 0, +1 around minute boundary
        val boundaryTs = 60_000L * 1000L
        val adjacentTs = boundaryTs - 10L
        val boundaryParsed = SmsParser.parse("AD-HDFCBK", smsBody, boundaryTs)
        val candidatesFromAdjacent = SmsParser.candidateSmsHashes("AD-HDFCBK", smsBody, adjacentTs)
        assertTrue(boundaryParsed.smsHash in candidatesFromAdjacent)
    }
}


