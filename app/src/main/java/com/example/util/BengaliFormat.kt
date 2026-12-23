package com.example.util

import java.util.Calendar
import java.util.GregorianCalendar
import kotlin.math.abs
import kotlin.math.roundToLong

object BengaliFormat {
    private val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun toBengaliDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(bnDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun fromBengaliDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val idx = bnDigits.indexOf(ch)
            if (idx >= 0) {
                sb.append(('0' + idx))
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    /** Formats an integer using South Asian / Bangladeshi grouping (e.g., 12,34,567) in Bengali digits. */
    fun formatNumberBn(value: Double): String {
        val rounded = value.roundToLong()
        val isNegative = rounded < 0L
        val digits = abs(rounded).toString()
        val grouped = groupBangladeshi(digits)
        val withSign = if (isNegative) "-$grouped" else grouped
        return toBengaliDigits(withSign)
    }

    fun formatBdt(value: Double): String = "৳ ${formatNumberBn(value)}"

    fun formatPercentBn(value: Double, decimals: Int = 2): String {
        val formatted = "%.${decimals}f".format(value)
        return "${toBengaliDigits(formatted)}%"
    }

    fun formatPlainNumber(value: Double): String {
        val rounded = value.roundToLong()
        return if (rounded == 0L) "" else rounded.toString()
    }

    fun parseAmount(raw: String): Double? {
        val cleaned = fromBengaliDigits(raw.trim()).replace(",", "").replace("৳", "").trim()
        if (cleaned.isEmpty()) return 0.0
        val parsed = cleaned.toDoubleOrNull() ?: return null
        return if (parsed >= 0.0 && parsed.isFinite()) parsed else null
    }

    private fun groupBangladeshi(digits: String): String {
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        val remaining = digits.dropLast(3)
        val sb = StringBuilder()
        var count = 0
        for (i in remaining.length - 1 downTo 0) {
            sb.append(remaining[i])
            count++
            if (count == 2 && i > 0) {
                sb.append(',')
                count = 0
            }
        }
        return "${sb.reverse()},$lastThree"
    }

    /** Converts "YYYY-MM-DD" to "DD/MM/YYYY" (keeping ASCII digits for compact tabular display). */
    fun formatDateDisplay(dateIso: String): String {
        val parts = dateIso.split("-")
        if (parts.size != 3) return dateIso
        return "${parts[2]}/${parts[1]}/${parts[0]}"
    }

    /** Short chart label "DD/MM" from "YYYY-MM-DD". */
    fun formatDateShortBn(dateIso: String): String {
        val parts = dateIso.split("-")
        if (parts.size != 3) return toBengaliDigits(dateIso)
        return toBengaliDigits("${parts[2]}/${parts[1]}")
    }

    /** Converts millis (from Material DatePicker, UTC midnight) to "YYYY-MM-DD". */
    fun millisToIsoDate(utcMillis: Long): String {
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return "%04d-%02d-%02d".format(y, m, d)
    }

    /**
     * Parses DD/MM/YYYY, DD-MM-YYYY, or DD.MM.YYYY (accepting both Bengali and English digits)
     * into validated "YYYY-MM-DD". Returns null if invalid.
     */
    fun parseUserDateToIso(raw: String): String? {
        val normalized = fromBengaliDigits(raw.trim())
        val match = Regex("^(\\d{1,2})[/.-](\\d{1,2})[/.-](\\d{4})$").matchEntire(normalized)
            ?: return null
        val day = match.groupValues[1].toIntOrNull() ?: return null
        val month = match.groupValues[2].toIntOrNull() ?: return null
        val year = match.groupValues[3].toIntOrNull() ?: return null
        if (month !in 1..12 || day !in 1..31 || year !in 1970..2100) return null

        val cal = GregorianCalendar().apply {
            isLenient = false
            set(year, month - 1, day)
        }
        return try {
            cal.time
            "%04d-%02d-%02d".format(year, month, day)
        } catch (_: Exception) {
            null
        }
    }
}
