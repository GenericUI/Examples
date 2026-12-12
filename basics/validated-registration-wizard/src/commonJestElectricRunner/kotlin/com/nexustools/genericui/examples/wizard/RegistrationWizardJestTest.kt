package com.nexustools.genericui.examples.wizard

import com.nexustools.genericui.component.form.PasswordField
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
 * the Validated Registration Wizard example.
 */
@JestSuite
val registrationWizardSuite: JestSuiteNode = JestElectricRunner.suite(
    suiteName = "Validated Registration Wizard JestElectric Suite",
    visualOnWindows = false
) {
    describe("Shell, Validation, Wizard Navigation, Persistence, Themes & Visual Checks") {
        it("mounts RegistrationWizardApp shell with TitleBar, MenuBar, and clean fragment lifecycle") {
            val store = PreferenceStore("WizardTestStore_Shell").apply { clear() }
            val controller = launchApp(visualOnWindows = false) { RegistrationWizardApp(store) }

            expect(controller.app.mainWindow.getTitleBar()).toBeNotNull()
            expect(controller.app.mainWindow.getMenuBar()).toBeNotNull()
            expect(controller.app.wizardFragment.currentStep).toBe(1)
            expectNode(controller.findById("wizard-progress")).toBeVisible()
            expectNode(controller.findById("validation-alert")).toBeVisible()
            expectNode(controller.findById("badge-current-step")).toContainText("Step 1 of 3")

            // MenuBar Wizard -> Next Step blocked when Step 1 is invalid
            controller.clickMenu("Wizard", "Next Step")
            expect(controller.app.wizardFragment.currentStep).toBe(1)
            expectNode(controller.findById("validation-message")).toContainText("Invalid username")
            controller.destroy()

            // Verify standalone Fragment lifecycle pause/resume/re-mount idempotency
            val fragController = launchFragment { RegistrationWizardFragment(store) }.setup()
            fragController.pause().resume()
            expect(fragController.fragment.currentStep).toBe(1)
            fragController.destroy()
        }

        it("blocks navigation when Step 1 credentials are empty or invalid and verifies PasswordField") {
            val store = PreferenceStore("WizardTestStore_1").apply { clear() }
            val controller = launchApp(visualOnWindows = false) { RegistrationWizardApp(store) }
            val fragment = controller.app.wizardFragment

            expect(fragment.passwordInput is PasswordField).toBe(true)
            expect(fragment.currentStep).toBe(1)
            expectNode(controller.findById("wizard-progress")).toBeVisible()

            controller.findById("btn-next").performClick()
            expect(fragment.currentStep).toBe(1)
            expectNode(controller.findById("validation-message")).toContainText("Invalid username")
            expect(fragment.validationAlert.bootstrap.type).toBe(BootstrapType.DANGER)

            controller.findById("input-username").performTypeText("kaelen")
            controller.findById("input-email").performTypeText("not-an-email")
            controller.findById("input-password").performTypeText("123456")
            controller.findById("btn-next").performClick()
            expect(fragment.currentStep).toBe(1)
            expectNode(controller.findById("validation-message")).toContainText("Invalid email")

            controller.findById("input-email").performTypeText("kaelen@nexustools.io")
            controller.findById("input-password").performTypeText("123")
            controller.findById("btn-next").performClick()
            expect(fragment.currentStep).toBe(1)
            expectNode(controller.findById("validation-message")).toContainText("Invalid password")

            controller.findById("input-password").performTypeText("SecurePass#99")
            expectNode(controller.findById("validation-message")).toContainText("Step 1 valid")
            expect(fragment.validationMessageBadge.bootstrap.type).toBe(BootstrapType.SUCCESS)
        }

        it("advances through Steps 1 -> 2 -> 3 with ProgressBar progression (33% -> 66% -> 100%) and Back navigation") {
            val store = PreferenceStore("WizardTestStore_2").apply { clear() }
            val controller = launchApp(visualOnWindows = false) { RegistrationWizardApp(store) }
            val fragment = controller.app.wizardFragment

            expect(fragment.wizardProgress.label).toBe("Step 1 of 3 (33%)")
            expect(fragment.wizardProgress.progress.toDouble()).toBeCloseTo(1.0 / 3.0, 2)

            controller.findById("input-username").performTypeText("elena_vance")
            controller.findById("input-email").performTypeText("elena@nexustools.io")
            controller.findById("input-password").performTypeText("StrongPass#2026")
            expectNode(controller.findById("validation-message")).toContainText("Step 1 valid")

            controller.findById("btn-next").performClick()
            expect(fragment.currentStep).toBe(2)
            expect(fragment.wizardProgress.label).toBe("Step 2 of 3 (66%)")
            expect(fragment.wizardProgress.progress.toDouble()).toBeCloseTo(2.0 / 3.0, 2)
            expectNode(controller.findById("badge-current-step")).toContainText("Step 2 of 3")

            // Back via button and forward via MenuBar
            controller.findById("btn-back").performClick()
            expect(fragment.currentStep).toBe(1)
            controller.clickMenu("Wizard", "Next Step")
            expect(fragment.currentStep).toBe(2)

            // Exercise Step 2 Select roles and RangeSlider
            for (roleName in RegistrationProfile.AVAILABLE_ROLES) {
                controller.findById("select-role").performSelectValue(roleName)
                expect(fragment.roleSelect.selectedValue).toBe(roleName)
            }
            controller.findById("select-role").performSelectValue("QA Engineer")
            controller.findById("slider-experience").performSetSliderValue(9.0)
            expectNode(controller.findById("badge-experience-years")).toHaveText("9 years")

            controller.findById("btn-next").performClick()
            expect(fragment.currentStep).toBe(3)
            expect(fragment.wizardProgress.label).toBe("Step 3 of 3 (100%)")
            expect(fragment.wizardProgress.progress.toDouble()).toBeCloseTo(1.0, 2)
            expectNode(controller.findById("summary-username")).toContainText("elena_vance")
            expectNode(controller.findById("summary-email")).toContainText("elena@nexustools.io")
            expectNode(controller.findById("summary-role")).toContainText("QA Engineer")
            expectNode(controller.findById("summary-experience")).toContainText("9 years")

            // Attempt submit before accepting terms -> blocked
            controller.findById("btn-submit").performClick()
            expect(fragment.isSubmitted).toBe(false)
            expect(RegistrationProfile.loadFrom(store)).toBeNull()

            // Accept terms and submit
            controller.findById("check-terms").performSetChecked(true)
            expectNode(controller.findById("check-terms")).toBeChecked()
            controller.findById("btn-submit").performClick()

            expect(fragment.isSubmitted).toBe(true)
            expectNode(controller.findById("validation-message")).toContainText("Registration complete")

            val savedProfile = RegistrationProfile.loadFrom(store)
            expect(savedProfile).toBeNotNull()
            expect(savedProfile!!.username).toBe("elena_vance")
            expect(savedProfile.email).toBe("elena@nexustools.io")
            expect(savedProfile.role).toBe("QA Engineer")
            expect(savedProfile.experienceYears).toBe(9)
            expect(savedProfile.acceptedTerms).toBe(true)
        }

        it("persists RegistrationProfile across relaunches, resets via MenuBar, and recovers from corrupt payloads") {
            val store = PreferenceStore("WizardTestStore_Persist").apply { clear() }
            val profile = RegistrationProfile(
                username = "mira_chen",
                email = "mira@nexustools.io",
                role = "DevOps Architect",
                experienceYears = 12,
                acceptedTerms = true
            )
            RegistrationProfile.saveTo(store, profile)

            val restoredController = launchApp(visualOnWindows = false) { RegistrationWizardApp(store) }
            val restoredFrag = restoredController.app.wizardFragment
            expect(restoredFrag.profile.username).toBe("mira_chen")
            expect(restoredFrag.usernameInput.value).toBe("mira_chen")
            expect(restoredFrag.emailInput.value).toBe("mira@nexustools.io")
            expect(restoredFrag.roleSelect.selectedValue).toBe("DevOps Architect")
            expectNode(restoredController.findById("badge-experience-years")).toHaveText("12 years")
            expectNode(restoredController.findById("check-terms")).toBeChecked()

            // MenuBar Reset Wizard clears inputs back to default Step 1 state
            restoredController.clickMenu("Wizard", "Reset Wizard")
            expect(restoredFrag.currentStep).toBe(1)
            expect(restoredFrag.isSubmitted).toBe(false)
            expect(restoredFrag.usernameInput.value).toBe("")
            expect(restoredFrag.emailInput.value).toBe("")
            expect(restoredFrag.roleSelect.selectedValue).toBe("Developer")
            expectNode(restoredController.findById("badge-experience-years")).toHaveText("3 years")
            restoredController.destroy()

            // Corrupt payload recovery: non-object string returns null and out-of-range years clamp safely
            val corruptStore = PreferenceStore("WizardTestStore_Corrupt").apply { clear() }
            corruptStore.putString(RegistrationProfile.PROFILE_KEY, "corrupt-profile-string")
            expect(RegistrationProfile.loadFrom(corruptStore)).toBeNull()

            corruptStore.putValue(
                RegistrationProfile.PROFILE_KEY,
                BinaryValue.ofMap(
                    mapOf(
                        "username" to BinaryValue.ofString("alex"),
                        "email" to BinaryValue.ofString("alex@nexustools.io"),
                        "experienceYears" to BinaryValue.ofInt(999),
                        "acceptedTerms" to BinaryValue.ofBoolean(true)
                    )
                )
            )
            val clamped = RegistrationProfile.loadFrom(corruptStore)
            expect(clamped).toBeNotNull()
            expect(clamped!!.experienceYears).toBe(50)
            expect(clamped.role).toBe("Developer")
        }

        it("isolates ComponentBootstrap, ComponentStyle, SCSS classes, and responsive postures") {
            val store = PreferenceStore("WizardTestStore_Style").apply { clear() }
            val controller = launchApp(visualOnWindows = false) { RegistrationWizardApp(store) }
            val fragment = controller.app.wizardFragment

            expect(controller.app.getThemeMode()).toBe(ThemeMode.AUTO)
            expect(fragment.nextButton.bootstrap.type).toBe(BootstrapType.PRIMARY)
            expect(fragment.nextButton.bootstrap.size).toBe(BootstrapSize.MD)
            expect(fragment.nextButton.hasClass("btn-primary")).toBe(false)
            expect(fragment.submitButton.bootstrap.type).toBe(BootstrapType.SUCCESS)
            expect(fragment.hasClass("wizard-root")).toBe(true)
            expect(fragment.step1Panel.hasClass("wizard-step-panel")).toBe(true)
            expect(fragment.experienceSlider.style.accentColor).toEqual(RgbaColor.fromHex("#10B981"))
            expect(fragment.termsCheckBox.style.accentColor).toEqual(RgbaColor.fromHex("#10B981"))

            configurePlatformDisplay(widthPx = 390, heightPx = 844, densityDpi = 320, darkMode = false)
            pumpMainLooper(16L)
            expect(controller.app.getThemeMode()).toBe(ThemeMode.LIGHT)
            expectNode(controller.findById("input-username")).toBeVisible()

            configurePlatformDisplay(widthPx = 800, heightPx = 390, densityDpi = 240, darkMode = true)
            pumpMainLooper(16L)
            expect(controller.app.getThemeMode()).toBe(ThemeMode.DARK)
            expectNode(controller.findById("btn-next")).toBeVisible()

            configurePlatformDisplay(widthPx = 1280, heightPx = 800, densityDpi = 160, darkMode = false)
            pumpMainLooper(16L)
            expectNode(controller.findById("wizard-progress")).toBeVisible()
        }

        it("captures non-blank screenshots with step-transition and light-vs-dark pixel deltas") {
            val store = PreferenceStore("WizardTestStore_Visual").apply { clear() }
            val controller = launchApp(visualOnWindows = false) { RegistrationWizardApp(store) }

            configurePlatformDisplay(widthPx = 320, heightPx = 240, densityDpi = 160, darkMode = false)
            pumpMainLooper(32L)
            val step1LightShot = controller.captureScreenshot(width = 320, height = 240)
            expect(step1LightShot).toBeNotNull()
            assertNonBlankBuffer(step1LightShot!!, "Wizard Step 1 LIGHT screenshot")

            controller.findById("input-username").performTypeText("visual_user")
            controller.findById("input-email").performTypeText("visual@nexustools.io")
            controller.findById("input-password").performTypeText("VisualPass#1")
            controller.findById("btn-next").performClick()
            pumpMainLooper(32L)

            val step2LightShot = controller.captureScreenshot(width = 320, height = 240)
            expect(step2LightShot).toBeNotNull()
            assertNonBlankBuffer(step2LightShot!!, "Wizard Step 2 LIGHT screenshot")
            expect(countChangedPixels(step1LightShot, step2LightShot)).toBeGreaterThan(0)

            configurePlatformDisplay(widthPx = 320, heightPx = 240, densityDpi = 160, darkMode = true)
            pumpMainLooper(32L)
            val step2DarkShot = controller.captureScreenshot(width = 320, height = 240)
            expect(step2DarkShot).toBeNotNull()
            assertNonBlankBuffer(step2DarkShot!!, "Wizard Step 2 DARK screenshot")
            expect(countChangedPixels(step2LightShot, step2DarkShot)).toBeGreaterThan(0)
        }

        it("verifies Android RoboElectric orientation and qualifier preservation without losing form state") {
            val store = PreferenceStore("WizardTestStore_AndroidBridge").apply { clear() }
            val controller = launchApp(visualOnWindows = false) { RegistrationWizardApp(store) }
            val fragment = controller.app.wizardFragment

            controller.findById("input-username").performTypeText("android_dev")
            controller.findById("input-email").performTypeText("android@nexustools.io")
            controller.findById("input-password").performTypeText("RoboPass#2026")
            controller.findById("btn-next").performClick()
            controller.findById("select-role").performSelectValue("Designer")
            controller.findById("slider-experience").performSetSliderValue(6.0)
            expect(fragment.currentStep).toBe(2)

            if (isAndroidRoboElectric) {
                val bridge = roboElectricBridge
                expect(bridge).toBeNotNull()
                if (bridge != null) {
                    bridge.setQualifiers("+w390dp-h844dp-port")
                    bridge.setNightMode(true)
                    bridge.idleMainLooper(16L)
                    expect(fragment.currentStep).toBe(2)
                    expect(fragment.usernameInput.value).toBe("android_dev")
                    expect(fragment.roleSelect.selectedValue).toBe("Designer")

                    bridge.setQualifiers("+w844dp-h390dp-land")
                    bridge.setNightMode(false)
                    bridge.idleMainLooper(16L)
                    expect(fragment.currentStep).toBe(2)
                    expect(fragment.usernameInput.value).toBe("android_dev")
                    expect(bridge.dumpNativeViewTree().isNotBlank()).toBe(true)
                }
            } else {
                configurePlatformDisplay(widthPx = 844, heightPx = 390, densityDpi = 240, darkMode = true)
                pumpMainLooper(16L)
                expect(fragment.currentStep).toBe(2)
                expect(fragment.usernameInput.value).toBe("android_dev")
                expect(fragment.roleSelect.selectedValue).toBe("Designer")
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
