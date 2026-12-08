package com.yourfriendy.analyser.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatParserTest {
    @Test fun androidDayFirst24h() {
        val c = ChatParser.parse("31/12/2023, 22:45 - Asha: Happy new year!\n01/01/2024, 00:05 - Ravi: You too \uD83D\uDE00\nsecond line\n")
        assertEquals(2, c.messages.size)
        assertEquals(31, c.messages[0].time.dayOfMonth)
        assertEquals("You too \uD83D\uDE00\nsecond line", c.messages[1].text)
    }

    @Test fun androidMonthFirst12hNarrowSpace() {
        val c = ChatParser.parse("12/31/23, 10:45\u202FPM - Asha: hi\n01/01/24, 12:05\u202FAM - Ravi: yo\n")
        assertEquals(22, c.messages[0].time.hour)
        assertEquals(12, c.messages[0].time.monthValue)
        assertEquals(0, c.messages[1].time.hour)
    }

    @Test fun iosFormatAndSystemLines() {
        val c = ChatParser.parse("[31/12/2023, 22:45:10] Asha: hello\n[31/12/2023, 22:46:00] Asha created group \u201CFoo: bar\u201D\n[31/12/2023, 22:47:00] Ravi: <attached: 0001-PHOTO.jpg>\n")
        assertEquals(2, c.messages.size)
        assertTrue(c.messages[1].isMedia)
    }

    @Test fun skipsSystemMessageWithoutSender() {
        val c = ChatParser.parse("01/02/2024, 09:00 - Messages and calls are end-to-end encrypted.\n01/02/2024, 09:01 - Asha: ok\n")
        assertEquals(1, c.messages.size)
    }

    @Test fun analyticsBasics() {
        val c = ChatParser.parse(
            "01/02/2024, 09:00 - A: hello there?\n01/02/2024, 09:01 - B: hi \uD83D\uDE00\n01/02/2024, 09:03 - A: <Media omitted>\n" +
                "03/02/2024, 01:00 - B: late night\n"
        )
        val s = analyseChat(c)
        assertNotNull(s)
        s!!
        assertEquals(4, s.total)
        assertEquals(false, s.isGroup)
        assertEquals(1, s.media)
        assertEquals(2, s.activeDays)
        assertEquals(3, s.spanDays)
        assertEquals(1, s.topEmojis.size)
        assertEquals(60L, s.people.first { it.name == "B" }.medianReplySec)
    }

    @Test fun demoChatParsesAsGroup() {
        val s = analyseChat(DemoChat.generate())!!
        assertTrue(s.isGroup)
        assertEquals(5, s.people.size)
        assertTrue(s.total > 1000)
    }
}
