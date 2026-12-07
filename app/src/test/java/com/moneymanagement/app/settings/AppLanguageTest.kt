package com.moneymanagement.app.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLanguageTest {

    @Test
    fun defaultLanguageIsAlwaysEnglish() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.DEFAULT)
        assertEquals("en", AppLanguage.DEFAULT.tag)
    }

    @Test
    fun fromTagResolvesSupportedLocalesAndFallsBackToEnglish() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag(null))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag(""))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("   "))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("fr"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("te-IN"))

        assertEquals(AppLanguage.TAMIL, AppLanguage.fromTag("ta"))
        assertEquals(AppLanguage.TAMIL, AppLanguage.fromTag("ta-IN"))
        assertEquals(AppLanguage.TAMIL, AppLanguage.fromTag(" TA_in "))

        assertEquals(AppLanguage.HINDI, AppLanguage.fromTag("hi"))
        assertEquals(AppLanguage.HINDI, AppLanguage.fromTag("hi-IN"))
        assertEquals(AppLanguage.HINDI, AppLanguage.fromTag("HI_IN"))

        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("en-US"))
    }

    @Test
    fun isSupportedTagDistinguishesSupportedVsUnsupportedLocales() {
        assertTrue(AppLanguage.isSupportedTag("en"))
        assertTrue(AppLanguage.isSupportedTag("en-GB"))
        assertTrue(AppLanguage.isSupportedTag("ta"))
        assertTrue(AppLanguage.isSupportedTag("ta-IN"))
        assertTrue(AppLanguage.isSupportedTag("hi"))
        assertTrue(AppLanguage.isSupportedTag("hi-IN"))

        assertFalse(AppLanguage.isSupportedTag(null))
        assertFalse(AppLanguage.isSupportedTag(""))
        assertFalse(AppLanguage.isSupportedTag("fr"))
        assertFalse(AppLanguage.isSupportedTag("es-MX"))
    }

    @Test
    fun nativeLabelsUseRegionalScripts() {
        assertEquals("English", AppLanguage.ENGLISH.nativeLabel)
        assertEquals("தமிழ்", AppLanguage.TAMIL.nativeLabel)
        assertEquals("हिन्दी", AppLanguage.HINDI.nativeLabel)

        assertEquals("en", AppLanguage.ENGLISH.locale.language)
        assertEquals("ta", AppLanguage.TAMIL.locale.language)
        assertEquals("hi", AppLanguage.HINDI.locale.language)
    }
}
