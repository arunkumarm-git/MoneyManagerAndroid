package com.moneymanagement.app.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.moneymanagement.app.MoneyManagerApplication
import com.moneymanagement.app.R
import com.moneymanagement.app.billing.EntitlementManager
import com.moneymanagement.app.data.Calculations
import com.moneymanagement.app.data.SmsInbox
import com.moneymanagement.app.data.nowIso
import com.moneymanagement.app.data.preferredDefaultAccount
import com.moneymanagement.app.notifications.NotificationHelper
import com.moneymanagement.app.settings.AppSettings
import com.moneymanagement.app.settings.LocaleHelper
import com.moneymanagement.app.ui.common.DisplayNameMapper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        // Ensure EntitlementManager & AppSettings are initialized
        EntitlementManager.init(context)
        AppSettings.init(context)
        if (!AppSettings.smsTrackingEnabled.value || !EntitlementManager.hasProAccess) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val app = context.applicationContext as? MoneyManagerApplication ?: return
        val repository = app.repository
        val localizedContext = LocaleHelper.localizedContext(context)
        NotificationHelper.createChannel(localizedContext)

        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Combine multipart SMS segments from same sender
                val sender = messages[0].originatingAddress ?: "Unknown"
                val body = messages.joinToString("") { it.messageBody ?: "" }
                val timestamp = messages[0].timestampMillis

                val parsed = SmsParser.parse(sender, body, timestamp)
                if (parsed.isFinancial) {
                    val isDuplicate = repository.isSmsDuplicate(sender, body, timestamp, parsed.smsHash)
                    if (!isDuplicate) {
                        val accounts = repository.getAllAccounts()
                        val categories = repository.getAllCategories()
                        val existingCards = repository.getAllCreditCards()

                        // Match credit card first if card last-4 reference matches an expense SMS
                        val matchedCard = SmsParser.findMatchingCreditCard(
                            creditCards = existingCards,
                            accountReference = parsed.accountReference,
                            rawBody = body,
                            type = parsed.type,
                        )

                        // Match suggested account or fallback to preferred bank account (only when not a card spend)
                        val matchedAccount = if (matchedCard != null) {
                            null
                        } else {
                            accounts.find { acc ->
                                parsed.accountReference != null && acc.name.contains(parsed.accountReference.replace("XX", ""), ignoreCase = true)
                            } ?: preferredDefaultAccount(accounts)
                        }

                        // Match suggested category or fallback to Other
                        val matchedCategory = categories.find { cat ->
                            cat.name.equals(parsed.suggestedCategory, ignoreCase = true) &&
                            cat.type.equals(parsed.type, ignoreCase = true)
                        } ?: categories.find { cat ->
                            (cat.name.equals("Other", ignoreCase = true) || cat.name.equals("Others", ignoreCase = true) || cat.name.equals("Other Income", ignoreCase = true)) &&
                            cat.type.equals(parsed.type, ignoreCase = true)
                        } ?: categories.firstOrNull { it.type == parsed.type }

                        val autoApprove = AppSettings.autoApproveSms.value

                        if (autoApprove && (matchedCard != null || matchedAccount != null)) {
                            // Instant auto-insertion onto matched card or bank account
                            val resolvedTags = SmsParser.mergeCardTag(parsed.suggestedTags, matchedCard != null)
                            val smsInbox = SmsInbox(
                                sender = sender,
                                rawBody = body,
                                amount = parsed.amount,
                                type = parsed.type,
                                suggestedCategory = matchedCategory?.name ?: parsed.suggestedCategory,
                                suggestedAccountId = matchedAccount?.id,
                                suggestedCreditCardId = matchedCard?.id,
                                suggestedTags = resolvedTags,
                                merchantOrNote = parsed.merchantOrNote,
                                accountReference = parsed.accountReference,
                                txnDate = parsed.txnDate,
                                status = "APPROVED",
                                smsHash = parsed.smsHash,
                                createdAt = nowIso(),
                            )
                            if (repository.addSmsInbox(smsInbox) > 0L) {
                                repository.addTransaction(
                                    accountId = matchedAccount?.id,
                                    type = parsed.type,
                                    amount = parsed.amount,
                                    txnDate = parsed.txnDate,
                                    categoryId = matchedCategory?.id,
                                    toAccountId = null,
                                    creditCardId = matchedCard?.id,
                                    note = parsed.merchantOrNote ?: localizedContext.getString(R.string.sms_auto_tracked_note),
                                    tags = resolvedTags,
                                )

                                val currency = AppSettings.currencySymbol.value
                                val typeOrMerchant = parsed.merchantOrNote
                                    ?: DisplayNameMapper.transactionTypeLabel(localizedContext, parsed.type)
                                val targetDisplayName = matchedCard?.cardName
                                    ?: DisplayNameMapper.accountName(localizedContext, matchedAccount!!.name)
                                NotificationHelper.showSmsNotification(
                                    localizedContext,
                                    localizedContext.getString(R.string.sms_notif_auto_title),
                                    localizedContext.getString(
                                        R.string.sms_notif_auto_msg,
                                        currency,
                                        parsed.amount.toString(),
                                        typeOrMerchant,
                                        targetDisplayName,
                                    ),
                                )
                                if (matchedCard != null && parsed.type == "expense") {
                                    NotificationHelper.checkAndNotifyCardUtilization(
                                        localizedContext,
                                        repository,
                                        matchedCard.id,
                                    )
                                }
                            }
                        } else {
                            // Queue to Pending Review Inbox
                            val resolvedTags = SmsParser.mergeCardTag(parsed.suggestedTags, matchedCard != null)
                            val smsInbox = SmsInbox(
                                sender = sender,
                                rawBody = body,
                                amount = parsed.amount,
                                type = parsed.type,
                                suggestedCategory = matchedCategory?.name ?: parsed.suggestedCategory,
                                suggestedAccountId = matchedAccount?.id,
                                suggestedCreditCardId = matchedCard?.id,
                                suggestedTags = resolvedTags,
                                merchantOrNote = parsed.merchantOrNote,
                                accountReference = parsed.accountReference,
                                txnDate = parsed.txnDate,
                                status = "PENDING",
                                smsHash = parsed.smsHash,
                                createdAt = nowIso(),
                            )
                            if (repository.addSmsInbox(smsInbox) > 0L) {
                                val currency = AppSettings.currencySymbol.value
                                val merchantLabel = parsed.merchantOrNote
                                    ?: localizedContext.getString(R.string.sms_notif_merchant_fallback)

                                NotificationHelper.showSmsNotification(
                                    localizedContext,
                                    localizedContext.getString(R.string.sms_notif_new_title),
                                    localizedContext.getString(
                                        R.string.sms_notif_new_msg,
                                        currency,
                                        parsed.amount.toString(),
                                        merchantLabel,
                                    ),
                                )
                                if (matchedCard != null && parsed.type == "expense") {
                                    NotificationHelper.notifyCardUtilizationIfNeeded(
                                        context = localizedContext,
                                        card = matchedCard,
                                        pendingDelta = parsed.amount,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Check if it's a Credit Card Bill Statement
                    val bill = SmsParser.parseCreditCardBill(sender, body, timestamp)
                    if (bill.isBillStatement) {
                        val existingCards = repository.getAllCreditCards()
                        val matchedCard = if (bill.cardLast4 != null) {
                            existingCards.find { it.lastFourDigits == bill.cardLast4 }
                        } else {
                            existingCards.find { it.bankName.equals(bill.bankName, ignoreCase = true) }
                        }

                        val currency = AppSettings.currencySymbol.value
                        if (matchedCard != null) {
                            repository.updateCreditCardBillStatement(
                                id = matchedCard.id,
                                totalDue = bill.totalDue,
                                minDue = bill.minDue,
                                dueDate = bill.dueDate,
                            )
                            NotificationHelper.showSmsNotification(
                                localizedContext,
                                localizedContext.getString(R.string.sms_notif_cc_bill_title),
                                localizedContext.getString(
                                    R.string.sms_notif_cc_bill_msg,
                                    matchedCard.cardName,
                                    currency,
                                    bill.totalDue.toString(),
                                    bill.dueDate ?: localizedContext.getString(R.string.sms_notif_due_fallback),
                                ),
                            )

                            // Check linked bank balance deficit
                            if (matchedCard.linkedAccountId != null) {
                                val accounts = repository.getAllAccounts()
                                val linkedAcc = accounts.find { it.id == matchedCard.linkedAccountId }
                                if (linkedAcc != null) {
                                    val txns = repository.getAllTransactions()
                                    val bankBal = Calculations.calculateAccountBalance(linkedAcc, txns)
                                    if (bankBal < bill.totalDue) {
                                        val deficit = bill.totalDue - bankBal
                                        val accDisplayName = DisplayNameMapper.accountName(localizedContext, linkedAcc.name)
                                        NotificationHelper.showCreditCardNotification(
                                            localizedContext,
                                            localizedContext.getString(R.string.sms_notif_low_bal_title),
                                            localizedContext.getString(
                                                R.string.sms_notif_low_bal_msg,
                                                matchedCard.cardName,
                                                currency,
                                                bill.totalDue.toString(),
                                                accDisplayName,
                                                bankBal.toString(),
                                                deficit.toString(),
                                            ),
                                        )
                                    }
                                }
                            }
                        } else {
                            val cardName = if (bill.cardLast4 != null) "${bill.bankName} Card (..${bill.cardLast4})" else "${bill.bankName} Card"
                            repository.addCreditCard(
                                cardName = cardName,
                                bankName = bill.bankName,
                                lastFourDigits = bill.cardLast4,
                                creditLimit = 0.0,
                                currentBalance = bill.totalDue,
                                totalDue = bill.totalDue,
                                minDue = bill.minDue,
                                dueDate = bill.dueDate,
                            )
                            NotificationHelper.showSmsNotification(
                                localizedContext,
                                localizedContext.getString(R.string.sms_notif_cc_detected_title),
                                localizedContext.getString(
                                    R.string.sms_notif_cc_detected_msg,
                                    cardName,
                                    currency,
                                    bill.totalDue.toString(),
                                    bill.dueDate ?: localizedContext.getString(R.string.sms_notif_due_short_fallback),
                                ),
                            )
                        }
                    }
                }
            } catch (_: Exception) {
                // Fail gracefully
            } finally {
                pendingResult.finish()
            }

        }
    }
}
