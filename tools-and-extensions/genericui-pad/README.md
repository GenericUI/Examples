# GenericUIPad — Windows 11 Tabbed Notepad & Rich Markdown Clone

`GenericUIPad` (`examples/tools-and-extensions/genericui-pad`) is a standalone Kotlin Multiplatform application built with **GenericUI** (`GenericUIPadApp` + `GenericUIPadFragment`) that replicates the dark-mode **Windows 11 Tabbed Notepad** experience across all **10 GenericUI backends** (`swing`, `windows`, `macos`, `gtk`, `kde`, `curses`, `android`, `ios`, `ipados`, and `web`).

---

## Highlights

- **Adaptive Multi-Tab Chrome (`TabbedFragment`)**:
  - Pre-populates 6 open tabs matching the Windows 11 Notepad session (`is`, `pink`, `=== E`, `include`, `I've cre`, and `CharG`), each displaying an unsaved modification indicator (`•`) and per-tab close button (`×`), plus the `+` new-tab button.
  - Automatically adapts between horizontal desktop tabs (`TabbedChromeMode.DESKTOP_BROWSER_TABS`) and a compact mobile switcher pill (`TabbedChromeMode.MOBILE_SWITCHER_PILL` with overview grid).
- **Windows 11 Notepad Second-Row Command & Rich Formatting Bar (`GenericUIPadFragment`)**:
  - **Left Menu Actions**: `File`, `Edit`, and `View` triggers alongside native `MenuBar` integration (`New Tab`, `Save Session Settings`, `Close Tab`, `Find / Replace`, `Bold`, `Italic`, `Zoom In/Out`, `Toggle Plain Text / Markdown Mode`, `Notepad Settings`).
  - **Center Formatting Controls**: Heading selector (`H1`/`H2`/`H3`/`Body`), list selector (`• Bullet`, `1. Numbered`) & list buttons, inline Markdown formatting (`B`, `I`, `S`, `Link`, `Table`, `Clear`, `PadFormatAction`), and `Markdown` preview toggle.
  - **Right Actions**: Collapsible Find & Replace bar toggle, Alerts notification badge toggle, and Settings panel (`Word wrap`, `Spell check`, `Status bar`).
- **Document Editor Surface, Live Spell-Check & Markdown Preview (`PadDocumentTabFragment`)**:
  - Hosts a `TextArea` editor surface (`editorTextArea`) with zoom-scaled typography, live spell-check findings bar highlighting technical identifiers (such as `CharGenView` and `DCGame`), and a toggleable live `MarkdownView` preview pane (`PadDocumentMode.PLAIN_TEXT` / `PadDocumentMode.MARKDOWN`).
- **6-Column Windows 11 Status Bar**:
  - Displays live cursor coordinates (`Ln 1, Col 343`), character count (`342 characters`), document mode (`Plain text`), zoom level (`100%`), line endings (`Windows (CRLF)` / `Unix (LF)` / `Macintosh (CR)` via `PadLineEnding`), and text encoding (`UTF-8`).
- **Stream I/O & Session Persistence**:
  - Exports and imports `.txt` / `.md` documents via `WritableByteBuffer` and `ReadableByteBuffer` with automatic line-ending and Markdown mode detection.
  - Persists `PadSessionSettings` via `getPreferenceStore()` (`PreferenceStore`) and `BinaryJson`.

---

## Project Layout (`1 Class Per .kt File`)

```text
examples/tools-and-extensions/genericui-pad/
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
├── README.md
└── src/
    ├── commonMain/
    │   ├── kotlin/com/nexustools/genericui/examples/pad/
    │   │   ├── GenericUIPadApp.kt         # @AppApplication FragmentApplication (TitleBar, MenuBar, Styles)
    │   │   ├── GenericUIPadFragment.kt    # @MainAppFragment TabbedFragment with toolbar, Find/Replace, status bar
    │   │   ├── PadDocumentTabFragment.kt  # @AppFragment per-tab TextArea, spell-check bar, and MarkdownView
    │   │   ├── PadDocument.kt             # Document model & camel-case spell-check / cursor helpers
    │   │   ├── PadDocumentMode.kt         # PLAIN_TEXT / MARKDOWN enum
    │   │   ├── PadFormatAction.kt         # Toolbar formatting action enum
    │   │   ├── PadLineEnding.kt           # WINDOWS_CRLF / UNIX_LF / CLASSIC_MAC_CR enum
    │   │   └── PadSessionSettings.kt      # PreferenceStore & BinaryJson persistence model
    │   └── resources/
    │       ├── icon.svg
    │       └── styles.scss
    └── commonTest/
        └── kotlin/com/nexustools/genericui/examples/pad/
            └── GenericUIPadJestTest.kt    # 7-pillar JestElectricRunner test suite (7 test cases)
```

---

## Building & Running Across All 10 Backends

From `examples/tools-and-extensions/genericui-pad`, invoke the root Gradle wrapper (`../../../gradlew`):

```bash
# Inspect resolved GenericUI configuration
../../../gradlew printGenericUiConfig

# Development & Production targets
../../../gradlew developmentSwing      ../../../gradlew productionSwing
../../../gradlew developmentWindows    ../../../gradlew productionWindows
../../../gradlew developmentMac        ../../../gradlew productionMac
../../../gradlew developmentLinuxGtk   ../../../gradlew productionLinuxGtk
../../../gradlew developmentLinuxKde   ../../../gradlew productionLinuxKde
../../../gradlew developmentCurses     ../../../gradlew productionCurses
../../../gradlew developmentAndroid    ../../../gradlew productionAndroid
../../../gradlew developmentIos        ../../../gradlew productionIos
../../../gradlew developmentIpados     ../../../gradlew productionIpados
../../../gradlew developmentWeb        ../../../gradlew productionWeb
```

---

## Running `JestElectricRunner` Tests

All UI, formatting, codec, persistence, visual screenshot, Android (internal `RoboElectricBootstrapMain`), and dual-runtime Web tests run via `jestElectricRunner*` tasks (producing JUnit XML under `build/test-results/`):

```bash
# Run all host-enabled JestElectricRunner suites
../../../gradlew jestElectricRunner

# Desktop JVM (Swing) & Windows Native (pass -PvisualOnWindows=false for headless)
../../../gradlew jestElectricRunnerSwing
../../../gradlew jestElectricRunnerWindowsX64
../../../gradlew jestElectricRunnerWindowsX64 -PvisualOnWindows=false

# Terminal Curses, macOS, & Linux (GTK4 / KDE)
../../../gradlew jestElectricRunnerCursesJvm
../../../gradlew jestElectricRunnerMacos
../../../gradlew jestElectricRunnerLinux

# Android (internal RoboElectricBootstrapMain + Robolectric 4.18.1 + Android SDK 37)
../../../gradlew jestElectricRunnerAndroid

# Web (Swing Alien+NJS WebView runner executing JS-IR & WasmJS selectively)
../../../gradlew jestElectricRunnerWebJs
../../../gradlew jestElectricRunnerWebWasmJs
../../../gradlew jestElectricRunnerWeb
```
