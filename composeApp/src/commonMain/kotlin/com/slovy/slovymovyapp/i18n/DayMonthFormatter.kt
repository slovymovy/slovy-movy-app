package com.slovy.slovymovyapp.i18n

import kotlinx.datetime.LocalDate

/** Formats a date as a day and an abbreviated month ("5 Oct"), in the order and wording of [languageTag]. */
expect object DayMonthFormatter {
    fun format(date: LocalDate, languageTag: String): String
}
