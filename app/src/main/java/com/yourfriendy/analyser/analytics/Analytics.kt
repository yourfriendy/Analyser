package com.yourfriendy.analyser.analytics

import com.yourfriendy.analyser.data.CallEntry
import com.yourfriendy.analyser.data.Kind
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.ceil
import kotlin.math.roundToInt

enum class Period(val label: String, val days: Int?, val phrase: String) {
    WEEK("7D", 7, "in the last 7 days"),
    MONTH("30D", 30, "in the last 30 days"),
    QUARTER("90D", 90, "in the last 90 days"),
    ALL("All", null, "of all time"),
}

data class DayCount(val date: LocalDate, val calls: Int, val seconds: Long)

data class ContactStat(
    val key: String,
    val label: String,
    val calls: Int,
    val seconds: Long,
    val missed: Int,
    val incoming: Int,
    val outgoing: Int,
)

data class Insight(val emoji: String, val title: String, val body: String)
data class Persona(val emoji: String, val title: String, val desc: String)

class Stats(
    val total: Int,
    val incoming: Int,
    val outgoing: Int,
    val missed: Int,
    val rejected: Int,
    val talkSeconds: Long,
    val avgSeconds: Long,
    val longest: CallEntry?,
    val uniqueContacts: Int,
    val callsPerDay: Float,
    val perDay: List<DayCount>,
    val heat: IntArray, // 7 weekdays (Mon=0) x 24 hours
    val byHour: IntArray,
    val byWeekday: IntArray,
    val contacts: List<ContactStat>,
    val insights: List<Insight>,
    val persona: Persona,
)

class Bucketed(val values: List<Float>, val start: LocalDate, val end: LocalDate)

/** Groups days into at most [maxBars] bars so long ranges stay readable. */
fun bucketDays(days: List<DayCount>, maxBars: Int, pick: (DayCount) -> Double): Bucketed {
    val size = ceil(days.size / maxBars.toFloat()).toInt().coerceAtLeast(1)
    val values = days.chunked(size).map { chunk -> chunk.sumOf { pick(it) }.toFloat() }
    return Bucketed(values, days.first().date, days.last().date)
}

private class Acc(val key: String, var label: String) {
    var calls = 0
    var seconds = 0L
    var missed = 0
    var incoming = 0
    var outgoing = 0
}

fun analyse(
    all: List<CallEntry>,
    period: Period,
    zone: ZoneId = ZoneId.systemDefault(),
    today: LocalDate = LocalDate.now(zone),
): Stats {
    val cutoff = period.days?.let {
        today.minusDays((it - 1).toLong()).atStartOfDay(zone).toInstant().toEpochMilli()
    }
    val calls = if (cutoff == null) all else all.filter { it.date >= cutoff }

    var inc = 0; var out = 0; var miss = 0; var rej = 0
    var talk = 0L; var answered = 0
    var longest: CallEntry? = null
    val heat = IntArray(7 * 24)
    val perDay = HashMap<LocalDate, LongArray>()
    val contacts = HashMap<String, Acc>()

    for (c in calls) {
        val acc = contacts.getOrPut(c.key) { Acc(c.key, c.label) }
        if (!c.name.isNullOrBlank()) acc.label = c.name
        acc.calls++
        acc.seconds += c.duration
        when (c.kind) {
            Kind.INCOMING -> { inc++; acc.incoming++ }
            Kind.OUTGOING -> { out++; acc.outgoing++ }
            Kind.MISSED -> { miss++; acc.missed++ }
            Kind.REJECTED -> rej++
            Kind.OTHER -> {}
        }
        talk += c.duration
        if (c.duration > 0) answered++
        val best = longest
        if (best == null || c.duration > best.duration) longest = c
        val dt = Instant.ofEpochMilli(c.date).atZone(zone)
        heat[(dt.dayOfWeek.value - 1) * 24 + dt.hour]++
        val arr = perDay.getOrPut(dt.toLocalDate()) { LongArray(2) }
        arr[0]++
        arr[1] += c.duration
    }

    val byHour = IntArray(24)
    val byWeekday = IntArray(7)
    for (w in 0 until 7) for (h in 0 until 24) {
        byHour[h] += heat[w * 24 + h]
        byWeekday[w] += heat[w * 24 + h]
    }

    val start = period.days?.let { today.minusDays((it - 1).toLong()) }
        ?: minOf(perDay.keys.minOrNull() ?: today, today)
    val days = ArrayList<DayCount>()
    var d = start
    while (!d.isAfter(today)) {
        val a = perDay[d]
        days.add(DayCount(d, a?.get(0)?.toInt() ?: 0, a?.get(1) ?: 0L))
        d = d.plusDays(1)
    }

    val total = calls.size
    val avg = if (answered > 0) talk / answered else 0L
    val perDayAvg = total / days.size.coerceAtLeast(1).toFloat()
    val contactList = contacts.values
        .map { ContactStat(it.key, it.label, it.calls, it.seconds, it.missed, it.incoming, it.outgoing) }
        .sortedByDescending { it.calls }

    val missRate = if (inc + miss > 0) miss * 100f / (inc + miss) else 0f
    val night = (0..4).sumOf { byHour[it] }
    val nightShare = if (total > 0) night * 100f / total else 0f
    val outShare = if (inc + out > 0) out * 100f / (inc + out) else 50f

    val persona = when {
        total == 0 -> Persona("🌙", "Quiet Phase", "No calls in this period yet.")
        nightShare >= 20f -> Persona("🦉", "Night Owl", "${nightShare.roundToInt()}% of your calls happen after midnight.")
        missRate >= 35f -> Persona("👻", "Ghost Mode", "About ${missRate.roundToInt()}% of incoming calls go unanswered.")
        avg >= 300 -> Persona("🎙️", "Deep Talker", "Your average conversation lasts ${formatDuration(avg)}.")
        outShare >= 65f -> Persona("📞", "The Initiator", "You place ${outShare.roundToInt()}% of your answered conversations.")
        outShare <= 35f -> Persona("⭐", "In Demand", "People call you far more than you call them.")
        contactList.size < 6 && total > 20 -> Persona("💞", "Inner Circle", "A tight group gets nearly all your calls.")
        else -> Persona("⚖️", "Balanced Caller", "A healthy mix of calling and being called.")
    }

    val insights = ArrayList<Insight>()
    if (total > 0) {
        val ph = byHour.indices.maxByOrNull { byHour[it] } ?: 0
        insights.add(Insight("⏰", "Peak hour", "Most calls happen around ${hourLabel(ph)} (${byHour[ph]} calls)."))
        val pd = byWeekday.indices.maxByOrNull { byWeekday[it] } ?: 0
        insights.add(Insight("📅", "Busiest day", "${WEEKDAYS[pd]}s are your most active day (${byWeekday[pd]} calls)."))
        contactList.firstOrNull()?.let {
            insights.add(Insight("💬", "Most contacted", "${it.label}: ${it.calls} calls, ${formatDuration(it.seconds)} together."))
        }
        longest?.let {
            if (it.duration > 0) insights.add(Insight("🏆", "Longest call", "${formatDuration(it.duration)} with ${it.label}."))
        }
        if (inc + miss > 0) {
            insights.add(Insight("📵", "Missed calls", "$miss of ${inc + miss} incoming calls were missed (${missRate.roundToInt()}%)."))
        }
        if (night > 0) {
            insights.add(Insight("🌙", "After-hours", "$night calls between midnight and 5 AM."))
        }
    }

    return Stats(
        total, inc, out, miss, rej, talk, avg, longest, contacts.size, perDayAvg,
        days, heat, byHour, byWeekday, contactList, insights, persona,
    )
}
