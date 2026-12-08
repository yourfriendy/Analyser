package com.yourfriendy.analyser.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Email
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.yourfriendy.analyser.analytics.Period
import com.yourfriendy.analyser.analytics.Stats
import com.yourfriendy.analyser.analytics.analyse
import com.yourfriendy.analyser.chat.SharedChat
import com.yourfriendy.analyser.data.CallEntry
import com.yourfriendy.analyser.data.CallLogRepository
import com.yourfriendy.analyser.data.DemoData
import com.yourfriendy.analyser.update.UpdateState
import com.yourfriendy.analyser.update.Updater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun granted(c: Context) =
    ContextCompat.checkSelfPermission(c, Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED

private enum class Phase { WELCOME, LOADING, DASHBOARD, CHAT }

private class LastCalls { var value: List<CallEntry> = emptyList() }

@Composable
fun AppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var hasPerm by remember { mutableStateOf(granted(context)) }
    var denied by remember { mutableStateOf(false) }
    var demo by rememberSaveable { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var calls by remember { mutableStateOf<List<CallEntry>?>(null) }
    val chat = remember { ChatController() }
    var chatOnly by rememberSaveable { mutableStateOf(false) }
    var upd by remember { mutableStateOf<UpdateState>(UpdateState.Idle) }
    val (curCode, curName) = remember { Updater.installedVersion(context) }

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
            demo -> withContext(Dispatchers.Default) { DemoData.generate() }
            hasPerm -> withContext(Dispatchers.IO) {
                try { CallLogRepository.load(context) } catch (e: Exception) { emptyList() }
            }
            else -> null
        }
    }

    fun check(manual: Boolean) {
        scope.launch {
            if (manual) upd = UpdateState.Checking
            upd = try {
                val info = Updater.check()
                when {
                    info != null && info.versionCode > curCode -> UpdateState.Available(info)
                    manual -> UpdateState.UpToDate
                    else -> UpdateState.Idle
                }
            } catch (e: Exception) {
                if (manual) UpdateState.Failed("Couldn't reach GitHub. Check your connection.") else UpdateState.Idle
            }
            if (upd is UpdateState.UpToDate) { delay(2500); upd = UpdateState.Idle }
        }
    }
    fun download(info: com.yourfriendy.analyser.update.UpdateInfo) {
        scope.launch {
            upd = UpdateState.Downloading(info, 0f)
            upd = try {
                val f = Updater.download(context, info) { p -> upd = UpdateState.Downloading(info, p) }
                UpdateState.Ready(info, f)
            } catch (e: Exception) {
                UpdateState.Failed("Download failed. Try again.")
            }
        }
    }
    LaunchedEffect(Unit) { check(false) }
    LaunchedEffect(SharedChat.uri) {
        val u = SharedChat.uri
        if (u != null) {
            SharedChat.uri = null
            chatOnly = true
            chat.importUri(context, u)
        }
    }
    BackHandler(enabled = chatOnly) { chatOnly = false }

    val actions = UpdateActions(
        onDownload = { (upd as? UpdateState.Available)?.let { download(it.info) } },
        onInstall = { (upd as? UpdateState.Ready)?.let { Updater.install(context, it.file) } },
        onDismiss = { upd = UpdateState.Idle },
        onRetry = { check(true) },
    )

    val last = remember { LastCalls() }
    calls?.let { last.value = it }
    val phase = when {
        chatOnly -> Phase.CHAT
        !hasPerm && !demo -> Phase.WELCOME
        calls == null -> Phase.LOADING
        else -> Phase.DASHBOARD
    }

    Box(Modifier.fillMaxSize().background(Palette.Bg)) {
        Backdrop()
        AnimatedContent(
            targetState = phase,
            transitionSpec = {
                (fadeIn(tween(450)) + scaleIn(tween(450, easing = FastOutSlowInEasing), initialScale = 0.94f)) togetherWith
                    fadeOut(tween(250))
            },
            label = "phase",
        ) { ph ->
            when (ph) {
                Phase.WELCOME -> Welcome(
                    denied = denied,
                    onGrant = { launcher.launch(Manifest.permission.READ_CALL_LOG) },
                    onDemo = { demo = true },
                    onChat = { chatOnly = true },
                    onSettings = {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))
                        )
                    },
                )
                Phase.CHAT -> ChatStandalone(chat, onBack = { chatOnly = false })
                Phase.LOADING -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Palette.Violet)
                }
                Phase.DASHBOARD -> Dashboard(
                    calls = last.value, chat = chat, demo = demo, versionName = curName, upd = upd, actions = actions,
                    onExitDemo = { demo = false; calls = null },
                    onRefresh = { reload++ },
                    onCheckUpdate = { check(true) },
                )
            }
        }
    }
}

@Composable
private fun Backdrop() {
    val t = rememberInfiniteTransition(label = "bg")
    val drift by t.animateFloat(
        0f, 1f, infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Reverse), label = "drift",
    )
    Canvas(Modifier.fillMaxSize()) {
        val d = drift
        val c1 = Offset(size.width * (0.95f - 0.25f * d), size.height * (0.0f + 0.08f * d))
        val c2 = Offset(size.width * (0.0f + 0.2f * d), size.height * (0.6f - 0.1f * d))
        drawCircle(
            Brush.radialGradient(listOf(Color(0x557C5CFF), Color.Transparent), center = c1, radius = size.width * 0.9f),
            radius = size.width * 0.9f, center = c1,
        )
        drawCircle(
            Brush.radialGradient(listOf(Color(0x3322D3EE), Color.Transparent), center = c2, radius = size.width * 0.8f),
            radius = size.width * 0.8f, center = c2,
        )
    }
}

@Composable
private fun Welcome(denied: Boolean, onGrant: () -> Unit, onDemo: () -> Unit, onChat: () -> Unit, onSettings: () -> Unit) {
    val pop = remember { Animatable(0f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) }
    val pulse = rememberInfiniteTransition(label = "pulse")
    val ring by pulse.animateFloat(
        0f, 1f, infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Restart), label = "ring",
    )
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val r = ring
                drawCircle(Color(0xFF7C5CFF).copy(alpha = (1f - r) * 0.45f), radius = size.minDimension / 2f * (0.7f + 0.3f * r))
            }
            Box(
                Modifier.size(104.dp)
                    .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFF7C5CFF), Color(0xFF2BB5F5)))),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Call, null, tint = Color.White, modifier = Modifier.size(48.dp)) }
        }
        Spacer(Modifier.height(20.dp))
        Text("Call Analyser", Modifier.staggerIn(1), color = Palette.Text, fontSize = 32.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(8.dp))
        Text(
            "Discover who you talk to, when, and for how long - beautifully visualised.",
            Modifier.staggerIn(2), color = Palette.Muted, fontSize = 15.sp, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))
        GlassCard(Modifier.staggerIn(3)) {
            Text("🔒  Your calls stay on your phone", color = Palette.Text, fontWeight = FontWeight.Bold)
            Text(
                "Analysis happens entirely on-device. The internet is used only to check GitHub for app updates.",
                color = Palette.Muted, fontSize = 13.sp,
            )
        }
        Spacer(Modifier.height(24.dp))
        if (denied) {
            Text("Permission was denied. You can allow it in Settings, or explore with demo data.", color = Palette.Missed, fontSize = 13.sp, textAlign = TextAlign.Center)
            TextButton(onClick = onSettings) { Text("Open app settings", color = Palette.Cyan) }
        }
        Button(
            onClick = onGrant, modifier = Modifier.staggerIn(4).fillMaxWidth().height(54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Palette.Violet, contentColor = Color.White),
        ) { Text("Allow call log access", fontWeight = FontWeight.Bold) }
        TextButton(onClick = onDemo, modifier = Modifier.staggerIn(5)) { Text("Try with demo data", color = Palette.Cyan) }
        TextButton(onClick = onChat, modifier = Modifier.staggerIn(6)) { Text("💬  Analyse a WhatsApp chat or group", color = Palette.Cyan) }
    }
}

@Composable
private fun Dashboard(
    calls: List<CallEntry>,
    chat: ChatController,
    demo: Boolean,
    versionName: String,
    upd: UpdateState,
    actions: UpdateActions,
    onExitDemo: () -> Unit,
    onRefresh: () -> Unit,
    onCheckUpdate: () -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var periodIdx by rememberSaveable { mutableIntStateOf(1) }
    val period = Period.values()[periodIdx]
    // Heavy stats work runs off the main thread; the previous result stays visible meanwhile.
    var stats by remember { mutableStateOf<Stats?>(null) }
    LaunchedEffect(calls, period) {
        stats = withContext(Dispatchers.Default) { analyse(calls, period) }
    }
    val tabs = listOf("Overview" to Icons.Filled.Home, "Trends" to Icons.Filled.DateRange, "People" to Icons.Filled.Person, "Chats" to Icons.Filled.Email)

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
            UpdateBanner(upd, actions)
            if (tab != 3) Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Period.values().forEachIndexed { i, p -> Pill(p.label, i == periodIdx) { periodIdx = i } }
            }
            val s = stats
            if (tab != 3 && s == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Palette.Violet)
                }
            } else if (tab != 3 && s != null && s.total == 0) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No calls in this period", color = Palette.Muted)
                }
            } else {
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        val dir = if (targetState > initialState) 1 else -1
                        (slideInHorizontally(tween(380, easing = FastOutSlowInEasing)) { w -> w / 5 * dir } + fadeIn(tween(380))) togetherWith
                            (slideOutHorizontally(tween(260)) { w -> -w / 6 * dir } + fadeOut(tween(200)))
                    },
                    label = "tab",
                ) { t ->
                    when (t) {
                        0 -> if (s != null) OverviewScreen(s, period, Modifier.fillMaxSize()) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                Text("v$versionName", color = Palette.Muted, fontSize = 12.sp)
                                TextButton(onClick = onCheckUpdate) { Text("Check for updates", color = Palette.Cyan, fontSize = 12.sp) }
                            }
                        }
                        1 -> if (s != null) TrendsScreen(s, Modifier.fillMaxSize())
                        3 -> ChatTab(chat, Modifier.fillMaxSize())
                        else -> if (s != null) PeopleScreen(s, Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}
