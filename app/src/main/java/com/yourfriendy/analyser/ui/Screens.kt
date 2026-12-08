package com.yourfriendy.analyser.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yourfriendy.analyser.analytics.ContactStat
import com.yourfriendy.analyser.analytics.Insight
import com.yourfriendy.analyser.analytics.Period
import com.yourfriendy.analyser.analytics.Stats
import com.yourfriendy.analyser.analytics.WEEKDAYS_SHORT
import com.yourfriendy.analyser.analytics.bucketDays
import com.yourfriendy.analyser.analytics.formatDuration
import java.time.format.DateTimeFormatter

private val DATE_FMT = DateTimeFormatter.ofPattern("MMM d")
private val ListPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp)

@Composable
fun OverviewScreen(s: Stats, period: Period, modifier: Modifier = Modifier, footer: @Composable () -> Unit = {}) {
    val trend = remember(s) { bucketDays(s.perDay, 30) { it.calls.toDouble() } }
    LazyColumn(modifier, contentPadding = ListPadding, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Box(Modifier.staggerIn(0)) { Hero(s, period) } }
        item { Box(Modifier.staggerIn(1)) { BreakdownCard(s) } }
        item { Box(Modifier.staggerIn(2)) { StatGrid(s) } }
        item {
            GlassCard(Modifier.staggerIn(3)) {
                SectionTitle("Calls over time", "${trend.start.format(DATE_FMT)} - ${trend.end.format(DATE_FMT)}")
                TrendChart(
                    trend.values, Palette.Violet,
                    labels = listOf(trend.start.format(DATE_FMT), trend.end.format(DATE_FMT)),
                )
            }
        }
        item { SectionTitle("Insights", modifier = Modifier.padding(top = 6.dp)) }
        itemsIndexed(s.insights) { i, ins -> Box(Modifier.staggerIn(4 + i)) { InsightRow(ins) } }
        item { footer() }
    }
}

@Composable
private fun Hero(s: Stats, period: Period) {
    val shown = remember { Animatable(0f) }
    LaunchedEffect(s.total) { shown.animateTo(s.total.toFloat(), tween(1100, easing = FastOutSlowInEasing)) }
    val shape = RoundedCornerShape(28.dp)
    Box(
        Modifier.fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF7C5CFF), Color(0xFF2BB5F5))))
            .padding(22.dp)
    ) {
        Column {
            Box(Modifier.clip(RoundedCornerShape(50)).background(Color(0x33FFFFFF)).padding(horizontal = 12.dp, vertical = 6.dp)) {
                Text("${s.persona.emoji}  ${s.persona.title}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            Text(shown.value.toInt().toString(), color = Color.White, fontSize = 64.sp, fontWeight = FontWeight.Black)
            Text("calls ${period.phrase}", color = Color(0xCCFFFFFF), fontSize = 14.sp)
            Spacer(Modifier.height(10.dp))
            Text(s.persona.desc, color = Color(0xE6FFFFFF), fontSize = 13.sp)
        }
    }
}

@Composable
private fun Legend(color: Color, label: String, count: Int, total: Int) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(10.dp))
        Text(label, Modifier.weight(1f), color = Palette.Muted, fontSize = 13.sp)
        val pct = if (total > 0) count * 100 / total else 0
        Text("$count", color = Palette.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text("  $pct%", color = Palette.Muted, fontSize = 11.sp)
    }
}

@Composable
private fun BreakdownCard(s: Stats) {
    GlassCard {
        SectionTitle("Call mix")
        Row(verticalAlignment = Alignment.CenterVertically) {
            DonutChart(
                slices = listOf(
                    s.incoming.toFloat() to Palette.Incoming,
                    s.outgoing.toFloat() to Palette.Outgoing,
                    s.missed.toFloat() to Palette.Missed,
                    s.rejected.toFloat() to Palette.Rejected,
                ),
                centerTop = s.total.toString(), centerBottom = "total",
                modifier = Modifier.width(140.dp),
            )
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Legend(Palette.Incoming, "Incoming", s.incoming, s.total)
                Legend(Palette.Outgoing, "Outgoing", s.outgoing, s.total)
                Legend(Palette.Missed, "Missed", s.missed, s.total)
                Legend(Palette.Rejected, "Rejected", s.rejected, s.total)
            }
        }
    }
}

@Composable
private fun StatTile(emoji: String, label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    GlassCard(modifier) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(accent.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
            Text(emoji, fontSize = 17.sp)
        }
        Spacer(Modifier.height(10.dp))
        Text(value, color = Palette.Text, fontSize = 22.sp, fontWeight = FontWeight.Black, maxLines = 1)
        Text(label, color = Palette.Muted, fontSize = 12.sp)
    }
}

@Composable
private fun StatGrid(s: Stats) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("⏱️", "Talk time", formatDuration(s.talkSeconds), Palette.Violet, Modifier.weight(1f))
            StatTile("📏", "Avg conversation", formatDuration(s.avgSeconds), Palette.Cyan, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("👥", "People", s.uniqueContacts.toString(), Palette.Pink, Modifier.weight(1f))
            StatTile("📆", "Calls per day", "%.1f".format(s.callsPerDay), Palette.Rejected, Modifier.weight(1f))
        }
    }
}

@Composable
private fun InsightRow(i: Insight) {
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

@Composable
fun TrendsScreen(s: Stats, modifier: Modifier = Modifier) {
    val calls = remember(s) { bucketDays(s.perDay, 30) { it.calls.toDouble() } }
    val talk = remember(s) { bucketDays(s.perDay, 30) { it.seconds / 60.0 } }
    val range = listOf(calls.start.format(DATE_FMT), calls.end.format(DATE_FMT))
    val hourMax = s.byHour.indices.maxByOrNull { s.byHour[it] } ?: -1
    val dayMax = s.byWeekday.indices.maxByOrNull { s.byWeekday[it] } ?: -1
    LazyColumn(modifier, contentPadding = ListPadding, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            GlassCard(Modifier.staggerIn(0)) {
                SectionTitle("Daily calls", "Taller bar = busier day")
                BarChart(calls.values, Palette.Outgoing, labels = range, highlight = calls.values.indices.maxByOrNull { calls.values[it] } ?: -1)
            }
        }
        item {
            GlassCard(Modifier.staggerIn(1)) {
                SectionTitle("Talk time", "Minutes on the phone")
                BarChart(talk.values, Palette.Incoming, labels = range)
            }
        }
        item {
            GlassCard(Modifier.staggerIn(2)) {
                SectionTitle("Time of day", "When the phone rings")
                BarChart(
                    s.byHour.map { it.toFloat() }, Palette.Violet, height = 130.dp, highlight = hourMax,
                    labels = listOf("12 AM", "6 AM", "12 PM", "6 PM", "11 PM"),
                )
            }
        }
        item {
            GlassCard(Modifier.staggerIn(3)) {
                SectionTitle("Day of week")
                BarChart(
                    s.byWeekday.map { it.toFloat() }, Palette.Pink, highlight = dayMax,
                    labels = WEEKDAYS_SHORT,
                )
            }
        }
        item {
            GlassCard(Modifier.staggerIn(4)) {
                SectionTitle("Weekly heatmap", "Brighter = more calls")
                HeatMap(s.heat, Palette.Cyan, rowLabels = WEEKDAYS_SHORT)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PeopleScreen(s: Stats, modifier: Modifier = Modifier) {
    var sort by rememberSaveable { mutableIntStateOf(0) }
    val list = when (sort) {
        0 -> s.contacts.sortedByDescending { it.calls }
        1 -> s.contacts.sortedByDescending { it.seconds }
        else -> s.contacts.filter { it.missed > 0 }.sortedByDescending { it.missed }
    }.take(25)
    val maxV = (list.maxOfOrNull { metric(sort, it) } ?: 1L).coerceAtLeast(1L)
    LazyColumn(modifier, contentPadding = ListPadding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Most calls", "Most time", "Most missed").forEachIndexed { i, t ->
                    Pill(t, sort == i) { sort = i }
                }
            }
        }
        itemsIndexed(list, key = { _, c -> c.key }) { idx, c ->
            Box(Modifier.animateItemPlacement(tween(400, easing = FastOutSlowInEasing)).staggerIn(idx)) {
                ContactRow(idx + 1, c, metric(sort, c).toFloat() / maxV, sort)
            }
        }
    }
}

private fun metric(sort: Int, c: ContactStat): Long = when (sort) {
    0 -> c.calls.toLong()
    1 -> c.seconds
    else -> c.missed.toLong()
}

@Composable
fun Pill(text: String, selected: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) Palette.Violet.copy(alpha = 0.45f) else Palette.Card, tween(250), label = "pillBg")
    val fg by animateColorAsState(if (selected) Color.White else Palette.Muted, tween(250), label = "pillFg")
    Box(
        Modifier.clip(RoundedCornerShape(50)).background(bg).clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            color = fg,
        )
    }
}

@Composable
private fun ContactRow(rank: Int, c: ContactStat, frac: Float, sort: Int) {
    val accent = Palette.Avatars[(c.label.hashCode() and 0x7fffffff) % Palette.Avatars.size]
    val initial = c.label.firstOrNull { it.isLetter() }?.uppercase() ?: "#"
    val value = when (sort) {
        0 -> "${c.calls} calls"
        1 -> formatDuration(c.seconds)
        else -> "${c.missed} missed"
    }
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("$rank", color = Palette.Muted, fontSize = 12.sp, modifier = Modifier.width(22.dp))
            Box(Modifier.size(42.dp).clip(CircleShape).background(accent.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
                Text(initial, color = accent, fontSize = 18.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(c.label, color = Palette.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${c.incoming} in · ${c.outgoing} out · ${formatDuration(c.seconds)}",
                    color = Palette.Muted, fontSize = 12.sp, maxLines = 1,
                )
            }
            Text(value, color = Palette.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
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
}
