import AppKit
import Foundation

struct DownloadedUpdate {
    let appURL: URL
    let workDir: URL
}

enum UpdateInstallError: Error {
    case missingAsset
    case downloadFailed
    case unpackFailed
    case invalidBundle
    case notWritable
}

enum UpdateInstaller {
    static func download(_ release: LatestRelease) async throws -> DownloadedUpdate {
        guard let assetURL = release.assetURL else {
            throw UpdateInstallError.missingAsset
        }
        var request = URLRequest(url: assetURL)
        request.timeoutInterval = 60
        request.setValue("OpenCodeGoStatus-macOS", forHTTPHeaderField: "User-Agent")
        let (tempURL, response): (URL, URLResponse)
        do {
            (tempURL, response) = try await URLSession.shared.download(for: request)
        } catch {
            throw UpdateInstallError.downloadFailed
        }
        guard let http = response as? HTTPURLResponse, http.statusCode == 200 else {
            throw UpdateInstallError.downloadFailed
        }

        let workDir = FileManager.default.temporaryDirectory
            .appendingPathComponent("ocg-update-\(UUID().uuidString)", isDirectory: true)
        do {
            try FileManager.default.createDirectory(at: workDir, withIntermediateDirectories: true)
            let zipURL = workDir.appendingPathComponent("update.zip")
            try FileManager.default.moveItem(at: tempURL, to: zipURL)
            let extractDir = workDir.appendingPathComponent("extracted", isDirectory: true)
            try FileManager.default.createDirectory(at: extractDir, withIntermediateDirectories: true)
            let appURL = try await Task.detached(priority: .utility) { () throws -> URL in
                try unpack(zipURL: zipURL, into: extractDir)
            }.value
            try? FileManager.default.removeItem(at: zipURL)

            guard let bundle = Bundle(url: appURL),
                  bundle.bundleIdentifier == Bundle.main.bundleIdentifier,
                  let version = bundle.infoDictionary?["CFBundleShortVersionString"] as? String else {
                throw UpdateInstallError.invalidBundle
            }
            let expectedVersion = release.tag.hasPrefix("v")
                ? String(release.tag.dropFirst())
                : release.tag
            guard version == expectedVersion else {
                throw UpdateInstallError.invalidBundle
            }
            return DownloadedUpdate(appURL: appURL, workDir: workDir)
        } catch {
            try? FileManager.default.removeItem(at: workDir)
            throw error
        }
    }

    private static func unpack(zipURL: URL, into extractDir: URL) throws -> URL {
        let process = Process()
        process.executableURL = URL(fileURLWithPath: "/usr/bin/ditto")
        process.arguments = ["-x", "-k", zipURL.path, extractDir.path]
        try process.run()
        process.waitUntilExit()
        guard process.terminationStatus == 0 else {
            throw UpdateInstallError.unpackFailed
        }
        let appURL = extractDir.appendingPathComponent("OpenCodeGoStatus.app", isDirectory: true)
        guard FileManager.default.fileExists(atPath: appURL.path) else {
            throw UpdateInstallError.unpackFailed
        }
        return appURL
    }

    /// Stages the downloaded app next to the running bundle, then spawns a detached
    /// shell script that waits for this process to exit, swaps the bundle, and reopens it.
    static func installAndRelaunch(_ downloaded: DownloadedUpdate) throws {
        let destination = Bundle.main.bundleURL.standardizedFileURL
        let parent = destination.deletingLastPathComponent()
        guard !destination.path.contains("/AppTranslocation/"),
              FileManager.default.isWritableFile(atPath: parent.path) else {
            throw UpdateInstallError.notWritable
        }

        let stagingRoot = parent.appendingPathComponent(
            ".ocg-update-\(UUID().uuidString)",
            isDirectory: true
        )
        let stagedApp = stagingRoot.appendingPathComponent(destination.lastPathComponent, isDirectory: true)
        let backup = parent.appendingPathComponent(
            ".\(destination.lastPathComponent).backup-\(UUID().uuidString)"
        )
        do {
            try FileManager.default.createDirectory(at: stagingRoot, withIntermediateDirectories: true)
            try FileManager.default.copyItem(at: downloaded.appURL, to: stagedApp)
        } catch {
            try? FileManager.default.removeItem(at: stagingRoot)
            throw UpdateInstallError.notWritable
        }

        let pid = ProcessInfo.processInfo.processIdentifier
        let script = """
        #!/bin/sh
        while kill -0 \(pid) 2>/dev/null; do sleep 0.2; done
        rm -rf \(quote(backup.path))
        if mv \(quote(destination.path)) \(quote(backup.path)); then
          if mv \(quote(stagedApp.path)) \(quote(destination.path)); then
            rm -rf \(quote(backup.path)) \(quote(stagingRoot.path)) \(quote(downloaded.workDir.path))
            open \(quote(destination.path))
          else
            mv \(quote(backup.path)) \(quote(destination.path)) 2>/dev/null
            rm -rf \(quote(stagingRoot.path))
          fi
        else
          rm -rf \(quote(stagingRoot.path))
        fi
        rm -f "$0"
        """
        let scriptURL = FileManager.default.temporaryDirectory
            .appendingPathComponent("ocg-install-\(UUID().uuidString).sh")
        do {
            try script.write(to: scriptURL, atomically: true, encoding: .utf8)
            let process = Process()
            process.executableURL = URL(fileURLWithPath: "/bin/sh")
            process.arguments = [scriptURL.path]
            try process.run()
        } catch {
            try? FileManager.default.removeItem(at: stagingRoot)
            throw UpdateInstallError.notWritable
        }
    }

    private static func quote(_ value: String) -> String {
        "'" + value.replacingOccurrences(of: "'", with: "'\\''") + "'"
    }
}
