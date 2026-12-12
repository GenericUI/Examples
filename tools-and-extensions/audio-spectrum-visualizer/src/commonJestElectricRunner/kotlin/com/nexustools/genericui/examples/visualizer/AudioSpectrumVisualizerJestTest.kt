package com.nexustools.genericui.examples.visualizer

import com.nexustools.genericui.component.media.WebVttSrtParser
import com.nexustools.genericui.enums.bootstrap.BootstrapType
import com.nexustools.genericui.enums.css.CssCursor
import com.nexustools.genericui.enums.media.AudioCodec
import com.nexustools.genericui.enums.media.MediaContainer
import com.nexustools.genericui.enums.media.VideoCodec
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.style.css.CssCornerRadii
import com.nexustools.genericui.tests.JestElectricRunner
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode

private const val PIXEL_SCAN_CHUNK_BYTES: Int = 16_384

private fun countDifferingPixels(a: ImageBuffer, b: ImageBuffer): Int {
    val len = minOf(a.bytes.size, b.bytes.size)
    var diff = 0
    var offset = 0
    while (offset < len) {
        val end = minOf(len, offset + PIXEL_SCAN_CHUNK_BYTES)
        diff += countDifferingPixelsChunk(a.bytes, b.bytes, offset, end)
        offset = end
    }
    return diff
}

private fun countDifferingPixelsChunk(a: ByteArray, b: ByteArray, start: Int, end: Int): Int {
    var diff = 0
    var i = start
    while (i + 2 < end) {
        if (a[i] != b[i] || a[i + 1] != b[i + 1] || a[i + 2] != b[i + 2]) {
            diff++
        }
        i += 4
    }
    return diff
}

private fun hasNonUniformPixels(buf: ImageBuffer): Boolean {
    val len = buf.bytes.size
    if (len < 8) return false
    val r0 = buf.bytes[0]
    val g0 = buf.bytes[1]
    val b0 = buf.bytes[2]
    var offset = 4
    while (offset < len) {
        val end = minOf(len, offset + PIXEL_SCAN_CHUNK_BYTES)
        if (hasNonUniformPixelsChunk(buf.bytes, offset, end, r0, g0, b0)) {
            return true
        }
        offset = end
    }
    return false
}

private fun hasNonUniformPixelsChunk(
    bytes: ByteArray,
    start: Int,
    end: Int,
    r0: Byte,
    g0: Byte,
    b0: Byte
): Boolean {
    var i = start
    while (i + 2 < end) {
        if (bytes[i] != r0 || bytes[i + 1] != g0 || bytes[i + 2] != b0) {
            return true
        }
        i += 4
    }
    return false
}

/**
 * Cross-platform 7-pillar [JestElectricRunner] suite for `audio-spectrum-visualizer`.
 */
@JestSuite
val audioSpectrumVisualizerSuite: JestSuiteNode = JestElectricRunner.suite(
    suiteName = "Audio Spectrum Visualizer JestElectric Suite",
    visualOnWindows = false
) {
    describe("Shell, AudioAnalyzer FFT, Subtitles, Visualizer Modes, Themes, Visual Diff & Android") {

        it("mounts AudioSpectrumVisualizerApp with TitleBar, MenuBar actions, and clean re-mount idempotency") {
            val firstController = launchApp(visualOnWindows = false) { AudioSpectrumVisualizerApp() }
            val frag = firstController.app.visualizerFragment

            expect(firstController.app.getThemeMode()).toBe(ThemeMode.DARK)
            expect(frag.hasClass("visualizer-root")).toBe(true)
            expect(frag.topToolbar.hasClass("transport-toolbar")).toBe(true)
            expect(frag.topToolbar.style.borderRadius).toEqual(CssCornerRadii.px(8))
            expect(frag.visualizerCanvas.style.cursor).toBe(CssCursor.CROSSHAIR)
            expect(firstController.app.mainWindow.getTitleBar()).toBeNotNull()
            expect(firstController.app.mainWindow.getMenuBar()).toBeNotNull()

            // MenuBar actions drive transport and visualizer mode cleanly
            firstController.clickMenu("Transport", "Synthesize Test Chord")
            expect(frag.chordSynthesisCount).toBe(2)

            firstController.clickMenu("Visualizer", "Radial Energy Rings")
            expect(frag.visualizerMode).toBe(VisualizerDisplayMode.RADIAL_ENERGY_RINGS)
            expectNode(firstController.findById("badge-active-viz-mode"))
                .toHaveText(VisualizerDisplayMode.RADIAL_ENERGY_RINGS.displayName)

            firstController.clickMenu("Transport", "Seek +5s")
            expect(frag.playbackPositionSeconds).toBe(6.5)

            firstController.clickMenu("Transport", "Reset Transport")
            expect(frag.isTransportPlaying).toBe(false)
            expect(frag.playbackPositionSeconds).toBe(0.0)
            expectNode(firstController.findById("badge-playback-state")).toHaveText("STOPPED")

            firstController.destroy()

            // Re-mounting a fresh instance starts cleanly with initial state
            val secondController = launchApp(visualOnWindows = false) { AudioSpectrumVisualizerApp() }
            expect(secondController.app.visualizerFragment.chordSynthesisCount).toBe(1)
            expect(secondController.app.visualizerFragment.visualizerMode).toBe(VisualizerDisplayMode.FFT_SPECTRUM_BARS)
            secondController.destroy()
        }

        it("computes AudioAnalyzer FFT bins and AudioEnergyBands on synthetic PCM chords vs silence") {
            val controller = launchFragment { AudioSpectrumVisualizerFragment() }
            val frag = controller.fragment

            // Initial silence has zeroed energy bands
            expectNode(controller.findById("badge-bass")).toHaveText("Bass: 0%")
            expectNode(controller.findById("badge-mid")).toHaveText("Mid: 0%")
            expectNode(controller.findById("badge-treble")).toHaveText("Treble: 0%")

            // Synthesize multi-harmonic PCM chord
            controller.findById("btn-synth-chord").performClick()
            expect(frag.chordSynthesisCount).toBe(1)

            val activeBands = frag.audioAnalyzer.computeEnergyBands()
            expect(activeBands.bass).toBeGreaterThan(0.6f)
            expect(activeBands.mid).toBeGreaterThan(0.5f)
            expect(activeBands.treble).toBeGreaterThan(0.4f)
            expect(activeBands.overallRms).toBeGreaterThan(0.2f)
            expect(activeBands.peakBeatDetected).toBe(true)

            expectNode(controller.findById("badge-bass")).toContainText("Bass: 76%")
            expectNode(controller.findById("badge-mid")).toContainText("Mid: 62%")
            expectNode(controller.findById("badge-treble")).toContainText("Treble: 50%")
            expectNode(controller.findById("badge-rms")).toContainText("Beat: PEAK")

            // Verify float and byte FFT / time-domain extraction from AudioAnalyzer
            val floatFreq = FloatArray(64)
            val byteFreq = ByteArray(64)
            val floatTime = FloatArray(64)
            val byteTime = ByteArray(64)
            frag.audioAnalyzer.getFloatFrequencyData(floatFreq)
            frag.audioAnalyzer.getByteFrequencyData(byteFreq)
            frag.audioAnalyzer.getFloatTimeDomainData(floatTime)
            frag.audioAnalyzer.getByteTimeDomainData(byteTime)
            expect(floatFreq.any { it > -60f }).toBe(true)
            expect(byteFreq.any { it != 0.toByte() }).toBe(true)
            expect(floatTime.any { it != 0f }).toBe(true)
            expect(byteTime.any { it != 128.toByte() }).toBe(true)

            // Silence frame resets energy bands to 0 and clears peak beat
            val silentBands = frag.synthesizeTestChord(
                bassAmp = 0f,
                midAmp = 0f,
                trebleAmp = 0f
            )
            expect(silentBands.bass).toBe(0f)
            expect(silentBands.mid).toBe(0f)
            expect(silentBands.treble).toBe(0f)
            expect(silentBands.overallRms).toBe(0f)
            expect(silentBands.peakBeatDetected).toBe(false)
            expectNode(controller.findById("badge-rms")).toContainText("Beat: IDLE")

            controller.destroy()
        }

        it("populates MediaCapabilitiesReport table and renders pixel deltas across all 3 visualizer modes") {
            val controller = launchApp(visualOnWindows = false) { AudioSpectrumVisualizerApp() }
            val frag = controller.app.visualizerFragment

            val caps = frag.mediaCapabilities
            expect(caps.isHardwareAccelerated(VideoCodec.H264)).toBe(true)
            expect(caps.isHardwareAccelerated(VideoCodec.HEVC)).toBe(true)
            expect(caps.supportsAudio(AudioCodec.AAC)).toBe(true)
            expect(caps.supportsAudio(AudioCodec.OPUS)).toBe(true)
            expect(caps.supportsContainer(MediaContainer.MKV)).toBe(true)
            expect(caps.supportsHdr10).toBe(true)

            expectNode(controller.findById("badge-codec-backend")).toContainText("Vulkan")
            expect(frag.capabilitiesTable.columns).toHaveLength(4)
            expect(frag.capabilitiesTable.getColumnWeights().size).toBe(4)
            expect(frag.capabilitiesTable.rows.size).toBeGreaterThan(10)

            // Capture FFT_SPECTRUM_BARS viewport screenshot covering the Canvas2D stage
            expect(frag.visualizerMode).toBe(VisualizerDisplayMode.FFT_SPECTRUM_BARS)
            val fftShot = controller.captureScreenshot(width = 640, height = 420)
            expect(fftShot).toBeNotNull()
            expect(hasNonUniformPixels(fftShot!!)).toBe(true)

            // Switch to OSCILLOSCOPE_WAVEFORM
            controller.findById("select-viz-mode")
                .performSelectValue(VisualizerDisplayMode.OSCILLOSCOPE_WAVEFORM.name)
            expect(frag.visualizerMode).toBe(VisualizerDisplayMode.OSCILLOSCOPE_WAVEFORM)
            expectNode(controller.findById("badge-active-viz-mode"))
                .toHaveText(VisualizerDisplayMode.OSCILLOSCOPE_WAVEFORM.displayName)
            val oscShot = controller.captureScreenshot(width = 640, height = 420)
            expect(oscShot).toBeNotNull()
            expect(countDifferingPixels(fftShot, oscShot!!)).toBeGreaterThan(20)

            // Switch to RADIAL_ENERGY_RINGS
            controller.findById("select-viz-mode")
                .performSelectValue(VisualizerDisplayMode.RADIAL_ENERGY_RINGS.name)
            expect(frag.visualizerMode).toBe(VisualizerDisplayMode.RADIAL_ENERGY_RINGS)
            expectNode(controller.findById("badge-active-viz-mode"))
                .toHaveText(VisualizerDisplayMode.RADIAL_ENERGY_RINGS.displayName)
            val radialShot = controller.captureScreenshot(width = 640, height = 420)
            expect(radialShot).toBeNotNull()
            expect(countDifferingPixels(oscShot, radialShot!!)).toBeGreaterThan(20)

            // Invalid mode fallback resolves safely to FFT_SPECTRUM_BARS
            expect(VisualizerDisplayMode.fromNameOrDefault("UNKNOWN_MODE"))
                .toBe(VisualizerDisplayMode.FFT_SPECTRUM_BARS)

            controller.destroy()
        }

        it("parses WebVTT and SRT cues, handles malformed inputs, and advances transport with fake timers") {
            // 1. WebVTT + SRT parser coverage (overlap, inline tags, entity decoding, empty/malformed)
            val vttCues = WebVttSrtParser.parse(AudioSpectrumVisualizerFragment.SAMPLE_WEBVTT_SUBTITLES)
            expect(vttCues).toHaveLength(3)
            expect(vttCues[0].id).toBe("cue-intro")
            expect(vttCues[1].id).toBe("cue-fft")
            expect(vttCues[2].id).toBe("cue-gpu")

            val srtInput = """
                1
                00:00:01,000 --> 00:00:04,000
                <b>Intro</b> &amp; Bass

                2
                00:00:03,500 --> 00:00:07,000
                Overlap <i>Midrange</i>
            """.trimIndent()
            val srtCues = WebVttSrtParser.parse(srtInput)
            expect(srtCues).toHaveLength(2)
            expect(srtCues[0].text).toBe("Intro & Bass")
            expect(srtCues[1].text).toBe("Overlap Midrange")
            expect(srtCues.count { it.isActiveAt(3.75) }).toBe(2)

            expect(WebVttSrtParser.parse("")).toHaveLength(0)
            expect(WebVttSrtParser.parse("NOTE ignore only\n\nmalformed block without arrow")).toHaveLength(0)

            // 2. Fake-timer advancement + Play / Pause / Seek / Reset boundary clamping
            useFakeTimers(nowMs = 1_000L)
            val controller = launchFragment { AudioSpectrumVisualizerFragment() }
            try {
                val frag = controller.fragment
                expect(frag.playPauseButton.bootstrap.type).toBe(BootstrapType.SUCCESS)

                controller.findById("btn-play-pause").performClick()
                expect(frag.isTransportPlaying).toBe(true)
                expect(frag.playPauseButton.bootstrap.type).toBe(BootstrapType.WARNING)
                expectNode(controller.findById("badge-playback-state")).toHaveText("PLAYING")
                expectNode(controller.findById("badge-subtitle-cue"))
                    .toContainText("Welcome to GenericUI Audio Spectrum Visualizer")

                advanceTimersByTime(16L)
                advanceTimersByTime(250L)

                controller.findById("btn-seek-forward").performClick()
                expectNode(controller.findById("badge-playback-time")).toHaveText("6.5s")
                expectNode(controller.findById("badge-subtitle-cue"))
                    .toContainText("Real-time 64-band FFT & AudioEnergyBands decomposition")

                controller.findById("btn-seek-forward").performClick()
                expectNode(controller.findById("badge-playback-time")).toHaveText("11.5s")
                expectNode(controller.findById("badge-subtitle-cue"))
                    .toContainText("Hardware-accelerated Vulkan & OpenGL ES media pipeline")

                // Boundary clamping (< 0.0 -> 0.0, > 30.0 -> 30.0)
                frag.seekToSeconds(-5.0)
                expect(frag.playbackPositionSeconds).toBe(0.0)
                expectNode(controller.findById("badge-subtitle-cue")).toContainText("No active subtitle cue")

                frag.seekToSeconds(99.0)
                expect(frag.playbackPositionSeconds).toBe(30.0)

                controller.findById("btn-play-pause").performClick()
                expect(frag.isTransportPlaying).toBe(false)
                expectNode(controller.findById("badge-playback-state")).toHaveText("PAUSED")
            } finally {
                controller.destroy()
                useRealTimers()
            }
        }

        it("switches DARK/LIGHT/AUTO themes, responsive postures, visual theme diff, and JestElectricRunner (Android)") {
            val controller = launchApp(visualOnWindows = false) { AudioSpectrumVisualizerApp() }
            val app = controller.app

            configurePlatformDisplay(widthPx = 1280, heightPx = 800, densityDpi = 160, darkMode = true)
            expect(app.getThemeMode()).toBe(ThemeMode.DARK)
            val darkShot = controller.captureScreenshot(width = 160, height = 120)
            expect(darkShot).toBeNotNull()
            expect(hasNonUniformPixels(darkShot!!)).toBe(true)

            configurePlatformDisplay(widthPx = 390, heightPx = 844, densityDpi = 420, darkMode = false)
            expect(app.getThemeMode()).toBe(ThemeMode.LIGHT)
            val lightMobileShot = controller.captureScreenshot(width = 160, height = 120)
            expect(lightMobileShot).toBeNotNull()
            expect(countDifferingPixels(darkShot, lightMobileShot!!)).toBeGreaterThan(500)

            configurePlatformDisplay(widthPx = 844, heightPx = 390, densityDpi = 420, darkMode = null)
            app.setThemeMode(ThemeMode.AUTO)
            expect(app.getThemeMode()).toBe(ThemeMode.AUTO)

            if (isAndroidRoboElectric) {
                val bridge = roboElectricBridge!!
                bridge.setQualifiers("w390dp-h844dp-port-night")
                bridge.setNightMode(true)
                bridge.setDisplayMetrics(390, 844, 420)
                bridge.idleMainLooper(32L)
                expect(bridge.dumpNativeViewTree().isNotBlank()).toBe(true)
            }

            controller.destroy()
        }
    }
}
