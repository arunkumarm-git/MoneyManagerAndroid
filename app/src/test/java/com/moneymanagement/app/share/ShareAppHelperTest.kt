package com.moneymanagement.app.share

import com.moneymanagement.app.settings.AppLinks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareAppHelperTest {

    @Test
    fun buildPlayStoreUrl_targetsAppPackage() {
        assertEquals(
            "https://play.google.com/store/apps/details?id=com.moneymanagement.app",
            ShareAppHelper.buildPlayStoreUrl("com.moneymanagement.app"),
        )
    }

    @Test
    fun formatShareMessage_includesStoreUrlAndDistinctHighlightsForEachPreset() {
        val url = ShareAppHelper.buildPlayStoreUrl("com.moneymanagement.app")
        val messages = ShareMessagePreset.entries.map { preset ->
            ShareAppHelper.formatShareMessage(preset, url)
        }
        assertEquals(3, messages.distinct().size)
        messages.forEach { msg ->
            assertTrue(msg.contains("Aura Money"))
            assertTrue(msg.contains(url))
        }
    }

    @Test
    fun appLinks_containsConfiguredSupportEmailAndRedditCommunity() {
        assertEquals("marunkumar.datascientist@gmail.com", AppLinks.SUPPORT_EMAIL)
        assertEquals("https://www.reddit.com/r/Aura_Money/", AppLinks.COMMUNITY_REDDIT_URL)
    }

    @Test
    fun appLinks_doesNotExposeGithubLinks() {
        val stringValues = AppLinks::class.java.declaredFields
            .filter { it.type == String::class.java }
            .mapNotNull { field ->
                field.isAccessible = true
                field.get(null) as? String
            }
        assertTrue(stringValues.isNotEmpty())
        stringValues.forEach { value ->
            assertFalse("Unexpected GitHub URL in AppLinks: $value", value.contains("github", ignoreCase = true))
            assertFalse("Unexpected repo slug in AppLinks: $value", value.contains("MoneyManagerAndroid", ignoreCase = true))
        }
    }
}
