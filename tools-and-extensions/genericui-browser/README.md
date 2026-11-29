# GenericUIBrowser

`GenericUIBrowser` (`examples/tools-and-extensions/genericui-browser`) is a standalone Kotlin Multiplatform browser application built on [`TabbedFragment`](../../../common/src/commonMain/kotlin/com/nexustools/genericui/component/fragment/helper/TabbedFragment.kt) (`TabbedChromeMode.AUTO`, `TabbedChromeStyle.CHROMIUM`), `:extensions:ui:webview` ([`WebView`](../../../extensions/ui/webview/src/commonMain/kotlin/com/nexustools/genericui/ext/webview/WebView.kt)), `:extensions:ui:webviewdevtools` ([`WebViewDevToolsHost`](../../../extensions/ui/webviewdevtools/src/commonMain/kotlin/com/nexustools/genericui/ext/webviewdevtools/WebViewDevToolsHost.kt)), and `:extensions:ui:wysiwyg` ([`WysiwygField`](../../../extensions/ui/wysiwyg/src/commonMain/kotlin/com/nexustools/genericui/ext/wysiwyg/WysiwygField.kt)) across all 9 GenericUI backends.

---

## Key Features

1. **Empty-Start Default Search / New Tab Landing & Multi-Tab Chrome (`TabbedChromeStyle.CHROMIUM`)**:
   - Launches cleanly with **0 open pages** displaying the `GenericUI Browser` New Tab / Search landing view (`BrowserNewTabView`) with a centered search/URL input field, `+ New Tab` action, and user-saved bookmarks.
   - Submitting a URL or search query from either the top omnibox or the New Tab search field normalizes the address (`https://...`, `http://...`, `file://...`, `about:...`, or configured search URL) and opens/navigates a tab backed by `:extensions:ui:webview` `WebView`.
   - Closing all tabs cleanly returns to 0 open pages and the Default Search / New Tab view.

2. **Chromium Omnibox `[SiteSettings | WysiwygField | ☆/★]` + `⋮` & Adaptive Desktop/Mobile Chrome**:
   - **Desktop Mode (`TabbedChromeMode.DESKTOP_BROWSER_TABS`, width $\ge 700\text{ px}$)**:
     - Titlebar-aware Chromium tab strip with tab search, per-tab close (`×`), and `+` new-tab button.
     - Navigation & unified pill omnibox toolbar: `[←] [→] [↻] [⌂] [ⓘ SiteInfo/SiteSettings | WysiwygField (ChromiumUrlSyntaxStyler) | ☆/★ Bookmark] [⋮ Overflow Menu]`.
     - Clicking `ⓘ` (`siteInfoButton`) opens `BrowserSiteInfoPopover` showing connection/TLS security (`BrowserSiteInfoState`), per-origin site permissions (`Cookies`, `JavaScript`, `Camera`, `Microphone`, `Location`, `Notifications`), `Clear site data`, `Reload`, and `Inspect / Developer Tools`.
     - Clicking `⋮` (`browserMenuButton`) opens `browserOverflowMenu` (`ContextMenu`) with Bookmarks, History, Developer Tools, Theme mode, and Settings.
   - **Mobile Mode (`TabbedChromeMode.MOBILE_SWITCHER_PILL`, width $< 700\text{ px}$ or mobile targets)**:
     - Compact bar with `[⌂] [ⓘ | WysiwygField | ☆/★] [[N] Tab Counter Badge] [⋮]` and interactive **Mobile Tab Switcher** overview.

3. **Integrated Developer Tools (`webviewdevtools`), CSS Media L4, & Shadow DOM**:
   - `BrowserTabPageFragment` wraps `WebView` inside `WebViewDevToolsHost` (`DevToolsDockMode.HIDDEN` / `RIGHT`, `DevToolsPanelTab`) with right-click DOM inspection (`webViewContextMenu`).
   - Desktop `:extensions:ui:webview` pairs `NJS` with **CSS Media Queries Level 4** (`WebCssMediaL4Evaluator` supporting range syntax `(width >= 768px)`, `prefers-color-scheme`, `not`/`only`/`and`) and **Shadow DOM** (`WebDomShadowRoot`, `attachShadow`, `<slot>`, `:host` selector matching, and adopted stylesheets).

4. **Stream I/O & Cross-Platform Persistence**:
   - Bookmarks export/import via [`WritableByteBuffer`](../../../lib/knode/extensions/binarycodecs/src/commonMain/kotlin/com/nexustools/knode/codecs/WritableByteBuffer.kt) and [`ReadableByteBuffer`](../../../lib/knode/extensions/binarycodecs/src/commonMain/kotlin/com/nexustools/knode/codecs/ReadableByteBuffer.kt).
   - Session preferences (`BrowserSessionState`) and bookmarks persisted via [`PreferenceStore`](../../../common/src/commonMain/kotlin/com/nexustools/genericui/component/system/PreferenceStore.kt) and `BinaryJson`.

---

## Source Layout (Strict 1-Class-Per-File Standard)

- `src/commonMain/kotlin/com/nexustools/genericui/examples/browser/`
  - `BrowserBookmark.kt` — `BrowserBookmark` data class & `PreferenceStore` / byte-buffer serialization.
  - `BrowserChromiumTheme.kt` — Light/dark Chromium palette & pill-button theme helpers.
  - `BrowserHistoryEntry.kt` — `BrowserHistoryEntry` navigation history record.
  - `BrowserNewTabView.kt` — Shared `GenericUI Browser` New Tab / Search landing view.
  - `BrowserSessionState.kt` — `BrowserSessionState` (`PreferenceSerializable` + `BinaryJson` stream persistence).
  - `BrowserSiteInfoPopover.kt` & `BrowserSiteInfoState.kt` — Anchored Chromium Site Info & Permissions popover and origin security model.
  - `BrowserTabPageFragment.kt` — `@AppFragment` hosting `:extensions:ui:webview` `WebView`, `WebViewDevToolsHost`, context menu, loading progress, and history stack.
  - `ChromiumUrlSyntaxStyler.kt` — `WysiwygTextDecorator` highlighting URL scheme, host, and path segments inside the omnibox `WysiwygField`.
  - `GenericUIBrowserFragment.kt` — `@MainAppFragment` extending `TabbedFragment` with `TabbedChromeStyle.CHROMIUM` chrome.
  - `GenericUIBrowserApp.kt` — `@AppApplication` extending `FragmentApplication`.
- `src/commonTest/kotlin/com/nexustools/genericui/examples/browser/`
  - `GenericUIBrowserJestTest.kt` — `JestElectricRunner` automated test suite.
