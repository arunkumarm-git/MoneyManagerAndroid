package com.moneymanagement.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.rive.Fit
import app.rive.Result
import app.rive.Rive
import app.rive.RiveFileSource
import app.rive.RivePointerInputMode
import app.rive.ViewModelSource
import app.rive.rememberRiveFile
import app.rive.rememberRiveWorkerOrNull
import app.rive.rememberViewModelInstanceResult
import com.moneymanagement.app.R
import com.moneymanagement.app.ui.theme.EmergencyCyan
import com.moneymanagement.app.ui.theme.IncomeGreen
import com.moneymanagement.app.ui.theme.LocalIsDarkTheme
import com.moneymanagement.app.ui.theme.LocalReducedMotion

/**
 * Interactive Rive squirrel mascot for Aura Money.
 * Syncs with the app's light/dark theme, supports direct touch/drag eye-tracking,
 * tap-to-celebrate coin toss, and focused ledger-writing mode.
 */
@Composable
fun AuraMascot(
    modifier: Modifier = Modifier,
    isWriting: Boolean = false,
    celebrateNonce: Int = 0,
    isDark: Boolean = LocalIsDarkTheme.current,
    isEmbedded: Boolean = true,
    playing: Boolean = !LocalReducedMotion.current,
    pointerInputMode: RivePointerInputMode = RivePointerInputMode.Observe,
    onMascotTap: (() -> Unit)? = null,
) {
    val mascotCd = stringResource(R.string.mascot_cd)
    val haptic = LocalHapticFeedback.current
    val currentOnMascotTap by rememberUpdatedState(onMascotTap)
    val workerError = remember { mutableStateOf<Throwable?>(null) }
    val riveWorker = rememberRiveWorkerOrNull(errorState = workerError)

    val tapModifier = if (onMascotTap != null) {
        Modifier.pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                val up = waitForUpOrCancellation()
                if (up != null) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    ClickSound.play()
                    currentOnMascotTap?.invoke()
                }
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(tapModifier)
            .semantics {
                contentDescription = mascotCd
                role = Role.Image
            },
        contentAlignment = Alignment.Center,
    ) {
        if (riveWorker == null || workerError.value != null) {
            AuraMascotFallback()
            return@Box
        }

        val riveFileResult = rememberRiveFile(
            source = RiveFileSource.RawRes.from(R.raw.aura_mascot),
            riveWorker = riveWorker,
        )

        when (riveFileResult) {
            is Result.Loading -> {
                AuraMascotFallback()
            }
            is Result.Error -> {
                AuraMascotFallback()
            }
            is Result.Success -> {
                val riveFile = riveFileResult.value
                val vmInstanceResult = rememberViewModelInstanceResult(
                    file = riveFile,
                    source = ViewModelSource.Named("MascotState").defaultInstance(),
                )
                val vmInstance = (vmInstanceResult as? Result.Success)?.value

                LaunchedEffect(vmInstance, isEmbedded, isDark, isWriting) {
                    vmInstance?.let { vmi ->
                        vmi.setBoolean("isEmbedded", isEmbedded)
                        vmi.setBoolean("isDark", isDark)
                        vmi.setBoolean("isWriting", isWriting)
                    }
                }

                LaunchedEffect(vmInstance, celebrateNonce) {
                    if (celebrateNonce > 0) {
                        vmInstance?.fireTrigger("celebrate")
                    }
                }

                Rive(
                    file = riveFile,
                    modifier = Modifier.fillMaxSize(),
                    playing = playing,
                    viewModelInstance = vmInstance,
                    fit = Fit.Contain(),
                    backgroundColor = Color.Transparent.toArgb(),
                    pointerInputMode = pointerInputMode,
                )
            }
        }
    }
}

@Composable
private fun AuraMascotFallback(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .size(64.dp)
            .background(
                brush = Brush.linearGradient(
                    listOf(
                        primary.copy(alpha = 0.18f),
                        EmergencyCyan.copy(alpha = 0.14f),
                        IncomeGreen.copy(alpha = 0.18f),
                    ),
                ),
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Savings,
            contentDescription = null,
            tint = primary,
            modifier = Modifier.size(32.dp),
        )
    }
}
