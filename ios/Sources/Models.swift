import Foundation
import SwiftUI

enum DetailLevel: String, CaseIterable, Identifiable {
    case essential = "Essential Only"
    case normal = "Normal"
    case advanced = "Advanced"
    var id: String { rawValue }
}

enum ThemePreset: String, CaseIterable, Identifiable {
    case cyberDark = "Cyber Dark"
    case oledBlack = "True OLED"
    case carbon = "Carbon Metal"
    case cleanDaylight = "Clean Daylight"

    var id: String { rawValue }

    var bgColor: Color {
        switch self {
        case .cyberDark: return Color(red: 9/255, green: 12/255, blue: 18/255)
        case .oledBlack: return Color.black
        case .carbon: return Color(red: 20/255, green: 24/255, blue: 32/255)
        case .cleanDaylight: return Color(red: 241/255, green: 245/255, blue: 249/255)
        }
    }

    var cardColor: Color {
        switch self {
        case .cyberDark: return Color(red: 17/255, green: 22/255, blue: 34/255)
        case .oledBlack: return Color(red: 12/255, green: 16/255, blue: 24/255)
        case .carbon: return Color(red: 30/255, green: 36/255, blue: 48/255)
        case .cleanDaylight: return Color.white
        }
    }

    var accentColor: Color {
        switch self {
        case .cyberDark: return Color(red: 0, green: 210/255, blue: 1)
        case .oledBlack: return Color(red: 16/255, green: 185/255, blue: 129/255)
        case .carbon: return Color(red: 56/255, green: 189/255, blue: 248/255)
        case .cleanDaylight: return Color(red: 2/255, green: 132/255, blue: 199/255)
        }
    }

    var textPrimary: Color {
        self == .cleanDaylight ? Color(red: 15/255, green: 23/255, blue: 42/255) : Color.white
    }

    var textMuted: Color {
        self == .cleanDaylight ? Color(red: 71/255, green: 85/255, blue: 105/255) : Color(red: 148/255, green: 163/255, blue: 184/255)
    }

    var borderColor: Color {
        self == .cleanDaylight ? Color(red: 203/255, green: 213/255, blue: 225/255) : Color(red: 30/255, green: 41/255, blue: 59/255)
    }
}

enum MainTab: Int, CaseIterable, Identifiable {
    case overview = 0
    case updates = 1
    case sensors = 2
    case history = 3
    case diy = 4
    case lab = 5
    case gamers = 6
    case capabilities = 7
    case security = 8

    var id: Int { rawValue }

    var title: String {
        switch self {
        case .overview: return "1. Overview"
        case .updates: return "2. iOS & Power"
        case .sensors: return "3. Sensors"
        case .history: return "4. History"
        case .diy: return "5. DIY Care"
        case .lab: return "6. Test Lab"
        case .gamers: return "7. Gamers"
        case .capabilities: return "8. Special"
        case .security: return "9. Security AI"
        }
    }
}

enum SentinelRisk: String, Codable {
    case healthy = "HEALTHY"
    case warn = "WARN"
    case critical = "CRITICAL"
}

struct SensorItem: Identifiable {
    let id = UUID()
    let name: String
    let detail: String
    let available: Bool
}

struct AppleDeviceSnapshot {
    let timestamp: String
    let formFactor: String
    let marketingModel: String
    let rawIdentifier: String
    let chipName: String
    let osVersion: String
    let cpuCores: Int
    let ramTotalGb: Double
    let storageTotalGb: Double
    let storageFreeGb: Double
    let storageUsedPct: Int
    let batteryPct: Int
    let batteryStateLabel: String
    let lowPowerMode: Bool
    let thermalStateLabel: String
    let displayWidthPx: Int
    let displayHeightPx: Int
    let maxHz: Int
    let displayQualityTier: String
    let speakerTier: String
    let networkTransport: String
    let vpnActive: Bool
    let uptimeHours: Double
    let sensors: [SensorItem]
    let healthScore: Int
    let isProMotion: Bool
    let isIpad: Bool
}

struct HistorySnapshot: Codable, Identifiable {
    let id: String
    let timestamp: String
    let label: String
    let healthScore: Int
    let batteryPct: Int
    let storageFreeGb: Double
    let maxHz: Int
    let securityScore: Int
}

struct SecurityFinding: Identifiable {
    let id = UUID()
    let severity: SentinelRisk
    let vector: String
    let title: String
    let evidence: String
    let whyFlagged: String
    let steps: [String]
}

struct SecurityVectorCard: Identifiable {
    let id: String
    let category: String
    let title: String
    let status: SentinelRisk
    let badge: String
    let summary: String
    let guidance: String
}

struct EvolvedRule: Codable, Identifiable {
    let id: String
    let createdAt: String
    let source: String
    let severity: SentinelRisk
    let target: String
    let condition: String
    let explanation: String
    var hits: Int
}

struct SentinelBrain: Codable {
    var patrolIntervalSec: Int = 300
    var patrolCount: Int = 0
    var lastPatrolAt: String = ""
    var c2FeedIpCount: Int = 0
    var threatDomainCount: Int = 0
    var malwareHashCount: Int = 0
    var patchGeneration: Int = 1
    var lastPatchSummary: String = "Built-in iOS/iPadOS threat rules active — ready to patch 6 global threat feeds"
    var baselineCapturedAt: String = ""
    var baselineLoadedDylibsCount: Int = 0
    var evolvedRules: [EvolvedRule] = []
    var aiBriefing: String = "Autonomous Sentinel Brain initialized in 100% Read-Only Advisory Mode."
}

struct SecurityAuditSnapshot {
    let timestamp: String
    let durationMs: Int
    let isDemoMode: Bool
    let demoTitle: String
    let score: Int
    let verdictLabel: String
    let patchGeneration: Int
    let totalIocsPatched: Int
    let vaultStatus: String
    let vaultSelfHealed: Bool
    let loadedDylibCount: Int
    let suspiciousDylibCount: Int
    let jailbreakFlagged: Bool
    let debuggerAttached: Bool
    let vpnOrProxyFlagged: Bool
    let findings: [SecurityFinding]
    let vectors: [SecurityVectorCard]
    let aiBriefing: String
}

struct ChatMessage: Identifiable {
    let id: UUID
    let isUser: Bool
    let text: String
    let timestamp: String
}

func currentIsoStamp() -> String {
    let df = DateFormatter()
    df.locale = Locale(identifier: "en_US_POSIX")
    df.dateFormat = "yyyy-MM-dd HH:mm:ss"
    return df.string(from: Date())
}
