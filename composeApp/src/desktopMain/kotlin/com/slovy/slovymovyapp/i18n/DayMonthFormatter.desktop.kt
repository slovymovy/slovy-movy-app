package com.slovy.slovymovyapp.i18n

import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import java.time.format.DateTimeFormatter
import java.util.Locale

actual object DayMonthFormatter {
    actual fun format(date: LocalDate, languageTag: String): String {
        val locale = Locale.forLanguageTag(languageTag)
        return DateTimeFormatter.ofLocalizedPattern("MMMd").withLocale(locale)
            .format(java.time.LocalDate.of(date.year, date.month.number, date.day))
    }
}
