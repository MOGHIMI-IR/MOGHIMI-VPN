package com.v2ray.ang.ui.main

import android.content.Intent
import androidx.activity.compose.BackHandler
import android.net.Uri
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import com.v2ray.ang.R
import com.v2ray.ang.MoghimiLicenseManager
import com.v2ray.ang.MoghimiLicenseUiState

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
    var showStartupOverlay by remember { mutableIntStateOf(1) }
    val context = LocalContext.current
    val license by com.v2ray.ang.MoghimiLicenseManager.state.collectAsStateWithLifecycle()

    BackHandler(enabled = selectedTab == 1) { selectedTab = 0 }

    LaunchedEffect(Unit) {
        coroutineScope {
            val releaseCheck = async(kotlinx.coroutines.Dispatchers.IO) {
                runCatching { com.v2ray.ang.MoghimiLicenseManager.checkForUpdate(context) }
            }
            val statusCheck = async(kotlinx.coroutines.Dispatchers.IO) {
                runCatching { com.v2ray.ang.MoghimiLicenseManager.refreshStatus(context) }
            }
            // Show the branded entry transition briefly, while network checks continue
            // in parallel. Slow servers never hold the user behind a long splash.
            kotlinx.coroutines.delay(650L)
            showStartupOverlay = 0
            releaseCheck.await()
            statusCheck.await()
            startupChecksComplete = 1
        }
    }
    LaunchedEffect(startupChecksComplete, license.isRegistered) {
        // Do not route to profile from the default, unverified StateFlow value.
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
        // Sync again after connectivity returns. Never erase a cached server list
        // while the status endpoint is unreachable.
        if (license.isRegistered && license.networkAvailable &&
            (license.error == null || (!license.accessAllowed && license.isServerVerified))) {
            onCloudSyncClick()
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(60_000L)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    com.v2ray.ang.MoghimiLicenseManager.refreshStatus(context)
                }
            }
        }
    }

    androidx.compose.runtime.CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (license.isLoading || startupChecksComplete == 0) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFFA98BFF),
                    trackColor = Color(0xFF24213D)
                )
            }
            Crossfade(
                targetState = selectedTab,
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "moghimi-main-tabs"
            ) { page ->
                when (page) {
                    0 -> MoghimiConnectionPage(
                        mainViewModel = mainViewModel,
                        smartConnectEnabled = smartConnectMode == 1,
                        smartSearching = smartSearching,
                        onSmartConnectChange = { smartConnectMode = if (it) 1 else 0 },
                        onConnectClick = {
                            if (startupChecksComplete == 0) {
                                // Preserve the first tap; replay once the initial account check finishes.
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
                                    .background(Color(0xFF080B16))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "انتخاب دستی مسیر",
                                            color = Color(0xFFF3F2FF),
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            "فهرست کانفیگ‌ها فقط در این حالت نمایش داده می‌شود",
                                            color = Color(0xFF9AA9C5),
                                            fontSize = 12.sp
                                        )
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(13.dp))
                                            .clickable { selectedTab = 0 },
                                        shape = RoundedCornerShape(13.dp),
                                        color = Color(0xFF1A2440),
                                        border = androidx.compose.foundation.BorderStroke(
                                            1.dp, Color(0xFF9B82FF).copy(alpha = 0.45f)
                                        )
                                    ) {
                                        Text(
                                            "بازگشت به اتصال",
                                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 15.dp),
                                            color = Color(0xFFD8CCFF),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    MainScreen(
                                        mainViewModel = mainViewModel,
                                        onCloudSyncClick = onCloudSyncClick,
                                        onAction = onAction,
                                        onNavigate = onNavigate,
                                        showConnectionBar = false
                                    )
                                }
                            }
                        } else {
                            MoghimiLockedConfigsPage(onProfileClick = { selectedTab = 2 })
                        }
                    }
                    2 -> MoghimiProfilePage()
                    else -> MoghimiSettingsPage(onNavigate = onNavigate)
                }
            }

            // Support is available only from Settings; no startup donation modal.
            MoghimiForcedUpdateDialog()

            MoghimiBottomDock(
                selectedTab = selectedTab,
                onSelect = { selectedTab = it }
            )
        }
        if (showStartupOverlay == 1) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF090D20), Color(0xFF171431), Color(0xFF24164B))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(R.drawable.moghimi_logo),
                        contentDescription = "Moghimi V2Ray",
                        modifier = Modifier
                            .size(82.dp)
                            .clip(CircleShape)
                    )
                    Spacer(Modifier.height(18.dp))
                    Text(
                        "Moghimi V2Ray",
                        color = Color(0xFFF2EEFF),
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "در حال آماده‌سازی اتصال امن",
                        color = Color(0xFFBFB3ED),
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(18.dp))
                    LinearProgressIndicator(
                        modifier = Modifier.width(148.dp),
                        color = Color(0xFFB18CFF),
                        trackColor = Color(0xFF3A315D)
                    )
                }
            }
        }
    }
}

@Composable
private fun MoghimiBottomDock(
    selectedTab: Int,
    onSelect: (Int) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 7.dp),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(
            1.dp, Color(0xFF9BACD2).copy(alpha = 0.18f)
        ),
        shadowElevation = 16.dp
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xF01B2540),
                            Color(0xF0111A2E),
                            Color(0xF018203B)
                        )
                    )
                )
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            MoghimiDockItem(
                modifier = Modifier.weight(1f),
                selected = selectedTab == 0 || selectedTab == 1,
                title = "اتصال",
                icon = R.drawable.ic_moghimi_tab_connect,
                onClick = { onSelect(0) }
            )
            MoghimiDockItem(
                modifier = Modifier.weight(1f),
                selected = selectedTab == 2,
                title = "حساب",
                icon = R.drawable.ic_moghimi_tab_profile,
                onClick = { onSelect(2) }
            )
            MoghimiDockItem(
                modifier = Modifier.weight(1f),
                selected = selectedTab == 3,
                title = "تنظیمات",
                icon = R.drawable.ic_moghimi_tab_settings,
                onClick = { onSelect(3) }
            )
        }
    }
}

@Composable
private fun MoghimiDockItem(
    modifier: Modifier,
    selected: Boolean,
    title: String,
    icon: Int,
    onClick: () -> Unit
) {
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 0.94f,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "moghimi-dock-scale-" + title
    )
    val tint by animateColorAsState(
        targetValue = if (selected) Color(0xFF8BF0E5) else Color(0xFF8998B5),
        animationSpec = tween(220),
        label = "moghimi-dock-tint-" + title
    )
    Surface(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(17.dp))
            .clickable(onClick = onClick),
        color = if (selected) Color(0xFF273653) else Color.Transparent,
        shape = RoundedCornerShape(17.dp),
        border = if (selected) androidx.compose.foundation.BorderStroke(
            1.dp, Color(0xFF79E8DF).copy(alpha = 0.26f)
        ) else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = title,
                tint = tint,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
            )
            Text(
                title,
                color = if (selected) Color(0xFFBDF8F0) else Color(0xFF95A4C0),
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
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
    val allServerGroupFlow = remember(mainViewModel) {
        mainViewModel.serverGroupState("")
    }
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
            // A stalled/failed start must return to the ready state instead of
            // leaving an endless connecting animation on screen.
            kotlinx.coroutines.delay(30_000L)
            serviceStarting = false
        }
    }
    val accent = when {
        running -> Color(0xFF5BE7C4)
        connecting -> Color(0xFFFFD56D)
        else -> Color(0xFFA98BFF)
    }
    val measuredPingMillis = (uiState.status as? MainStatus.ConnectionTest)?.result?.delayMillis
    val pingStatusText = when {
        !running || selectedServer == null -> "—"
        uiState.isTesting -> "در حال سنجش"
        measuredPingMillis == null -> "برای سنجش لمس کن"
        measuredPingMillis >= 0L -> "$measuredPingMillis ms"
        else -> "ناموفق"
    }

    // Keep the existing real-ping path. The probe is delayed until the tunnel is up,
    // and is never placed on the critical path of connection establishment.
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
            .background(Color(0xFF080B16))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 15.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "MOGHIMI  /  ROUTE ENGINE",
                    color = Color(0xFF70E8DE),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp
                )
                Text(
                    "مرکز اتصال",
                    color = Color(0xFFF4F2FF),
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    "یک لمس تا بهترین مسیر",
                    color = Color(0xFF9CAAC5),
                    fontSize = 14.sp
                )
            }
            Surface(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onCloudSyncClick),
                shape = CircleShape,
                color = Color(0xFF151D34),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp, Color(0xFF6FE6DA).copy(alpha = 0.35f)
                )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_cloud_download_24dp),
                        contentDescription = "همگام‌سازی کانفیگ‌ها",
                        tint = Color(0xFF73E9DD),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(17.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF11182B),
            border = androidx.compose.foundation.BorderStroke(
                1.dp, Color.White.copy(alpha = 0.075f)
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        when {
                            running -> "TUNNEL  /  ONLINE"
                            smartSearching -> "ROUTE SCAN  /  RUNNING"
                            connecting -> "TUNNEL  /  STARTING"
                            else -> "TUNNEL  /  STANDBY"
                        },
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.1.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        when {
                            running -> "تونل امن برقرار است"
                            smartSearching -> "در حال ارزیابی مسیرهای در دسترس"
                            connecting -> "در حال برقراری تونل امن"
                            else -> "موتور اتصال آماده است"
                        },
                        color = Color(0xFFE7E9F5),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = accent.copy(alpha = 0.11f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp, accent.copy(alpha = 0.38f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                        Text(
                            when {
                                running -> "متصل"
                                connecting -> "در حال اتصال"
                                else -> "آماده"
                            },
                            color = accent,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        MoghimiRouteModeSelector(
            smartSelected = smartConnectEnabled,
            onSmartClick = { onSmartConnectChange(true) },
            onManualClick = {
                onSmartConnectChange(false)
                onConfigsClick()
            }
        )

        Spacer(Modifier.height(3.dp))

        MoghimiConnectionOrb(
            connected = running,
            connecting = connecting,
            onClick = {
                if (!running && !smartConnectEnabled && selectedServer == null) {
                    onConfigsClick()
                } else {
                    if (!running && !smartConnectEnabled) serviceStarting = true
                    onConnectClick()
                }
            }
        )

        Text(
            text = when {
                running -> "اتصال شما برقرار است"
                smartSearching -> "در حال جست‌وجوی بهترین مسیر"
                connecting -> "در حال برقراری تونل امن"
                else -> "برای شروع، هسته اتصال را لمس کن"
            },
            color = if (smartSearching) Color(0xFFFFD56D) else Color(0xFFF5F2FF),
            fontSize = 17.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = when {
                running -> "برای پایان ارتباط، دکمه مرکزی را لمس کن"
                smartSearching -> "سرورها در حال سنجش و مقایسه هستند"
                connecting -> "موتور اتصال در حال آماده‌سازی مسیر است"
                smartConnectEnabled -> "مناسب‌ترین کانفیگ به‌صورت خودکار انتخاب می‌شود"
                else -> "ابتدا کانفیگ دلخواهت را از فهرست دستی انتخاب کن"
            },
            color = if (smartSearching) Color(0xFFFFD56D) else Color(0xFF9BA9C4),
            fontSize = 14.sp
        )

        Spacer(Modifier.height(20.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF11182B),
            border = androidx.compose.foundation.BorderStroke(
                1.dp, Color.White.copy(alpha = 0.075f)
            )
        ) {
            Column(Modifier.padding(17.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "ACTIVE ROUTE",
                            color = Color(0xFF72E6DB),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.2.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "مسیر انتخاب‌شده",
                            color = Color(0xFF9BA9C4),
                            fontSize = 14.sp
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(30.dp),
                        color = if (smartConnectEnabled) Color(0xFF29204A) else Color(0xFF15343B)
                    ) {
                        Text(
                            if (smartConnectEnabled) "هوشمند" else "دستی",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            color = if (smartConnectEnabled) Color(0xFFD7C8FF) else Color(0xFF77E9DF),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.height(9.dp))
                Text(
                    selectedServer?.remarks
                        ?: if (smartConnectEnabled) "بهترین مسیر پس از سنجش انتخاب می‌شود"
                        else "هنوز کانفیگ دستی انتخاب نشده",
                    color = Color(0xFFF0EEFF),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    selectedServer?.typeDescription ?: "پروتکل و سرور پس از انتخاب نمایش داده می‌شود",
                    color = Color(0xFF98A7C2),
                    fontSize = 12.sp
                )

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF0B1020))
                        .padding(horizontal = 13.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "REAL PING",
                            color = Color(0xFF7F8DAA),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            pingStatusText,
                            color = when {
                                measuredPingMillis != null && measuredPingMillis >= 0L -> Color(0xFF5BE7C4)
                                uiState.isTesting -> Color(0xFFFFD56D)
                                else -> Color(0xFFADB8CC)
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = running && !uiState.isTesting) {
                                    mainViewModel.testCurrentServerRealPing()
                                }
                                .padding(vertical = 3.dp)
                        )
                    }
                    Text(
                        if (running) "TUNNEL ACTIVE" else "WAITING FOR ROUTE",
                        color = if (running) Color(0xFF5BE7C4) else Color(0xFF7F8DAA),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(13.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Button(
                        onClick = {
                            onSmartConnectChange(false)
                            onConfigsClick()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF242044),
                            contentColor = Color(0xFFE1D7FF)
                        )
                    ) {
                        Text("انتخاب دستی", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onCloudSyncClick,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF17383B),
                            contentColor = Color(0xFF8CF0E5)
                        )
                    ) {
                        Text("همگام‌سازی", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        MoghimiQuotaDock(
            license = license,
            onAccountClick = onAccountClick
        )

        Spacer(Modifier.height(13.dp))
        Text(
            "MOGHIMI NETWORK  /  SECURE BY DESIGN",
            color = Color(0xFF586681),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.1.sp
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun MoghimiRouteModeSelector(
    smartSelected: Boolean,
    onSmartClick: () -> Unit,
    onManualClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0D1528),
        border = androidx.compose.foundation.BorderStroke(
            1.dp, Color(0xFF9BACD2).copy(alpha = 0.18f)
        ),
        shadowElevation = 12.dp
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF17243D), Color(0xFF11182C), Color(0xFF1A1D38))
                    )
                )
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            MoghimiRouteModeSegment(
                modifier = Modifier.weight(1f),
                selected = smartSelected,
                glyph = "✦",
                title = "اتصال هوشمند",
                subtitle = "بهترین مسیر با پینگ واقعی",
                english = "SMART ROUTE",
                onClick = onSmartClick
            )
            MoghimiRouteModeSegment(
                modifier = Modifier.weight(1f),
                selected = !smartSelected,
                glyph = "⌘",
                title = "انتخاب دستی",
                subtitle = "فهرست کانفیگ‌ها",
                english = "MANUAL ROUTE",
                onClick = onManualClick
            )
        }
    }
}

@Composable
private fun MoghimiRouteModeSegment(
    modifier: Modifier,
    selected: Boolean,
    glyph: String,
    title: String,
    subtitle: String,
    english: String,
    onClick: () -> Unit
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (selected) Color(0xFF33295B) else Color(0xFF0F182B),
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "route-mode-background-" + english
    )
    val glowScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.985f,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "route-mode-scale-" + english
    )
    Surface(
        modifier = modifier
            .height(77.dp)
            .graphicsLayer {
                scaleX = glowScale
                scaleY = glowScale
                cameraDistance = 18f * density
            }
            .clip(RoundedCornerShape(17.dp))
            .clickable(onClick = onClick),
        color = backgroundColor,
        shape = RoundedCornerShape(17.dp),
        border = if (selected) androidx.compose.foundation.BorderStroke(
            1.dp, Color(0xFFB7A1FF).copy(alpha = 0.52f)
        ) else androidx.compose.foundation.BorderStroke(
            1.dp, Color.White.copy(alpha = 0.045f)
        ),
        shadowElevation = if (selected) 8.dp else 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (selected) {
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF44326F).copy(alpha = 0.56f),
                                Color(0xFF233B4B).copy(alpha = 0.44f)
                            )
                        )
                    } else {
                        Brush.linearGradient(
                            listOf(Color(0xFF11192C), Color(0xFF0F182A))
                        )
                    }
                )
                .padding(horizontal = 11.dp, vertical = 10.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        glyph,
                        color = if (selected) Color(0xFFBFAAFF) else Color(0xFF78E8DF),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        english,
                        color = if (selected) Color(0xFFD8CCFF) else Color(0xFF7BE8DE),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.7.sp
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    title,
                    color = Color(0xFFF2F0FF),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    subtitle,
                    color = Color(0xFFA8B5D0),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun MoghimiQuotaDock(
    license: MoghimiLicenseUiState,
    onAccountClick: () -> Unit
) {
    val freeLimit = license.freeLimitBytes.coerceAtLeast(1L)
    val freeUsed = license.freeUsedBytes.coerceAtLeast(0L)
    val freeProgress = (freeUsed.toDouble() / freeLimit.toDouble())
        .toFloat().coerceIn(0f, 1f)
    val accountStatus = when {
        !license.isRegistered -> "حساب ثبت نشده"
        !license.networkAvailable -> "نمایش اطلاعات ذخیره‌شده"
        license.error != null -> "وضعیت نامشخص"
        license.isLoading && !license.isServerVerified -> "در حال بررسی حساب"
        license.accessAllowed -> "اشتراک فعال"
        else -> "نیازمند تمدید"
    }
    val statusColor = when {
        !license.isRegistered -> Color(0xFFA9B6CE)
        !license.networkAvailable || license.error != null -> Color(0xFFFFD16E)
        license.accessAllowed -> Color(0xFF66E6C1)
        else -> Color(0xFFFF8B9A)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                rotationX = 2.2f
                cameraDistance = 20f * density
            }
            .shadow(22.dp, RoundedCornerShape(27.dp)),
        shape = RoundedCornerShape(27.dp),
        color = Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(
            1.dp, Color(0xFF9C8CDA).copy(alpha = 0.26f)
        )
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF242044),
                            Color(0xFF17253C),
                            Color(0xFF101A2D)
                        )
                    )
                )
                .padding(17.dp)
        ) {
            Canvas(Modifier.matchParentSize()) {
                val glowCenter = Offset(size.width * 0.08f, size.height * 0.08f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF77E9DF).copy(alpha = 0.15f),
                            Color.Transparent
                        ),
                        center = glowCenter,
                        radius = size.minDimension * 0.9f
                    ),
                    radius = size.minDimension * 0.9f,
                    center = glowCenter
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.035f),
                    radius = size.minDimension * 0.42f,
                    center = Offset(size.width * 0.98f, size.height * 0.02f),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "ACCOUNT  /  DATA CORE",
                            color = Color(0xFF80E9E0),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.15.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (license.isRegistered) "@" + license.username else "حساب دستگاه",
                            color = Color(0xFFF3F1FF),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(30.dp),
                        color = statusColor.copy(alpha = 0.13f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp, statusColor.copy(alpha = 0.32f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                Modifier.size(6.dp).clip(CircleShape).background(statusColor)
                            )
                            Text(
                                accountStatus,
                                color = statusColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(15.dp)
                ) {
                    MoghimiQuotaRing(
                        progress = if (license.isRegistered) freeProgress else 0f,
                        accent = if (license.isRegistered) Color(0xFF72E9DE) else Color(0xFF8794AE),
                        centerLabel = if (license.isRegistered) {
                            (freeProgress * 100f).toInt().toString() + "%"
                        } else {
                            "—"
                        }
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(
                            if (license.isRegistered) {
                                MoghimiLicenseManager.formatBytes(license.totalRemainingBytes)
                            } else {
                                "ورود به حساب"
                            },
                            color = Color(0xFFF3F2FF),
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            if (license.isRegistered) "حجم باقی‌مانده‌ی قابل استفاده" else {
                                "برای مشاهده و مدیریت سهمیه وارد پروفایل شو"
                            },
                            color = Color(0xFFAAB8D0),
                            fontSize = 11.sp,
                            lineHeight = 17.sp
                        )
                        if (license.isRegistered) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MoghimiQuotaMetric(
                                    modifier = Modifier.weight(1f),
                                    label = "رایگان",
                                    value = MoghimiLicenseManager.formatBytes(
                                        license.freeRemainingBytes
                                    ),
                                    accent = Color(0xFF77E8DE)
                                )
                                MoghimiQuotaMetric(
                                    modifier = Modifier.weight(1f),
                                    label = "خریداری‌شده",
                                    value = MoghimiLicenseManager.formatBytes(
                                        license.paidRemainingBytes
                                    ),
                                    accent = Color(0xFFB9A4FF)
                                )
                            }
                        } else {
                            Text(
                                "ثبت حساب و بازیابی دستگاه",
                                color = Color(0xFFBBAAFF),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (license.isRegistered) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "مصرف سهمیه رایگان",
                            color = Color(0xFFAEBBD2),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            MoghimiLicenseManager.formatBytes(freeUsed) + " / " +
                                MoghimiLicenseManager.formatBytes(license.freeLimitBytes),
                            color = Color(0xFFE6EAF7),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(freeProgress)
                                .height(5.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF72E9DE), Color(0xFFB49CFF))
                                    )
                                )
                        )
                    }
                    if (!license.networkAvailable || license.error != null) {
                        Spacer(Modifier.height(7.dp))
                        Text(
                            "مقادیر آخرین همگام‌سازی نمایش داده می‌شوند؛ پس از اتصال، وضعیت تازه می‌شود.",
                            color = Color(0xFFFFD37B),
                            fontSize = 10.sp,
                            lineHeight = 15.sp
                        )
                    }
                }

                Spacer(Modifier.height(15.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(15.dp))
                        .background(Color(0xFF090F20).copy(alpha = 0.72f))
                        .clickable(onClick = onAccountClick)
                        .padding(horizontal = 13.dp, vertical = 17.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (license.isRegistered) "مدیریت حساب، بسته‌ها و فعال‌سازی" else "ثبت یا بازیابی حساب",
                        modifier = Modifier.weight(1f),
                        color = Color(0xFFE8E3FF),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "مشاهده  ←",
                        color = Color(0xFF83EADF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun MoghimiQuotaMetric(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    accent: Color
) {
    Surface(
        modifier = modifier,
        color = Color(0xFF0B1324).copy(alpha = 0.74f),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp, accent.copy(alpha = 0.19f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                label,
                color = accent,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                value,
                color = Color(0xFFE9EDF9),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MoghimiQuotaRing(
    progress: Float,
    accent: Color,
    centerLabel: String
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(650, easing = FastOutSlowInEasing),
        label = "moghimi-quota-progress"
    )
    Box(
        modifier = Modifier.size(82.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val strokeWidth = 7.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(inset, inset)
            drawCircle(
                color = Color.White.copy(alpha = 0.10f),
                radius = (size.minDimension - strokeWidth) / 2f,
                style = Stroke(strokeWidth)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(accent, Color(0xFFB49CFF), accent)
                ),
                startAngle = -90f,
                sweepAngle = animatedProgress * 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(strokeWidth, cap = StrokeCap.Round)
            )
            drawCircle(
                color = accent.copy(alpha = 0.08f),
                radius = size.minDimension * 0.34f
            )
        }
        Text(
            centerLabel,
            color = Color(0xFFF3F1FF),
            fontSize = 15.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun MoghimiConnectionOrb(
    connected: Boolean,
    connecting: Boolean,
    onClick: () -> Unit
) {
    val targetAccent = when {
        connected -> Color(0xFF5BE7C4)
        connecting -> Color(0xFFFFD56D)
        else -> Color(0xFFA98BFF)
    }
    val accent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(520, easing = FastOutSlowInEasing),
        label = "moghimi-core-accent"
    )
    val orbScale by animateFloatAsState(
        targetValue = if (connected) 1.025f else 1f,
        animationSpec = tween(620, easing = FastOutSlowInEasing),
        label = "moghimi-core-scale"
    )

    Box(
        modifier = Modifier
            .size(282.dp)
            .graphicsLayer {
                scaleX = orbScale
                scaleY = orbScale
                // Restrained perspective adds physical depth without a heavy 3D runtime.
                rotationX = 8.0f
                rotationY = -3.2f
                cameraDistance = 15f * density
            },
        contentAlignment = Alignment.Center
    ) {
        if (connecting || connected) {
            MoghimiOrbAnimatedRings(
                connected = connected,
                accent = accent
            )
        } else {
            MoghimiOrbIdleRings(accent = accent)
        }

        Column(
            modifier = Modifier
                .size(164.dp)
                .shadow(30.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = when {
                            connected -> listOf(Color(0xFF2C766A), Color(0xFF17384A), Color(0xFF0D1528))
                            connecting -> listOf(Color(0xFF75602B), Color(0xFF302B46), Color(0xFF10172B))
                            else -> listOf(Color(0xFF5A448B), Color(0xFF292C52), Color(0xFF0D1528))
                        }
                    )
                )
                .drawBehind {
                    // Layered specular light and a lower reflected shadow make the
                    // center read like a glass-and-metal lens rather than a flat disc.
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.28f),
                                Color(0xFFB5A2FF).copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.29f, size.height * 0.19f),
                            radius = size.width * 0.72f
                        ),
                        topLeft = Offset(size.width * 0.10f, size.height * 0.04f),
                        size = Size(size.width * 0.62f, size.height * 0.35f)
                    )
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF050A17).copy(alpha = 0.32f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.72f, size.height * 0.88f),
                            radius = size.width * 0.55f
                        ),
                        topLeft = Offset(size.width * 0.28f, size.height * 0.65f),
                        size = Size(size.width * 0.68f, size.height * 0.31f)
                    )
                    drawArc(
                        color = Color.White.copy(alpha = 0.10f),
                        startAngle = 198f,
                        sweepAngle = 112f,
                        useCenter = false,
                        topLeft = Offset(size.width * 0.11f, size.height * 0.11f),
                        size = Size(size.width * 0.78f, size.height * 0.78f),
                        style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                .border(1.7.dp, accent.copy(alpha = 0.92f), CircleShape)
                .clickable(
                    enabled = !connecting,
                    onClick = onClick,
                    role = Role.Button
                )
                .semantics {
                    contentDescription = if (connected) "قطع اتصال وی‌پی‌ان" else "اتصال وی‌پی‌ان"
                    role = Role.Button
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (connecting) {
                MoghimiConnectingMark()
            } else {
                Text(
                    text = if (connected) "Ⅱ" else "⟶",
                    color = Color.White,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Light
                )
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = when {
                    connecting -> "در حال اتصال"
                    connected -> "قطع اتصال"
                    else -> "اتصال"
                },
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = when {
                    connected -> "ONLINE"
                    connecting -> "CONNECTING"
                    else -> "READY"
                },
                color = accent,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.8.sp
            )
        }
    }
}

@Composable
private fun MoghimiConnectingMark() {
    val transition = rememberInfiniteTransition(label = "moghimi-connecting-mark")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "connecting-mark-rotation"
    )
    Text(
        "⟳",
        color = Color.White,
        fontSize = 42.sp,
        fontWeight = FontWeight.Light,
        modifier = Modifier.graphicsLayer { rotationZ = rotation }
    )
}

@Composable
private fun MoghimiOrbAnimatedRings(
    connected: Boolean,
    accent: Color
) {
    val transition = rememberInfiniteTransition(label = "moghimi-route-motion")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (connected) 18_000 else 2_400,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "route-orbit-angle"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (connected) 2_900 else 720,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "route-energy-pulse"
    )
    val secondary = Color(0xFF69C9FF)

    Canvas(Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.405f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = if (connected) 0.19f else 0.25f), Color.Transparent),
                center = center,
                radius = radius * 1.45f
            ),
            radius = radius * 1.45f,
            center = center
        )
        drawCircle(
            color = accent.copy(alpha = 0.18f),
            radius = radius * pulse,
            center = center,
            style = Stroke(width = 1.8.dp.toPx())
        )
        drawCircle(
            color = secondary.copy(alpha = 0.17f),
            radius = radius * 0.82f,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.055f),
            radius = radius * 1.14f,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )
        rotate(rotation, pivot = center) {
            drawArc(
                color = accent.copy(alpha = 0.98f),
                startAngle = 198f,
                sweepAngle = if (connected) 74f else 112f,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
            )
            drawCircle(
                color = Color.White,
                radius = 3.2.dp.toPx(),
                center = Offset(center.x, center.y - radius)
            )
        }
        rotate(-rotation * 0.58f, pivot = center) {
            drawArc(
                color = secondary.copy(alpha = 0.92f),
                startAngle = 18f,
                sweepAngle = 54f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.78f, center.y - radius * 0.78f),
                size = Size(radius * 1.56f, radius * 1.56f),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        // Two independently orbiting signal nodes add motion depth without
        // introducing additional scene objects or a heavy 3D renderer.
        val orbitA = rotation * 0.0174533f + 0.55f
        val nodeA = Offset(
            center.x + kotlin.math.cos(orbitA) * radius * 1.12f,
            center.y + kotlin.math.sin(orbitA) * radius * 0.78f
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(accent.copy(alpha = 0.50f), Color.Transparent),
                center = nodeA,
                radius = 15.dp.toPx()
            ),
            radius = 15.dp.toPx(),
            center = nodeA
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.96f),
            radius = 2.4.dp.toPx(),
            center = nodeA
        )
        val orbitB = -rotation * 0.0105f + 2.4f
        val nodeB = Offset(
            center.x + kotlin.math.cos(orbitB) * radius * 0.86f,
            center.y + kotlin.math.sin(orbitB) * radius * 0.62f
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(secondary.copy(alpha = 0.42f), Color.Transparent),
                center = nodeB,
                radius = 11.dp.toPx()
            ),
            radius = 11.dp.toPx(),
            center = nodeB
        )
        drawCircle(
            color = secondary,
            radius = 1.9.dp.toPx(),
            center = nodeB
        )
    }
}

@Composable
private fun MoghimiOrbIdleRings(accent: Color) {
    Canvas(Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.405f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.17f), Color.Transparent),
                center = center,
                radius = radius * 1.45f
            ),
            radius = radius * 1.45f,
            center = center
        )
        drawCircle(
            color = accent.copy(alpha = 0.24f),
            radius = radius,
            center = center,
            style = Stroke(width = 1.8.dp.toPx())
        )
        drawCircle(
            color = Color(0xFF69C9FF).copy(alpha = 0.17f),
            radius = radius * 0.82f,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )
        drawArc(
            color = accent.copy(alpha = 0.78f),
            startAngle = 202f,
            sweepAngle = 72f,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
        )
        drawArc(
            color = Color(0xFF69C9FF).copy(alpha = 0.72f),
            startAngle = 22f,
            sweepAngle = 45f,
            useCenter = false,
            topLeft = Offset(center.x - radius * 0.78f, center.y - radius * 0.78f),
            size = Size(radius * 1.56f, radius * 1.56f),
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

private data class MoghimiSettingShortcut(
    val title: String,
    val summary: String,
    val destination: MainDestination
)

@Composable
private fun MoghimiSettingsPage(
    onNavigate: (MainDestination) -> Unit
) {
    val context = LocalContext.current
    val shortcuts = listOf(
        MoghimiSettingShortcut("تنظیمات برنامه", "ظاهر، زبان و رفتار برنامه", MainDestination.Settings),
        MoghimiSettingShortcut("اشتراک‌ها", "مدیریت و به‌روزرسانی اشتراک‌ها", MainDestination.Subscriptions),
        MoghimiSettingShortcut("مسیریابی", "قوانین عبور ترافیک", MainDestination.Routing),
        MoghimiSettingShortcut("پروکسی برنامه‌ها", "انتخاب برنامه‌های عبوری از تونل", MainDestination.PerAppProxy),
        MoghimiSettingShortcut("پشتیبان‌گیری و بازیابی", "ذخیره یا بازگرداندن اطلاعات", MainDestination.BackupRestore),
        MoghimiSettingShortcut("گزارش اتصال", "بررسی رخدادها و خطاهای برنامه", MainDestination.Logcat),
        MoghimiSettingShortcut("بررسی به‌روزرسانی", "مشاهدهٔ نسخه‌های جدید", MainDestination.CheckUpdate),
        MoghimiSettingShortcut("دربارهٔ برنامه", "اطلاعات مقیمیv2ray و مجوزها", MainDestination.About)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp)
    ) {
        Text(
            text = "تنظیمات",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "مدیریت بخش‌های مختلف مقیمیv2ray",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 18.dp)
        )

        shortcuts.forEachIndexed { index, item ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clickable { onNavigate(item.destination) },
                shape = RoundedCornerShape(19.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(43.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = if (index % 2 == 0) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                        }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(
                                    if (index % 2 == 0) R.drawable.ic_moghimi_tab_settings
                                    else R.drawable.ic_moghimi_tab_configs
                                ),
                                contentDescription = null,
                                tint = if (index % 2 == 0) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.secondary
                                },
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 13.dp)
                    ) {
                        Text(
                            text = item.title,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = item.summary,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                    Text(
                        text = "‹",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 25.sp
                    )
                 }
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 10.dp)
                .clickable {
                    runCatching {
                        context.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://t.me/Moghimi_v2ray")
                            )
                        )
                    }
                },
            shape = RoundedCornerShape(19.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 15.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(43.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "✈",
                            color = MaterialTheme.colorScheme.secondary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 13.dp)
                ) {
                    Text(
                        text = "کانال تلگرام مقیمی",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "@Moghimi_v2ray",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
                Text(
                    text = "‹",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 25.sp
                )
            }
        }

        MoghimiSupportSettingsSection()
    }
}

@Composable
private fun MoghimiLockedConfigsPage(onProfileClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = androidx.compose.foundation.BorderStroke(
                1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("سهمیه به پایان رسیده", color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(10.dp))
                Text(
                    "برای جلوگیری از مصرف خارج از سهمیه، فهرست سرورها تا ثبت اشتراک فعال بارگذاری نمی‌شود.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(18.dp))
                Button(onClick = onProfileClick, modifier = Modifier.fillMaxWidth()) {
                    Text("مشاهده مصرف و خرید اشتراک")
                }
            }
        }
    }
}
