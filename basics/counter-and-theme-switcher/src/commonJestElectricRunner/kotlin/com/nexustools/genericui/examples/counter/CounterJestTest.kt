package com.nexustools.genericui.examples.counter

import com.nexustools.genericui.component.system.PreferenceStore
import com.nexustools.genericui.enums.bootstrap.BootstrapSize
import com.nexustools.genericui.enums.bootstrap.BootstrapType
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.tests.JestElectricRunner
import com.nexustools.knode.codecs.BinaryValue
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode

/**
 * Automated cross-platform [JestElectricRunner] 7-pillar UI test suite for
 * the Counter & Theme Switcher example.
 */
@JestSuite
val counterSuite: JestSuiteNode = JestElectricRunner.suite(
    suiteName = "Counter & Theme Switcher JestElectric Suite",
    visualOnWindows = false
) {
    describe("Counter Interactions, Step Multiplier, Theme, Persistence & Visual Checks") {
        it("increments, decrements, and resets the counter via native button clicks") {
            val store = PreferenceStore("CounterTestStore_1").apply { clear() }
            val controller = launchApp(visualOnWindows = false) { CounterApp(store) }

            expect(controller.app.mainWindow.getTitleBar()).toBeNotNull()
            expect(controller.app.mainWindow.getMenuBar()).toBeNotNull()
            expectNode(controller.findById("counter-value-badge")).toBeVisible()
            expectNode(controller.findById("counter-value-badge")).toHaveText("0")

            controller.findById("btn-increment").performClick()
            controller.findById("btn-increment").performClick()
            expectNode(controller.findById("counter-value-badge")).toHaveText("2")
            expect(controller.app.counterFragment.counterMagnitudeBar.label).toContain("Count: 2")
            expect(controller.app.counterFragment.storeInspectorTable.rows.size).toBe(8)

            controller.findById("btn-decrement").performClick()
            expectNode(controller.findById("counter-value-badge")).toHaveText("1")

            controller.findById("btn-reset").performClick()
            expectNode(controller.findById("counter-value-badge")).toHaveText("0")
            controller.destroy()

            // Verify standalone Fragment lifecycle pause/resume/re-mount idempotency
            val fragController = launchFragment { CounterFragment(store) }.setup()
            fragController.pause().resume()
            fragController.findById("btn-increment").performClick()
            expectNode(fragController.findById("counter-value-badge")).toHaveText("1")
            fragController.destroy()
        }

        it("applies the selected step size multiplier (1, 5, 10) to increment and decrement") {
            val store = PreferenceStore("CounterTestStore_2").apply { clear() }
            val controller = launchApp(visualOnWindows = false) { CounterApp(store) }

            controller.findById("select-step").performSelectValue("5")
            expectNode(controller.findById("badge-step-multiplier")).toHaveText("Step: +/-5")
            controller.findById("btn-increment").performClick()
            expectNode(controller.findById("counter-value-badge")).toHaveText("5")

            controller.findById("btn-increment").performClick()
            expectNode(controller.findById("counter-value-badge")).toHaveText("10")

            controller.findById("select-step").performSelectValue("10")
            expectNode(controller.findById("badge-step-multiplier")).toHaveText("Step: +/-10")
            controller.findById("btn-decrement").performClick()
            expectNode(controller.findById("counter-value-badge")).toHaveText("0")

            controller.findById("btn-decrement").performClick()
            expectNode(controller.findById("counter-value-badge")).toHaveText("-10")

            // Exercise quick-step preset buttons x1, x5, x10
            controller.findById("btn-quick-step-5").performClick()
            expectNode(controller.findById("badge-step-multiplier")).toHaveText("Step: +/-5")
            controller.findById("btn-increment").performClick()
            expectNode(controller.findById("counter-value-badge")).toHaveText("-5")

            controller.findById("btn-quick-step-10").performClick()
            controller.findById("btn-increment").performClick()
            expectNode(controller.findById("counter-value-badge")).toHaveText("5")

            controller.findById("btn-quick-step-1").performClick()
            controller.findById("btn-increment").performClick()
            expectNode(controller.findById("counter-value-badge")).toHaveText("6")
            expect(controller.app.counterFragment.shortcutsTable.rows.size).toBe(8)
        }

        it("dispatches MenuBar actions for Counter and Theme commands") {
            val store = PreferenceStore("CounterTestStore_MenuBar").apply { clear() }
            val controller = launchApp(visualOnWindows = false) { CounterApp(store) }

            controller.clickMenu("Counter", "Increment")
            controller.clickMenu("Counter", "Increment")
            expectNode(controller.findById("counter-value-badge")).toHaveText("2")

            controller.clickMenu("Counter", "Decrement")
            expectNode(controller.findById("counter-value-badge")).toHaveText("1")

            controller.clickMenu("Counter", "Reset to 0")
            expectNode(controller.findById("counter-value-badge")).toHaveText("0")

            controller.clickMenu("Theme", "Light Mode")
            expect(controller.app.getThemeMode()).toBe(ThemeMode.LIGHT)
            controller.clickMenu("Theme", "Dark Mode")
            expect(controller.app.getThemeMode()).toBe(ThemeMode.DARK)
            controller.clickMenu("Theme", "Auto (System) Mode")
            expect(controller.app.getThemeMode()).toBe(ThemeMode.AUTO)

            controller.clickMenu("Theme", "Accent Emerald (#10B981)")
            expect(controller.app.getThemeColor()).toBe("#10B981")
            controller.clickMenu("Theme", "Accent Purple (#8B5CF6)")
            expect(controller.app.getThemeColor()).toBe("#8B5CF6")
            controller.clickMenu("Theme", "Accent Blue (#2563EB)")
            expect(controller.app.getThemeColor()).toBe("#2563EB")

            controller.clickMenu("Counter", "Increment")
            controller.clickMenu("Counter", "Save Settings")
            expect(CounterSettings.loadFrom(store).count).toBe(1)
        }

        it("updates application theme mode (AUTO, LIGHT, DARK) and accent themeColor dynamically") {
            val store = PreferenceStore("CounterTestStore_3").apply { clear() }
            val controller = launchApp(visualOnWindows = false) { CounterApp(store) }

            expect(controller.app.getThemeMode()).toBe(ThemeMode.AUTO)
            expect(controller.app.getResolvedTheme().isAuto).toBe(false)
            expect(controller.app.getThemeColor()).toBe("#2563EB")

            controller.findById("select-theme-mode").performSelectValue("LIGHT")
            expect(controller.app.getThemeMode()).toBe(ThemeMode.LIGHT)
            expect(controller.app.getResolvedTheme()).toBe(ThemeMode.LIGHT)
            expectNode(controller.findById("badge-active-theme")).toContainText("LIGHT")

            controller.findById("btn-color-emerald").performClick()
            expect(controller.app.getThemeColor()).toBe("#10B981")
            expectNode(controller.findById("badge-active-theme")).toContainText("#10B981")
            expect(controller.app.counterFragment.incrementButton.style.accentColor)
                .toEqual(RgbaColor.fromHex("#10B981"))

            controller.findById("select-theme-mode").performSelectValue("DARK")
            controller.findById("btn-color-purple").performClick()
            expect(controller.app.getThemeMode()).toBe(ThemeMode.DARK)
            expect(controller.app.getResolvedTheme()).toBe(ThemeMode.DARK)
            expect(controller.app.getThemeColor()).toBe("#8B5CF6")

            controller.findById("btn-color-blue").performClick()
            expect(controller.app.getThemeColor()).toBe("#2563EB")

            controller.findById("select-theme-mode").performSelectValue("AUTO")
            expect(controller.app.getThemeMode()).toBe(ThemeMode.AUTO)
        }

        it("isolates ComponentBootstrap enum properties and ComponentStyle inline CSS from user-added custom classes") {
            val store = PreferenceStore("CounterTestStore_StyleIsolation").apply { clear() }
            val controller = launchApp(visualOnWindows = false) { CounterApp(store) }
            val fragment = controller.app.counterFragment

            expect(fragment.incrementButton.bootstrap.type).toBe(BootstrapType.PRIMARY)
            expect(fragment.incrementButton.bootstrap.size).toBe(BootstrapSize.MD)
            expect(fragment.incrementButton.hasClass("btn-primary")).toBe(false)
            expect(fragment.incrementButton.getClasses().isEmpty()).toBe(true)

            expect(fragment.hasClass("counter-root")).toBe(true)
            expect(fragment.counterValueBadge.hasClass("counter-badge")).toBe(true)
            expect(fragment.counterValueBadge.hasClass("badge")).toBe(false)
            expect(fragment.statusFooterBar.hasClass("status-footer")).toBe(true)
            expect(fragment.autoSaveSwitch.style.accentColor).toEqual(RgbaColor.fromHex("#2563EB"))

            // Verify FlexWrap.WRAP responsive posture reflow across narrow mobile & wide desktop
            configurePlatformDisplay(widthPx = 390, heightPx = 844, densityDpi = 320, darkMode = false)
            pumpMainLooper(16L)
            expectNode(controller.findById("btn-increment")).toBeVisible()
            expectNode(controller.findById("select-theme-mode")).toBeVisible()

            configurePlatformDisplay(widthPx = 1280, heightPx = 800, densityDpi = 160, darkMode = true)
            pumpMainLooper(16L)
            expectNode(controller.findById("table-store-inspector")).toBeVisible()
        }

        it("persists and restores CounterSettings across application restarts when auto-save is enabled") {
            val store = PreferenceStore("CounterTestStore_4").apply { clear() }

            val firstSession = launchApp(visualOnWindows = false) { CounterApp(store) }
            expectNode(firstSession.findById("switch-autosave")).toBeChecked()

            firstSession.findById("select-step").performSelectValue("5")
            firstSession.findById("btn-increment").performClick()
            firstSession.findById("btn-increment").performClick()
            firstSession.findById("btn-increment").performClick()
            firstSession.findById("select-theme-mode").performSelectValue("LIGHT")
            firstSession.findById("btn-color-purple").performClick()
            expectNode(firstSession.findById("counter-value-badge")).toHaveText("15")
            firstSession.destroy()

            val secondSession = launchApp(visualOnWindows = false) { CounterApp(store) }
            expectNode(secondSession.findById("counter-value-badge")).toHaveText("15")
            expect(secondSession.app.getThemeMode()).toBe(ThemeMode.LIGHT)
            expect(secondSession.app.getThemeColor()).toBe("#8B5CF6")
            expect(secondSession.app.counterFragment.stepSelect.selectedValue).toBe("5")

            // Disable auto-save, increment in memory, and verify store retains 15 until manually saved
            secondSession.findById("switch-autosave").performSetChecked(false)
            expectNode(secondSession.findById("badge-persistence-status")).toHaveText("Auto-Save: OFF")
            secondSession.findById("btn-increment").performClick()
            expectNode(secondSession.findById("counter-value-badge")).toHaveText("20")
            expect(CounterSettings.loadFrom(store).count).toBe(15)

            secondSession.findById("btn-save-settings").performClick()
            expect(CounterSettings.loadFrom(store).count).toBe(20)
            secondSession.destroy()

            // Corrupt payload recovery: non-object string and malformed field map must safely normalize
            val corruptStore = PreferenceStore("CounterTestStore_Corrupt").apply { clear() }
            corruptStore.putString(CounterSettings.SETTINGS_KEY, "{not-a-valid-binary-object")
            val defaultRecovered = CounterSettings.loadFrom(corruptStore)
            expect(defaultRecovered).toEqual(CounterSettings())

            corruptStore.putValue(
                CounterSettings.SETTINGS_KEY,
                BinaryValue.ofMap(
                    mapOf(
                        "count" to BinaryValue.ofString("invalid-int"),
                        "stepSize" to BinaryValue.ofInt(-25),
                        "themeModeName" to BinaryValue.ofString("BOGUS_MODE"),
                        "autoSave" to BinaryValue.ofBoolean(false)
                    )
                )
            )
            val normalizedRecovered = CounterSettings.loadFrom(corruptStore)
            expect(normalizedRecovered.count).toBe(0)
            expect(normalizedRecovered.stepSize).toBe(1)
            expect(normalizedRecovered.themeModeName).toBe("AUTO")
            expect(normalizedRecovered.autoSave).toBe(false)
        }

        it("renders non-blank frames with theme pixel deltas and verifies Android RoboElectric platform hooks") {
            val store = PreferenceStore("CounterTestStore_Visual").apply { clear() }
            val controller = launchApp(visualOnWindows = false) { CounterApp(store) }

            configurePlatformDisplay(widthPx = 160, heightPx = 120, densityDpi = 160, darkMode = false)
            controller.findById("select-theme-mode").performSelectValue("LIGHT")
            controller.findById("btn-color-blue").performClick()
            pumpMainLooper(32L)
            val lightShot = controller.captureScreenshot(width = 160, height = 120)
            expect(lightShot).toBeNotNull()
            assertNonBlankBuffer(lightShot!!, "Counter LIGHT screenshot")

            configurePlatformDisplay(widthPx = 160, heightPx = 120, densityDpi = 160, darkMode = true)
            controller.findById("select-theme-mode").performSelectValue("DARK")
            controller.findById("btn-color-emerald").performClick()
            pumpMainLooper(32L)
            val darkShot = controller.captureScreenshot(width = 160, height = 120)
            expect(darkShot).toBeNotNull()
            assertNonBlankBuffer(darkShot!!, "Counter DARK screenshot")

            val changedPixels = countChangedPixels(lightShot, darkShot)
            expect(changedPixels).toBeGreaterThan(0)

            if (isAndroidRoboElectric) {
                val bridge = roboElectricBridge
                expect(bridge).toBeNotNull()
                if (bridge != null) {
                    bridge.setQualifiers("+w390dp-h844dp-port")
                    bridge.setNightMode(true)
                    bridge.idleMainLooper(16L)
                    expect(bridge.dumpNativeViewTree().isNotBlank()).toBe(true)
                    bridge.setNightMode(false)
                }
            }
        }
    }
}

private fun assertNonBlankBuffer(buffer: ImageBuffer, label: String) {
    if (buffer.width <= 0 || buffer.height <= 0 || buffer.bytes.size < 4) {
        throw AssertionError("$label: empty screenshot buffer (${buffer.width}x${buffer.height}).")
    }
    val bytes = buffer.bytes
    val r0 = bytes[0]
    val g0 = bytes[1]
    val b0 = bytes[2]
    var variation = false
    var i = 4
    while (i + 2 < bytes.size) {
        if (bytes[i] != r0 || bytes[i + 1] != g0 || bytes[i + 2] != b0) {
            variation = true
            break
        }
        i += 4
    }
    if (!variation) {
        throw AssertionError("$label: expected non-uniform rendered pixels.")
    }
}

private fun countChangedPixels(first: ImageBuffer, second: ImageBuffer): Int {
    val w = minOf(first.width, second.width)
    val h = minOf(first.height, second.height)
    var changed = 0
    for (y in 0 until h) {
        for (x in 0 until w) {
            if (first.getPixel(x, y) != second.getPixel(x, y)) {
                changed++
            }
        }
    }
    return changed
}
