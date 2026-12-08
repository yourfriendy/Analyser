package com.yourfriendy.analyser.chat

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

data class PersonStat(
    val name: String, val messages: Int, val words: Int, val emojis: Int, val media: Int,
    val avgWords: Float, val longest: Int, val starts: Int, val medianReplySec: Long?, val night: Int, val questions: Int,
)

data class ChatInsight(val emoji: String, val title: String, val body: String)

data class ChatStats(
    val title: String, val total: Int, val isGroup: Boolean,
    val first: LocalDate, val last: LocalDate, val spanDays: Int, val activeDays: Int,
    val people: List<PersonStat>,
    val byHour: IntArray, val byWeekday: IntArray, val heat: IntArray,
    val timeline: List<Int>, val timelineStart: LocalDate, val timelineUnit: String,
    val topWords: List<Pair<String, Int>>, val topEmojis: List<Pair<String, Int>>,
    val busiestDay: Pair<LocalDate, Int>, val longestStreak: Int,
    val media: Int, val insights: List<ChatInsight>,
)

private val STOP = ("the and for you that with have this are was but not your from they will what just can all out get got has had " +
    "his her she him them then than there their been were would could about when who how why one its our too now yes yeah ok okay " +
    "hai hain hoga hogi kya nahi nhi haan han aur toh bhi mai main hum tum tha thi the kar kab kaise kuch koi yeh woh isko usko " +
    "se ko ka ki ke ne hi na ho raha rahi bhai bro lol hmm omitted media image video sticker audio gif document deleted message http https www com").split(" ").toSet()

private val WORD = Regex("[\\p{L}\\p{N}']+")
private const val SESSION_GAP_H = 6L

fun isEmoji(cp: Int) = (cp in 0x1F300..0x1FAFF && cp !in 0x1F3FB..0x1F3FF) || cp in 0x1F000..0x1F2FF ||
    cp in 0x2600..0x27BF || cp == 0x2B50 || cp == 0x2B55 || cp in 0x1F680..0x1F6FF

fun analyseChat(chat: ParsedChat): ChatStats? {
    val msgs = chat.messages
    if (msgs.isEmpty()) return null
    val names = msgs.map { it.sender }.distinct()
    val idx = names.withIndex().associate { it.value to it.index }
    val n = names.size
    val count = IntArray(n); val words = IntArray(n); val emo = IntArray(n); val media = IntArray(n)
    val longest = IntArray(n); val starts = IntArray(n); val night = IntArray(n); val qs = IntArray(n)
    val replies = List(n) { ArrayList<Long>() }
    val byHour = IntArray(24); val byDay = IntArray(7); val heat = IntArray(7 * 24)
    val perDate = HashMap<LocalDate, Int>()
    val wordCount = HashMap<String, Int>(); val emojiCount = HashMap<String, Int>()

    var prev: ChatMessage? = null
    for (m in msgs) {
        val i = idx.getValue(m.sender)
        count[i]++
        val h = m.time.hour; val wd = m.time.dayOfWeek.value - 1
        byHour[h]++; byDay[wd]++; heat[wd * 24 + h]++
        if (h < 5) night[i]++
        perDate.merge(m.time.toLocalDate(), 1, Int::plus)
        if (m.isMedia) media[i]++
        if (!m.isMedia && !m.isDeleted) {
            var w = 0
            for (x in WORD.findAll(m.text.lowercase())) {
                w++
                val t = x.value.trim('\'')
                if (t.length >= 3 && t !in STOP && !t.all { it.isDigit() }) wordCount.merge(t, 1, Int::plus)
            }
            words[i] += w
            if (w > longest[i]) longest[i] = w
            if (m.text.contains('?')) qs[i]++
            var k = 0
            while (k < m.text.length) {
                val cp = m.text.codePointAt(k)
                if (isEmoji(cp)) { emo[i]++; emojiCount.merge(String(Character.toChars(cp)), 1, Int::plus) }
                k += Character.charCount(cp)
            }
        }
        val p = prev
        if (p == null) starts[i]++
        else {
            val gap = Duration.between(p.time, m.time)
            if (gap.toHours() >= SESSION_GAP_H) starts[i]++
            else if (p.sender != m.sender) replies[i] += gap.seconds
        }
        prev = m
    }

    val people = names.indices.map { i ->
        val textMsgs = (count[i] - media[i]).coerceAtLeast(1)
        PersonStat(
            names[i], count[i], words[i], emo[i], media[i], words[i].toFloat() / textMsgs, longest[i], starts[i],
            replies[i].sorted().let { if (it.isEmpty()) null else it[it.size / 2] }, night[i], qs[i],
        )
    }.sortedByDescending { it.messages }

    val first = msgs.first().time.toLocalDate(); val last = msgs.last().time.toLocalDate()
    val span = (ChronoUnit.DAYS.between(first, last) + 1).toInt()
    val busiest = perDate.maxByOrNull { it.value }!!
    val (timeline, unit, tlStart) = bucketTimeline(perDate, first, last, span)
    val streak = longestStreak(perDate.keys)

    val topWords = wordCount.entries.sortedByDescending { it.value }.take(12).map { it.key to it.value }
    val topEmojis = emojiCount.entries.sortedByDescending { it.value }.take(8).map { it.key to it.value }
    val isGroup = n > 2

    val ins = ArrayList<ChatInsight>()
    val top = people.first()
    ins += ChatInsight("👑", if (isGroup) "Group chatterbox" else "Talks the most",
        "${top.name} sent ${top.messages} messages (${top.messages * 100 / msgs.size}% of the chat).")
    people.maxByOrNull { it.starts }?.let { if (it.starts > 1) ins += ChatInsight("💬", "Conversation starter", "${it.name} opened ${it.starts} conversations.") }
    people.filter { it.medianReplySec != null }.minByOrNull { it.medianReplySec!! }?.let {
        ins += ChatInsight("⚡", "Fastest replier", "${it.name} usually answers within ${niceSeconds(it.medianReplySec!!)}.")
    }
    people.maxByOrNull { it.night }?.let { if (it.night >= 5) ins += ChatInsight("🦉", "Night owl", "${it.name} sent ${it.night} messages between midnight and 5 AM.") }
    people.maxByOrNull { it.emojis }?.let { if (it.emojis >= 5) ins += ChatInsight("😄", "Emoji champion", "${it.name} used ${it.emojis} emojis.") }
    people.filter { it.messages >= 5 }.maxByOrNull { it.avgWords }?.let { ins += ChatInsight("📖", "Essay writer", "${it.name} averages ${"%.1f".format(it.avgWords)} words per message.") }
    people.maxByOrNull { it.questions }?.let { if (it.questions >= 5) ins += ChatInsight("❓", "Curious one", "${it.name} asked in ${it.questions} messages.") }
    ins += ChatInsight("📅", "Busiest day", "${busiest.key.format(DateTimeFormatter.ofPattern("MMM d, yyyy"))} had ${busiest.value} messages.")
    ins += ChatInsight("🔥", "Longest streak", "$streak days in a row with at least one message.")

    return ChatStats(
        chat.title, msgs.size, isGroup, first, last, span, perDate.size, people, byHour, byDay, heat,
        timeline, tlStart, unit, topWords, topEmojis, busiest.key to busiest.value, streak, media.sum(), ins,
    )
}

private fun bucketTimeline(perDate: Map<LocalDate, Int>, first: LocalDate, last: LocalDate, span: Int): Triple<List<Int>, String, LocalDate> {
    val unit = when { span <= 45 -> "day"; span <= 400 -> "week"; else -> "month" }
    val keyOf = { d: LocalDate ->
        when (unit) {
            "day" -> d
            "week" -> d.with(DayOfWeek.MONDAY)
            else -> d.withDayOfMonth(1)
        }
    }
    val step = { d: LocalDate -> when (unit) { "day" -> d.plusDays(1); "week" -> d.plusWeeks(1); else -> d.plusMonths(1) } }
    val sums = HashMap<LocalDate, Int>()
    perDate.forEach { (d, c) -> sums.merge(keyOf(d), c, Int::plus) }
    val out = ArrayList<Int>()
    var d = keyOf(first)
    var start = d
    val end = keyOf(last)
    while (!d.isAfter(end)) { out += sums[d] ?: 0; d = step(d) }
    repeat((out.size - 36).coerceAtLeast(0)) { start = step(start) }
    return Triple(out.takeLast(36), unit, start)
}

private fun longestStreak(days: Set<LocalDate>): Int {
    var best = 0; var cur = 0; var prev: LocalDate? = null
    for (d in days.sorted()) {
        cur = if (prev != null && prev.plusDays(1) == d) cur + 1 else 1
        if (cur > best) best = cur
        prev = d
    }
    return best
}

fun niceSeconds(s: Long): String = when {
    s < 60 -> "${s}s"
    s < 3600 -> "${s / 60} min"
    else -> "%.1f h".format(s / 3600.0)
}
