package com.lux.app.core.locale

import com.lux.app.domain.model.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LuxLocaleTest {

    @Test
    fun explicitChoiceWinsOverPhoneLanguage() {
        assertEquals(LuxLanguage.ENGLISH, resolveLanguage(AppLanguage.ENGLISH, listOf("fa")))
        assertEquals(LuxLanguage.PERSIAN, resolveLanguage(AppLanguage.PERSIAN, listOf("en")))
        assertEquals(LuxLanguage.PERSIAN, resolveLanguage(AppLanguage.PERSIAN, emptyList()))
    }

    @Test
    fun matchPhoneFollowsASupportedPhoneLanguage() {
        assertEquals(LuxLanguage.PERSIAN, resolveLanguage(AppLanguage.MATCH_PHONE, listOf("fa")))
        assertEquals(LuxLanguage.PERSIAN, resolveLanguage(AppLanguage.MATCH_PHONE, listOf("fa", "en")))
        assertEquals(LuxLanguage.ENGLISH, resolveLanguage(AppLanguage.MATCH_PHONE, listOf("en", "fa")))
        assertEquals(LuxLanguage.PERSIAN, resolveLanguage(AppLanguage.MATCH_PHONE, listOf("de", "fa")))
    }

    @Test
    fun matchPhoneFallsBackToEnglishForOtherLanguages() {
        assertEquals(LuxLanguage.ENGLISH, resolveLanguage(AppLanguage.MATCH_PHONE, listOf("de")))
        assertEquals(LuxLanguage.ENGLISH, resolveLanguage(AppLanguage.MATCH_PHONE, listOf("ar")))
        assertEquals(LuxLanguage.ENGLISH, resolveLanguage(AppLanguage.MATCH_PHONE, emptyList()))
    }

    @Test
    fun languageTagsAndDirection() {
        assertEquals(LuxLanguage.PERSIAN, LuxLanguage.fromTag("FA"))
        assertEquals(LuxLanguage.ENGLISH, LuxLanguage.fromTag("en"))
        assertNull(LuxLanguage.fromTag("de"))
        assertNull(LuxLanguage.fromTag(null))
        assertTrue(LuxLanguage.PERSIAN.isRtl)
        assertFalse(LuxLanguage.ENGLISH.isRtl)
        assertEquals(listOf(LuxLanguage.ENGLISH, LuxLanguage.PERSIAN), LuxLanguage.supported)
    }
}
