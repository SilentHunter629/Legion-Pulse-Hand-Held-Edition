package com.silenthunter.legionpulsehandheld

import java.util.Locale

object SilentHunterMobileAI {

    fun reply(query: String, hw: DeviceHardwareSnapshot, sec: SecurityAuditSnapshot): String {
        val q = query.trim().lowercase(Locale.US)
        return when {
            listOf("spy", "trojan", "virus", "hack", "remote", "anydesk", "teamviewer", "security", "monitor", "stalker").any { it in q } -> {
                val base = "Security Sentinel checked ${sec.packagesAudited} apps across 10 read-only vectors (Score: ${sec.score}/100, Patch Gen #${sec.patchGeneration}, Vault: ${sec.vaultStatus})."
                if (sec.findings.isEmpty()) {
                    "$base\n\nGood news: 0 remote-control tools, 0 sideloaded stalker APKs, 0 third-party Accessibility hooks, and 0 rogue HTTP proxies were detected on your ${hw.marketingModel}."
                } else {
                    val top = sec.findings.take(2).joinToString("\n• ") { "${it.title} (${it.evidence})" }
                    "$base\n\nFlagged items to review manually:\n• $top\n\nTip: Sentinel stays 100% Read-Only—use the Settings buttons on Tab 9 to inspect or disable unrecognized access."
                }
            }
            listOf("battery", "hot", "heat", "warm", "drain", "charge", "temp", "overheat").any { it in q } -> {
                "Your ${hw.marketingModel} battery is at ${hw.batteryPct}% (${hw.batteryHealthLabel}), ${String.format(Locale.US, "%.1f", hw.batteryTempC)}°C, ${hw.batteryVoltageMv} mV, thermal state: ${hw.thermalStatusLabel}.\n\nTo extend phone/tablet battery lifespan:\n1. Keep everyday charging between 20%–80% when possible.\n2. Avoid fast-charging while gaming in a thick case (heat >40°C accelerates Li-Ion wear).\n3. Lower screen brightness or drop from ${hw.maxSupportedHz}Hz to 60Hz when on low power."
            }
            listOf("game", "fps", "hz", "lag", "stutter", "refresh", "pubg", "genshin", "cod").any { it in q } -> {
                "Your ${hw.marketingModel} runs a ${hw.activeHz}Hz active display (up to ${hw.maxSupportedHz}Hz) powered by ${hw.socChip} (${hw.cpuCores} cores) and ${String.format(Locale.US, "%.1f", hw.ramAvailableGb)} GB free RAM.\n\n120Hz drops frame time to 8.3ms vs 16.7ms at 60Hz. Keep storage >=15% free (currently ${100 - hw.storageUsedPct}% free) and keep thermal status cool (${hw.thermalStatusLabel}) for zero mid-match throttling!"
            }
            listOf("storage", "space", "full", "memory", "ram", "slow").any { it in q } -> {
                "Flash storage: ${String.format(Locale.US, "%.1f", hw.storageFreeGb)} GB free of ${String.format(Locale.US, "%.1f", hw.storageTotalGb)} GB (${hw.storageUsedPct}% full).\nRAM: ${String.format(Locale.US, "%.1f", hw.ramAvailableGb)} GB available of ${String.format(Locale.US, "%.1f", hw.ramTotalGb)} GB (${hw.ramUsedPct}% used).\n\nKeep at least 15–20% internal flash free so UFS/NVMe wear-leveling stays fast during OS updates and app caching."
            }
            listOf("repair", "clean", "care", "diy", "port", "speaker", "usb").any { it in q } -> {
                "For safe DIY care on your ${hw.marketingModel}:\n• Clean USB-C port lint gently with a dry wooden or plastic toothpick (never metal pins).\n• Do NOT blow compressed air directly into mic pinholes.\n• Wipe screen/mesh with a lightly damp 70% isopropyl microfiber cloth.\n• Use Tab 6's Left/Right/Bass speaker test and Multi-Touch pad to verify hardware after cleaning!"
            }
            else -> {
                "Hi! I'm Silent Hunter Mobile for your ${hw.marketingModel} (${hw.formFactor}).\n• Hardware Health: ${hw.overallHealthScore}/100 • Battery ${hw.batteryPct}% (${String.format(Locale.US, "%.1f", hw.batteryTempC)}°C) • ${hw.activeHz}Hz\n• Security Sentinel: ${sec.score}/100 (10 Vectors, Patch Gen #${sec.patchGeneration})\n\nAsk me about battery drain, overheating, 120Hz gaming FPS, storage health, suspicious remote-control/sideloaded apps, or safe DIY phone care!"
            }
        }
    }
}
