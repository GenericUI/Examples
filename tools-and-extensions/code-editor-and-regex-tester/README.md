# Syntax-Highlighted CodeEditor & Regex Playground (`examples/tools-and-extensions/code-editor-and-regex-tester`)

A multiplatform developer tool built with `GenericUI`, `:extensions:ui:codeeditor` (`IdeCodeEditor` backed by `:extensions:ui:wysiwyg`'s `WysiwygEditor`), `:extensions:ui:wysiwyg`, and `:extensions:ui:dsl` across all 9 backends (desktop, Android/iOS/iPadOS mobile, and web).

---

## Key `GenericUI` Features & Extensions Demonstrated

- **Annotation-Driven Entry Point (`@MainAppFragment` & `@AppApplication`)**: `CodeEditorRegexFragment` (`@MainAppFragment`) and `CodeEditorRegexApp` (`@AppApplication` extending `FragmentApplication` with `TitleBar`, `MenuBar`, `setThemeMode(ThemeMode.DARK)`, and `addStyleSheet(Resource.style.styles)`).
- **`wysiwyg`-Backed `IdeCodeEditor` (`:extensions:ui:codeeditor` + `:extensions:ui:wysiwyg`)**: `IdeCodeEditor` wraps a virtualized `WysiwygEditor` in `WysiwygEditMode.PROGRAMMATIC_STYLED` with `CodeSyntaxWysiwygDecorator`, pure-GenericUI line-number/folding/breakpoint gutter (`CodeGutterColumn`), `CodeMinimap`, bracket matching, diagnostic squiggle underlines (`CodeDiagnostic` + `CodeDiagnosticHoverPopover`), IntelliSense `CodeCompletionPopover`, and `CodeEditorTheme` switching (`DARK_IDE`, `DRACULA`, `MONOKAI`, `LIGHT_IDE`) across `KOTLIN`, `TYPESCRIPT`, `JAVASCRIPT`, `JSON`, `CSS`, `PYTHON`, `RUST`, `SQL`, and `MARKDOWN`.
- **Live Regular Expression Playground**: Interactive regex pattern input (`#input-regex-pattern`), case-insensitive (`#check-ignore-case`) and multiline (`#check-multiline`) flags, match count badge (`#badge-match-count`), inline editor match diagnostics, and a structured capture-group extraction table (`#table-capture-groups` with `RegexMatchRecord` and proportional `setColumnWeights(0.7f, 1.3f, 1.0f, 3.0f)`).
- **Persistent Snippet Library (`getPreferenceStore()`)**: Built-in language presets plus custom code/regex snippet saving (`#btn-save-snippet`) and loading (`#btn-load-snippet`) backed by `PreferenceStore` and `CodeSnippetPreset`.
- **`JestElectricRunner` Test Suite**: Full BDD and UI test coverage in `CodeEditorRegexJestTest.kt`.

---

## Project Layout (`1 Class Per .kt File`)

```text
examples/tools-and-extensions/code-editor-and-regex-tester/
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
├── README.md
└── src/
    ├── commonMain/
    │   ├── kotlin/com/nexustools/genericui/examples/codeeditor/
    │   │   ├── CodeEditorRegexApp.kt          # @AppApplication FragmentApplication (TitleBar & MenuBar)
    │   │   ├── CodeEditorRegexFragment.kt     # @MainAppFragment IdeCodeEditor + Regex Playground UI
    │   │   ├── CodeSnippetPreset.kt           # Preset model + PreferenceStore object factory
    │   │   └── RegexMatchRecord.kt            # Match record model (index, fullMatch, rangeText, groups)
    │   └── resources/
    │       ├── icon.svg
    │       └── styles.scss
    └── commonTest/
        └── kotlin/com/nexustools/genericui/examples/codeeditor/
            └── CodeEditorRegexJestTest.kt     # Cross-platform JestElectricRunner test suite
```

---

## Configuration & Code

### `build.gradle.kts`

```kotlin
plugins {
    id("com.android.kotlin.multiplatform.library") version "9.1.1"
    id("com.nexustools.genericui")
    id("com.nexustools.knode.jest")
}

genericui {
    app {
        id = "com.nexustools.genericui.examples.codeeditor"
        name = "CodeEditor & Regex Playground"
        version = "1.0.0"
        vendor = "NexusTools"
        description = "Syntax-highlighted multi-language IDE code editor and live regular expression playground powered by GenericUI across all 9 backends."
    }
    window {
        title = "GenericUI — Syntax-Highlighted CodeEditor & Regex Playground"
        icon = "src/commonMain/resources/icon.svg"
    }
    theme {
        color = "#6366F1"
    }
    backends {
        all()
    }
    extensions {
        wysiwyg()
        codeEditor()
        dsl()
    }
    testing {
        enabled = true
        visualOnWindows = true
    }
}
```

### `@MainAppFragment` (`CodeEditorRegexFragment.kt`)

```kotlin
@MainAppFragment
class CodeEditorRegexFragment(
    private val customPreferenceStore: PreferenceStore? = null
) : Fragment() {
    override fun getPreferenceStore(): PreferenceStore =
        customPreferenceStore ?: super.getPreferenceStore()

    override fun onCreate(savedState: FragmentBundle?) {
        super.onCreate(savedState)
        evaluateRegex()
    }
}
```

---

## Building & Running Across All 9 Backends

From `examples/tools-and-extensions/code-editor-and-regex-tester`, invoke the root Gradle wrapper (`../../../gradlew`):

| Target Backend | Development Build Command | Production Build Command |
| :--- | :--- | :--- |
| **Windows (`:desktop:windows`)** | `../../../gradlew developmentWindows` | `../../../gradlew productionWindows` |
| **macOS (`:desktop:macos`)** | `../../../gradlew developmentMac` | `../../../gradlew productionMac` |
| **Linux GTK (`:desktop:gtk`)** | `../../../gradlew developmentLinuxGtk` | `../../../gradlew productionLinuxGtk` |
| **Linux KDE (`:desktop:kde`)** | `../../../gradlew developmentLinuxKde` | `../../../gradlew productionLinuxKde` |
| **JVM / Swing (`:desktop:swing`)** | `../../../gradlew developmentSwing` | `../../../gradlew productionSwing` |
| **Android (`:mobile:android`)** | `../../../gradlew developmentAndroid` | `../../../gradlew productionAndroid` |
| **iOS (`:mobile:ios`)** | `../../../gradlew developmentIos` | `../../../gradlew productionIos` |
| **iPadOS (`:mobile:ipados`)** | `../../../gradlew developmentIpados` | `../../../gradlew productionIpados` |
| **Web (`:web` WasmJS + JS + PWA)** | `../../../gradlew developmentWeb` | `../../../gradlew productionWeb` |

---

## Running the `JestElectricRunner` Test Suite

```bash
# Headless multiplatform unit & UI tests
../../../gradlew jvmTest
../../../gradlew mingwX64Test

# Live Windows visual app tests
../../../gradlew windowsVisualTest
```
