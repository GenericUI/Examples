# Syntax-Highlighted CodeEditor & Regex Playground (`examples/tools-and-extensions/code-editor-and-regex-tester`)

A multiplatform developer tool built with `GenericUI`, `:extensions:ui:codeeditor` (`IdeCodeEditor` backed by `:extensions:ui:wysiwyg`'s `WysiwygEditor`), `:extensions:ui:wysiwyg`, and `:extensions:ui:dsl` across all **10 GenericUI backends** (desktop Windows, macOS, Linux GTK, Linux KDE, JVM Swing; terminal Curses; mobile Android, iOS, iPadOS; and Web JS / WasmJS).

---

## Key `GenericUI` Features & Extensions Demonstrated

- **Annotation-Driven Entry Point (`@MainAppFragment` & `@AppApplication`)**: `CodeEditorRegexFragment` (`@MainAppFragment`) and `CodeEditorRegexApp` (`@AppApplication` extending `FragmentApplication` with `TitleBar`, `MenuBar`, `setThemeMode(ThemeMode.DARK)`, and `addStyleSheet(Resource.style.styles)`).
- **`wysiwyg`-Backed `IdeCodeEditor` (`:extensions:ui:codeeditor` + `:extensions:ui:wysiwyg`)**: `IdeCodeEditor` wraps a virtualized `WysiwygEditor` in `WysiwygEditMode.PROGRAMMATIC_STYLED` with `CodeSyntaxWysiwygDecorator`, pure-GenericUI line-number/folding/breakpoint gutter (`CodeGutterColumn`), `CodeMinimap`, bracket matching, diagnostic squiggle underlines (`CodeDiagnostic` + `CodeDiagnosticHoverPopover`), IntelliSense `CodeCompletionPopover`, and `CodeEditorTheme` switching (`DARK_IDE`, `DRACULA`, `MONOKAI`, `LIGHT_IDE`) across `KOTLIN`, `TYPESCRIPT`, `JAVASCRIPT`, `JSON`, `CSS`, `PYTHON`, `RUST`, `SQL`, and `MARKDOWN`.
- **Live Regular Expression Playground**: Interactive regex pattern input (`#input-regex-pattern`), global (`#check-global`), case-insensitive (`#check-ignore-case`), multiline (`#check-multiline`), and dot-all (`#check-dotall`) flags, match count badge (`#badge-match-count`), inline editor match & error diagnostics (`CodeDiagnostic`), and a structured capture-group extraction table (`#table-capture-groups` with `RegexMatchRecord` and proportional `setColumnWeights(0.5f, 1.4f, 1.1f, 1.8f)`).
- **Multi-Buffer `CloseableTab` & Persistent Snippet Library (`getPreferenceStore()`)**: Open, edit, switch, and close `CloseableTab` buffers (`#tabs-code-buffers`), and save/load custom `CodeSnippetPreset`s (`#btn-save-snippet`, `#btn-load-snippet`) backed by `PreferenceStore`.
- **7-Pillar `JestElectricRunner` Test Suite**: Covers shell/MenuBar lifecycle, all 9 `CodeLanguage` highlighters and 4 `CodeEditorTheme`s, regex flags (`g/i/m/s`) + capture groups + invalid regex `CodeDiagnostic`, `CloseableTab` lifecycle, `PreferenceStore`, themes/postures + compact pixel diff, and Android `roboElectricBridge` verification in [`CodeEditorRegexJestTest.kt`](src/commonTest/kotlin/com/nexustools/genericui/examples/codeeditor/CodeEditorRegexJestTest.kt).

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
            └── CodeEditorRegexJestTest.kt     # Cross-platform 7-pillar JestElectricRunner test suite
```

---

## Building & Running Across All 10 Backends

From `examples/tools-and-extensions/code-editor-and-regex-tester`, invoke the root Gradle wrapper (`../../../gradlew`):

| Target Backend | Development Build Command | Production Build Command |
| :--- | :--- | :--- |
| **Windows (`:desktop:windows`)** | `../../../gradlew developmentWindows` | `../../../gradlew productionWindows` |
| **macOS (`:desktop:macos`)** | `../../../gradlew developmentMac` | `../../../gradlew productionMac` |
| **Linux GTK (`:desktop:gtk`)** | `../../../gradlew developmentLinuxGtk` | `../../../gradlew productionLinuxGtk` |
| **Linux KDE (`:desktop:kde`)** | `../../../gradlew developmentLinuxKde` | `../../../gradlew productionLinuxKde` |
| **JVM / Swing (`:desktop:swing`)** | `../../../gradlew developmentSwing` | `../../../gradlew productionSwing` |
| **Terminal Curses (`:desktop:curses`)** | `../../../gradlew developmentCurses` | `../../../gradlew productionCurses` |
| **Android (`:mobile:android`)** | `../../../gradlew developmentAndroid` | `../../../gradlew productionAndroid` |
| **iOS (`:mobile:ios`)** | `../../../gradlew developmentIos` | `../../../gradlew productionIos` |
| **iPadOS (`:mobile:ipados`)** | `../../../gradlew developmentIpados` | `../../../gradlew productionIpados` |
| **Web (`:web` WasmJS + JS + PWA)** | `../../../gradlew developmentWeb` | `../../../gradlew productionWeb` |

---

## Running `JestElectricRunner` Tests

```bash
# Run all host-runnable JestElectricRunner targets
../../../gradlew jestElectricRunner

# Individual backend targets
../../../gradlew jestElectricRunnerSwing
../../../gradlew jestElectricRunnerWindowsX64        # Add -PvisualOnWindows=false for headless Windows
../../../gradlew jestElectricRunnerAndroid           # Runs under internal RoboElectricBootstrapMain (Robolectric 4.18.1 + SDK 37)
../../../gradlew jestElectricRunnerWebJs             # JS-IR bundle in Swing WebView runner
../../../gradlew jestElectricRunnerWebWasmJs         # Kotlin/Wasm bundle in Swing WebView + NJS WasmGC
../../../gradlew jestElectricRunnerWeb               # Runs both WebJs and WebWasmJs

# Policy verification & coverage report
../../../gradlew verifyGenericUiJestOnlyTests
../../../gradlew jestElectricRunnerCoverageReport
```
