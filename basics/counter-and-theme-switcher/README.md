# Counter & Theme Switcher (`examples/basics/counter-and-theme-switcher`)

A beginner-friendly **GenericUI** multiplatform example demonstrating reactive UI controls, `ComponentBootstrap` (`bootstrap`) contextual styling, `ComponentStyle` (`style`) inline CSS properties, runtime theme mode (`AUTO`, `LIGHT`, `DARK`) and accent `themeColor` switching, and cross-platform object persistence via `PreferenceStore` across all **10 `GenericUI` backends** (desktop, terminal, mobile including iPadOS, and web).

---

## Key `GenericUI` APIs Demonstrated

- **Annotation-Driven Entry Point (`@MainAppFragment` & `@AppApplication`)**: `CounterFragment` (`@MainAppFragment`) and `CounterApp` (`@AppApplication` extending `FragmentApplication`) with `TitleBar`, `MenuBar`, and zero manual `main()` or per-backend bootstrap boilerplate.
- **Core Widgets & Layouts**: `ColumnContainer`, `Column`, `HStack` (with `FlexWrap.WRAP` multi-line wrapping), `Card`, `Button`, `Badge`, `ProgressBar`, `Table`, `Select`, `SelectOption`, `Switch`, `Alert`, `StatusBar`, `Heading`, and `Text`.
- **`ComponentBootstrap` (`bootstrap`) & `ComponentStyle` (`style`)**: Uses strongly-typed `bootstrap` (`BootstrapType`, `BootstrapSize`, `SpacingScale`, `BorderRadiusStyle`, `ShadowElevation`, `FontWeight`, `FlexWrap.WRAP`), W3C `style` (`fontSize`, `accentColor`, `borderRadius`, `width`, `height`), strict custom CSS class isolation (`addClass` / `hasClass` / `getClasses`), and build-time `styles.scss` precompilation (`Resource.style.styles` via `addStyleSheet(...)`).
- **Runtime Theme (`ThemeConfig`) & Accent Color Switching**: Updates `setThemeMode(...)` / `getThemeMode()` / `getResolvedTheme()` (`ThemeMode.AUTO`, `ThemeMode.LIGHT`, `ThemeMode.DARK`), `setThemeColor(...)` (`#2563EB`, `#10B981`, `#8B5CF6`), and `MenuBar` commands (`Counter > Increment/Decrement/Reset to 0/Save Settings`, `Theme > ...`).
- **`getPreferenceStore()` & `PreferenceStore` Object Persistence**: Automatically serializes and restores `CounterSettings` (`BinarySerializableObject` + `BinaryObjectCodec`) via `IFragment.getPreferenceStore()` / `IApplication.getPreferenceStore()` across all 10 backends (`backends { all() }` enables `windows`, `macos`, `gtk`, `kde`, `swing`, `curses`, `android`, `ios`, `ipados`, and `web`, with automatic Apple squircle/tile wrapping for `icon.svg`).
- **7-Pillar `JestElectricRunner` Suite**: Full BDD (`describe`, `it`, `expect`, `expectNode`) and Robolectric-style (`launchApp`, `launchFragment`, `findById`, `clickMenu`, `performClick`, `performSelectValue`, `performSetChecked`, `configurePlatformDisplay`, `captureScreenshot`, `roboElectricBridge`, and Android host verification via internal `RoboElectricBootstrapMain` / `AndroidJestTestScopeExtensions`) UI test coverage in [`CounterJestTest.kt`](src/commonTest/kotlin/com/nexustools/genericui/examples/counter/CounterJestTest.kt) and [`CounterAndroidRoboElectricJestTest.kt`](src/androidHostTest/kotlin/com/nexustools/genericui/examples/counter/CounterAndroidRoboElectricJestTest.kt) (bridged via `allowLegacyTestSourceSets = true`; canonical suites use `src/commonJestElectricRunner/kotlin` & `src/androidJestElectricRunner/kotlin`).

---

## Project Layout (`1 Class Per .kt File`)

```text
examples/basics/counter-and-theme-switcher/
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
├── README.md
└── src/
    ├── commonMain/
    │   ├── kotlin/com/nexustools/genericui/examples/counter/
    │   │   ├── CounterApp.kt          # @AppApplication FragmentApplication (TitleBar, MenuBar, Styles)
    │   │   ├── CounterFragment.kt     # @MainAppFragment primary counter & theme switcher UI
    │   │   └── CounterSettings.kt     # PreferenceStore-serializable settings model
    │   └── resources/
    │       ├── icon.svg
    │       └── styles.scss
    ├── commonTest/
    │   └── kotlin/com/nexustools/genericui/examples/counter/
    │       └── CounterJestTest.kt     # Cross-platform 7-pillar JestElectricRunner test suite
    └── androidHostTest/
        └── kotlin/com/nexustools/genericui/examples/counter/
            └── CounterAndroidRoboElectricJestTest.kt  # Android SharedPreferences & View Bitmap suite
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
        id = "com.nexustools.genericui.examples.counter"
        name = "Counter & Theme Switcher"
        version = "1.0.0"
        vendor = "NexusTools"
        description = "Hello GenericUI: Reactive counter, step selector, runtime theme switcher, and PreferenceStore persistence."
    }
    window {
        title = "Counter & Theme Switcher"
        icon = "src/commonMain/resources/icon.svg"
    }
    theme {
        mode = "auto"
        color = "#2563EB"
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

### `@MainAppFragment` (`CounterFragment.kt`)

```kotlin
@MainAppFragment
class CounterFragment(
    private val customPreferenceStore: PreferenceStore? = null,
    var onThemeUpdated: ((ThemeMode, String) -> Unit)? = null
) : Fragment() {
    override fun getPreferenceStore(): PreferenceStore =
        customPreferenceStore ?: super.getPreferenceStore()

    override fun onCreate(savedState: FragmentBundle?) {
        super.onCreate(savedState)
        // Builds reactive counter, step selector, theme mode/color controls, and PreferenceStore sync
    }
}
```

---

## Building & Running Across All 10 Backends

From `examples/basics/counter-and-theme-switcher`, invoke the root Gradle wrapper (`../../../gradlew`):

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
