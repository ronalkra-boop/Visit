package com.example.visits.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object DateUtils {
    private val spanishLocale = Locale("es", "CO")
    private val utcTimeZone = TimeZone.getTimeZone("UTC")

    /**
     * Convierte los milisegundos en medianoche UTC entregados por Material3 DatePicker
     * a las 12:00 del mediodía en la zona horaria local para evitar desfases de -1 día.
     */
    fun utcPickerMillisToLocalNoon(utcMillis: Long): Long {
        val utcCal = Calendar.getInstance(utcTimeZone).apply {
            timeInMillis = utcMillis
        }
        val localCal = Calendar.getInstance().apply {
            clear()
            set(
                utcCal.get(Calendar.YEAR),
                utcCal.get(Calendar.MONTH),
                utcCal.get(Calendar.DAY_OF_MONTH),
                12,
                0,
                0
            )
        }
        return localCal.timeInMillis
    }

    /**
     * Convierte una marca de tiempo local a medianoche UTC para inicializar Material3 DatePicker
     * exactamente en el día calendario correspondiente.
     */
    fun localMillisToUtcPickerMillis(localMillis: Long): Long {
        val localCal = Calendar.getInstance().apply {
            timeInMillis = localMillis
        }
        val utcCal = Calendar.getInstance(utcTimeZone).apply {
            clear()
            set(
                localCal.get(Calendar.YEAR),
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
        }
        return utcCal.timeInMillis
    }

    fun formatShortDate(millis: Long): String =
        SimpleDateFormat("dd/MM/yyyy", spanishLocale).format(Date(millis))

    fun formatCompactDate(millis: Long): String =
        SimpleDateFormat("dd/MM", spanishLocale).format(Date(millis))

    fun formatFriendlyDate(millis: Long): String {
        val raw = SimpleDateFormat("EEE, dd MMM yyyy", spanishLocale).format(Date(millis))
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(spanishLocale) else it.toString() }
    }

    fun formatDayNumber(millis: Long): String =
        SimpleDateFormat("dd", spanishLocale).format(Date(millis))

    fun formatMonthAbbrev(millis: Long): String =
        SimpleDateFormat("MMM", spanishLocale).format(Date(millis)).uppercase(spanishLocale).trimEnd('.')

    fun formatBirthday(millis: Long): String =
        SimpleDateFormat("dd 'de' MMMM", spanishLocale).format(Date(millis))

    fun daysSince(millis: Long, nowMillis: Long = System.currentTimeMillis()): Long {
        val diff = (nowMillis - millis).coerceAtLeast(0L)
        return TimeUnit.MILLISECONDS.toDays(diff)
    }

    fun isBirthdayWithinDays(birthdayMillis: Long?, withinDays: Int = 14): Boolean {
        if (birthdayMillis == null) return false
        val today = Calendar.getInstance()
        val bday = Calendar.getInstance().apply { timeInMillis = birthdayMillis }

        val nextBday = Calendar.getInstance().apply {
            set(Calendar.MONTH, bday.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, bday.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
        }
        if (nextBday.timeInMillis < today.timeInMillis) {
            nextBday.add(Calendar.YEAR, 1)
        }
        val diffDays = TimeUnit.MILLISECONDS.toDays(nextBday.timeInMillis - today.timeInMillis)
        return diffDays in 0..withinDays.toLong()
    }
}
