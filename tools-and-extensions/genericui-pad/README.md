# GenericUIPad — Windows 11 Tabbed Notepad & Rich Markdown Clone

`GenericUIPad` (`examples/tools-and-extensions/genericui-pad`) is a standalone Kotlin Multiplatform application built with **GenericUI** (`GenericUIPadApp` + `GenericUIPadFragment`) that replicates the dark-mode **Windows 11 Tabbed Notepad** experience across all 9 GenericUI backends (`windows`, `macos`, `gtk`, `kde`, `swing`, `android`, `ios`, `ipados`, and `web`).

## Highlights

- **Adaptive Multi-Tab Chrome (`TabbedFragment`)**:
  - Pre-populates 6 open tabs matching the Windows 11 Notepad session (`is`, `pink`, `=== E`, `include`, `I've cre`, and `CharG`), each displaying an unsaved modification indicator (`•`) and per-tab close button (`×`), plus the `+` new-tab button.
  - Automatically adapts between horizontal desktop tabs (`TabbedChromeMode.DESKTOP_BROWSER_TABS`) and a compact mobile switcher pill (`TabbedChromeMode.MOBILE_SWITCHER_PILL`).
- **Windows 11 Notepad Second-Row Command & Rich Formatting Bar (`GenericUIPadFragment`)**:
  - **Left Menu Actions**: `File`, `Edit`, and `View` triggers alongside native `MenuBar` integration.
  - **Center Formatting Controls**: Heading selector (`H1`/`H2`/`H3`/`Body`), list selector (`• Bullet`, `1. Numbered`) & list buttons, inline Markdown formatting (`B`, `I`, `S`, `Link`, `Table`, `Clear`, `PadFormatAction`), and `Markdown` preview toggle.
  - **Right Actions**: Collapsible Find & Replace bar toggle, Alerts button, and Settings button.
- **Document Editor Surface, Live Spell-Check & Markdown Preview (`PadDocumentTabFragment`)**:
  - Hosts a `TextArea` editor surface (`editorTextArea`), live spell-check findings bar highlighting technical identifiers (such as `CharGenView` and `DCGame`), and a toggleable live `MarkdownView` preview pane (`PadDocumentMode.PLAIN_TEXT` / `PadDocumentMode.MARKDOWN`). *(Note: `genericui-pad` uses core `TextArea` + `MarkdownView` rather than `WysiwygEditor`.)*
- **6-Column Windows 11 Status Bar**:
  - Displays live cursor coordinates (`Ln 1, Col 343`), character count (`342 characters`), document mode (`Plain text`), zoom level (`100%`), line endings (`Windows (CRLF)` via `PadLineEnding`), and text encoding (`UTF-8`).
- **Stream I/O & Session Persistence**:
  - Exports and imports documents via `WritableByteBuffer` and `ReadableByteBuffer`.
  - Persists `PadSessionSettings` via `getPreferenceStore()` (`PreferenceStore`) and `BinaryJson`.

## Source Layout (`1 Class Per .kt File`)

- `src/commonMain/kotlin/com/nexustools/genericui/examples/pad/`
  - `GenericUIPadApp.kt` — `@AppApplication` entry point (`FragmentApplication`).
  - `GenericUIPadFragment.kt` — `@MainAppFragment` extending `TabbedFragment` with toolbar, Find & Replace, and 6-column status bar.
  - `PadDocumentTabFragment.kt` — `@AppFragment` per-tab editor (`TextArea`), spell-check bar, and `MarkdownView` preview.
  - `PadDocument.kt`, `PadDocumentMode.kt`, `PadFormatAction.kt`, `PadLineEnding.kt`, `PadSessionSettings.kt` — Document models and persistence.
- `src/commonTest/kotlin/com/nexustools/genericui/examples/pad/`
  - `GenericUIPadJestTest.kt` — `JestElectricRunner` test suite.
