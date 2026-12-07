import SwiftUI
import UIKit

struct SecurityIosTab: View {
    @ObservedObject var model: HandHeldViewModel

    var body: some View {
        PulseCard(theme: model.theme, border: Color.green.opacity(0.55)) {
            Text("READ-ONLY LOCK • SELF-LEARNING • SELF-PATCHING • SELF-PROTECTING")
                .font(.system(size: 10, weight: .heavy, design: .monospaced))
                .foregroundColor(.green)
            Text("Audits \(model.sec.loadedDylibCount) runtime Mach-O modules, jailbreak paths, HTTP proxy/VPN MITM, and Dual-Vault SHA-256 integrity across \(model.sec.totalIocsPatched) patched threat IOCs — zero modifications to your iPhone/iPad.")
                .font(.caption)
                .foregroundColor(model.theme.textPrimary)
            HStack {
                pill("SCORE", "\(model.sec.score)/100", model.sec.score >= 85 ? .green : .orange)
                pill("PATCH GEN", "#\(model.sec.patchGeneration)", model.theme.accentColor)
                pill("MODULES", "\(model.sec.loadedDylibCount)", .green)
            }
        }

        PulseCard(theme: model.theme) {
            Text(model.sec.isDemoMode ? model.sec.demoTitle : model.sec.verdictLabel)
                .font(.subheadline.weight(.black))
                .foregroundColor(model.sec.score >= 85 ? .green : .red)
            HStack {
                Button("Run Security Scan") {
                    model.demoMode = "live"
                    model.rescan(recordHistory: false)
                }
                .buttonStyle(.borderedProminent)
                .tint(.green)

                Button("Auto-Patch 6 Feeds") {
                    Task {
                        await model.sentinel.syncGlobalThreatIntelFeeds()
                        model.sec = model.sentinel.runAudit(hw: model.hw, demoMode: model.demoMode)
                    }
                }
                .buttonStyle(.bordered)
            }

            Picker("Simulation Mode", selection: Binding(
                get: { model.demoMode },
                set: { newVal in
                    model.demoMode = newVal
                    model.sec = model.sentinel.runAudit(hw: model.hw, demoMode: newVal)
                }
            )) {
                Text("Live Real System").tag("live")
                Text("Demo 1: MITM Proxy").tag("demo_mitm")
                Text("Demo 2: Foreign Dylib").tag("demo_dylib")
            }
            .pickerStyle(.segmented)
        }

        ForEach(model.sec.findings) { f in
            PulseCard(theme: model.theme, border: .red.opacity(0.6)) {
                Text(f.vector).font(.caption2.monospaced().bold()).foregroundColor(.red)
                Text(f.title).font(.subheadline.bold()).foregroundColor(model.theme.textPrimary)
                Text("Evidence: \(f.evidence)").font(.caption2.monospaced()).foregroundColor(model.theme.accentColor)
                Text(f.whyFlagged).font(.caption).foregroundColor(model.theme.textMuted)
                ForEach(f.steps, id: \.self) { st in
                    Text("• \(st)").font(.caption).foregroundColor(model.theme.textPrimary)
                }
            }
        }

        PulseCard(theme: model.theme) {
            Text("AUTONOMOUS BRIEFING & VAULT")
                .font(.system(size: 10, weight: .bold, design: .monospaced))
                .foregroundColor(model.theme.accentColor)
            Text(model.sec.aiBriefing).font(.caption).foregroundColor(model.theme.textPrimary)
            Text("Vault Status: \(model.sec.vaultStatus)").font(.caption2.monospaced()).foregroundColor(.green)
        }

        ForEach(model.sec.vectors) { v in
            PulseCard(theme: model.theme) {
                HStack {
                    Text(v.category).font(.caption2.monospaced().bold()).foregroundColor(model.theme.accentColor)
                    Spacer()
                    Text(v.badge).font(.caption2.monospaced().bold()).foregroundColor(v.status == .healthy ? .green : .orange)
                }
                Text(v.title).font(.subheadline.bold()).foregroundColor(model.theme.textPrimary)
                Text(v.summary).font(.caption2.monospaced()).foregroundColor(model.theme.textMuted)
            }
        }
    }

    private func pill(_ title: String, _ val: String, _ col: Color) -> some View {
        VStack(alignment: .leading) {
            Text(title).font(.system(size: 9, design: .monospaced)).foregroundColor(model.theme.textMuted)
            Text(val).font(.subheadline.weight(.black)).foregroundColor(col)
        }
        .padding(8)
        .background(model.theme.bgColor)
        .cornerRadius(8)
    }
}

struct DeadPixelIosTestView: View {
    let onClose: () -> Void
    @State private var idx = 0
    private let colors: [(String, Color)] = [
        ("Pure Red", .red),
        ("Pure Green", .green),
        ("Pure Blue", .blue),
        ("Pure White (Uniformity)", .white),
        ("True Black (OLED Check)", .black)
    ]

    var body: some View {
        ZStack(alignment: .bottom) {
            colors[idx].1.ignoresSafeArea()
            HStack {
                Text("\(colors[idx].0) — Tap screen to cycle")
                    .font(.caption.bold())
                    .foregroundColor(.white)
                Spacer()
                Button("Exit") { onClose() }.buttonStyle(.borderedProminent)
            }
            .padding()
            .background(Color.black.opacity(0.65))
            .cornerRadius(12)
            .padding(24)
        }
        .onTapGesture {
            if idx < colors.count - 1 { idx += 1 } else { onClose() }
        }
    }
}

struct SilentHunterChatSheet: View {
    @ObservedObject var model: HandHeldViewModel
    @State private var input = ""
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationView {
            VStack {
                ScrollView {
                    VStack(alignment: .leading, spacing: 8) {
                        ForEach(model.messages) { m in
                            VStack(alignment: .leading, spacing: 3) {
                                Text(m.isUser ? "You" : "Silent Hunter Mobile")
                                    .font(.caption2.bold())
                                    .foregroundColor(.cyan)
                                Text(m.text).font(.subheadline)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .padding(10)
                            .background(m.isUser ? Color.cyan.opacity(0.15) : Color.secondary.opacity(0.12))
                            .cornerRadius(10)
                        }
                    }
                    .padding()
                }
                HStack {
                    TextField("Ask about battery, 120Hz, DIY, or security...", text: $input)
                        .textFieldStyle(.roundedBorder)
                    Button("Send") {
                        guard !input.trimmingCharacters(in: .whitespaces).isEmpty else { return }
                        model.askSilentHunter(input)
                        input = ""
                    }
                    .buttonStyle(.borderedProminent)
                }
                .padding()
            }
            .navigationTitle("Silent Hunter Mobile")
            .toolbar {
                ToolbarItem(placement: .navigationBarTrailing) {
                    Button("Done") { dismiss() }
                }
            }
        }
    }
}
