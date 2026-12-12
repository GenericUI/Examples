package com.nexustools.genericui.examples.sketchpad

import com.nexustools.genericui.enums.bootstrap.BootstrapType
import com.nexustools.genericui.enums.css.CssCursor
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.geometry.Point
import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.style.css.CssCornerRadii
import com.nexustools.genericui.style.css.CssCustomCursor
import com.nexustools.genericui.tests.JestElectricRunner
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode

/**
 * Comprehensive 7-pillar cross-platform `JestElectricRunner` suite for
 * [SketchpadApp] and [SketchpadFragment].
 */
@JestSuite
val sketchpadSuite: JestSuiteNode = JestElectricRunner.suite(
    suiteName = "Canvas2D Vector Sketchpad JestElectric Suite",
    visualOnWindows = false
) {
    describe("Shell, Lifecycle, SCSS, & Custom SVG Tool Cursors") {
        it("mounts app shell, TitleBar, custom SVG cursors for all 5 tools, and standalone fragment lifecycle") {
            val controller = launchApp(visualOnWindows = false) { SketchpadApp() }
            val fragment = controller.app.sketchpadFragment

            expect(controller.app.mainWindow.getTitle()).toBe("Canvas2D Vector & Bezier Sketchpad")
            expect(fragment.hasClass("sketchpad-root")).toBe(true)
            expect(fragment.sketchCanvas.hasClass("sketchpad-canvas")).toBe(true)
            expect(fragment.sketchCanvas.style.borderRadius).toEqual(CssCornerRadii.px(8))
            expectNode(controller.findById("badge-active-tool")).toHaveText("Tool: FREEHAND")
            expectNode(controller.findById("badge-shape-count")).toHaveText("Shapes: 0")
            expectNode(controller.findById("btn-undo")).toBeDisabled()
            expectNode(controller.findById("btn-redo")).toBeDisabled()

            // Verify every tool updates Bootstrap state and resolves a valid 24x24 SVG custom cursor
            val expectedTools = listOf(
                Triple("btn-tool-freehand", SketchShapeType.FREEHAND, 3 to 21),
                Triple("btn-tool-rect", SketchShapeType.RECTANGLE, 12 to 12),
                Triple("btn-tool-ellipse", SketchShapeType.ELLIPSE, 12 to 12),
                Triple("btn-tool-line", SketchShapeType.LINE, 12 to 12),
                Triple("btn-tool-bezier", SketchShapeType.BEZIER_CURVE, 12 to 12)
            )
            for ((btnId, tool, hotspot) in expectedTools) {
                controller.findById(btnId).performClick()
                expect(fragment.activeTool).toBe(tool)
                expectNode(controller.findById("badge-active-tool")).toHaveText("Tool: ${tool.name}")
                val cursor = fragment.sketchCanvas.style.cursor as? CssCustomCursor
                expect(cursor).toBeNotNull()
                if (cursor != null) {
                    expect(cursor.hotspotX).toBe(hotspot.first)
                    expect(cursor.hotspotY).toBe(hotspot.second)
                    expect(cursor.fallback).toBe(CssCursor.CROSSHAIR)
                    val bmp = cursor.resolveToImageBuffer()
                    expect(bmp).toBeNotNull()
                    if (bmp != null) {
                        expect(bmp.width).toBe(24)
                        expect(bmp.height).toBe(24)
                    }
                }
            }
            expect(fragment.bezierToolButton.bootstrap.type).toBe(BootstrapType.PRIMARY)
            expect(fragment.freehandToolButton.bootstrap.type).toBe(BootstrapType.SECONDARY)

            // Verify standalone Fragment lifecycle & re-mount idempotency
            val standalone = launchFragment { SketchpadFragment() }
            expect(standalone.fragment.commands.size).toBe(0)
            standalone.pause()
            standalone.resume()
            standalone.fragment.addSampleShape()
            expect(standalone.fragment.commands.size).toBe(1)
            standalone.destroy()
        }
    }

    describe("All 5 Vector Drawing Tools & Canvas2D Pixel Rasterization") {
        it("exercises all 5 drawing tools via pointer gestures and proves Canvas2D pixel rasterization diff") {
            val controller = launchApp(visualOnWindows = false) { SketchpadApp() }
            val fragment = controller.app.sketchpadFragment

            // Capture baseline grid-only Canvas2D buffer
            val cleanBuffer = fragment.captureSnapshotBuffer().copy()
            expect(cleanBuffer.width).toBe(720)
            expect(cleanBuffer.height).toBe(460)

            // 1. Freehand pointer gesture
            controller.findById("btn-tool-freehand").performClick()
            fragment.simulateStrokeGesture(
                listOf(60f to 60f, 95f to 90f, 140f to 75f, 185f to 110f)
            )

            // 2. Rectangle pointer gesture
            controller.findById("btn-tool-rect").performClick()
            fragment.simulateStrokeGesture(
                listOf(220f to 60f, 340f to 150f)
            )

            // 3. Ellipse pointer gesture
            controller.findById("btn-tool-ellipse").performClick()
            fragment.simulateStrokeGesture(
                listOf(420f to 120f, 470f to 170f)
            )

            // 4. Line pointer gesture
            controller.findById("btn-tool-line").performClick()
            fragment.simulateStrokeGesture(
                listOf(80f to 220f, 260f to 310f)
            )

            // 5. Bezier Curve pointer gesture
            controller.findById("btn-tool-bezier").performClick()
            fragment.simulateStrokeGesture(
                listOf(320f to 280f, 390f to 180f, 470f to 360f, 560f to 240f)
            )

            expect(fragment.commands.size).toBe(5)
            expect(fragment.commands.map { it.type }).toEqual(
                listOf(
                    SketchShapeType.FREEHAND,
                    SketchShapeType.RECTANGLE,
                    SketchShapeType.ELLIPSE,
                    SketchShapeType.LINE,
                    SketchShapeType.BEZIER_CURVE
                )
            )
            expect(fragment.commandTable.rows.size).toBe(5)
            expectNode(controller.findById("badge-shape-count")).toHaveText("Shapes: 5")

            // Render VBlank frame and prove pixels changed significantly relative to clean grid
            val drawnBuffer = fragment.captureSnapshotBuffer()
            expect(fragment.renderedFrameCount).toBeGreaterThan(1L)
            expect(countChangedPixels(cleanBuffer, drawnBuffer)).toBeGreaterThan(200)
        }
    }

    describe("Stroke Width, ColorPicker, ColorSwatchBox, & CurveEditor") {
        it("updates stroke width slider, ColorPicker, ColorSwatchBox, and CurveEditor cubic-Bezier taper LUT") {
            val controller = launchApp(visualOnWindows = false) { SketchpadApp() }
            val fragment = controller.app.sketchpadFragment

            // Adjust stroke width via slider
            controller.findById("slider-stroke-width").performSetSliderValue(14.0)
            expect(fragment.activeStrokeWidth).toBe(14f)
            expectNode(controller.findById("badge-stroke-width")).toHaveText("Stroke: 14px")

            // Update color via ColorPicker text/color API
            controller.findById("picker-stroke-color").performTypeText("#10B981")
            expect(fragment.activeColorHex).toBe("#10B981")
            expect(fragment.colorSwatchBox.foregroundColor.toHex(includeAlpha = false).uppercase()).toBe("#10B981")

            // Update color via ColorSwatchBox palette & swap
            expect(fragment.colorSwatchBox.paletteSwatches.size).toBe(8)
            fragment.colorSwatchBox.foregroundColor = RgbaColor.fromHex("#EC4899")
            expect(fragment.activeColorHex).toBe("#EC4899")
            expect(fragment.strokeColorPicker.value.uppercase()).toBe("#EC4899")
            fragment.colorSwatchBox.swapColors()
            expect(fragment.colorSwatchBox.backgroundColor.toHex(includeAlpha = false).uppercase()).toBe("#EC4899")
            fragment.colorSwatchBox.foregroundColor = RgbaColor.fromHex("#F59E0B")

            // Update CurveEditor cubic-Bezier control points and verify LUT + VBlank render
            fragment.curveEditor.controlPoint1 = Point(0.15f, 0.85f)
            fragment.curveEditor.controlPoint2 = Point(0.85f, 0.95f)
            val lut = fragment.curveEditor.sampleLut(64)
            expect(lut.size).toBe(64)
            expect(fragment.curveEditor.sampleCurveY(0.5f) > 0.6f).toBe(true)
            fragment.curveEditor.dispatchVBlankFrame(16.0)
            val curveBuf = fragment.curveEditor.toImageBuffer()
            expect(curveBuf.width).toBe(220)
            expect(curveBuf.height).toBe(180)
            expect(hasNonUniformPixels(curveBuf)).toBe(true)

            // Draw with updated color & stroke width
            controller.findById("btn-tool-rect").performClick()
            controller.findById("btn-add-shape").performClick()
            expect(fragment.commands.last().strokeWidth).toBe(14f)
            expect(fragment.commands.last().colorHex).toBe("#F59E0B")
        }
    }

    describe("Undo/Redo Stack, Redo Truncation, Clear, & Boundary Cases") {
        it("verifies Undo/Redo stack, redo truncation after new stroke, Clear pixel restoration, and boundary gestures") {
            val controller = launchApp(visualOnWindows = false) { SketchpadApp() }
            val fragment = controller.app.sketchpadFragment

            val emptyBuffer = fragment.captureSnapshotBuffer().copy()

            // Boundary checks: empty gesture and undo/redo on empty stack are safe no-ops
            fragment.simulateStrokeGesture(emptyList())
            expect(fragment.commands.size).toBe(0)
            expect(fragment.undo()).toBe(false)
            expect(fragment.redo()).toBe(false)

            // Draw 3 shapes
            controller.findById("btn-add-shape").performClick()
            controller.findById("btn-tool-rect").performClick()
            controller.findById("btn-add-shape").performClick()
            controller.findById("btn-tool-bezier").performClick()
            controller.findById("btn-add-shape").performClick()
            expect(fragment.commands.size).toBe(3)

            // Undo twice -> redo stack has 2
            controller.findById("btn-undo").performClick()
            controller.findById("btn-undo").performClick()
            expect(fragment.commands.size).toBe(1)
            expect(fragment.redoCount).toBe(2)
            expectNode(controller.findById("btn-redo")).toBeEnabled()

            // Redo once -> redo stack has 1
            controller.findById("btn-redo").performClick()
            expect(fragment.commands.size).toBe(2)
            expect(fragment.redoCount).toBe(1)

            // Adding a new stroke truncates the redo stack to 0
            controller.findById("btn-tool-ellipse").performClick()
            controller.findById("btn-add-shape").performClick()
            expect(fragment.commands.size).toBe(3)
            expect(fragment.redoCount).toBe(0)
            expectNode(controller.findById("btn-redo")).toBeDisabled()

            val nonEmptyBuffer = fragment.captureSnapshotBuffer().copy()
            expect(countChangedPixels(emptyBuffer, nonEmptyBuffer)).toBeGreaterThan(100)

            // Clear canvas restores the clean grid buffer
            controller.findById("btn-clear").performClick()
            expect(fragment.commands.size).toBe(0)
            expect(fragment.redoCount).toBe(0)
            expectNode(controller.findById("badge-shape-count")).toHaveText("Shapes: 0")
            expectNode(controller.findById("btn-undo")).toBeDisabled()
            val clearedBuffer = fragment.captureSnapshotBuffer()
            expect(countChangedPixels(emptyBuffer, clearedBuffer)).toBe(0)
        }
    }

    describe("Themes, Responsive Postures, & Visual Pixel Verification") {
        it("switches themes and responsive postures with compact screenshot pixel verification") {
            val controller = launchApp(visualOnWindows = false) { SketchpadApp() }
            val fragment = controller.app.sketchpadFragment
            controller.findById("btn-tool-rect").performClick()
            controller.findById("btn-add-shape").performClick()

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

            // Switch to tablet & mobile postures and Light theme
            configurePlatformDisplay(widthPx = 800, heightPx = 600, darkMode = true)
            pumpMainLooper(16L)
            configurePlatformDisplay(widthPx = 390, heightPx = 844, darkMode = false)
            controller.app.setThemeMode(ThemeMode.LIGHT)
            controller.app.setThemeColor("#10B981")
            pumpMainLooper(32L)

            val lightShot = captureScreenshot(width = 160, height = 120)
            expect(lightShot).toBeNotNull()
            if (darkShot != null && lightShot != null) {
                expect(countChangedPixels(darkShot, lightShot)).toBeGreaterThan(50)
            }
            expect(fragment.commands.size).toBe(1)
        }
    }

    describe("JestElectricRunner (Android) Integration") {
        it("verifies JestElectricRunner (Android) view tree, qualifiers, and screenshot capture when running on Android") {
            val controller = launchApp(visualOnWindows = false) { SketchpadApp() }
            val fragment = controller.app.sketchpadFragment
            controller.findById("btn-add-shape").performClick()
            expect(fragment.commands.size).toBe(1)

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

private const val PIXEL_SCAN_CHUNK_BYTES: Int = 16_384

private fun countChangedPixelsChunk(ab: ByteArray, bb: ByteArray, startByte: Int, endByte: Int): Int {
    var changed = 0
    var i = startByte
    while (i + 3 < endByte) {
        if (ab[i] != bb[i] || ab[i + 1] != bb[i + 1] || ab[i + 2] != bb[i + 2] || ab[i + 3] != bb[i + 3]) {
            changed++
        }
        i += 4
    }
    return changed
}

private fun countChangedPixels(a: ImageBuffer, b: ImageBuffer): Int {
    val w = minOf(a.width, b.width)
    val h = minOf(a.height, b.height)
    val expectedLen = w * h * 4
    val ab = a.bytes
    val bb = b.bytes
    if (a.width == w && b.width == w && a.height == h && b.height == h && ab.size >= expectedLen && bb.size >= expectedLen) {
        var changed = 0
        var pos = 0
        while (pos < expectedLen) {
            val end = minOf(expectedLen, pos + PIXEL_SCAN_CHUNK_BYTES)
            changed += countChangedPixelsChunk(ab, bb, pos, end)
            pos = end
        }
        return changed
    }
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

private fun hasNonUniformPixelsChunk(
    bytes: ByteArray,
    startByte: Int,
    endByte: Int,
    r0: Byte,
    g0: Byte,
    b0: Byte,
    a0: Byte
): Boolean {
    var i = startByte
    while (i + 3 < endByte) {
        if (bytes[i] != r0 || bytes[i + 1] != g0 || bytes[i + 2] != b0 || bytes[i + 3] != a0) {
            return true
        }
        i += 4
    }
    return false
}

private fun hasNonUniformPixels(buf: ImageBuffer): Boolean {
    val bytes = buf.bytes
    val expectedLen = buf.width * buf.height * 4
    if (expectedLen >= 8 && bytes.size >= expectedLen) {
        val r0 = bytes[0]
        val g0 = bytes[1]
        val b0 = bytes[2]
        val a0 = bytes[3]
        var pos = 0
        while (pos < expectedLen) {
            val end = minOf(expectedLen, pos + PIXEL_SCAN_CHUNK_BYTES)
            if (hasNonUniformPixelsChunk(bytes, pos, end, r0, g0, b0, a0)) {
                return true
            }
            pos = end
        }
        return false
    }
    val first = buf.getPixel(0, 0)
    for (y in 0 until buf.height) {
        for (x in 0 until buf.width) {
            val px = buf.getPixel(x, y)
            if (px.r != first.r || px.g != first.g || px.b != first.b || px.a != first.a) {
                return true
            }
        }
    }
    return false
}
