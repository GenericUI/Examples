package com.nexustools.genericui.examples.dockstudio

import com.nexustools.genericui.enums.bootstrap.BootstrapSize
import com.nexustools.genericui.enums.bootstrap.BootstrapType
import com.nexustools.genericui.enums.dock.DockPosition
import com.nexustools.genericui.enums.dock.StudioWindowMode
import com.nexustools.genericui.enums.fragment.FragmentState
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.exception.ToolModalWindowsUnsupportedException
import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.tests.JestElectricRunner
import com.nexustools.genericui.window.WindowConfiguration
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode

/**
 * Comprehensive 7-pillar cross-platform [JestElectricRunner] test suite for
 * [DockWorkspaceStudioApp] and [DockWorkspaceStudioFragment].
 */
@JestSuite
val dockWorkspaceStudioSuite: JestSuiteNode = JestElectricRunner.suite(
    suiteName = "Dock Workspace Studio JestElectric Suite",
    visualOnWindows = false
) {
    describe("Pillar 1 — Shell, OverlayDockWorkspaceFragment Lifecycle & Dock TitleBars") {
        it("mounts DockWorkspaceStudioApp, Navbar, DockPanels, TitleBars, and standalone fragment lifecycle cleanly") {
            val firstApp = launchApp(visualOnWindows = false) { DockWorkspaceStudioApp() }
            val firstFrag = firstApp.app.studioFragment

            expect(firstApp.app.mainWindow.getTitle()).toBe("GenericUI — Dock Workspace Studio")
            expect(firstFrag.state).toBe(FragmentState.RESUMED)
            expectNode(firstApp.findById("studio-top-toolbar")).toBeVisible()
            expectComponent(firstFrag.toolboxPanel).toBeVisible()
            expectComponent(firstFrag.propertiesPanel).toBeVisible()
            expectComponent(firstFrag.consolePanel).toBeVisible()
            expectComponent(firstFrag.hudOverlayPanel).toBeVisible()

            expect(firstFrag.toolboxPanel.preferredDockPosition).toBe(DockPosition.LEFT)
            expect(firstFrag.propertiesPanel.preferredDockPosition).toBe(DockPosition.RIGHT)
            expect(firstFrag.consolePanel.preferredDockPosition).toBe(DockPosition.BOTTOM)
            expect(firstFrag.toolboxPanel.getTitleBar()).toBeNotNull()
            expect(firstFrag.propertiesPanel.getTitleBar()).toBeNotNull()
            expect(firstFrag.consolePanel.getTitleBar()).toBeNotNull()
            expect(firstFrag.propertiesPanel.headerActions.any { it.id == "action-reset-zoom" }).toBe(true)
            firstApp.destroy()

            val secondApp = launchApp(visualOnWindows = false) { DockWorkspaceStudioApp() }
            expect(secondApp.app.studioFragment.state).toBe(FragmentState.RESUMED)
            expect(secondApp.app.studioFragment !== firstFrag).toBe(true)

            val standalone = launchFragment { DockWorkspaceStudioFragment() }
            expect(standalone.fragment.state).toBe(FragmentState.RESUMED)
            standalone.pause()
            expect(standalone.fragment.state).toBe(FragmentState.PAUSED)
            standalone.resume()
            expect(standalone.fragment.state).toBe(FragmentState.RESUMED)
            standalone.destroy()
            expect(standalone.fragment.state).toBe(FragmentState.DESTROYED)
        }
    }

    describe("Pillar 2 — Dock/Undock, Collapse/Expand, Floating HUD & Window Modes") {
        it("collapses, expands, detaches, and reattaches DockPanels, toggles HUD, and switches window mode") {
            val controller = launchApp(visualOnWindows = false) { DockWorkspaceStudioApp() }
            val fragment = controller.app.studioFragment

            // Collapse and expand LEFT Toolbox & RIGHT Properties DockPanels
            var collapseCallbacks = 0
            fragment.toolboxPanel.onCollapsedChanged = { collapseCallbacks++ }
            expect(fragment.toolboxPanel.isCollapsed).toBe(false)
            expect(fragment.toolboxPanel.toggleCollapsed()).toBe(true)
            expect(fragment.toolboxPanel.isCollapsed).toBe(true)
            expect(collapseCallbacks).toBe(1)
            expect(fragment.toolboxPanel.toggleCollapsed()).toBe(false)
            expect(fragment.toolboxPanel.isCollapsed).toBe(false)

            expect(fragment.propertiesPanel.toggleCollapsed()).toBe(true)
            expect(fragment.propertiesPanel.toggleCollapsed()).toBe(false)

            // Detach LEFT Toolbox into floating PanelWindow and reattach when supported, or verify fail-fast exception
            expect(fragment.toolboxPanel.isFloating).toBe(false)
            if (fragment.supportsMultiWindowMode) {
                val detachedWin = fragment.detachDockPanel(fragment.toolboxPanel)
                expect(fragment.toolboxPanel.isFloating).toBe(true)
                expect(fragment.detachedPanelWindows.size).toBe(1)
                fragment.reattachPanelWindow(detachedWin, DockPosition.LEFT)
                expect(fragment.toolboxPanel.isFloating).toBe(false)
                expect(fragment.detachedPanelWindows.isEmpty()).toBe(true)
            } else {
                var unsupportedThrown = false
                try {
                    fragment.detachDockPanel(fragment.toolboxPanel)
                } catch (_: ToolModalWindowsUnsupportedException) {
                    unsupportedThrown = true
                }
                expect(unsupportedThrown).toBe(true)
                expect(fragment.toolboxPanel.isFloating).toBe(false)
                expect(fragment.detachedPanelWindows.isEmpty()).toBe(true)
            }

            // Toggle Floating HUD Overlay visibility
            expect(fragment.isHudOverlayVisible).toBe(true)
            expectComponent(fragment.hudOverlayPanel).toBeVisible()
            expectNode(controller.findById("badge-hud-status")).toHaveText("HUD: VISIBLE")

            controller.findById("btn-toggle-hud-overlay").performClick()
            expect(fragment.isHudOverlayVisible).toBe(false)
            expectComponent(fragment.hudOverlayPanel).toBeHidden()
            expectNode(controller.findById("badge-hud-status")).toHaveText("HUD: HIDDEN")

            controller.findById("btn-toggle-hud-overlay").performClick()
            expect(fragment.isHudOverlayVisible).toBe(true)
            expectComponent(fragment.hudOverlayPanel).toBeVisible()

            // Toggle SINGLE_WINDOW_MODE <-> MULTI_WINDOW_MODE (respecting platform multi-window support)
            expect(fragment.windowMode).toBe(StudioWindowMode.SINGLE_WINDOW_MODE)
            expectNode(controller.findById("badge-window-mode")).toHaveText("SINGLE_WINDOW")
            controller.findById("btn-toggle-window-mode").performClick()
            if (fragment.supportsMultiWindowMode) {
                expect(fragment.windowMode).toBe(StudioWindowMode.MULTI_WINDOW_MODE)
                expectNode(controller.findById("badge-window-mode")).toHaveText("MULTI_WINDOW")
                expect(fragment.toolboxPanel.isFloating).toBe(true)
                expect(fragment.propertiesPanel.isFloating).toBe(true)
                expect(fragment.dockWorkspace.panelWindows.isNotEmpty()).toBe(true)

                controller.findById("btn-toggle-window-mode").performClick()
                expect(fragment.windowMode).toBe(StudioWindowMode.SINGLE_WINDOW_MODE)
                expectNode(controller.findById("badge-window-mode")).toHaveText("SINGLE_WINDOW")
                expect(fragment.toolboxPanel.isFloating).toBe(false)
                expect(fragment.propertiesPanel.isFloating).toBe(false)
            } else {
                expect(fragment.windowMode).toBe(StudioWindowMode.SINGLE_WINDOW_MODE)
                expectNode(controller.findById("badge-window-mode")).toHaveText("SINGLE_WINDOW")
            }
        }
    }

    describe("Pillar 2 & 4 — Tools, Document Tabs, Inspector Actions & Closing Last Tab Edge Case") {
        it("switches tools, mutates document inspector state, and handles closing the last tab safely") {
            val controller = launchApp(visualOnWindows = false) { DockWorkspaceStudioApp() }
            val fragment = controller.app.studioFragment

            // Exercise all 4 Toolbox buttons
            controller.findById("btn-tool-brush").performClick()
            expect(fragment.activeToolName).toBe("Brush")
            expectNode(controller.findById("badge-active-tool")).toHaveText("Tool: Brush")

            controller.findById("btn-tool-vector").performClick()
            expect(fragment.activeToolName).toBe("Vector Path")
            controller.findById("btn-tool-zoom").performClick()
            expect(fragment.activeToolName).toBe("Zoom")
            controller.findById("btn-tool-move").performClick()
            expect(fragment.activeToolName).toBe("Move")

            // Zoom in, DockHeaderAction 100% reset, zoom out, and zoom clamping edge cases
            expectNode(controller.findById("label-prop-doc-title")).toHaveText("Document: Hero Banner.gul")
            controller.findById("btn-zoom-in").performClick()
            expectNode(controller.findById("label-prop-zoom")).toHaveText("Zoom: 125%")
            fragment.propertiesPanel.headerActions.first { it.id == "action-reset-zoom" }.onClick.invoke()
            expectNode(controller.findById("label-prop-zoom")).toHaveText("Zoom: 100%")
            controller.findById("btn-zoom-out").performClick()
            expectNode(controller.findById("label-prop-zoom")).toHaveText("Zoom: 75%")
            fragment.updateActiveDocumentZoom(10)
            expectNode(controller.findById("label-prop-zoom")).toHaveText("Zoom: 25%")
            fragment.updateActiveDocumentZoom(1200)
            expectNode(controller.findById("label-prop-zoom")).toHaveText("Zoom: 800%")

            // Add layer updates Properties Inspector & HUD telemetry
            controller.findById("btn-add-layer").performClick()
            expectNode(controller.findById("label-prop-layers")).toHaveText("Layers: 7")
            expectNode(controller.findById("label-hud-telemetry")).toContainText("7 Layers")

            // Switch to doc-2 and open a 3rd tab
            fragment.activateDocument("doc-2")
            expectNode(controller.findById("label-prop-doc-title")).toHaveText("Document: Icon Sheet.gul")
            expectNode(controller.findById("label-prop-layers")).toHaveText("Layers: 12")

            controller.findById("btn-new-doc-tab").performClick()
            expect(fragment.documents.size).toBe(3)
            expectNode(controller.findById("badge-open-tabs")).toHaveText("Tabs: 3")
            expectNode(controller.findById("label-prop-doc-title")).toHaveText("Document: Untitled-3.gul")

            // Close all tabs including the last tab edge case
            controller.findById("btn-close-active-doc").performClick()
            expect(fragment.documents.size).toBe(2)
            controller.findById("btn-close-active-doc").performClick()
            expect(fragment.documents.size).toBe(1)
            controller.findById("btn-close-active-doc").performClick()

            expect(fragment.documents.size).toBe(0)
            expect(fragment.activeDocument).toBeNull()
            expectNode(controller.findById("badge-open-tabs")).toHaveText("Tabs: 0")
            expectNode(controller.findById("badge-active-doc")).toHaveText("Active: None")
            expectNode(controller.findById("label-prop-doc-title")).toHaveText("Document: None")
            expectNode(controller.findById("label-prop-zoom")).toHaveText("Zoom: -")
            expect(fragment.closeActiveStudioDocument()).toBe(false)

            // Recover cleanly by opening a fresh document after empty state
            controller.findById("btn-new-doc-tab").performClick()
            expect(fragment.documents.size).toBe(1)
            expectNode(controller.findById("badge-open-tabs")).toHaveText("Tabs: 1")
            expectNode(controller.findById("label-prop-doc-title")).toHaveText("Document: Untitled-4.gul")
        }
    }

    describe("Pillar 3 — Themes, SCSS Semantic Classes & Responsive Compact Drawers") {
        it("switches ThemeMode LIGHT/DARK/AUTO, verifies SCSS/Bootstrap isolation, and adapts compact drawers") {
            val controller = launchApp(visualOnWindows = false) { DockWorkspaceStudioApp() }
            val fragment = controller.app.studioFragment

            expect(controller.app.getThemeMode()).toBe(ThemeMode.AUTO)
            expect(controller.app.getThemeColor()).toBe("#0EA5E9")
            controller.app.setThemeMode(ThemeMode.LIGHT)
            expect(controller.app.getResolvedTheme()).toBe(ThemeMode.LIGHT)
            controller.app.setThemeMode(ThemeMode.DARK)
            expect(controller.app.getResolvedTheme()).toBe(ThemeMode.DARK)
            controller.app.setThemeColor("#38BDF8")
            expect(controller.app.getThemeColor()).toBe("#38BDF8")
            controller.app.setThemeMode(ThemeMode.AUTO)

            expect(controller.findById("studio-top-toolbar").component?.hasClass("studio-toolbar")).toBe(true)
            expect(controller.findById("doc-canvas-doc-1").component?.hasClass("studio-doc-surface")).toBe(true)
            expect(controller.findById("artboard-canvas-doc-1").component?.hasClass("studio-artboard-canvas")).toBe(true)
            expect(controller.findByClass("studio-hud-overlay").component).toBeNotNull()

            expect(fragment.newDocTabButton.bootstrap.type).toBe(BootstrapType.PRIMARY)
            expect(fragment.newDocTabButton.bootstrap.size).toBe(BootstrapSize.SM)
            expect(fragment.newDocTabButton.hasClass("btn-primary")).toBe(false)
            expect(fragment.closeActiveDocButton.bootstrap.outline).toBe(true)
            expect(fragment.newDocTabButton.style.accentColor).toEqual(RgbaColor.fromHex("#0EA5E9"))

            // Responsive desktop -> compact mobile drawer transition & back-press close
            configurePlatformDisplay(widthPx = 1360, heightPx = 860)
            fragment.onConfigurationChanged(WindowConfiguration(widthPx = 1360, heightPx = 860, smallestScreenWidthDp = 860))
            expect(fragment.isCompactDrawerMode).toBe(false)

            configurePlatformDisplay(widthPx = 390, heightPx = 844)
            fragment.onConfigurationChanged(WindowConfiguration(widthPx = 390, heightPx = 844, smallestScreenWidthDp = 390))
            expect(fragment.isCompactDrawerMode).toBe(true)
            expect(fragment.openMobileDockDrawer(DockPosition.LEFT)).toBe(true)
            expect(fragment.activeMobileDrawerPosition).toBe(DockPosition.LEFT)
            expect(fragment.onBackPressed()).toBe(true)
            expect(fragment.activeMobileDrawerPosition).toBeNull()
        }
    }

    describe("Pillar 5 & 7 — Visual Screenshot Rendering & Theme/Panel Pixel Deltas") {
        it("renders non-blank compact screenshots and verifies pixel deltas across LIGHT and DARK themes") {
            val controller = launchApp(visualOnWindows = false) { DockWorkspaceStudioApp() }

            controller.app.setThemeMode(ThemeMode.LIGHT)
            controller.idleMainLooper(16L)
            val lightShot = captureScreenshot(width = 160, height = 120)
            expect(lightShot).toBeNotNull()
            expect(lightShot!!.width).toBeGreaterThanOrEqual(160)
            expect(lightShot.height).toBeGreaterThanOrEqual(120)
            expect(countDistinctSampledColors(lightShot)).toBeGreaterThanOrEqual(2)

            controller.app.setThemeMode(ThemeMode.DARK)
            controller.idleMainLooper(16L)
            val darkShot = captureScreenshot(width = 160, height = 120)
            expect(darkShot).toBeNotNull()
            expect(countDistinctSampledColors(darkShot!!)).toBeGreaterThanOrEqual(2)
            expect(countDifferingBytes(lightShot, darkShot)).toBeGreaterThan(0)
        }
    }

    describe("Pillar 6 — Platform Display & Android RoboElectric Dock Overlay Checks") {
        it("exercises responsive dock configuration and Android RoboElectric qualifiers and view tree") {
            val controller = launchApp(visualOnWindows = false) { DockWorkspaceStudioApp() }
            val fragment = controller.app.studioFragment

            configurePlatformDisplay(widthPx = 1360, heightPx = 860, densityDpi = 160, darkMode = false)
            fragment.onResize(1360, 860)
            expect(fragment.isCompactDrawerMode).toBe(false)

            configurePlatformDisplay(widthPx = 390, heightPx = 844, densityDpi = 320, darkMode = true)
            fragment.onResize(390, 844)
            expect(fragment.isCompactDrawerMode).toBe(true)

            if (isAndroidRoboElectric) {
                val bridge = roboElectricBridge!!
                bridge.setQualifiers("+w1360dp-h860dp-land")
                bridge.setNightMode(false)
                bridge.idleMainLooper(16L)

                bridge.setQualifiers("+w390dp-h844dp-port")
                bridge.setNightMode(true)
                bridge.idleMainLooper(16L)

                val viewTree = bridge.dumpNativeViewTree()
                expect(viewTree.isNotEmpty()).toBe(true)
                expect(viewTree.contains("FrameLayout")).toBe(true)
            }
        }
    }
}

private fun countDistinctSampledColors(buffer: ImageBuffer): Int {
    val colors = LinkedHashSet<Int>()
    val stepX = (buffer.width / 40).coerceAtLeast(1)
    val stepY = (buffer.height / 30).coerceAtLeast(1)
    var y = 0
    while (y < buffer.height) {
        var x = 0
        while (x < buffer.width) {
            val px = buffer.getPixel(x, y)
            val packed = ((px.r and 0xFF) shl 16) or ((px.g and 0xFF) shl 8) or (px.b and 0xFF)
            colors.add(packed)
            if (colors.size >= 8) return colors.size
            x += stepX
        }
        y += stepY
    }
    return colors.size
}

private fun countDifferingBytes(first: ImageBuffer, second: ImageBuffer): Int {
    val len = minOf(first.bytes.size, second.bytes.size)
    var diff = 0
    var i = 0
    while (i < len) {
        if (first.bytes[i] != second.bytes[i]) {
            diff++
        }
        i++
    }
    return diff
}
