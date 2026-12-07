import SwiftUI
import UIKit

struct PulseCard<Content: View>: View {
    let theme: ThemePreset
    var border: Color?
    @ViewBuilder let content: () -> Content

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            content()
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(14)
        .background(theme.cardColor)
        .overlay(
            RoundedRectangle(cornerRadius: 16)
                .stroke(border ?? theme.borderColor, lineWidth: 1)
        )
        .cornerRadius(16)
    }
}

struct OverviewIosTab: View {
    @ObservedObject var model: HandHeldViewModel

    var body: some View {
        PulseCard(theme: model.theme, border: model.theme.accentColor.opacity(0.45)) {
            HStack(spacing: 12) {
                VStack(alignment: .leading, spacing: 4) {
                    Text("DETECTED \(model.hw.formFactor.uppercased())")
                        .font(.system(size: 10, weight: .heavy, design: .monospaced))
                        .foregroundColor(model.theme.accentColor)
                    Text(model.hw.marketingModel)
                        .font(.title3.weight(.black))
                        .foregroundColor(model.theme.textPrimary)
                    Text("\(model.hw.chipName) • \(model.hw.osVersion)")
                        .font(.caption)
                        .foregroundColor(model.theme.textMuted)
                    HStack {
                        Text("Health \(model.hw.healthScore)/100").font(.caption.bold()).foregroundColor(.green)
                        Text("Security \(model.sec.score)/100").font(.caption.bold()).foregroundColor(model.theme.accentColor)
                    }
                }
                Spacer()
                Image(systemName: model.hw.isIpad ? "ipad.landscape" : "iphone.gen3")
                    .font(.system(size: 44))
                    .foregroundColor(model.theme.accentColor)
            }
            Button("Run Full Hardware & Security Rescan") {
                model.rescan(recordHistory: true)
            }
            .buttonStyle(.borderedProminent)
            .tint(.green)
        }

        PulseCard(theme: model.theme) {
            Text("SUBSYSTEM TELEMETRY")
                .font(.system(size: 10, weight: .bold, design: .monospaced))
                .foregroundColor(model.theme.accentColor)
            row("Battery", "\(model.hw.batteryPct)% (\(model.hw.batteryStateLabel))")
            row("Thermals", model.hw.thermalStateLabel)
            row("RAM & Cores", "\(String(format: "%.1f", model.hw.ramTotalGb)) GB • \(model.hw.cpuCores) Cores")
            row("Flash Storage", "\(String(format: "%.1f", model.hw.storageFreeGb)) GB free / \(String(format: "%.1f", model.hw.storageTotalGb)) GB")
            row("Display", "\(model.hw.displayQualityTier) (\(model.hw.displayWidthPx)x\(model.hw.displayHeightPx) @ \(model.hw.maxHz)Hz)")
            row("Audio", model.hw.speakerTier)
            row("Network", "\(model.hw.networkTransport)\(model.hw.vpnActive ? " (VPN Active)" : "")")
        }

        if model.detailLevel == .advanced {
            PulseCard(theme: model.theme) {
                Text("ENGINEER TELEMETRY")
                    .font(.system(size: 10, weight: .bold, design: .monospaced))
                    .foregroundColor(model.theme.accentColor)
                Text("Model Identifier: \(model.hw.rawIdentifier) • Uptime: \(String(format: "%.1f", model.hw.uptimeHours))h • Low Power: \(model.hw.lowPowerMode ? "ON" : "OFF")")
                    .font(.caption.monospaced())
                    .foregroundColor(model.theme.textMuted)
            }
        }
    }

    private func row(_ k: String, _ v: String) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(k).font(.caption2.bold()).foregroundColor(model.theme.textMuted)
            Text(v).font(.subheadline.weight(.semibold)).foregroundColor(model.theme.textPrimary)
        }
        .padding(8)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(model.theme.bgColor)
        .cornerRadius(8)
    }
}

struct UpdatesIosTab: View {
    @ObservedObject var model: HandHeldViewModel

    var body: some View {
        PulseCard(theme: model.theme) {
            Text("OS UPDATES & BATTERY CARE")
                .font(.system(size: 10, weight: .bold, design: .monospaced))
                .foregroundColor(model.theme.accentColor)
            Text(model.hw.osVersion).font(.headline.bold()).foregroundColor(model.theme.textPrimary)
            Text("Battery: \(model.hw.batteryPct)% (\(model.hw.batteryStateLabel)) • Thermals: \(model.hw.thermalStateLabel) • Low Power Mode: \(model.hw.lowPowerMode ? "ON" : "OFF")")
                .font(.caption).foregroundColor(model.theme.textMuted)
            Button("Open Official iOS Settings") {
                if let url = URL(string: UIApplication.openSettingsURLString) {
                    UIApplication.shared.open(url)
                }
            }
            .buttonStyle(.borderedProminent)
        }
    }
}

struct SensorsIosTab: View {
    @ObservedObject var model: HandHeldViewModel

    var body: some View {
        PulseCard(theme: model.theme) {
            Text("CORE MOTION & HARDWARE SENSORS")
                .font(.system(size: 10, weight: .bold, design: .monospaced))
                .foregroundColor(model.theme.accentColor)
            ForEach(model.hw.sensors) { s in
                HStack {
                    VStack(alignment: .leading) {
                        Text(s.name).font(.subheadline.bold()).foregroundColor(model.theme.textPrimary)
                        Text(s.detail).font(.caption2).foregroundColor(model.theme.textMuted)
                    }
                    Spacer()
                    Text(s.available ? "ACTIVE ✓" : "N/A")
                        .font(.caption.monospaced().bold())
                        .foregroundColor(s.available ? .green : model.theme.textMuted)
                }
                .padding(8)
                .background(model.theme.bgColor)
                .cornerRadius(8)
            }
        }
    }
}

struct HistoryIosTab: View {
    @ObservedObject var model: HandHeldViewModel

    var body: some View {
        PulseCard(theme: model.theme) {
            Text("SCAN HISTORY & DELTA")
                .font(.system(size: 10, weight: .bold, design: .monospaced))
                .foregroundColor(model.theme.accentColor)
            Button("Capture Snapshot") { model.rescan(recordHistory: true) }
                .buttonStyle(.borderedProminent)
            ForEach(model.history) { h in
                VStack(alignment: .leading, spacing: 2) {
                    Text("\(h.timestamp) • \(h.label)").font(.caption.bold()).foregroundColor(model.theme.textPrimary)
                    Text("Health \(h.healthScore)/100 • Security \(h.securityScore)/100 • Bat \(h.batteryPct)% • Free \(String(format: "%.1f", h.storageFreeGb)) GB")
                        .font(.caption2).foregroundColor(model.theme.textMuted)
                }
                .padding(8)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(model.theme.bgColor)
                .cornerRadius(8)
            }
        }
    }
}

struct DiyIosTab: View {
    @ObservedObject var model: HandHeldViewModel

    var body: some View {
        PulseCard(theme: model.theme) {
            Text("SAFE iPHONE & iPAD DIY CARE")
                .font(.system(size: 10, weight: .bold, design: .monospaced))
                .foregroundColor(model.theme.accentColor)
            tip("Battery Care", "Use Apple's 80% / Optimized Charging limit and keep fast-charging cool below 38°C.")
            tip("Lightning / USB-C Port Cleaning", "Power OFF device and remove pocket lint gently with a wooden toothpick—never metal pins.")
            tip("Speaker & Mic Meshes", "Brush lightly with a soft dry brush; never blast compressed air directly into mic openings.")
        }
    }

    private func tip(_ title: String, _ desc: String) -> some View {
        VStack(alignment: .leading, spacing: 3) {
            Text(title).font(.subheadline.bold()).foregroundColor(.green)
            Text(desc).font(.caption).foregroundColor(model.theme.textPrimary)
        }
        .padding(10)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(model.theme.bgColor)
        .cornerRadius(8)
    }
}

struct LabIosTab: View {
    @ObservedObject var model: HandHeldViewModel
    @State private var stressRunning = false
    @State private var stressLabel = "Ready to run 5-second multi-core thermal CPU bench."
    @State private var touchLoc: CGPoint? = nil

    var body: some View {
        PulseCard(theme: model.theme) {
            Text("CPU STRESS, DEAD-PIXEL, TOUCH, HAPTICS & AUDIO LAB")
                .font(.system(size: 10, weight: .bold, design: .monospaced))
                .foregroundColor(model.theme.accentColor)
            Text(stressLabel).font(.caption).foregroundColor(model.theme.textPrimary)
            Button(stressRunning ? "Stressing CPU..." : "Run 5s CPU Stress Bench") {
                guard !stressRunning else { return }
                stressRunning = true
                stressLabel = "Running 5-second prime stress test..."
                Task {
                    let primes = await AudioHapticsEngine.shared.runCpuStress(seconds: 5.0)
                    stressLabel = "Passed ✓ Computed \(primes) prime checks in 5.0s!"
                    stressRunning = false
                }
            }
            .buttonStyle(.borderedProminent)
            .disabled(stressRunning)

            Button("Launch Full-Screen Dead-Pixel Test") {
                model.showDeadPixel = true
            }
            .buttonStyle(.bordered)

            ZStack {
                RoundedRectangle(cornerRadius: 12)
                    .fill(model.theme.bgColor)
                    .frame(height: 110)
                if let pt = touchLoc {
                    Circle()
                        .fill(model.theme.accentColor.opacity(0.45))
                        .frame(width: 44, height: 44)
                        .position(pt)
                }
                Text(touchLoc == nil ? "Drag finger here to test Touchscreen Digitizer" : "Touch Tracked: (\(Int(touchLoc!.x)), \(Int(touchLoc!.y)))")
                    .font(.caption.bold())
                    .foregroundColor(model.theme.textPrimary)
            }
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { val in touchLoc = val.location }
            )

            HStack {
                Button("Light Haptic") { AudioHapticsEngine.shared.triggerHaptic(heavy: false) }.buttonStyle(.bordered)
                Button("Heavy Haptic") { AudioHapticsEngine.shared.triggerHaptic(heavy: true) }.buttonStyle(.bordered)
            }

            HStack {
                Button("Left L") { AudioHapticsEngine.shared.playTone(mode: "left") }.buttonStyle(.bordered)
                Button("Right R") { AudioHapticsEngine.shared.playTone(mode: "right") }.buttonStyle(.bordered)
                Button("Bass") { AudioHapticsEngine.shared.playTone(mode: "bass") }.buttonStyle(.bordered)
                Button("Chime") { AudioHapticsEngine.shared.playTone(mode: "chime") }.buttonStyle(.bordered)
            }
        }
    }
}

struct GamersIosTab: View {
    @ObservedObject var model: HandHeldViewModel

    var body: some View {
        PulseCard(theme: model.theme) {
            Text("MOBILE & iPAD GAMERS HUB (\(model.hw.maxHz)Hz)")
                .font(.system(size: 10, weight: .bold, design: .monospaced))
                .foregroundColor(model.theme.accentColor)
            Text(model.hw.isProMotion ? "120Hz ProMotion Enabled ✓ (8.3ms frame pacing vs 16.7ms on 60Hz)." : "Standard 60Hz Display (16.7ms frame window).")
                .font(.subheadline.bold())
                .foregroundColor(.green)
            Text("Chip: \(model.hw.chipName) • RAM: \(String(format: "%.1f", model.hw.ramTotalGb)) GB • Free Storage: \(String(format: "%.1f", model.hw.storageFreeGb)) GB • Network: \(model.hw.networkTransport)")
                .font(.caption).foregroundColor(model.theme.textMuted)
        }
    }
}

struct CapabilitiesIosTab: View {
    @ObservedObject var model: HandHeldViewModel

    var body: some View {
        PulseCard(theme: model.theme) {
            Text("APPLE SILICON & DEVICE CAPABILITIES")
                .font(.system(size: 10, weight: .bold, design: .monospaced))
                .foregroundColor(model.theme.accentColor)
            Text(model.hw.marketingModel).font(.title3.bold()).foregroundColor(model.theme.textPrimary)
            Text(model.hw.isIpad
                 ? "iPad Capabilities: Stage Manager / Split View Multitasking, Apple Pencil low-latency canvas, Landscape Stereo Audio."
                 : "iPhone Capabilities: TrueDepth / Secure Enclave Hardware Vault, Taptic Engine, Spatial Dolby Audio.")
                .font(.caption).foregroundColor(model.theme.textPrimary)
        }
    }
}
