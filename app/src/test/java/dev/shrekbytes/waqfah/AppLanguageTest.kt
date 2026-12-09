package dev.shrekbytes.waqfah

import dev.shrekbytes.waqfah.data.model.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Test

class AppLanguageTest {

    @Test
    fun everyOfferedLanguage_readsBackFromItsOwnTag() {
        AppLanguage.entries.forEach { language ->
            assertEquals(language, AppLanguage.fromLanguage(language.languageTag))
        }
    }

    @Test
    fun noPerAppLocale_readsAsSystem() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromLanguage(null))
    }

    @Test
    fun aLanguageThePickerDoesNotOffer_readsAsSystem() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromLanguage("fr"))
    }
}
