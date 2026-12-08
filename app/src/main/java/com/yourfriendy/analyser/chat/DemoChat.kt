package com.yourfriendy.analyser.chat

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.random.Random

/** Believable fake group chat in real WhatsApp export format, so the parser and screens can be explored offline. */
object DemoChat {
    fun generate(): ParsedChat {
        val rnd = Random(7)
        val names = listOf("Aarav", "Meera", "Kabir", "Zoya", "Rohan")
        val weights = listOf(34, 28, 16, 14, 8)
        val lines = listOf(
            "Are we still on for tonight? \uD83C\uDF89", "haha that was hilarious \uD83D\uDE02\uD83D\uDE02", "Send the pics please",
            "<Media omitted>", "Running 10 minutes late, sorry!", "Who is bringing the snacks?", "Good morning everyone \u2600\uFE0F",
            "Did you see the match last night? Unreal.", "Let's plan the trip for December", "Okay sounds perfect \uD83D\uDC4D",
            "I can't believe it's already Friday", "Dinner at 8, the usual place?", "Happy birthday!! \uD83C\uDF82\u2764\uFE0F",
            "Lunch tomorrow anyone?", "Working late again... \uD83D\uDE29", "That movie was so good, we should watch the sequel",
        )
        val fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy, HH:mm")
        val start = LocalDateTime.now().minusDays(120).withHour(8).withMinute(0).withSecond(0).withNano(0)
        val sb = StringBuilder("12/01/2020, 09:00 - Messages and calls are end-to-end encrypted.\n")
        var t = start
        repeat(1600) {
            t = t.plusMinutes(rnd.nextLong(1, 55))
            if (rnd.nextInt(14) == 0) t = t.plusHours(rnd.nextLong(5, 30))
            val h = t.hour
            if (h in 1..6 && rnd.nextInt(4) != 0) t = t.plusHours((7 - h).toLong())
            var r = rnd.nextInt(weights.sum()); var who = 0
            while (r >= weights[who]) { r -= weights[who]; who++ }
            sb.append(fmt.format(t)).append(" - ").append(names[who]).append(": ").append(lines[rnd.nextInt(lines.size)]).append('\n')
        }
        return ChatParser.parse(sb.toString(), "Weekend Squad (demo)")
    }
}
