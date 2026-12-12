package com.nexustools.genericui.examples.physics2d

import com.nexustools.genericui.enums.bootstrap.BootstrapType
import com.nexustools.genericui.enums.css.CssCursor
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.style.css.CssCornerRadii
import com.nexustools.genericui.tests.JestElectricRunner
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import kotlin.math.abs

/**
 * Comprehensive 7-pillar cross-platform `JestElectricRunner` suite for
 * [Box2DPhysicsPlaygroundApp] and [Box2DPhysicsPlaygroundFragment].
 */
@JestSuite
val box2DPhysicsPlaygroundSuite: JestSuiteNode = JestElectricRunner.suite(
    suiteName = "Box2DPhysicsPlayground Jest Suite",
    visualOnWindows = false
) {
    describe("Shell, Lifecycle, & Initial Pyramid Stack") {
        it("mounts app shell, TitleBar, SCSS classes, and standalone fragment lifecycle idempotently") {
            val controller = launchApp(visualOnWindows = false) { Box2DPhysicsPlaygroundApp() }
            val fragment = controller.app.physicsFragment

            expect(controller.app.mainWindow.getTitle()).toBe("Box2D Rigid-Body Physics Playground")
            expectNode(controller.findById("lbl-title")).toHaveText("Box2D Physics Playground")
            expectNode(controller.findById("badge-scene-preset")).toHaveText("Scene: Pyramid Stack")
            expect(fragment.presetBadge.bootstrap.type).toBe(BootstrapType.PRIMARY)
            expect(fragment.arenaSurface.style.cursor).toBe(CssCursor.CROSSHAIR)
            expect(fragment.arenaSurface.style.borderRadius).toEqual(CssCornerRadii.px(8))
            expect(fragment.hasClass("physics-shell")).toBe(true)
            expect(fragment.arenaSurface.hasClass("physics-arena-canvas")).toBe(true)
            // 3 static boundary walls + 6 dynamic pyramid crates = 9 bodies
            expect(fragment.world.bodies.size).toBe(9)
            expect(fragment.dynamicBodies().size).toBe(6)
            expect(fragment.bodyTable.rows.size).toBe(9)
            expectNode(controller.findById("badge-body-count")).toHaveText("Bodies: 9")
            expectNode(controller.findById("badge-dynamic-summary")).toHaveText("Dynamic: 6 | Static: 3")

            // Verify standalone Fragment lifecycle & re-mount idempotency
            val standalone = launchFragment { Box2DPhysicsPlaygroundFragment() }
            expect(standalone.fragment.world.bodies.size).toBe(9)
            standalone.pause()
            standalone.resume()
            standalone.fragment.loadScenePreset(PhysicsScenePreset.PYRAMID_STACK)
            expect(standalone.fragment.world.bodies.size).toBe(9)
            standalone.destroy()
        }
    }

    describe("Deterministic World2D Stepping & Box2DDebugDrawer Rendering") {
        it("steps deterministic simulation with fake timers, manual step button, and Box2DDebugDrawer pixel motion delta") {
            val controller = launchApp(visualOnWindows = false) { Box2DPhysicsPlaygroundApp() }
            val fragment = controller.app.physicsFragment

            val spawnedCircle = fragment.spawnDynamicCircle(x = 0f, y = 2.8f, radius = 0.35f)
            val initialY = spawnedCircle.position.y
            expect(fragment.world.bodies.size).toBe(10)

            // Capture initial rendered debug-draw frame before stepping
            fragment.arenaSurface.dispatchVBlankFrame(16.0)
            val frameInitial = fragment.arenaSurface.toImageBuffer().copy()

            // Deterministic fixed-timestep stepping via fake timers
            useFakeTimers()
            val intervalHandle = fakeTimers.setInterval(16L) {
                fragment.stepSimulation(steps = 1)
            }
            advanceTimersByTime(320L)
            fakeTimers.clearInterval(intervalHandle)
            useRealTimers()

            val stepsAfterTimers = fragment.totalStepCount
            expect(stepsAfterTimers >= 15).toBe(true)

            // Manual UI step button + batch step
            controller.findById("btn-step-world").performClick()
            fragment.stepSimulation(steps = 25)

            expect(fragment.totalStepCount >= stepsAfterTimers + 26).toBe(true)
            expect(spawnedCircle.position.y < initialY - 0.5f).toBe(true)
            expect(spawnedCircle.position.y > -3.0f).toBe(true)

            // Capture stepped debug-draw frame and assert real pixel motion delta
            fragment.arenaSurface.dispatchVBlankFrame(16.0)
            val frameStepped = fragment.arenaSurface.toImageBuffer()
            expect(frameStepped.width).toBe(560)
            expect(frameStepped.height).toBe(380)
            expect(frameStepped.getPixel(280, 190).a).toBe(255)
            expect(countChangedPixels(frameInitial, frameStepped)).toBeGreaterThan(25)
        }
    }

    describe("Scene Presets, Spawning, & Resting Collisions") {
        it("switches all three scene presets, spawns boxes and circles, and verifies resting collision contacts") {
            val controller = launchApp(visualOnWindows = false) { Box2DPhysicsPlaygroundApp() }
            val fragment = controller.app.physicsFragment

            // 1. Pendulum Cradle preset (revolute joint)
            controller.findById("btn-preset-pendulum").performClick()
            expect(fragment.activePreset).toBe(PhysicsScenePreset.PENDULUM_CRADLE)
            expectNode(controller.findById("badge-scene-preset")).toHaveText("Scene: Pendulum Cradle")
            expect(fragment.presetBadge.bootstrap.type).toBe(BootstrapType.INFO)
            expect(fragment.world.joints.size).toBe(1)

            // 2. Bouncy Cascade preset (inclined ramp + 4 spheres)
            controller.findById("btn-preset-bouncy").performClick()
            expect(fragment.activePreset).toBe(PhysicsScenePreset.BOUNCY_CASCADE)
            expectNode(controller.findById("badge-scene-preset")).toHaveText("Scene: Bouncy Cascade")
            expect(fragment.presetBadge.bootstrap.type).toBe(BootstrapType.SUCCESS)
            expect(fragment.world.joints.size).toBe(0)
            expect(fragment.dynamicBodies().size).toBe(4)

            // 3. Back to Pyramid Stack + spawn Box & Circle via toolbar buttons
            controller.findById("btn-preset-pyramid").performClick()
            expect(fragment.activePreset).toBe(PhysicsScenePreset.PYRAMID_STACK)
            controller.findById("btn-spawn-box").performClick()
            controller.findById("btn-spawn-circle").performClick()

            expect(fragment.world.bodies.size).toBe(11)
            expect(fragment.dynamicBodies().size).toBe(8)
            expect(fragment.bodyTable.rows.size).toBe(11)

            // Step until pyramid/spawned bodies engage floor contacts
            fragment.stepSimulation(steps = 45)
            expect(fragment.world.contacts.size).toBeGreaterThan(0)
        }
    }

    describe("Gravity Controls, Zero-G, Pause/Resume, Debug Layers, & Reset") {
        it("adjusts gravity slider and presets including Zero-G float, pause/resume, debug switches, and reset") {
            val controller = launchApp(visualOnWindows = false) { Box2DPhysicsPlaygroundApp() }
            val fragment = controller.app.physicsFragment

            // Zero-G float verification
            controller.findById("btn-gravity-zero").performClick()
            expect(abs(fragment.gravityY) < 0.01f).toBe(true)
            expectNode(controller.findById("lbl-gravity-value")).toContainText("Zero-G")
            val floatingBody = fragment.spawnDynamicCircle(x = 1.4f, y = 1.6f, radius = 0.3f)
            fragment.stepSimulation(steps = 20)
            expect(abs(floatingBody.position.y - 1.6f) < 0.05f).toBe(true)

            // Moon, Earth, & custom slider + boundary clamping
            controller.findById("btn-gravity-moon").performClick()
            expect(abs(fragment.gravityY - (-1.62f)) < 0.05f).toBe(true)
            controller.findById("btn-gravity-earth").performClick()
            expect(abs(fragment.gravityY - (-9.81f)) < 0.05f).toBe(true)
            controller.findById("slider-gravity").performSetSliderValue(-4.5)
            expect(fragment.world.gravity.y).toBe(-4.5f)
            fragment.updateGravity(-100f)
            expect(fragment.gravityY).toBe(-25f)
            fragment.updateGravity(50f)
            expect(fragment.gravityY).toBe(5f)
            fragment.applyGravityPreset(-9.81f)

            // Pause & resume VBlank gating
            controller.findById("btn-toggle-pause").performClick()
            expect(fragment.isPaused).toBe(true)
            expect(fragment.pauseResumeButton.bootstrap.type).toBe(BootstrapType.SUCCESS)
            expect(fragment.pauseResumeButton.bootstrap.outline).toBe(false)
            val stepsPaused = fragment.totalStepCount
            fragment.arenaSurface.dispatchVBlankFrame(16.0)
            expect(fragment.totalStepCount).toBe(stepsPaused)

            // Debug drawer layer toggles + shape visibility pixel delta
            val withShapes = fragment.arenaSurface.toImageBuffer().copy()
            controller.findById("sw-draw-shapes").performSetChecked(false)
            controller.findById("sw-draw-joints").performSetChecked(false)
            controller.findById("sw-draw-aabbs").performSetChecked(true)
            controller.findById("sw-draw-contacts").performSetChecked(true)
            expect(fragment.debugDrawer.drawShapes).toBe(false)
            expect(fragment.debugDrawer.drawJoints).toBe(false)
            expect(fragment.debugDrawer.drawAABBs).toBe(true)
            expect(fragment.debugDrawer.drawContacts).toBe(true)
            fragment.arenaSurface.dispatchVBlankFrame(16.0)
            val withoutShapes = fragment.arenaSurface.toImageBuffer()
            expect(countChangedPixels(withShapes, withoutShapes)).toBeGreaterThan(25)

            // Resume and reset scene
            controller.findById("btn-toggle-pause").performClick()
            expect(fragment.isPaused).toBe(false)
            expect(fragment.pauseResumeButton.bootstrap.type).toBe(BootstrapType.WARNING)
            fragment.arenaSurface.dispatchVBlankFrame(16.0)
            expect(fragment.totalStepCount >= stepsPaused + 1).toBe(true)

            controller.findById("btn-toggle-pause").performClick()
            expect(fragment.isPaused).toBe(true)
            controller.findById("btn-reset-scene").performClick()
            expect(fragment.totalStepCount).toBe(0)
            expect(fragment.world.bodies.size).toBe(9)
        }
    }

    describe("Themes, Responsive Postures, & Visual Pixel Verification") {
        it("switches theme modes and responsive postures with compact screenshot pixel verification") {
            val controller = launchApp(visualOnWindows = false) { Box2DPhysicsPlaygroundApp() }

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
            controller.app.setThemeColor("#3B82F6")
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
            val controller = launchApp(visualOnWindows = false) { Box2DPhysicsPlaygroundApp() }
            val fragment = controller.app.physicsFragment
            expect(fragment.world.bodies.size).toBe(9)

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
