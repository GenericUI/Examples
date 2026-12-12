package com.nexustools.genericui.examples.arena3d

import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.ext.box3d.Ray3D
import com.nexustools.genericui.ext.box3d.Vec3
import com.nexustools.genericui.ext.canvas3d.Canvas3DRegistry
import com.nexustools.genericui.ext.engine3d.ProceduralHumanoidRig3D
import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.tests.JestElectricRunner
import com.nexustools.knode.gamepad.AdaptiveTriggerEffect
import com.nexustools.knode.gamepad.ControllerFamily
import com.nexustools.knode.gamepad.ControllerHardwareProfile
import com.nexustools.knode.gamepad.GamepadButton
import com.nexustools.knode.gamepad.SwitchHomeLedPattern
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * Comprehensive 7-pillar cross-platform [JestElectricRunner] suite for Vanguard Arena 3D
 * (`examples/games/skeletal-arena-3d`), verifying shell/fragment lifecycle, 3D loop stepping via
 * `advanceTimersByTime`, 15-bone [ProceduralHumanoidRig3D] clips & `animateBoneLambda` aim
 * transforms, [com.nexustools.genericui.ext.engine3d.CharacterController3DModule] arena bounds,
 * projectile + [com.nexustools.genericui.ext.box3d.World3D.raycastClosest] combat hits,
 * [com.nexustools.genericui.ext.engine3d.FollowCamera3DModule] <->
 * [com.nexustools.genericui.ext.engine3d.OrbitCamera3DModule] matrix switching, multi-family
 * gamepad haptics + pause modal, themes/visual pixel deltas, and `JestElectricRunner (Android)`.
 */
@JestSuite
val arenaSuite: JestSuiteNode = JestElectricRunner.suite(
    suiteName = "Skeletal Arena 3D 7-Pillar Suite",
    visualOnWindows = false
) {
    beforeEach {
        Canvas3DRegistry.overrideAllSupportForTesting()
    }

    describe("Vanguard Arena 3D") {
        it("mounts TitleBar, MenuBar, and standalone ArenaFragment lifecycle cleanly with menu actions") {
            val fragCtrl = launchFragment { ArenaFragment() }.setup()
            expect(fragCtrl.fragment.children.isNotEmpty()).toBe(true)
            fragCtrl.pause()
            fragCtrl.stop()
            fragCtrl.destroy()

            val controller = launchApp(visualOnWindows = false) { ArenaApp() }.setup()
            val fragment = controller.app.arenaFragment
            expect(controller.app.mainWindow.getTitleBar() != null).toBe(true)
            expect(controller.app.mainWindow.getMenuBar() != null).toBe(true)
            expectNode(controller.findById("badge-wave")).toHaveText("Wave 1")

            controller.clickMenu("Camera & Pad", "Toggle Follow / Orbit Camera")
            expect(fragment.controller.getSnapshot().cameraMode).toEqual(ArenaCameraMode.ORBIT_TACTICAL)

            controller.clickMenu("Camera & Pad", "Toggle 6-Axis Gyro Aim")
            expect(fragment.controller.getSnapshot().gyroAimEnabled).toBe(false)

            controller.clickMenu("Camera & Pad", "Cycle Controller Profile")
            expect(fragment.controller.getSnapshot().activeProfile).toEqual(ControllerHardwareProfile.XBOX_ONE_SERIES)

            controller.clickMenu("Arena", "Pause / Resume")
            expect(fragment.controller.getSnapshot().paused).toBe(true)
            controller.clickMenu("Arena", "Pause / Resume")
            expect(fragment.controller.getSnapshot().paused).toBe(false)

            controller.findById("btn-fire-bolt").performClick()
            expect(fragment.controller.getSnapshot().shotsFired >= 1).toBe(true)
            controller.clickMenu("Arena", "Reset Arena")
            expect(fragment.controller.getSnapshot().shotsFired).toEqual(0)

            controller.destroy()
        }

        it("steps 3D arena loop via advanceTimersByTime and drives 15-bone ProceduralHumanoidRig3D walk, run, attack, and animateBoneLambda aim transforms") {
            val controller = launchApp(visualOnWindows = false) { ArenaApp() }.setup()
            val game = controller.app.arenaFragment.controller

            val skeleton = game.heroRigModule.skeleton!!
            expect(skeleton.bones.size).toEqual(15)
            for (expectedBoneName in ProceduralHumanoidRig3D.BONE_NAMES) {
                expect(game.heroRigModule.getBone(expectedBoneName) != null).toBe(true)
            }
            expect(game.heroRigModule.activeClip === game.heroRigModule.clips["walk"]).toBe(true)

            useFakeTimers()
            val fixedDt = 1f / 60f
            val loopHandle = fakeTimers.setInterval(16L) {
                game.stepSimulation(fixedDt)
            }
            try {
                // Idle -> Run clip transition while driving Left Stick forward
                game.simulateGamepadInput(
                    profile = ControllerHardwareProfile.PLAYSTATION_DUALSENSE,
                    leftStickY = 1.0f
                )
                advanceTimersByTime(16L * 10L)
                expect(game.heroRigModule.activeClip === game.heroRigModule.clips["run"]).toBe(true)
                expect(game.boneOverrideEvaluations >= 10).toBe(true)

                // Releasing stick transitions Run -> Walk clip
                game.simulateGamepadInput(profile = ControllerHardwareProfile.PLAYSTATION_DUALSENSE)
                advanceTimersByTime(16L * 4L)
                expect(game.heroRigModule.activeClip === game.heroRigModule.clips["walk"]).toBe(true)

                // Firing switches activeClip to attack and animateBoneLambda/aim updates upperArmR + head + chest
                val armBeforeX = game.heroRigModule.getBone("upperArmR")!!.rotation.x
                val headBeforeY = game.heroRigModule.getBone("head")!!.rotation.y
                val chestBeforeY = game.heroRigModule.getBone("chest")!!.rotation.y

                game.simulateGamepadInput(
                    profile = ControllerHardwareProfile.NINTENDO_SWITCH_PRO,
                    rightStickX = 0.85f,
                    rightStickY = 0.75f,
                    rightTrigger = 0.9f,
                    gyroYawRadPerSec = 1.2f,
                    gyroPitchRadPerSec = 1.1f
                )
                advanceTimersByTime(16L * 4L)
                expect(game.heroRigModule.activeClip === game.heroRigModule.clips["attack"]).toBe(true)
                expect(abs(game.heroRigModule.getBone("upperArmR")!!.rotation.x - armBeforeX) > 0.02f).toBe(true)
                expect(abs(game.heroRigModule.getBone("head")!!.rotation.y - headBeforeY) > 0.02f).toBe(true)
                expect(abs(game.heroRigModule.getBone("chest")!!.rotation.y - chestBeforeY) > 0.01f).toBe(true)
            } finally {
                loopHandle.cancel()
                useRealTimers()
            }

            controller.destroy()
        }

        it("clamps CharacterController3DModule movement to arena boundary and detects World3D.raycastClosest and projectile enemy hits") {
            val controller = launchApp(visualOnWindows = false) { ArenaApp() }.setup()
            val fragment = controller.app.arenaFragment
            val game = fragment.controller

            // Drive CharacterController3DModule past East wall and verify arena [-15.5, 15.5] boundary clamping
            game.simulateGamepadInput(
                profile = ControllerHardwareProfile.XBOX_ONE_SERIES,
                leftStickX = 1.0f
            )
            repeat(150) { game.stepLogicOnly(1f / 60f) }
            val atEastBoundary = game.getSnapshot()
            expect(atEastBoundary.heroX > 14.0f).toBe(true)
            expect(atEastBoundary.heroX <= 15.5f).toBe(true)

            // Reset arena cleanly and advance down center corridor toward Vanguard Drone
            game.resetArena()
            game.simulateGamepadInput(
                profile = ControllerHardwareProfile.PLAYSTATION_DUALSENSE,
                leftStickY = 1.0f
            )
            repeat(45) { game.stepLogicOnly(1f / 60f) }
            game.simulateGamepadInput(profile = ControllerHardwareProfile.PLAYSTATION_DUALSENSE)

            val snap = game.getSnapshot()
            val targetEnemy = game.enemies[1] // Vanguard Drone patrolling center corridor
            val ePos = targetEnemy.entity.transform.position
            val dx = ePos.x - snap.heroX
            val dy = (ePos.y + 0.9f) - (snap.heroY + 1.25f)
            val dz = ePos.z - snap.heroZ
            val horiz = hypot(dx, dz).coerceAtLeast(0.001f)

            // Direct World3D.raycastClosest verifies 3D collider intersection along sightline (offset past hero capsule)
            val rayDirX = dx / horiz
            val rayDirZ = dz / horiz
            val rayHit = game.physicsSubsystem.world.raycastClosest(
                Ray3D(
                    origin = Vec3(snap.heroX + rayDirX * 0.7f, ePos.y + 0.25f, snap.heroZ + rayDirZ * 0.7f),
                    direction = Vec3(rayDirX, 0f, rayDirZ),
                    maxDistance = 40f
                )
            )
            expect(rayHit != null).toBe(true)
            expect(rayHit!!.distance > 0.5f).toBe(true)

            // Aim exact yaw & pitch at targetEnemy, fire Box3D plasma bolt, and confirm HP decrement
            val targetYaw = atan2(dx, -dz)
            val targetPitch = atan2(dy, horiz)
            val curYaw = snap.aimYawDeg * (PI.toFloat() / 180f)
            val curPitch = snap.aimPitchDeg * (PI.toFloat() / 180f)
            game.adjustAim(targetYaw - curYaw, targetPitch - curPitch)

            val initialHp = targetEnemy.hp
            expect(game.firePlasmaBolt()).toBe(true)
            repeat(45) {
                game.stepLogicOnly(1f / 60f)
                if (game.getSnapshot().hitsLanded >= 1) return@repeat
            }
            fragment.refreshHud()
            expect(game.getSnapshot().hitsLanded >= 1).toBe(true)
            expect(targetEnemy.hp < initialHp).toBe(true)
            expect(game.getSnapshot().score >= 50).toBe(true)

            controller.destroy()
        }

        it("toggles FollowCamera3DModule and OrbitCamera3DModule with distinct camera world and inverse matrices") {
            val controller = launchApp(visualOnWindows = false) { ArenaApp() }.setup()
            val game = controller.app.arenaFragment.controller

            expect(game.getSnapshot().cameraMode).toEqual(ArenaCameraMode.THIRD_PERSON_FOLLOW)
            expect(game.host.activeCamera === game.followCameraModule.camera).toBe(true)

            game.stepSimulation(1f / 60f)
            val followMatrix = game.followPerspectiveCamera.matrixWorld.elements.copyOf()
            val followInvMatrix = game.followPerspectiveCamera.matrixWorldInverse.elements.copyOf()

            controller.findById("btn-toggle-camera").performClick()
            expect(game.getSnapshot().cameraMode).toEqual(ArenaCameraMode.ORBIT_TACTICAL)
            expect(game.host.activeCamera === game.orbitCameraModule.camera).toBe(true)
            expectNode(controller.findById("badge-camera")).toHaveText("Orbit Cam")

            game.stepSimulation(1f / 60f)
            game.orbitPerspectiveCamera.updateMatrixWorld()
            val orbitMatrix = game.orbitPerspectiveCamera.matrixWorld.elements
            val orbitInvMatrix = game.orbitPerspectiveCamera.matrixWorldInverse.elements

            var worldDelta = 0f
            var invDelta = 0f
            for (i in followMatrix.indices) {
                worldDelta += abs(followMatrix[i] - orbitMatrix[i])
                invDelta += abs(followInvMatrix[i] - orbitInvMatrix[i])
            }
            expect(worldDelta > 1.0f).toBe(true)
            expect(invDelta > 0.5f).toBe(true)

            controller.findById("btn-toggle-camera").performClick()
            expect(game.getSnapshot().cameraMode).toEqual(ArenaCameraMode.THIRD_PERSON_FOLLOW)
            expectNode(controller.findById("badge-camera")).toHaveText("Follow Cam")

            controller.destroy()
        }

        it("triggers DualSense, Xbox, and Switch Pro haptic profiles and navigates Pause modal via GamepadUiNavigator") {
            val controller = launchApp(visualOnWindows = false) { ArenaApp() }.setup()
            val fragment = controller.app.arenaFragment
            val game = fragment.controller

            // DualSense adaptive triggers & lightbar RGB
            game.simulateGamepadInput(profile = ControllerHardwareProfile.PLAYSTATION_DUALSENSE)
            game.gamepadManager.pollAll()
            controller.findById("btn-fire-bolt").performClick()
            val psSnap = game.gamepadManager.snapshot(0)
            expect(psSnap.family).toEqual(ControllerFamily.PLAYSTATION)
            expect(psSnap.playStation?.rightAdaptiveTrigger is AdaptiveTriggerEffect.VibrationPulse).toBe(true)
            expect(psSnap.playStation?.leftAdaptiveTrigger is AdaptiveTriggerEffect.ContinuousResistance).toBe(true)
            expect(psSnap.playStation?.lightbarR).toEqual(236)

            // Cycle -> Xbox Impulse triggers & prompts
            controller.findById("btn-profile-cycle").performClick()
            controller.findById("btn-fire-bolt").performClick()
            val xbSnap = game.gamepadManager.snapshot(0)
            expect(xbSnap.family).toEqual(ControllerFamily.XBOX)
            expect(xbSnap.xbox?.lastImpulseRumble != null).toBe(true)
            expectNode(controller.findById("badge-prompts")).toContainText("[RT/X] Fire")
            expectNode(controller.findById("badge-haptics")).toContainText("XBOX")

            // Cycle -> Switch Pro HD Rumble, Home LED pattern, and positional labels
            controller.findById("btn-profile-cycle").performClick()
            controller.findById("btn-fire-bolt").performClick()
            val swSnap = game.gamepadManager.snapshot(0)
            expect(swSnap.family).toEqual(ControllerFamily.NINTENDO_SWITCH)
            expect(swSnap.switchFeatures?.lastHdRumble != null).toBe(true)
            expect(swSnap.switchFeatures?.homeLedPattern).toEqual(SwitchHomeLedPattern.SLOW_BREATHE)
            expect(swSnap.resolveButtonLabel(GamepadButton.A)).toEqual("B")

            // Pause modal open -> DPAD_RIGHT to Switch Camera -> confirm -> navigate back & Resume
            controller.findById("btn-pause-menu").performClick()
            expect(game.getSnapshot().paused).toBe(true)
            expect(fragment.pauseMenuCard.isVisible).toBe(true)
            expect(fragment.uiNavigator.focusedComponent?.id).toEqual("btn-pause-resume")

            game.simulateGamepadInput(
                profile = ControllerHardwareProfile.XBOX_ONE_SERIES,
                pressedButtonsMask = GamepadButton.DPAD_RIGHT.bitMask
            )
            fragment.stepGamepadUiAndSimulation(1f / 60f)
            expect(fragment.uiNavigator.focusedComponent?.id).toEqual("btn-pause-camera")

            game.simulateGamepadInput(
                profile = ControllerHardwareProfile.XBOX_ONE_SERIES,
                pressedButtonsMask = GamepadButton.A.bitMask
            )
            fragment.stepGamepadUiAndSimulation(1f / 60f)
            expect(game.getSnapshot().cameraMode).toEqual(ArenaCameraMode.ORBIT_TACTICAL)

            game.simulateGamepadInput(
                profile = ControllerHardwareProfile.XBOX_ONE_SERIES,
                pressedButtonsMask = GamepadButton.DPAD_LEFT.bitMask
            )
            fragment.stepGamepadUiAndSimulation(1f / 60f)
            expect(fragment.uiNavigator.focusedComponent?.id).toEqual("btn-pause-resume")

            game.simulateGamepadInput(
                profile = ControllerHardwareProfile.XBOX_ONE_SERIES,
                pressedButtonsMask = GamepadButton.A.bitMask
            )
            fragment.stepGamepadUiAndSimulation(1f / 60f)
            expect(game.getSnapshot().paused).toBe(false)
            expect(fragment.pauseMenuCard.isVisible).toBe(false)

            controller.destroy()
        }

        it("applies themes, responsive postures, compact 160x120 screenshot pixel checks, and Android Robolectric checks") {
            val controller = launchApp(visualOnWindows = false) { ArenaApp() }.setup()
            val fragment = controller.app.arenaFragment

            expect(fragment.hasClass("arena-shell")).toBe(true)

            configurePlatformDisplay(widthPx = 1280, heightPx = 800, densityDpi = 160, darkMode = true)
            controller.app.setThemeMode(ThemeMode.DARK)
            controller.app.setThemeColor("#EC4899")
            fragment.controller.stepSimulation(1f / 60f)
            pumpMainLooper(32L)
            val darkShot = captureScreenshot(width = 160, height = 120)!!
            expect(darkShot.width >= 160).toBe(true)
            expect(darkShot.height >= 120).toBe(true)
            expect(darkShot.isFullyTransparent()).toBe(false)
            expect(countDistinctPixels(darkShot) >= 2).toBe(true)

            configurePlatformDisplay(widthPx = 390, heightPx = 844, densityDpi = 420, darkMode = false)
            controller.app.setThemeMode(ThemeMode.LIGHT)
            controller.app.setThemeColor("#38BDF8")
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

                controller.findById("btn-fire-bolt").performClick()
                bridge.idleMainLooper(16L)
                expect(fragment.controller.getSnapshot().shotsFired >= 1).toBe(true)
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
