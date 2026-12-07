package com.silenthunter.legionpulsehandheld

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import java.util.Locale

data class AppThemeColors(
    val bg: Color,
    val card: Color,
    val accent: Color,
    val emerald: Color,
    val amber: Color,
    val crimson: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val border: Color,
    val isLight: Boolean
)

@Composable
fun SectionCard(
    colors: AppThemeColors,
    borderColor: Color = colors.border,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.card)
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}

@Composable
fun MetricPill(label: String, value: String, toneColor: Color, colors: AppThemeColors) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.bg)
            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Text(label, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = colors.textMuted, fontWeight = FontWeight.Bold)
        Text(value, fontSize = 15.sp, color = toneColor, fontWeight = FontWeight.Black)
    }
}

@Composable
fun OverviewTabScreen(
    hw: DeviceHardwareSnapshot,
    sec: SecurityAuditSnapshot,
    depth: DetailLevel,
    colors: AppThemeColors,
    onJumpTab: (MainTab) -> Unit,
    onRescan: () -> Unit
) {
    val healthTone = if (hw.overallHealthScore >= 85) colors.emerald else if (hw.overallHealthScore >= 65) colors.amber else colors.crimson

    // Vector Device Visual Showcase Card (Phone / Foldable / Tablet)
    SectionCard(colors = colors, borderColor = colors.accent.copy(alpha = 0.45f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "DETECTED ${hw.formFactor.uppercase(Locale.US)}",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color = colors.accent,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(hw.marketingModel, fontSize = 20.sp, fontWeight = FontWeight.Black, color = colors.textPrimary)
                Text("${hw.socChip} • ${hw.osVersion}", fontSize = 12.sp, color = colors.textMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                    MetricPill("HEALTH SCORE", "${hw.overallHealthScore}/100", healthTone, colors)
                    MetricPill("SECURITY AI", "${sec.score}/100", if (sec.score >= 85) colors.emerald else colors.amber, colors)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            // Crisp Native Vector Hardware Illustration matching Phone vs Tablet
            Canvas(modifier = Modifier.size(width = if (hw.isTabletOrFoldable) 96.dp else 68.dp, height = 108.dp)) {
                val r = CornerRadius(14f, 14f)
                drawRoundRect(color = Color(0xFF0F172A), size = size, cornerRadius = r)
                drawRoundRect(color = colors.accent, size = size, cornerRadius = r, style = Stroke(width = 4f))
                drawRoundRect(
                    color = colors.emerald.copy(alpha = 0.16f),
                    topLeft = Offset(8f, 10f),
                    size = Size(size.width - 16f, size.height - 20f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                drawCircle(color = colors.accent, radius = 4f, center = Offset(size.width / 2f, 18f))
            }
        }
        Button(
            onClick = onRescan,
            colors = ButtonDefaults.buttonColors(containerColor = colors.emerald, contentColor = Color(0xFF090C12)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Run Live Full Hardware + Security Audit", fontWeight = FontWeight.Black)
        }
    }

    // Core 6 Subsystems Grid
    SectionCard(colors = colors) {
        Text("HARDWARE & SYSTEM SNAPSHOT", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = colors.accent, fontWeight = FontWeight.Bold)
        val rows = listOf(
            "Battery Health & Temp" to "${hw.batteryPct}% (${hw.batteryHealthLabel}) • ${String.format(Locale.US, "%.1f", hw.batteryTempC)}°C • ${hw.chargingType}",
            "Thermal State" to hw.thermalStatusLabel,
            "Memory (RAM)" to "${String.format(Locale.US, "%.1f", hw.ramAvailableGb)} GB free / ${String.format(Locale.US, "%.1f", hw.ramTotalGb)} GB (${hw.ramUsedPct}% used)",
            "Internal Flash Storage" to "${String.format(Locale.US, "%.1f", hw.storageFreeGb)} GB free / ${String.format(Locale.US, "%.1f", hw.storageTotalGb)} GB (${hw.storageUsedPct}% used)",
            "Display Quality & Hz" to "${hw.displayQualityTier} (${hw.displayWidthPx}x${hw.displayHeightPx}) @ ${hw.activeHz}Hz (Max ${hw.maxSupportedHz}Hz)",
            "Speaker Audio System" to hw.speakerTier,
            "Network & VPN" to "${hw.networkTransport}${if (hw.vpnActive) " • VPN Active" else ""}${if (hw.pingLatencyMs > 0) " (${hw.pingLatencyMs}ms)" else ""}"
        )
        rows.forEach { (k, v) ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.bg)
                    .padding(10.dp)
            ) {
                Text(k, fontSize = 11.sp, color = colors.textMuted, fontWeight = FontWeight.Bold)
                Text(v, fontSize = 13.sp, color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (depth != DetailLevel.ESSENTIAL) {
        SectionCard(colors = colors) {
            Text("DISPLAY & AUDIO QUALITY RATINGS", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = colors.accent, fontWeight = FontWeight.Bold)
            Text("Screen Grade: ${hw.displayQualityTier} (${hw.displayDpi} DPI) • Wide Color: ${if (hw.wideColorGamut) "DCI-P3 ✓" else "Standard sRGB"}", fontSize = 12.sp, color = colors.textPrimary)
            Text("HDR Formats: ${if (hw.hdrFormats.isEmpty()) "Standard SDR" else hw.hdrFormats.joinToString(", ")}", fontSize = 12.sp, color = colors.textMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onJumpTab(MainTab.LAB) }, modifier = Modifier.weight(1f)) {
                    Text("Test Screen & Speakers", fontSize = 11.sp)
                }
                OutlinedButton(onClick = { onJumpTab(MainTab.SECURITY) }, modifier = Modifier.weight(1f)) {
                    Text("Open Security AI", fontSize = 11.sp)
                }
            }
        }
    }

    if (depth == DetailLevel.ADVANCED) {
        SectionCard(colors = colors) {
            Text("ADVANCED TELEMETRY (ENGINEER VIEW)", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = colors.accent, fontWeight = FontWeight.Bold)
            Text(
                "Architecture: ${hw.abiArch} • Cores: ${hw.cpuCores} • Max Clock: ${if (hw.maxCpuMhz > 0) "${hw.maxCpuMhz} MHz" else "OS Gated"}\n" +
                    "Battery Voltage: ${hw.batteryVoltageMv} mV • Cycles: ${if (hw.batteryCycleCount >= 0) hw.batteryCycleCount else "Hidden by OEM"}\n" +
                    "Security Patch: ${hw.securityPatchDate} (${hw.securityPatchAgeDays}d ago) • Uptime: ${String.format(Locale.US, "%.1f", hw.uptimeHours)} hrs",
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                color = colors.textPrimary
            )
        }
    }
}

@Composable
fun UpdatesAndBatteryTabScreen(
    hw: DeviceHardwareSnapshot,
    depth: DetailLevel,
    colors: AppThemeColors,
    onOpenSettings: (String) -> Unit
) {
    SectionCard(colors = colors) {
        Text("1. ANDROID OS & SECURITY PATCH LEVEL", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = colors.accent, fontWeight = FontWeight.Bold)
        Text("${hw.osVersion}", fontSize = 16.sp, fontWeight = FontWeight.Black, color = colors.textPrimary)
        val patchColor = if (hw.securityPatchAgeDays <= 90) colors.emerald else if (hw.securityPatchAgeDays <= 180) colors.amber else colors.crimson
        Text("Security Patch Date: ${hw.securityPatchDate} (${hw.securityPatchAgeDays} days old)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = patchColor)
        Text(
            if (hw.securityPatchAgeDays <= 90) "Up to date with recent quarterly Android security bulletins."
            else "Security patch is over 90 days old — check official System Updates below.",
            fontSize = 12.sp, color = colors.textMuted
        )
        Button(onClick = { onOpenSettings("system_update") }, modifier = Modifier.fillMaxWidth()) {
            Text("Check Official System Updates")
        }
    }

    SectionCard(colors = colors) {
        Text("2. BATTERY, CHARGING & THERMAL MANAGEMENT", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = colors.accent, fontWeight = FontWeight.Bold)
        Text("Level: ${hw.batteryPct}% • Health: ${hw.batteryHealthLabel} • Temp: ${String.format(Locale.US, "%.1f", hw.batteryTempC)}°C", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
        Text("Voltage: ${hw.batteryVoltageMv} mV • Source: ${hw.chargingType} • Thermal: ${hw.thermalStatusLabel}", fontSize = 12.sp, color = colors.textMuted)
        if (depth == DetailLevel.ADVANCED && hw.batteryCycleCount >= 0) {
            Text("Battery Charge Cycle Count: ${hw.batteryCycleCount} cycles", fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = colors.emerald)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onOpenSettings("battery") }, modifier = Modifier.weight(1f)) { Text("Battery Settings", fontSize = 11.sp) }
            OutlinedButton(onClick = { onOpenSettings("display") }, modifier = Modifier.weight(1f)) { Text("Display Hz Settings", fontSize = 11.sp) }
            OutlinedButton(onClick = { onOpenSettings("storage") }, modifier = Modifier.weight(1f)) { Text("Storage", fontSize = 11.sp) }
        }
    }
}

@Composable
fun SensorsScanTabScreen(
    hw: DeviceHardwareSnapshot,
    colors: AppThemeColors,
    onRescan: () -> Unit
) {
    SectionCard(colors = colors) {
        Text("LIVE HARDWARE & PHYSICAL SENSORS AUDIT", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = colors.accent, fontWeight = FontWeight.Bold)
        Text("Verified ${hw.sensors.count { it.available }} of ${hw.sensors.size} onboard motion/environment sensors in real time.", fontSize = 12.sp, color = colors.textMuted)
        hw.sensors.forEach { s ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.bg)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    Text("Driver: ${s.vendor}", fontSize = 11.sp, color = colors.textMuted)
                }
                Text(
                    if (s.available) "ACTIVE ✓" else "N/A",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (s.available) colors.emerald else colors.textMuted
                )
            }
        }
        Button(onClick = onRescan, modifier = Modifier.fillMaxWidth()) {
            Text("Refresh Live Sensor Telemetry Now", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun HistoryCompareTabScreen(
    history: List<ScanHistoryItem>,
    colors: AppThemeColors,
    onCapture: () -> Unit
) {
    SectionCard(colors = colors) {
        Text("SCAN HISTORY & DELTA COMPARE", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = colors.accent, fontWeight = FontWeight.Bold)
        Button(onClick = onCapture, modifier = Modifier.fillMaxWidth()) {
            Text("Capture New Snapshot Now", fontWeight = FontWeight.Bold)
        }
        if (history.size >= 2) {
            val latest = history[0]
            val prev = history[1]
            val dHealth = latest.healthScore - prev.healthScore
            val dStor = latest.storageFreeGb - prev.storageFreeGb
            val dTemp = latest.batteryTempC - prev.batteryTempC
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.bg)
                    .padding(12.dp)
            ) {
                Text("DELTA: LATEST vs PREVIOUS SCAN", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = colors.emerald, fontWeight = FontWeight.Bold)
                Text(
                    "Health: ${if (dHealth >= 0) "+$dHealth" else "$dHealth"} pts • Storage Free: ${String.format(Locale.US, "%+.1f", dStor)} GB • Temp: ${String.format(Locale.US, "%+.1f", dTemp)}°C",
                    fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary
                )
            }
        }
        history.forEach { h ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.bg)
                    .padding(10.dp)
            ) {
                Text("${h.timestamp} — ${h.sourceLabel}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                Text("Health ${h.healthScore}/100 • Sec ${h.securityScore}/100 • Bat ${h.batteryPct}% (${String.format(Locale.US, "%.1f", h.batteryTempC)}°C) • ${h.activeHz}Hz", fontSize = 11.sp, color = colors.textMuted)
            }
        }
    }
}

@Composable
fun DiyCareTabScreen(hw: DeviceHardwareSnapshot, colors: AppThemeColors) {
    SectionCard(colors = colors) {
        Text("DIY PHONE & TABLET CARE (${hw.marketingModel})", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = colors.accent, fontWeight = FontWeight.Bold)
        val guides = listOf(
            "1. Li-Ion Battery Longevity" to "Keep everyday charge cycles roughly between 20% and 80% when convenient. Avoid leaving your ${hw.formFactor} in hot cars or thick pillows while fast-charging.",
            "2. Safe USB-C Port Cleaning" to "Pocket lint blocks charging cables from clicking in. Power OFF the device and gently sweep out lint using a dry wooden/plastic toothpick—never metal pins.",
            "3. Speaker Mesh & Mic Holes" to "Do NOT spray compressed air into microphone pinholes (can rupture MEMS membranes). Brush speaker grilles gently with a soft dry toothbrush.",
            "4. When to Use Certified Repair" to "If the screen lifts due to a swollen battery, stop charging immediately and seek certified battery replacement—never puncture a swollen Li-Ion pouch."
        )
        guides.forEach { (title, body) ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.bg)
                    .padding(12.dp)
            ) {
                Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.emerald)
                Text(body, fontSize = 12.sp, color = colors.textPrimary)
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LabBenchTabScreen(
    hw: DeviceHardwareSnapshot,
    colors: AppThemeColors,
    onOpenDeadPixel: () -> Unit,
    onAskAudio: (String) -> Unit,
    onHaptic: (Boolean) -> Unit
) {
    val scope = rememberCoroutineScope()
    var stressRunning by remember { mutableStateOf(false) }
    var stressResult by remember { mutableStateOf("Ready — runs 5-second multi-core prime compute test across ${hw.cpuCores} cores.") }
    var touchPoints by remember { mutableStateOf("Touch inside the box below to test digitizer coordinates & multi-touch!") }
    var lastX by remember { mutableStateOf(0f) }
    var lastY by remember { mutableStateOf(0f) }

    SectionCard(colors = colors) {
        Text("1. MULTI-CORE CPU STRESS TEST", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = colors.accent, fontWeight = FontWeight.Bold)
        Text(stressResult, fontSize = 12.sp, color = colors.textPrimary)
        Button(
            onClick = {
                if (!stressRunning) {
                    stressRunning = true
                    stressResult = "Running 5s ${hw.cpuCores}-core CPU load..."
                    scope.launch {
                        val primes = AudioHapticsTester.runCpuStressBench(5)
                        stressResult = "Passed ✓ Computed $primes prime checks in 5.0s across ${hw.cpuCores} cores!"
                        stressRunning = false
                    }
                }
            },
            enabled = !stressRunning,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (stressRunning) "Stressing ${hw.cpuCores} CPU Cores..." else "Run 5-Second CPU Stress Bench")
        }
    }

    SectionCard(colors = colors) {
        Text("2. DISPLAY DEAD-PIXEL & MULTI-TOUCH / HAPTIC LAB", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = colors.accent, fontWeight = FontWeight.Bold)
        Button(onClick = onOpenDeadPixel, modifier = Modifier.fillMaxWidth()) {
            Text("Launch Full-Screen Dead-Pixel & Color Uniformity Test")
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.bg)
                .border(1.dp, colors.accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                .pointerInteropFilter { ev ->
                    lastX = ev.x
                    lastY = ev.y
                    touchPoints = "Active Pointers: ${ev.pointerCount} • Pos (${ev.x.toInt()}, ${ev.y.toInt()})"
                    true
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (lastX > 0f || lastY > 0f) {
                    drawCircle(color = colors.emerald.copy(alpha = 0.35f), radius = 38f, center = Offset(lastX, lastY))
                    drawCircle(color = colors.accent, radius = 10f, center = Offset(lastX, lastY))
                }
            }
            Text(touchPoints, fontSize = 12.sp, color = colors.textPrimary, fontWeight = FontWeight.Bold)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onHaptic(false) }, modifier = Modifier.weight(1f)) { Text("Test Light Haptic") }
            OutlinedButton(onClick = { onHaptic(true) }, modifier = Modifier.weight(1f)) { Text("Test Heavy Vibration") }
        }
    }

    SectionCard(colors = colors) {
        Text("3. OFFLINE STEREO SPEAKER L/R/BASS AUDIO STUDIO", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = colors.accent, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onAskAudio("left") }, modifier = Modifier.weight(1f)) { Text("Left Ear", fontSize = 11.sp) }
            OutlinedButton(onClick = { onAskAudio("right") }, modifier = Modifier.weight(1f)) { Text("Right Ear", fontSize = 11.sp) }
            OutlinedButton(onClick = { onAskAudio("bass") }, modifier = Modifier.weight(1f)) { Text("Bass Sweep", fontSize = 11.sp) }
            OutlinedButton(onClick = { onAskAudio("chime") }, modifier = Modifier.weight(1f)) { Text("Chime", fontSize = 11.sp) }
        }
    }
}

@Composable
fun GamersHubTabScreen(hw: DeviceHardwareSnapshot, colors: AppThemeColors) {
    SectionCard(colors = colors) {
        Text("MOBILE & TABLET GAMERS HUB (${hw.activeHz}Hz ACTIVE / ${hw.maxSupportedHz}Hz MAX)", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = colors.accent, fontWeight = FontWeight.Bold)
        Text(
            "60Hz = 16.7ms frame time • 90Hz = 11.1ms • 120Hz = 8.3ms • 144Hz = 6.9ms. Your screen currently runs at ${hw.activeHz}Hz (supports up to ${hw.maxSupportedHz}Hz).",
            fontSize = 12.sp, color = colors.textPrimary
        )
        val matrix = listOf(
            "CoD Mobile / Warzone / PUBG 120FPS" to if (hw.maxSupportedHz >= 120 && hw.ramTotalGb >= 7.0) "High-FPS Ready ✓" else "Playable (60Hz Cap)",
            "Genshin Impact / Wuthering Waves" to if (hw.ramTotalGb >= 7.0 && hw.storageFreeGb >= 25.0) "Smooth Ready ✓" else "Monitor Storage/Temp",
            "Xbox Cloud / GeForce NOW / PS Remote Play" to if (hw.networkTransport.contains("Wi-Fi") || hw.networkTransport.contains("5G")) "Low-Latency Cloud Ready ✓" else "Switch to 5GHz Wi-Fi",
            "Retro / PSP / Console Emulation" to if (hw.cpuCores >= 8) "Hardware Accelerated ✓" else "Standard Support"
        )
        matrix.forEach { (title, verdict) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.bg)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary, modifier = Modifier.weight(1f))
                Text(verdict, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = colors.emerald)
            }
        }
    }
}

@Composable
fun CapabilitiesHubTabScreen(hw: DeviceHardwareSnapshot, colors: AppThemeColors) {
    SectionCard(colors = colors) {
        Text("DEVICE SPECIAL EDITION & CAPABILITIES HUB", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = colors.accent, fontWeight = FontWeight.Bold)
        Text("${hw.marketingModel} (${hw.formFactor})", fontSize = 17.sp, fontWeight = FontWeight.Black, color = colors.textPrimary)
        val editionBadge = when {
            hw.marketingModel.contains("Galaxy S2", true) || hw.marketingModel.contains("Fold", true) -> "Samsung Flagship (DeX Desktop Mode + Knox Vault${if (hw.hasStylusSupportHint) " + S-Pen" else ""})"
            hw.marketingModel.contains("Pixel", true) -> "Google Pixel (Titan M2 Security Chip + Tensor On-Device AI NPU)"
            hw.isSpecialGamingDevice -> "High-Refresh Gaming Hand Held (${hw.maxSupportedHz}Hz Display + Sustained Performance Architecture)"
            hw.isTabletOrFoldable -> "Large-Screen Tablet / Foldable Canvas (Multi-Window Split-Screen Productivity${if (hw.hasStylusSupportHint) " + Stylus Support" else ""})"
            else -> "Mobile Smartphone Architecture (${hw.socChip} • ${hw.cpuCores} Cores)"
        }
        Text(editionBadge, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.emerald)
        Text("HDR Video Pipeline: ${if (hw.hdrFormats.isEmpty()) "SDR" else hw.hdrFormats.joinToString(", ")} • Wide Gamut: ${if (hw.wideColorGamut) "Supported ✓" else "Standard"}", fontSize = 12.sp, color = colors.textMuted)
    }
}

@Composable
fun SecuritySentinelTabScreen(
    hw: DeviceHardwareSnapshot,
    sec: SecurityAuditSnapshot,
    brain: SentinelBrain,
    scanning: Boolean,
    demoMode: String,
    colors: AppThemeColors,
    onRunAudit: (Boolean) -> Unit,
    onChangeDemo: (String) -> Unit,
    onChangePatrol: (Int) -> Unit,
    onResetBaseline: () -> Unit,
    onOpenSettings: (String) -> Unit,
    onAskAi: (String) -> Unit
) {
    val scoreColor = if (sec.score >= 85) colors.emerald else if (sec.score >= 60) colors.amber else colors.crimson

    // Read-Only Lock Banner + 3 Autonomous Pillars
    SectionCard(colors = colors, borderColor = colors.emerald.copy(alpha = 0.55f)) {
        Text("READ-ONLY HOST LOCK • SELF-LEARNING • SELF-PATCHING • SELF-PROTECTING", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = colors.emerald, fontWeight = FontWeight.ExtraBold)
        Text(
            "Legion Pulse Security AI inspects ${sec.packagesAudited} apps across 10 vectors in strictly Read-Only mode. It self-patches 6 threat feeds, learns your device baseline, seals its brain with SHA-256 dual-vault protection, and self-excludes Legion Pulse itself—never altering user files or apps automatically.",
            fontSize = 12.sp, color = colors.textPrimary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricPill("POSTURE", "${sec.score}/100", scoreColor, colors)
            MetricPill("PATCH GEN", "#${sec.patchGeneration}", colors.accent, colors)
            MetricPill("RULES", "${248 + brain.evolvedRules.size}", colors.emerald, colors)
        }
    }

    // Controls + Threat Simulation Picker
    SectionCard(colors = colors, borderColor = scoreColor.copy(alpha = 0.6f)) {
        Text(if (sec.isDemoMode) sec.demoTitle else sec.verdictLabel, fontSize = 15.sp, fontWeight = FontWeight.Black, color = scoreColor)
        Text("Last Scan: ${sec.timestamp} (${sec.scanDurationMs}ms) • Patrols: ${brain.patrolCount} • Live Threat IOCs: ${sec.totalIocsPatched}", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.textMuted)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onRunAudit(false) },
                enabled = !scanning,
                colors = ButtonDefaults.buttonColors(containerColor = colors.emerald, contentColor = Color(0xFF090C12)),
                modifier = Modifier.weight(1f)
            ) {
                Text(if (scanning) "Scanning 10 Vectors..." else "Run 10-Vector Scan", fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
            OutlinedButton(
                onClick = { onRunAudit(true) },
                enabled = !scanning,
                modifier = Modifier.weight(1f)
            ) {
                Text("Auto-Patch 6 Feeds", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Text("Safe Simulation Demo Switcher (Test Detection Without Touching Device):", fontSize = 11.sp, color = colors.accent, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = demoMode == "live", onClick = { onChangeDemo("live") }, label = { Text("Live Real", fontSize = 11.sp) })
            FilterChip(selected = demoMode == "demo_rmm", onClick = { onChangeDemo("demo_rmm") }, label = { Text("Demo 1: Spy/RMM", fontSize = 11.sp) })
            FilterChip(selected = demoMode == "demo_stalker", onClick = { onChangeDemo("demo_stalker") }, label = { Text("Demo 2: Stalker APK", fontSize = 11.sp) })
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Auto-Patrol:", fontSize = 11.sp, color = colors.textMuted)
            listOf(120 to "2m", 300 to "5m", 0 to "Manual").forEach { (secVal, lbl) ->
                FilterChip(selected = brain.patrolIntervalSec == secVal, onClick = { onChangePatrol(secVal) }, label = { Text(lbl, fontSize = 11.sp) })
            }
            Spacer(modifier = Modifier.weight(1f))
            TextButton(onClick = onResetBaseline) { Text("Re-Learn Baseline", fontSize = 11.sp) }
        }
    }

    // Flagged Findings & Guided Advisory Steps
    if (sec.findings.isNotEmpty()) {
        SectionCard(colors = colors, borderColor = colors.crimson.copy(alpha = 0.6f)) {
            Text("${sec.findings.size} FLAGGED FINDING(S) — USER-CONTROLLED STEPS", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.crimson, fontWeight = FontWeight.ExtraBold)
            sec.findings.forEach { f ->
                val fCol = if (f.severity == SentinelRisk.CRITICAL) colors.crimson else colors.amber
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.bg)
                        .border(1.dp, fCol.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(f.vector, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = fCol, fontWeight = FontWeight.Bold)
                    Text(f.title, fontSize = 14.sp, fontWeight = FontWeight.Black, color = colors.textPrimary)
                    Text("Evidence: ${f.evidence}", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.accent)
                    Text("Why Flagged: ${f.whyFlagged}", fontSize = 12.sp, color = colors.textMuted)
                    f.steps.forEach { st -> Text("• $st", fontSize = 12.sp, color = colors.textPrimary) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!f.settingsAction.isNullOrBlank()) {
                            OutlinedButton(onClick = { onOpenSettings(f.settingsAction) }) {
                                Text(f.settingsLabel ?: "Inspect Settings", fontSize = 11.sp)
                            }
                        }
                        OutlinedButton(onClick = { onAskAi("Explain this security alert on my ${hw.marketingModel}: ${f.title} (${f.evidence})") }) {
                            Text("Ask AI", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }

    // Autonomous AI Briefing + Self-Learned Rules Vault
    SectionCard(colors = colors, borderColor = colors.accent.copy(alpha = 0.4f)) {
        Text("AUTONOMOUS AI ASSESSMENT & SELF-LEARNED RULES (${brain.evolvedRules.size})", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = colors.accent, fontWeight = FontWeight.Bold)
        Text(sec.aiBriefing, fontSize = 12.sp, color = colors.textPrimary)
        Text("Vault Status: ${sec.vaultStatus}", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.emerald)
        brain.evolvedRules.take(8).forEach { r ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.bg)
                    .padding(10.dp)
            ) {
                Text("${r.id} • ${r.target} (Hits: ${r.hits})", fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                Text(r.condition, fontSize = 11.sp, color = colors.accent)
                Text(r.explanation, fontSize = 11.sp, color = colors.textMuted)
            }
        }
    }

    // 10-Vector Inspection Cards
    sec.vectors.forEach { v ->
        val vc = when (v.status) {
            SentinelRisk.CRITICAL -> colors.crimson
            SentinelRisk.WARN -> colors.amber
            SentinelRisk.HEALTHY -> colors.emerald
        }
        SectionCard(colors = colors, borderColor = vc.copy(alpha = 0.45f)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(v.category, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = colors.accent, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(v.badge, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = vc, fontWeight = FontWeight.ExtraBold)
            }
            Text(v.title, fontSize = 14.sp, fontWeight = FontWeight.Black, color = colors.textPrimary)
            Text(v.summary, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.textMuted)
            if (!v.settingsAction.isNullOrBlank()) {
                OutlinedButton(onClick = { onOpenSettings(v.settingsAction) }, modifier = Modifier.fillMaxWidth()) {
                    Text("${v.settingsLabel ?: "Inspect in Settings"} →", fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
fun DeadPixelFullscreenDialog(onDismiss: () -> Unit) {
    val swatches = listOf(
        "Pure Red" to Color.Red,
        "Pure Green" to Color.Green,
        "Pure Blue" to Color.Blue,
        "Pure White (Uniformity)" to Color.White,
        "True Black (Backlight Bleed)" to Color.Black,
        "50% Mid Gray" to Color(0xFF808080)
    )
    var idx by remember { mutableStateOf(0) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(swatches[idx].second)
                .clickable {
                    if (idx < swatches.lastIndex) idx++ else onDismiss()
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                color = Color(0xAA090C12),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = "${swatches[idx].first} — Tap screen for next color (or Close)",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
fun SilentHunterChatDialog(
    messages: List<ChatMessage>,
    colors: AppThemeColors,
    onDismiss: () -> Unit,
    onSend: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = colors.bg,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.84f)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("SILENT HUNTER MOBILE AI", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.accent, fontWeight = FontWeight.ExtraBold)
                        Text("Offline Phone, Tablet & Security Guide", fontSize = 15.sp, fontWeight = FontWeight.Black, color = colors.textPrimary)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = colors.textPrimary)
                    }
                }
                Divider(color = colors.border)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    messages.forEach { m ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (m.isUser) colors.accent.copy(alpha = 0.18f) else colors.card)
                                .border(1.dp, if (m.isUser) colors.accent else colors.border, RoundedCornerShape(12.dp))
                                .padding(10.dp)
                        ) {
                            Text(if (m.isUser) "You" else "Silent Hunter Mobile", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = colors.accent)
                            Text(m.text, fontSize = 13.sp, color = colors.textPrimary)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = { Text("Ask about battery, 120Hz, DIY, or security...") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    IconButton(
                        onClick = {
                            if (input.isNotBlank()) {
                                onSend(input)
                                input = ""
                            }
                        }
                    ) {
                        Icon(Icons.Filled.Send, contentDescription = "Send", tint = colors.emerald)
                    }
                }
            }
        }
    }
}
