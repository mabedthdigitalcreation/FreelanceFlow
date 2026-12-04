package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val idLocale = Locale("in", "ID")
private val idSymbols = DecimalFormatSymbols(idLocale).apply {
    groupingSeparator = '.'
    decimalSeparator = ','
}
private val idNumberFormatter = DecimalFormat("#,##0", idSymbols)
private val idDecimalFormatter = DecimalFormat("#,##0.0", idSymbols)

/**
 * Formats an integer amount in Rupiah, e.g. 1500000 -> "Rp1.500.000".
 */
fun formatRupiah(amount: Long, showSign: Boolean = false): String {
    val absValue = kotlin.math.abs(amount)
    val formatted = idNumberFormatter.format(absValue)
    return when {
        amount < 0 -> "-Rp$formatted"
        showSign && amount > 0 -> "+Rp$formatted"
        else -> "Rp$formatted"
    }
}

/**
 * Compact Rupiah string for chart labels, e.g., 6500000 -> "6,5 Jt", 350000 -> "350 Rb".
 */
fun formatCompactRupiah(amount: Long): String {
    val abs = kotlin.math.abs(amount)
    val prefix = if (amount < 0) "-" else ""
    return when {
        abs >= 1_000_000_000L -> "${prefix}${idDecimalFormatter.format(abs / 1_000_000_000.0)} M"
        abs >= 1_000_000L -> {
            val jt = abs / 1_000_000.0
            val str = if (abs % 1_000_000L == 0L) "${abs / 1_000_000L}" else idDecimalFormatter.format(jt)
            "${prefix}$str Jt"
        }
        abs >= 1_000L -> "${prefix}${abs / 1_000L} Rb"
        else -> "${prefix}$abs"
    }
}

/**
 * Formats raw digits for Rupiah text input fields with thousand dots: "1500000" -> "1.500.000".
 */
fun formatDigitsWithDots(rawDigits: String): String {
    val clean = rawDigits.filter { it.isDigit() }.take(13)
    if (clean.isEmpty()) return ""
    val value = clean.toLongOrNull() ?: return ""
    return idNumberFormatter.format(value)
}

fun parseRupiahDigits(input: String): Long {
    val digits = input.filter { it.isDigit() }.take(13)
    return digits.toLongOrNull() ?: 0L
}

fun formatDecimalId(value: Double): String = idDecimalFormatter.format(value)

fun formatDateShort(millis: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy", idLocale)
    return sdf.format(Date(millis))
}

fun formatMonthLabel(yearMonth: String): String {
    val parts = yearMonth.split("-")
    if (parts.size != 2) return yearMonth
    val monthIndex = (parts[1].toIntOrNull() ?: 1) - 1
    val months = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
    return months.getOrElse(monthIndex) { yearMonth }
}

fun formatMonthFull(yearMonth: String): String {
    val parts = yearMonth.split("-")
    if (parts.size != 2) return yearMonth
    val year = parts[0]
    val monthIndex = (parts[1].toIntOrNull() ?: 1) - 1
    val months = listOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )
    return "${months.getOrElse(monthIndex) { "" }} $year"
}

fun toYearMonth(millis: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH) + 1
    return String.format(Locale.US, "%04d-%02d", year, month)
}

fun currentYearMonth(): String = toYearMonth(System.currentTimeMillis())

fun lastNYearMonths(count: Int, anchorMillis: Long = System.currentTimeMillis()): List<String> {
    val result = mutableListOf<String>()
    val cal = Calendar.getInstance().apply {
        timeInMillis = anchorMillis
        set(Calendar.DAY_OF_MONTH, 1)
    }
    cal.add(Calendar.MONTH, -(count - 1))
    repeat(count) {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        result.add(String.format(Locale.US, "%04d-%02d", y, m))
        cal.add(Calendar.MONTH, 1)
    }
    return result
}

fun timeAwareGreeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 4..10 -> "Selamat Pagi"
        in 11..14 -> "Selamat Siang"
        in 15..17 -> "Selamat Sore"
        else -> "Selamat Malam"
    }
}

fun formatRunwayProjection(months: Double): String {
    if (months < 0.5) return "Segera isi Dana Darurat"
    val cal = Calendar.getInstance()
    val wholeMonths = months.toInt().coerceAtMost(120)
    cal.add(Calendar.MONTH, wholeMonths)
    val ym = toYearMonth(cal.timeInMillis)
    return "Menopang hingga ~${formatMonthFull(ym)}"
}
