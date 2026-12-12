# Markdown Notes & Preferences (`examples/basics/markdown-notes-and-preferences`)

A two-pane Markdown note manager demonstrating structured object persistence in `PreferenceStore`, live `PreferenceChangeListener` notifications, live search filtering, `MarkdownView` rendering, and `.md` file import/export across all **10 `GenericUI` backends** (desktop, terminal, Android/iOS/iPadOS mobile, and web).

---

## Key `GenericUI` APIs Demonstrated

- **Annotation-Driven Entry Point (`@MainAppFragment` & `@AppApplication`)**: `NotesFragment` (`@MainAppFragment`) and `NotesApp` (`@AppApplication` extending `FragmentApplication`) with `ThemeMode.AUTO` (`setThemeMode(ThemeMode.AUTO)`), `getPreferenceStore()`, and `Resource.style.styles` (`addStyleSheet(...)`).
- **`ComponentBootstrap` (`bootstrap`) & `ComponentStyle` (`style`)**: Uses strongly-typed `bootstrap` (`BootstrapType`, `BootstrapSize`, `BorderRadiusStyle`, `ShadowElevation`, `SpacingScale`, `FontWeight`) and W3C `style` (`accentColor` on `CheckBox`) with strict user-added CSS class isolation.
- **Two-Pane Shell & Surface Components**: `SplitPane` (`Orientation.HORIZONTAL`, live `dividerPosition`), `Card`, `ScrollView`, `ListGroup`, and `ListGroupItem`.
- **Form & Typography Controls**: `SearchField`, `TextField`, `TextArea`, `CheckBox`, `Badge`, `Heading`, `Label`, `Text`, and `MarkdownView`.
- **Native File Browser Dialogs**: `Dialogs.openFile` and `Dialogs.saveFile` with `FileTypeFilter`.
- **Reactive Structured Persistence**: `IFragment.getPreferenceStore()` / `PreferenceStore` (`put`, `get`, `putStringList`, `getStringList`), `BinarySerializableObject`, `BinaryObjectCodec`, and live `PreferenceChangeListener` telemetry (`badge-last-change`).
- **7-Pillar `JestElectricRunner` Suite**: Full UI, Markdown, `SearchField`, `SplitPane`, `PreferenceStore` corrupt-payload recovery, responsive posture, pixel-delta screenshot, and Android host verification (via internal `RoboElectricBootstrapMain` / `AndroidJestTestScopeExtensions` / `roboElectricBridge`) in [`NotesJestTest.kt`](src/commonTest/kotlin/com/nexustools/genericui/examples/notes/NotesJestTest.kt) and [`NotesAndroidRoboElectricJestTest.kt`](src/androidHostTest/kotlin/com/nexustools/genericui/examples/notes/NotesAndroidRoboElectricJestTest.kt) (bridged via `allowLegacyTestSourceSets = true`; canonical suites use `src/commonJestElectricRunner/kotlin` & `src/androidJestElectricRunner/kotlin`).

---

## Project Layout (`1 Class Per .kt File`)

```text
examples/basics/markdown-notes-and-preferences/
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
├── README.md
└── src/
    ├── commonMain/
    │   ├── kotlin/com/nexustools/genericui/examples/notes/
    │   │   ├── NoteItem.kt        # Structured note model stored in PreferenceStore
    │   │   ├── NotesApp.kt        # @AppApplication FragmentApplication (TitleBar & Styles)
    │   │   └── NotesFragment.kt   # @MainAppFragment two-pane SplitPane notes editor & Markdown preview
    │   └── resources/
    │       ├── icon.svg
    │       └── styles.scss
    ├── commonTest/
    │   └── kotlin/com/nexustools/genericui/examples/notes/
    │       └── NotesJestTest.kt   # Cross-platform 7-pillar JestElectricRunner test suite
    └── androidHostTest/
        └── kotlin/com/nexustools/genericui/examples/notes/
            └── NotesAndroidRoboElectricJestTest.kt  # Android SharedPreferences & View Bitmap suite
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
        id = "com.nexustools.genericui.examples.notes"
        name = "Markdown Notes & Preferences"
        version = "1.0.0"
        vendor = "NexusTools"
        description = "Two-pane Markdown note manager storing structured objects in PreferenceStore with live PreferenceChangeListener updates."
    }
    window {
        title = "Markdown Notes & Preferences"
        icon = "src/commonMain/resources/icon.svg"
    }
    theme {
        mode = "auto"
        color = "#8B5CF6"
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

### `@MainAppFragment` (`NotesFragment.kt`)

```kotlin
@MainAppFragment
class NotesFragment(
    private val customPreferenceStore: PreferenceStore? = null
) : Fragment() {
    override fun getPreferenceStore(): PreferenceStore =
        customPreferenceStore ?: super.getPreferenceStore()

    override fun onCreate(savedState: FragmentBundle?) {
        super.onCreate(savedState)
        getPreferenceStore().addChangeListener(preferenceListener)
        // Builds SplitPane with saved notes list, editor fields, and live MarkdownView preview
    }
}
```

---

## Building & Running Across All 10 Backends

From `examples/basics/markdown-notes-and-preferences`, invoke the root Gradle wrapper (`../../../gradlew`):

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
