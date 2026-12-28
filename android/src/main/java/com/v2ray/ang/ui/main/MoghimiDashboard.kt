package com.v2ray.ang.ui.main

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.MoghimiLicenseManager
import com.v2ray.ang.MoghimiLicenseUiState
import com.v2ray.ang.R
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

private object MoghimiVisual {
    val void = Color(0xFF090C08)
    val ground = Color(0xFF10140D)
    val panel = Color(0xFF171D12)
    val raised = Color(0xFF20281A)
    val deep = Color(0xFF0C110A)
    val line = Color(0xFF5A6D47)
    val lineSoft = Color(0xFF283222)
    val primary = Color(0xFFC8FF38)
    val primaryBright = Color(0xFFD8FF72)
    val mint = Color(0xFF7DE4C2)
    val amber = Color(0xFFFFB85B)
    val red = Color(0xFFFF7569)
    val text = Color(0xFFF2F4EB)
    val muted = Color(0xFFADB69C)
    val faint = Color(0xFF76816B)
}

@Composable
fun MoghimiRootScreen(
    mainViewModel: MainViewModel,
    onCloudSyncClick: () -> Unit,
    onSmartConnectClick: ((Boolean) -> Unit) -> Unit,
    onAction: (MainAction) -> Unit,
    onNavigate: (MainDestination) -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var smartConnectMode by rememberSaveable { mutableIntStateOf(1) }
    var smartSearching by remember { mutableStateOf(false) }
    var pendingConnectRequest by rememberSaveable { mutableIntStateOf(0) }
    var startupChecksComplete by remember { mutableIntStateOf(0) }
    var showStartupOverlay by remember { mutableStateOf(true) }
    val context = LocalContext.current
    val license by MoghimiLicenseManager.state.collectAsStateWithLifecycle()
    val mainUi by mainViewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = selectedTab == 1) { selectedTab = 0 }

    LaunchedEffect(Unit) {
        coroutineScope {
            val releaseCheck = async(kotlinx.coroutines.Dispatchers.IO) {
                runCatching { MoghimiLicenseManager.checkForUpdate(context) }
            }
            val statusCheck = async(kotlinx.coroutines.Dispatchers.IO) {
                runCatching { MoghimiLicenseManager.refreshStatus(context) }
            }
            kotlinx.coroutines.delay(560L)
            showStartupOverlay = false
            releaseCheck.await()
            statusCheck.await()
            startupChecksComplete = 1
        }
    }

    LaunchedEffect(startupChecksComplete, license.isRegistered) {
        if (startupChecksComplete == 1 && !license.isRegistered) selectedTab = 2
    }

    LaunchedEffect(
        startupChecksComplete,
        pendingConnectRequest,
        smartConnectMode,
        license.isRegistered,
        license.accessAllowed
    ) {
        if (startupChecksComplete == 1 && pendingConnectRequest == 1) {
            pendingConnectRequest = 0
            when {
                mainViewModel.uiState.value.isRunning ->
                    onAction(MainAction.ToggleService)
                smartConnectMode == 1 ->
                    onSmartConnectClick { searching -> smartSearching = searching }
                license.isRegistered && license.accessAllowed ->
                    onAction(MainAction.ToggleService)
                else -> selectedTab = 2
            }
        }
    }

    LaunchedEffect(
        license.isRegistered,
        license.accessAllowed,
        license.networkAvailable,
        license.error
    ) {
        if (license.isRegistered && license.networkAvailable &&
            (license.error == null || (!license.accessAllowed && license.isServerVerified))) {
            onCloudSyncClick()
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(60_000L)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching { MoghimiLicenseManager.refreshStatus(context) }
            }
        }
    }

    androidx.compose.runtime.CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MoghimiVisual.void)
        ) {
            MoghimiAmbientGrid()
            Column(Modifier.fillMaxSize()) {
                MoghimiCommandHeader(
                    isRunning = mainUi.isRunning,
                    selectedTab = selectedTab,
                    isSyncing = license.isLoading,
                    onSync = onCloudSyncClick,
                    onSelect = { selectedTab = it }
                )

                if (license.isLoading || startupChecksComplete == 0) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(2.dp),
                        color = MoghimiVisual.primary,
                        trackColor = MoghimiVisual.lineSoft
                    )
                }

                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        (slideInHorizontally(
                            animationSpec = tween(240, easing = FastOutSlowInEasing)
                        ) { it / 10 } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(
                                animationSpec = tween(170, easing = FastOutSlowInEasing)
                            ) { -it / 18 } + fadeOut(tween(130)))
                    },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    label = "signal-atlas-pages"
                ) { page ->
                    when (page) {
                        0 -> MoghimiConnectionPage(
                            mainViewModel = mainViewModel,
                            smartConnectEnabled = smartConnectMode == 1,
                            smartSearching = smartSearching,
                            onSmartConnectChange = { smartConnectMode = if (it) 1 else 0 },
                            onConnectClick = {
                                if (startupChecksComplete == 0) {
                                    pendingConnectRequest = 1
                                } else if (mainViewModel.uiState.value.isRunning) {
                                    onAction(MainAction.ToggleService)
                                } else if (smartConnectMode == 1) {
                                    onSmartConnectClick { searching -> smartSearching = searching }
                                } else if (license.isRegistered && license.accessAllowed) {
                                    onAction(MainAction.ToggleService)
                                } else {
                                    selectedTab = 2
                                }
                            },
                            onConfigsClick = { selectedTab = 1 },
                            onCloudSyncClick = onCloudSyncClick,
                            onAccountClick = { selectedTab = 2 }
                        )
                        1 -> {
                            if (license.isRegistered && license.accessAllowed) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MoghimiVisual.void)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                "PATH INVENTORY  /  02",
                                                color = MoghimiVisual.primary,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = 1.6.sp
                                            )
                                            Text(
                                                "آرشیو مسیرها",
                                                color = MoghimiVisual.text,
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                        SignalTextAction(
                                            label = "بازگشت",
                                            onClick = { selectedTab = 0 }
                                        )
                                    }
                                    MainScreen(
                                        mainViewModel = mainViewModel,
                                        onCloudSyncClick = onCloudSyncClick,
                                        onAction = onAction,
                                        onNavigate = onNavigate,
                                        showConnectionBar = false
                                    )
                                }
                            } else {
                                MoghimiLockedConfigsPage(onProfileClick = { selectedTab = 2 })
                            }
                        }
                        2 -> MoghimiProfilePage()
                        else -> MoghimiSettingsPage(onNavigate = onNavigate)
                    }
                }
            }

            MoghimiForcedUpdateDialog()

            if (showStartupOverlay) {
                MoghimiBootOverlay()
            }
        }
    }
}

@Composable
private fun MoghimiAmbientGrid() {
    Canvas(Modifier.fillMaxSize()) {
        val step = 34.dp.toPx()
        var x = 0f
        while (x <= size.width) {
            drawLine(
                color = MoghimiVisual.line.copy(alpha = 0.10f),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 0.6.dp.toPx()
            )
            x += step
        }
        var y = 0f
        while (y <= size.height) {
            drawLine(
                color = MoghimiVisual.line.copy(alpha = 0.08f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 0.6.dp.toPx()
            )
            y += step
        }
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(MoghimiVisual.primary.copy(alpha = 0.055f), Color.Transparent),
                center = Offset(size.width * 0.88f, size.height * 0.03f),
                radius = size.width * 0.78f
            )
        )
    }
}

@Composable
private fun MoghimiCommandHeader(
    isRunning: Boolean,
    selectedTab: Int,
    isSyncing: Boolean,
    onSync: () -> Unit,
    onSelect: (Int) -> Unit
) {
    val statusColor = if (isRunning) MoghimiVisual.mint else MoghimiVisual.amber
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MoghimiVisual.void.copy(alpha = 0.97f))
            .padding(start = 18.dp, end = 18.dp, top = 13.dp, bottom = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MoghimiVisual.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "M/",
                    color = MoghimiVisual.void,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black
                )
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "MOGHIMI  /  SIGNAL ATLAS",
                    color = MoghimiVisual.text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.25.sp
                )
                Text(
                    "PERSONAL NETWORK CONTROL",
                    color = MoghimiVisual.faint,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp
                )
            }
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .clickable(role = Role.Button, onClick = onSync),
                shape = RoundedCornerShape(3.dp),
                color = MoghimiVisual.panel,
                border = androidx.compose.foundation.BorderStroke(1.dp, MoghimiVisual.line)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    if (isSyncing) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(MoghimiVisual.amber))
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_cloud_download_24dp),
                            contentDescription = "همگام‌سازی",
                            tint = MoghimiVisual.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        "SYNC",
                        color = MoghimiVisual.text,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        Spacer(Modifier.height(13.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            MoghimiCommandTab(
                modifier = Modifier.weight(1f),
                number = "01",
                title = "پیوند",
                code = "LINK",
                selected = selectedTab == 0 || selectedTab == 1,
                onClick = { onSelect(0) }
            )
            MoghimiCommandTab(
                modifier = Modifier.weight(1f),
                number = "02",
                title = "هویت",
                code = "IDENTITY",
                selected = selectedTab == 2,
                onClick = { onSelect(2) }
            )
            MoghimiCommandTab(
                modifier = Modifier.weight(1f),
                number = "03",
                title = "سیستم",
                code = "SYSTEM",
                selected = selectedTab == 3,
                onClick = { onSelect(3) }
            )
        }

        Spacer(Modifier.height(1.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(5.dp).clip(CircleShape).background(statusColor))
            Spacer(Modifier.width(6.dp))
            Text(
                if (isRunning) "RELAY ACTIVE" else "RELAY STANDBY",
                color = statusColor,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.3.sp
            )
            Spacer(Modifier.weight(1f))
            Text(
                "SECURE TRANSPORT  /  ARM64",
                color = MoghimiVisual.faint,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
        }
    }
}

@Composable
private fun MoghimiCommandTab(
    modifier: Modifier,
    number: String,
    title: String,
    code: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val accentWidth by animateFloatAsState(
        if (selected) 1f else 0f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "nav-accent-" + number
    )
    Column(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(if (selected) MoghimiVisual.raised else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                number,
                color = if (selected) MoghimiVisual.primary else MoghimiVisual.faint,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(Modifier.width(7.dp))
            Text(
                title,
                color = if (selected) MoghimiVisual.text else MoghimiVisual.muted,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Black else FontWeight.Medium
            )
            Spacer(Modifier.weight(1f))
            Text(
                code,
                color = if (selected) MoghimiVisual.primary else MoghimiVisual.faint,
                fontSize = 8.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.7.sp,
                maxLines = 1
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(MoghimiVisual.lineSoft)
        ) {
            Box(
                Modifier
                    .fillMaxWidth(accentWidth)
                    .height(2.dp)
                    .background(MoghimiVisual.primary)
            )
        }
    }
}

@Composable
private fun SignalTextAction(label: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .size(width = 84.dp, height = 48.dp)
            .clickable(role = Role.Button, onClick = onClick),
        color = MoghimiVisual.panel,
        shape = RoundedCornerShape(3.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MoghimiVisual.line)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, color = MoghimiVisual.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun MoghimiBootOverlay() {
    val transition = rememberInfiniteTransition(label = "phosphor-boot")
    val sweep by transition.animateFloat(
        initialValue = -0.15f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing)
        ),
        label = "boot-sweep"
    )
    Box(
        Modifier.fillMaxSize().background(MoghimiVisual.void),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val y = size.height * sweep
            drawLine(
                color = MoghimiVisual.primary.copy(alpha = 0.22f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.2.dp.toPx()
            )
            drawRect(
                brush = Brush.radialGradient(
                    listOf(MoghimiVisual.primary.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.42f),
                    radius = size.width * 0.56f
                )
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(78.dp)
                    .border(1.dp, MoghimiVisual.primary, RoundedCornerShape(4.dp))
                    .background(MoghimiVisual.panel),
                contentAlignment = Alignment.Center
            ) {
                Text("M/", color = MoghimiVisual.primary, fontSize = 31.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.height(20.dp))
            Text(
                "SIGNAL ATLAS",
                color = MoghimiVisual.text,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.4.sp
            )
            Spacer(Modifier.height(7.dp))
            Text(
                "INITIALIZING SECURE TRANSPORT",
                color = MoghimiVisual.primary,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.25.sp
            )
            Spacer(Modifier.height(20.dp))
            LinearProgressIndicator(
                modifier = Modifier.width(150.dp).height(2.dp),
                color = MoghimiVisual.primary,
                trackColor = MoghimiVisual.line
            )
        }
    }
}

@Composable
private fun MoghimiConnectionPage(
    mainViewModel: MainViewModel,
    smartConnectEnabled: Boolean,
    smartSearching: Boolean,
    onSmartConnectChange: (Boolean) -> Unit,
    onConnectClick: () -> Unit,
    onConfigsClick: () -> Unit,
    onCloudSyncClick: () -> Unit,
    onAccountClick: () -> Unit
) {
    val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val license by MoghimiLicenseManager.state.collectAsStateWithLifecycle()
    val selectedGroupFlow = remember(mainViewModel, uiState.selectedGroupId) {
        mainViewModel.serverGroupState(uiState.selectedGroupId)
    }
    val selectedGroup by selectedGroupFlow.collectAsStateWithLifecycle()
    val allServerGroupFlow = remember(mainViewModel) { mainViewModel.serverGroupState("") }
    val allServerGroup by allServerGroupFlow.collectAsStateWithLifecycle()
    val selectedServer = selectedGroup.rows.firstOrNull { it.guid == uiState.selectedGuid }
        ?: allServerGroup.rows.firstOrNull { it.guid == uiState.selectedGuid }
    val running = uiState.isRunning
    var serviceStarting by remember { mutableStateOf(false) }
    val connecting = smartSearching || serviceStarting

    LaunchedEffect(running) {
        if (running) serviceStarting = false
    }
    LaunchedEffect(serviceStarting) {
        if (serviceStarting) {
            kotlinx.coroutines.delay(30_000L)
            serviceStarting = false
        }
    }

    val accent = when {
        running -> MoghimiVisual.mint
        connecting -> MoghimiVisual.amber
        else -> MoghimiVisual.primary
    }
    val measuredPingMillis = (uiState.status as? MainStatus.ConnectionTest)?.result?.delayMillis
    val pingStatusText = when {
        !running || selectedServer == null -> "—"
        uiState.isTesting -> "در حال سنجش"
        measuredPingMillis == null -> "برای سنجش لمس کن"
        measuredPingMillis >= 0L -> measuredPingMillis.toString() + " ms"
        else -> "ناموفق"
    }

    LaunchedEffect(running, uiState.selectedGuid, selectedServer?.guid) {
        val targetGuid = selectedServer?.guid ?: return@LaunchedEffect
        if (!running) return@LaunchedEffect
        kotlinx.coroutines.delay(1_200L)
        val current = mainViewModel.uiState.value
        if (current.isRunning && current.selectedGuid == targetGuid && !current.isTesting) {
            mainViewModel.testCurrentServerRealPing()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 17.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "TRANSPORT / CONTROL  01",
                    color = MoghimiVisual.primary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.4.sp
                )
                Text(
                    "مسیر ارتباط",
                    color = MoghimiVisual.text,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    "مسیریابی زنده، بدون پیچیدگی",
                    color = MoghimiVisual.muted,
                    fontSize = 12.sp
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("NETWORK STATE", color = MoghimiVisual.faint, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                Text(
                    when {
                        running -> "ESTABLISHED"
                        connecting -> "NEGOTIATING"
                        else -> "STANDBY"
                    },
                    color = accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp
                )
            }
        }

        MoghimiRouteModeSelector(
            smartSelected = smartConnectEnabled,
            onSmartClick = { onSmartConnectChange(true) },
            onManualClick = {
                onSmartConnectChange(false)
                onConfigsClick()
            }
        )

        MoghimiSignalTopology(
            connected = running,
            connecting = connecting,
            serverCount = selectedGroup.rows.size
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .clickable(
                    enabled = !connecting,
                    role = Role.Button,
                    onClick = {
                        if (!running && !smartConnectEnabled && selectedServer == null) {
                            onConfigsClick()
                        } else {
                            if (!running && !smartConnectEnabled) serviceStarting = true
                            onConnectClick()
                        }
                    }
                )
                .semantics {
                    contentDescription = if (running) "قطع اتصال" else "برقراری ارتباط"
                    role = Role.Button
                },
            shape = RoundedCornerShape(4.dp),
            color = if (running) Color(0xFF45201D) else MoghimiVisual.primary,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (running) MoghimiVisual.red.copy(alpha = 0.65f) else MoghimiVisual.primaryBright
            )
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 17.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (running) "02" else "01",
                    color = if (running) MoghimiVisual.red else MoghimiVisual.void,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        when {
                            connecting -> "در حال مذاکره با مسیر…"
                            running -> "توقف ارتباط امن"
                            else -> "برقراری ارتباط امن"
                        },
                        color = if (running) MoghimiVisual.text else MoghimiVisual.void,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        when {
                            connecting -> "ROUTE NEGOTIATION IN PROGRESS"
                            running -> "DISCONNECT CURRENT SESSION"
                            else -> if (smartConnectEnabled) "AUTO SELECT • LOWEST REAL LATENCY"
                            else "USE SELECTED MANUAL ROUTE"
                        },
                        color = if (running) MoghimiVisual.red else Color(0xFF37451D),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )
                }
                Text(
                    if (running) "■" else "↗",
                    color = if (running) MoghimiVisual.red else MoghimiVisual.void,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MoghimiVisual.panel, RoundedCornerShape(4.dp))
                .border(1.dp, MoghimiVisual.line, RoundedCornerShape(4.dp))
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "ACTIVE ROUTE / PATH DATA",
                        color = MoghimiVisual.primary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.3.sp
                    )
                    Text(
                        "مسیر انتخاب‌شده",
                        color = MoghimiVisual.muted,
                        fontSize = 11.sp
                    )
                }
                Text(
                    if (smartConnectEnabled) "AUTO" else "MANUAL",
                    color = MoghimiVisual.primary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black
                )
            }
            Spacer(Modifier.height(9.dp))
            Text(
                selectedServer?.remarks
                    ?: if (smartConnectEnabled) "بهترین مسیر پس از سنجش انتخاب می‌شود"
                    else "یک مسیر از آرشیو انتخاب کن",
                color = MoghimiVisual.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                selectedServer?.typeDescription ?: "PROTOCOL / PENDING",
                color = MoghimiVisual.muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(13.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MoghimiVisual.deep, RoundedCornerShape(3.dp))
                    .padding(horizontal = 11.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MoghimiTelemetryCell(
                    modifier = Modifier.weight(1f),
                    label = "REAL PING",
                    value = pingStatusText,
                    valueColor = when {
                        measuredPingMillis != null && measuredPingMillis >= 0L -> MoghimiVisual.mint
                        uiState.isTesting -> MoghimiVisual.amber
                        else -> MoghimiVisual.muted
                    },
                    onClick = {
                        if (running && !uiState.isTesting) mainViewModel.testCurrentServerRealPing()
                    }
                )
                MoghimiTelemetryCell(
                    modifier = Modifier.weight(1f),
                    label = "ROUTE TYPE",
                    value = selectedServer?.typeDescription?.take(13) ?: "AUTO",
                    valueColor = MoghimiVisual.primary,
                    onClick = null
                )
                MoghimiTelemetryCell(
                    modifier = Modifier.weight(1f),
                    label = "NODES",
                    value = selectedGroup.rows.size.toString(),
                    valueColor = MoghimiVisual.text,
                    onClick = null
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SignalOutlineAction(
                    modifier = Modifier.weight(1f),
                    label = "انتخاب مسیر",
                    code = "PATHS",
                    onClick = {
                        onSmartConnectChange(false)
                        onConfigsClick()
                    }
                )
                SignalOutlineAction(
                    modifier = Modifier.weight(1f),
                    label = "همگام‌سازی",
                    code = "SYNC",
                    onClick = onCloudSyncClick
                )
            }
        }

        MoghimiQuotaDock(license = license, onAccountClick = onAccountClick)

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f).height(1.dp).background(MoghimiVisual.line))
            Text(
                "MOGHIMI NETWORK  /  END OF CONTROL SURFACE",
                modifier = Modifier.padding(horizontal = 8.dp),
                color = MoghimiVisual.faint,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp
            )
            Box(Modifier.weight(1f).height(1.dp).background(MoghimiVisual.line))
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun MoghimiRouteModeSelector(
    smartSelected: Boolean,
    onSmartClick: () -> Unit,
    onManualClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MoghimiVisual.deep, RoundedCornerShape(4.dp))
            .border(1.dp, MoghimiVisual.line, RoundedCornerShape(4.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        MoghimiRouteModeSegment(
            modifier = Modifier.weight(1f),
            selected = smartSelected,
            index = "A",
            title = "هوشمند",
            subtitle = "انتخاب خودکار مسیر",
            onClick = onSmartClick
        )
        MoghimiRouteModeSegment(
            modifier = Modifier.weight(1f),
            selected = !smartSelected,
            index = "M",
            title = "دستی",
            subtitle = "انتخاب از آرشیو",
            onClick = onManualClick
        )
    }
}

@Composable
private fun MoghimiRouteModeSegment(
    modifier: Modifier,
    selected: Boolean,
    index: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val indicator by animateFloatAsState(
        if (selected) 1f else 0f,
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "route-mode-" + index
    )
    Column(
        modifier = modifier
            .height(62.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(if (selected) MoghimiVisual.raised else Color.Transparent)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                index,
                color = MoghimiVisual.primary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(Modifier.width(8.dp))
            Text(
                title,
                color = if (selected) MoghimiVisual.text else MoghimiVisual.muted,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Text(subtitle, color = MoghimiVisual.faint, fontSize = 10.sp)
        Box(Modifier.fillMaxWidth().height(2.dp).background(MoghimiVisual.lineSoft)) {
            Box(
                Modifier.fillMaxWidth(indicator).height(2.dp).background(MoghimiVisual.primary)
            )
        }
    }
}

@Composable
private fun MoghimiSignalTopology(
    connected: Boolean,
    connecting: Boolean,
    serverCount: Int
) {
    val active = connected || connecting
    val accent = when {
        connected -> MoghimiVisual.mint
        connecting -> MoghimiVisual.amber
        else -> MoghimiVisual.primary
    }
    if (active) {
        val transition = rememberInfiniteTransition(label = "signal-flow")
        val packet by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (connecting) 900 else 2700,
                    easing = LinearEasing
                )
            ),
            label = "signal-packet-position"
        )
        MoghimiTopologyCanvas(accent, packet, connected, connecting, serverCount)
    } else {
        MoghimiTopologyCanvas(accent, null, connected, connecting, serverCount)
    }
}

@Composable
private fun MoghimiTopologyCanvas(
    accent: Color,
    packetProgress: Float?,
    connected: Boolean,
    connecting: Boolean,
    serverCount: Int
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(224.dp)
            .background(MoghimiVisual.ground, RoundedCornerShape(4.dp))
            .border(1.dp, MoghimiVisual.line, RoundedCornerShape(4.dp))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val p0 = Offset(w * 0.13f, h * 0.59f)
            val p1 = Offset(w * 0.34f, h * 0.18f)
            val p2 = Offset(w * 0.64f, h * 0.98f)
            val p3 = Offset(w * 0.87f, h * 0.59f)
            val route = Path().apply {
                moveTo(p0.x, p0.y)
                cubicTo(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y)
            }
            val alternate = Path().apply {
                moveTo(w * 0.13f, h * 0.59f)
                cubicTo(w * 0.35f, h * 0.80f, w * 0.66f, h * 0.10f, w * 0.87f, h * 0.59f)
            }
            val upper = Path().apply {
                moveTo(w * 0.13f, h * 0.59f)
                cubicTo(w * 0.32f, h * 0.38f, w * 0.68f, h * 0.37f, w * 0.87f, h * 0.59f)
            }
            val grid = 26.dp.toPx()
            var gx = 0f
            while (gx < w) {
                drawLine(MoghimiVisual.line.copy(alpha = 0.22f), Offset(gx, 0f), Offset(gx, h), 0.6.dp.toPx())
                gx += grid
            }
            var gy = 0f
            while (gy < h) {
                drawLine(MoghimiVisual.line.copy(alpha = 0.18f), Offset(0f, gy), Offset(w, gy), 0.6.dp.toPx())
                gy += grid
            }
            drawPath(alternate, MoghimiVisual.muted.copy(alpha = 0.16f), style = Stroke(1.dp.toPx()))
            drawPath(upper, MoghimiVisual.muted.copy(alpha = 0.18f), style = Stroke(1.dp.toPx()))
            drawPath(route, MoghimiVisual.line, style = Stroke(4.dp.toPx()))
            drawPath(route, accent.copy(alpha = if (packetProgress != null) 0.86f else 0.33f), style = Stroke(1.7.dp.toPx()))

            val node = 15.dp.toPx()
            drawRect(
                color = accent.copy(alpha = 0.9f),
                topLeft = Offset(p0.x - node / 2f, p0.y - node / 2f),
                size = Size(node, node),
                style = Stroke(1.6.dp.toPx())
            )
            drawCircle(
                color = accent.copy(alpha = 0.9f),
                radius = 8.dp.toPx(),
                center = Offset(w * 0.5f, h * 0.43f),
                style = Stroke(1.7.dp.toPx())
            )
            drawCircle(color = accent, radius = 3.dp.toPx(), center = Offset(w * 0.5f, h * 0.43f))
            drawRect(
                color = accent.copy(alpha = 0.9f),
                topLeft = Offset(p3.x - node / 2f, p3.y - node / 2f),
                size = Size(node, node),
                style = Stroke(1.6.dp.toPx())
            )
            packetProgress?.let { t ->
                val u = 1f - t
                val point = Offset(
                    u * u * u * p0.x + 3f * u * u * t * p1.x + 3f * u * t * t * p2.x + t * t * t * p3.x,
                    u * u * u * p0.y + 3f * u * u * t * p1.y + 3f * u * t * t * p2.y + t * t * t * p3.y
                )
                drawCircle(accent.copy(alpha = 0.18f), radius = 13.dp.toPx(), center = point)
                drawCircle(Color.White, radius = 3.dp.toPx(), center = point)
            }
            for (i in 0..8) {
                val x = w * (0.12f + i * 0.095f)
                drawLine(
                    color = MoghimiVisual.muted.copy(alpha = 0.34f),
                    start = Offset(x, h * 0.87f),
                    end = Offset(x, h * if (i % 2 == 0) 0.93f else 0.90f),
                    strokeWidth = 0.8.dp.toPx()
                )
            }
            drawLine(accent.copy(alpha = 0.45f), Offset(w * 0.08f, h * 0.20f), Offset(w * 0.16f, h * 0.20f), 1.dp.toPx())
            drawLine(accent.copy(alpha = 0.45f), Offset(w * 0.08f, h * 0.20f), Offset(w * 0.08f, h * 0.28f), 1.dp.toPx())
            drawLine(accent.copy(alpha = 0.45f), Offset(w * 0.92f, h * 0.20f), Offset(w * 0.84f, h * 0.20f), 1.dp.toPx())
            drawLine(accent.copy(alpha = 0.45f), Offset(w * 0.92f, h * 0.20f), Offset(w * 0.92f, h * 0.28f), 1.dp.toPx())
        }

        Column(Modifier.align(Alignment.TopStart).padding(12.dp)) {
            Text(
                "LIVE ROUTE TOPOLOGY",
                color = MoghimiVisual.primary,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp
            )
            Text(
                when {
                    connected -> "PATH STABLE"
                    connecting -> "SCANNING ROUTES"
                    else -> "AWAITING INITIALIZATION"
                },
                color = MoghimiVisual.muted,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SignalNodeLabel("DEVICE", "LOCAL")
            SignalNodeLabel("RELAY", if (connected) "ACTIVE" else "GATE")
            SignalNodeLabel("EXIT", if (serverCount > 0) serverCount.toString() + " PATHS" else "AUTO")
        }
    }
}

@Composable
private fun SignalNodeLabel(title: String, detail: String) {
    Column {
        Text(title, color = MoghimiVisual.faint, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        Text(detail, color = MoghimiVisual.text, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun MoghimiTelemetryCell(
    modifier: Modifier,
    label: String,
    value: String,
    valueColor: Color,
    onClick: (() -> Unit)?
) {
    Column(
        modifier = modifier
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(vertical = 2.dp)
    ) {
        Text(label, color = MoghimiVisual.faint, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
        Text(
            value,
            color = valueColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SignalOutlineAction(
    modifier: Modifier,
    label: String,
    code: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.height(48.dp).clickable(role = Role.Button, onClick = onClick),
        color = MoghimiVisual.raised,
        shape = RoundedCornerShape(3.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MoghimiVisual.line)
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = MoghimiVisual.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(code, color = MoghimiVisual.primary, fontSize = 9.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun MoghimiQuotaDock(
    license: MoghimiLicenseUiState,
    onAccountClick: () -> Unit
) {
    val freeLimit = license.freeLimitBytes.coerceAtLeast(1L)
    val totalGranted = (license.freeLimitBytes + license.paidGrantedBytes).coerceAtLeast(1L)
    val totalRemaining = (license.freeRemainingBytes + license.paidRemainingBytes).coerceAtLeast(0L)
    val remaining = (totalRemaining.toDouble() / totalGranted.toDouble()).toFloat().coerceIn(0f, 1f)
    val freeProgress = (license.freeUsedBytes.toDouble() / freeLimit.toDouble()).toFloat().coerceIn(0f, 1f)
    val paidProgress = (
        license.paidUsedBytes.toDouble() / license.paidGrantedBytes.coerceAtLeast(1L).toDouble()
    ).toFloat().coerceIn(0f, 1f)
    val animatedRemaining by animateFloatAsState(
        targetValue = remaining,
        animationSpec = tween(560, easing = FastOutSlowInEasing),
        label = "data-ledger-total"
    )
    val status = when {
        !license.isRegistered -> "UNREGISTERED"
        !license.networkAvailable || license.error != null -> "CACHED / OFFLINE"
        license.isLoading && !license.isServerVerified -> "VERIFYING"
        license.accessAllowed -> "ACTIVE"
        else -> "EXHAUSTED"
    }
    val statusColor = when {
        !license.isRegistered -> MoghimiVisual.muted
        !license.networkAvailable || license.error != null -> MoghimiVisual.amber
        license.accessAllowed -> MoghimiVisual.mint
        else -> MoghimiVisual.red
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MoghimiVisual.panel, RoundedCornerShape(4.dp))
            .border(1.dp, MoghimiVisual.line, RoundedCornerShape(4.dp))
            .clickable(role = Role.Button, onClick = onAccountClick)
            .padding(15.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "DATA LEDGER  /  LIVE BALANCE",
                    color = MoghimiVisual.primary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.25.sp
                )
                Text(
                    if (license.isRegistered) "@" + license.username else "حساب دستگاه",
                    color = MoghimiVisual.text,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(status, color = statusColor, fontSize = 9.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                if (license.isRegistered) MoghimiLicenseManager.formatBytes(totalRemaining) else "—",
                color = MoghimiVisual.text,
                fontSize = 28.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(Modifier.width(8.dp))
            Text("باقی‌مانده", color = MoghimiVisual.muted, fontSize = 11.sp, modifier = Modifier.padding(bottom = 5.dp))
            Spacer(Modifier.weight(1f))
            Text(
                if (license.isRegistered) "کل اعتبار" else "ثبت / بازیابی",
                color = MoghimiVisual.primary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 5.dp)
            )
        }
        Spacer(Modifier.height(11.dp))
        MoghimiDataSegmentBar(progress = animatedRemaining, segments = 28)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text("رایگان • باقی‌مانده", color = MoghimiVisual.muted, fontSize = 9.sp)
                Text(
                    if (license.isRegistered) MoghimiLicenseManager.formatBytes(license.freeRemainingBytes) else "—",
                    color = MoghimiVisual.primaryBright,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    "مصرف " + MoghimiLicenseManager.formatBytes(license.freeUsedBytes) +
                        " از " + MoghimiLicenseManager.formatBytes(license.freeLimitBytes),
                    color = MoghimiVisual.faint,
                    fontSize = 8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { freeProgress },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                    color = MoghimiVisual.primary,
                    trackColor = MoghimiVisual.lineSoft
                )
            }
            Column(Modifier.weight(1f)) {
                Text("خریداری‌شده • باقی‌مانده", color = MoghimiVisual.muted, fontSize = 9.sp)
                Text(
                    if (license.isRegistered) MoghimiLicenseManager.formatBytes(license.paidRemainingBytes) else "—",
                    color = MoghimiVisual.mint,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    "مصرف " + MoghimiLicenseManager.formatBytes(license.paidUsedBytes) +
                        " از " + MoghimiLicenseManager.formatBytes(license.paidGrantedBytes),
                    color = MoghimiVisual.faint,
                    fontSize = 8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { paidProgress },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                    color = MoghimiVisual.mint,
                    trackColor = MoghimiVisual.lineSoft
                )
            }
        }
        if (!license.networkAvailable || license.error != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                "اطلاعات آخرین همگام‌سازی نمایش داده می‌شود و پس از اتصال تازه خواهد شد.",
                color = MoghimiVisual.amber,
                fontSize = 9.sp,
                lineHeight = 14.sp
            )
        }
        Spacer(Modifier.height(11.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (license.isRegistered) "مدیریت حساب و بسته‌ها" else "ثبت یا بازیابی حساب",
                color = MoghimiVisual.text,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text("OPEN  ↗", color = MoghimiVisual.primary, fontSize = 9.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun MoghimiDataSegmentBar(progress: Float, segments: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        repeat(segments) { index ->
            val threshold = (index + 1).toFloat() / segments.toFloat()
            val active = progress >= threshold
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .background(
                        if (active) MoghimiVisual.primary else MoghimiVisual.lineSoft,
                        RoundedCornerShape(1.dp)
                    )
            )
        }
    }
}

@Composable
private fun MoghimiSettingsPage(onNavigate: (MainDestination) -> Unit) {
    val context = LocalContext.current
    val shortcuts = listOf(
        MoghimiSettingShortcut("تنظیمات برنامه", "ظاهر، زبان و رفتار برنامه", MainDestination.Settings, "01"),
        MoghimiSettingShortcut("اشتراک‌ها", "مدیریت و به‌روزرسانی اشتراک‌ها", MainDestination.Subscriptions, "02"),
        MoghimiSettingShortcut("مسیریابی", "قوانین عبور ترافیک", MainDestination.Routing, "03"),
        MoghimiSettingShortcut("پروکسی برنامه‌ها", "انتخاب برنامه‌های عبوری از تونل", MainDestination.PerAppProxy, "04"),
        MoghimiSettingShortcut("پشتیبان‌گیری و بازیابی", "ذخیره یا بازگرداندن اطلاعات", MainDestination.BackupRestore, "05"),
        MoghimiSettingShortcut("گزارش اتصال", "بررسی رخدادها و خطاهای برنامه", MainDestination.Logcat, "06"),
        MoghimiSettingShortcut("بررسی به‌روزرسانی", "مشاهدهٔ نسخه‌های جدید", MainDestination.CheckUpdate, "07"),
        MoghimiSettingShortcut("دربارهٔ برنامه", "اطلاعات مقیمی V2Ray و مجوزها", MainDestination.About, "08")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Text(
            "SYSTEM / PARAMETERS  03",
            color = MoghimiVisual.primary,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.45.sp
        )
        Text(
            "کنسول سیستم",
            color = MoghimiVisual.text,
            fontSize = 25.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.semantics { heading() }
        )
        Text("کنترل اجزای داخلی و رفتار شبکه", color = MoghimiVisual.muted, fontSize = 12.sp)
        Spacer(Modifier.height(2.dp))
        shortcuts.forEach { item ->
            MoghimiSettingsRow(item) { onNavigate(item.destination) }
        }
        MoghimiSettingsRow(
            MoghimiSettingShortcut("کانال تلگرام", "@Moghimi_v2ray", MainDestination.About, "TG")
        ) {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/Moghimi_v2ray")))
            }
        }
        Spacer(Modifier.height(3.dp))
        MoghimiSupportSettingsSection()
        Spacer(Modifier.height(18.dp))
    }
}

private data class MoghimiSettingShortcut(
    val title: String,
    val summary: String,
    val destination: MainDestination,
    val index: String
)

@Composable
private fun MoghimiSettingsRow(item: MoghimiSettingShortcut, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(3.dp),
        color = MoghimiVisual.panel,
        border = androidx.compose.foundation.BorderStroke(1.dp, MoghimiVisual.line)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                item.index,
                color = MoghimiVisual.primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(item.title, color = MoghimiVisual.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(item.summary, color = MoghimiVisual.muted, fontSize = 10.sp)
            }
            Text("↗", color = MoghimiVisual.primary, fontSize = 17.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun MoghimiLockedConfigsPage(onProfileClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MoghimiVisual.void)
            .padding(24.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.Center
    ) {
        Text("ACCESS / 403", color = MoghimiVisual.amber, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(12.dp))
        Text("سهمیه به پایان رسیده", color = MoghimiVisual.text, fontSize = 24.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(8.dp))
        Text(
            "برای جلوگیری از مصرف خارج از سهمیه، فهرست مسیرها تا فعال‌شدن دسترسی بارگذاری نمی‌شود.",
            color = MoghimiVisual.muted,
            fontSize = 13.sp,
            lineHeight = 21.sp
        )
        Spacer(Modifier.height(22.dp))
        Surface(
            modifier = Modifier.fillMaxWidth().height(54.dp).clickable(role = Role.Button, onClick = onProfileClick),
            color = MoghimiVisual.primary,
            shape = RoundedCornerShape(3.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("مشاهده سهمیه و فعال‌سازی", color = MoghimiVisual.void, fontSize = 14.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}
