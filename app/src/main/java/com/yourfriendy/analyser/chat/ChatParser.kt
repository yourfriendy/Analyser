package com.yourfriendy.analyser.chat

import java.time.LocalDateTime

/** One message of an exported WhatsApp chat. [time] is the wall-clock time written in the export. */
data class ChatMessage(val time: LocalDateTime, val sender: String, val text: String, val isMedia: Boolean, val isDeleted: Boolean)

data class ParsedChat(val title: String, val messages: List<ChatMessage>)

/** Parses WhatsApp "Export chat" text (Android and iOS, 12h/24h, day-first/month-first). Pure Kotlin, offline. */
object ChatParser {
    private const val D = "(\\d{1,4}[/.\\-]\\d{1,2}[/.\\-]\\d{1,4})"
    private const val T = "(\\d{1,2}[:.]\\d{2}(?:[:.]\\d{2})?)"
    private const val AP = "([AaPp]\\.?\\s?[Mm]\\.?)"
    private val HEADER = Regex("^\\[?$D,?\\s+$T\\s*$AP?(?:\\]\\s*|\\s+-\\s+)(.*)$")

    private class Raw(val a: Int, val b: Int, val c: Int, val yearFirst: Boolean, val h: Int, val m: Int, val s: Int, val pm: Int, val body: String)

    fun parse(text: String, title: String = "Chat"): ParsedChat {
        val raws = ArrayList<Raw>()
        val bodies = ArrayList<StringBuilder>()
        for (line0 in text.lineSequence()) {
            val line = clean(line0)
            val m = HEADER.matchEntire(line)
            if (m != null) {
                val dp = m.groupValues[1].split('/', '.', '-')
                val tp = m.groupValues[2].split(':', '.')
                val ap = m.groupValues[3].lowercase().firstOrNull()
                if (dp.size != 3) continue
                raws += Raw(
                    dp[0].toInt(), dp[1].toInt(), dp[2].toInt(), dp[0].length == 4,
                    tp[0].toInt(), tp[1].toInt(), tp.getOrNull(2)?.toInt() ?: 0,
                    when (ap) { 'a' -> 0; 'p' -> 1; else -> -1 }, "",
                )
                bodies += StringBuilder(m.groupValues[4])
            } else if (bodies.isNotEmpty()) {
                bodies.last().append('\n').append(line)
            }
        }
        val dayFirst = detectDayFirst(raws)
        val out = ArrayList<ChatMessage>(raws.size)
        for (i in raws.indices) {
            val r = raws[i]
            val body = bodies[i].toString().trim()
            val colon = body.indexOf(": ")
            if (colon < 1 || colon > 50) continue                       // system message
            val sender = body.substring(0, colon).trim()
            if (sender.any { it == '\u201C' || it == '\u201D' || it == '"' }) continue
            val msg = body.substring(colon + 2).trim()
            val time = toTime(r, dayFirst) ?: continue
            out += ChatMessage(time, sender, msg, isMedia(msg), isDeleted(msg))
        }
        out.sortBy { it.time }
        return ParsedChat(title, out)
    }

    private fun clean(s: String) = s.replace('\u202F', ' ').replace('\u00A0', ' ')
        .replace("\u200E", "").replace("\u200F", "").replace("\uFEFF", "")

    private fun detectDayFirst(raws: List<Raw>): Boolean {
        val dated = raws.filter { !it.yearFirst }
        if (dated.any { it.a > 12 }) return true
        if (dated.any { it.b > 12 }) return false
        return true
    }

    private fun toTime(r: Raw, dayFirst: Boolean): LocalDateTime? = try {
        val (y, mo, d) = when {
            r.yearFirst -> Triple(r.a, r.b, r.c)
            dayFirst -> Triple(r.c, r.b, r.a)
            else -> Triple(r.c, r.a, r.b)
        }
        val year = if (y < 100) 2000 + y else y
        var h = r.h
        if (r.pm >= 0) { h %= 12; if (r.pm == 1) h += 12 }
        LocalDateTime.of(year, mo, d, h, r.m, r.s)
    } catch (e: Exception) { null }

    fun isMedia(t: String): Boolean {
        val l = t.lowercase()
        return (l.contains("omitted") && l.length < 40) || l.startsWith("<attached:") || l.contains("(file attached)")
    }

    private fun isDeleted(t: String) = t == "This message was deleted" || t == "You deleted this message"
}
