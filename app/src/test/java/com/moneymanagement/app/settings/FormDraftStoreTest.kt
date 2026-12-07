package com.moneymanagement.app.settings

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class FormDraftStoreTest {

    @Before
    fun setUp() {
        FormDraftStore.clearAllDrafts()
    }

    @After
    fun tearDown() {
        FormDraftStore.clearAllDrafts()
    }

    @Test
    fun expenseIncomeAndCreditCardPurchaseDraftsRoundTripAndClearIndependently() {
        val expenseDraft = TransactionFormDraft(
            type = "expense",
            amountText = "1250",
            note = "Swiggy dinner",
            txnDate = "2026-12-06",
            accountId = null,
            categoryId = 3L,
            paySource = "card",
            creditCardId = 7L,
            tags = "Credit Card, UPI",
        )
        val incomeDraft = TransactionFormDraft(
            type = "income",
            amountText = "85000",
            note = "Salary bonus",
            txnDate = "2026-12-06",
            accountId = 1L,
            categoryId = 9L,
            paySource = "account",
            creditCardId = null,
            tags = "",
        )
        val cardPurchaseDraft = TransactionFormDraft(
            type = "expense",
            amountText = "4999",
            note = "Amazon cart",
            txnDate = "2026-12-06",
            accountId = null,
            categoryId = 4L,
            paySource = "card",
            creditCardId = 7L,
            tags = "Credit Card",
        )

        FormDraftStore.saveTransactionDraft("expense_new", expenseDraft)
        FormDraftStore.saveTransactionDraft("income_new", incomeDraft)
        FormDraftStore.saveTransactionDraft("card_purchase_7", cardPurchaseDraft)

        assertEquals(expenseDraft, FormDraftStore.getTransactionDraft("expense_new"))
        assertEquals(incomeDraft, FormDraftStore.getTransactionDraft("income_new"))
        assertEquals(cardPurchaseDraft, FormDraftStore.getTransactionDraft("card_purchase_7"))

        // Clearing one draft keeps other form drafts intact
        FormDraftStore.clearTransactionDraft("expense_new")
        assertNull(FormDraftStore.getTransactionDraft("expense_new"))
        assertNotNull(FormDraftStore.getTransactionDraft("income_new"))
        assertNotNull(FormDraftStore.getTransactionDraft("card_purchase_7"))
    }

    @Test
    fun blankTransactionDraftClearsStoredDraftInsteadOfPersistingEmptyState() {
        FormDraftStore.saveTransactionDraft(
            "expense_new",
            TransactionFormDraft(type = "expense", amountText = "250", note = "Tea"),
        )
        assertNotNull(FormDraftStore.getTransactionDraft("expense_new"))

        FormDraftStore.saveTransactionDraft(
            "expense_new",
            TransactionFormDraft(type = "expense", amountText = "", note = "", tags = ""),
        )
        assertNull(FormDraftStore.getTransactionDraft("expense_new"))
    }

    @Test
    fun creditCardDraftPreservesAllFieldsAcrossReturnAndClearsOnSaveOrDiscard() {
        val cardDraft = CreditCardFormDraft(
            cardName = "Tata neu",
            bankName = "HDFC",
            last4 = "8378",
            billingCycleDayText = "12",
            limitText = "150000",
            balanceText = "54023",
            totalDueText = "12000",
            minDueText = "600",
            dueDate = "2026-12-25",
            linkedAccountId = 1L,
            colorHex = "#7C3AED",
        )

        FormDraftStore.saveCreditCardDraft("add", cardDraft)
        assertEquals(cardDraft, FormDraftStore.getCreditCardDraft("add"))

        // Existing card edit draft uses separate key
        val editDraft = cardDraft.copy(limitText = "200000")
        FormDraftStore.saveCreditCardDraft("edit_7", editDraft)
        assertEquals(editDraft, FormDraftStore.getCreditCardDraft("edit_7"))

        FormDraftStore.clearCreditCardDraft("add")
        assertNull(FormDraftStore.getCreditCardDraft("add"))
        assertEquals(editDraft, FormDraftStore.getCreditCardDraft("edit_7"))
    }
}
