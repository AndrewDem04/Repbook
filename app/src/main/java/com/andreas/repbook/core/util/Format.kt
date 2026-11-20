package com.andreas.repbook.core.util

import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.roundToLong

/** Turning stored numbers and times into text. Only the UI calls these. */
object Format {

    /** 14.0 → "14", 12.5 → "12.5". */
    fun weight(kg: Double?): String {
        if (kg == null) return ""
        return if (kg % 1.0 == 0.0) kg.toLong().toString() else kg.toString()
    }

    fun reps(reps: Int?): String = reps?.toString() ?: ""

    /** "14×10", with "–" for a missing value, like the web app. */
    fun set(weightKg: Double?, reps: Int?): String =
        "${weight(weightKg).ifEmpty { "–" }}×${reps(reps).ifEmpty { "–" }}"

    /** Seconds as m:ss, e.g. 90 → "1:30". */
    fun clock(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)

    /** "Fri, Nov 13" style date, in the phone's language. */
    fun shortDate(epochMs: Long): String =
        DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())
            .format(Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()))

    /** "18:05" style time, in the phone's language. */
    fun time(epochMs: Long): String =
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
            .withLocale(Locale.getDefault())
            .format(Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()))

    /** Rounded, with thousands separators: 12345.6 → "12,346". */
    fun volume(kg: Double): String = NumberFormat.getIntegerInstance().format(kg.roundToLong())
}

/** Reading numbers typed by the user. Accepts "," as the decimal point. */
object Parse {
    fun weight(text: String): Double? =
        text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it >= 0 && it.isFinite() }

    fun reps(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it >= 0 }
}
