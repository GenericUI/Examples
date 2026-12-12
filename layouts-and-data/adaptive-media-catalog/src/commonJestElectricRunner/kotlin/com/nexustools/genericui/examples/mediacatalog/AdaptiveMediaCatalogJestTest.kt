package com.nexustools.genericui.examples.mediacatalog

import com.nexustools.genericui.component.layout.HybridLayoutMode
import com.nexustools.genericui.enums.bootstrap.BootstrapSize
import com.nexustools.genericui.enums.bootstrap.BootstrapType
import com.nexustools.genericui.enums.fragment.FragmentState
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.tests.JestElectricRunner
import com.nexustools.genericui.window.WindowConfiguration
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode

/**
 * Comprehensive 7-pillar cross-platform [JestElectricRunner] test suite for
 * [AdaptiveMediaCatalogApp] and [AdaptiveMediaCatalogFragment].
 */
@JestSuite
val adaptiveMediaCatalogSuite: JestSuiteNode = JestElectricRunner.suite(
    suiteName = "Adaptive Media Catalog JestElectric Suite",
    visualOnWindows = false
) {
    describe("Pillar 1 — Shell, HybridColumnFragment Lifecycle & Remount") {
        it("mounts AdaptiveMediaCatalogApp and standalone HybridColumnFragment cleanly with remount and teardown") {
            val firstApp = launchApp(visualOnWindows = false) { AdaptiveMediaCatalogApp() }
            val firstFrag = firstApp.app.catalogFragment
            expect(firstApp.app.mainWindow.getTitle()).toBe("GenericUI — Adaptive Media Catalog")
            expect(firstFrag.state).toBe(FragmentState.RESUMED)
            expect(firstFrag.hybridColumnLayout.columnSpecs.map { it.id })
                .toEqual(listOf("primary", "channels", "queue", "details"))
            firstApp.destroy()

            val secondApp = launchApp(visualOnWindows = false) { AdaptiveMediaCatalogApp() }
            expect(secondApp.app.catalogFragment.state).toBe(FragmentState.RESUMED)
            expect(secondApp.app.catalogFragment !== firstFrag).toBe(true)
            expectNode(secondApp.findById("label-now-playing-title")).toHaveText("Neon Horizon Live")

            val standalone = launchFragment { AdaptiveMediaCatalogFragment() }
            expect(standalone.fragment.state).toBe(FragmentState.RESUMED)
            standalone.pause()
            expect(standalone.fragment.state).toBe(FragmentState.PAUSED)
            standalone.resume()
            expect(standalone.fragment.state).toBe(FragmentState.RESUMED)
            standalone.destroy()
            expect(standalone.fragment.state).toBe(FragmentState.DESTROYED)
        }
    }

    describe("Pillar 2 & 3 — Responsive 3-Posture HybridColumnLayout & Tab Switching") {
        it("adapts across Desktop COLUMNS, Phone Landscape FULLSCREEN, and Phone Portrait SINGLE postures with tab switching") {
            val controller = launchApp(visualOnWindows = false) { AdaptiveMediaCatalogApp() }
            val fragment = controller.app.catalogFragment

            // 1. Desktop / Tablet Landscape posture (1280x800 -> multi-column split)
            configurePlatformDisplay(widthPx = 1280, heightPx = 800)
            expect(fragment.layoutMode).toBe(HybridLayoutMode.COLUMNS)
            expectNode(controller.findById("badge-layout-mode")).toHaveText("COLUMNS")
            expectNode(controller.findById("badge-viewport-size")).toHaveText("1280x800")
            expect(fragment.isFullscreen()).toBe(false)
            expectComponent(controller.findById("catalog-primary-stage").component).toBeVisible()
            expectComponent(controller.findById("tab-pane-channels").component).toBeVisible()
            expectComponent(controller.findById("tab-pane-queue").component).toBeVisible()
            expectComponent(controller.findById("tab-pane-details").component).toBeVisible()

            // 2. Phone Landscape posture (800x390 -> immersive fullscreen primary stage)
            configurePlatformDisplay(widthPx = 800, heightPx = 390)
            controller.findById("btn-posture-phone-landscape").performClick()
            expect(fragment.layoutMode).toBe(HybridLayoutMode.FULLSCREEN)
            expectNode(controller.findById("badge-layout-mode")).toHaveText("FULLSCREEN")
            expectNode(controller.findById("badge-viewport-size")).toHaveText("800x390")
            expect(fragment.isFullscreen()).toBe(true)
            expectComponent(controller.findById("catalog-primary-stage").component).toBeVisible()
            expectComponent(controller.findById("tab-pane-channels").component).toBeHidden()

            // Back press exits fullscreen on phone landscape
            expect(fragment.onBackPressed()).toBe(true)
            expect(fragment.isFullscreen()).toBe(false)

            // 3. Phone Portrait posture (390x844 -> pinned primary top + tabbed secondary panes when supported)
            configurePlatformDisplay(widthPx = 390, heightPx = 844)
            controller.findById("btn-posture-phone-portrait").performClick()
            val expectedPortraitMode = if (fragment.hybridColumnLayout.impl.supportsDynamicViewportSwitching) {
                HybridLayoutMode.SINGLE
            } else {
                HybridLayoutMode.COLUMNS
            }
            expect(fragment.layoutMode).toBe(expectedPortraitMode)
            expectNode(controller.findById("badge-layout-mode")).toHaveText(expectedPortraitMode.name)
            expectNode(controller.findById("badge-viewport-size")).toHaveText("390x844")
            expect(fragment.isFullscreen()).toBe(false)
            if (fragment.hybridColumnLayout.impl.supportsDynamicViewportSwitching) {
                expect(fragment.hybridColumnLayout.topTabBar.entries.size).toBe(3)

                expect(fragment.selectTab("channels")).toBe(true)
                expect(fragment.hybridColumnLayout.activeTabColumnId).toBe("channels")
                expectComponent(controller.findById("tab-pane-channels").component).toBeVisible()

                expect(fragment.selectTab("queue")).toBe(true)
                expect(fragment.hybridColumnLayout.activeTabColumnId).toBe("queue")
                expectComponent(controller.findById("tab-pane-queue").component).toBeVisible()

                expect(fragment.selectTab("details")).toBe(true)
                expect(fragment.hybridColumnLayout.activeTabColumnId).toBe("details")
                expectComponent(controller.findById("tab-pane-details").component).toBeVisible()
                expect(fragment.selectTab("missing-tab")).toBe(false)
            } else {
                expect(fragment.selectTab("missing-tab")).toBe(false)
            }

            // 4. Return to Desktop Split posture (1280x800)
            configurePlatformDisplay(widthPx = 1280, heightPx = 800)
            controller.findById("btn-posture-desktop").performClick()
            expect(fragment.layoutMode).toBe(HybridLayoutMode.COLUMNS)
            expectNode(controller.findById("badge-viewport-size")).toHaveText("1280x800")
        }
    }

    describe("Pillar 2 & 4 — Channel Selection, Queue Management, Transport & Edge Cases") {
        it("drives channel selection, wrap-around transport, play/pause, and queue deduplication/clear edge cases") {
            val controller = launchApp(visualOnWindows = false) { AdaptiveMediaCatalogApp() }
            val fragment = controller.app.catalogFragment

            // Select channel directly from Channels column
            controller.findById("btn-select-channel-ch-kotlin-conf").performClick()
            expect(fragment.selectedChannel.id).toBe("ch-kotlin-conf")
            expectNode(controller.findById("label-now-playing-title")).toHaveText("Multiplatform UI Architecture")
            expectNode(controller.findById("badge-now-playing-genre")).toHaveText("Engineering")
            expectNode(controller.findById("label-detail-channel-id")).toContainText("ch-kotlin-conf")

            // Invalid channel and duplicate queue edge cases
            expect(fragment.selectChannelById("ch-does-not-exist")).toBe(false)
            expect(fragment.selectedChannel.id).toBe("ch-kotlin-conf")
            expect(fragment.enqueueChannelById("ch-does-not-exist")).toBe(false)
            expect(fragment.playbackQueue.size).toBe(2)

            // Duplicate enqueue of already queued ch-kotlin-conf does not grow queue
            controller.findById("btn-queue-add-current").performClick()
            expect(fragment.playbackQueue.size).toBe(2)

            // Enqueue distinct channel ch-lofi-studio and ch-space-doc
            controller.findById("btn-enqueue-channel-ch-lofi-studio").performClick()
            controller.findById("btn-enqueue-channel-ch-space-doc").performClick()
            expect(fragment.playbackQueue.size).toBe(4)
            expectNode(controller.findById("badge-queue-count")).toHaveText("Queue: 4")
            expectNode(controller.findById("label-queue-summary")).toContainText("Midnight Coding Beats")

            // Play / Pause toggle updates badge and progress bar label
            expectNode(controller.findById("badge-transport-state")).toHaveText("PLAYING")
            controller.findById("btn-transport-play-pause").performClick()
            expect(fragment.isPlaying).toBe(false)
            expectNode(controller.findById("badge-transport-state")).toHaveText("PAUSED")
            expectNode(controller.findById("btn-transport-play-pause")).toHaveText("Play")

            controller.findById("btn-transport-play-pause").performClick()
            expect(fragment.isPlaying).toBe(true)
            expectNode(controller.findById("badge-transport-state")).toHaveText("PLAYING")

            // Skip Next through ch-lofi-studio -> ch-space-doc -> wrap around to ch-synthwave
            controller.findById("btn-transport-next").performClick()
            expect(fragment.selectedChannel.id).toBe("ch-lofi-studio")
            controller.findById("btn-transport-next").performClick()
            expect(fragment.selectedChannel.id).toBe("ch-space-doc")
            controller.findById("btn-transport-next").performClick()
            expect(fragment.selectedChannel.id).toBe("ch-synthwave")

            // Skip Previous from index 0 wraps around to ch-space-doc
            controller.findById("btn-transport-prev").performClick()
            expect(fragment.selectedChannel.id).toBe("ch-space-doc")

            // Clear queue edge case and re-enqueue current channel
            controller.findById("btn-queue-clear").performClick()
            expect(fragment.playbackQueue.size).toBe(0)
            expectNode(controller.findById("badge-queue-count")).toHaveText("Queue: 0")
            expectNode(controller.findById("label-queue-summary")).toHaveText("Queue is empty")

            controller.findById("btn-queue-add-current").performClick()
            expect(fragment.playbackQueue.size).toBe(1)
            expectNode(controller.findById("badge-queue-count")).toHaveText("Queue: 1")
        }
    }

    describe("Pillar 3 — Themes, SCSS Semantic Classes & ComponentBootstrap Isolation") {
        it("switches ThemeMode LIGHT/DARK/AUTO, updates accent color, and verifies SCSS & Bootstrap isolation") {
            val controller = launchApp(visualOnWindows = false) { AdaptiveMediaCatalogApp() }
            val fragment = controller.app.catalogFragment

            expect(controller.app.getThemeMode()).toBe(ThemeMode.AUTO)
            expect(controller.app.getThemeColor()).toBe("#7C3AED")

            controller.app.setThemeMode(ThemeMode.LIGHT)
            expect(controller.app.getThemeMode()).toBe(ThemeMode.LIGHT)
            expect(controller.app.getResolvedTheme()).toBe(ThemeMode.LIGHT)

            controller.app.setThemeMode(ThemeMode.DARK)
            expect(controller.app.getThemeMode()).toBe(ThemeMode.DARK)
            expect(controller.app.getResolvedTheme()).toBe(ThemeMode.DARK)

            controller.app.setThemeColor("#10B981")
            expect(controller.app.getThemeColor()).toBe("#10B981")

            controller.app.setThemeMode(ThemeMode.AUTO)
            expect(controller.app.getThemeMode()).toBe(ThemeMode.AUTO)

            expect(controller.findById("catalog-primary-stage").component?.hasClass("catalog-primary-stage")).toBe(true)
            expect(controller.findByClass("catalog-posture-bar").component).toBeNotNull()
            expect(controller.findByClass("catalog-transport-bar").component).toBeNotNull()
            expect(controller.findById("channel-row-ch-synthwave").component?.hasClass("catalog-channel-row")).toBe(true)

            expect(fragment.desktopPostureButton.bootstrap.type).toBe(BootstrapType.PRIMARY)
            expect(fragment.desktopPostureButton.bootstrap.size).toBe(BootstrapSize.SM)
            expect(fragment.desktopPostureButton.hasClass("btn-primary")).toBe(false)
            expect(fragment.playPauseButton.style.accentColor).toEqual(RgbaColor.fromHex("#7C3AED"))
        }
    }

    describe("Pillar 5 & 7 — Visual Screenshot Rendering & Cross-Platform Pixel Deltas") {
        it("captures non-blank compact screenshots and verifies visual deltas between LIGHT and DARK themes") {
            val controller = launchApp(visualOnWindows = false) { AdaptiveMediaCatalogApp() }
            val fragment = controller.app.catalogFragment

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

            // Posture transition also yields a non-blank screenshot
            fragment.applyViewportPosture(390, 844)
            controller.idleMainLooper(16L)
            val portraitShot = captureScreenshot(width = 160, height = 120)
            expect(portraitShot).toBeNotNull()
            expect(countDistinctSampledColors(portraitShot!!)).toBeGreaterThanOrEqual(2)
        }
    }

    describe("Pillar 6 — Platform Display & Android RoboElectric Integration") {
        it("handles WindowConfiguration transitions and verifies Android RoboElectric qualifiers and native view tree") {
            val controller = launchApp(visualOnWindows = false) { AdaptiveMediaCatalogApp() }
            val fragment = controller.app.catalogFragment

            configurePlatformDisplay(widthPx = 1280, heightPx = 800, densityDpi = 160, darkMode = false)
            fragment.onConfigurationChanged(WindowConfiguration(widthPx = 1280, heightPx = 800, smallestScreenWidthDp = 800))
            expect(fragment.activeViewportConfig.widthPx).toBe(1280)

            configurePlatformDisplay(widthPx = 390, heightPx = 844, densityDpi = 320, darkMode = true)
            fragment.applyViewportPosture(390, 844)
            val expectedReloadedPortraitMode = if (fragment.hybridColumnLayout.impl.supportsDynamicViewportSwitching) {
                HybridLayoutMode.SINGLE
            } else {
                HybridLayoutMode.COLUMNS
            }
            expect(fragment.layoutMode).toBe(expectedReloadedPortraitMode)

            if (isAndroidRoboElectric) {
                val bridge = roboElectricBridge!!
                bridge.setQualifiers("+w1280dp-h800dp-land")
                bridge.setNightMode(false)
                bridge.idleMainLooper(16L)

                bridge.setQualifiers("+w800dp-h390dp-land")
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
