# GenericUIBrowser (`examples/tools-and-extensions/genericui-browser`)

`GenericUIBrowser` is a standalone Kotlin Multiplatform browser application built on [`TabbedFragment`](../../../common/src/commonMain/kotlin/com/nexustools/genericui/component/fragment/helper/TabbedFragment.kt) (`TabbedChromeMode.HYBRID`, `TabbedChromeStyle.CHROMIUM`), `:extensions:ui:webview` ([`WebView`](../../../extensions/ui/webview/src/commonMain/kotlin/com/nexustools/genericui/ext/webview/WebView.kt)), `:extensions:ui:webviewdevtools` ([`WebViewDevToolsHost`](../../../extensions/ui/webviewdevtools/src/commonMain/kotlin/com/nexustools/genericui/ext/webviewdevtools/WebViewDevToolsHost.kt)), and `:extensions:ui:wysiwyg` ([`WysiwygField`](../../../extensions/ui/wysiwyg/src/commonMain/kotlin/com/nexustools/genericui/ext/wysiwyg/WysiwygField.kt)) across all **10 GenericUI backends** (desktop Windows, macOS, Linux GTK, Linux KDE, JVM Swing; terminal Curses; mobile Android, iOS, iPadOS; and Web JS / WasmJS).

---

## Key Features

1. **Empty-Start Default Search / New Tab Landing & Multi-Tab Chrome (`TabbedChromeStyle.CHROMIUM`)**:
   - Launches cleanly with **0 open pages** displaying the `GenericUI Browser` New Tab / Search landing view (`BrowserNewTabView`) with a centered search/URL input field, `+ New Tab` action, and user-saved bookmarks.
   - Submitting a URL or search query from either the top omnibox or the New Tab search field normalizes the address (`https://...`, `http://...`, `file://...`, `about:...`, or configured search URL) and opens/navigates a tab backed by `:extensions:ui:webview` `WebView`.
   - Closing all tabs cleanly returns to 0 open pages and the Default Search / New Tab view.

2. **Chromium Omnibox `[SiteSettings | WysiwygField | ☆/★]` + `⋮` & Adaptive Hybrid Desktop/Mobile Chrome**:
   - **Expanded Mode (`TabbedChromeMode.DESKTOP_BROWSER_TABS`, width >= 700 dp / iPadOS / Desktop)**:
     - Titlebar-aware Chromium tab strip with tab search, per-tab close (`×`), and `+` new-tab button (with Apple 26+ Liquid Glass chrome transparency when `glassChromeOnApple = true`).
     - Navigation & unified pill omnibox toolbar (`desktopToolbarRow`): `[←] [→] [↻] [⌂] [ⓘ SiteInfo | WysiwygField (ChromiumUrlSyntaxStyler) | ☆/★ Bookmark] [⋮ Overflow Menu]`.
     - Clicking `ⓘ` (`siteInfoButton`) opens `BrowserSiteInfoPopover` showing connection/TLS security (`BrowserSiteInfoState`), per-origin site permissions (`Cookies`, `JavaScript`, `Camera`, `Microphone`, `Location`, `Notifications`), `Clear site data`, `Reload`, and `Inspect / Developer Tools`.
     - Clicking `⋮` (`browserMenuButton`) opens `browserOverflowMenu` (`ContextMenu`) with Bookmarks, History, Developer Tools, Theme mode, View, and Settings.
   - **Collapsed iOS / iPadOS Slide Over Mode (`CompactChromePlacement.BOTTOM`)**:
     - Bottom floating 3-capsule Liquid Glass chrome (`[ < ] [ ≡ host ↻ ] [ ❐ ]`) via `TabbedFragment.setCompactTabNavbar(...)` and `TabbedFragment.compactTabSelectorButton`, with zero top bar.
   - **Collapsed Android / Folded Foldable Mode (`CompactChromePlacement.TOP`)**:
     - Top docked compact Chrome bar (`[ ⌂ ] [ 🎚 url ] [ [N] ] [ ⋮ ]`) via `TabbedFragment.setCompactTabNavbar(...)` and `TabbedFragment.compactTabSelectorButton`.

3. **Integrated Developer Tools (`webviewdevtools`), CSS Media L4, & Shadow DOM**:
   - `BrowserTabPageFragment` wraps `WebView` inside `WebViewDevToolsHost` (`DevToolsDockMode.HIDDEN` / `RIGHT` / `BOTTOM` / `DETACHED_WINDOW`, `DevToolsPanelTab`) with right-click DOM inspection (`webViewContextMenu`) and keyboard shortcuts (`F12`, `Ctrl+Shift+I`, `Ctrl+Shift+C`).
   - Desktop `:extensions:ui:webview` pairs `NJS` with **CSS Media Queries Level 4** and **Shadow DOM** support.

4. **Stream I/O & Cross-Platform Persistence**:
   - Bookmarks export/import via [`WritableByteBuffer`](../../../lib/knode/extensions/binarycodecs/src/commonMain/kotlin/com/nexustools/knode/codecs/WritableByteBuffer.kt) and [`ReadableByteBuffer`](../../../lib/knode/extensions/binarycodecs/src/commonMain/kotlin/com/nexustools/knode/codecs/ReadableByteBuffer.kt).
   - Session preferences (`BrowserSessionState`) and bookmarks persisted via [`PreferenceStore`](../../../common/src/commonMain/kotlin/com/nexustools/genericui/component/system/PreferenceStore.kt) and `BinaryJson`.

5. **`JestElectricRunner` Test Suite**:
   - Covers empty-start shell, hybrid desktop/iOS/Android/foldable/iPadOS responsive chrome, bottom 3-capsule Liquid Glass (`[ < ] [ ≡ host ↻ ] [ ❐ ]`), top docked Android bar (`[ ⌂ ] [ 🎚 url ] [ [N] ] [ ⋮ ]`), Apple underscroll (`ScrollView` + edge-to-edge `WebView`), omnibox URL normalization & back/forward history, bookmarks/history/`PreferenceStore` persistence, `TitleBar` tab-strip embedding & favicons, overflow menu & `Settings` `Label.target` bindings, `WebView` JS bridge + `ThemeMode` sync + `DevToolsHost`, `ChromiumUrlSyntaxStyler` + `BrowserSiteInfoPopover`, compact `160x120` theme visual diffs, and Android `roboElectricBridge` verification in [`GenericUIBrowserJestTest.kt`](src/commonJestElectricRunner/kotlin/com/nexustools/genericui/examples/browser/GenericUIBrowserJestTest.kt).

---

## Project Layout (`1 Class Per .kt File`)

```text
examples/tools-and-extensions/genericui-browser/
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
├── README.md
└── src/
    ├── commonMain/
    │   ├── kotlin/com/nexustools/genericui/examples/browser/
    │   │   ├── BrowserBookmark.kt           # Bookmark model & binary/PreferenceStore persistence
    │   │   ├── BrowserChromiumTheme.kt      # Light/dark Chromium palette & pill-button helpers
    │   │   ├── BrowserHistoryEntry.kt       # Navigation history record
    │   │   ├── BrowserNewTabView.kt         # GenericUI Browser New Tab / Search landing view
    │   │   ├── BrowserSessionState.kt       # BinaryJson & PreferenceStore session preferences
    │   │   ├── BrowserSiteInfoPopover.kt    # Anchored Chromium Site Info & Permissions popover
    │   │   ├── BrowserSiteInfoState.kt      # Origin security & permission state classifier
    │   │   ├── BrowserTabPageFragment.kt    # @AppFragment hosting WebView, DevToolsHost & history
    │   │   ├── ChromiumUrlSyntaxStyler.kt   # WysiwygTextDecorator shading scheme/host/path/query
    │   │   ├── GenericUIBrowserApp.kt       # @AppApplication FragmentApplication entry point
    │   │   └── GenericUIBrowserFragment.kt  # @MainAppFragment TabbedFragment (Chromium chrome)
    │   └── resources/
    │       ├── icon.svg
    │       └── styles.scss
    └── commonJestElectricRunner/
        └── kotlin/com/nexustools/genericui/examples/browser/
            └── GenericUIBrowserJestTest.kt  # Cross-platform JestElectricRunner test suite
```

---

## Building & Running Across All 10 Backends

From `examples/tools-and-extensions/genericui-browser`, invoke the root Gradle wrapper (`../../../gradlew`):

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
