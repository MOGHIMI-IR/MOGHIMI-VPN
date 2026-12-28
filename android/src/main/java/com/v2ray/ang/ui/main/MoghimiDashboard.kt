package com.v2ray.ang.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.MoghimiCloudSync
import com.v2ray.ang.MoghimiLicenseManager
import com.v2ray.ang.MoghimiLicenseUiState
import com.v2ray.ang.dto.entities.ServersCache
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.ui.compose.QRCodeDialog
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlin.math.cos
import kotlin.math.sin

private object MoghimiStudio {
    val background = Color(0xFF0B0C13)
    val backgroundRaised = Color(0xFF10121D)
    val panel = Color(0xFF151827)
    val panelHigh = Color(0xFF1D2133)
    val panelSoft = Color(0xFF202438)
    val stroke = Color(0xFF343A55)
    val strokeSoft = Color(0xFF252A3D)
    val violet = Color(0xFFB7A2FF)
    val violetStrong = Color(0xFF9879FF)
    val blue = Color(0xFF8FD3F4)
    val mint = Color(0xFF83DDBB)
    val amber = Color(0xFFF4BB78)
    val red = Color(0xFFFF817F)
    val text = Color(0xFFF3F1FA)
    val muted = Color(0xFFB5B4C6)
    val faint = Color(0xFF777B94)
}

private data class MoghimiStudioTab(val label: String, val code: String)

private val studioTabs = listOf(
    MoghimiStudioTab("خانه", "HOME"),
    MoghimiStudioTab("مسیرها", "ROUTES"),
    MoghimiStudioTab("حساب", "ACCOUNT"),
    MoghimiStudioTab("مرکز کنترل", "CONTROL"),
    MoghimiStudioTab("پشتیبانی", "HELP")
)

@Composable
fun MoghimiRootScreen(
    mainViewModel: MainViewModel,
    onCloudSyncClick: () -> Unit,
    onSmartConnectClick: ((Boolean) -> Unit) -> Unit,
    onAction: (MainAction) -> Unit,
    onNavigate: (MainDestination) -> Unit
) {
    var selectedPage by rememberSaveable { mutableIntStateOf(0) }
    var smartMode by rememberSaveable { mutableStateOf(true) }
    var smartSearching by remember { mutableStateOf(false) }
    var pendingConnect by rememberSaveable { mutableStateOf(false) }
    var connectPending by rememberSaveable { mutableStateOf(false) }
    var startupReady by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val license by MoghimiLicenseManager.state.collectAsStateWithLifecycle()
    val mainUi by mainViewModel.uiState.collectAsStateWithLifecycle()
    val selectedGroupFlow = remember(mainViewModel, mainUi.selectedGroupId) {
        mainViewModel.serversForGroup(mainUi.selectedGroupId)
    }
    val selectedGroupServers by selectedGroupFlow.collectAsStateWithLifecycle()
    val connectedServer = selectedGroupServers.firstOrNull { it.guid == mainUi.selectedGuid }
    val connectedName = connectedServer?.profile?.remarks?.takeIf { it.isNotBlank() }
        ?: "کانفیگ فعال"
    val connectedProtocol = connectedServer?.profile?.configType?.name ?: "VPN"
    val connectedPing = (mainUi.status as? MainStatus.ConnectionTest)?.result?.delayMillis
        ?.takeIf { it >= 0L }
    var showConnectionOverlay by remember { mutableStateOf(false) }

    LaunchedEffect(mainUi.isRunning) {
        if (mainUi.isRunning) {
            showConnectionOverlay = true
            kotlinx.coroutines.delay(4_200L)
            showConnectionOverlay = false
        } else {
            showConnectionOverlay = false
        }
    }

    BackHandler(enabled = selectedPage != 0) { selectedPage = 0 }

    LaunchedEffect(Unit) {
        coroutineScope {
            val releaseCheck = async(kotlinx.coroutines.Dispatchers.IO) {
                runCatching { MoghimiLicenseManager.checkForUpdate(context) }
            }
            val statusCheck = async(kotlinx.coroutines.Dispatchers.IO) {
                runCatching { MoghimiLicenseManager.refreshStatus(context) }
            }
            releaseCheck.await()
            statusCheck.await()
            startupReady = true
        }
    }

    LaunchedEffect(startupReady, pendingConnect, smartMode, mainUi.isRunning, license.isRegistered, license.accessAllowed) {
        if (startupReady && pendingConnect) {
            pendingConnect = false
            when {
                mainViewModel.uiState.value.isRunning -> {
                    connectPending = false
                    onAction(MainAction.ToggleService)
                }
                smartMode -> {
                    connectPending = true
                    onSmartConnectClick { searching -> smartSearching = searching }
                }
                license.isRegistered && license.accessAllowed -> {
                    connectPending = true
                    onAction(MainAction.ToggleService)
                }
                else -> {
                    connectPending = false
                    selectedPage = 2
                }
            }
        }
    }

    LaunchedEffect(connectPending, smartSearching, mainUi.isRunning) {
        if (mainUi.isRunning) {
            connectPending = false
        } else if (connectPending && !smartSearching) {
            kotlinx.coroutines.delay(20_000L)
            if (!mainViewModel.uiState.value.isRunning && !smartSearching) {
                connectPending = false
            }
        }
    }

    LaunchedEffect(license.isRegistered, license.accessAllowed, license.networkAvailable, license.error) {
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

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(MoghimiStudio.background, Color(0xFF0E1020), MoghimiStudio.background)
                    )
                )
        ) {
            StudioBackdrop()
            Column(Modifier.fillMaxSize()) {
                MoghimiStudioHeader(
                    currentPage = selectedPage,
                    running = mainUi.isRunning,
                    syncing = license.isLoading,
                    onSync = onCloudSyncClick,
                    onSelectPage = { selectedPage = it }
                )

                if (!startupReady || license.isLoading) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(2.dp),
                        color = MoghimiStudio.violet,
                        trackColor = MoghimiStudio.strokeSoft
                    )
                }

                AnimatedContent(
                    targetState = selectedPage,
                    transitionSpec = {
                        (fadeIn(tween(190)) + scaleIn(initialScale = 0.985f, animationSpec = tween(210))) togetherWith
                            (fadeOut(tween(130)) + scaleOut(targetScale = 0.992f, animationSpec = tween(150)))
                    },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    label = "moghimi-studio-pages"
                ) { page ->
                    when (page) {
                        0 -> MoghimiStudioHome(
                            mainViewModel = mainViewModel,
                            smartMode = smartMode,
                            searching = smartSearching,
                            connecting = connectPending && !smartSearching,
                            license = license,
                            onModeChange = { smartMode = it },
                            onConnect = {
                                if (!startupReady) {
                                    pendingConnect = true
                                } else if (mainViewModel.uiState.value.isRunning) {
                                    connectPending = false
                                    onAction(MainAction.ToggleService)
                                } else if (smartMode) {
                                    connectPending = true
                                    onSmartConnectClick { searching -> smartSearching = searching }
                                } else if (license.isRegistered && license.accessAllowed) {
                                    connectPending = true
                                    onAction(MainAction.ToggleService)
                                } else {
                                    connectPending = false
                                    selectedPage = 2
                                }
                            },
                            onOpenRoutes = { selectedPage = 1 },
                            onOpenAccount = { selectedPage = 2 },
                            onPing = { mainViewModel.testCurrentServerRealPing() }
                        )
                        1 -> MoghimiStudioRoutes(
                            mainViewModel = mainViewModel,
                            onAction = onAction,
                            onOpenAccount = { selectedPage = 2 }
                        )
                        2 -> MoghimiProfilePage()
                        3 -> MoghimiStudioControl(onNavigate = onNavigate)
                        else -> MoghimiStudioHelp()
                    }
                }
            }

            AnimatedVisibility(
                visible = showConnectionOverlay && mainUi.isRunning,
                modifier = Modifier.fillMaxSize(),
                enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.975f, animationSpec = tween(260)),
                exit = fadeOut(tween(260)) + scaleOut(targetScale = 0.985f, animationSpec = tween(240))
            ) {
                MoghimiConnectedOverlay(
                    serverName = connectedName,
                    protocol = connectedProtocol,
                    pingMillis = connectedPing,
                    onDismiss = { showConnectionOverlay = false }
                )
            }

            MoghimiForcedUpdateDialog()
            val qrBitmap = mainUi.shareQRCodeBitmap
            if (qrBitmap != null) {
                QRCodeDialog(
                    bitmap = qrBitmap,
                    onDismiss = { onAction(MainAction.DismissQRCodeDialog) }
                )
            }
        }
    }
}

@Composable
private fun StudioBackdrop() {
    Canvas(Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF40356D).copy(alpha = 0.22f), Color.Transparent),
                center = Offset(size.width * 0.92f, size.height * 0.06f),
                radius = size.width * 0.84f
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF244C69).copy(alpha = 0.12f), Color.Transparent),
                center = Offset(size.width * 0.08f, size.height * 0.84f),
                radius = size.width * 0.72f
            )
        )
        val step = 46.dp.toPx()
        var y = size.height * 0.16f
        while (y < size.height) {
            drawLine(
                color = Color.White.copy(alpha = 0.018f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 0.7.dp.toPx()
            )
            y += step
        }
    }
}

@Composable
private fun MoghimiStudioHeader(
    currentPage: Int,
    running: Boolean,
    syncing: Boolean,
    onSync: () -> Unit,
    onSelectPage: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MoghimiStudio.background.copy(alpha = 0.94f))
            .padding(top = 12.dp, bottom = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudioMark()
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "MOGHIMI",
                    color = MoghimiStudio.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.1.sp
                )
                Text(
                    "PRIVATE NETWORK / STUDIO",
                    color = MoghimiStudio.faint,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
            }
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MoghimiStudio.panel)
                    .border(1.dp, MoghimiStudio.stroke, CircleShape)
                    .clickable(role = Role.Button, onClick = onSync)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    Modifier.size(7.dp).clip(CircleShape)
                        .background(if (syncing) MoghimiStudio.amber else MoghimiStudio.blue)
                )
                Text(
                    if (syncing) "در حال همگام‌سازی" else "همگام‌سازی",
                    color = MoghimiStudio.text,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(15.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            studioTabs.forEachIndexed { index, tab ->
                val selected = currentPage == index
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Tab) { onSelectPage(index) }
                        .background(if (selected) MoghimiStudio.panelHigh else Color.Transparent)
                        .padding(vertical = 8.dp, horizontal = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    StudioTabGlyph(index = index, active = selected)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        tab.label,
                        color = if (selected) MoghimiStudio.text else MoghimiStudio.muted,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(5.dp))
                    Box(
                        Modifier
                            .width(if (selected) 22.dp else 5.dp)
                            .height(2.dp)
                            .clip(CircleShape)
                            .background(if (selected) MoghimiStudio.violet else MoghimiStudio.stroke)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(6.dp).clip(CircleShape)
                    .background(if (running) MoghimiStudio.mint else MoghimiStudio.faint)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                if (running) "اتصال فعال است" else "آماده برای اتصال",
                color = if (running) MoghimiStudio.mint else MoghimiStudio.muted,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.weight(1f))
            Text("ANDROID  /  ARM64", color = MoghimiStudio.faint, fontSize = 8.sp, letterSpacing = 1.sp)
        }
    }
}

@Composable
private fun StudioTabGlyph(index: Int, active: Boolean) {
    val tint = if (active) MoghimiStudio.violet else MoghimiStudio.faint
    Canvas(Modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.65.dp.toPx())
        val path = Path()
        when (index) {
            0 -> {
                path.moveTo(w * 0.12f, h * 0.46f)
                path.lineTo(w * 0.50f, h * 0.13f)
                path.lineTo(w * 0.88f, h * 0.46f)
                path.lineTo(w * 0.79f, h * 0.46f)
                path.lineTo(w * 0.79f, h * 0.88f)
                path.lineTo(w * 0.21f, h * 0.88f)
                path.lineTo(w * 0.21f, h * 0.46f)
                path.close()
                drawPath(path, tint, style = stroke)
                drawLine(tint, Offset(w * 0.43f, h * 0.88f), Offset(w * 0.43f, h * 0.63f), strokeWidth = stroke.width)
                drawLine(tint, Offset(w * 0.57f, h * 0.88f), Offset(w * 0.57f, h * 0.63f), strokeWidth = stroke.width)
            }
            1 -> {
                val a = Offset(w * 0.20f, h * 0.70f)
                val b = Offset(w * 0.50f, h * 0.22f)
                val d = Offset(w * 0.82f, h * 0.62f)
                drawLine(tint, a, b, strokeWidth = stroke.width)
                drawLine(tint, b, d, strokeWidth = stroke.width)
                drawCircle(tint, radius = w * 0.13f, center = a, style = stroke)
                drawCircle(tint, radius = w * 0.13f, center = b, style = stroke)
                drawCircle(tint, radius = w * 0.13f, center = d, style = stroke)
            }
            2 -> {
                drawCircle(tint, radius = w * 0.17f, center = Offset(w * 0.5f, h * 0.30f), style = stroke)
                path.moveTo(w * 0.17f, h * 0.88f)
                path.cubicTo(w * 0.18f, h * 0.62f, w * 0.35f, h * 0.53f, w * 0.50f, h * 0.53f)
                path.cubicTo(w * 0.66f, h * 0.53f, w * 0.83f, h * 0.62f, w * 0.84f, h * 0.88f)
                drawPath(path, tint, style = stroke)
            }
            3 -> {
                val ys = listOf(0.25f, 0.50f, 0.75f)
                val knobs = listOf(0.34f, 0.68f, 0.46f)
                ys.forEachIndexed { i, y ->
                    drawLine(
                        tint,
                        Offset(w * 0.14f, h * y),
                        Offset(w * 0.86f, h * y),
                        strokeWidth = stroke.width
                    )
                    drawCircle(
                        MoghimiStudio.background,
                        radius = w * 0.10f,
                        center = Offset(w * knobs[i], h * y)
                    )
                    drawCircle(
                        tint,
                        radius = w * 0.10f,
                        center = Offset(w * knobs[i], h * y),
                        style = stroke
                    )
                }
            }
            else -> {
                drawCircle(tint, radius = w * 0.42f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
                path.moveTo(w * 0.38f, h * 0.36f)
                path.cubicTo(w * 0.40f, h * 0.18f, w * 0.70f, h * 0.22f, w * 0.70f, h * 0.41f)
                path.cubicTo(w * 0.70f, h * 0.54f, w * 0.50f, h * 0.54f, w * 0.50f, h * 0.70f)
                drawPath(path, tint, style = stroke)
                drawCircle(tint, radius = w * 0.045f, center = Offset(w * 0.5f, h * 0.82f))
            }
        }
    }
}

@Composable
private fun StudioMark() {
    Canvas(Modifier.size(37.dp)) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = MoghimiStudio.panelHigh,
            size = androidx.compose.ui.geometry.Size(w, h),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(12.dp.toPx())
        )
        val path = Path().apply {
            moveTo(w * 0.22f, h * 0.65f)
            lineTo(w * 0.43f, h * 0.30f)
            lineTo(w * 0.58f, h * 0.56f)
            lineTo(w * 0.78f, h * 0.26f)
        }
        drawPath(path, MoghimiStudio.violet, style = Stroke(width = 2.2.dp.toPx()))
        drawCircle(MoghimiStudio.blue, radius = 2.4.dp.toPx(), center = Offset(w * 0.78f, h * 0.26f))
    }
}

@Composable
private fun MoghimiStudioHome(
    mainViewModel: MainViewModel,
    smartMode: Boolean,
    searching: Boolean,
    connecting: Boolean,
    license: MoghimiLicenseUiState,
    onModeChange: (Boolean) -> Unit,
    onConnect: () -> Unit,
    onOpenRoutes: () -> Unit,
    onOpenAccount: () -> Unit,
    onPing: () -> Unit
) {
    val ui by mainViewModel.uiState.collectAsStateWithLifecycle()
    val groupFlow = remember(mainViewModel, ui.selectedGroupId) {
        mainViewModel.serversForGroup(ui.selectedGroupId)
    }
    val servers by groupFlow.collectAsStateWithLifecycle()
    val selected = servers.firstOrNull { it.guid == ui.selectedGuid }
    val running = ui.isRunning
    val connectMotion = rememberInfiniteTransition(label = "connect-button-motion")
    val connectSweep by connectMotion.animateFloat(
        initialValue = -0.65f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(2_200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "connect-button-sweep"
    )
    val ping = (ui.status as? MainStatus.ConnectionTest)?.result?.delayMillis
    val connectionLabel = when {
        searching -> "در حال پیدا کردن مسیر مناسب"
        connecting -> "در حال برقراری تونل امن"
        running -> "تونل امن برقرار است"
        else -> "هنوز متصل نشده‌ای"
    }
    val connectionColor = when {
        searching || connecting -> MoghimiStudio.amber
        running -> MoghimiStudio.mint
        else -> MoghimiStudio.muted
    }
    val currentPing = when {
        !running -> "—"
        ui.isTesting -> "در حال سنجش"
        ping != null && ping >= 0L -> ping.toString() + " ms"
        ping != null -> "ناموفق"
        else -> "سنجش نشده"
    }

    LaunchedEffect(running, selected?.guid) {
        if (running && selected != null) {
            kotlinx.coroutines.delay(1_000L)
            val state = mainViewModel.uiState.value
            if (state.isRunning && state.selectedGuid == selected.guid && !state.isTesting) {
                mainViewModel.testCurrentServerRealPing()
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(
                    "YOUR NETWORK SPACE  /  01",
                    color = MoghimiStudio.violet,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.5.sp
                )
                Text(
                    "فضای اتصال تو",
                    color = MoghimiStudio.text,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    "مدیریت اتصال، مسیر و اعتبار در یک نقطه",
                    color = MoghimiStudio.muted,
                    fontSize = 11.sp
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("SESSION", color = MoghimiStudio.faint, fontSize = 8.sp, letterSpacing = 1.1.sp)
                Text(
                    if (running) "LIVE" else if (searching) "SEARCH" else if (connecting) "CONNECT" else "IDLE",
                    color = connectionColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF25223A), Color(0xFF171B2C), Color(0xFF141927))
                    )
                )
                .border(1.dp, Color(0xFF454260), RoundedCornerShape(24.dp))
                .padding(17.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("PRIVATE LINK", color = MoghimiStudio.violet, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                    Text(connectionLabel, color = MoghimiStudio.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    Modifier.size(44.dp).clip(CircleShape)
                        .background(connectionColor.copy(alpha = 0.12f))
                        .border(1.dp, connectionColor.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (running) "✓" else if (searching) "…" else "↗", color = connectionColor, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                }
            }
            StudioRouteArtwork(
                active = running,
                searching = searching || connecting,
                pingMillis = ping?.takeIf { it >= 0L },
                protocol = selected?.profile?.configType?.name ?: "VPN"
            )
            Text(
                selected?.profile?.remarks?.takeIf { it.isNotBlank() }
                    ?: if (smartMode) "مسیر مناسب با سنجش زنده انتخاب می‌شود" else "یک مسیر از مرکز مسیرها انتخاب کن",
                color = MoghimiStudio.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                selected?.profile?.configType?.name ?: "انتخاب مسیر خودکار",
                color = MoghimiStudio.muted,
                fontSize = 10.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                StudioModeChip(
                    modifier = Modifier.weight(1f),
                    selected = smartMode,
                    title = "انتخاب هوشمند",
                    subtitle = "SMART",
                    onClick = { onModeChange(true) }
                )
                StudioModeChip(
                    modifier = Modifier.weight(1f),
                    selected = !smartMode,
                    title = "انتخاب دستی",
                    subtitle = "MANUAL",
                    onClick = {
                        onModeChange(false)
                        onOpenRoutes()
                    }
                )
            }
            val connectShape = RoundedCornerShape(22.dp)
            val connectGradient = when {
                running -> Brush.horizontalGradient(listOf(Color(0xFF5A293C), Color(0xFF302033), Color(0xFF1D1A2A)))
                searching || connecting -> Brush.horizontalGradient(listOf(Color(0xFF624A2C), Color(0xFF3C2C42), Color(0xFF232338)))
                else -> Brush.horizontalGradient(listOf(Color(0xFFE9E2FF), Color(0xFFC9BAFF), Color(0xFF927CF2)))
            }
            Surface(
                modifier = Modifier.fillMaxWidth().height(88.dp)
                    .clip(connectShape)
                    .clickable(
                        enabled = !searching && !connecting,
                        role = Role.Button,
                        onClick = onConnect
                    )
                    .semantics {
                        contentDescription = when {
                            running -> "قطع اتصال"
                            searching -> "در حال پیدا کردن مسیر مناسب"
                            connecting -> "در حال برقراری تونل امن"
                            else -> "شروع اتصال امن"
                        }
                        role = Role.Button
                    },
                color = Color.Transparent,
                shape = connectShape,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (running) MoghimiStudio.red.copy(alpha = 0.72f)
                    else if (searching || connecting) MoghimiStudio.amber.copy(alpha = 0.68f)
                    else MoghimiStudio.violet.copy(alpha = 0.90f)
                )
            ) {
                Box(
                    Modifier.fillMaxSize()
                        .clip(connectShape)
                        .background(connectGradient)
                ) {
                    if (!running) {
                        Box(
                            Modifier
                                .offset(x = (connectSweep * 340f - 86f).dp)
                                .width(96.dp)
                                .fillMaxHeight()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.22f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxSize()
                            .border(1.dp, Color.White.copy(alpha = 0.22f), connectShape)
                            .padding(horizontal = 17.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(54.dp).clip(CircleShape)
                                .background(Color.White.copy(alpha = if (running) 0.08f else 0.28f))
                                .border(1.dp, Color.White.copy(alpha = 0.34f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                when {
                                    running -> "Ⅱ"
                                    searching -> "···"
                                    connecting -> "◌"
                                    else -> "↯"
                                },
                                color = if (running) Color(0xFFFFCFD8) else Color(0xFF211A33),
                                fontSize = 27.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                when {
                                    running -> "قطع اتصال"
                                    searching -> "در حال یافتن مسیر…"
                                    connecting -> "در حال برقراری تونل…"
                                    else -> "شروع اتصال امن"
                                },
                                color = if (running) Color(0xFFFFD6DD) else Color(0xFF181426),
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Black
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                when {
                                    running -> "تونل فعال است · برای توقف لمس کن"
                                    searching -> "در حال بررسی بهترین مسیر"
                                    connecting -> "در حال راه‌اندازی تونل VPN"
                                    else -> "اتصال واقعی با یک لمس"
                                },
                                color = if (running) Color(0xFFFFB8C6) else Color(0xFF39304E),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            if (running) "LIVE" else if (searching) "SCAN" else if (connecting) "LINK" else "GO",
                            color = if (running) Color(0xFFFFB8C6) else if (searching || connecting) Color(0xFFFFD69A) else Color(0xFF30234B),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.1.sp
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioPingMetric(
                    modifier = Modifier.weight(1.16f),
                    value = currentPing,
                    pingMillis = ping?.takeIf { it >= 0L },
                    connected = running,
                    testing = ui.isTesting,
                    onClick = onPing
                )
                StudioMetric(
                    modifier = Modifier.weight(1f),
                    label = "مسیرهای موجود",
                    value = servers.size.toString(),
                    valueColor = MoghimiStudio.text,
                    onClick = onOpenRoutes
                )
            }
        }

        MoghimiStudioQuota(license = license, onClick = onOpenAccount)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StudioShortcut(
                modifier = Modifier.weight(1f),
                title = "مدیریت مسیرها",
                subtitle = "افزودن و انتخاب",
                code = "01 / ROUTES",
                onClick = onOpenRoutes
            )
            StudioShortcut(
                modifier = Modifier.weight(1f),
                title = "حساب و بسته‌ها",
                subtitle = "اعتبار و فعال‌سازی",
                code = "02 / ACCOUNT",
                onClick = onOpenAccount
            )
        }
        Spacer(Modifier.height(3.dp))
    }
}

private fun protocolTint(protocol: String): Color = when (protocol.uppercase()) {
    "VLESS", "TROJAN" -> MoghimiStudio.violet
    "VMESS", "HTTP", "SOCKS" -> MoghimiStudio.blue
    "SHADOWSOCKS", "SS" -> MoghimiStudio.mint
    "WIREGUARD" -> MoghimiStudio.amber
    "HYSTERIA2", "MASQUE" -> Color(0xFF8CE1E9)
    else -> MoghimiStudio.violet
}

@Composable
private fun protocolGlyph(protocol: String): String = when (protocol.uppercase().replace("-", "").replace("_", "")) {
    "VLESS" -> "V"
    "VMESS" -> "M"
    "TROJAN" -> "T"
    "SHADOWSOCKS", "SS" -> "S"
    "WIREGUARD" -> "W"
    "HYSTERIA2" -> "H"
    "MASQUE" -> "Q"
    "SOCKS", "SOCKS5" -> "S"
    "HTTP" -> "H"
    else -> "↯"
}

@Composable
private fun StudioRouteArtwork(
    active: Boolean,
    searching: Boolean,
    pingMillis: Long?,
    protocol: String
) {
    val protocolColor = protocolTint(protocol)
    val signalColor = when {
        pingMillis == null -> protocolColor
        pingMillis <= 90L -> MoghimiStudio.mint
        pingMillis <= 180L -> MoghimiStudio.blue
        pingMillis <= 260L -> MoghimiStudio.amber
        else -> MoghimiStudio.red
    }
    val pulseDuration = when {
        !active && !searching -> 2_500
        pingMillis == null -> 1_850
        pingMillis <= 90L -> 980
        pingMillis <= 180L -> 1_450
        pingMillis <= 260L -> 1_950
        else -> 2_450
    }
    val transition = rememberInfiniteTransition(label = "route-signal")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(pulseDuration, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "route-signal-phase"
    )
    val glow by animateFloatAsState(
        targetValue = if (active) 1f else if (searching) 0.72f else 0.28f,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "route-art-state"
    )
    val markerSize = 42f + 5f * sin(phase * (Math.PI * 2.0)).toFloat()

    Box(Modifier.fillMaxWidth().height(126.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val mid = size.height * 0.52f
            val left = Offset(size.width * 0.06f, mid)
            val right = Offset(size.width * 0.94f, mid)
            val first = Offset(size.width * 0.32f, mid - size.height * 0.24f)
            val second = Offset(size.width * 0.68f, mid + size.height * 0.24f)
            val path = Path().apply {
                moveTo(left.x, left.y)
                cubicTo(first.x * 0.65f, first.y, first.x, first.y, first.x, first.y)
                cubicTo(size.width * 0.48f, first.y, size.width * 0.50f, second.y, second.x, second.y)
                cubicTo(size.width * 0.82f, second.y, size.width * 0.88f, mid, right.x, right.y)
            }
            drawPath(path, MoghimiStudio.stroke, style = Stroke(width = 2.dp.toPx()))
            drawPath(path, protocolColor.copy(alpha = 0.18f + glow * 0.43f), style = Stroke(width = 8.dp.toPx()))
            drawPath(path, signalColor.copy(alpha = 0.38f + glow * 0.55f), style = Stroke(width = 1.8.dp.toPx()))
            listOf(left, first, second, right).forEachIndexed { index, point ->
                val color = when (index) {
                    0, 3 -> MoghimiStudio.blue
                    1 -> protocolColor
                    else -> signalColor
                }
                drawCircle(color.copy(alpha = 0.12f), radius = 14.dp.toPx(), center = point)
                drawCircle(color.copy(alpha = 0.88f), radius = 4.dp.toPx(), center = point)
            }
            val motion = if (active || searching) phase else phase * 0.12f
            val particleX = size.width * (0.07f + motion * 0.86f)
            val wave = sin(motion * (Math.PI * 2.0)).toFloat()
            val particle = Offset(particleX, mid + wave * size.height * 0.105f)
            drawCircle(signalColor.copy(alpha = 0.18f), radius = 16.dp.toPx(), center = particle)
            drawCircle(signalColor.copy(alpha = 0.96f), radius = 5.dp.toPx(), center = particle)
            drawCircle(Color.White.copy(alpha = 0.82f), radius = 1.7.dp.toPx(), center = particle)
            val center = Offset(size.width * 0.5f, mid)
            drawCircle(signalColor.copy(alpha = 0.13f + glow * 0.12f), radius = 27.dp.toPx(), center = center)
            drawCircle(protocolColor.copy(alpha = 0.42f), radius = 22.dp.toPx(), center = center, style = Stroke(1.4.dp.toPx()))
        }
        Box(
            Modifier.size(markerSize.dp).clip(CircleShape)
                .background(MoghimiStudio.backgroundRaised)
                .border(1.4.dp, signalColor.copy(alpha = 0.92f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(targetState = protocolGlyph(protocol), label = "protocol-glyph") { glyph ->
                Text(glyph, color = signalColor, fontSize = 17.sp, fontWeight = FontWeight.Black)
            }
        }
        Column(
            Modifier.align(Alignment.TopEnd).padding(top = 1.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                if (active) "LIVE SIGNAL" else if (searching) "PATH SCAN" else "SIGNAL TRACE",
                color = if (active) MoghimiStudio.mint else if (searching) MoghimiStudio.amber else MoghimiStudio.faint,
                fontSize = 7.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp
            )
            Text(
                pingMillis?.let { "$it MS" } ?: protocol.uppercase(),
                color = signalColor,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp
            )
        }
    }
}


@Composable
@Composable
private fun MoghimiConnectedOverlay(
    serverName: String,
    protocol: String,
    pingMillis: Long?,
    onDismiss: () -> Unit
) {
    val tint = protocolTint(protocol)
    val signalTint = when {
        pingMillis == null -> tint
        pingMillis <= 90L -> MoghimiStudio.mint
        pingMillis <= 180L -> MoghimiStudio.blue
        pingMillis <= 260L -> MoghimiStudio.amber
        else -> MoghimiStudio.red
    }
    val transition = rememberInfiniteTransition(label = "connected-overlay-motion")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2_600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "connected-overlay-phase"
    )
    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF080910), Color(0xFF17152A), Color(0xFF090A12)))
        ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.37f)
            val base = 54.dp.toPx()
            for (ring in 0..4) {
                val radius = base + ring * 31.dp.toPx() + phase * 28.dp.toPx()
                val alpha = (0.22f - ring * 0.032f) * (1f - phase * 0.32f)
                drawCircle(
                    color = signalTint.copy(alpha = alpha.coerceAtLeast(0.025f)),
                    radius = radius,
                    center = center,
                    style = Stroke(width = (1.45f - ring * 0.14f).dp.toPx())
                )
            }
            for (point in 0..11) {
                val angle = (phase * 2.0 * Math.PI) + point * (Math.PI / 6.0)
                val radius = (128f + 12f * sin(angle * 2.0)).dp.toPx()
                val orbit = Offset(center.x + cos(angle).toFloat() * radius, center.y + sin(angle).toFloat() * radius)
                drawCircle(signalTint.copy(alpha = 0.24f), radius = 7.dp.toPx(), center = orbit)
                drawCircle(signalTint.copy(alpha = 0.92f), radius = 2.5.dp.toPx(), center = orbit)
            }
            drawCircle(signalTint.copy(alpha = 0.16f), radius = 45.dp.toPx(), center = center)
            drawCircle(signalTint.copy(alpha = 0.72f), radius = 34.dp.toPx(), center = center, style = Stroke(1.8.dp.toPx()))
        }
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("MOGHIMI  /  PRIVATE NETWORK", color = MoghimiStudio.faint, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.8.sp)
            Spacer(Modifier.height(22.dp))
            Box(Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(236.dp)) {
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    for (ring in 0..3) {
                        val radius = (51f + ring * 25f + phase * 16f).dp.toPx()
                        drawCircle(signalTint.copy(alpha = 0.15f - ring * 0.025f), radius = radius, center = center, style = Stroke(width = 1.2.dp.toPx()))
                    }
                    for (point in 0..7) {
                        val angle = phase * 2.0 * Math.PI + point * Math.PI / 4.0
                        val orbit = Offset(center.x + cos(angle).toFloat() * 105.dp.toPx(), center.y + sin(angle).toFloat() * 105.dp.toPx())
                        drawCircle(signalTint.copy(alpha = 0.78f), radius = 2.8.dp.toPx(), center = orbit)
                    }
                }
                Box(
                    Modifier.size(82.dp).clip(CircleShape).background(MoghimiStudio.backgroundRaised)
                        .border(1.6.dp, signalTint.copy(alpha = 0.82f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(protocolGlyph(protocol), color = signalTint, fontSize = 30.sp, fontWeight = FontWeight.Black)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("اتصال امن برقرار شد", color = MoghimiStudio.text, fontSize = 27.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(9.dp))
            Text(
                serverName, color = tint, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(11.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(protocol.uppercase(), color = MoghimiStudio.blue, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Text("•", color = MoghimiStudio.faint)
                Text(pingMillis?.let { "$it ms" } ?: "پینگ در حال سنجش", color = signalTint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(28.dp))
            Box(
                modifier = Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(18.dp))
                    .background(Brush.horizontalGradient(listOf(signalTint.copy(alpha = 0.25f), MoghimiStudio.panelHigh)))
                    .border(1.dp, signalTint.copy(alpha = 0.62f), RoundedCornerShape(18.dp))
                    .clickable(role = Role.Button, onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Text("ادامه به برنامه", color = MoghimiStudio.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}


@Composable
private fun StudioModeChip(
    modifier: Modifier,
    selected: Boolean,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.height(58.dp).clickable(role = Role.RadioButton, onClick = onClick),
        color = if (selected) Color(0xFF302B49) else Color(0xFF111523),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (selected) MoghimiStudio.violet.copy(alpha = 0.74f) else MoghimiStudio.strokeSoft
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 11.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(subtitle, color = if (selected) MoghimiStudio.violet else MoghimiStudio.faint, fontSize = 7.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            Text(title, color = MoghimiStudio.text, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
@Composable
private fun StudioPingMetric(
    modifier: Modifier,
    value: String,
    pingMillis: Long?,
    connected: Boolean,
    testing: Boolean,
    onClick: () -> Unit
) {
    val tone = when {
        testing -> MoghimiStudio.amber
        pingMillis == null -> MoghimiStudio.violet
        pingMillis <= 90L -> MoghimiStudio.mint
        pingMillis <= 180L -> MoghimiStudio.blue
        pingMillis <= 260L -> MoghimiStudio.amber
        else -> MoghimiStudio.red
    }
    val quality = when {
        testing -> "در حال سنجش مسیر"
        !connected -> "پس از اتصال قابل سنجش است"
        pingMillis == null -> "هنوز پاسخی ثبت نشده"
        pingMillis <= 90L -> "کیفیت عالی · مسیر سریع"
        pingMillis <= 180L -> "کیفیت خوب · پایدار"
        pingMillis <= 260L -> "تأخیر متوسط"
        else -> "تأخیر بالا · مسیر کند"
    }
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier.height(94.dp).clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF20273C), Color(0xFF111827))))
            .border(1.dp, tone.copy(alpha = 0.60f), shape)
            .clickable(enabled = connected && !testing, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(tone))
                Spacer(Modifier.width(7.dp))
                Text("پینگ واقعی / RTT", color = MoghimiStudio.text, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(5.dp))
            Text(value, color = tone, fontSize = 25.sp, fontWeight = FontWeight.Black)
            Text(quality, color = MoghimiStudio.muted, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(
            Modifier.size(42.dp).clip(CircleShape)
                .background(tone.copy(alpha = 0.12f))
                .border(1.dp, tone.copy(alpha = 0.36f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(25.dp)) {
                val bars = listOf(7f, 12f, 17f, 22f)
                val activeBars = when {
                    testing -> 4
                    pingMillis == null -> 2
                    pingMillis <= 90L -> 4
                    pingMillis <= 180L -> 3
                    else -> 2
                }
                bars.forEachIndexed { index, height ->
                    drawLine(
                        color = tone.copy(alpha = if (index < activeBars) 0.95f else 0.24f),
                        start = Offset((3f + index * 6f).dp.toPx(), size.height * 0.82f),
                        end = Offset((3f + index * 6f).dp.toPx(), size.height * 0.82f - height.dp.toPx()),
                        strokeWidth = 2.8.dp.toPx()
                    )
                }
            }
        }
    }
}


@Composable
private fun StudioMetric(
    modifier: Modifier,
    label: String,
    value: String,
    valueColor: Color,
    onClick: (() -> Unit)?
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .background(Color(0xFF101523))
            .border(1.dp, MoghimiStudio.strokeSoft, RoundedCornerShape(13.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 11.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = MoghimiStudio.faint, fontSize = 9.sp)
            Text(value, color = valueColor, fontSize = 13.sp, fontWeight = FontWeight.Black)
        }
        if (onClick != null) Text("↗", color = MoghimiStudio.violet, fontSize = 15.sp)
    }
}

@Composable
private fun MoghimiStudioQuota(license: MoghimiLicenseUiState, onClick: () -> Unit) {
    val granted = (license.freeLimitBytes + license.paidGrantedBytes).coerceAtLeast(1L)
    val remaining = (license.freeRemainingBytes + license.paidRemainingBytes).coerceAtLeast(0L)
    val progress = (remaining.toDouble() / granted.toDouble()).toFloat().coerceIn(0f, 1f)
    val status = when {
        !license.isRegistered -> "ثبت‌نشده"
        !license.networkAvailable || license.error != null -> "آخرین وضعیت ذخیره‌شده"
        license.accessAllowed -> "فعال"
        else -> "اعتبار تمام شده"
    }
    Column(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MoghimiStudio.panel)
            .border(1.dp, MoghimiStudio.stroke, RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(15.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("DATA BALANCE", color = MoghimiStudio.violet, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.4.sp)
                Text(status, color = MoghimiStudio.muted, fontSize = 10.sp)
            }
            Text("مشاهده حساب  ↗", color = MoghimiStudio.blue, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(7.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                if (license.isRegistered) MoghimiLicenseManager.formatBytes(remaining) else "—",
                color = MoghimiStudio.text,
                fontSize = 26.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(Modifier.width(7.dp))
            Text("باقی‌مانده", color = MoghimiStudio.muted, fontSize = 10.sp, modifier = Modifier.padding(bottom = 4.dp))
        }
        Spacer(Modifier.height(9.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
            color = MoghimiStudio.violet,
            trackColor = MoghimiStudio.strokeSoft
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text("رایگان", color = MoghimiStudio.faint, fontSize = 9.sp)
                Text(
                    if (license.isRegistered) MoghimiLicenseManager.formatBytes(license.freeRemainingBytes) else "—",
                    color = MoghimiStudio.blue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(Modifier.weight(1f)) {
                Text("بسته‌های خریداری‌شده", color = MoghimiStudio.faint, fontSize = 9.sp)
                Text(
                    if (license.isRegistered) MoghimiLicenseManager.formatBytes(license.paidRemainingBytes) else "—",
                    color = MoghimiStudio.mint,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (!license.networkAvailable || license.error != null) {
            Spacer(Modifier.height(7.dp))
            Text(
                "همگام‌سازی در دسترس نیست؛ مانده آخرین بررسی نمایش داده می‌شود.",
                color = MoghimiStudio.amber,
                fontSize = 9.sp
            )
        }
    }
}

@Composable
private fun StudioShortcut(
    modifier: Modifier,
    title: String,
    subtitle: String,
    code: String,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(17.dp))
            .background(MoghimiStudio.panel)
            .border(1.dp, MoghimiStudio.strokeSoft, RoundedCornerShape(17.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(13.dp)
    ) {
        Text(code, color = MoghimiStudio.violet, fontSize = 7.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        Spacer(Modifier.height(7.dp))
        Text(title, color = MoghimiStudio.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = MoghimiStudio.muted, fontSize = 9.sp)
    }
}

@Composable
private fun MoghimiStudioRoutes(
    mainViewModel: MainViewModel,
    onAction: (MainAction) -> Unit,
    onOpenAccount: () -> Unit
) {
    val ui by mainViewModel.uiState.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var showImport by remember { mutableStateOf(false) }
    var showTools by remember { mutableStateOf(false) }
    var showManual by remember { mutableStateOf(false) }
    var showRemoveAllConfirm by remember { mutableStateOf(false) }
    var removeTarget by remember { mutableStateOf<ServersCache?>(null) }
    var actionTarget by remember { mutableStateOf<ServersCache?>(null) }
    val selectedGroup = ui.selectedGroupId
    val flow = remember(mainViewModel, selectedGroup) { mainViewModel.serversForGroup(selectedGroup) }
    val routes by flow.collectAsStateWithLifecycle()
    val isCloudGroup = selectedGroup == MoghimiCloudSync.CLOUD_GROUP_ID
    val selectedGroupName = ui.groups.firstOrNull { it.id == selectedGroup }?.remarks
        ?.takeIf { it.isNotBlank() } ?: if (selectedGroup.isBlank()) "مسیرهای شخصی" else "اشتراک انتخاب‌شده"

    LaunchedEffect(query) {
        onAction(MainAction.Search(query))
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 17.dp, vertical = 17.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("ROUTE LIBRARY  /  02", color = MoghimiStudio.violet, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.4.sp)
                Text("مرکز مسیرها", color = MoghimiStudio.text, fontSize = 25.sp, fontWeight = FontWeight.Black, modifier = Modifier.semantics { heading() })
                Text("مسیرها را انتخاب، بررسی یا مدیریت کن", color = MoghimiStudio.muted, fontSize = 10.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("NODES", color = MoghimiStudio.faint, fontSize = 8.sp, letterSpacing = 1.sp)
                Text(routes.size.toString(), color = MoghimiStudio.violet, fontSize = 21.sp, fontWeight = FontWeight.Black)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StudioActionPill(
                modifier = Modifier.weight(1f),
                title = "افزودن مسیر",
                onClick = { showImport = true },
                strong = true
            )
            StudioActionPill(
                modifier = Modifier.weight(1f),
                title = "ابزارها",
                onClick = { showTools = true }
            )
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("جست‌وجوی نام، سرور یا پروتکل") }
        )

        Text("مجموعه مسیر", color = MoghimiStudio.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            ui.groups.forEach { group ->
                val selected = group.id == selectedGroup
                Surface(
                    modifier = Modifier.clickable(role = Role.Tab) {
                        query = ""
                        onAction(MainAction.SelectGroup(group.id))
                    },
                    color = if (selected) Color(0xFF302A48) else MoghimiStudio.panel,
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (selected) MoghimiStudio.violet else MoghimiStudio.strokeSoft
                    )
                ) {
                    Text(
                        group.remarks.ifBlank { "مسیرهای شخصی" },
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                        color = if (selected) MoghimiStudio.text else MoghimiStudio.muted,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(selectedGroupName, color = MoghimiStudio.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (isCloudGroup) "مسیرهای مدیریت‌شده؛ خروجی و اشتراک‌گذاری غیرفعال است"
                    else "مدیریت مسیرهای شخصی و تست عملکرد",
                    color = MoghimiStudio.faint,
                    fontSize = 9.sp
                )
            }
            TextButton(onClick = {
                if (selectedGroup.isBlank()) onAction(MainAction.UpdateSubscriptions)
                else onAction(MainAction.UpdateGroupSubscription(selectedGroup))
            }) {
                Text("به‌روزرسانی", color = MoghimiStudio.blue, fontSize = 10.sp)
            }
        }

        if (routes.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MoghimiStudio.panel)
                    .border(1.dp, MoghimiStudio.strokeSoft, RoundedCornerShape(18.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("هیچ مسیری در این مجموعه نیست", color = MoghimiStudio.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("یک لینک، فایل یا پروفایل دستی اضافه کن.", color = MoghimiStudio.muted, fontSize = 10.sp)
                StudioActionPill(
                    modifier = Modifier.fillMaxWidth(),
                    title = "افزودن اولین مسیر",
                    strong = true,
                    onClick = { showImport = true }
                )
                if (isCloudGroup) {
                    TextButton(onClick = onOpenAccount) { Text("بررسی وضعیت حساب", color = MoghimiStudio.blue) }
                }
            }
        } else {
            routes.forEachIndexed { index, route ->
                MoghimiStudioRouteRow(
                    route = route,
                    index = index + 1,
                    selected = route.guid == ui.selectedGuid,
                    canShare = !isCloudGroup,
                    onSelect = { onAction(MainAction.SelectServer(route.guid)) },
                    onActions = { actionTarget = route }
                )
            }
        }

        Spacer(Modifier.height(4.dp))
    }

    if (showImport) {
        AlertDialog(
            onDismissRequest = { showImport = false },
            containerColor = MoghimiStudio.panel,
            title = { Text("افزودن مسیر جدید", color = MoghimiStudio.text, fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    StudioDialogAction("واردکردن از کلیپ‌بورد", "LINK") {
                        showImport = false
                        onAction(MainAction.ImportClipboard)
                    }
                    StudioDialogAction("اسکن کد QR", "QR") {
                        showImport = false
                        onAction(MainAction.ImportQRcode)
                    }
                    StudioDialogAction("خواندن فایل", "FILE") {
                        showImport = false
                        onAction(MainAction.ImportConfigLocal)
                    }
                    StudioDialogAction("ساخت پروفایل دستی", "MANUAL") {
                        showImport = false
                        showManual = true
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showImport = false }) { Text("بستن", color = MoghimiStudio.muted) } }
        )
    }

    if (showManual) {
        val protocols = listOf(
            EConfigType.VLESS,
            EConfigType.VMESS,
            EConfigType.TROJAN,
            EConfigType.SHADOWSOCKS,
            EConfigType.WIREGUARD,
            EConfigType.HYSTERIA2,
            EConfigType.SOCKS,
            EConfigType.HTTP,
            EConfigType.MASQUE,
            EConfigType.CUSTOM
        )
        AlertDialog(
            onDismissRequest = { showManual = false },
            containerColor = MoghimiStudio.panel,
            title = { Text("نوع پروفایل", color = MoghimiStudio.text, fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    protocols.forEach { protocol ->
                        StudioDialogAction(protocol.name, protocol.name) {
                            showManual = false
                            onAction(MainAction.ImportManually(protocol.value))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showManual = false }) { Text("بستن", color = MoghimiStudio.muted) } }
        )
    }

    if (showTools) {
        AlertDialog(
            onDismissRequest = { showTools = false },
            containerColor = MoghimiStudio.panel,
            title = { Text("ابزارهای مدیریت مسیر", color = MoghimiStudio.text, fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    StudioDialogAction("سنجش پینگ همه مسیرها", "PING") {
                        showTools = false
                        onAction(MainAction.TestRealAllServers)
                    }
                    StudioDialogAction("مرتب‌سازی بر اساس پینگ", "SORT") {
                        showTools = false
                        onAction(MainAction.SortByTestResults)
                    }
                    StudioDialogAction("حذف مسیرهای تکراری", "DEDUP") {
                        showTools = false
                        onAction(MainAction.RemoveDuplicateServers)
                    }
                    StudioDialogAction("حذف مسیرهای نامعتبر", "CLEAN") {
                        showTools = false
                        onAction(MainAction.RemoveInvalidServers)
                    }
                    StudioDialogAction("حذف همه مسیرهای این مجموعه", "DELETE", destructive = true) {
                        showTools = false
                        showRemoveAllConfirm = true
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTools = false }) { Text("بستن", color = MoghimiStudio.muted) } }
        )
    }

    if (showRemoveAllConfirm) {
        AlertDialog(
            onDismissRequest = { showRemoveAllConfirm = false },
            containerColor = MoghimiStudio.panel,
            title = { Text("پاک‌سازی مجموعه", color = MoghimiStudio.text, fontWeight = FontWeight.Black) },
            text = { Text("تمام مسیرهای قابل مشاهده در این مجموعه حذف شوند؟", color = MoghimiStudio.muted) },
            confirmButton = {
                TextButton(onClick = {
                    onAction(MainAction.RemoveAllServers)
                    showRemoveAllConfirm = false
                }) { Text("حذف همه", color = MoghimiStudio.red) }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveAllConfirm = false }) {
                    Text("انصراف", color = MoghimiStudio.muted)
                }
            }
        )
    }

    actionTarget?.let { route ->
        AlertDialog(
            onDismissRequest = { actionTarget = null },
            containerColor = MoghimiStudio.panel,
            title = { Text(route.profile.remarks.ifBlank { "مسیر انتخاب‌شده" }, color = MoghimiStudio.text, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    StudioDialogAction("انتخاب این مسیر", "USE") {
                        actionTarget = null
                        onAction(MainAction.SelectServer(route.guid))
                    }
                    StudioDialogAction("ویرایش مشخصات مسیر", "EDIT") {
                        actionTarget = null
                        onAction(MainAction.EditServer(route.guid, route.profile))
                    }
                    if (!isCloudGroup) {
                        StudioDialogAction("کپی لینک اتصال", "COPY") {
                            actionTarget = null
                            onAction(MainAction.ShareClipboard(route.guid))
                        }
                        StudioDialogAction("نمایش کد QR", "QR") {
                            actionTarget = null
                            onAction(MainAction.ShareQRCode(route.guid))
                        }
                        StudioDialogAction("کپی اطلاعات کامل", "FULL") {
                            actionTarget = null
                            onAction(MainAction.ShareFullContent(route.guid))
                        }
                    }
                    StudioDialogAction("حذف مسیر", "DELETE", destructive = true) {
                        actionTarget = null
                        removeTarget = route
                    }
                }
            },
            confirmButton = { TextButton(onClick = { actionTarget = null }) { Text("تمام", color = MoghimiStudio.muted) } }
        )
    }

    removeTarget?.let { route ->
        AlertDialog(
            onDismissRequest = { removeTarget = null },
            containerColor = MoghimiStudio.panel,
            title = { Text("حذف مسیر", color = MoghimiStudio.text, fontWeight = FontWeight.Black) },
            text = { Text("مسیر «" + route.profile.remarks + "» حذف شود؟", color = MoghimiStudio.muted) },
            confirmButton = {
                TextButton(onClick = {
                    onAction(MainAction.RemoveServer(route.guid))
                    removeTarget = null
                }) { Text("حذف", color = MoghimiStudio.red) }
            },
            dismissButton = { TextButton(onClick = { removeTarget = null }) { Text("انصراف", color = MoghimiStudio.muted) } }
        )
    }
}

@Composable
private fun MoghimiStudioRouteRow(
    route: ServersCache,
    index: Int,
    selected: Boolean,
    canShare: Boolean,
    onSelect: () -> Unit,
    onActions: () -> Unit
) {
    val ping = route.testDelayMillis
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onSelect),
        color = if (selected) Color(0xFF211F38) else MoghimiStudio.panel,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (selected) MoghimiStudio.violet.copy(alpha = 0.70f) else MoghimiStudio.strokeSoft
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(index.toString().padStart(2, '0'), color = MoghimiStudio.faint, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(5.dp))
                Box(
                    Modifier.size(8.dp).clip(CircleShape)
                        .background(if (selected) MoghimiStudio.violet else MoghimiStudio.stroke)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    route.profile.remarks.ifBlank { route.profile.server.orEmpty().ifBlank { "مسیر بدون نام" } },
                    color = MoghimiStudio.text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    route.profile.configType.name + "  •  " + route.profile.server.orEmpty(),
                    color = MoghimiStudio.muted,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    if (ping > 0) ping.toString() + " ms" else "—",
                    color = if (ping > 0) MoghimiStudio.mint else MoghimiStudio.faint,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black
                )
                Text(if (selected) "انتخاب‌شده" else "مسیر", color = MoghimiStudio.faint, fontSize = 8.sp)
            }
            Spacer(Modifier.width(7.dp))
            Box {
                var menu by remember { mutableStateOf(false) }
                Text(
                    "•••",
                    modifier = Modifier.clip(CircleShape).clickable { menu = true }.padding(9.dp),
                    color = MoghimiStudio.muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("مدیریت مسیر") },
                        onClick = {
                            menu = false
                            onActions()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (canShare) "اشتراک‌گذاری" else "اطلاعات مسیر") },
                        onClick = {
                            menu = false
                            onActions()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioActionPill(
    modifier: Modifier,
    title: String,
    onClick: () -> Unit,
    strong: Boolean = false
) {
    Surface(
        modifier = modifier.height(45.dp).clickable(role = Role.Button, onClick = onClick),
        color = if (strong) MoghimiStudio.violet else MoghimiStudio.panelHigh,
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (strong) MoghimiStudio.violet else MoghimiStudio.stroke
        )
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(title, color = if (strong) Color(0xFF171322) else MoghimiStudio.text, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun StudioDialogAction(
    label: String,
    code: String,
    destructive: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick),
        color = if (destructive) Color(0xFF33202B) else MoghimiStudio.panelHigh,
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (destructive) MoghimiStudio.red.copy(alpha = 0.55f) else MoghimiStudio.strokeSoft
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, modifier = Modifier.weight(1f), color = if (destructive) MoghimiStudio.red else MoghimiStudio.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text(code, color = if (destructive) MoghimiStudio.red else MoghimiStudio.violet, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        }
    }
}

@Composable
private fun MoghimiStudioControl(onNavigate: (MainDestination) -> Unit) {
    val entries = listOf(
        Triple("تنظیمات برنامه", "زبان، ظاهر، رفتار و تنظیمات عمومی", MainDestination.Settings),
        Triple("اشتراک‌ها", "مدیریت منابع و آدرس‌های اشتراک", MainDestination.Subscriptions),
        Triple("مسیریابی پیشرفته", "قوانین و مسیرهای ترافیک", MainDestination.Routing),
        Triple("پراکسی برای برنامه‌ها", "انتخاب برنامه‌های عبوری از تونل", MainDestination.PerAppProxy),
        Triple("فایل‌ها و دارایی‌ها", "مدیریت فایل‌های کمکی برنامه", MainDestination.UserAssets),
        Triple("پشتیبان‌گیری و بازیابی", "انتقال یا بازیابی تنظیمات", MainDestination.BackupRestore),
        Triple("گزارش رویدادها", "بررسی خطاها و رخدادهای فنی", MainDestination.Logcat),
        Triple("بررسی به‌روزرسانی", "نسخه و وضعیت انتشار", MainDestination.CheckUpdate),
        Triple("درباره Moghimi", "اطلاعات نسخه و پروژه", MainDestination.About)
    )
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("SYSTEM CONSOLE  /  04", color = MoghimiStudio.violet, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.4.sp)
        Text("مرکز کنترل", color = MoghimiStudio.text, fontSize = 25.sp, fontWeight = FontWeight.Black, modifier = Modifier.semantics { heading() })
        Text("هر بخش از سیستم را از یک نقطه مدیریت کن.", color = MoghimiStudio.muted, fontSize = 10.sp)

        Column(
            modifier = Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MoghimiStudio.panel)
                .border(1.dp, MoghimiStudio.stroke, RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 5.dp)
        ) {
            entries.forEachIndexed { index, entry ->
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { onNavigate(entry.third) }
                            .padding(vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text((index + 1).toString().padStart(2, '0'), color = MoghimiStudio.violet, fontSize = 9.sp, fontWeight = FontWeight.Black)
                        Spacer(Modifier.width(13.dp))
                        Column(Modifier.weight(1f)) {
                            Text(entry.first, color = MoghimiStudio.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(entry.second, color = MoghimiStudio.faint, fontSize = 9.sp)
                        }
                        Text("↗", color = MoghimiStudio.blue, fontSize = 16.sp)
                    }
                    if (index != entries.lastIndex) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(MoghimiStudio.strokeSoft))
                    }
                }
            }
        }
        Text(
            "تنظیمات تخصصی همچنان از مسیر اصلی سیستم اجرا می‌شوند؛ موتور اتصال و مجوزهای اندروید در این بخش دست‌کاری نمی‌شوند.",
            color = MoghimiStudio.faint,
            fontSize = 9.sp,
            lineHeight = 15.sp
        )
        Spacer(Modifier.height(5.dp))
    }
}

@Composable
private fun MoghimiStudioHelp() {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Text("PROJECT CARE  /  05", color = MoghimiStudio.violet, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.4.sp)
        Text("پشتیبانی و ارتباط", color = MoghimiStudio.text, fontSize = 25.sp, fontWeight = FontWeight.Black, modifier = Modifier.semantics { heading() })
        Text("راهنما، ارتباط با تیم و حمایت از ادامه توسعه", color = MoghimiStudio.muted, fontSize = 10.sp)
        MoghimiSupportSettingsSection()
        Spacer(Modifier.height(5.dp))
    }
}
