package com.slovy.slovymovyapp.i18n

import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSDateComponents
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale

actual object DayMonthFormatter {
    actual fun format(date: LocalDate, languageTag: String): String {
        val gregorian = NSCalendar(calendarIdentifier = NSCalendarIdentifierGregorian)
        val components = NSDateComponents().apply {
            year = date.year.toLong()
            month = date.month.number.toLong()
            day = date.day.toLong()
        }
        val fallback = "${date.day}.${date.month.number}"
        val nsDate = gregorian.dateFromComponents(components) ?: return fallback
        val formatter = NSDateFormatter().apply {
            calendar = gregorian
            locale = NSLocale(localeIdentifier = languageTag)
            setLocalizedDateFormatFromTemplate("dMMM")
        }
        return formatter.stringFromDate(nsDate)
    }
}
