package com.yourfriendy.analyser.analytics

val WEEKDAYS = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
val WEEKDAYS_SHORT = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

fun formatDuration(sec: Long): String {
    if (sec <= 0) return "0s"
    val h = sec / 3600
    val m = (sec % 3600) / 60
    val s = sec % 60
    return when {
        h > 0 -> "${h}h ${m}m"
        m >= 10 -> "${m}m"
        m > 0 -> "${m}m ${s}s"
        else -> "${s}s"
    }
}

fun hourLabel(h: Int): String {
    val ap = if (h < 12) "AM" else "PM"
    val hh = if (h % 12 == 0) 12 else h % 12
    return "$hh $ap"
}
