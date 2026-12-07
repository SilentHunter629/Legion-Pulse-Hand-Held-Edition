package com.silenthunter.legionpulsehandheld

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LegionPulseHandHeldApp()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegionPulseHandHeldApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val sentinelEngine = remember { SecuritySentinelEngine(context) }

    var themePreset by remember { mutableStateOf(ThemePreset.CYBER_DARK) }
    var detailLevel by remember { mutableStateOf(DetailLevel.NORMAL) }
    var selectedTab by remember { mutableStateOf(MainTab.OVERVIEW) }

    var hw by remember { mutableStateOf(HardwareScanner.scanDevice(context)) }
    var sec by remember { mutableStateOf(sentinelEngine.runAudit(hw, syncFeeds = false, demoMode = "live")) }
    var brain by remember { mutableStateOf(sentinelEngine.getBrain()) }

    var historyList by remember { mutableStateOf(loadScanHistory(context)) }
    var isScanningSec by remember { mutableStateOf(false) }
    var secDemoMode by remember { mutableStateOf("live") }
    var showChatSheet by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showDeadPixelTest by remember { mutableStateOf(false) }

    var chatMessages by remember {
        mutableStateOf(
            listOf(
                ChatMessage(
                    id = 1L,
                    isUser = false,
                    text = "Welcome to Silent Hunter Mobile (Legion Pulse - Hand Held Edition v1.00)! Ask me about your ${hw.marketingModel}'s battery, thermals, 120Hz gaming, storage, DIY care, or Tab 9 Read-Only Security Sentinel.",
                    timestamp = currentStamp()
                )
            )
        )
    }

    // Autonomous initial background threat feed patch & history append
    LaunchedEffect(Unit) {
        val snap = ScanHistoryItem(
            id = "scan-${System.currentTimeMillis()}",
            timestamp = hw.timestamp,
            sourceLabel = "Launch Scan (${hw.marketingModel})",
            healthScore = hw.overallHealthScore,
            batteryPct = hw.batteryPct,
            batteryTempC = hw.batteryTempC,
            storageFreeGb = hw.storageFreeGb,
            ramUsedPct = hw.ramUsedPct,
            activeHz = hw.activeHz,
            securityScore = sec.score
        )
        if (historyList.isEmpty()) {
            historyList = listOf(snap)
            saveScanHistory(context, historyList)
        }
        withContext(Dispatchers.IO) {
            sentinelEngine.syncGlobalThreatIntelFeeds(!hw.networkTransport.startsWith("Offline"))
        }
        sec = sentinelEngine.runAudit(hw, syncFeeds = false, demoMode = secDemoMode)
        brain = sentinelEngine.getBrain()
    }

    // Autonomous continuous Security Sentinel patrol loop
    LaunchedEffect(brain.patrolIntervalSec, secDemoMode) {
        if (brain.patrolIntervalSec > 0) {
            while (true) {
                delay(brain.patrolIntervalSec * 1000L)
                if (secDemoMode == "live" && !isScanningSec) {
                    val freshHw = HardwareScanner.scanDevice(context)
                    hw = freshHw
                    val freshSec = withContext(Dispatchers.IO) {
                        sentinelEngine.runAudit(freshHw, syncFeeds = false, demoMode = "live")
                    }
                    sec = freshSec
                    brain = sentinelEngine.getBrain()
                }
            }
        }
    }

    val bgCol = Color(themePreset.bgHex)
    val cardCol = Color(themePreset.cardHex)
    val accentCol = Color(themePreset.accentHex)
    val textPrimary = if (themePreset.isLight) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val textMuted = if (themePreset.isLight) Color(0xFF475569) else Color(0xFF94A3B8)
    val borderCol = if (themePreset.isLight) Color(0xFFCBD5E1) else Color(0xFF1E293B)

    val colors = AppThemeColors(
        bg = bgCol,
        card = cardCol,
        accent = accentCol,
        emerald = Color(0xFF10B981),
        amber = Color(0xFFF59E0B),
        crimson = Color(0xFFFF3B5C),
        textPrimary = textPrimary,
        textMuted = textMuted,
        border = borderCol,
        isLight = themePreset.isLight
    )

    val refreshAll: (Boolean, Boolean) -> Unit = { syncFeeds, recordHistory ->
        scope.launch {
            isScanningSec = true
            val newHw = withContext(Dispatchers.Default) { HardwareScanner.scanDevice(context) }
            val newSec = withContext(Dispatchers.IO) { sentinelEngine.runAudit(newHw, syncFeeds, secDemoMode) }
            hw = newHw
            sec = newSec
            brain = sentinelEngine.getBrain()
            if (recordHistory) {
                val entry = ScanHistoryItem(
                    id = "scan-${System.currentTimeMillis()}",
                    timestamp = newHw.timestamp,
                    sourceLabel = "Manual Mobile Audit",
                    healthScore = newHw.overallHealthScore,
                    batteryPct = newHw.batteryPct,
                    batteryTempC = newHw.batteryTempC,
                    storageFreeGb = newHw.storageFreeGb,
                    ramUsedPct = newHw.ramUsedPct,
                    activeHz = newHw.activeHz,
                    securityScore = newSec.score
                )
                historyList = (listOf(entry) + historyList).take(25)
                saveScanHistory(context, historyList)
            }
            isScanningSec = false
        }
    }

    MaterialTheme(
        colorScheme = if (themePreset.isLight) lightColorScheme(primary = accentCol, background = bgCol, surface = cardCol)
        else darkColorScheme(primary = accentCol, background = bgCol, surface = cardCol)
    ) {
        Scaffold(
            containerColor = bgCol,
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = { showChatSheet = true },
                    containerColor = accentCol,
                    contentColor = Color(0xFF090C12),
                    icon = { Icon(Icons.Filled.Chat, contentDescription = "Silent Hunter") },
                    text = { Text("Silent Hunter AI", fontWeight = FontWeight.ExtraBold) }
                )
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(bgCol)
            ) {
                // Header Bar
                Surface(
                    color = cardCol,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "LEGION PULSE • HAND HELD v1.00",
                                    color = accentCol,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "${hw.marketingModel} (${hw.formFactor})",
                                    color = textPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                IconButton(onClick = { refreshAll(false, true) }) {
                                    Icon(Icons.Filled.Refresh, contentDescription = "Rescan", tint = colors.emerald)
                                }
                                IconButton(onClick = { showThemeDialog = true }) {
                                    Icon(Icons.Filled.Palette, contentDescription = "Theme", tint = accentCol)
                                }
                                IconButton(onClick = { shareMobileReport(context, hw, sec) }) {
                                    Icon(Icons.Filled.Share, contentDescription = "Share Report", tint = textPrimary)
                                }
                            }
                        }

                        // Detail Depth & Quick Status Pills
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DetailLevel.entries.forEach { lvl ->
                                val selected = detailLevel == lvl
                                FilterChip(
                                    selected = selected,
                                    onClick = { detailLevel = lvl },
                                    label = {
                                        Text(
                                            lvl.label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                )
                            }
                            AssistChip(
                                onClick = { selectedTab = MainTab.SECURITY },
                                label = {
                                    Text(
                                        "Security: ${sec.score}/100",
                                        color = if (sec.score >= 85) colors.emerald else if (sec.score >= 60) colors.amber else colors.crimson,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            )
                        }
                    }
                }

                // 9-Tab Horizontal Selector
                ScrollableTabRow(
                    selectedTabIndex = MainTab.entries.indexOf(selectedTab),
                    containerColor = cardCol,
                    contentColor = accentCol,
                    edgePadding = 8.dp
                ) {
                    MainTab.entries.forEach { tab ->
                        val isSec = tab == MainTab.SECURITY
                        Tab(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            text = {
                                Text(
                                    text = if (isSec) "${tab.fullTitle} (${sec.score})" else tab.fullTitle,
                                    fontSize = 12.sp,
                                    fontWeight = if (selectedTab == tab) FontWeight.Black else FontWeight.SemiBold,
                                    color = if (selectedTab == tab) accentCol else textMuted
                                )
                            }
                        )
                    }
                }

                // Main Scrollable Tab Body
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (selectedTab) {
                        MainTab.OVERVIEW -> OverviewTabScreen(
                            hw = hw, sec = sec, depth = detailLevel, colors = colors,
                            onJumpTab = { selectedTab = it },
                            onRescan = { refreshAll(false, true) }
                        )
                        MainTab.UPDATES -> UpdatesAndBatteryTabScreen(
                            hw = hw, depth = detailLevel, colors = colors,
                            onOpenSettings = { HardwareScanner.openAndroidSettings(context, it) }
                        )
                        MainTab.SENSORS -> SensorsScanTabScreen(
                            hw = hw, colors = colors,
                            onRescan = { refreshAll(false, true) }
                        )
                        MainTab.HISTORY -> HistoryCompareTabScreen(
                            history = historyList, colors = colors,
                            onCapture = { refreshAll(false, true) }
                        )
                        MainTab.DIY -> DiyCareTabScreen(hw = hw, colors = colors)
                        MainTab.LAB -> LabBenchTabScreen(
                            hw = hw, colors = colors,
                            onOpenDeadPixel = { showDeadPixelTest = true },
                            onAskAudio = { mode -> scope.launch { AudioHapticsTester.playSpeakerTone(mode) } },
                            onHaptic = { heavy -> AudioHapticsTester.triggerHapticPulse(context, heavy) }
                        )
                        MainTab.GAMERS -> GamersHubTabScreen(hw = hw, colors = colors)
                        MainTab.CAPABILITIES -> CapabilitiesHubTabScreen(hw = hw, colors = colors)
                        MainTab.SECURITY -> SecuritySentinelTabScreen(
                            hw = hw,
                            sec = sec,
                            brain = brain,
                            scanning = isScanningSec,
                            demoMode = secDemoMode,
                            colors = colors,
                            onRunAudit = { syncFeeds ->
                                scope.launch {
                                    isScanningSec = true
                                    val freshHw = withContext(Dispatchers.Default) { HardwareScanner.scanDevice(context) }
                                    val freshSec = withContext(Dispatchers.IO) { sentinelEngine.runAudit(freshHw, syncFeeds, secDemoMode) }
                                    hw = freshHw
                                    sec = freshSec
                                    brain = sentinelEngine.getBrain()
                                    isScanningSec = false
                                }
                            },
                            onChangeDemo = { mode ->
                                secDemoMode = mode
                                scope.launch {
                                    sec = withContext(Dispatchers.IO) { sentinelEngine.runAudit(hw, false, mode) }
                                }
                            },
                            onChangePatrol = { intervalSec ->
                                sentinelEngine.setPatrolInterval(intervalSec)
                                brain = sentinelEngine.getBrain()
                            },
                            onResetBaseline = {
                                sentinelEngine.resetBaseline()
                                refreshAll(false, false)
                            },
                            onOpenSettings = { act -> HardwareScanner.openAndroidSettings(context, act) },
                            onAskAi = { question ->
                                chatMessages = chatMessages +
                                    ChatMessage(System.currentTimeMillis(), true, question, currentStamp()) +
                                    ChatMessage(System.currentTimeMillis() + 1, false, SilentHunterMobileAI.reply(question, hw, sec), currentStamp())
                                showChatSheet = true
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(76.dp))
                }
            }
        }

        if (showThemeDialog) {
            AlertDialog(
                onDismissRequest = { showThemeDialog = false },
                title = { Text("Choose Mobile Theme Preset", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemePreset.entries.forEach { tp ->
                            Button(
                                onClick = { themePreset = tp; showThemeDialog = false },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("${tp.label}${if (tp == themePreset) " ✓" else ""}")
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showThemeDialog = false }) { Text("Close") }
                }
            )
        }

        if (showDeadPixelTest) {
            DeadPixelFullscreenDialog(onDismiss = { showDeadPixelTest = false })
        }

        if (showChatSheet) {
            SilentHunterChatDialog(
                messages = chatMessages,
                colors = colors,
                onDismiss = { showChatSheet = false },
                onSend = { prompt ->
                    val ans = SilentHunterMobileAI.reply(prompt, hw, sec)
                    chatMessages = chatMessages +
                        ChatMessage(System.currentTimeMillis(), true, prompt, currentStamp()) +
                        ChatMessage(System.currentTimeMillis() + 1, false, ans, currentStamp())
                }
            )
        }
    }
}

private fun shareMobileReport(context: android.content.Context, hw: DeviceHardwareSnapshot, sec: SecurityAuditSnapshot) {
    val report = buildString {
        appendLine("LEGION PULSE - HAND HELD EDITION v1.00 — FULL DIAGNOSTIC REPORT")
        appendLine("Designed by Silent Hunter • Powered by Google Antigravity")
        appendLine("----------------------------------------------------------")
        appendLine("Device: ${hw.marketingModel} (${hw.formFactor}) | SoC: ${hw.socChip}")
        appendLine("OS: ${hw.osVersion} | Security Patch: ${hw.securityPatchDate} (${hw.securityPatchAgeDays}d old)")
        appendLine("Overall Health: ${hw.overallHealthScore}/100")
        appendLine("Battery: ${hw.batteryPct}% (${hw.batteryHealthLabel}) | Temp: ${String.format(Locale.US, "%.1f", hw.batteryTempC)}°C | ${hw.batteryVoltageMv}mV")
        appendLine("Thermals: ${hw.thermalStatusLabel}")
        appendLine("Display: ${hw.displayWidthPx}x${hw.displayHeightPx} @ ${hw.activeHz}Hz (Max ${hw.maxSupportedHz}Hz) • ${hw.displayQualityTier}")
        appendLine("RAM: ${String.format(Locale.US, "%.1f", hw.ramAvailableGb)}/${String.format(Locale.US, "%.1f", hw.ramTotalGb)} GB free (${hw.ramUsedPct}% used)")
        appendLine("Storage: ${String.format(Locale.US, "%.1f", hw.storageFreeGb)}/${String.format(Locale.US, "%.1f", hw.storageTotalGb)} GB free (${hw.storageUsedPct}% used)")
        appendLine("Security AI Sentinel (100% Read-Only Lock): ${sec.score}/100 — ${sec.verdictLabel}")
        appendLine("Patched Threat IOCs: ${sec.totalIocsPatched} (Patch Gen #${sec.patchGeneration}) | Vault: ${sec.vaultStatus}")
        appendLine("Audited Packages: ${sec.packagesAudited} | Sideloaded: ${sec.sideloadedCount} | RMM Tools: ${sec.rmmToolCount} | Accessibility Hooks: ${sec.accessibilityHooksCount}")
        if (sec.findings.isNotEmpty()) {
            appendLine("\nFlagged Security Findings:")
            sec.findings.forEach { f -> appendLine("- [${f.severity}] ${f.title}: ${f.evidence}") }
        }
    }
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Legion Pulse Hand Held Report — ${hw.marketingModel}")
        putExtra(Intent.EXTRA_TEXT, report)
    }
    context.startActivity(Intent.createChooser(send, "Share Mobile Health & Security Report"))
}

private fun loadScanHistory(context: android.content.Context): List<ScanHistoryItem> {
    return try {
        val f = File(context.filesDir, "mobile_scan_history.json")
        if (!f.exists()) return emptyList()
        val arr = JSONArray(f.readText(Charsets.UTF_8))
        (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            ScanHistoryItem(
                id = o.optString("id"),
                timestamp = o.optString("timestamp"),
                sourceLabel = o.optString("sourceLabel"),
                healthScore = o.optInt("healthScore", 90),
                batteryPct = o.optInt("batteryPct", 100),
                batteryTempC = o.optDouble("batteryTempC", 30.0),
                storageFreeGb = o.optDouble("storageFreeGb", 50.0),
                ramUsedPct = o.optInt("ramUsedPct", 50),
                activeHz = o.optInt("activeHz", 60),
                securityScore = o.optInt("securityScore", 100)
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}

private fun saveScanHistory(context: android.content.Context, items: List<ScanHistoryItem>) {
    try {
        val arr = JSONArray()
        items.take(25).forEach { it ->
            arr.put(JSONObject().apply {
                put("id", it.id); put("timestamp", it.timestamp); put("sourceLabel", it.sourceLabel)
                put("healthScore", it.healthScore); put("batteryPct", it.batteryPct)
                put("batteryTempC", it.batteryTempC); put("storageFreeGb", it.storageFreeGb)
                put("ramUsedPct", it.ramUsedPct); put("activeHz", it.activeHz); put("securityScore", it.securityScore)
            })
        }
        File(context.filesDir, "mobile_scan_history.json").writeText(arr.toString(), Charsets.UTF_8)
    } catch (_: Exception) {}
}
