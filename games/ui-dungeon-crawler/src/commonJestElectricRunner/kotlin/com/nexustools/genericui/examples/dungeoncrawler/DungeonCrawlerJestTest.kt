package com.nexustools.genericui.examples.dungeoncrawler

import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.tests.JestElectricRunner
import com.nexustools.knode.gamepad.AdaptiveTriggerEffect
import com.nexustools.knode.gamepad.ControllerFamily
import com.nexustools.knode.gamepad.ControllerHardwareProfile
import com.nexustools.knode.gamepad.GamepadButton
import com.nexustools.knode.gamepad.GamepadFrameSnapshot
import com.nexustools.knode.gamepad.PlayStationControllerFeatures
import com.nexustools.knode.gamepad.SwitchControllerFeatures
import com.nexustools.knode.gamepad.SwitchHomeLedPattern
import com.nexustools.knode.gamepad.XboxControllerFeatures
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import kotlin.math.abs

/**
 * Comprehensive 7-pillar cross-platform [JestElectricRunner] suite for Abyssal Crypt
 * (`examples/games/ui-dungeon-crawler`), verifying shell/fragment lifecycle, deterministic 11x9
 * dungeon traversal/combat/floors/restart, [com.nexustools.genericui.ext.engine.svg.HumanoidSkeleton2DFactory]
 * poses, multi-family [GamepadFrameSnapshot] glyphs & haptics, strategy switching, themes/visual
 * pixel deltas, and `JestElectricRunner (Android)` integration.
 */
@JestSuite
val dungeonCrawlerSuite: JestSuiteNode = JestElectricRunner.suite(
    suiteName = "UI Dungeon Crawler 7-Pillar Suite",
    visualOnWindows = false
) {
    describe("Abyssal Crypt Dungeon Crawler") {
        it("mounts TitleBar, MenuBar, and standalone DungeonCrawlerFragment lifecycle cleanly with menu actions") {
            val fragCtrl = launchFragment { DungeonCrawlerFragment() }.setup()
            expect(fragCtrl.fragment.children.isNotEmpty()).toBe(true)
            fragCtrl.pause()
            fragCtrl.stop()
            fragCtrl.destroy()

            val controller = launchApp(visualOnWindows = false) { DungeonCrawlerApp() }.setup()
            val fragment = controller.app.dungeonFragment
            expect(controller.app.mainWindow.getTitleBar() != null).toBe(true)
            expect(controller.app.mainWindow.getMenuBar() != null).toBe(true)
            expectNode(controller.findById("badge-floor")).toHaveText("Floor 1/3")

            controller.clickMenu("Controller", "Cycle Hardware Profile")
            expect(fragment.controller.getSnapshot().activeProfile).toEqual(ControllerHardwareProfile.NINTENDO_SWITCH_PRO)

            controller.clickMenu("Controller", "Toggle Gyro Cursor")
            expect(fragment.controller.getSnapshot().gyroAimCursorEnabled).toBe(true)

            controller.clickMenu("Expedition", "Pause / Resume")
            expect(fragment.controller.getSnapshot().paused).toBe(true)
            controller.clickMenu("Expedition", "Pause / Resume")
            expect(fragment.controller.getSnapshot().paused).toBe(false)

            controller.findById("btn-move-up").performClick()
            expect(fragment.controller.getSnapshot().turnCount).toEqual(1)
            controller.clickMenu("Expedition", "Restart Run")
            expect(fragment.controller.getSnapshot().turnCount).toEqual(0)
            expect(fragment.controller.getSnapshot().heroY).toEqual(7)

            controller.destroy()
        }

        it("enforces deterministic 11x9 grid traversal, outer and interior wall collision blocking, and tile inspection") {
            val controller = launchApp(visualOnWindows = false) { DungeonCrawlerApp() }.setup()
            val fragment = controller.app.dungeonFragment
            val game = fragment.controller

            val floor1 = DungeonFloorGenerator.generateFloor(1)
            expect(floor1.width).toEqual(11)
            expect(floor1.height).toEqual(9)
            expect(game.getSnapshot().heroX).toEqual(1)
            expect(game.getSnapshot().heroY).toEqual(7)

            // Outer boundary walls at x=0 and y=8 block movement without advancing turns
            val westBlockMsg = game.moveHero(-1, 0)
            expect(westBlockMsg).toContain("Wall")
            expect(game.getSnapshot().heroX).toEqual(1)
            expect(game.getSnapshot().turnCount).toEqual(0)

            val southBlockMsg = game.moveHero(0, 1)
            expect(southBlockMsg).toContain("Wall")
            expect(game.getSnapshot().heroY).toEqual(7)
            expect(game.getSnapshot().turnCount).toEqual(0)

            // Move north to (1, 6) and east onto Ironbound Chest at (2, 6), then block on pillar at (3, 6)
            controller.findById("btn-move-up").performClick()
            controller.findById("btn-move-right").performClick()
            expect(game.getSnapshot().heroX).toEqual(2)
            expect(game.getSnapshot().heroY).toEqual(6)

            val pillarBlockMsg = game.moveHero(1, 0)
            expect(pillarBlockMsg).toContain("Stone Wall")
            expect(game.getSnapshot().heroX).toEqual(2)

            // Distant tile click inspects actor/terrain and moves inspection cursor
            controller.findById("tile-9-1").performClick()
            expect(game.getSnapshot().cursorGridX).toEqual(9)
            expect(game.getSnapshot().cursorGridY).toEqual(1)
            expect(game.combatLog.first()).toContain("Descent Stairs")

            controller.destroy()
        }

        it("resolves enemy combat, chest loot, potion healing, multi-floor descent, game-over, and restart") {
            val controller = launchApp(visualOnWindows = false) { DungeonCrawlerApp() }.setup()
            val fragment = controller.app.dungeonFragment
            val game = fragment.controller

            // Open Ironbound Chest at (2, 6) -> +2 ATK, +1 relic, +80 score
            controller.findById("btn-move-up").performClick()
            controller.findById("btn-move-right").performClick()
            val afterChest = game.getSnapshot()
            expect(afterChest.relicsCollected).toEqual(1)
            expect(afterChest.heroAtk).toEqual(8)
            expect(afterChest.score >= 84).toBe(true)

            // Advance toward Tunnel Lurker (starts at 6, 5) and fight to defeat
            controller.findById("btn-move-up").performClick() // (2, 5)
            controller.findById("btn-move-right").performClick() // (3, 5) -> goblin moves to (4, 5)
            val preCombatScore = game.getSnapshot().score
            controller.findById("btn-move-right").performClick() // Strike goblin at (4, 5)
            controller.findById("btn-strike").performClick() // Finish goblin
            expect(game.getSnapshot().score > preCombatScore).toBe(true)

            // Step onto Spike Trap at (3, 4) to take damage, then drink potion to restore HP
            game.moveHero(0, -1) // (3, 4) -> Spike Trap (-5 HP)
            val hurtHp = game.getSnapshot().heroHp
            expect(hurtHp < 36).toBe(true)
            controller.findById("btn-potion").performClick()
            expect(game.getSnapshot().potions).toEqual(0)
            expect(game.getSnapshot().heroHp > hurtHp).toBe(true)

            // Navigate to top corridor x=1, y=1 and cross to stairs at (9, 1) to descend to Floor 2
            game.moveHero(-1, 0) // (2, 4)
            game.moveHero(-1, 0) // (1, 4)
            var upGuard = 0
            while (game.getSnapshot().heroY > 1 && game.getSnapshot().heroAlive && upGuard++ < 32) {
                game.moveHero(0, -1)
            }
            var rightGuard = 0
            while (game.getSnapshot().floor == 1 && game.getSnapshot().heroAlive && rightGuard++ < 32) {
                game.moveHero(1, 0)
            }
            fragment.refreshUi()
            expect(game.getSnapshot().floor).toEqual(2)
            expectNode(controller.findById("badge-floor")).toHaveText("Floor 2/3")

            // Trigger game-over via repeated Spike Trap steps on Floor 2 at (3, 4)
            var reachRow4 = 0
            while (game.getSnapshot().heroY > 4 && game.getSnapshot().heroAlive && reachRow4++ < 16) {
                game.moveHero(0, -1)
            }
            var trapGuard = 0
            while (game.getSnapshot().heroAlive && trapGuard++ < 64) {
                val curX = game.getSnapshot().heroX
                when {
                    curX < 3 -> game.moveHero(1, 0)
                    else -> game.moveHero(-1, 0)
                }
            }
            fragment.refreshUi()
            expect(game.getSnapshot().heroAlive).toBe(false)
            expectNode(controller.findById("text-hero-stats")).toContainText("FALLEN")
            expect(game.moveHero(0, -1)).toContain("ended")

            // Restart restores Floor 1, full HP, and active expedition
            controller.findById("btn-restart-run").performClick()
            val restarted = game.getSnapshot()
            expect(restarted.floor).toEqual(1)
            expect(restarted.heroAlive).toBe(true)
            expect(restarted.heroHp).toEqual(36)
            expect(restarted.potions).toEqual(1)
            expect(restarted.score).toEqual(0)
            expectNode(controller.findById("badge-floor")).toHaveText("Floor 1/3")

            controller.destroy()
        }

        it("drives HumanoidSkeleton2DFactory 11-bone heraldry poses and SVG export across walk keyframes") {
            val controller = launchApp(visualOnWindows = false) { DungeonCrawlerApp() }.setup()
            val game = controller.app.dungeonFragment.controller

            val skeleton = game.heroHeraldrySkeleton
            expect(skeleton.bones.size).toEqual(11)
            val thighL = skeleton.getBone("thighL")!!
            val armR = skeleton.getBone("upperArmR")!!

            game.heroHeraldryAnimator.evaluateAtProgress(0.0f)
            val thighAtStart = thighL.localAngleRad
            val armAtStart = armR.localAngleRad

            game.heroHeraldryAnimator.evaluateAtProgress(0.25f)
            val thighAtQuarter = thighL.localAngleRad
            val armAtQuarter = armR.localAngleRad
            expect(abs(thighAtQuarter - thighAtStart) > 0.2f).toBe(true)
            expect(abs(armAtQuarter - armAtStart) > 0.2f).toBe(true)

            // Prime initial VBlank frame timestamp so stepFlashProgress advances from anchored baseline
            game.stepEngineTick(0.05f)
            val prevFlash = game.stepFlashProgress
            repeat(4) { game.stepEngineTick(0.08f) }
            expect(abs(game.stepFlashProgress - prevFlash) > 0.01f).toBe(true)

            val svgMarkup = skeleton.exportSvgMarkup(128, 128)
            expect(svgMarkup).toContain("<svg")
            expect(svgMarkup).toContain("data-bone=\"thighL\"")

            controller.destroy()
        }

        it("resolves Xbox, DualSense, and Switch Pro GamepadFrameSnapshot labels, triggers/rumble/LEDs, and gyro cursor") {
            val controller = launchApp(visualOnWindows = false) { DungeonCrawlerApp() }.setup()
            val fragment = controller.app.dungeonFragment
            val game = fragment.controller

            // Verify GamepadFrameSnapshot.resolveButtonLabel across all 3 controller families
            val xboxSnap = GamepadFrameSnapshot(
                connected = true,
                profile = ControllerHardwareProfile.XBOX_ONE_SERIES,
                xbox = XboxControllerFeatures()
            )
            val psSnap = GamepadFrameSnapshot(
                connected = true,
                profile = ControllerHardwareProfile.PLAYSTATION_DUALSENSE,
                playStation = PlayStationControllerFeatures()
            )
            val switchSnap = GamepadFrameSnapshot(
                connected = true,
                profile = ControllerHardwareProfile.NINTENDO_SWITCH_PRO,
                switchFeatures = SwitchControllerFeatures(usePositionalActionButtons = true)
            )
            expect(xboxSnap.resolveButtonLabel(GamepadButton.A)).toEqual("A")
            expect(xboxSnap.resolveButtonLabel(GamepadButton.LEFT_BUMPER)).toEqual("LB")
            expect(psSnap.resolveButtonLabel(GamepadButton.A)).toEqual("Cross")
            expect(psSnap.resolveButtonLabel(GamepadButton.X)).toEqual("Square")
            expect(psSnap.resolveButtonLabel(GamepadButton.RIGHT_BUMPER)).toEqual("R1")
            expect(switchSnap.resolveButtonLabel(GamepadButton.A)).toEqual("B")
            expect(switchSnap.resolveButtonLabel(GamepadButton.B)).toEqual("A")
            expect(switchSnap.resolveButtonLabel(GamepadButton.RIGHT_BUMPER)).toEqual("R")

            // DualSense synthetic snapshot + haptic feedback check
            game.simulateGamepadInput(profile = ControllerHardwareProfile.PLAYSTATION_DUALSENSE)
            game.gamepadManager.pollAll()
            game.moveHero(-1, 0) // Wall bump triggers feedback
            val psState = game.gamepadManager.snapshot(0)
            expect(psState.family).toEqual(ControllerFamily.PLAYSTATION)
            expect(psState.playStation?.rightAdaptiveTrigger is AdaptiveTriggerEffect.SectionResistance).toBe(true)
            expect(psState.playStation?.lightbarB).toEqual(238)

            // Switch Pro cycle -> HD rumble + player/home LED state
            controller.findById("btn-profile-cycle").performClick()
            val swState = game.gamepadManager.snapshot(0)
            expect(swState.family).toEqual(ControllerFamily.NINTENDO_SWITCH)
            expect(swState.switchFeatures?.playerLedMask).toEqual(1)
            expect(swState.switchFeatures?.homeLedPattern).toEqual(SwitchHomeLedPattern.SOLID_ON)
            expect(swState.switchFeatures?.lastHdRumble != null).toBe(true)
            expectNode(controller.findById("badge-prompts")).toContainText("[B] Move/Act")

            // Xbox Series synthetic snapshot -> impulse rumble + Xbox prompt labels
            game.simulateGamepadInput(
                profile = ControllerHardwareProfile.XBOX_ONE_SERIES,
                pressedButtonsMask = GamepadButton.DPAD_UP.bitMask
            )
            fragment.stepGamepadUiAndEngine(1f / 60f)
            game.moveHero(-1, 0)
            val xbState = game.gamepadManager.snapshot(0)
            expect(xbState.family).toEqual(ControllerFamily.XBOX)
            expect(xbState.xbox?.lastImpulseRumble != null).toBe(true)
            fragment.refreshUi()
            expectNode(controller.findById("badge-prompts")).toContainText("[A] Move/Act")

            // Gyro aim cursor toggle ON -> six-axis yaw/pitch moves cursor -> toggle OFF
            controller.findById("btn-gyro-cursor").performClick()
            expect(game.getSnapshot().gyroAimCursorEnabled).toBe(true)
            val startCursorX = game.getSnapshot().cursorGridX
            repeat(18) {
                game.simulateGamepadInput(
                    profile = ControllerHardwareProfile.NINTENDO_SWITCH_PRO,
                    gyroYawRadPerSec = 1.6f,
                    gyroPitchRadPerSec = 0.8f
                )
                game.stepEngineTick(1f / 30f)
            }
            fragment.refreshUi()
            expect(game.getSnapshot().cursorGridX > startCursorX).toBe(true)
            expectNode(controller.findById("badge-gyro-cursor")).toContainText("Gyro ON")

            controller.findById("btn-gyro-cursor").performClick()
            expect(game.getSnapshot().gyroAimCursorEnabled).toBe(false)
            expectNode(controller.findById("badge-gyro-cursor")).toContainText("Gyro OFF")

            controller.destroy()
        }

        it("switches live between DungeonFocusNavigationStrategy and DefaultSpatialGamepadUiNavigationStrategy with pause modal") {
            val controller = launchApp(visualOnWindows = false) { DungeonCrawlerApp() }.setup()
            val fragment = controller.app.dungeonFragment
            val game = fragment.controller

            expect(fragment.uiNavigator.strategy === fragment.customFocusStrategy).toBe(true)
            expect(fragment.uiNavigator.focusedComponent?.id).toEqual("btn-move-up")
            expect(fragment.actionMoveUpBtn.hasClass("dungeon-gamepad-focus")).toBe(true)

            // Navigate right via D-Pad under custom strategy
            game.simulateGamepadInput(
                profile = ControllerHardwareProfile.PLAYSTATION_DUALSENSE,
                pressedButtonsMask = GamepadButton.DPAD_RIGHT.bitMask
            )
            fragment.stepGamepadUiAndEngine(1f / 60f)
            expect(fragment.uiNavigator.focusedComponent?.id).toEqual("btn-move-left")
            expect(fragment.actionMoveUpBtn.hasClass("dungeon-gamepad-focus")).toBe(false)
            expect(fragment.customFocusStrategy.focusTransitionCount >= 1).toBe(true)

            // Shoulder bumper triggers zone jump in custom strategy
            game.simulateGamepadInput(
                profile = ControllerHardwareProfile.PLAYSTATION_DUALSENSE,
                pressedButtonsMask = GamepadButton.RIGHT_BUMPER.bitMask
            )
            fragment.stepGamepadUiAndEngine(1f / 60f)
            expect(fragment.customFocusStrategy.lastNavigationEvent.isNotEmpty()).toBe(true)

            // Switch to Zero-Config DefaultSpatialGamepadUiNavigationStrategy
            controller.findById("btn-focus-mode").performClick()
            expect(game.getSnapshot().focusMode).toEqual(DungeonFocusMode.ZERO_CONFIG_SPATIAL)
            expect(fragment.uiNavigator.strategy === fragment.defaultSpatialStrategy).toBe(true)
            expectNode(controller.findById("btn-focus-mode")).toHaveText("Focus: Zero-Config")

            // Open pause modal & confirm Resume with GamepadButton.A
            controller.findById("btn-pause-menu").performClick()
            expect(game.getSnapshot().paused).toBe(true)
            expect(fragment.uiNavigator.focusedComponent?.id).toEqual("btn-pause-resume")

            game.simulateGamepadInput(
                profile = ControllerHardwareProfile.XBOX_ONE_SERIES,
                pressedButtonsMask = GamepadButton.A.bitMask
            )
            fragment.stepGamepadUiAndEngine(1f / 60f)
            expect(game.getSnapshot().paused).toBe(false)

            // Switch back to custom strategy via menu
            controller.clickMenu("Controller", "Switch Focus Strategy")
            expect(fragment.uiNavigator.strategy === fragment.customFocusStrategy).toBe(true)

            controller.destroy()
        }

        it("applies themes, responsive postures, compact 160x120 screenshot pixel deltas, and Android Robolectric touch D-pad checks") {
            val controller = launchApp(visualOnWindows = false) { DungeonCrawlerApp() }.setup()
            val fragment = controller.app.dungeonFragment

            expect(fragment.hasClass("dungeon-shell")).toBe(true)
            expect(fragment.actionMoveUpBtn.hasClass("dungeon-tile-btn")).toBe(false)

            configurePlatformDisplay(widthPx = 1280, heightPx = 800, densityDpi = 160, darkMode = true)
            controller.app.setThemeMode(ThemeMode.DARK)
            controller.app.setThemeColor("#F59E0B")
            pumpMainLooper(32L)
            val darkShot = captureScreenshot(width = 160, height = 120)!!
            expect(darkShot.width >= 160).toBe(true)
            expect(darkShot.height >= 120).toBe(true)
            expect(darkShot.isFullyTransparent()).toBe(false)
            expect(countDistinctPixels(darkShot) >= 2).toBe(true)

            configurePlatformDisplay(widthPx = 390, heightPx = 844, densityDpi = 420, darkMode = false)
            controller.app.setThemeMode(ThemeMode.LIGHT)
            controller.app.setThemeColor("#10B981")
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

                // Exercise Android touch D-pad clicks inside Robolectric sandbox
                controller.findById("btn-move-up").performClick()
                controller.findById("btn-move-right").performClick()
                bridge.idleMainLooper(16L)
                expect(fragment.controller.getSnapshot().heroX).toEqual(2)
                expect(fragment.controller.getSnapshot().heroY).toEqual(6)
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
