package com.yangchengwei.easytrip.itinerary.ui

import org.junit.Assert.*
import org.junit.Test

class StayDurationHoursTest {
    @Test fun displaysHoursAndMinutesIncludingExistingFractionalValues() {
        assertEquals("2 小时", formatStayHours(120))
        assertEquals("1 小时 30 分", formatStayHours(90))
        assertEquals("1 小时 15 分", formatStayHours(75))
        assertEquals("0 小时", formatStayHours(0))
        assertEquals("1 分钟", formatStayHours(1))
    }
    @Test fun offersWholeHoursAndPreservesHistoricalValuesWithoutDuplicates() {
        assertEquals(listOf<Int?>(null) + (0..24).map { it * 60 }, stayMinuteOptions(null))
        assertTrue(stayMinuteOptions(75).contains(75))
        assertTrue(stayMinuteOptions(1800).contains(1800))
        assertEquals(1, stayMinuteOptions(120).count { it == 120 })
    }
}
