package com.nexustools.genericui.examples.wizard

import android.content.Context
import com.nexustools.genericui.component.system.PreferenceStore
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.tests.JestElectricRunner
import com.nexustools.genericui.tests.android.withRoboElectric
import com.nexustools.knode.codecs.BinaryObjectCodec
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode

/**
 * Android Robolectric host suite verifying `recreateActivity()`, qualifier orientation changes,
 * Android `View` hierarchy rendering, and `SharedPreferences` persistence for the
 * Validated Registration Wizard.
 */
@JestSuite
val registrationWizardAndroidRoboElectricSuite: JestSuiteNode = JestElectricRunner.suite(
    suiteName = "Registration Wizard Android RoboElectric Suite",
    visualOnWindows = false
) {
    it("preserves wizard form state across Android orientation/activity recreation and persists to SharedPreferences") {
        val storeName = "WizardAndroidRoboPrefs"
        val store = PreferenceStore(storeName).apply { clear() }
        val controller = launchApp(visualOnWindows = false) { RegistrationWizardApp(store) }
        val fragment = controller.app.wizardFragment

        controller.findById("input-username").performTypeText("robo_user")
        controller.findById("input-email").performTypeText("robo@nexustools.io")
        controller.findById("input-password").performTypeText("RoboSecret#1")
        controller.findById("btn-next").performClick()
        controller.findById("select-role").performSelectValue("DevOps Architect")
        controller.findById("slider-experience").performSetSliderValue(11.0)
        controller.findById("btn-next").performClick()
        expect(fragment.currentStep).toBe(3)

        withRoboElectric {
            setQualifiers("+w390dp-h844dp-port")
            setNightMode(true)
            expect(controller.app.getResolvedTheme()).toBe(ThemeMode.DARK)

            recreateActivity()
            setQualifiers("+w844dp-h390dp-land")
            setNightMode(false)
            expect(controller.app.getResolvedTheme()).toBe(ThemeMode.LIGHT)

            expect(fragment.currentStep).toBe(3)
            expect(fragment.profile.username).toBe("robo_user")
            expect(fragment.profile.role).toBe("DevOps Architect")

            val tree = dumpViewHierarchy()
            expect(tree.isNotBlank()).toBe(true)

            val bitmap = renderActivityBitmap(160, 120)
            expect(bitmap).toBeNotNull()
            expect(bitmap!!.width).toBe(160)
            expect(bitmap.height).toBe(120)
        }

        controller.findById("check-terms").performSetChecked(true)
        controller.findById("btn-submit").performClick()
        expect(fragment.isSubmitted).toBe(true)

        withRoboElectric {
            val prefs = application.getSharedPreferences(storeName, Context.MODE_PRIVATE)
            val rawSaved = prefs.getString(RegistrationProfile.PROFILE_KEY, null)
            expect(rawSaved).toBeNotNull()
            val parsed = RegistrationProfile.fromElementMap(BinaryObjectCodec.jsonToValue(rawSaved!!).mapEntries)
            expect(parsed.username).toBe("robo_user")
            expect(parsed.role).toBe("DevOps Architect")
            expect(parsed.experienceYears).toBe(11)
            expect(parsed.acceptedTerms).toBe(true)
        }
    }
}
