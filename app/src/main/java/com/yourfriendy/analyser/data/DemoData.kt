package com.yourfriendy.analyser.data

import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random

/** Believable fake call history so the app can be explored without permission. */
object DemoData {
    fun generate(): List<CallEntry> {
        val rnd = Random(42)
        val zone = ZoneId.systemDefault()
        val now = System.currentTimeMillis()
        val people = listOf(
            "Mom", "Alex Rivera", "Priya Shah", "Dad", "Jordan Lee", "Work - Sam", "Maya Chen",
            "Chris", "Dr. Patel", "Pizza Palace", "Taylor", "Grandma", "Noah", "Landlord",
        )
        val numbers = people.indices.map { "+1 555 01" + (10 + it) }
        val weights = people.indices.map { 1.0 / (it + 1) }
        val totalW = weights.sum()
        val hours = listOf(7, 8, 9, 10, 11, 12, 13, 15, 16, 17, 18, 19, 20, 20, 21, 21, 22, 23, 0, 1)
        val today = LocalDate.now(zone)
        val out = ArrayList<CallEntry>()
        for (d in 0 until 120) {
            val day = today.minusDays(d.toLong())
            val weekend = day.dayOfWeek.value >= 6
            val n = rnd.nextInt(0, 8) + if (weekend) 1 else 0
            repeat(n) {
                var r = rnd.nextDouble() * totalW
                var idx = 0
                while (idx < people.size - 1 && r > weights[idx]) { r -= weights[idx]; idx++ }
                val t = rnd.nextFloat()
                val type = when {
                    t < 0.38f -> 1
                    t < 0.72f -> 2
                    t < 0.90f -> 3
                    else -> 5
                }
                val dur = if (type == 3 || type == 5) 0L else {
                    val f = rnd.nextFloat()
                    if (rnd.nextInt(40) == 0) 3600L + rnd.nextInt(1800) else (15 + f * f * 1400).toLong()
                }
                val at = day.atTime(hours[rnd.nextInt(hours.size)], rnd.nextInt(60))
                    .atZone(zone).toInstant().toEpochMilli()
                if (at <= now) out.add(CallEntry(numbers[idx], people[idx], type, at, dur))
            }
        }
        out.sortByDescending { it.date }
        return out
    }
}
