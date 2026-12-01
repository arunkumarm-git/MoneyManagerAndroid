package com.moneymanagement.app.billing

import java.time.Instant
import java.time.ZoneId
import kotlin.math.max
import kotlin.math.min

const val TRIAL_DURATION_DAYS = 14
const val DAY_MILLIS = 24L * 60L * 60L * 1000L
const val TRIAL_DURATION_MS = TRIAL_DURATION_DAYS * DAY_MILLIS
const val CLOCK_ROLLBACK_TOLERANCE_MS = 5L * 60L * 1000L

enum class UnlockedPlanType {
    ANNUAL,
    LIFETIME,
}

data class TrialRecord(
    val trialStartMs: Long,
    val maxSeenTimeMs: Long,
    val lastElapsedRealtimeMs: Long,
    val accumulatedTamperElapsedMs: Long = 0L,
    val trialConsumed: Boolean = false,
    val clockTampered: Boolean = false,
    val cachedProOwned: Boolean = false,
    val expirySheetShown: Boolean = false,
    val legacyMigrated: Boolean = false,
    val cachedPlanType: UnlockedPlanType = UnlockedPlanType.LIFETIME,
)

sealed class EntitlementStatus {
    data class ProUnlocked(
        val planType: UnlockedPlanType = UnlockedPlanType.LIFETIME,
        val isAnnualStillRenewing: Boolean = false,
    ) : EntitlementStatus()

    data class TrialActive(
        val daysLeft: Int,
        val totalDays: Int = TRIAL_DURATION_DAYS,
        val trialEndMs: Long,
        val isEndingSoon: Boolean,
    ) : EntitlementStatus()

    data class FreeTier(
        val expirySheetPending: Boolean,
        val clockTampered: Boolean = false,
    ) : EntitlementStatus()

    val hasProAccess: Boolean
        get() = this is ProUnlocked || this is TrialActive
}

object TrialEvaluator {

    fun initializeRecord(
        existing: TrialRecord?,
        nowMs: Long,
        elapsedRealtimeMs: Long,
        packageFirstInstallMs: Long,
        earliestDbRecordMs: Long?,
        isLegacyUpgrade: Boolean,
    ): TrialRecord {
        if (existing != null) return existing

        if (isLegacyUpgrade) {
            // Existing users upgrading to the reverse-trial release get a full 14-day grace trial.
            return TrialRecord(
                trialStartMs = nowMs,
                maxSeenTimeMs = nowMs,
                lastElapsedRealtimeMs = elapsedRealtimeMs,
                legacyMigrated = true,
            )
        }

        val anchorStart = min(
            nowMs,
            min(
                packageFirstInstallMs.takeIf { it > 0L } ?: nowMs,
                earliestDbRecordMs?.takeIf { it > 0L } ?: nowMs,
            ),
        )
        val alreadyExpired = (nowMs - anchorStart) >= TRIAL_DURATION_MS

        return TrialRecord(
            trialStartMs = anchorStart,
            maxSeenTimeMs = nowMs,
            lastElapsedRealtimeMs = elapsedRealtimeMs,
            trialConsumed = alreadyExpired,
        )
    }

    fun refreshAndEvaluate(
        record: TrialRecord,
        nowMs: Long,
        elapsedRealtimeMs: Long,
        latestDbCreatedAtMs: Long?,
        earliestDbRecordMs: Long?,
        packageFirstInstallMs: Long,
        billingVerified: Boolean,
        isProPurchased: Boolean,
        verifiedPurchaseState: VerifiedPurchaseState = VerifiedPurchaseState(
            hasLifetime = isProPurchased,
        ),
    ): Pair<TrialRecord, EntitlementStatus> {
        val effectiveProOwned = if (billingVerified) {
            verifiedPurchaseState.hasAnyPro || isProPurchased
        } else {
            record.cachedProOwned
        }
        val effectivePlanType = when {
            billingVerified && verifiedPurchaseState.hasLifetime -> UnlockedPlanType.LIFETIME
            billingVerified && verifiedPurchaseState.hasAnnual -> UnlockedPlanType.ANNUAL
            billingVerified && isProPurchased -> UnlockedPlanType.LIFETIME
            !billingVerified && record.cachedProOwned -> record.cachedPlanType
            else -> record.cachedPlanType
        }
        val effectiveDualRenewing = billingVerified &&
            verifiedPurchaseState.hasLifetime &&
            verifiedPurchaseState.isAnnualAutoRenewing

        val elapsedDelta = if (elapsedRealtimeMs >= record.lastElapsedRealtimeMs) {
            elapsedRealtimeMs - record.lastElapsedRealtimeMs
        } else {
            // Device rebooted; elapsedRealtime restarted from 0
            0L
        }

        val rollbackDetected = nowMs + CLOCK_ROLLBACK_TOLERANCE_MS < record.maxSeenTimeMs
        val newClockTampered = record.clockTampered || rollbackDetected
        val newTamperElapsed = if (rollbackDetected) {
            record.accumulatedTamperElapsedMs + elapsedDelta
        } else {
            0L
        }
        val newMaxSeen = max(record.maxSeenTimeMs, nowMs)

        // If user rolls back device clock, advance from maxSeenTimeMs using elapsedRealtime delta.
        val effectiveNowMs = max(
            max(nowMs, newMaxSeen + newTamperElapsed),
            latestDbCreatedAtMs?.takeIf { it > 0L } ?: 0L,
        )

        // Check if OS install time or non-legacy DB history proves trial window already elapsed.
        var adjustedStart = record.trialStartMs
        if (!record.legacyMigrated && packageFirstInstallMs in 1L until adjustedStart) {
            adjustedStart = packageFirstInstallMs
        }
        if (!record.legacyMigrated && earliestDbRecordMs != null && earliestDbRecordMs in 1L until adjustedStart) {
            adjustedStart = earliestDbRecordMs
        }

        val trialEndMs = adjustedStart + TRIAL_DURATION_MS
        val remainingMs = trialEndMs - effectiveNowMs
        val nowConsumed = record.trialConsumed || remainingMs <= 0L

        val updatedRecord = record.copy(
            trialStartMs = adjustedStart,
            maxSeenTimeMs = newMaxSeen,
            lastElapsedRealtimeMs = elapsedRealtimeMs,
            accumulatedTamperElapsedMs = newTamperElapsed,
            trialConsumed = nowConsumed,
            clockTampered = newClockTampered,
            cachedProOwned = effectiveProOwned,
            cachedPlanType = effectivePlanType,
        )

        val status = when {
            effectiveProOwned -> EntitlementStatus.ProUnlocked(
                planType = effectivePlanType,
                isAnnualStillRenewing = effectiveDualRenewing,
            )
            nowConsumed -> EntitlementStatus.FreeTier(
                expirySheetPending = !updatedRecord.expirySheetShown,
                clockTampered = updatedRecord.clockTampered,
            )
            else -> {
                val daysLeft = ((remainingMs + DAY_MILLIS - 1L) / DAY_MILLIS)
                    .toInt()
                    .coerceIn(1, TRIAL_DURATION_DAYS)
                EntitlementStatus.TrialActive(
                    daysLeft = daysLeft,
                    totalDays = TRIAL_DURATION_DAYS,
                    trialEndMs = trialEndMs,
                    isEndingSoon = daysLeft <= 4,
                )
            }
        }

        return updatedRecord to status
    }

    fun applyBackupRestore(
        record: TrialRecord,
        nowMs: Long,
        earliestBackupMs: Long?,
        backupTrialStartMs: Long?,
    ): TrialRecord {
        if (record.cachedProOwned && record.cachedPlanType == UnlockedPlanType.LIFETIME) return record

        val backupTrialAgeExpired = backupTrialStartMs != null &&
            backupTrialStartMs > 0L &&
            (nowMs - backupTrialStartMs) >= TRIAL_DURATION_MS

        val backupDataAgeExpired = earliestBackupMs != null &&
            earliestBackupMs > 0L &&
            (nowMs - earliestBackupMs) >= TRIAL_DURATION_MS

        var adoptedStart = record.trialStartMs
        if (backupTrialStartMs != null && backupTrialStartMs in 1L until adoptedStart) {
            adoptedStart = backupTrialStartMs
        }
        if (earliestBackupMs != null && earliestBackupMs in 1L until adoptedStart) {
            adoptedStart = earliestBackupMs
        }

        return record.copy(
            trialStartMs = adoptedStart,
            trialConsumed = record.trialConsumed || backupTrialAgeExpired || backupDataAgeExpired,
            legacyMigrated = false,
        )
    }

    /**
     * Computes the delay until ~36 hours before [trialEndMs] (Day 13), nudging overnight times
     * into daytime hours (10:00–20:00) unless doing so would push past [trialEndMs].
     * Returns null when the trial has already elapsed.
     */
    fun computeTrialReminderDelayMs(
        trialEndMs: Long,
        nowMs: Long,
        targetHoursBeforeExpiry: Long = 36L,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long? {
        if (trialEndMs <= nowMs) return null
        val rawTargetMs = max(nowMs, trialEndMs - (targetHoursBeforeExpiry * 3_600_000L))
        val rawLocal = Instant.ofEpochMilli(rawTargetMs).atZone(zoneId)
        val daytimeCandidate = when {
            rawLocal.hour < 10 -> rawLocal.withHour(10).withMinute(0).withSecond(0).withNano(0)
            rawLocal.hour >= 20 -> rawLocal.plusDays(1).withHour(10).withMinute(0).withSecond(0).withNano(0)
            else -> rawLocal
        }
        val candidateMs = daytimeCandidate.toInstant().toEpochMilli()
        val chosenMs = if (candidateMs < trialEndMs) candidateMs else rawTargetMs
        return (chosenMs - nowMs).coerceAtLeast(0L)
    }
}
