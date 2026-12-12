package com.nexustools.genericui.examples.counter

import android.content.Context
import com.nexustools.genericui.component.system.PreferenceStore
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.tests.JestElectricRunner
import com.nexustools.genericui.tests.android.withRoboElectric
import com.nexustools.knode.codecs.BinaryObjectCodec
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode

/**
 * Android Robolectric host suite verifying real `SharedPreferences` persistence,
 * `UiModeManager` night-mode switching, Android `View` hierarchy materialization,
 * and `Bitmap` rendering via `withRoboElectric`.
 */
@JestSuite
val counterAndroidRoboElectricSuite: JestSuiteNode = JestElectricRunner.suite(
    suiteName = "Counter Android RoboElectric Suite",
    visualOnWindows = false
) {
    it("verifies SharedPreferences backing, night-mode qualifier sync, and Android Bitmap rendering") {
        val storeName = "CounterAndroidRoboPrefs"
        val store = PreferenceStore(storeName).apply { clear() }
        val controller = launchApp(visualOnWindows = false) { CounterApp(store) }

        controller.findById("select-step").performSelectValue("5")
        controller.findById("btn-increment").performClick()
        controller.findById("btn-color-emerald").performClick()
        expectNode(controller.findById("counter-value-badge")).toHaveText("5")

        withRoboElectric {
            setNightMode(true)
            expect(controller.app.getResolvedTheme()).toBe(ThemeMode.DARK)

            setNightMode(false)
            expect(controller.app.getResolvedTheme()).toBe(ThemeMode.LIGHT)

            val tree = dumpViewHierarchy()
            expect(tree.isNotBlank()).toBe(true)

            val bitmap = renderActivityBitmap(160, 120)
            expect(bitmap).toBeNotNull()
            expect(bitmap!!.width).toBe(160)
            expect(bitmap.height).toBe(120)

            val prefs = application.getSharedPreferences(storeName, Context.MODE_PRIVATE)
            val rawSaved = prefs.getString(CounterSettings.SETTINGS_KEY, null)
            expect(rawSaved).toBeNotNull()
            val decoded = BinaryObjectCodec.jsonToValue(rawSaved!!)
            val parsed = CounterSettings.fromElementMap(decoded.mapEntries)
            expect(parsed.count).toBe(5)
            expect(parsed.stepSize).toBe(5)
            expect(parsed.themeColorHex).toBe("#10B981")
        }
    }
}
