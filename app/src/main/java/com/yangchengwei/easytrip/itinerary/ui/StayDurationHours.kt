package com.yangchengwei.easytrip.itinerary.ui

/** "X 小时 Y 分" style: 120 -> "2 小时", 90 -> "1 小时 30 分", 1 -> "1 分钟". */
internal fun formatStayHours(minutes: Int): String {
    val hours = minutes / 60
    val mins = minutes % 60
    return when {
        mins == 0 -> "$hours 小时"
        hours == 0 -> "$mins 分钟"
        else -> "$hours 小时 $mins 分"
    }
}

/** Keep an existing fractional/long stay selectable without changing its stored minutes. */
internal fun stayMinuteOptions(existingMinutes: Int?): List<Int?> =
    listOf(null) + ((0..24).map { it * 60 } + listOfNotNull(existingMinutes))
        .filter { it >= 0 }.distinct().sorted()
