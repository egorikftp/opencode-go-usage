import AppKit
import Combine
import SwiftUI

/// Borderless panel that can become key so it receives keyboard focus and clicks.
final class StatusPanel: NSPanel {
    override var canBecomeKey: Bool { true }
    override var canBecomeMain: Bool { false }
}

/// Reports SwiftUI's fitted content size so the borderless panel can resize
/// between the compact status view and the taller settings view.
final class AutoSizingHostingController: NSHostingController<AnyView> {
    var onSizeChange: ((CGSize) -> Void)?
    private var lastReported: CGSize = .zero

    override func viewDidLayout() {
        super.viewDidLayout()
        let size = view.fittingSize
        guard size.width > 0, size.height > 0, size != lastReported else { return }
        lastReported = size
        onSizeChange?(size)
    }
}

struct VisualEffectBackground: NSViewRepresentable {
    let material: NSVisualEffectView.Material
    let blendingMode: NSVisualEffectView.BlendingMode

    func makeNSView(context: Context) -> NSVisualEffectView {
        let view = NSVisualEffectView()
        view.material = material
        view.blendingMode = blendingMode
        view.state = .active
        return view
    }

    func updateNSView(_ nsView: NSVisualEffectView, context: Context) {
        nsView.material = material
        nsView.blendingMode = blendingMode
        nsView.state = .active
    }
}

/// Owns the menu bar status item and its panel, replacing SwiftUI's MenuBarExtra
/// window which can stay non-key and let clicks fall through to windows behind it.
@MainActor
final class StatusMenuController: NSObject {
    private let model: StatusModel
    private let loc: Localization
    private let updater: UpdateController
    private var statusItem: NSStatusItem?
    private var panel: StatusPanel?
    private var hostingController: AutoSizingHostingController?
    private var cancellables = Set<AnyCancellable>()
    private var globalMonitor: Any?
    private var localMonitor: Any?
    private var resignObserver: NSObjectProtocol?
    private var themeObserver: NSObjectProtocol?

    init(model: StatusModel, loc: Localization, updater: UpdateController) {
        self.model = model
        self.loc = loc
        self.updater = updater
    }

    func start() {
        let item = NSStatusBar.system.statusItem(withLength: NSStatusItem.variableLength)
        statusItem = item
        if let button = item.button {
            button.target = self
            button.action = #selector(togglePanel)
            button.toolTip = "OpenCode Go"
            button.setAccessibilityLabel("OpenCode Go")
        }
        createPanel()

        model.$windows
            .sink { [weak self] _ in
                DispatchQueue.main.async { self?.updateStatusItem() }
            }
            .store(in: &cancellables)
        model.$menuBarFormat
            .sink { [weak self] _ in
                DispatchQueue.main.async { self?.updateStatusItem() }
            }
            .store(in: &cancellables)

        themeObserver = DistributedNotificationCenter.default().addObserver(
            forName: NSNotification.Name("AppleInterfaceThemeChangedNotification"),
            object: nil,
            queue: .main
        ) { [weak self] _ in
            DispatchQueue.main.async { self?.updateStatusItem() }
        }
        resignObserver = NotificationCenter.default.addObserver(
            forName: NSApplication.didResignActiveNotification,
            object: nil,
            queue: .main
        ) { [weak self] _ in
            DispatchQueue.main.async { self?.hidePanel() }
        }

        updateStatusItem()
    }

    private func updateStatusItem() {
        guard let button = statusItem?.button else { return }
        switch model.menuBarFormat {
        case .rings:
            if model.windows.isEmpty {
                button.image = nil
                button.imagePosition = .noImage
                button.title = "OC"
                button.font = .monospacedDigitSystemFont(ofSize: NSFont.systemFontSize, weight: .regular)
            } else {
                let dark = button.effectiveAppearance.bestMatch(from: [.darkAqua, .aqua]) != .aqua
                let image = MenuBarRingsRenderer.render(windows: model.windows, dark: dark)
                image.isTemplate = false
                button.image = image
                button.imagePosition = .imageOnly
                button.title = ""
            }
        case .allWindows, .monthOnly:
            button.image = nil
            button.imagePosition = .noImage
            button.title = model.menuLabel
            button.font = .monospacedDigitSystemFont(ofSize: NSFont.systemFontSize, weight: .regular)
        }
    }

    private func createPanel() {
        let panel = StatusPanel(
            contentRect: NSRect(x: 0, y: 0, width: 340, height: 300),
            styleMask: [.borderless, .nonactivatingPanel],
            backing: .buffered,
            defer: false
        )
        panel.isFloatingPanel = true
        panel.level = .statusBar
        panel.backgroundColor = .clear
        panel.isOpaque = false
        panel.hasShadow = true
        panel.hidesOnDeactivate = false
        panel.isReleasedWhenClosed = false
        panel.isMovableByWindowBackground = false
        panel.becomesKeyOnlyIfNeeded = false
        panel.collectionBehavior = [.canJoinAllSpaces, .fullScreenAuxiliary, .transient, .ignoresCycle]
        panel.animationBehavior = .utilityWindow

        let root = AnyView(
            PanelView(model: model)
                .environmentObject(loc)
                .environmentObject(updater)
                .background(VisualEffectBackground(material: .popover, blendingMode: .behindWindow))
                .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                .overlay(
                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                        .strokeBorder(Color.primary.opacity(0.12), lineWidth: 0.5)
                )
        )
        let hosting = AutoSizingHostingController(rootView: root)
        hosting.onSizeChange = { [weak self] size in
            self?.resizePanel(to: size)
        }
        panel.contentViewController = hosting

        self.panel = panel
        self.hostingController = hosting
    }

    private func resizePanel(to size: CGSize) {
        guard let panel else { return }
        let width = ceil(size.width)
        let height = ceil(size.height)
        guard width > 0, height > 0 else { return }
        if panel.frame.width == width, panel.frame.height == height { return }
        let top = panel.frame.maxY
        let left = panel.frame.minX
        panel.setFrame(
            NSRect(x: left, y: top - height, width: width, height: height),
            display: true
        )
    }

    private func refreshPanelSize() {
        guard let hosting = hostingController else { return }
        hosting.view.layoutSubtreeIfNeeded()
        let size = hosting.view.fittingSize
        if size.width > 0, size.height > 0 {
            resizePanel(to: size)
        }
    }

    @objc private func togglePanel() {
        if panel?.isVisible == true {
            hidePanel()
        } else {
            showPanel()
        }
    }

    private func showPanel() {
        guard let panel, let button = statusItem?.button, let buttonWindow = button.window else { return }
        refreshPanelSize()

        let buttonRect = buttonWindow.convertToScreen(button.convert(button.bounds, to: nil))
        let screen = buttonWindow.screen ?? NSScreen.main
        let visible = screen?.visibleFrame ?? NSRect(x: 0, y: 0, width: 1440, height: 900)
        var frame = panel.frame
        frame.origin.x = min(
            max(buttonRect.midX - frame.width / 2, visible.minX + 8),
            visible.maxX - frame.width - 8
        )
        frame.origin.y = max(buttonRect.minY - frame.height - 6, visible.minY + 8)
        panel.setFrame(frame, display: true)

        NSApp.activate(ignoringOtherApps: true)
        panel.makeKeyAndOrderFront(nil)

        removeMonitors()
        globalMonitor = NSEvent.addGlobalMonitorForEvents(
            matching: [.leftMouseDown, .rightMouseDown, .otherMouseDown]
        ) { [weak self] _ in
            DispatchQueue.main.async { self?.hidePanel() }
        }
        localMonitor = NSEvent.addLocalMonitorForEvents(matching: [.keyDown]) { [weak self] event in
            if event.keyCode == 53 { // Escape
                self?.hidePanel()
                return nil
            }
            return event
        }
    }

    private func hidePanel() {
        panel?.orderOut(nil)
        removeMonitors()
    }

    private func removeMonitors() {
        if let globalMonitor {
            NSEvent.removeMonitor(globalMonitor)
            self.globalMonitor = nil
        }
        if let localMonitor {
            NSEvent.removeMonitor(localMonitor)
            self.localMonitor = nil
        }
    }
}

@MainActor
final class AppDelegate: NSObject, NSApplicationDelegate {
    private var menuController: StatusMenuController?

    func applicationDidFinishLaunching(_ notification: Notification) {
        let model = StatusModel()
        let loc = Localization()
        let updater = UpdateController(loc: loc)
        let controller = StatusMenuController(model: model, loc: loc, updater: updater)
        menuController = controller
        controller.start()
        DispatchQueue.main.async {
            updater.checkAndDownload()
        }
    }
}
