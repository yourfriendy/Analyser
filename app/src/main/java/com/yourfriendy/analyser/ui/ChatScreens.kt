package com.yourfriendy.analyser.ui

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yourfriendy.analyser.analytics.WEEKDAYS_SHORT
import com.yourfriendy.analyser.chat.ChatImport
import com.yourfriendy.analyser.chat.ChatInsight
import com.yourfriendy.analyser.chat.ChatStats
import com.yourfriendy.analyser.chat.DemoChat
import com.yourfriendy.analyser.chat.PersonStat
import com.yourfriendy.analyser.chat.analyseChat
import com.yourfriendy.analyser.chat.niceSeconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.format.DateTimeFormatter

private val ChatPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp)
private val LONG_DATE = DateTimeFormatter.ofPattern("MMM d, yyyy")

/** Holds the imported chat so it survives tab switches. Parsing and stats run off the main thread. */
class ChatController {
    var stats by mutableStateOf<ChatStats?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    suspend fun importUri(context: Context, uri: Uri) {
        loading = true
        error = null
        try {
            val r = withContext(Dispatchers.IO) { analyseChat(ChatImport.load(context, uri)) }
            if (r == null) error = "No messages found in that file. In WhatsApp use Export chat (without media) and pick the .txt or .zip." else stats = r
        } catch (e: Exception) {
            error = "Couldn't read that file. Export the chat from WhatsApp as .txt or .zip and try again."
        }
        loading = false
    }

    suspend fun demo() {
        loading = true
        error = null
        stats = withContext(Dispatchers.Default) { analyseChat(DemoChat.generate()) }
        loading = false
    }

    fun clear() {
        stats = null
        error = null
    }
}

/** Full-screen wrapper used from the welcome screen and the share sheet. */
@Composable
fun ChatStandalone(ctl: ChatController, onBack: () -> Unit) {
    Scaffold(containerColor = Color.Transparent) { inner ->
        Column(Modifier.padding(inner)) {
            Row(Modifier.fillMaxWidth().padding(start = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("← Back", color = Palette.Cyan) }
            }
            ChatTab(ctl, Modifier.fillMaxSize())
        }
    }
}

@Composable
fun ChatTab(ctl: ChatController, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch { ctl.importUri(context, uri) }
    }
    val s = ctl.stats
    when {
        ctl.loading -> Box(modifier, contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Palette.Violet) }
        s == null -> ChatIntro(
            error = ctl.error, modifier = modifier,
            onPick = { picker.launch(arrayOf("*/*")) },
            onDemo = { scope.launch { ctl.demo() } },
        )
        else -> ChatResults(s, modifier, onNew = { ctl.clear() })
    }
}

@Composable
private fun ChatIntro(error: String?, modifier: Modifier, onPick: () -> Unit, onDemo: () -> Unit) {
    LazyColumn(modifier, contentPadding = ChatPadding, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            GlassCard(Modifier.staggerIn(0)) {
                Text("💬", fontSize = 40.sp)
                Spacer(Modifier.height(6.dp))
                Text("WhatsApp chat & group analyser", color = Palette.Text, fontSize = 22.sp, fontWeight = FontWeight.Black)
                Text(
                    "See who talks the most, who replies fastest, when the chat is alive, favourite words and emojis.",
                    color = Palette.Muted, fontSize = 14.sp,
                )
            }
        }
        item {
            GlassCard(Modifier.staggerIn(1)) {
                SectionTitle("How to export", "Works for chats and groups")
                Step(1, "Open a chat or group in WhatsApp")
                Step(2, "Menu (⋮) → More → Export chat → Without media")
                Step(3, "Choose Call Analyser in the share sheet, or pick the file here")
            }
        }
        item {
            GlassCard(Modifier.staggerIn(2)) {
                Text("🔒  Stays on your phone", color = Palette.Text, fontWeight = FontWeight.Bold)
                Text("The file is read and analysed on-device. Nothing is uploaded.", color = Palette.Muted, fontSize = 13.sp)
            }
        }
        item {
            Column(Modifier.staggerIn(3)) {
                if (error != null) {
                    Text(error, color = Palette.Missed, fontSize = 13.sp, modifier = Modifier.padding(bottom = 10.dp))
                }
                Button(
                    onClick = onPick, modifier = Modifier.fillMaxWidth().height(54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Palette.Violet, contentColor = Color.White),
                ) { Text("Choose chat file (.txt / .zip)", fontWeight = FontWeight.Bold) }
                TextButton(onClick = onDemo, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Try with a demo group chat", color = Palette.Cyan)
                }
            }
        }
    }
}

@Composable
private fun Step(n: Int, text: String) {
    Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(26.dp).clip(CircleShape).background(Palette.Violet.copy(alpha = 0.3f)), contentAlignment = Alignment.Center) {
            Text("$n", color = Palette.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Text(text, color = Palette.Text, fontSize = 14.sp)
    }
}

private fun personColor(s: ChatStats, name: String): Color =
    Palette.Avatars[s.people.indexOfFirst { it.name == name }.coerceAtLeast(0) % Palette.Avatars.size]

@Composable
private fun ChatResults(s: ChatStats, modifier: Modifier, onNew: () -> Unit) {
    var sort by rememberSaveable { mutableIntStateOf(0) }
    val sorted = when (sort) {
        0 -> s.people.sortedByDescending { it.messages }
        1 -> s.people.sortedByDescending { it.words }
        2 -> s.people.sortedByDescending { it.emojis }
        else -> s.people.sortedByDescending { it.media }
    }.take(25)
    val maxV = (sorted.maxOfOrNull { metric(sort, it) } ?: 1).coerceAtLeast(1)
    val hourMax = s.byHour.indices.maxByOrNull { s.byHour[it] } ?: -1
    val dayMax = s.byWeekday.indices.maxByOrNull { s.byWeekday[it] } ?: -1
    val tlFmt = DateTimeFormatter.ofPattern(if (s.timelineUnit == "month") "MMM yy" else "MMM d")
    val tlLabels = listOf(s.timelineStart.format(tlFmt), s.last.format(tlFmt))
    val donut = remember(s) {
        val top = s.people.take(5)
        val rest = s.total - top.sumOf { it.messages }
        top.map { it.messages.toFloat() to personColor(s, it.name) } +
            (if (rest > 0) listOf(rest.toFloat() to Palette.Muted) else emptyList())
    }

    LazyColumn(modifier, contentPadding = ChatPadding, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            GlassCard(Modifier.staggerIn(0)) {
                Text(if (s.isGroup) "👥  Group · ${s.people.size} people" else "💬  Chat", color = Palette.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(s.title, color = Palette.Text, fontSize = 24.sp, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("${s.first.format(LONG_DATE)} – ${s.last.format(LONG_DATE)}", color = Palette.Muted, fontSize = 12.sp)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MiniStat("✉️", "Messages", "${s.total}", Palette.Violet, Modifier.weight(1f))
                    MiniStat("📆", "Active days", "${s.activeDays}/${s.spanDays}", Palette.Cyan, Modifier.weight(1f))
                    MiniStat("📎", "Media", "${s.media}", Palette.Pink, Modifier.weight(1f))
                }
            }
        }
        item {
            GlassCard(Modifier.staggerIn(1)) {
                SectionTitle("Who talks the most", "Share of all messages")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DonutChart(donut, "${s.total}", "messages", Modifier.size(150.dp))
                    Spacer(Modifier.width(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        s.people.take(5).forEach { p ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(10.dp).clip(CircleShape).background(personColor(s, p.name)))
                                Spacer(Modifier.width(8.dp))
                                Text(p.name, color = Palette.Text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(92.dp))
                                Text("${p.messages * 100 / s.total}%", color = Palette.Muted, fontSize = 12.sp)
                            }
                        }
                        if (s.people.size > 5) Text("+${s.people.size - 5} more", color = Palette.Muted, fontSize = 12.sp)
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.staggerIn(2)) {
                listOf("Messages", "Words", "Emojis", "Media").forEachIndexed { i, t -> Pill(t, sort == i) { sort = i } }
            }
        }
        itemsIndexed(sorted, key = { _, p -> p.name }) { idx, p ->
            Box(Modifier.staggerIn(idx)) { PersonRow(idx + 1, p, metric(sort, p).toFloat() / maxV, sort, personColor(s, p.name)) }
        }
        item {
            GlassCard(Modifier.staggerIn(0)) {
                SectionTitle("Activity over time", "Messages per ${s.timelineUnit}")
                BarChart(s.timeline.map { it.toFloat() }, Palette.Outgoing, labels = tlLabels, highlight = s.timeline.indices.maxByOrNull { s.timeline[it] } ?: -1)
            }
        }
        item {
            GlassCard(Modifier.staggerIn(0)) {
                SectionTitle("Time of day", "When the chat is alive")
                BarChart(
                    s.byHour.map { it.toFloat() }, Palette.Violet, height = 130.dp, highlight = hourMax,
                    labels = listOf("12 AM", "6 AM", "12 PM", "6 PM", "11 PM"),
                )
            }
        }
        item {
            GlassCard(Modifier.staggerIn(0)) {
                SectionTitle("Day of week")
                BarChart(s.byWeekday.map { it.toFloat() }, Palette.Pink, highlight = dayMax, labels = WEEKDAYS_SHORT)
            }
        }
        item {
            GlassCard(Modifier.staggerIn(0)) {
                SectionTitle("Weekly heatmap", "Brighter = more messages")
                HeatMap(s.heat, Palette.Incoming, rowLabels = WEEKDAYS_SHORT)
            }
        }
        if (s.topWords.isNotEmpty()) item {
            GlassCard(Modifier.staggerIn(0)) {
                SectionTitle("Favourite words", "Common filler words are skipped")
                val maxW = s.topWords.first().second
                s.topWords.forEach { (w, c) ->
                    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(w, color = Palette.Text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(92.dp))
                        Box(Modifier.weight(1f)) { GrowBar(c.toFloat() / maxW, Palette.Cyan) }
                        Text("$c", color = Palette.Muted, fontSize = 12.sp, modifier = Modifier.width(44.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End)
                    }
                }
            }
        }
        if (s.topEmojis.isNotEmpty()) item {
            GlassCard(Modifier.staggerIn(0)) {
                SectionTitle("Top emojis")
                s.topEmojis.chunked(4).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { (e, c) ->
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(Color(0x14FFFFFF)).padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(e, fontSize = 26.sp)
                                Text("$c", color = Palette.Muted, fontSize = 12.sp)
                            }
                        }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        itemsIndexed(s.insights) { i, ins -> Box(Modifier.staggerIn(i)) { ChatInsightRow(ins) } }
        item {
            TextButton(onClick = onNew, modifier = Modifier.fillMaxWidth()) {
                Text("Analyse another chat", color = Palette.Cyan, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun metric(sort: Int, p: PersonStat): Int = when (sort) {
    0 -> p.messages
    1 -> p.words
    2 -> p.emojis
    else -> p.media
}

@Composable
private fun MiniStat(emoji: String, label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(accent.copy(alpha = 0.14f)).padding(12.dp),
    ) {
        Text(emoji, fontSize = 18.sp)
        Text(value, color = Palette.Text, fontSize = 18.sp, fontWeight = FontWeight.Black, maxLines = 1)
        Text(label, color = Palette.Muted, fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
private fun PersonRow(rank: Int, p: PersonStat, frac: Float, sort: Int, accent: Color) {
    val initial = p.name.firstOrNull { it.isLetter() }?.uppercase() ?: "#"
    val value = when (sort) {
        0 -> "${p.messages} msgs"
        1 -> "${p.words} words"
        2 -> "${p.emojis} emojis"
        else -> "${p.media} media"
    }
    val reply = p.medianReplySec?.let { " · replies in ${niceSeconds(it)}" } ?: ""
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("$rank", color = Palette.Muted, fontSize = 12.sp, modifier = Modifier.width(22.dp))
            Box(Modifier.size(42.dp).clip(CircleShape).background(accent.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
                Text(initial, color = accent, fontSize = 18.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(p.name, color = Palette.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${"%.1f".format(p.avgWords)} words/msg · ${p.starts} starts$reply",
                    color = Palette.Muted, fontSize = 12.sp, maxLines = 2,
                )
            }
            Text(value, color = Palette.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        GrowBar(frac, accent)
    }
}

@Composable
private fun GrowBar(frac: Float, accent: Color) {
    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0x14FFFFFF))) {
        val grow = remember { Animatable(0f) }
        LaunchedEffect(frac) { grow.animateTo(frac.coerceIn(0.03f, 1f), tween(700, easing = FastOutSlowInEasing)) }
        Box(
            Modifier.fillMaxWidth().fillMaxHeight()
                .graphicsLayer { scaleX = grow.value; transformOrigin = TransformOrigin(0f, 0.5f) }
                .background(Brush.horizontalGradient(listOf(accent, accent.copy(alpha = 0.5f))))
        )
    }
}

@Composable
private fun ChatInsightRow(i: ChatInsight) {
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(i.emoji, fontSize = 26.sp)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(i.title, color = Palette.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(i.body, color = Palette.Muted, fontSize = 13.sp)
            }
        }
    }
}
