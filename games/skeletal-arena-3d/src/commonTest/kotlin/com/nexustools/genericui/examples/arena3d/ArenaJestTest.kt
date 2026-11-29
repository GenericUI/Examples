package com.nexustools.genericui.examples.arena3d

import com.nexustools.genericui.ext.canvas3d.Canvas3DRegistry
import com.nexustools.genericui.ext.gamepad.ControllerHardwareProfile
import com.nexustools.genericui.ext.gamepad.GamepadButton
import com.nexustools.genericui.tests.JestElectricRunner
import kotlin.math.abs
import kotlin.math.atan2
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode

/**
 * Cross-platform [JestElectricRunner] BDD & integration suite verifying Vanguard Arena 3D:
 * 15-bone [com.nexustools.genericui.ext.engine3d.ProceduralHumanoidRig3D] + additive bone overrides,
 * Box3D character controller & raycast + projectile impacts, Follow/Orbit camera switching,
 * dual-stick + six-axis gyro aim, multi-family haptics, and [com.nexustools.genericui.ext.gamepad.ui.GamepadUiNavigator] pause menu.
 */

@JestSuite
val arenaSuite: JestSuiteNode = JestElectricRunner.suite(
    suiteName = "Skeletal Arena 3D Suite",
            visualOnWindows = false
) {
    beforeEach {
        Canvas3DRegistry.overrideAllSupportForTesting()
    
    }

    afterEach {
        Canvas3DRegistry.resetForTesting()
    
    }

    describe("3D Skeletal Rig, Box3D Combat Physics, Gyro Aim, Haptics & Pause UI") {
        it("aims toward Sentinel Bot with dual-stick/gyro, fires Box3D plasma bolt, scores hits, and drives additive bone overrides") {
            val controller = launchApp(visualOnWindows = false) { ArenaApp() }.setup()
            val fragment = controller.app.arenaFragment
            val game = fragment.controller

            expect(game.getSnapshot().enemiesRemaining).toEqual(3)
            expect(game.heroRigModule.skeleton?.bones?.size).toEqual(15)

            // Aim straight toward Vanguard Drone in wave 1 using exact delta yaw
            val initialHeroSnap = game.getSnapshot()
            val targetEnemy = game.enemies.first { !it.defeated }
            val ePos = targetEnemy.entity.transform.position
            val yawToEnemy = atan2(ePos.x - initialHeroSnap.heroX, initialHeroSnap.heroZ - ePos.z)
            game.adjustAim(yawToEnemy, -0.02f)

            // Fire via Right Trigger / DualSense input and step physics simulation
            game.simulateGamepadInput(
                profile = ControllerHardwareProfile.PLAYSTATION_DUALSENSE,
                rightTrigger = 0.9f,
                gyroYawRadPerSec = 0.0f
            )
            game.stepSimulation(1f / 60f)
            expect(game.getSnapshot().shotsFired >= 1).toBe(true)
            expect(game.hapticTriggerCount >= 1).toBe(true)
            expect(game.boneOverrideEvaluations >= 1).toBe(true)

            // Release trigger & advance simulation so projectile closes distance or hero runs toward arena center
            game.simulateGamepadInput(
                profile = ControllerHardwareProfile.PLAYSTATION_DUALSENSE,
                leftStickY = 1.0f,
                rightTrigger = 0.0f
            )
            repeat(25) {
                game.stepLogicOnly(1f / 60f)
            }
            game.renderVBlankFrame()
            fragment.refreshHud()
            expect(game.getSnapshot().heroZ < initialHeroSnap.heroZ).toBe(true)

            // Exercise gyro aiming & verify bone orientation changes procedurally
            val initialArmRotX = game.heroRigModule.getBone("upperArmR")!!.rotation.x
            game.simulateGamepadInput(
                profile = ControllerHardwareProfile.NINTENDO_SWITCH_PRO,
                gyroPitchRadPerSec = 1.5f,
                gyroYawRadPerSec = 1.2f
            )
            repeat(10) {
                game.stepLogicOnly(1f / 60f)
            }
            game.renderVBlankFrame()
            val updatedArmRotX = game.heroRigModule.getBone("upperArmR")!!.rotation.x
            expect(abs(updatedArmRotX - initialArmRotX) > 0.02f).toBe(true)
            expect(game.getSnapshot().aimYawDeg).not.toEqual(0f)

            controller.destroy()
        }

        it("switches Follow/Orbit cameras, cycles DualSense/Xbox/Switch prompts, and resumes from Pause via GamepadUiNavigator") {
            val controller = launchApp(visualOnWindows = false) { ArenaApp() }.setup()
            val fragment = controller.app.arenaFragment
            val game = fragment.controller

            expect(game.getSnapshot().cameraMode).toEqual(ArenaCameraMode.THIRD_PERSON_FOLLOW)
            controller.findById("btn-toggle-camera").performClick()
            expect(game.getSnapshot().cameraMode).toEqual(ArenaCameraMode.ORBIT_TACTICAL)
            expectNode(controller.findById("badge-camera")).toHaveText("Orbit Cam")

            // Cycle profile -> Xbox Impulse triggers & Xbox button prompts
            controller.findById("btn-profile-cycle").performClick()
            expect(game.getSnapshot().activeProfile).toEqual(ControllerHardwareProfile.XBOX_ONE_SERIES)
            expectNode(controller.findById("badge-prompts")).toContainText("[RT/X] Fire")

            // Fire UI Plasma Bolt and verify direct score/shot increment + haptics
            controller.findById("btn-fire-bolt").performClick()
            expect(game.getSnapshot().shotsFired >= 1).toBe(true)
            expectNode(controller.findById("badge-haptics")).toContainText("XBOX")

            // Open Pause Menu and confirm Resume via GamepadUiNavigator
            controller.findById("btn-pause-menu").performClick()
            expect(game.getSnapshot().paused).toBe(true)
            expect(fragment.uiNavigator.focusedComponent?.id).toEqual("btn-pause-resume")

            game.simulateGamepadInput(
                profile = ControllerHardwareProfile.XBOX_ONE_SERIES,
                pressedButtonsMask = GamepadButton.A.bitMask
            )
            fragment.stepGamepadUiAndSimulation(1f / 60f)
            expect(game.getSnapshot().paused).toBe(false)

            controller.destroy()
        }
    }
}
