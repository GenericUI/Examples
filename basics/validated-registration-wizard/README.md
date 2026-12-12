# Validated Registration Wizard (`examples/basics/validated-registration-wizard`)

A multi-step developer onboarding wizard built with **GenericUI** demonstrating form controls, live per-step validation, progress tracking, and structured `RegistrationProfile` persistence via `PreferenceStore` across all **10 `GenericUI` backends** (desktop, terminal, Android/iOS/iPadOS mobile, and web).

---

## Key `GenericUI` APIs Demonstrated

- **Annotation-Driven Entry Point (`@MainAppFragment` & `@AppApplication`)**: `RegistrationWizardFragment` (`@MainAppFragment`) and `RegistrationWizardApp` (`@AppApplication` extending `FragmentApplication`) with `TitleBar`, `MenuBar` (`Wizard > Next Step`, `Previous Step`, `Reset Wizard`), `ThemeMode.AUTO` (`setThemeMode(ThemeMode.AUTO)`), `getPreferenceStore()`, and `Resource.style.styles` (`addStyleSheet(...)`).
- **`ComponentBootstrap` (`bootstrap`) & `ComponentStyle` (`style`)**: Uses strongly-typed `bootstrap` (`BootstrapType`, `BootstrapSize`, `SpacingScale`, `BorderRadiusStyle`, `ShadowElevation`, `FontWeight`) and W3C `style` (`accentColor` on `RangeSlider` and `CheckBox`) with strict user-added CSS class isolation.
- **3-Step Validated Wizard Flow**:
  - **Step 1 (Account Credentials)**: `TextField` (`input-username`, `input-email`) and `PasswordField` (`input-password`) with live validation rules.
  - **Step 2 (Developer Profile)**: `Select` (`select-role`) and `RangeSlider` (`slider-experience`) with live experience badge updates (`badge-experience-years`).
  - **Step 3 (Review & Terms)**: Summary overview (`summary-username`, `summary-email`, `summary-role`, `summary-experience`), `CheckBox` (`check-terms`), and `Button` (`btn-submit`).
- **Feedback & Navigation Controls**: `ProgressBar` (`wizard-progress`), contextual `Alert` (`validation-alert`), status `Badge` (`validation-message`, `badge-current-step`), `CollapsiblePanel` live draft/persistence panels, and `Back` / `Next` navigation buttons (`btn-back`, `btn-next`).
- **`PreferenceStore` Object Persistence**: Persists the completed `RegistrationProfile` across all 10 GenericUI target backends (including macOS/iOS/iPadOS with automatic Chrome-style squircle app-icon wrapping).
- **7-Pillar `JestElectricRunner` Suite**: Tests `TitleBar`/`MenuBar` shell lifecycle, blocked navigation on invalid inputs, `PasswordField` masking, step progression (`33% -> 66% -> 100%`), `Select`/`RangeSlider`/`CheckBox`, `PreferenceStore` relaunch restore & corrupt-payload recovery, responsive postures, step/theme pixel deltas, and Android host orientation/activity checks (via internal `RoboElectricBootstrapMain` / `AndroidJestTestScopeExtensions` / `roboElectricBridge`) in [`RegistrationWizardJestTest.kt`](src/commonTest/kotlin/com/nexustools/genericui/examples/wizard/RegistrationWizardJestTest.kt) and [`RegistrationWizardAndroidRoboElectricJestTest.kt`](src/androidHostTest/kotlin/com/nexustools/genericui/examples/wizard/RegistrationWizardAndroidRoboElectricJestTest.kt) (bridged via `allowLegacyTestSourceSets = true`; canonical suites use `src/commonJestElectricRunner/kotlin` & `src/androidJestElectricRunner/kotlin`).

---

## Project Layout (`1 Class Per .kt File`)

```text
examples/basics/validated-registration-wizard/
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
├── README.md
└── src/
    ├── commonMain/
    │   ├── kotlin/com/nexustools/genericui/examples/wizard/
    │   │   ├── RegistrationProfile.kt          # PreferenceStore-serializable onboarding profile model
    │   │   ├── RegistrationWizardApp.kt        # @AppApplication FragmentApplication (TitleBar & MenuBar)
    │   │   └── RegistrationWizardFragment.kt   # @MainAppFragment 3-step validated wizard UI
    │   └── resources/
    │       ├── icon.svg
    │       └── styles.scss
    ├── commonTest/
    │   └── kotlin/com/nexustools/genericui/examples/wizard/
    │       └── RegistrationWizardJestTest.kt   # Cross-platform 7-pillar JestElectricRunner test suite
    └── androidHostTest/
        └── kotlin/com/nexustools/genericui/examples/wizard/
            └── RegistrationWizardAndroidRoboElectricJestTest.kt  # Android orientation & SharedPreferences suite
```

---

## Single-`commonMain` Configuration & Code

### `build.gradle.kts`

```kotlin
plugins {
    id("com.android.kotlin.multiplatform.library") version "9.5.3"
    id("com.nexustools.genericui")
    id("com.nexustools.knode.jest")
}

genericui {
    app {
        id = "com.nexustools.genericui.examples.wizard"
        name = "Validated Registration Wizard"
        version = "1.0.0"
        vendor = "NexusTools"
        description = "Multi-step developer onboarding wizard with live field validation and PreferenceStore profile persistence."
    }
    window {
        title = "Validated Registration Wizard"
        icon = "src/commonMain/resources/icon.svg"
    }
    theme {
        mode = "auto"
        color = "#10B981"
    }
    backends {
        all()
    }
    testing {
        enabled = true
        visualOnWindows = true
    }
}
```

### `@MainAppFragment` (`RegistrationWizardFragment.kt`)

```kotlin
@MainAppFragment
class RegistrationWizardFragment(
    private val customPreferenceStore: PreferenceStore? = null
) : Fragment() {
    override fun getPreferenceStore(): PreferenceStore =
        customPreferenceStore ?: super.getPreferenceStore()

    override fun onCreate(savedState: FragmentBundle?) {
        super.onCreate(savedState)
        // Builds 3-step onboarding panels, live validation alert/badges, and PreferenceStore submission
    }
}
```

---

## Building & Running Across All 10 Backends

From `examples/basics/validated-registration-wizard`, invoke the root Gradle wrapper (`../../../gradlew`):

```bash
# Inspect resolved GenericUI backends, extensions, and SASS configuration
../../../gradlew printGenericUiConfig

# Build / Run Desktop, Terminal & Web targets
../../../gradlew developmentSwing
../../../gradlew developmentWindows
../../../gradlew developmentMac
../../../gradlew developmentLinuxGtk
../../../gradlew developmentLinuxKde
../../../gradlew developmentCurses
../../../gradlew developmentWeb

# Build Mobile targets
../../../gradlew developmentAndroid
../../../gradlew developmentIos
../../../gradlew developmentIpados
```

---

## Running `JestElectricRunner` Tests

```bash
# Run all host-runnable JestElectricRunner targets
../../../gradlew jestElectricRunner

# Run individual backend suites (emitting JUnit XML under build/test-results/jestElectricRunner*/)
../../../gradlew jestElectricRunnerSwing
../../../gradlew jestElectricRunnerAndroid
../../../gradlew jestElectricRunnerWindowsX64
../../../gradlew jestElectricRunnerWebJs
../../../gradlew jestElectricRunnerWebWasmJs

# Toggle live onscreen Win32 visual test window on Windows
../../../gradlew jestElectricRunnerWindowsX64 -PvisualOnWindows=true
../../../gradlew jestElectricRunnerWindowsX64 -PvisualOnWindows=false
```
