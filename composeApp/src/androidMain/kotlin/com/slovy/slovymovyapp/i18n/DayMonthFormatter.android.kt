package com.slovy.slovymovyapp.i18n

import android.text.format.DateFormat
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import java.text.SimpleDateFormat
import java.util.GregorianCalendar
import java.util.Locale

actual object DayMonthFormatter {
    actual fun format(date: LocalDate, languageTag: String): String {
        val locale = Locale.forLanguageTag(languageTag)
        val pattern = DateFormat.getBestDateTimePattern(locale, "dMMM")
        val calendar = GregorianCalendar(date.year, date.month.number - 1, date.day)
        return SimpleDateFormat(pattern, locale).format(calendar.time)
    }
}
