package com.moneymanagement.app.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CategoryVisualMappingTest {

    @Test
    fun resolveCategoryVisualSpec_mapsCanonicalCategoriesToDistinctIcons() {
        assertEquals(CategoryIconKey.FOOD.key, resolveCategoryVisualSpec("Food", 1L).iconKey)
        assertEquals(CategoryIconKey.GROCERIES.key, resolveCategoryVisualSpec("Groceries", 2L).iconKey)
        assertEquals(CategoryIconKey.TRANSPORT.key, resolveCategoryVisualSpec("Transport", 3L).iconKey)
        assertEquals(CategoryIconKey.BILLS.key, resolveCategoryVisualSpec("Bills", 4L).iconKey)
        assertEquals(CategoryIconKey.HEALTH.key, resolveCategoryVisualSpec("Health", 5L).iconKey)
        assertEquals(CategoryIconKey.SALARY.key, resolveCategoryVisualSpec("Salary", 6L).iconKey)
        assertEquals(CategoryIconKey.INVESTMENT.key, resolveCategoryVisualSpec("Investments & SIP", 7L).iconKey)
        assertEquals(CategoryIconKey.CHARITY.key, resolveCategoryVisualSpec("Charity / Dāna", 8L).iconKey)
        assertEquals(CategoryIconKey.EDUCATION.key, resolveCategoryVisualSpec("Learning & Gifts", 9L).iconKey)
    }

    @Test
    fun resolveCategoryVisualSpec_fallsBackToInitialForUnrecognizedCustomCategory() {
        val custom = resolveCategoryVisualSpec("Pet Grooming", 42L)
        assertNull(custom.iconKey)
    }
}
