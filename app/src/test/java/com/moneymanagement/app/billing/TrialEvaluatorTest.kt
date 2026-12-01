package com.moneymanagement.app.billing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class TrialEvaluatorTest {

    private val baseTime = 1_700_000_000_000L

    @Test
    fun newInstallStartsFull14DayTrial() {
        val record = TrialEvaluator.initializeRecord(
            existing = null,
            nowMs = baseTime,
            elapsedRealtimeMs = 10_000L,
            packageFirstInstallMs = baseTime,
            earliestDbRecordMs = null,
            isLegacyUpgrade = false,
        )

        val (_, status) = TrialEvaluator.refreshAndEvaluate(
            record = record,
            nowMs = baseTime + 1_000L,
            elapsedRealtimeMs = 11_000L,
            latestDbCreatedAtMs = null,
            earliestDbRecordMs = null,
            packageFirstInstallMs = baseTime,
            billingVerified = false,
            isProPurchased = false,
        )

        assertTrue(status is EntitlementStatus.TrialActive)
        val active = status as EntitlementStatus.TrialActive
        assertEquals(14, active.daysLeft)
        assertFalse(active.isEndingSoon)
        assertTrue(status.hasProAccess)
    }

    @Test
    fun endingSoonFlagActivatesInLastFourDays() {
        val record = TrialRecord(
            trialStartMs = baseTime,
            maxSeenTimeMs = baseTime,
            lastElapsedRealtimeMs = 1_000L,
        )

        // Day 11 (10 full days elapsed -> 4 days left)
        val (_, statusDay11) = TrialEvaluator.refreshAndEvaluate(
            record = record,
            nowMs = baseTime + (10 * DAY_MILLIS),
            elapsedRealtimeMs = 5_000L,
            latestDbCreatedAtMs = null,
            earliestDbRecordMs = null,
            packageFirstInstallMs = baseTime,
            billingVerified = false,
            isProPurchased = false,
        )

        assertTrue(statusDay11 is EntitlementStatus.TrialActive)
        val active = statusDay11 as EntitlementStatus.TrialActive
        assertEquals(4, active.daysLeft)
        assertTrue(active.isEndingSoon)
    }

    @Test
    fun trialExpiresAfterFourteenDays() {
        val record = TrialRecord(
            trialStartMs = baseTime,
            maxSeenTimeMs = baseTime,
            lastElapsedRealtimeMs = 1_000L,
        )

        val (updated, status) = TrialEvaluator.refreshAndEvaluate(
            record = record,
            nowMs = baseTime + (14 * DAY_MILLIS),
            elapsedRealtimeMs = 10_000L,
            latestDbCreatedAtMs = null,
            earliestDbRecordMs = null,
            packageFirstInstallMs = baseTime,
            billingVerified = false,
            isProPurchased = false,
        )

        assertTrue(status is EntitlementStatus.FreeTier)
        assertFalse(status.hasProAccess)
        assertTrue((status as EntitlementStatus.FreeTier).expirySheetPending)
        assertTrue(updated.trialConsumed)
    }

    @Test
    fun clearAppDataDoesNotResetTrialWhenPackageFirstInstallIsOld() {
        val sixteenDaysAgo = baseTime - (16 * DAY_MILLIS)

        val record = TrialEvaluator.initializeRecord(
            existing = null, // Simulates wiped filesDir / Clear Data
            nowMs = baseTime,
            elapsedRealtimeMs = 5_000L,
            packageFirstInstallMs = sixteenDaysAgo,
            earliestDbRecordMs = null,
            isLegacyUpgrade = false,
        )

        val (_, status) = TrialEvaluator.refreshAndEvaluate(
            record = record,
            nowMs = baseTime,
            elapsedRealtimeMs = 5_000L,
            latestDbCreatedAtMs = null,
            earliestDbRecordMs = null,
            packageFirstInstallMs = sixteenDaysAgo,
            billingVerified = false,
            isProPurchased = false,
        )

        assertTrue(status is EntitlementStatus.FreeTier)
        assertFalse(status.hasProAccess)
    }

    @Test
    fun legacyUpgradeUsersReceiveFair14DayGraceTrial() {
        val sixtyDaysAgo = baseTime - (60 * DAY_MILLIS)

        val record = TrialEvaluator.initializeRecord(
            existing = null,
            nowMs = baseTime,
            elapsedRealtimeMs = 5_000L,
            packageFirstInstallMs = sixtyDaysAgo,
            earliestDbRecordMs = sixtyDaysAgo,
            isLegacyUpgrade = true,
        )

        val (_, status) = TrialEvaluator.refreshAndEvaluate(
            record = record,
            nowMs = baseTime + (2 * DAY_MILLIS),
            elapsedRealtimeMs = 20_000L,
            latestDbCreatedAtMs = baseTime + DAY_MILLIS,
            earliestDbRecordMs = sixtyDaysAgo,
            packageFirstInstallMs = sixtyDaysAgo,
            billingVerified = false,
            isProPurchased = false,
        )

        assertTrue(status is EntitlementStatus.TrialActive)
        assertEquals(12, (status as EntitlementStatus.TrialActive).daysLeft)
    }

    @Test
    fun rollingDeviceClockBackDoesNotRestoreTrialDays() {
        val day12 = baseTime + (11 * DAY_MILLIS)
        val recordAtDay12 = TrialRecord(
            trialStartMs = baseTime,
            maxSeenTimeMs = day12,
            lastElapsedRealtimeMs = 100_000L,
        )

        // User rewinds system clock back to Day 2, while 3 more days elapse via elapsedRealtime
        val rewoundClock = baseTime + DAY_MILLIS
        val (updated, status) = TrialEvaluator.refreshAndEvaluate(
            record = recordAtDay12,
            nowMs = rewoundClock,
            elapsedRealtimeMs = 100_000L + (3 * DAY_MILLIS),
            latestDbCreatedAtMs = null,
            earliestDbRecordMs = null,
            packageFirstInstallMs = baseTime,
            billingVerified = false,
            isProPurchased = false,
        )

        assertTrue(updated.clockTampered)
        assertTrue(status is EntitlementStatus.FreeTier)
        assertTrue((status as EntitlementStatus.FreeTier).clockTampered)
        assertFalse(status.hasProAccess)
    }

    @Test
    fun restoringOldBackupConsumesFreshInstallTrial() {
        val freshRecord = TrialRecord(
            trialStartMs = baseTime,
            maxSeenTimeMs = baseTime,
            lastElapsedRealtimeMs = 1_000L,
        )

        val afterRestore = TrialEvaluator.applyBackupRestore(
            record = freshRecord,
            nowMs = baseTime,
            earliestBackupMs = baseTime - (20 * DAY_MILLIS),
            backupTrialStartMs = baseTime - (20 * DAY_MILLIS),
        )

        val (_, status) = TrialEvaluator.refreshAndEvaluate(
            record = afterRestore,
            nowMs = baseTime,
            elapsedRealtimeMs = 2_000L,
            latestDbCreatedAtMs = null,
            earliestDbRecordMs = null,
            packageFirstInstallMs = baseTime,
            billingVerified = false,
            isProPurchased = false,
        )

        assertTrue(status is EntitlementStatus.FreeTier)
        assertFalse(status.hasProAccess)
    }

    @Test
    fun restoringRecentBackupAdoptsOlderTrialStartInsteadOfResetting() {
        val freshRecord = TrialRecord(
            trialStartMs = baseTime,
            maxSeenTimeMs = baseTime,
            lastElapsedRealtimeMs = 1_000L,
        )

        val fourDaysAgo = baseTime - (4 * DAY_MILLIS)
        val afterRestore = TrialEvaluator.applyBackupRestore(
            record = freshRecord,
            nowMs = baseTime,
            earliestBackupMs = fourDaysAgo,
            backupTrialStartMs = fourDaysAgo,
        )

        val (_, status) = TrialEvaluator.refreshAndEvaluate(
            record = afterRestore,
            nowMs = baseTime,
            elapsedRealtimeMs = 2_000L,
            latestDbCreatedAtMs = null,
            earliestDbRecordMs = fourDaysAgo,
            packageFirstInstallMs = baseTime,
            billingVerified = false,
            isProPurchased = false,
        )

        assertTrue(status is EntitlementStatus.TrialActive)
        assertEquals(10, (status as EntitlementStatus.TrialActive).daysLeft)
    }

    @Test
    fun playBillingPurchaseUnlocksProPermanentlyAndWorksOffline() {
        val expiredRecord = TrialRecord(
            trialStartMs = baseTime - (30 * DAY_MILLIS),
            maxSeenTimeMs = baseTime,
            lastElapsedRealtimeMs = 1_000L,
            trialConsumed = true,
        )

        val (ownedRecord, proStatus) = TrialEvaluator.refreshAndEvaluate(
            record = expiredRecord,
            nowMs = baseTime,
            elapsedRealtimeMs = 2_000L,
            latestDbCreatedAtMs = null,
            earliestDbRecordMs = null,
            packageFirstInstallMs = baseTime - (30 * DAY_MILLIS),
            billingVerified = true,
            isProPurchased = true,
        )

        assertTrue(proStatus is EntitlementStatus.ProUnlocked)
        assertTrue(ownedRecord.cachedProOwned)

        // Subsequent offline launch (billingVerified = false) stays unlocked
        val (_, offlineStatus) = TrialEvaluator.refreshAndEvaluate(
            record = ownedRecord,
            nowMs = baseTime + DAY_MILLIS,
            elapsedRealtimeMs = 5_000L,
            latestDbCreatedAtMs = null,
            earliestDbRecordMs = null,
            packageFirstInstallMs = baseTime - (30 * DAY_MILLIS),
            billingVerified = false,
            isProPurchased = false,
        )
        assertTrue(offlineStatus is EntitlementStatus.ProUnlocked)

        // Refund/revocation verified by Play Billing reverts to FreeTier
        val (revokedRecord, revokedStatus) = TrialEvaluator.refreshAndEvaluate(
            record = ownedRecord,
            nowMs = baseTime + DAY_MILLIS,
            elapsedRealtimeMs = 6_000L,
            latestDbCreatedAtMs = null,
            earliestDbRecordMs = null,
            packageFirstInstallMs = baseTime - (30 * DAY_MILLIS),
            billingVerified = true,
            isProPurchased = false,
        )
        assertFalse(revokedRecord.cachedProOwned)
        assertTrue(revokedStatus is EntitlementStatus.FreeTier)
    }

    @Test
    fun computeTrialReminderDelayReturnsNullWhenExpired() {
        assertNull(TrialEvaluator.computeTrialReminderDelayMs(trialEndMs = baseTime, nowMs = baseTime))
        assertNull(TrialEvaluator.computeTrialReminderDelayMs(trialEndMs = baseTime - 1L, nowMs = baseTime))
    }

    @Test
    fun computeTrialReminderDelayClampsOvernightTargetToDaytime() {
        val zone = ZoneOffset.UTC
        val installTime = LocalDateTime.of(2026, 11, 1, 14, 0).toInstant(zone).toEpochMilli()
        val trialEndMs = installTime + TRIAL_DURATION_MS // Nov 15, 14:00 UTC
        // 36 hours before Nov 15 14:00 is Nov 14 02:00 (overnight), so should shift to Nov 14 10:00 UTC
        val expectedTarget = LocalDateTime.of(2026, 11, 14, 10, 0).toInstant(zone).toEpochMilli()

        val delayMs = TrialEvaluator.computeTrialReminderDelayMs(
            trialEndMs = trialEndMs,
            nowMs = installTime,
            zoneId = zone,
        )

        assertEquals(expectedTarget - installTime, delayMs)
    }

    @Test
    fun computeTrialReminderDelayFiresImmediatelyNearExpiry() {
        val zone = ZoneOffset.UTC
        // Trial ends Nov 15 02:00 UTC; current time is Nov 14 22:00 UTC (evening before expiry)
        val nowMs = LocalDateTime.of(2026, 11, 14, 22, 0).toInstant(zone).toEpochMilli()
        val trialEndMs = LocalDateTime.of(2026, 11, 15, 2, 0).toInstant(zone).toEpochMilli()

        val delayMs = TrialEvaluator.computeTrialReminderDelayMs(
            trialEndMs = trialEndMs,
            nowMs = nowMs,
            zoneId = zone,
        )

        assertEquals(0L, delayMs)
    }

    @Test
    fun annualSubscriptionUnlocksProOfflineAndDowngradesWhenExpired() {
        val expiredRecord = TrialRecord(
            trialStartMs = baseTime - (30 * DAY_MILLIS),
            maxSeenTimeMs = baseTime,
            lastElapsedRealtimeMs = 1_000L,
            trialConsumed = true,
        )

        val (annualRecord, annualStatus) = TrialEvaluator.refreshAndEvaluate(
            record = expiredRecord,
            nowMs = baseTime,
            elapsedRealtimeMs = 2_000L,
            latestDbCreatedAtMs = null,
            earliestDbRecordMs = null,
            packageFirstInstallMs = baseTime - (30 * DAY_MILLIS),
            billingVerified = true,
            isProPurchased = true,
            verifiedPurchaseState = VerifiedPurchaseState(
                hasLifetime = false,
                hasAnnual = true,
                isAnnualAutoRenewing = true,
            ),
        )

        val proStatus = annualStatus as EntitlementStatus.ProUnlocked
        assertEquals(UnlockedPlanType.ANNUAL, proStatus.planType)
        assertFalse(proStatus.isAnnualStillRenewing)
        assertEquals(UnlockedPlanType.ANNUAL, annualRecord.cachedPlanType)

        // Subsequent offline launch preserves Annual Pro plan type
        val (_, offlineStatus) = TrialEvaluator.refreshAndEvaluate(
            record = annualRecord,
            nowMs = baseTime + DAY_MILLIS,
            elapsedRealtimeMs = 3_000L,
            latestDbCreatedAtMs = null,
            earliestDbRecordMs = null,
            packageFirstInstallMs = baseTime - (30 * DAY_MILLIS),
            billingVerified = false,
            isProPurchased = false,
        )
        assertEquals(UnlockedPlanType.ANNUAL, (offlineStatus as EntitlementStatus.ProUnlocked).planType)

        // When subscription lapses/expires on Play Billing, gracefully reverts to FreeTier
        val (lapsedRecord, lapsedStatus) = TrialEvaluator.refreshAndEvaluate(
            record = annualRecord,
            nowMs = baseTime + DAY_MILLIS,
            elapsedRealtimeMs = 4_000L,
            latestDbCreatedAtMs = null,
            earliestDbRecordMs = null,
            packageFirstInstallMs = baseTime - (30 * DAY_MILLIS),
            billingVerified = true,
            isProPurchased = false,
            verifiedPurchaseState = VerifiedPurchaseState(),
        )
        assertFalse(lapsedRecord.cachedProOwned)
        assertTrue(lapsedStatus is EntitlementStatus.FreeTier)
    }

    @Test
    fun lifetimeTakesPriorityOverAnnualAndFlagsOverlap() {
        val expiredRecord = TrialRecord(
            trialStartMs = baseTime - (30 * DAY_MILLIS),
            maxSeenTimeMs = baseTime,
            lastElapsedRealtimeMs = 1_000L,
            trialConsumed = true,
        )

        val (ownedRecord, status) = TrialEvaluator.refreshAndEvaluate(
            record = expiredRecord,
            nowMs = baseTime,
            elapsedRealtimeMs = 2_000L,
            latestDbCreatedAtMs = null,
            earliestDbRecordMs = null,
            packageFirstInstallMs = baseTime - (30 * DAY_MILLIS),
            billingVerified = true,
            isProPurchased = true,
            verifiedPurchaseState = VerifiedPurchaseState(
                hasLifetime = true,
                hasAnnual = true,
                isAnnualAutoRenewing = true,
            ),
        )

        val proStatus = status as EntitlementStatus.ProUnlocked
        assertEquals(UnlockedPlanType.LIFETIME, proStatus.planType)
        assertTrue(proStatus.isAnnualStillRenewing)
        assertEquals(UnlockedPlanType.LIFETIME, ownedRecord.cachedPlanType)
    }
}
