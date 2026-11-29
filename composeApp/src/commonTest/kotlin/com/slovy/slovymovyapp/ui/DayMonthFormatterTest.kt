package com.slovy.slovymovyapp.ui

import com.slovy.slovymovyapp.i18n.DayMonthFormatter
import com.slovy.slovymovyapp.test.BaseTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

// BaseTest: the Android formatter asks the platform for the locale's pattern, which needs Robolectric.
class DayMonthFormatterTest : BaseTest() {
    @Test
    fun formatsTheDayWithAMonthAndNoYear() {
        val date = LocalDate(2026, 10, 5)
        for (language in listOf("en", "nl", "de", "es", "it", "tr", "ru", "pl", "cs", "fr", "zh", "uk", "be")) {
            val formatted = DayMonthFormatter.format(date, language)
            assertTrue(formatted.contains("5"), "Expected the day in '$formatted' for $language")
            assertNotEquals(
                DayMonthFormatter.format(LocalDate(2026, 3, 5), language),
                formatted,
                "Expected the month to show in '$formatted' for $language",
            )
            assertFalse(formatted.contains("2026"), "Expected no year in '$formatted' for $language")
        }
    }
}
