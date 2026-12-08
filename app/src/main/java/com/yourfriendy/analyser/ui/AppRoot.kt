package com.yourfriendy.analyser.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.yourfriendy.analyser.analytics.Period
import com.yourfriendy.analyser.analytics.analyse
import com.yourfriendy.analyser.data.CallEntry
import com.yourfriendy.analyser.data.CallLogRepository
import com.yourfriendy.analyser.data.DemoData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun granted(c: Context) =
    ContextCompat.checkSelfPermission(c, Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED

@Composable
fun AppRoot() {
    val context = LocalContext.current
    var hasPerm by remember { mutableStateOf(granted(context)) }
    var denied by remember { mutableStateOf(false) }
    var demo by rememberSaveable { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var calls by remember { mutableStateOf<List<CallEntry>?>(null) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasPerm = it
        denied = !it
    }
    DisposableEffect(context) {
        val activity = context as? ComponentActivity
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) hasPerm = granted(context)
        }
        activity?.lifecycle?.addObserver(obs)
        onDispose { activity?.lifecycle?.removeObserver(obs) }
    }
    LaunchedEffect(hasPerm, demo, reload) {
        calls = when {
            demo -> DemoData.generate()
            hasPerm -> withContext(Dispatchers.IO) {
                try { CallLogRepository.load(context) } catch (e: Exception) { emptyList() }
            }
            else -> null
        }
    }

    Box(Modifier.fillMaxSize().background(Palette.Bg)) {
        Backdrop()
        val list = calls
        when {
            !hasPerm && !demo -> Welcome(
                denied = denied,
                onGrant = { launcher.launch(Manifest.permission.READ_CALL_LOG) },
                onDemo = { demo = true },
                onSettings = {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))
                    )
                },
            )
            list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Palette.Violet)
            }
            else -> Dashboard(list, demo, onExitDemo = { demo = false; calls = null }, onRefresh = { reload++ })
        }
    }
}

@Composable
private fun Backdrop() {
    Canvas(Modifier.fillMaxSize()) {
        drawCircle(
            Brush.radialGradient(listOf(Color(0x557C5CFF), Color.Transparent), center = Offset(size.width, 0f), radius = size.width * 0.9f),
            radius = size.width * 0.9f, center = Offset(size.width, 0f),
        )
        drawCircle(
            Brush.radialGradient(listOf(Color(0x3322D3EE), Color.Transparent), center = Offset(0f, size.height * 0.55f), radius = size.width * 0.8f),
            radius = size.width * 0.8f, center = Offset(0f, size.height * 0.55f),
        )
    }
}

@Composable
private fun Welcome(denied: Boolean, onGrant: () -> Unit, onDemo: () -> Unit, onSettings: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.size(104.dp).clip(CircleShape)
                .background(Brush.linearGradient(listOf(Color(0xFF7C5CFF), Color(0xFF2BB5F5)))),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Call, null, tint = Color.White, modifier = Modifier.size(48.dp)) }
        Spacer(Modifier.height(24.dp))
        Text("Call Analyser", color = Palette.Text, fontSize = 32.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(8.dp))
        Text(
            "Discover who you talk to, when, and for how long - beautifully visualised.",
            color = Palette.Muted, fontSize = 15.sp, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))
        GlassCard {
            Text("🔒  100% offline", color = Palette.Text, fontWeight = FontWeight.Bold)
            Text("This app has no internet permission. Your call log never leaves your phone.", color = Palette.Muted, fontSize = 13.sp)
        }
        Spacer(Modifier.height(24.dp))
        if (denied) {
            Text("Permission was denied. You can allow it in Settings, or explore with demo data.", color = Palette.Missed, fontSize = 13.sp, textAlign = TextAlign.Center)
            TextButton(onClick = onSettings) { Text("Open app settings", color = Palette.Cyan) }
        }
        Button(
            onClick = onGrant, modifier = Modifier.fillMaxWidth().height(54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Palette.Violet, contentColor = Color.White),
        ) { Text("Allow call log access", fontWeight = FontWeight.Bold) }
        TextButton(onClick = onDemo) { Text("Try with demo data", color = Palette.Cyan) }
    }
}

@Composable
private fun Dashboard(calls: List<CallEntry>, demo: Boolean, onExitDemo: () -> Unit, onRefresh: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var periodIdx by rememberSaveable { mutableIntStateOf(1) }
    val period = Period.values()[periodIdx]
    val stats = remember(calls, period) { analyse(calls, period) }
    val tabs = listOf("Overview" to Icons.Filled.Home, "Trends" to Icons.Filled.DateRange, "People" to Icons.Filled.Person)

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            NavigationBar(containerColor = Color(0xE60A0E1A)) {
                tabs.forEachIndexed { i, (label, icon) ->
                    NavigationBarItem(
                        selected = tab == i, onClick = { tab = i },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.White, selectedTextColor = Palette.Text,
                            indicatorColor = Palette.Violet.copy(alpha = 0.35f),
                            unselectedIconColor = Palette.Muted, unselectedTextColor = Palette.Muted,
                        ),
                    )
                }
            }
        },
    ) { inner ->
        Column(Modifier.padding(inner)) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Call Analyser", color = Palette.Text, fontSize = 26.sp, fontWeight = FontWeight.Black)
                    Text(
                        "${calls.size} calls in your log" + if (demo) " · demo data" else "",
                        color = Palette.Muted, fontSize = 12.sp,
                    )
                }
                if (demo) TextButton(onClick = onExitDemo) { Text("Exit demo", color = Palette.Cyan) }
                else IconButton(onClick = onRefresh) { Icon(Icons.Filled.Refresh, "Refresh", tint = Palette.Muted) }
            }
            Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Period.values().forEachIndexed { i, p -> Pill(p.label, i == periodIdx) { periodIdx = i } }
            }
            if (stats.total == 0) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No calls in this period", color = Palette.Muted)
                }
            } else {
                Crossfade(targetState = tab) { t ->
                    when (t) {
                        0 -> OverviewScreen(stats, period, Modifier.fillMaxSize())
                        1 -> TrendsScreen(stats, Modifier.fillMaxSize())
                        else -> PeopleScreen(stats, Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}
