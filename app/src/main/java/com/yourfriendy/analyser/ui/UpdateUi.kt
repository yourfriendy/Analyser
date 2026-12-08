package com.yourfriendy.analyser.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yourfriendy.analyser.update.UpdateState

class UpdateActions(
    val onDownload: () -> Unit,
    val onInstall: () -> Unit,
    val onDismiss: () -> Unit,
    val onRetry: () -> Unit,
)

@Composable
fun UpdateBanner(state: UpdateState, actions: UpdateActions, modifier: Modifier = Modifier) {
    val last = remember { arrayOfNulls<UpdateState>(1) }
    if (state !is UpdateState.Idle) last[0] = state
    AnimatedVisibility(
        visible = state !is UpdateState.Idle,
        enter = expandVertically(tween(350, easing = FastOutSlowInEasing)) + fadeIn(tween(350)),
        exit = shrinkVertically(tween(300)) + fadeOut(tween(200)),
        modifier = modifier,
    ) {
        BannerBody(last[0] ?: state, actions)
    }
}

@Composable
private fun BannerBody(state: UpdateState, a: UpdateActions) {
    val shape = RoundedCornerShape(20.dp)
    Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
        Column(
            Modifier.fillMaxWidth().clip(shape)
                .background(Brush.linearGradient(listOf(Color(0xFF2B2F6B), Color(0xFF1B4B6B))))
                .padding(16.dp)
        ) {
            when (state) {
                is UpdateState.Checking -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = Palette.Cyan, strokeWidth = 2.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("Checking for updates...", color = Palette.Text, fontSize = 14.sp)
                }
                is UpdateState.UpToDate -> Text("✅  You're on the latest version", color = Palette.Text, fontSize = 14.sp)
                is UpdateState.Available -> {
                    Text("🚀  Update available · v${state.info.versionName}", color = Palette.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("%.1f MB · signed release from GitHub".format(state.info.sizeBytes / 1048576f), color = Palette.Muted, fontSize = 12.sp)
                    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = a.onDownload,
                            colors = ButtonDefaults.buttonColors(containerColor = Palette.Violet, contentColor = Color.White),
                        ) { Text("Download") }
                        TextButton(onClick = a.onDismiss) { Text("Later", color = Palette.Muted) }
                    }
                }
                is UpdateState.Downloading -> {
                    val p by animateFloatAsState(state.progress, tween(250), label = "dl")
                    Text("Downloading v${state.info.versionName}  ${(state.progress * 100).toInt()}%", color = Palette.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color(0x22FFFFFF))) {
                        Box(
                            Modifier.fillMaxHeight().fillMaxWidth(p.coerceIn(0.02f, 1f)).clip(RoundedCornerShape(4.dp))
                                .background(Brush.horizontalGradient(listOf(Palette.Violet, Palette.Cyan)))
                        )
                    }
                }
                is UpdateState.Ready -> {
                    Text("✨  v${state.info.versionName} is ready", color = Palette.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = a.onInstall,
                            colors = ButtonDefaults.buttonColors(containerColor = Palette.Incoming, contentColor = Color(0xFF06281C)),
                        ) { Text("Install now", fontWeight = FontWeight.Bold) }
                        TextButton(onClick = a.onDismiss) { Text("Later", color = Palette.Muted) }
                    }
                }
                is UpdateState.Failed -> {
                    Text("⚠️  ${state.message}", color = Palette.Text, fontSize = 14.sp)
                    Row {
                        TextButton(onClick = a.onRetry) { Text("Retry", color = Palette.Cyan) }
                        TextButton(onClick = a.onDismiss) { Text("Dismiss", color = Palette.Muted) }
                    }
                }
                UpdateState.Idle -> {}
            }
        }
    }
}
