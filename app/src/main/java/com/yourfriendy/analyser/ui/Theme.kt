package com.yourfriendy.analyser.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Palette {
    val Bg = Color(0xFF0A0E1A)
    val Bg2 = Color(0xFF111833)
    val Card = Color(0x14FFFFFF)
    val Stroke = Color(0x1FFFFFFF)
    val Text = Color(0xFFF1F4FF)
    val Muted = Color(0xFF93A0C4)
    val Incoming = Color(0xFF34D399)
    val Outgoing = Color(0xFF60A5FA)
    val Missed = Color(0xFFFB7185)
    val Rejected = Color(0xFFFBBF24)
    val Violet = Color(0xFFA78BFA)
    val Cyan = Color(0xFF22D3EE)
    val Pink = Color(0xFFF472B6)
    val Avatars = listOf(Violet, Cyan, Pink, Incoming, Rejected, Outgoing)
}

@Composable
fun AnalyserTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Palette.Violet,
            background = Palette.Bg,
            surface = Palette.Bg2,
            onBackground = Palette.Text,
            onSurface = Palette.Text,
        ),
        content = content,
    )
}

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Palette.Card)
            .border(1.dp, Palette.Stroke, shape)
            .padding(18.dp),
        content = content,
    )
}

@Composable
fun SectionTitle(title: String, sub: String? = null, modifier: Modifier = Modifier) {
    Column(modifier.padding(bottom = 10.dp)) {
        Text(title, color = Palette.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        if (sub != null) Text(sub, color = Palette.Muted, fontSize = 12.sp)
    }
}
