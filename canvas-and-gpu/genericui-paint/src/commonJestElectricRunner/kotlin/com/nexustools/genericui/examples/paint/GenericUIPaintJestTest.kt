package com.nexustools.genericui.examples.paint

import com.nexustools.genericui.enums.bootstrap.BootstrapType
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.image.ImageEncodeOptions
import com.nexustools.genericui.image.ImageFormat
import com.nexustools.genericui.image.ImageLoader
import com.nexustools.genericui.image.codec.LibPngCodec
import com.nexustools.genericui.style.css.CssCustomCursor
import com.nexustools.genericui.tests.JestElectricRunner
import com.nexustools.knode.codecs.ReadableByteBuffer
import com.nexustools.knode.codecs.WritableByteBuffer
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import kotlin.math.abs

/**
 * Comprehensive 7-pillar cross-platform `JestElectricRunner` suite for
 * [GenericUIPaintApp] and [GenericUIPaintFragment].
 */
@JestSuite
val genericUIPaintSuite: JestSuiteNode = JestElectricRunner.suite(
    suiteName = "GenericUIPaint Windows 11 Dark-Mode Paint JestElectric Suite",
    visualOnWindows = false
) {
    describe("Shell, Lifecycle, MenuBar Actions, & Standalone Fragment") {
        it("mounts Paint shell, MenuBar actions, ribbon controls, and 131x128 canvas idempotently") {
            val controller = launchApp(visualOnWindows = false) { GenericUIPaintApp() }
            val fragment = controller.app.paintFragment
            fragment.getPreferenceStore().remove(PaintPreferences.PREFERENCE_KEY)
            fragment.handleNewCanvas()

            expect(controller.app.mainWindow.getTitle()).toBe("Untitled - Paint")
            expect(fragment.hasClass("paint-root")).toBe(true)
            expect(fragment.canvasWidthPx).toBe(131)
            expect(fragment.canvasHeightPx).toBe(128)
            expectNode(controller.findById("badge-canvas-size")).toHaveText("131 × 128px")
            expectNode(controller.findById("badge-active-tool")).toHaveText("Tool: BRUSH")
            expectNode(controller.findById("btn-undo")).toBeDisabled()
            expectNode(controller.findById("btn-redo")).toBeDisabled()

            val initialCursor = fragment.paintCanvas.style.cursor as? CssCustomCursor
            expect(initialCursor).toBeNotNull()

            // Exercise MenuBar File/Edit/View commands
            controller.findById("btn-shape-rectangle").performClick()
            fragment.simulateStrokeGesture(listOf(10f to 10f, 60f to 60f))
            expect(fragment.totalStrokeCount).toBe(1)

            controller.clickMenu("Edit", "Undo")
            expect(fragment.totalStrokeCount).toBe(0)
            controller.clickMenu("Edit", "Redo")
            expect(fragment.totalStrokeCount).toBe(1)
            controller.clickMenu("View", "Zoom In")
            expect(fragment.zoomPercent).toBe(125)
            controller.clickMenu("View", "Fit to Window (100%)")
            expect(fragment.zoomPercent).toBe(100)
            controller.clickMenu("View", "Toggle Layers Panel")
            expect(fragment.layersPanelOpen).toBe(true)
            controller.clickMenu("File", "New")
            expect(fragment.totalStrokeCount).toBe(0)

            // Verify standalone Fragment lifecycle & re-mount idempotency
            val standalone = launchFragment { GenericUIPaintFragment() }
            expect(standalone.fragment.canvasWidthPx).toBe(131)
            standalone.pause()
            standalone.resume()
            standalone.fragment.handleNewCanvas()
            expect(standalone.fragment.layers.size).toBe(1)
            standalone.destroy()
        }
    }

    describe("All 9 Tools, 7 Brush Styles, 20 Shapes, Bounded Flood Fill, & Eyedropper") {
        it("exercises all 9 Paint tools, 7 Brush styles, 20-shape gallery, bounded flood fill, and eyedropper") {
            val controller = launchApp(visualOnWindows = false) { GenericUIPaintApp() }
            val fragment = controller.app.paintFragment
            fragment.handleNewCanvas()

            // Verify all 9 PaintTool buttons update activeTool & Bootstrap highlight
            val toolButtons = listOf(
                "btn-tool-selection" to PaintTool.SELECTION,
                "btn-tool-pencil" to PaintTool.PENCIL,
                "btn-tool-fill" to PaintTool.FILL_BUCKET,
                "btn-tool-text" to PaintTool.TEXT,
                "btn-tool-eraser" to PaintTool.ERASER,
                "btn-tool-picker" to PaintTool.COLOR_PICKER,
                "btn-tool-magnifier" to PaintTool.MAGNIFIER,
                "btn-tool-brush" to PaintTool.BRUSH
            )
            for ((btnId, tool) in toolButtons) {
                controller.findById(btnId).performClick()
                expect(fragment.activeTool).toBe(tool)
                expectNode(controller.findById("badge-active-tool")).toHaveText("Tool: ${tool.name}")
            }
            expect(fragment.brushToolButton.bootstrap.type).toBe(BootstrapType.PRIMARY)

            // Select all 7 Brush styles via Select dropdown
            for (brushStyle in PaintBrushStyle.entries) {
                controller.findById("select-brush-style").performSelectValue(brushStyle.name)
                expect(fragment.activeBrushStyle).toBe(brushStyle)
                expect(fragment.activeTool).toBe(PaintTool.BRUSH)
            }

            // Select shapes from 20-shape gallery + toggle Outline / Fill
            expect(PaintShapeType.entries.size).toBe(20)
            controller.findById("btn-shape-oval").performClick()
            expect(fragment.activeTool).toBe(PaintTool.SHAPE)
            expect(fragment.activeShapeType).toBe(PaintShapeType.OVAL)
            controller.findById("btn-shape-five_point_star").performClick()
            expect(fragment.activeShapeType).toBe(PaintShapeType.FIVE_POINT_STAR)

            // Bounded Flood Fill test: draw closed black rectangle [20..90, 20..90], then flood-fill interior red
            controller.findById("btn-shape-rectangle").performClick()
            fragment.updateBrushSize(4)
            fragment.setForegroundColor("#000000")
            if (!fragment.shapeOutlineEnabled) controller.findById("btn-shape-outline").performClick()
            if (fragment.shapeFillEnabled) controller.findById("btn-shape-fill").performClick()
            fragment.simulateStrokeGesture(listOf(20f to 20f, 90f to 90f))

            // Flood fill inside rectangle with #ED1C24
            controller.findById("btn-palette-3").performClick()
            expect(fragment.foregroundHex).toBe("#ED1C24")
            controller.findById("btn-tool-fill").performClick()
            fragment.simulateStrokeGesture(listOf(55f to 55f))

            val filledBuf = fragment.captureCanvasSnapshot()
            val insidePx = filledBuf.getPixel(55, 55)
            val outsidePx = filledBuf.getPixel(5, 5)
            expect(insidePx.r).toBeGreaterThanOrEqual(220)
            expect(insidePx.g).toBeLessThanOrEqual(40)
            expect(insidePx.b).toBeLessThanOrEqual(40)
            // Exterior stays white (#FFFFFF)
            expect(outsidePx.r).toBeGreaterThanOrEqual(250)
            expect(outsidePx.g).toBeGreaterThanOrEqual(250)
            expect(outsidePx.b).toBeGreaterThanOrEqual(250)

            // Selection + Text + Eraser + Eyedropper (Color Picker) + Magnifier
            controller.findById("btn-tool-text").performClick()
            fragment.simulateStrokeGesture(listOf(24f to 105f), textContent = "HI")
            controller.findById("btn-tool-selection").performClick()
            fragment.simulateStrokeGesture(listOf(10f to 10f, 100f to 100f))
            expect(fragment.selectionDimensionsText).toBe("90 × 90px")

            // Eyedropper samples active foreground stroke color back after switching foreground away
            fragment.setForegroundColor("#000000")
            controller.findById("btn-tool-picker").performClick()
            fragment.simulateStrokeGesture(listOf(55f to 55f))
            expect(fragment.foregroundHex).toBe("#ED1C24")

            controller.findById("btn-tool-eraser").performClick()
            fragment.simulateStrokeGesture(listOf(12f to 12f, 20f to 20f))
            controller.findById("btn-tool-magnifier").performClick()
            fragment.simulateStrokeGesture(listOf(30f to 30f))
            expect(fragment.zoomPercent).toBe(200)
        }
    }

    describe("Undo/Redo Pixel Snapshots, Zoom 50%..800%, & Image Transforms") {
        it("verifies multi-step Undo and Redo pixel diff, zoom 50% to 800%, and image transforms") {
            val controller = launchApp(visualOnWindows = false) { GenericUIPaintApp() }
            val fragment = controller.app.paintFragment
            fragment.handleNewCanvas()

            val blankBuf = fragment.captureCanvasSnapshot().copy()

            // Draw Pencil stroke and 5-Point Star
            controller.findById("btn-tool-pencil").performClick()
            fragment.simulateStrokeGesture(listOf(10f to 12f, 45f to 48f, 90f to 64f))
            val afterFirstBuf = fragment.captureCanvasSnapshot().copy()
            expect(countChangedPixels(blankBuf, afterFirstBuf)).toBeGreaterThan(20)

            controller.findById("btn-shape-five_point_star").performClick()
            fragment.simulateStrokeGesture(listOf(25f to 25f, 105f to 105f))
            val afterSecondBuf = fragment.captureCanvasSnapshot().copy()
            expect(countChangedPixels(afterFirstBuf, afterSecondBuf)).toBeGreaterThan(20)

            // Undo star -> pixels match afterFirstBuf
            controller.findById("btn-undo").performClick()
            expect(fragment.totalStrokeCount).toBe(1)
            expect(fragment.redoCount).toBe(1)
            val undoneOneBuf = fragment.captureCanvasSnapshot().copy()
            expect(countChangedPixels(afterFirstBuf, undoneOneBuf)).toBe(0)

            // Undo pencil -> pixels match blankBuf
            controller.findById("btn-undo").performClick()
            expect(fragment.totalStrokeCount).toBe(0)
            expect(fragment.redoCount).toBe(2)
            val undoneAllBuf = fragment.captureCanvasSnapshot().copy()
            expect(countChangedPixels(blankBuf, undoneAllBuf)).toBe(0)

            // Redo both -> pixels match afterSecondBuf
            controller.findById("btn-redo").performClick()
            controller.findById("btn-redo").performClick()
            expect(fragment.totalStrokeCount).toBe(2)
            val redoneAllBuf = fragment.captureCanvasSnapshot().copy()
            expect(countChangedPixels(afterSecondBuf, redoneAllBuf)).toBe(0)

            // Zoom levels 50% .. 800% via Select, Buttons, Slider, and Fit
            for (zoomStr in listOf("50", "100", "200", "400", "800")) {
                controller.findById("select-zoom-percent").performSelectValue(zoomStr)
                expect(fragment.zoomPercent).toBe(zoomStr.toInt())
            }
            controller.findById("btn-zoom-out").performClick()
            expect(fragment.zoomPercent).toBe(775)
            controller.findById("btn-zoom-in").performClick()
            expect(fragment.zoomPercent).toBe(800)
            controller.findById("slider-zoom").performSetSliderValue(150.0)
            expect(fragment.zoomPercent).toBe(150)
            controller.findById("btn-zoom-fit").performClick()
            expect(fragment.zoomPercent).toBe(100)

            // Image transforms: Rotate 90 CW (131x128 -> 128x131), Flip Horizontal, Clean BG, Copilot, Crop
            controller.findById("btn-image-rotate").performClick()
            expect(fragment.canvasWidthPx).toBe(128)
            expect(fragment.canvasHeightPx).toBe(131)
            controller.findById("btn-image-flip").performClick()
            controller.findById("btn-image-remove-bg").performClick()
            expect(fragment.backgroundHex).toBe("#141416")
            controller.findById("btn-copilot-generate").performClick()
            expect(fragment.totalStrokeCount).toBeGreaterThanOrEqual(4)
            controller.findById("btn-tool-selection").performClick()
            fragment.simulateStrokeGesture(listOf(10f to 10f, 90f to 80f))
            controller.findById("btn-image-crop").performClick()
            expect(fragment.canvasWidthPx).toBe(80)
            expect(fragment.canvasHeightPx).toBe(70)
        }
    }

    describe("Palette Swatches, Vertical Sliders, & Layers Panel") {
        it("updates foreground/background palette swatches, custom swatches, sliders, and Layers lifecycle") {
            val controller = launchApp(visualOnWindows = false) { GenericUIPaintApp() }
            val fragment = controller.app.paintFragment
            fragment.handleNewCanvas()

            expect(fragment.foregroundHex).toBe("#000000")
            expect(fragment.backgroundHex).toBe("#FFFFFF")

            controller.findById("btn-palette-3").performClick()
            expect(fragment.foregroundHex).toBe("#ED1C24")
            controller.findById("btn-swatch-background").performClick()
            expect(fragment.editingForegroundColor).toBe(false)
            controller.findById("btn-palette-17").performClick()
            expect(fragment.backgroundHex).toBe("#99D9EA")
            controller.findById("btn-swatch-foreground").performClick()
            expect(fragment.editingForegroundColor).toBe(true)

            // Custom swatch + ColorPicker
            controller.findById("picker-custom-color").performTypeText("#10B981")
            expect(fragment.foregroundHex).toBe("#10B981")
            expect(fragment.customPaletteHex[0]).toBe("#10B981")

            // Left vertical sliders
            controller.findById("slider-brush-size").performSetSliderValue(24.0)
            expect(fragment.brushSizePx).toBe(24)
            expectNode(controller.findById("badge-brush-size")).toHaveText("24px")
            controller.findById("slider-brush-opacity").performSetSliderValue(65.0)
            expect(fragment.brushOpacityPercent).toBe(65)
            expectNode(controller.findById("badge-brush-opacity")).toHaveText("65%")

            // Layers panel add, hide/show, delete, merge down
            controller.findById("btn-toggle-layers").performClick()
            expect(fragment.layersPanelOpen).toBe(true)
            controller.findById("btn-layer-add").performClick()
            controller.findById("btn-layer-add").performClick()
            expect(fragment.layers.size).toBe(3)
            controller.findById("btn-layer-delete").performClick()
            expect(fragment.layers.size).toBe(2)

            controller.findById("btn-shape-oval").performClick()
            fragment.simulateStrokeGesture(listOf(15f to 15f, 80f to 75f))
            controller.findById("btn-layer-toggle-visibility").performClick()
            expect(fragment.activeLayer.visible).toBe(false)
            controller.findById("btn-layer-toggle-visibility").performClick()
            expect(fragment.activeLayer.visible).toBe(true)
            controller.findById("btn-layer-merge-down").performClick()
            expect(fragment.layers.size).toBe(1)
            expect(fragment.activeLayer.strokes.size).toBe(1)
        }
    }

    describe("PNG/BMP Codecs, Binary Project Serialization, & PreferenceStore") {
        it("round-trips PNG and BMP image codecs, binary Writable/Readable streams, malformed headers, and PreferenceStore") {
            val controller = launchApp(visualOnWindows = false) { GenericUIPaintApp() }
            val fragment = controller.app.paintFragment
            fragment.handleNewCanvas()

            // Resize modestly to 160x120 and draw a bold rectangle
            fragment.resizeCanvas(160, 120)
            fragment.setForegroundColor("#00A2E8")
            fragment.setBackgroundColor("#EFE4B0")
            fragment.updateBrushSize(10)
            fragment.updateBrushOpacity(100)
            fragment.selectShape(PaintShapeType.RECTANGLE)
            if (!fragment.shapeFillEnabled) controller.findById("btn-shape-fill").performClick()
            fragment.simulateStrokeGesture(listOf(20f to 20f, 100f to 90f))

            val snapshot = fragment.captureCanvasSnapshot().copy()
            expect(snapshot.width).toBe(160)
            expect(snapshot.height).toBe(120)

            // 1. PNG encode -> header check -> decode round-trip
            val pngBytes = ImageLoader.encode(snapshot, ImageEncodeOptions(format = ImageFormat.PNG))
            expect(ImageFormat.detectFromHeader(pngBytes)).toBe(ImageFormat.PNG)
            val decodedPng = LibPngCodec.decode(pngBytes)
            expect(decodedPng.width).toBe(160)
            expect(decodedPng.height).toBe(120)
            expect(decodedPng.getPixel(5, 5)).toEqual(snapshot.getPixel(5, 5))
            expect(decodedPng.getPixel(50, 50)).toEqual(snapshot.getPixel(50, 50))

            // 2. BMP encode -> header check -> decode round-trip
            val bmpBytes = ImageLoader.encode(snapshot, ImageEncodeOptions(format = ImageFormat.BMP))
            expect(ImageFormat.detectFromHeader(bmpBytes)).toBe(ImageFormat.BMP)
            val decodedBmp = ImageLoader.loadFromBytes(bmpBytes)
            expect(decodedBmp.width).toBe(160)
            expect(decodedBmp.height).toBe(120)
            expect(decodedBmp.getPixel(5, 5)).toEqual(snapshot.getPixel(5, 5))
            expect(decodedBmp.getPixel(50, 50)).toEqual(snapshot.getPixel(50, 50))

            // 3. Binary WritableByteBuffer / ReadableByteBuffer project round-trip + malformed header check
            fragment.addLayer("Overlay Layer")
            fragment.selectShape(PaintShapeType.FIVE_POINT_STAR)
            fragment.simulateStrokeGesture(listOf(40f to 30f, 120f to 100f))

            val writable = WritableByteBuffer()
            fragment.exportCanvasToWritable(writable)
            val serializedBytes = writable.toByteArray()
            expect(serializedBytes.isNotEmpty()).toBe(true)

            fragment.handleNewCanvas()
            expect(fragment.layers.size).toBe(1)
            fragment.importCanvasFromReadable(ReadableByteBuffer(serializedBytes))
            expect(fragment.canvasWidthPx).toBe(160)
            expect(fragment.canvasHeightPx).toBe(120)
            expect(fragment.layers.size).toBe(2)
            expect(fragment.layers[1].name).toBe("Overlay Layer")
            expect(fragment.totalStrokeCount).toBe(2)

            // Malformed magic bytes must fail fast with IllegalArgumentException
            val badWritable = WritableByteBuffer().apply {
                writeInt(0x12345678)
                writeInt(1)
            }
            expect {
                fragment.importCanvasFromReadable(ReadableByteBuffer(badWritable.toByteArray()))
            }.toThrow()

            // 4. PreferenceStore persistence round-trip & cleanup
            val savedPrefs = fragment.savePreferencesToStore()
            expect(savedPrefs.canvasWidthPx).toBe(160)
            fragment.resizeCanvas(131, 128)
            val restoredPrefs = fragment.loadPreferencesFromStore()
            expect(restoredPrefs.canvasWidthPx).toBe(160)
            expect(fragment.foregroundHex).toBe("#00A2E8")
            fragment.getPreferenceStore().remove(PaintPreferences.PREFERENCE_KEY)
        }
    }

    describe("Themes, Responsive Postures, & Visual Pixel Verification") {
        it("switches themes and responsive postures with compact screenshot pixel verification") {
            val controller = launchApp(visualOnWindows = false) { GenericUIPaintApp() }
            val fragment = controller.app.paintFragment
            fragment.handleNewCanvas()
            fragment.generateCopilotArtwork()

            configurePlatformDisplay(widthPx = 1280, heightPx = 800, darkMode = true)
            controller.app.setThemeMode(ThemeMode.DARK)
            pumpMainLooper(32L)
            val darkShot = captureScreenshot(width = 160, height = 120)
            expect(darkShot).toBeNotNull()
            if (darkShot != null) {
                expect(darkShot.width).toBeGreaterThanOrEqual(160)
                expect(darkShot.height).toBeGreaterThanOrEqual(120)
                expect(hasNonUniformPixels(darkShot)).toBe(true)
            }

            configurePlatformDisplay(widthPx = 800, heightPx = 600, darkMode = true)
            pumpMainLooper(16L)
            configurePlatformDisplay(widthPx = 390, heightPx = 844, darkMode = false)
            controller.app.setThemeMode(ThemeMode.LIGHT)
            controller.app.setThemeColor("#2563EB")
            pumpMainLooper(32L)

            val lightShot = captureScreenshot(width = 160, height = 120)
            expect(lightShot).toBeNotNull()
            if (darkShot != null && lightShot != null) {
                expect(countChangedPixels(darkShot, lightShot)).toBeGreaterThan(50)
            }
        }
    }

    describe("JestElectricRunner (Android) Integration") {
        it("verifies JestElectricRunner (Android) view tree, qualifiers, and screenshot capture when running on Android") {
            val controller = launchApp(visualOnWindows = false) { GenericUIPaintApp() }
            val fragment = controller.app.paintFragment
            fragment.handleNewCanvas()
            expect(fragment.canvasWidthPx).toBe(131)

            if (isAndroidRoboElectric) {
                val bridge = roboElectricBridge
                expect(bridge).toBeNotNull()
                if (bridge != null) {
                    bridge.idleMainLooper(16L)
                    val viewTree = bridge.dumpNativeViewTree()
                    expect(viewTree.isNotEmpty()).toBe(true)
                    bridge.setDisplayMetrics(widthDp = 800, heightDp = 480, densityDpi = 160)
                    bridge.setNightMode(dark = true)
                    bridge.idleMainLooper(16L)
                    val androidShot = captureScreenshot(width = 160, height = 120)
                    expect(androidShot).toBeNotNull()
                }
            }
        }
    }
}

private fun countChangedPixels(a: ImageBuffer, b: ImageBuffer): Int {
    val w = minOf(a.width, b.width)
    val h = minOf(a.height, b.height)
    var changed = 0
    for (y in 0 until h) {
        for (x in 0 until w) {
            val pa = a.getPixel(x, y)
            val pb = b.getPixel(x, y)
            if (pa.r != pb.r || pa.g != pb.g || pa.b != pb.b || pa.a != pb.a) {
                changed++
            }
        }
    }
    return changed
}

private fun hasNonUniformPixels(buf: ImageBuffer): Boolean {
    val first = buf.getPixel(0, 0)
    val stepX = (buf.width / 16).coerceAtLeast(1)
    val stepY = (buf.height / 12).coerceAtLeast(1)
    var y = 0
    while (y < buf.height) {
        var x = 0
        while (x < buf.width) {
            val px = buf.getPixel(x, y)
            if (px.r != first.r || px.g != first.g || px.b != first.b) {
                return true
            }
            x += stepX
        }
        y += stepY
    }
    return false
}
