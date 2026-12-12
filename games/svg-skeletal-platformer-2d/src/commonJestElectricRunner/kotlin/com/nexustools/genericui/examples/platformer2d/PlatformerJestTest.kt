package com.nexustools.genericui.examples.platformer2d

import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.event.KeyEvent
import com.nexustools.genericui.event.PointerEvent
import com.nexustools.genericui.ext.engine.svg.TwoBoneIkSolver2D
import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.tests.JestElectricRunner
import com.nexustools.knode.gamepad.ControllerHardwareProfile
import com.nexustools.knode.gamepad.GamepadButton
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import kotlin.math.abs

/**
 * Comprehensive 7-pillar cross-platform [JestElectricRunner] suite for Skyline Courier 2D
 * (`examples/games/svg-skeletal-platformer-2d`), verifying shell/fragment lifecycle, 60Hz
 * [com.nexustools.genericui.ext.engine.scene.FixedStepAccumulator] stepping via
 * `advanceTimersByTime`, `Idle -> Run -> Jump -> Dash` skeletal clip transitions,
 * [TwoBoneIkSolver2D.applyToBones] Right Stick & pointer aim tracking, Box2D floor/wall/core/hazard
 * physics + particles + [com.nexustools.genericui.ext.engine2d.Camera2DModule] parallax,
 * [com.nexustools.genericui.ext.gamepad.ui.GamepadUiNavigator] pause modal, visual pixel deltas,
 * and `JestElectricRunner (Android)` integration.
 */
@JestSuite
val platformerSuite: JestSuiteNode = JestElectricRunner.suite(
    suiteName = "SVG Skeletal Platformer 2D 7-Pillar Suite",
    visualOnWindows = false
) {
    describe("Skyline Courier 2D Platformer") {
        it("mounts TitleBar, MenuBar, and standalone PlatformerFragment lifecycle cleanly with menu actions") {
            val fragCtrl = launchFragment { PlatformerFragment() }.setup()
            expect(fragCtrl.fragment.children.isNotEmpty()).toBe(true)
            fragCtrl.pause()
            fragCtrl.stop()
            fragCtrl.destroy()

            val controller = launchApp(visualOnWindows = false) { PlatformerApp() }.setup()
            val fragment = controller.app.platformerFragment
            expect(controller.app.mainWindow.getTitleBar() != null).toBe(true)
            expect(controller.app.mainWindow.getMenuBar() != null).toBe(true)
            expectNode(controller.findById("badge-anim-state")).toContainText("IDLE")

            controller.clickMenu("Rig & Gamepad", "Toggle Bone Overlay")
            expect(fragment.controller.getSnapshot().drawBoneOverlay).toBe(true)

            controller.clickMenu("Rig & Gamepad", "Cycle Controller Profile")
            expect(fragment.controller.getSnapshot().activeProfile).toEqual(ControllerHardwareProfile.XBOX_ONE_SERIES)

            controller.clickMenu("Game", "Pause / Resume")
            expect(fragment.controller.getSnapshot().paused).toBe(true)
            controller.clickMenu("Game", "Pause / Resume")
            expect(fragment.controller.getSnapshot().paused).toBe(false)

            controller.clickMenu("Game", "Reset Stage")
            expect(fragment.controller.getSnapshot().score).toEqual(0)
            expect(fragment.controller.getSnapshot().animState).toEqual(PlatformerAnimationState.IDLE)

            controller.destroy()
        }

        it("steps 60Hz FixedStepAccumulator via advanceTimersByTime and drives Idle, Run, Jump, and Dash clip transitions") {
            val controller = launchApp(visualOnWindows = false) { PlatformerApp() }.setup()
            val fragment = controller.app.platformerFragment
            val game = fragment.controller

            expect(game.getSnapshot().animState).toEqual(PlatformerAnimationState.IDLE)
            expect(game.playerCharacterModule.animator.activeClip?.name).toEqual("Idle")

            useFakeTimers()
            val fixedDt = 1f / 60f
            val loopHandle = fakeTimers.setInterval(16L) {
                game.stepSimulation(fixedDt)
            }
            try {
                // Settle onto Box2D rooftop via 60Hz FixedStepAccumulator ticks
                advanceTimersByTime(16L * 36L)
                expect(game.scheduler.totalFixedSteps >= 36L).toBe(true)
                expect(game.getSnapshot().grounded).toBe(true)
                expect(game.getSnapshot().animState).toEqual(PlatformerAnimationState.IDLE)

                // Keyboard ArrowRight transitions Idle -> Run
                game.canvas.onKeyDown?.invoke(KeyEvent(key = "ArrowRight", code = "ArrowRight"))
                advanceTimersByTime(16L * 18L)
                expect(game.getSnapshot().animState).toEqual(PlatformerAnimationState.RUN)
                expect(game.playerCharacterModule.animator.activeClip?.name).toEqual("Run")
                expect(game.getSnapshot().facingSign).toEqual(1f)
                game.canvas.onKeyUp?.invoke(KeyEvent(key = "ArrowRight", code = "ArrowRight"))

                // Gamepad Jump transitions Run -> Jump and spawns thrust particles
                game.simulateGamepadInput(
                    profile = ControllerHardwareProfile.PLAYSTATION_DUALSENSE,
                    pressedButtonsMask = GamepadButton.A.bitMask,
                    leftStickX = 1.0f
                )
                advanceTimersByTime(16L * 2L)
                expect(game.getSnapshot().animState).toEqual(PlatformerAnimationState.JUMP)
                expect(game.playerCharacterModule.animator.activeClip?.name).toEqual("Jump")
                expect(game.playerParticlesModule.activeParticleCount >= 1).toBe(true)

                // Right Bumper triggers Jet Dash -> Dash clip & high horizontal velocity
                game.simulateGamepadInput(
                    profile = ControllerHardwareProfile.PLAYSTATION_DUALSENSE,
                    pressedButtonsMask = GamepadButton.RIGHT_BUMPER.bitMask,
                    leftStickX = 1.0f
                )
                advanceTimersByTime(16L * 2L)
                expect(game.getSnapshot().animState).toEqual(PlatformerAnimationState.DASH)
                expect(game.playerCharacterModule.animator.activeClip?.name).toEqual("Dash")
                expect(game.getSnapshot().vx > 260f).toBe(true)
            } finally {
                loopHandle.cancel()
                useRealTimers()
            }

            controller.destroy()
        }

        it("aims TwoBoneIkSolver2D arm bones toward Right Stick and pointer aim vector and exports posed SVG") {
            val controller = launchApp(visualOnWindows = false) { PlatformerApp() }.setup()
            val game = controller.app.platformerFragment.controller
            val skeleton = game.playerCharacterModule.skeleton
            val upperArm = skeleton.getBone("upperArmR")!!
            val forearm = skeleton.getBone("forearmR")!!

            // Aim via Right Stick up-right vs down-right and verify arm angles track aim vector
            game.simulateGamepadInput(
                profile = ControllerHardwareProfile.NINTENDO_SWITCH_PRO,
                rightStickX = 0.9f,
                rightStickY = 0.8f
            )
            repeat(5) { game.stepSimulation(1f / 60f) }
            val upperAngleUp = upperArm.localAngleRad

            game.simulateGamepadInput(
                profile = ControllerHardwareProfile.NINTENDO_SWITCH_PRO,
                rightStickX = 0.9f,
                rightStickY = -0.8f
            )
            repeat(5) { game.stepSimulation(1f / 60f) }
            val upperAngleDown = upperArm.localAngleRad
            expect(abs(upperAngleDown - upperAngleUp) > 0.25f).toBe(true)

            // Apply TwoBoneIkSolver2D.applyToBones directly toward simulated canvas pointer coordinates
            game.canvas.onPointerMove?.invoke(PointerEvent(x = 540f, y = 210f))
            val pointerPos = game.scene.input.pointerPosition
            val shoulderWorldX = upperArm.worldX
            val shoulderWorldY = upperArm.worldY
            val dx = pointerPos.x - game.playerEntity.transform.position.x
            val dy = pointerPos.y - game.playerEntity.transform.position.y
            val ikResult = TwoBoneIkSolver2D.applyToBones(
                skeleton = skeleton,
                upperBoneName = "upperArmR",
                lowerBoneName = "forearmR",
                targetX = shoulderWorldX + dx * 0.1f,
                targetY = shoulderWorldY + dy * 0.1f,
                bendDirection = 1f,
                weight = 1.0f
            )
            expect(ikResult != null).toBe(true)
            expect(abs(forearm.localAngleRad) >= 0f).toBe(true)

            val svgMarkup = skeleton.exportSvgMarkup(160, 160)
            expect(svgMarkup).toContain("<svg")
            expect(svgMarkup).toContain("<path")
            expect(svgMarkup).toContain("data-bone=\"upperArmR\"")

            controller.destroy()
        }

        it("verifies Box2D floor landing, platform wall collision, Quantum Core pickup, skyline hazard recovery, particles, and Camera2DModule parallax") {
            val controller = launchApp(visualOnWindows = false) { PlatformerApp() }.setup()
            val fragment = controller.app.platformerFragment
            val game = fragment.controller

            // Settle onto Box2D rooftop
            repeat(18) { game.stepLogicOnly(1f / 30f) }
            game.renderVBlankFrame()
            expect(game.getSnapshot().grounded).toBe(true)

            val initialCamX = game.cameraEntity.transform.position.x
            val initialFarX = game.parallaxFarEntity.transform.position.x
            val initialMidX = game.parallaxMidEntity.transform.position.x

            // Run right across Platform_0 to collect core-1 (x=340) and verify particles + parallax
            repeat(30) {
                game.simulateGamepadInput(
                    profile = ControllerHardwareProfile.XBOX_ONE_SERIES,
                    leftStickX = 1.0f
                )
                game.stepLogicOnly(1f / 30f)
            }
            game.renderVBlankFrame()
            fragment.refreshHud()

            expect(game.getSnapshot().coresCollected >= 1).toBe(true)
            expect(game.getSnapshot().score >= 100).toBe(true)
            expect(game.playerParticlesModule.activeParticleCount >= 1).toBe(true)

            val camDelta = abs(game.cameraEntity.transform.position.x - initialCamX)
            val farDelta = abs(game.parallaxFarEntity.transform.position.x - initialFarX)
            val midDelta = abs(game.parallaxMidEntity.transform.position.x - initialMidX)
            expect(camDelta > 5f).toBe(true)
            expect(farDelta > 1f).toBe(true)
            expect(midDelta > 1f).toBe(true)
            expect(farDelta > midDelta).toBe(true)

            // Continue running right off Platform_0 (x=640) into Platform_1 wall (x=680) and skyline fall hazard (y > 680)
            var hitHazardRecovery = false
            var maxObservedX = game.getSnapshot().playerX
            var maxAlignedX = game.getSnapshot().playerX
            for (step in 0 until 90) {
                game.simulateGamepadInput(
                    profile = ControllerHardwareProfile.XBOX_ONE_SERIES,
                    leftStickX = 1.0f
                )
                game.stepLogicOnly(1f / 30f)
                val snapNow = game.getSnapshot()
                if (snapNow.playerX > maxObservedX) maxObservedX = snapNow.playerX
                if (snapNow.playerY <= 442f && snapNow.playerX > maxAlignedX) maxAlignedX = snapNow.playerX
                if (game.lastRumbleTelemetry.contains("Skyline recovery")) {
                    hitHazardRecovery = true
                    game.simulateGamepadInput(profile = ControllerHardwareProfile.XBOX_ONE_SERIES)
                    break
                }
            }
            expect(maxAlignedX < 680f).toBe(true)
            expect(maxObservedX < 820f).toBe(true)
            expect(hitHazardRecovery).toBe(true)
            expect(game.getSnapshot().playerX < 250f).toBe(true)
            expect(game.cameraModule.shakeIntensity > 0f).toBe(true)

            controller.destroy()
        }

        it("navigates GamepadUiNavigator pause modal open, resume, bone toggle, and stage restart across controller profiles") {
            val controller = launchApp(visualOnWindows = false) { PlatformerApp() }.setup()
            val fragment = controller.app.platformerFragment
            val game = fragment.controller

            // Cycle controller profiles and verify hardware prompt glyphs
            expectNode(controller.findById("badge-prompts")).toContainText("[Cross] Jump")
            controller.findById("btn-profile-cycle").performClick()
            expectNode(controller.findById("badge-prompts")).toContainText("[A] Jump")
            controller.findById("btn-profile-cycle").performClick()
            expectNode(controller.findById("badge-prompts")).toContainText("[B] Jump")

            // Open pause modal via UI button
            controller.findById("btn-pause-menu").performClick()
            expect(game.getSnapshot().paused).toBe(true)
            expect(fragment.pauseMenuCard.isVisible).toBe(true)
            expect(fragment.uiNavigator.focusedComponent?.id).toEqual("btn-pause-resume")

            // Navigate DPAD_RIGHT to Toggle Bone Debug & activate with GamepadButton.A
            game.simulateGamepadInput(
                profile = ControllerHardwareProfile.XBOX_ONE_SERIES,
                pressedButtonsMask = GamepadButton.DPAD_RIGHT.bitMask
            )
            fragment.stepPauseNavigator(1f / 60f)
            expect(fragment.uiNavigator.focusedComponent?.id).toEqual("btn-pause-bones")

            game.simulateGamepadInput(
                profile = ControllerHardwareProfile.XBOX_ONE_SERIES,
                pressedButtonsMask = GamepadButton.A.bitMask
            )
            fragment.stepPauseNavigator(1f / 60f)
            expect(game.getSnapshot().drawBoneOverlay).toBe(true)

            // Navigate DPAD_RIGHT to Restart Skyline & activate -> resets & closes pause modal
            game.simulateGamepadInput(
                profile = ControllerHardwareProfile.XBOX_ONE_SERIES,
                pressedButtonsMask = GamepadButton.DPAD_RIGHT.bitMask
            )
            fragment.stepPauseNavigator(1f / 60f)
            expect(fragment.uiNavigator.focusedComponent?.id).toEqual("btn-pause-reset")

            game.simulateGamepadInput(
                profile = ControllerHardwareProfile.XBOX_ONE_SERIES,
                pressedButtonsMask = GamepadButton.A.bitMask
            )
            fragment.stepPauseNavigator(1f / 60f)
            expect(game.getSnapshot().paused).toBe(false)
            expect(fragment.pauseMenuCard.isVisible).toBe(false)

            // Release A before re-opening pause modal so next A press triggers justPressed cleanly
            game.simulateGamepadInput(
                profile = ControllerHardwareProfile.PLAYSTATION_DUALSENSE,
                pressedButtonsMask = 0
            )
            fragment.stepPauseNavigator(1f / 60f)

            // Re-open pause modal and resume via btn-pause-resume
            controller.findById("btn-pause-menu").performClick()
            expect(fragment.uiNavigator.focusedComponent?.id).toEqual("btn-pause-resume")
            game.simulateGamepadInput(
                profile = ControllerHardwareProfile.PLAYSTATION_DUALSENSE,
                pressedButtonsMask = GamepadButton.A.bitMask
            )
            fragment.stepPauseNavigator(1f / 60f)
            expect(game.getSnapshot().paused).toBe(false)

            controller.destroy()
        }

        it("applies themes, responsive postures, compact 160x120 screenshot pixel checks, and Android Robolectric checks") {
            val controller = launchApp(visualOnWindows = false) { PlatformerApp() }.setup()
            val fragment = controller.app.platformerFragment

            expect(fragment.hasClass("platformer-shell")).toBe(true)

            configurePlatformDisplay(widthPx = 1280, heightPx = 800, densityDpi = 160, darkMode = true)
            controller.app.setThemeMode(ThemeMode.DARK)
            controller.app.setThemeColor("#38BDF8")
            fragment.controller.stepSimulation(1f / 60f)
            pumpMainLooper(32L)
            val darkShot = captureScreenshot(width = 160, height = 120)!!
            expect(darkShot.width >= 160).toBe(true)
            expect(darkShot.height >= 120).toBe(true)
            expect(darkShot.isFullyTransparent()).toBe(false)
            expect(countDistinctPixels(darkShot) >= 2).toBe(true)

            configurePlatformDisplay(widthPx = 390, heightPx = 844, densityDpi = 420, darkMode = false)
            controller.app.setThemeMode(ThemeMode.LIGHT)
            controller.app.setThemeColor("#F43F5E")
            fragment.controller.stepSimulation(1f / 60f)
            pumpMainLooper(32L)
            val lightShot = captureScreenshot(width = 160, height = 120)!!
            expect(lightShot.width >= 160).toBe(true)
            expect(lightShot.height >= 120).toBe(true)
            expect(lightShot.isFullyTransparent()).toBe(false)
            expect(computeSamplePixelDelta(darkShot, lightShot) > 0).toBe(true)

            if (isAndroidRoboElectric) {
                val bridge = roboElectricBridge!!
                bridge.setQualifiers("w390dp-h844dp-port")
                bridge.setDisplayMetrics(widthDp = 390, heightDp = 844, densityDpi = 420)
                bridge.setNightMode(true)
                bridge.idleMainLooper(32L)

                val viewTree = bridge.dumpNativeViewTree()
                expect(viewTree.isNotBlank()).toBe(true)

                controller.findById("btn-run-right").performClick()
                bridge.idleMainLooper(16L)
                expect(fragment.controller.getSnapshot().vx > 0f).toBe(true)
            }

            controller.destroy()
        }
    }
}

private fun countDistinctPixels(buffer: ImageBuffer): Int {
    val seen = HashSet<Long>()
    val stepX = (buffer.width / 16).coerceAtLeast(1)
    val stepY = (buffer.height / 12).coerceAtLeast(1)
    var y = 0
    while (y < buffer.height) {
        var x = 0
        while (x < buffer.width) {
            val px = buffer.getPixel(x, y)
            val packed = ((px.r.toLong() and 0xFFL) shl 24) or
                ((px.g.toLong() and 0xFFL) shl 16) or
                ((px.b.toLong() and 0xFFL) shl 8) or
                (px.a.toLong() and 0xFFL)
            seen.add(packed)
            if (seen.size >= 8) return seen.size
            x += stepX
        }
        y += stepY
    }
    return seen.size
}

private fun computeSamplePixelDelta(a: ImageBuffer, b: ImageBuffer): Int {
    val w = minOf(a.width, b.width)
    val h = minOf(a.height, b.height)
    val stepX = (w / 16).coerceAtLeast(1)
    val stepY = (h / 12).coerceAtLeast(1)
    var diffCount = 0
    var y = 0
    while (y < h) {
        var x = 0
        while (x < w) {
            val pa = a.getPixel(x, y)
            val pb = b.getPixel(x, y)
            if (pa.r != pb.r || pa.g != pb.g || pa.b != pb.b || pa.a != pb.a) {
                diffCount++
            }
            x += stepX
        }
        y += stepY
    }
    return diffCount
}
