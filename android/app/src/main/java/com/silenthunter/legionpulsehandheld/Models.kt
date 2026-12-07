package com.silenthunter.legionpulsehandheld

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class DetailLevel(val label: String) {
    ESSENTIAL("Essential Only"),
    NORMAL("Normal"),
    ADVANCED("Advanced")
}

enum class ThemePreset(
    val label: String,
    val bgHex: Long,
    val cardHex: Long,
    val accentHex: Long,
    val isLight: Boolean
) {
    CYBER_DARK("Cyber Dark", 0xFF090C12, 0xFF111622, 0xFF00D2FF, false),
    OLED_BLACK("True OLED", 0xFF000000, 0xFF0C1018, 0xFF10B981, false),
    CARBON("Carbon Metal", 0xFF141820, 0xFF1E2430, 0xFF38BDF8, false),
    CLEAN_DAYLIGHT("Clean Daylight", 0xFFF1F5F9, 0xFFFFFFFF, 0xFF0284C7, true)
}

enum class MainTab(val shortTitle: String, val fullTitle: String) {
    OVERVIEW("Overview", "1. Overview"),
    UPDATES("OS & Power", "2. OS Updates & Battery"),
    SENSORS("Sensors", "3. Live Hardware Scan"),
    HISTORY("History", "4. Scan Delta History"),
    DIY("DIY Care", "5. Phone & Tablet Care"),
    LAB("Test Lab", "6. Stress, Touch & Audio"),
    GAMERS("Gamers", "7. Mobile Gamers Hub"),
    CAPABILITIES("Special", "8. Special Features"),
    SECURITY("Security AI", "9. Security AI Sentinel")
}

enum class SentinelRisk { HEALTHY, WARN, CRITICAL }

data class PhysicalSensorStatus(
    val name: String,
    val vendor: String,
    val available: Boolean
)

data class DeviceHardwareSnapshot(
    val timestamp: String,
    val formFactor: String, // "Smartphone" | "Tablet" | "Foldable"
    val manufacturer: String,
    val marketingModel: String,
    val socChip: String,
    val abiArch: String,
    val cpuCores: Int,
    val maxCpuMhz: Int,
    val osVersion: String,
    val sdkInt: Int,
    val securityPatchDate: String,
    val securityPatchAgeDays: Int,
    val ramTotalGb: Double,
    val ramAvailableGb: Double,
    val ramUsedPct: Int,
    val storageTotalGb: Double,
    val storageFreeGb: Double,
    val storageUsedPct: Int,
    val batteryPct: Int,
    val batteryTempC: Double,
    val batteryVoltageMv: Int,
    val batteryHealthLabel: String,
    val isCharging: Boolean,
    val chargingType: String,
    val batteryCycleCount: Int, // -1 if OS hides
    val thermalStatusLabel: String,
    val thermalLevel: Int, // 0..6
    val displayWidthPx: Int,
    val displayHeightPx: Int,
    val displayDpi: Int,
    val activeHz: Int,
    val maxSupportedHz: Int,
    val displayQualityTier: String,
    val hdrFormats: List<String>,
    val wideColorGamut: Boolean,
    val speakerTier: String,
    val networkTransport: String,
    val vpnActive: Boolean,
    val pingLatencyMs: Int,
    val uptimeHours: Double,
    val sensors: List<PhysicalSensorStatus>,
    val overallHealthScore: Int,
    val isSpecialGamingDevice: Boolean,
    val isTabletOrFoldable: Boolean,
    val hasStylusSupportHint: Boolean
)

data class ScanHistoryItem(
    val id: String,
    val timestamp: String,
    val sourceLabel: String,
    val healthScore: Int,
    val batteryPct: Int,
    val batteryTempC: Double,
    val storageFreeGb: Double,
    val ramUsedPct: Int,
    val activeHz: Int,
    val securityScore: Int
)

data class SecurityFinding(
    val severity: SentinelRisk,
    val vector: String,
    val title: String,
    val evidence: String,
    val whyFlagged: String,
    val steps: List<String>,
    val settingsAction: String?,
    val settingsLabel: String?
)

data class SecurityVectorCard(
    val key: String,
    val category: String,
    val title: String,
    val status: SentinelRisk,
    val badge: String,
    val summary: String,
    val guidance: String,
    val settingsAction: String?,
    val settingsLabel: String?
)

data class EvolvedRule(
    val id: String,
    val createdAt: String,
    val source: String,
    val severity: SentinelRisk,
    val target: String,
    val condition: String,
    val explanation: String,
    val hits: Int = 1
)

data class SentinelBrain(
    val patrolIntervalSec: Int = 300,
    val patrolCount: Int = 0,
    val lastPatrolAt: String = "",
    val c2FeedIpCount: Int = 0,
    val threatDomainCount: Int = 0,
    val malwareHashCount: Int = 0,
    val patchGeneration: Int = 1,
    val lastPatchSummary: String = "Built-in mobile threat rules active — ready to auto-patch 6 global threat feeds",
    val baselineCapturedAt: String = "",
    val baselineKnownPackages: List<String> = emptyList(),
    val baselineAccessibilityServices: List<String> = emptyList(),
    val evolvedRules: List<EvolvedRule> = emptyList(),
    val aiBriefing: String = "Autonomous Sentinel Brain initialized in 100% Read-Only Advisory Mode."
)

data class SecurityAuditSnapshot(
    val timestamp: String,
    val scanDurationMs: Long,
    val isDemoMode: Boolean,
    val demoTitle: String,
    val score: Int,
    val verdictLabel: String,
    val patchGeneration: Int,
    val totalIocsPatched: Int,
    val vaultStatus: String,
    val vaultSelfHealed: Boolean,
    val adbEnabled: Boolean,
    val isRooted: Boolean,
    val sideloadedCount: Int,
    val rmmToolCount: Int,
    val accessibilityHooksCount: Int,
    val deviceAdminCount: Int,
    val notificationListenerCount: Int,
    val vpnOrProxyFlagged: Boolean,
    val packagesAudited: Int,
    val findings: List<SecurityFinding>,
    val vectors: List<SecurityVectorCard>,
    val aiBriefing: String
)

data class ChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val timestamp: String
)

fun currentStamp(): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
