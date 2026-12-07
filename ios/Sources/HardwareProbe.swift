import AVFoundation
import CoreMotion
import Foundation
import Network
import UIKit

enum HardwareProbe {

    private static var currentNetworkDesc = "Wi-Fi / Cellular Active"
    private static var currentVpnGuess = false
    private static let netMonitor = NWPathMonitor()
    private static var monitorStarted = false

    static func startNetworkMonitor() {
        guard !monitorStarted else { return }
        monitorStarted = true
        netMonitor.pathUpdateHandler = { path in
            if path.status == .satisfied {
                if path.usesInterfaceType(.wifi) { currentNetworkDesc = "Wi-Fi Connected" }
                else if path.usesInterfaceType(.cellular) { currentNetworkDesc = "5G / LTE Cellular Data" }
                else if path.usesInterfaceType(.wiredEthernet) { currentNetworkDesc = "USB-C Ethernet" }
                else { currentNetworkDesc = "Connected" }
                currentVpnGuess = path.availableInterfaces.contains { iface in
                    let n = iface.name.lowercased()
                    return n.hasPrefix("utun") || n.hasPrefix("ipsec") || n.hasPrefix("ppp")
                }
            } else {
                currentNetworkDesc = "Offline (No Active Network)"
                currentVpnGuess = false
            }
        }
        netMonitor.start(queue: DispatchQueue.global(qos: .utility))
    }

    static func probeDevice() -> AppleDeviceSnapshot {
        startNetworkMonitor()
        UIDevice.current.isBatteryMonitoringEnabled = true

        var sys = utsname()
        uname(&sys)
        let machineMirror = Mirror(reflecting: sys.machine)
        let rawId = machineMirror.children.reduce("") { acc, element in
            guard let value = element.value as? Int8, value != 0 else { return acc }
            return acc + String(UnicodeScalar(UInt8(value)))
        }

        let isIpad = UIDevice.current.userInterfaceIdiom == .pad
        let formFactor = isIpad ? "iPad Tablet" : "iPhone Smartphone"
        let (friendlyName, chipGuess) = mapAppleModel(rawId: rawId, isIpad: isIpad)

        let proc = ProcessInfo.processInfo
        let cores = max(1, proc.activeProcessorCount)
        let ramGb = Double(proc.physicalMemory) / (1024.0 * 1024.0 * 1024.0)

        var totalDiskGb = 128.0
        var freeDiskGb = 64.0
        if let attrs = try? URL(fileURLWithPath: NSHomeDirectory()).resourceValues(forKeys: [.volumeTotalCapacityKey, .volumeAvailableCapacityForImportantUsageKey]) {
            if let tot = attrs.volumeTotalCapacity { totalDiskGb = Double(tot) / 1_000_000_000.0 }
            if let avail = attrs.volumeAvailableCapacityForImportantUsage { freeDiskGb = Double(avail) / 1_000_000_000.0 }
        }
        let usedPct = totalDiskGb > 0 ? Int((((totalDiskGb - freeDiskGb) / totalDiskGb) * 100.0).rounded()) : 50

        let rawBat = UIDevice.current.batteryLevel
        let batPct = rawBat >= 0 ? Int((rawBat * 100.0).rounded()) : 100
        let batState: String
        switch UIDevice.current.batteryState {
        case .charging: batState = "Charging"
        case .full: batState = "Charged Full"
        case .unplugged: batState = "On Battery"
        default: batState = "Ready"
        }

        let thermalLabel: String
        var healthDeduction = 0
        switch proc.thermalState {
        case .nominal: thermalLabel = "Cool & Nominal"
        case .fair: thermalLabel = "Warm (Fair Load)"
        case .serious:
            thermalLabel = "Hot — Thermal Throttling!"
            healthDeduction += 12
        case .critical:
            thermalLabel = "Critical Overheat!"
            healthDeduction += 22
        @unknown default: thermalLabel = "Nominal"
        }

        if usedPct >= 92 { healthDeduction += 14 }
        else if usedPct >= 85 { healthDeduction += 6 }

        let screen = UIScreen.main
        let pxW = Int(screen.nativeBounds.width)
        let pxH = Int(screen.nativeBounds.height)
        let maxHz = screen.maximumFramesPerSecond
        let shortPx = min(pxW, pxH)
        let displayTier = shortPx >= 1280 ? "2K / Super Retina XDR" : (shortPx >= 1080 ? "FHD+ Super Retina" : "Retina HD Display")
        let speakerTier = isIpad ? "Quad / Dual Wide Landscape Stereo" : "Tuned Dual Dolby / Spatial Stereo"

        let motion = CMMotionManager()
        let sensors = [
            SensorItem(name: "Accelerometer", detail: "3-Axis Motion Sensor", available: motion.isAccelerometerAvailable),
            SensorItem(name: "Gyroscope", detail: "3-Axis Rotation Sensor", available: motion.isGyroAvailable),
            SensorItem(name: "Magnetometer / Compass", detail: "Digital Compass", available: motion.isMagnetometerAvailable),
            SensorItem(name: "Barometer / Altimeter", detail: "Relative Altitude", available: CMAltimeter.isRelativeAltitudeAvailable()),
            SensorItem(name: "Step Counter / Pedometer", detail: "CoreMotion Coprocessor", available: CMPedometer.isStepCountingAvailable())
        ]

        return AppleDeviceSnapshot(
            timestamp: currentIsoStamp(),
            formFactor: formFactor,
            marketingModel: friendlyName,
            rawIdentifier: rawId.isEmpty ? UIDevice.current.model : rawId,
            chipName: chipGuess,
            osVersion: "\(UIDevice.current.systemName) \(UIDevice.current.systemVersion)",
            cpuCores: cores,
            ramTotalGb: ramGb,
            storageTotalGb: totalDiskGb,
            storageFreeGb: freeDiskGb,
            storageUsedPct: max(1, min(99, usedPct)),
            batteryPct: batPct,
            batteryStateLabel: batState,
            lowPowerMode: proc.isLowPowerModeEnabled,
            thermalStateLabel: thermalLabel,
            displayWidthPx: pxW,
            displayHeightPx: pxH,
            maxHz: maxHz,
            displayQualityTier: displayTier,
            speakerTier: speakerTier,
            networkTransport: currentNetworkDesc,
            vpnActive: currentVpnGuess,
            uptimeHours: proc.systemUptime / 3600.0,
            sensors: sensors,
            healthScore: max(20, 100 - healthDeduction),
            isProMotion: maxHz >= 120,
            isIpad: isIpad
        )
    }

    private static func mapAppleModel(rawId: String, isIpad: Bool) -> (String, String) {
        let map: [String: (String, String)] = [
            "iPhone17,1": ("iPhone 16 Pro", "Apple A18 Pro"),
            "iPhone17,2": ("iPhone 16 Pro Max", "Apple A18 Pro"),
            "iPhone17,3": ("iPhone 16", "Apple A18"),
            "iPhone17,4": ("iPhone 16 Plus", "Apple A18"),
            "iPhone16,1": ("iPhone 15 Pro", "Apple A17 Pro"),
            "iPhone16,2": ("iPhone 15 Pro Max", "Apple A17 Pro"),
            "iPhone15,4": ("iPhone 15", "Apple A16 Bionic"),
            "iPhone15,5": ("iPhone 15 Plus", "Apple A16 Bionic"),
            "iPhone15,2": ("iPhone 14 Pro", "Apple A16 Bionic"),
            "iPhone15,3": ("iPhone 14 Pro Max", "Apple A16 Bionic"),
            "iPhone14,7": ("iPhone 14", "Apple A15 Bionic"),
            "iPhone14,2": ("iPhone 13 Pro", "Apple A15 Bionic"),
            "iPhone14,3": ("iPhone 13 Pro Max", "Apple A15 Bionic"),
            "iPad16,3": ("iPad Pro 11-inch (M4)", "Apple M4"),
            "iPad16,5": ("iPad Pro 13-inch (M4)", "Apple M4"),
            "iPad14,3": ("iPad Pro 11-inch (M2)", "Apple M2"),
            "iPad14,5": ("iPad Pro 12.9-inch (M2)", "Apple M2"),
            "iPad14,8": ("iPad Air 11-inch (M2)", "Apple M2"),
            "iPad14,10": ("iPad Air 13-inch (M2)", "Apple M2")
        ]
        if let hit = map[rawId] { return hit }
        return isIpad ? ("Apple iPad (\(rawId))", "Apple Silicon / A-Series") : ("Apple iPhone (\(rawId))", "Apple A-Series Bionic")
    }
}

final class AudioHapticsEngine {
    static let shared = AudioHapticsEngine()
    private var audioEngine: AVAudioEngine?

    func playTone(mode: String) {
        stopAudio()
        let engine = AVAudioEngine()
        let sampleRate = 44100.0
        var phase = 0.0
        let startTime = Date()

        let format = AVAudioFormat(standardFormatWithSampleRate: sampleRate, channels: 2)!
        let src = AVAudioSourceNode { _, _, frameCount, audioBufferList -> OSStatus in
            let abl = UnsafeMutableAudioBufferListPointer(audioBufferList)
            let elapsed = Date().timeIntervalSince(startTime)
            let freq: Double
            switch mode {
            case "left": freq = 523.25
            case "right": freq = 659.25
            case "bass": freq = 55.0 + min(1.5, elapsed) * 80.0
            default: freq = elapsed < 0.35 ? 523.25 : (elapsed < 0.7 ? 659.25 : 783.99)
            }
            let inc = 2.0 * Double.pi * freq / sampleRate
            for f in 0..<Int(frameCount) {
                let sample = Float(sin(phase)) * 0.35
                phase += inc
                if abl.count >= 2 {
                    let lPtr = abl[0].mData?.assumingMemoryBound(to: Float.self)
                    let rPtr = abl[1].mData?.assumingMemoryBound(to: Float.self)
                    lPtr?[f] = (mode == "right") ? 0 : sample
                    rPtr?[f] = (mode == "left") ? 0 : sample
                }
            }
            return noErr
        }

        engine.attach(src)
        engine.connect(src, to: engine.mainMixerNode, format: format)
        try? engine.start()
        audioEngine = engine
        DispatchQueue.main.asyncAfter(deadline: .now() + (mode == "bass" ? 1.5 : 1.1)) { [weak self] in
            self?.stopAudio()
        }
    }

    func stopAudio() {
        audioEngine?.stop()
        audioEngine = nil
    }

    func triggerHaptic(heavy: Bool) {
        let gen = UIImpactFeedbackGenerator(style: heavy ? .heavy : .light)
        gen.prepare()
        gen.impactOccurred()
    }

    func runCpuStress(seconds: Double = 5.0) async -> Int {
        await withCheckedContinuation { cont in
            DispatchQueue.global(qos: .userInitiated).async {
                let stopAt = Date().addingTimeInterval(seconds)
                var primes = 0
                var n = 10000
                while Date() < stopAt {
                    var isP = true
                    var d = 2
                    while d * d <= n {
                        if n % d == 0 { isP = false; break }
                        d += 1
                    }
                    if isP { primes += 1 }
                    n += 1
                }
                cont.resume(returning: primes)
            }
        }
    }
}
