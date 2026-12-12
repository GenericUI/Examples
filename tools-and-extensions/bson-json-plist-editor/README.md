# BSON / JSON / Binary Plist Visual Editor (`examples/tools-and-extensions/bson-json-plist-editor`)

A purely **visual, multi-tab structured document editor** for **JSON (`.json`)**, **Binary JSON / BSON (`.bson`, `.bjson`)**, and **Apple Binary Property List (`.plist` `bplist00`)** files, powered by **`LazyGridTree`** across **all 10 GenericUI target backends** (`windows`, `macos`, `gtk`, `kde`, `swing`, `curses`, `android`, `ios`, `ipados`, and `web`).

---

## Key `GenericUI` Features Demonstrated

- **Annotation-Driven Entry Point (`@MainAppFragment` & `@AppApplication`)**: `DataEditorFragment` (`@MainAppFragment`) and `DataEditorApp` (`@AppApplication` extending `FragmentApplication` with `TitleBar`, `MenuBar`, `setThemeMode(ThemeMode.DARK)`, and `addStyleSheet(Resource.style.styles)`).
- **`getStyle()` & `getBootstrap()` Styling API**: Configures toolbar/status bar inline styles via `style.apply { ... }` and updates active format badge and conversion button states via `bootstrap`.
- **Purely Visual `LazyGridTree` Editor**:
  - **4-Column Hierarchical `LazyGridTree` (`Key / Hierarchy`, `Value`, `Type (12 DataTypes)`, `Node Actions`)**:
    - **Leaf Nodes**: Inline editable `Key` `TextField`, inline editable `Value` control (`TextField` for strings/numbers, `CheckBox` switch for `BOOLEAN`, `"null"` badge for `NULL`), a `Type` `Select` dropdown supporting all `DataNodeValueType`s, and inline `Up` / `Dn` / `Dup` / `Del` buttons.
    - **Branch Nodes (`OBJECT`, `MAP`, `ARRAY`)**: Expand/collapse disclosure toggle, editable `Key` `TextField` (for non-root branches), child count summary, `Type` `Select` dropdown, and `+ Leaf` / `+ Branch` / `Up` / `Dn` / `Dup` / `Del` buttons.
  - **Supports All DataTypes**: `OBJECT`, `MAP`, `ARRAY`, `STRING`, `BYTES`, `BYTE`, `SHORT`, `INT`, `LONG`, `FLOAT`, `DOUBLE`, `BOOLEAN`, and `NULL`.
- **Multi-Tab Document Workspace (`TabContainer` + `CloseableTab`)**: Open, edit, switch between, and close multiple `.json`, `.bson`, and `.plist` documents simultaneously.
- **3-Format Lossless Conversion & Binary Size Comparison**: Convert across **UTF-8 JSON (`.json`)**, **`BinaryJson` / BSON (`.bson`)**, and **Apple `BinaryPlist` (`bplist00` `.plist`)** using `WritableByteBuffer` and `ReadableByteBuffer`, with live `ProgressBar` byte-size comparisons.
- **Cross-Platform Persistence (`getPreferenceStore()`)**: Persists `DataEditorPreferences` and recent file history via `PreferenceStore`.
- **7-Pillar `JestElectricRunner` Test Suite**: Covers shell/MenuBar lifecycle, all 12 `DataNodeValueType`s + `LazyGridTree` expand/collapse/filter/editing, all 6 directed `(JSON <-> BSON <-> bplist00)` conversions with binary headers, malformed input error handling, `PreferenceStore`, themes/postures + compact pixel diff, and Android `roboElectricBridge` verification in [`DataEditorJestTest.kt`](src/commonTest/kotlin/com/nexustools/genericui/examples/dataeditor/DataEditorJestTest.kt).

---

## Project Layout (`1 Class Per .kt File`)

```text
examples/tools-and-extensions/bson-json-plist-editor/
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
├── README.md
└── src/
    ├── commonMain/
    │   ├── kotlin/com/nexustools/genericui/examples/dataeditor/
    │   │   ├── DataDocumentCodec.kt          # JSON, BinaryJson (.bson), and BinaryPlist (bplist00) codec
    │   │   ├── DataDocumentTabState.kt       # Single document tab state & LazyGridTree node mutation controller
    │   │   ├── DataEditorApp.kt              # @AppApplication FragmentApplication, TitleBar, and MenuBar
    │   │   ├── DataEditorFileIoHelper.kt     # Cross-platform Dialogs.openFile / saveFile helper
    │   │   ├── DataEditorFragment.kt         # @MainAppFragment visual multi-tab LazyGridTree editor Fragment
    │   │   ├── DataEditorPreferences.kt      # PreferenceStore-backed settings & recent files model
    │   │   ├── DataEditorSamplePresets.kt    # Built-in sample documents (User Profile, Manifest, Game Save)
    │   │   ├── DataFormat.kt                 # Enum: JSON, BINARY_JSON_BSON, BINARY_PLIST
    │   │   ├── DataNodeValueType.kt          # Enum: OBJECT, MAP, ARRAY, STRING, BYTES, BYTE..DOUBLE, BOOLEAN, NULL
    │   │   └── EditableDataNode.kt           # Mutable tree node AST model with sibling reordering & editing
    │   └── resources/
    │       ├── icon.svg
    │       └── styles.scss
    └── commonTest/
        └── kotlin/com/nexustools/genericui/examples/dataeditor/
            └── DataEditorJestTest.kt         # Cross-platform 7-pillar JestElectricRunner test suite
```

---

## Building & Running Across All 10 Backends

From `examples/tools-and-extensions/bson-json-plist-editor`, invoke the root Gradle wrapper (`../../../gradlew`):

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
