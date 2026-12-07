import SwiftUI
import UIKit

@main
struct LegionPulseHandHeldApp: App {
    var body: some Scene {
        WindowGroup {
            HandHeldRootView()
        }
    }
}

struct HandHeldRootView: View {
    @StateObject private var model = HandHeldViewModel()

    var body: some View {
        ZStack(alignment: .bottomTrailing) {
            model.theme.bgColor.ignoresSafeArea()

            VStack(spacing: 0) {
                headerBar
                tabSelector
                ScrollView {
                    VStack(spacing: 12) {
                        switch model.selectedTab {
                        case .overview: OverviewIosTab(model: model)
                        case .updates: UpdatesIosTab(model: model)
                        case .sensors: SensorsIosTab(model: model)
                        case .history: HistoryIosTab(model: model)
                        case .diy: DiyIosTab(model: model)
                        case .lab: LabIosTab(model: model)
                        case .gamers: GamersIosTab(model: model)
                        case .capabilities: CapabilitiesIosTab(model: model)
                        case .security: SecurityIosTab(model: model)
                        }
                    }
                    .padding(14)
                    .padding(.bottom, 76)
                }
            }

            Button {
                model.showChatSheet = true
            } label: {
                HStack(spacing: 6) {
                    Image(systemName: "bubble.left.and.bubble.right.fill")
                    Text("Silent Hunter AI").fontWeight(.bold)
                }
                .font(.caption)
                .padding(.horizontal, 14)
                .padding(.vertical, 10)
                .background(model.theme.accentColor)
                .foregroundColor(Color(red: 9/255, green: 12/255, blue: 18/255))
                .clipShape(Capsule())
                .shadow(radius: 6)
            }
            .padding(16)
        }
        .sheet(isPresented: $model.showChatSheet) {
            SilentHunterChatSheet(model: model)
        }
        .fullScreenCover(isPresented: $model.showDeadPixel) {
            DeadPixelIosTestView(onClose: { model.showDeadPixel = false })
        }
        .task {
            await model.bootAndAutoPatch()
        }
    }

    private var headerBar: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text("LEGION PULSE • HAND HELD v1.00")
                        .font(.system(size: 10, weight: .heavy, design: .monospaced))
                        .foregroundColor(model.theme.accentColor)
                    Text("\(model.hw.marketingModel) (\(model.hw.formFactor))")
                        .font(.headline)
                        .fontWeight(.black)
                        .foregroundColor(model.theme.textPrimary)
                        .lineLimit(1)
                }
                Spacer()
                Button { model.rescan(recordHistory: true) } label: {
                    Image(systemName: "arrow.clockwise.circle.fill")
                        .font(.title3)
                        .foregroundColor(.green)
                }
                Menu {
                    ForEach(ThemePreset.allCases) { tp in
                        Button("\(tp.rawValue)\(model.theme == tp ? " ✓" : "")") { model.theme = tp }
                    }
                } label: {
                    Image(systemName: "paintpalette.fill")
                        .font(.title3)
                        .foregroundColor(model.theme.accentColor)
                }
                ShareLink(item: model.buildShareReportText()) {
                    Image(systemName: "square.and.arrow.up.circle.fill")
                        .font(.title3)
                        .foregroundColor(model.theme.textPrimary)
                }
            }

            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(DetailLevel.allCases) { lvl in
                        Button(lvl.rawValue) {
                            model.detailLevel = lvl
                        }
                        .font(.caption2.bold())
                        .padding(.horizontal, 10)
                        .padding(.vertical, 5)
                        .background(model.detailLevel == lvl ? model.theme.accentColor : model.theme.bgColor)
                        .foregroundColor(model.detailLevel == lvl ? .black : model.theme.textMuted)
                        .clipShape(Capsule())
                    }
                    Text("Security: \(model.sec.score)/100")
                        .font(.caption2.bold())
                        .padding(.horizontal, 10)
                        .padding(.vertical, 5)
                        .background(Color.green.opacity(0.18))
                        .foregroundColor(.green)
                        .clipShape(Capsule())
                        .onTapGesture { model.selectedTab = .security }
                }
            }
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 10)
        .background(model.theme.cardColor)
    }

    private var tabSelector: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(MainTab.allCases) { tab in
                    Button {
                        model.selectedTab = tab
                    } label: {
                        Text(tab == .security ? "\(tab.title) (\(model.sec.score))" : tab.title)
                            .font(.caption.bold())
                            .padding(.horizontal, 12)
                            .padding(.vertical, 7)
                            .background(model.selectedTab == tab ? model.theme.accentColor : model.theme.bgColor)
                            .foregroundColor(model.selectedTab == tab ? .black : model.theme.textMuted)
                            .cornerRadius(10)
                    }
                }
            }
            .padding(.horizontal, 12)
            .padding(.vertical, 8)
        }
        .background(model.theme.cardColor)
    }
}

@MainActor
final class HandHeldViewModel: ObservableObject {
    @Published var theme: ThemePreset = .cyberDark
    @Published var detailLevel: DetailLevel = .normal
    @Published var selectedTab: MainTab = .overview
    @Published var hw: AppleDeviceSnapshot = HardwareProbe.probeDevice()
    @Published var sec: SecurityAuditSnapshot
    @Published var demoMode = "live"
    @Published var isScanning = false
    @Published var showChatSheet = false
    @Published var showDeadPixel = false
    @Published var history: [HistorySnapshot] = []
    @Published var messages: [ChatMessage] = []

    let sentinel = SecuritySentinel()

    init() {
        let initialHw = HardwareProbe.probeDevice()
        self.hw = initialHw
        self.sec = sentinel.runAudit(hw: initialHw, demoMode: "live")
        self.messages = [
            ChatMessage(
                id: UUID(),
                isUser: false,
                text: "Welcome to Silent Hunter Mobile (Hand Held Edition v1.00) on your \(initialHw.marketingModel)! Ask about battery health, thermals, ProMotion 120Hz, DIY care, or Tab 9 Read-Only Security Sentinel.",
                timestamp: currentIsoStamp()
            )
        ]
    }

    func bootAndAutoPatch() async {
        rescan(recordHistory: true)
        await sentinel.syncGlobalThreatIntelFeeds()
        sec = sentinel.runAudit(hw: hw, demoMode: demoMode)
    }

    func rescan(recordHistory: Bool) {
        let freshHw = HardwareProbe.probeDevice()
        let freshSec = sentinel.runAudit(hw: freshHw, demoMode: demoMode)
        hw = freshHw
        sec = freshSec
        if recordHistory {
            let item = HistorySnapshot(
                id: UUID().uuidString,
                timestamp: freshHw.timestamp,
                label: "Live Scan",
                healthScore: freshHw.healthScore,
                batteryPct: freshHw.batteryPct,
                storageFreeGb: freshHw.storageFreeGb,
                maxHz: freshHw.maxHz,
                securityScore: freshSec.score
            )
            history.insert(item, at: 0)
            if history.count > 20 { history = Array(history.prefix(20)) }
        }
    }

    func askSilentHunter(_ query: String) {
        let q = query.lowercased()
        let reply: String
        if q.contains("security") || q.contains("spy") || q.contains("virus") || q.contains("jailbreak") {
            reply = "Security Sentinel checked \(sec.loadedDylibCount) loaded modules, jailbreak paths, VPN/proxy MITM, and Dual-Vault seal (Score: \(sec.score)/100, Patch Gen #\(sec.patchGeneration)). \(sec.verdictLabel)"
        } else if q.contains("battery") || q.contains("hot") || q.contains("temp") {
            reply = "Battery is \(hw.batteryPct)% (\(hw.batteryStateLabel)), Thermal State: \(hw.thermalStateLabel), Low Power Mode: \(hw.lowPowerMode ? "ON" : "OFF"). Avoid heavy 120Hz gaming while fast-charging inside thick cases."
        } else {
            reply = "Silent Hunter Mobile on \(hw.marketingModel): Health \(hw.healthScore)/100 • \(hw.osVersion) • \(hw.maxHz)Hz Display • \(String(format: "%.1f", hw.storageFreeGb)) GB free • Security Sentinel \(sec.score)/100."
        }
        messages.append(ChatMessage(id: UUID(), isUser: true, text: query, timestamp: currentIsoStamp()))
        messages.append(ChatMessage(id: UUID(), isUser: false, text: reply, timestamp: currentIsoStamp()))
    }

    func buildShareReportText() -> String {
        """
        LEGION PULSE - HAND HELD EDITION v1.00 — FULL DIAGNOSTIC REPORT
        Designed by Silent Hunter • Powered by Google Antigravity
        -----------------------------------------------------------
        Device: \(hw.marketingModel) (\(hw.formFactor)) | Chip: \(hw.chipName)
        OS: \(hw.osVersion) | Health Score: \(hw.healthScore)/100
        Battery: \(hw.batteryPct)% (\(hw.batteryStateLabel)) | Thermals: \(hw.thermalStateLabel)
        Display: \(hw.displayWidthPx)x\(hw.displayHeightPx) @ \(hw.maxHz)Hz (\(hw.displayQualityTier))
        RAM: \(String(format: "%.1f", hw.ramTotalGb)) GB | Free Storage: \(String(format: "%.1f", hw.storageFreeGb)) / \(String(format: "%.1f", hw.storageTotalGb)) GB
        Security AI Sentinel (100% Read-Only): \(sec.score)/100 — \(sec.verdictLabel)
        Patched IOCs: \(sec.totalIocsPatched) (Patch Gen #\(sec.patchGeneration)) | Vault: \(sec.vaultStatus)
        """
    }
}
