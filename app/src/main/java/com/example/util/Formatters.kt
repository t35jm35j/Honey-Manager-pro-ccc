package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * Formats PKR (and configured currencies) using Pakistani numbering grouping
 * (Thousand, Lakh, Crore) AND converts numbers to natural Roman Urdu words.
 *
 * Example: 10284500L paisa (Rs. 1,02,845) ->
 * Numeric:    "Rs. 1,02,845"
 * Roman Urdu: "Ek Lakh Do Hazaar Aath Sau Pentaalis Rupay"
 */
object AmountFormatter {

    private val ONES_TO_99 = arrayOf(
        "Sifar", "Ek", "Do", "Teen", "Chaar", "Paanch", "Chhe", "Saat", "Aath", "Nau",
        "Das", "Gyaarah", "Baarah", "Terah", "Chaudah", "Pandrah", "Solah", "Satrah", "Athaarah", "Unnees",
        "Bees", "Ikkees", "Baaees", "Teeis", "Chaubees", "Pachchees", "Chhabbees", "Sataaees", "Athaees", "Untees",
        "Tees", "Iktees", "Batees", "Taintees", "Chauntees", "Paintees", "Chhatees", "Saintees", "Adtees", "Untaalis",
        "Chaalis", "Iktaalis", "Beyaalis", "Taintaalis", "Chawaalis", "Pentaalis", "Chhiyaalis", "Saintaalis", "Adtaalis", "Unchaas",
        "Pachaas", "Ikyawan", "Baawan", "Tirpan", "Chauwan", "Pachpan", "Chhappan", "Sataawan", "Athaawan", "Unsath",
        "Saath", "Iksath", "Baasath", "Tirsath", "Chausath", "Painsath", "Chhiyaasath", "Sadsath", "Adsath", "Unhattar",
        "Sattar", "Ikhattar", "Bahattar", "Tihattar", "Chauhattar", "Pachhattar", "Chhihattar", "Sathattar", "Athhattar", "Unaasi",
        "Assi", "Ikyaasi", "Beyaasi", "Tiraasi", "Chauraasi", "Pachaasi", "Chhiyaasi", "Sataasi", "Athaasi", "Nawaasi",
        "Nabbe", "Ikyaanwe", "Baanwe", "Tiraanwe", "Chauraanwe", "Pachaanwe", "Chhiyaanwe", "Sataanwe", "Athaanwe", "Ninaanwe"
    )

    fun formatNumeric(
        amountPaisa: Long,
        currencyPrefix: String = "Rs.",
        showPlusSign: Boolean = false
    ): String {
        val isNegative = amountPaisa < 0
        val absPaisa = abs(amountPaisa)
        val rupees = absPaisa / 100L
        val paisa = absPaisa % 100L
        val grouped = formatPakistaniGrouping(rupees)
        val sign = when {
            isNegative -> "-"
            showPlusSign && amountPaisa > 0 -> "+"
            else -> ""
        }
        return if (paisa == 0L) {
            "$sign$currencyPrefix $grouped"
        } else {
            val paisaStr = paisa.toString().padStart(2, '0')
            "$sign$currencyPrefix $grouped.$paisaStr"
        }
    }

    fun formatPakistaniGrouping(value: Long): String {
        val s = abs(value).toString()
        if (s.length <= 3) return s
        val lastThree = s.takeLast(3)
        val remaining = s.dropLast(3)
        val parts = mutableListOf<String>()
        var idx = remaining.length
        while (idx > 0) {
            val start = (idx - 2).coerceAtLeast(0)
            parts.add(0, remaining.substring(start, idx))
            idx -= 2
        }
        return parts.joinToString(",") + "," + lastThree
    }

    fun formatRomanUrdu(
        amountPaisa: Long,
        includeCurrencyWord: Boolean = true
    ): String {
        val isNegative = amountPaisa < 0
        val absPaisa = abs(amountPaisa)
        val rupees = absPaisa / 100L
        val paisa = (absPaisa % 100L).toInt()
        val rupeesWords = numberToRomanUrdu(rupees)
        val prefix = if (isNegative) "Manfi " else ""
        if (!includeCurrencyWord) {
            return if (paisa == 0) {
                "$prefix$rupeesWords"
            } else {
                "$prefix$rupeesWords Ishariya ${ONES_TO_99[paisa]}"
            }
        }
        val unitWord = if (rupees == 1L && paisa == 0) "Rupay" else "Rupay"
        return if (paisa == 0) {
            "$prefix$rupeesWords $unitWord"
        } else {
            "$prefix$rupeesWords $unitWord ${ONES_TO_99[paisa]} Paisay"
        }
    }

    fun numberToRomanUrdu(number: Long): String {
        if (number == 0L) return "Sifar"
        if (number < 0L) return "Manfi ${numberToRomanUrdu(-number)}"

        val parts = mutableListOf<String>()
        var rem = number

        val arab = rem / 1_000_000_000L
        if (arab > 0) {
            parts.add("${numberToRomanUrdu(arab)} Arab")
            rem %= 1_000_000_000L
        }

        val crore = rem / 10_000_000L
        if (crore > 0) {
            parts.add("${convertUnder100(crore.toInt())} Crore")
            rem %= 10_000_000L
        }

        val lakh = rem / 100_000L
        if (lakh > 0) {
            parts.add("${convertUnder100(lakh.toInt())} Lakh")
            rem %= 100_000L
        }

        val thousand = rem / 1_000L
        if (thousand > 0) {
            parts.add("${convertUnder100(thousand.toInt())} Hazaar")
            rem %= 1_000L
        }

        val hundred = rem / 100L
        if (hundred > 0) {
            parts.add("${ONES_TO_99[hundred.toInt()]} Sau")
            rem %= 100L
        }

        if (rem > 0) {
            parts.add(convertUnder100(rem.toInt()))
        }

        return parts.joinToString(" ")
    }

    private fun convertUnder100(n: Int): String {
        return if (n in 0..99) ONES_TO_99[n] else n.toString()
    }

    fun parseRupeesInputToPaisa(input: String): Long? {
        val cleaned = input.trim().replace(",", "").replace(" ", "")
        if (cleaned.isEmpty()) return null
        val doubleVal = cleaned.toDoubleOrNull() ?: return null
        if (doubleVal < 0.0) return null
        return Math.round(doubleVal * 100.0)
    }

    fun paisaToInputString(paisa: Long): String {
        if (paisa == 0L) return ""
        return if (paisa % 100L == 0L) {
            (paisa / 100L).toString()
        } else {
            String.format(Locale.US, "%.2f", paisa / 100.0)
        }
    }

    fun currencySymbol(code: String): String = when (code.uppercase(Locale.US)) {
        "PKR" -> "Rs."
        "USD" -> "$"
        "EUR" -> "€"
        "GBP" -> "£"
        "AED" -> "AED"
        "SAR" -> "SAR"
        else -> code.uppercase(Locale.US)
    }
}

object DateUtils {
    private val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.US)
    private val timeFormat = SimpleDateFormat("hh:mm a", Locale.US)
    private val dateTimeFormat = SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.US)
    private val monthYearFormat = SimpleDateFormat("MMMM yyyy", Locale.US)
    private val monthKeyFormat = SimpleDateFormat("yyyy-MM", Locale.US)
    private val shortDateFormat = SimpleDateFormat("dd MMM", Locale.US)

    fun formatDate(millis: Long): String = synchronized(dateFormat) { dateFormat.format(Date(millis)) }
    fun formatTime(millis: Long): String = synchronized(timeFormat) { timeFormat.format(Date(millis)) }
    fun formatDateTime(millis: Long): String = synchronized(dateTimeFormat) { dateTimeFormat.format(Date(millis)) }
    fun formatMonthYear(millis: Long): String = synchronized(monthYearFormat) { monthYearFormat.format(Date(millis)) }
    fun formatShortDate(millis: Long): String = synchronized(shortDateFormat) { shortDateFormat.format(Date(millis)) }
    fun currentMonthKey(millis: Long = System.currentTimeMillis()): String =
        synchronized(monthKeyFormat) { monthKeyFormat.format(Date(millis)) }

    fun startOfDay(millis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun endOfDay(millis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        cal.set(Calendar.MILLISECOND, 999)
        return cal.timeInMillis
    }

    fun startOfWeek(millis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.firstDayOfWeek = Calendar.MONDAY
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        return startOfDay(cal.timeInMillis)
    }

    fun startOfMonth(millis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return startOfDay(cal.timeInMillis)
    }

    fun endOfMonth(millis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        return endOfDay(cal.timeInMillis)
    }

    fun startOfYear(millis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.set(Calendar.MONTH, Calendar.JANUARY)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return startOfDay(cal.timeInMillis)
    }

    fun endOfYear(millis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.set(Calendar.MONTH, Calendar.DECEMBER)
        cal.set(Calendar.DAY_OF_MONTH, 31)
        return endOfDay(cal.timeInMillis)
    }

    fun addDays(millis: Long, days: Int): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.add(Calendar.DAY_OF_YEAR, days)
        return cal.timeInMillis
    }
}
