package com.example.expensetracker.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

object Fmt {
    /** Bangladeshi Taka sign. */
    const val CURRENCY = "\u09F3"

    val dateField: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy")
    val monthYear: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy")
    val longDay: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, MMM dd")
    val shortDay: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM dd")
    val dayRow: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM dd")
    private val timeFmt: DateTimeFormatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)

    fun money(minor: Long): String =
        (if (minor < 0) "-" else "") + CURRENCY +
            DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US)).format(BigDecimal.valueOf(minor, 2).abs())

    fun signed(minor: Long): String = if (minor < 0) money(minor) else "+" + money(minor)

    fun days(days: Double): String =
        DecimalFormat("0.##", DecimalFormatSymbols(Locale.US)).format(days)

    fun time(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(timeFmt)

    fun minorToInput(minor: Long): String = BigDecimal.valueOf(minor, 2).toPlainString()

    private val amountInputRegex = Regex("^\\d{0,9}([.,]\\d{0,2})?$")
    fun isValidAmountInput(text: String): Boolean = amountInputRegex.matches(text)

    /** Parses user input ("12.5", "12,50") to minor units. Returns null if invalid or <= 0. */
    fun parseAmountToMinor(text: String): Long? {
        val normalized = text.trim().replace(',', '.')
        if (normalized.isEmpty() || normalized == ".") return null
        val value = normalized.toBigDecimalOrNull() ?: return null
        if (value.signum() <= 0) return null
        val minor = value.movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()
        return if (minor > 0) minor else null
    }
}
