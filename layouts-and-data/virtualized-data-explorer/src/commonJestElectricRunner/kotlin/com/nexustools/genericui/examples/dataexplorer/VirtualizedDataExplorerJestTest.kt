package com.nexustools.genericui.examples.dataexplorer

import com.nexustools.genericui.component.shell.SplitPane
import com.nexustools.genericui.enums.bootstrap.BootstrapSize
import com.nexustools.genericui.enums.bootstrap.BootstrapType
import com.nexustools.genericui.enums.fragment.FragmentState
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.tests.JestElectricRunner
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import kotlinx.coroutines.delay

/**
 * Comprehensive 7-pillar cross-platform [JestElectricRunner] test suite for
 * [VirtualizedDataExplorerApp] and [VirtualizedDataExplorerFragment].
 */
@JestSuite
val virtualizedDataExplorerSuite: JestSuiteNode = JestElectricRunner.suite(
    suiteName = "Virtualized Data Explorer JestElectric Suite",
    visualOnWindows = false
) {
    describe("Pillar 1 & 4 — Shell, SplitPane Resize, Summary Table & Fragment Lifecycle") {
        it("mounts VirtualizedDataExplorerApp, resizes SplitPanes, and handles remount and standalone lifecycle") {
            val firstApp = launchApp(visualOnWindows = false) { VirtualizedDataExplorerApp() }
            val firstFrag = firstApp.app.explorerFragment

            expect(firstApp.app.mainWindow.getTitle()).toBe("GenericUI — Virtualized Data Explorer")
            expect(firstFrag.state).toBe(FragmentState.RESUMED)
            expect(firstFrag.departmentSummaryTable.rows.size).toBe(9)

            // Exercise SplitPane divider resizing
            val splitPanes = firstApp.findAllComponents().filterIsInstance<SplitPane>()
            expect(splitPanes.size).toBe(2)
            var dividerEvents = 0
            splitPanes.first().onDividerPositionChanged = { dividerEvents++ }
            splitPanes.first().dividerPosition = 0.30f
            expect(splitPanes.first().dividerPosition).toBeCloseTo(0.30f, 2)
            expect(dividerEvents).toBeGreaterThanOrEqual(1)
            firstApp.destroy()
            delay(1L)

            val secondApp = launchApp(visualOnWindows = false) { VirtualizedDataExplorerApp() }
            expect(secondApp.app.explorerFragment.state).toBe(FragmentState.RESUMED)
            expect(secondApp.app.explorerFragment !== firstFrag).toBe(true)
            secondApp.destroy()
            delay(1L)

            val standalone = launchFragment { VirtualizedDataExplorerFragment(totalDatasetSize = 250) }
            expect(standalone.fragment.state).toBe(FragmentState.RESUMED)
            expect(standalone.fragment.allRecords.size).toBe(250)
            standalone.pause()
            expect(standalone.fragment.state).toBe(FragmentState.PAUSED)
            standalone.resume()
            expect(standalone.fragment.state).toBe(FragmentState.RESUMED)
            standalone.destroy()
            expect(standalone.fragment.state).toBe(FragmentState.DESTROYED)
        }
    }

    describe("Pillar 2 — 10,000-Row LazyList Bounded Window & Monotonic ViewHolder Recycling") {
        it("maintains bounded child count and monotonic onLoadItem/onUnloadItem counters across 10,000 rows") {
            val controller = launchApp(visualOnWindows = false) { VirtualizedDataExplorerApp() }
            val fragment = controller.app.explorerFragment

            expect(fragment.allRecords.size).toBe(10_000)
            expectNode(controller.findById("badge-total-items")).toHaveText("Total: 10000 / 10000")

            val initialWindow = fragment.getActiveViewportWindow()
            expect(initialWindow.firstVisibleIndex).toBe(0)
            expect(initialWindow.lastVisibleIndex).toBeGreaterThan(5)
            expect(fragment.lazyList.loadedItemCount).toBeLessThan(40)
            expect(fragment.lazyList.children.size).toBe(fragment.lazyList.loadedItemCount)
            expectNode(controller.findById("record-row-1")).toExist()
            expectNode(controller.findById("record-row-5000")).not.toExist()

            val loads0 = fragment.totalLoadEvents
            val unloads0 = fragment.totalUnloadEvents
            expect(loads0).toBeGreaterThan(0)
            expect(unloads0).toBe(0)

            // Jump 1: offset ~20,000px
            val window1 = fragment.scrollViewportTo(20_000f, 480f)
            delay(1L)
            expect(window1.firstVisibleIndex).toBeGreaterThan(300)
            expect(fragment.lazyList.loadedItemCount).toBeLessThan(40)
            val loads1 = fragment.totalLoadEvents
            val unloads1 = fragment.totalUnloadEvents
            expect(loads1).toBeGreaterThan(loads0)
            expect(unloads1).toBeGreaterThan(unloads0)

            // Jump 2: middle (#5000)
            controller.findById("btn-scroll-mid").performClick()
            delay(1L)
            val window2 = fragment.getActiveViewportWindow()
            expect(window2.containsActive(5000)).toBe(true)
            expect(fragment.lazyList.loadedItemCount).toBeLessThan(40)
            val loads2 = fragment.totalLoadEvents
            val unloads2 = fragment.totalUnloadEvents
            expect(loads2).toBeGreaterThan(loads1)
            expect(unloads2).toBeGreaterThan(unloads1)
            expectNode(controller.findById("record-row-1")).not.toExist()
            expectNode(controller.findById("record-row-5001")).toExist()

            // Jump 3: end (#9999)
            controller.findById("btn-scroll-bottom").performClick()
            delay(1L)
            val window3 = fragment.getActiveViewportWindow()
            expect(window3.containsActive(9999)).toBe(true)
            expect(fragment.lazyList.loadedItemCount).toBeLessThan(40)
            expect(fragment.totalLoadEvents).toBeGreaterThan(loads2)
            expect(fragment.totalUnloadEvents).toBeGreaterThan(unloads2)
            expectNode(controller.findById("record-row-10000")).toExist()

            // Return to top and select record #1
            controller.findById("btn-scroll-top").performClick()
            delay(1L)
            expectNode(controller.findById("record-row-1")).toExist()
            controller.findById("btn-select-record-1").performClick()
            expectNode(controller.findById("badge-selected-item"))
                .toHaveText("Selected: #1 Node-00001 (Compute)")
            controller.destroy()
        }
    }

    describe("Pillar 2 & 3 — LazyList, LazyGrid Responsive Columns & TreeView Expand/Collapse") {
        it("switches across LazyList, LazyGrid, and TreeView with bounded virtualization and branch collapse") {
            val controller = launchApp(visualOnWindows = false) { VirtualizedDataExplorerApp() }
            val fragment = controller.app.explorerFragment

            expect(fragment.activeMode).toBe(ExplorerViewMode.LIST)
            expectComponent(fragment.lazyList).toBeVisible()
            expectComponent(fragment.lazyGrid).toBeHidden()
            expectComponent(fragment.treeView).toBeHidden()

            // Switch to LazyGrid and verify bounded grid window + responsive minColumnWidthPx column recalculation
            controller.findById("btn-mode-grid").performClick()
            delay(1L)
            expect(fragment.activeMode).toBe(ExplorerViewMode.GRID)
            expectNode(controller.findById("badge-active-mode")).toHaveText("Mode: GRID")
            expectComponent(fragment.lazyList).toBeHidden()
            expectComponent(fragment.lazyGrid).toBeVisible()
            expect(fragment.lazyGrid.loadedItemCount).toBeLessThan(60)
            expectNode(controller.findById("record-card-1")).toExist()

            expect(fragment.lazyGrid.resolveEffectiveColumns(1200)).toBe(3)
            expect(fragment.lazyGrid.resolveEffectiveColumns(320)).toBe(1)
            fragment.lazyGrid.minColumnWidthPx = 280
            expect(fragment.lazyGrid.resolveEffectiveColumns(1120)).toBe(3)
            expect(fragment.lazyGrid.resolveEffectiveColumns(580)).toBe(2)
            expect(fragment.lazyGrid.resolveEffectiveColumns(390)).toBe(1)

            val unloadsBeforeGridScroll = fragment.totalUnloadEvents
            fragment.scrollToRecordIndex(4500)
            delay(1L)
            expect(fragment.getActiveViewportWindow().containsActive(4500)).toBe(true)
            expect(fragment.totalUnloadEvents).toBeGreaterThan(unloadsBeforeGridScroll)
            expect(fragment.lazyGrid.loadedItemCount).toBeLessThan(60)

            // Switch to TreeView and verify branch expand/collapse + node selection
            controller.findById("btn-mode-tree").performClick()
            delay(1L)
            expect(fragment.activeMode).toBe(ExplorerViewMode.TREE)
            expectNode(controller.findById("badge-active-mode")).toHaveText("Mode: TREE")
            expectComponent(fragment.lazyGrid).toBeHidden()
            expectComponent(fragment.treeView).toBeVisible()
            expect(fragment.treeView.rootNodes.size).toBe(5)

            val initialTreeRows = fragment.treeView.loadedRowIndices.size
            expect(initialTreeRows).toBeLessThan(40)
            val firstRoot = fragment.treeView.rootNodes.first()
            expect(firstRoot.isExpanded).toBe(true)
            fragment.treeView.toggleExpanded(firstRoot)
            delay(1L)
            expect(firstRoot.isExpanded).toBe(false)
            expect(fragment.treeView.loadedRowIndices.size).toBeLessThan(initialTreeRows)

            fragment.treeView.toggleExpanded(firstRoot)
            delay(1L)
            expect(firstRoot.isExpanded).toBe(true)
            expect(fragment.treeView.loadedRowIndices.size).toBe(initialTreeRows)

            // Select node programmatically via TreeView callback
            val targetNode = firstRoot.children.first()
            fragment.treeView.onNodeSelected?.invoke(targetNode)
            expect(fragment.selectedRecord?.id).toBe(targetNode.data?.id)

            controller.findById("btn-mode-list").performClick()
            delay(1L)
            expect(fragment.activeMode).toBe(ExplorerViewMode.LIST)
            expectComponent(fragment.lazyList).toBeVisible()
            controller.destroy()
        }
    }

    describe("Pillar 2 & 4 — Live Search, Category Filter, Empty-Match Boundary & Scroll Reset") {
        it("filters 10,000 records, resets scroll safely, handles 0-match queries, and restores all items") {
            val controller = launchApp(visualOnWindows = false) { VirtualizedDataExplorerApp() }
            val fragment = controller.app.explorerFragment

            // Scroll to middle first, then apply category filter -> scroll window resets safely to 0
            controller.findById("btn-scroll-mid").performClick()
            delay(1L)
            expect(fragment.getActiveViewportWindow().firstVisibleIndex).toBeGreaterThan(100)

            controller.findById("select-category").performSelectValue("Network")
            delay(1L)
            expect(fragment.getFilteredRecords().size).toBe(2_000)
            expect(fragment.getActiveViewportWindow().firstVisibleIndex).toBe(0)
            expectNode(controller.findById("badge-total-items")).toHaveText("Total: 2000 / 10000")

            controller.findById("input-filter").performTypeText("Node-00003")
            delay(1L)
            expect(fragment.getFilteredRecords().size).toBe(1)
            expectNode(controller.findById("badge-total-items")).toHaveText("Total: 1 / 10000")
            controller.findById("btn-select-record-3").performClick()
            expectNode(controller.findById("badge-selected-item"))
                .toHaveText("Selected: #3 Node-00003 (Network)")

            // Empty-match boundary: 0 items rendered and scroll-bottom does not fail
            controller.findById("input-filter").performTypeText("NON_EXISTENT_NODE_XYZ")
            delay(1L)
            expect(fragment.getFilteredRecords().size).toBe(0)
            expect(fragment.lazyList.loadedItemCount).toBe(0)
            expectNode(controller.findById("badge-total-items")).toHaveText("Total: 0 / 10000")
            controller.findById("btn-scroll-bottom").performClick()
            delay(1L)
            expect(fragment.lazyList.loadedItemCount).toBe(0)

            // Reset filter restores full 10,000-row dataset
            controller.findById("btn-clear-filter").performClick()
            delay(1L)
            expect(fragment.getFilteredRecords().size).toBe(10_000)
            expectNode(controller.findById("badge-total-items")).toHaveText("Total: 10000 / 10000")
            expect(fragment.selectRecordById(99999)).toBe(false)
            controller.destroy()
        }
    }

    describe("Pillar 3, 5 & 7 — Themes, SCSS Isolation & Compact Screenshot Visual Deltas") {
        it("verifies LIGHT/DARK/AUTO themes, SCSS classes, and non-blank pixel deltas across modes and themes") {
            val controller = launchApp(visualOnWindows = false) { VirtualizedDataExplorerApp() }
            val fragment = controller.app.explorerFragment

            expect(controller.app.getThemeMode()).toBe(ThemeMode.AUTO)
            expect(fragment.hasClass("explorer-root")).toBe(true)
            expect(controller.findByClass("explorer-toolbar").component).toBeNotNull()
            expect(controller.findByClass("explorer-telemetry-bar").component).toBeNotNull()
            expect(controller.findByClass("explorer-sidebar-card").component).toBeNotNull()
            expect(controller.findByClass("explorer-viewport-card").component).toBeNotNull()
            expect(controller.findByClass("explorer-inspector-card").component).toBeNotNull()

            expect(fragment.modeListButton.bootstrap.type).toBe(BootstrapType.PRIMARY)
            expect(fragment.modeListButton.bootstrap.size).toBe(BootstrapSize.SM)
            expect(fragment.modeListButton.hasClass("btn-primary")).toBe(false)
            expect(fragment.modeListButton.style.accentColor).toEqual(RgbaColor.fromHex("#2563EB"))

            // Compact screenshot non-blank + LIGHT vs DARK pixel delta
            controller.app.setThemeMode(ThemeMode.LIGHT)
            controller.idleMainLooper(16L)
            val lightListShot = captureScreenshot(width = 160, height = 120)
            expect(lightListShot).toBeNotNull()
            expect(lightListShot!!.width).toBeGreaterThanOrEqual(160)
            expect(lightListShot.height).toBeGreaterThanOrEqual(120)
            expect(countDistinctSampledColors(lightListShot)).toBeGreaterThanOrEqual(2)

            controller.app.setThemeMode(ThemeMode.DARK)
            controller.idleMainLooper(16L)
            val darkListShot = captureScreenshot(width = 160, height = 120)
            expect(darkListShot).toBeNotNull()
            expect(countDistinctSampledColors(darkListShot!!)).toBeGreaterThanOrEqual(2)
            expect(countDifferingBytes(lightListShot, darkListShot)).toBeGreaterThan(0)

            // View mode screenshots (GRID & TREE) remain non-blank
            controller.findById("btn-mode-grid").performClick()
            controller.idleMainLooper(16L)
            val gridShot = captureScreenshot(width = 160, height = 120)
            expect(gridShot).toBeNotNull()
            expect(countDistinctSampledColors(gridShot!!)).toBeGreaterThanOrEqual(2)

            controller.findById("btn-mode-tree").performClick()
            controller.idleMainLooper(16L)
            val treeShot = captureScreenshot(width = 160, height = 120)
            expect(treeShot).toBeNotNull()
            expect(countDistinctSampledColors(treeShot!!)).toBeGreaterThanOrEqual(2)

            controller.app.setThemeMode(ThemeMode.AUTO)
            expect(controller.app.getThemeMode()).toBe(ThemeMode.AUTO)
            controller.destroy()
        }
    }

    describe("Pillar 6 — Platform Display & Android RoboElectric View Hierarchy") {
        it("adapts across desktop/mobile display configurations and verifies Android RoboElectric view tree") {
            val controller = launchApp(visualOnWindows = false) { VirtualizedDataExplorerApp() }
            val fragment = controller.app.explorerFragment

            configurePlatformDisplay(widthPx = 1280, heightPx = 820, densityDpi = 160, darkMode = false)
            expect(fragment.lazyGrid.resolveEffectiveColumns(1280)).toBe(3)

            configurePlatformDisplay(widthPx = 390, heightPx = 844, densityDpi = 320, darkMode = true)
            expect(fragment.lazyGrid.resolveEffectiveColumns(390)).toBe(1)

            if (isAndroidRoboElectric) {
                val bridge = roboElectricBridge!!
                bridge.setQualifiers("+w1280dp-h820dp-land")
                bridge.setNightMode(false)
                bridge.idleMainLooper(16L)

                bridge.setQualifiers("+w390dp-h844dp-port")
                bridge.setNightMode(true)
                bridge.idleMainLooper(16L)

                val viewTree = bridge.dumpNativeViewTree()
                expect(viewTree.isNotEmpty()).toBe(true)
                expect(viewTree.contains("FrameLayout")).toBe(true)
            }
            controller.destroy()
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
