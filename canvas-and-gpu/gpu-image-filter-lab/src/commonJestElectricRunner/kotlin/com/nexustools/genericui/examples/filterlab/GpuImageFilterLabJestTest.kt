package com.nexustools.genericui.examples.filterlab

import com.nexustools.genericui.enums.bootstrap.BootstrapType
import com.nexustools.genericui.enums.css.CssCursor
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.ext.imageprocessing.BrightnessContrastFilter
import com.nexustools.genericui.ext.imageprocessing.GaussianBlurFilter
import com.nexustools.genericui.ext.imageprocessing.GpuImageProcessor
import com.nexustools.genericui.ext.imageprocessing.HueSaturationLightnessFilter
import com.nexustools.genericui.ext.imageprocessing.ImageHistogramResult
import com.nexustools.genericui.ext.imageprocessing.VignetteFilter
import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.style.css.CssCornerRadii
import com.nexustools.genericui.tests.JestElectricRunner
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import kotlin.math.abs

/**
 * Comprehensive 7-pillar cross-platform `JestElectricRunner` suite for
 * [GpuImageFilterLabApp] and [GpuImageFilterLabFragment].
 */
@JestSuite
val gpuImageFilterLabSuite: JestSuiteNode = JestElectricRunner.suite(
    suiteName = "GpuImageFilterLab Jest Suite",
    visualOnWindows = false
) {
    describe("Shell, Lifecycle, SCSS, & Baseline Histogram") {
        it("mounts filter lab shell, TitleBar, SCSS classes, and baseline 256-bin R/G/B/Luminance histogram") {
            val controller = launchApp(visualOnWindows = false) { GpuImageFilterLabApp() }
            val fragment = controller.app.filterLabFragment

            expect(controller.app.mainWindow.getTitle()).toBe("Offscreen GPU Image Filter & Histogram Lab")
            expect(fragment.hasClass("filter-lab-root")).toBe(true)
            expectNode(controller.findById("lbl-title")).toHaveText("GPU Image Filter Lab")
            expectNode(controller.findById("badge-preset")).toHaveText("Preset: Default")
            expect(fragment.presetBadge.bootstrap.type).toBe(BootstrapType.PRIMARY)
            expect(fragment.previewSurface.style.cursor).toBe(CssCursor.CROSSHAIR)
            expect(fragment.previewSurface.style.borderRadius).toEqual(CssCornerRadii.px(8))
            expect(fragment.previewSurface.hasClass("filter-preview-canvas")).toBe(true)

            assertHistogramConserved(fragment.histogram, expectedPixels = 160 * 120)
            expect(fragment.meanLuminance > 40f).toBe(true)

            // Verify standalone Fragment lifecycle & re-mount idempotency
            val standalone = launchFragment { GpuImageFilterLabFragment() }
            expect(standalone.fragment.histogram.totalPixels).toBe(160 * 120)
            standalone.pause()
            standalone.resume()
            standalone.fragment.applyPresetVivid()
            standalone.fragment.resetFilters()
            expect(standalone.fragment.filterState).toEqual(FilterLabState())
            standalone.destroy()
        }
    }

    describe("All 4 GPU Filter Stages (Individual & Chained)") {
        it("verifies BrightnessContrast, HueSaturationLightness, GaussianBlur, and Vignette individually and chained") {
            val sample = GpuImageFilterLabFragment.createProceduralTestImage(width = 48, height = 36)
            val baseHist = GpuImageProcessor.computeHistogram(sample)
            val baseLuma = GpuImageFilterLabFragment.computeMeanLuminance(baseHist)

            // Stage 1: BrightnessContrastFilter
            val brightOut = GpuImageProcessor.applyFilter(
                sample,
                BrightnessContrastFilter(brightness = 0.28f, contrast = 1.35f)
            )
            val brightLuma = GpuImageFilterLabFragment.computeMeanLuminance(
                GpuImageProcessor.computeHistogram(brightOut)
            )
            expect(brightLuma > baseLuma + 20f).toBe(true)

            // Stage 2: HueSaturationLightnessFilter (desaturation -> grayscale & hue rotation)
            val monoOut = GpuImageProcessor.applyFilter(
                sample,
                HueSaturationLightnessFilter(hueShiftDegrees = 0f, saturation = 0f, lightness = 0f)
            )
            val midMono = monoOut.getPixel(24, 18)
            expect(abs(midMono.r - midMono.g) <= 2).toBe(true)
            expect(abs(midMono.g - midMono.b) <= 2).toBe(true)

            val hueShiftedOut = GpuImageProcessor.applyFilter(
                sample,
                HueSaturationLightnessFilter(hueShiftDegrees = 120f, saturation = 1.2f, lightness = 0f)
            )
            expect(countChangedPixels(sample, hueShiftedOut)).toBeGreaterThan(200)

            // Stage 3: GaussianBlurFilter softens high-frequency checkerboard variance
            val checker = ImageBuffer(24, 24)
            for (y in 0 until 24) {
                for (x in 0 until 24) {
                    val c = if ((x + y) % 2 == 0) RgbaColor(240, 240, 240, 255) else RgbaColor(20, 20, 20, 255)
                    checker.setPixel(x, y, c)
                }
            }
            val blurred = GpuImageProcessor.applyFilter(checker, GaussianBlurFilter(radiusPx = 2))
            val sharpDelta = abs(checker.getPixel(12, 12).r - checker.getPixel(13, 12).r)
            val blurDelta = abs(blurred.getPixel(12, 12).r - blurred.getPixel(13, 12).r)
            expect(sharpDelta).toBeGreaterThan(150)
            expect(blurDelta).toBeLessThan(sharpDelta / 2)

            // Stage 4: VignetteFilter darkens outer corners relative to center
            val flatWhite = ImageBuffer(40, 40).fill(RgbaColor(220, 220, 220, 255))
            val vignetted = GpuImageProcessor.applyFilter(
                flatWhite,
                VignetteFilter(innerRadius = 0.35f, outerRadius = 0.9f, intensity = 0.75f)
            )
            val centerPx = vignetted.getPixel(20, 20)
            val cornerPx = vignetted.getPixel(0, 0)
            expect(centerPx.r).toBeGreaterThan(cornerPx.r + 60)

            // Full 4-stage chained pipeline via GpuImageProcessor.process
            val chained = GpuImageProcessor.process(sample) {
                applyFilter(BrightnessContrastFilter(brightness = 0.05f, contrast = 1.25f))
                applyFilter(HueSaturationLightnessFilter(hueShiftDegrees = -15f, saturation = 1.3f, lightness = 0f))
                applyFilter(GaussianBlurFilter(radiusPx = 1))
                applyFilter(VignetteFilter(innerRadius = 0.40f, outerRadius = 0.95f, intensity = 0.45f))
            }
            val chainedHist = GpuImageProcessor.computeHistogram(chained)
            assertHistogramConserved(chainedHist, expectedPixels = 48 * 36)
            expect(countChangedPixels(sample, chained)).toBeGreaterThan(200)
        }
    }

    describe("Presets, Exact Parameter Reset, & 256-Bin Histogram Conservation") {
        it("applies Vivid, Noir, Warm Cinema, and Default reset presets with exact parameters and conserved histograms") {
            val controller = launchApp(visualOnWindows = false) { GpuImageFilterLabApp() }
            val fragment = controller.app.filterLabFragment
            val baselineLuma = fragment.meanLuminance

            // Vivid preset
            controller.findById("btn-preset-vivid").performClick()
            expectNode(controller.findById("badge-preset")).toHaveText("Preset: Vivid")
            expect(fragment.presetBadge.bootstrap.type).toBe(BootstrapType.SUCCESS)
            expect(fragment.vividPresetButton.bootstrap.outline).toBe(false)
            expect(fragment.filterState.brightness).toBe(0.08f)
            expect(fragment.filterState.contrast).toBe(1.35f)
            expect(fragment.filterState.saturation).toBe(1.65f)
            expect(fragment.filterState.hueShiftDegrees).toBe(8f)
            expect(fragment.filterState.blurRadius).toBe(0)
            expect(fragment.filterState.vignetteStrength).toBe(0.25f)
            assertHistogramConserved(fragment.histogram, expectedPixels = 160 * 120)

            // Noir preset
            controller.findById("btn-preset-noir").performClick()
            expectNode(controller.findById("badge-preset")).toHaveText("Preset: Noir")
            expect(fragment.presetBadge.bootstrap.type).toBe(BootstrapType.SECONDARY)
            expect(fragment.noirPresetButton.bootstrap.outline).toBe(false)
            expect(fragment.filterState.saturation).toBe(0.0f)
            expect(fragment.filterState.vignetteStrength).toBe(0.65f)
            assertHistogramConserved(fragment.histogram, expectedPixels = 160 * 120)

            // Warm Cinema preset
            controller.findById("btn-preset-cinema").performClick()
            expectNode(controller.findById("badge-preset")).toHaveText("Preset: Warm Cinema")
            expect(fragment.presetBadge.bootstrap.type).toBe(BootstrapType.WARNING)
            expect(fragment.cinemaPresetButton.bootstrap.outline).toBe(false)
            expect(fragment.filterState.hueShiftDegrees).toBe(-12f)
            expect(fragment.filterState.blurRadius).toBe(1)
            assertHistogramConserved(fragment.histogram, expectedPixels = 160 * 120)

            // Reset restores exact Default parameters & baseline mean luminance
            controller.findById("btn-preset-reset").performClick()
            expectNode(controller.findById("badge-preset")).toHaveText("Preset: Default")
            expect(fragment.filterState).toEqual(FilterLabState())
            expect(fragment.brightnessSlider.value).toBe(0.0)
            expect(fragment.contrastSlider.value).toBe(1.0)
            expect(fragment.saturationSlider.value).toBe(1.0)
            expect(fragment.blurSlider.value).toBe(0.0)
            expect(abs(fragment.meanLuminance - baselineLuma) < 0.01f).toBe(true)
            assertHistogramConserved(fragment.histogram, expectedPixels = 160 * 120)
        }
    }

    describe("Interactive Sliders, Mean Luminance Shift, & Canvas2D Surfaces") {
        it("updates brightness, contrast, saturation, and blur sliders and renders preview and histogram surfaces") {
            val controller = launchApp(visualOnWindows = false) { GpuImageFilterLabApp() }
            val fragment = controller.app.filterLabFragment
            val baselineLuma = fragment.meanLuminance

            // Brightness slider increases mean luminance monotonically
            controller.findById("slider-brightness").performSetSliderValue(0.45)
            expectNode(controller.findById("badge-preset")).toHaveText("Preset: Custom")
            expect(fragment.meanLuminance > baselineLuma + 25f).toBe(true)
            assertHistogramConserved(fragment.histogram, expectedPixels = 160 * 120)

            // Negative brightness decreases mean luminance
            controller.findById("slider-brightness").performSetSliderValue(-0.45)
            expect(fragment.meanLuminance < baselineLuma - 25f).toBe(true)

            // Contrast, saturation, and blur sliders
            controller.findById("slider-brightness").performSetSliderValue(0.0)
            controller.findById("slider-contrast").performSetSliderValue(1.8)
            controller.findById("slider-saturation").performSetSliderValue(0.4)
            controller.findById("slider-blur").performSetSliderValue(3.0)
            expect(fragment.filterState.contrast).toBe(1.8f)
            expect(fragment.filterState.saturation).toBe(0.4f)
            expect(fragment.filterState.blurRadius).toBe(3)
            assertHistogramConserved(fragment.histogram, expectedPixels = 160 * 120)

            // Render both previewSurface & histogramSurface to Canvas2D buffers
            fragment.previewSurface.dispatchVBlankFrame(16.0)
            fragment.histogramSurface.dispatchVBlankFrame(16.0)
            val previewBuffer = fragment.previewSurface.toImageBuffer()
            val histBuffer = fragment.histogramSurface.toImageBuffer()
            expect(previewBuffer.width).toBe(320)
            expect(previewBuffer.height).toBe(240)
            expect(previewBuffer.getPixel(40, 40).a).toBe(255)
            expect(histBuffer.width).toBe(256)
            expect(histBuffer.height).toBe(100)
            expect(hasNonUniformPixels(histBuffer)).toBe(true)
        }
    }

    describe("Default vs Noir Monochrome Convergence, Themes, & Postures") {
        it("verifies Default vs Noir monochrome convergence, preview pixel diff, theme modes, and postures") {
            val controller = launchApp(visualOnWindows = false) { GpuImageFilterLabApp() }
            val fragment = controller.app.filterLabFragment

            // Capture Default preview Canvas2D buffer & compact app screenshot
            fragment.previewSurface.dispatchVBlankFrame(16.0)
            val defaultPreview = fragment.previewSurface.toImageBuffer().copy()
            configurePlatformDisplay(widthPx = 1280, heightPx = 800, darkMode = true)
            controller.app.setThemeMode(ThemeMode.DARK)
            pumpMainLooper(32L)
            val darkDefaultShot = captureScreenshot(width = 160, height = 120)
            expect(darkDefaultShot).toBeNotNull()
            if (darkDefaultShot != null) {
                expect(darkDefaultShot.width).toBeGreaterThanOrEqual(160)
                expect(darkDefaultShot.height).toBeGreaterThanOrEqual(120)
                expect(hasNonUniformPixels(darkDefaultShot)).toBe(true)
            }

            // Switch to Noir and assert monochrome convergence across sampled grid (|R - G| <= 2, |G - B| <= 2)
            controller.findById("btn-preset-noir").performClick()
            val img = fragment.processedImage
            var y = 8
            while (y < img.height) {
                var x = 8
                while (x < img.width) {
                    val px = img.getPixel(x, y)
                    expect(abs(px.r - px.g) <= 2).toBe(true)
                    expect(abs(px.g - px.b) <= 2).toBe(true)
                    x += 16
                }
                y += 12
            }

            fragment.previewSurface.dispatchVBlankFrame(16.0)
            val noirPreview = fragment.previewSurface.toImageBuffer()
            expect(countChangedPixels(defaultPreview, noirPreview)).toBeGreaterThan(1000)

            // Theme & responsive posture pixel delta
            configurePlatformDisplay(widthPx = 800, heightPx = 600, darkMode = true)
            pumpMainLooper(16L)
            configurePlatformDisplay(widthPx = 390, heightPx = 844, darkMode = false)
            controller.app.setThemeMode(ThemeMode.LIGHT)
            controller.app.setThemeColor("#EC4899")
            pumpMainLooper(32L)
            val lightNoirShot = captureScreenshot(width = 160, height = 120)
            expect(lightNoirShot).toBeNotNull()
            if (darkDefaultShot != null && lightNoirShot != null) {
                expect(countChangedPixels(darkDefaultShot, lightNoirShot)).toBeGreaterThan(50)
            }
        }
    }

    describe("JestElectricRunner (Android) Integration") {
        it("verifies JestElectricRunner (Android) view tree, qualifiers, and screenshot capture when running on Android") {
            val controller = launchApp(visualOnWindows = false) { GpuImageFilterLabApp() }
            val fragment = controller.app.filterLabFragment
            assertHistogramConserved(fragment.histogram, expectedPixels = 160 * 120)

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

private fun assertHistogramConserved(hist: ImageHistogramResult, expectedPixels: Int) {
    if (hist.totalPixels != expectedPixels) {
        throw AssertionError("Expected totalPixels=$expectedPixels, got ${hist.totalPixels}")
    }
    if (hist.luminanceBins.size != 256 || hist.redBins.size != 256 || hist.greenBins.size != 256 || hist.blueBins.size != 256) {
        throw AssertionError("Expected 256 histogram bins across all 4 channels")
    }
    val lumaSum = hist.luminanceBins.sum()
    val redSum = hist.redBins.sum()
    val greenSum = hist.greenBins.sum()
    val blueSum = hist.blueBins.sum()
    if (lumaSum != expectedPixels || redSum != expectedPixels || greenSum != expectedPixels || blueSum != expectedPixels) {
        throw AssertionError(
            "Histogram conservation violated: expected=$expectedPixels, luma=$lumaSum, R=$redSum, G=$greenSum, B=$blueSum"
        )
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
