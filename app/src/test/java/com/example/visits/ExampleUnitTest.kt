package com.example.visits

import com.example.visits.util.DateUtils
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun utcDatePickerMillis_preservesExactSelectedCalendarDayInLocalTimeZone() {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(2026, Calendar.NOVEMBER, 28, 0, 0, 0)
        }
        val localNoonMillis = DateUtils.utcPickerMillisToLocalNoon(utcCal.timeInMillis)
        assertEquals("28/11/2026", DateUtils.formatShortDate(localNoonMillis))

        val roundTripUtc = DateUtils.localMillisToUtcPickerMillis(localNoonMillis)
        assertEquals(utcCal.timeInMillis, roundTripUtc)
    }
}
