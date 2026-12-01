package com.moneymanagement.app.ui.common

import com.moneymanagement.app.ui.accounts.AccountsUiState
import com.moneymanagement.app.ui.dashboard.DashboardUiState
import com.moneymanagement.app.ui.reports.ReportsUiState
import com.moneymanagement.app.ui.theme.AppMotion
import com.moneymanagement.app.ui.transactions.TransactionsUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UiPolishTest {

    @Test
    fun parseValidatedDouble_acceptsPositiveTrimmedNumbers() {
        assertEquals(1250.5, parseValidatedDouble(" 1250.50 ")!!, 0.0001)
        assertEquals(1.0, parseValidatedDouble("1")!!, 0.0001)
    }

    @Test
    fun parseValidatedDouble_handlesZeroBasedOnAllowZeroFlag() {
        assertNull(parseValidatedDouble("0", allowZero = false))
        assertNull(parseValidatedDouble("0.00", allowZero = false))
        assertEquals(0.0, parseValidatedDouble("0", allowZero = true)!!, 0.0001)
    }

    @Test
    fun parseValidatedDouble_rejectsInvalidBlankNegativeAndNonFiniteInputs() {
        assertNull(parseValidatedDouble(""))
        assertNull(parseValidatedDouble("   "))
        assertNull(parseValidatedDouble("abc"))
        assertNull(parseValidatedDouble("-10", allowZero = false))
        assertNull(parseValidatedDouble("NaN", allowZero = true))
        assertNull(parseValidatedDouble("Infinity", allowZero = true))
    }

    @Test
    fun appMotionDuration_respectsReducedMotionSetting() {
        assertEquals(AppMotion.MEDIUM_2, AppMotion.duration(AppMotion.MEDIUM_2, reducedMotion = false))
        assertEquals(0, AppMotion.duration(AppMotion.MEDIUM_2, reducedMotion = true))
        assertEquals(0, AppMotion.duration(AppMotion.SHORT_3, reducedMotion = true))
    }

    @Test
    fun uiStates_defaultToLoadingBeforeInitialEmission() {
        assertTrue(DashboardUiState().isLoading)
        assertTrue(TransactionsUiState().isLoading)
        assertTrue(AccountsUiState().isLoading)
        assertTrue(ReportsUiState().isLoading)
    }
}
