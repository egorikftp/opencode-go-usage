import AppKit
import Combine
import Foundation

@MainActor
final class UpdateController: ObservableObject {
    enum Phase: Equatable {
        case idle
        case checking
        case upToDate
        case downloading(LatestRelease)
        case ready(LatestRelease)
        case installing
        case checkFailed
        case downloadFailed
        case installFailed
    }

    @Published private(set) var phase: Phase = .idle

    private let loc: Localization
    private var task: Task<Void, Never>?
    private var downloaded: DownloadedUpdate?
    private var isPrompting = false

    var currentVersion: String {
        Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? "0.1.0"
    }

    init(loc: Localization) {
        self.loc = loc
    }

    func checkAndDownload() {
        switch phase {
        case .ready:
            promptInstall()
            return
        case .checking, .downloading, .installing:
            return
        default:
            break
        }
        phase = .checking
        task?.cancel()
        task = Task { [weak self] in
            guard let self else { return }
            let result = await UpdateChecker.latest(currentVersion: self.currentVersion)
            guard !Task.isCancelled else { return }
            switch result {
            case .failed:
                self.phase = .checkFailed
                self.task = nil
            case .upToDate:
                self.phase = .upToDate
                self.task = nil
            case .available(let release):
                guard release.assetURL != nil else {
                    self.phase = .downloadFailed
                    self.task = nil
                    return
                }
                self.phase = .downloading(release)
                do {
                    let downloaded = try await UpdateInstaller.download(release)
                    guard !Task.isCancelled else { return }
                    self.downloaded = downloaded
                    self.phase = .ready(release)
                    self.task = nil
                    self.promptInstall()
                } catch is CancellationError {
                    // Cancelled by a newer check or app termination.
                } catch {
                    guard !Task.isCancelled else { return }
                    self.phase = .downloadFailed
                    self.task = nil
                }
            }
        }
    }

    func promptInstall() {
        guard case .ready(let release) = phase, !isPrompting else { return }
        isPrompting = true
        let alert = NSAlert()
        alert.messageText = loc.t("updates.ready.title", release.tag)
        alert.informativeText = loc.t("updates.ready.message")
        alert.addButton(withTitle: loc.t("updates.install"))
        alert.addButton(withTitle: loc.t("updates.later"))
        NSApp.activate(ignoringOtherApps: true)
        let response = alert.runModal()
        isPrompting = false
        if response == .alertFirstButtonReturn {
            installAndRestart()
        }
    }

    func installAndRestart() {
        guard case .ready = phase, let downloaded, !isPrompting else { return }
        phase = .installing
        do {
            try UpdateInstaller.installAndRelaunch(downloaded)
            NSApp.terminate(nil)
        } catch {
            phase = .installFailed
        }
    }
}
