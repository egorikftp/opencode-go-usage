import Foundation
import OpenCodeGoDomain

struct LatestRelease: Equatable {
    let tag: String
    let url: URL
    let assetURL: URL?
}

enum UpdateCheckResult {
    case upToDate
    case available(LatestRelease)
    case failed
}

enum UpdateChecker {
    private static let url = URL(string: "https://api.github.com/repos/egorikftp/opencode-go-usage/releases/latest")!

    static func latest(currentVersion: String) async -> UpdateCheckResult {
        var req = URLRequest(url: url)
        req.timeoutInterval = 10
        req.setValue("application/vnd.github+json", forHTTPHeaderField: "Accept")
        req.setValue("OpenCodeGoStatus-macOS", forHTTPHeaderField: "User-Agent")
        guard let (data, response) = try? await URLSession.shared.data(for: req),
              (response as? HTTPURLResponse)?.statusCode == 200,
              let root = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
              let tag = root["tag_name"] as? String,
              let urlString = root["html_url"] as? String,
              let releaseURL = URL(string: urlString) else {
            return .failed
        }
        if VersionComparator().isNewer(candidate: tag, current: currentVersion) {
            return .available(
                LatestRelease(
                    tag: tag,
                    url: releaseURL,
                    assetURL: macOSAssetURL(in: root, tag: tag)
                )
            )
        }
        return .upToDate
    }

    private static func macOSAssetURL(in root: [String: Any], tag: String) -> URL? {
        let assets = root["assets"] as? [[String: Any]] ?? []
        let candidates = assets.compactMap { asset -> (name: String, url: URL)? in
            guard let name = asset["name"] as? String,
                  let urlString = asset["browser_download_url"] as? String,
                  let url = URL(string: urlString) else { return nil }
            return (name, url)
        }
        let expectedName = "OpenCodeGoStatus-macOS-\(tag).zip"
        if let exact = candidates.first(where: { $0.name == expectedName }) {
            return exact.url
        }
        return candidates.first {
            $0.name.hasPrefix("OpenCodeGoStatus-macOS-") && $0.name.hasSuffix(".zip")
        }?.url
    }
}
