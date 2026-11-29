# Remote GenericUI Showcase (`examples/tools-and-extensions/remote-ui-showcase`)

`Remote UI Showcase` is a standalone Kotlin Multiplatform example demonstrating **component-level Remote GenericUI** over TCP, TLS, IPC, WebSocket, and In-Memory loopback across all 9 GenericUI backends using real native UI components—**without pixel/framebuffer or surface video transmission**.

---

## Architecture & Key Features

1. **Standard `FragmentHostFragment` $\rightarrow$ `RemoteConnectFragment` $\rightarrow$ `RemoteFragment` Handoff**:
   - `RemoteShowcaseApp` (`@AppApplication` extending `FragmentApplication`) installs `RemoteExtension`, `Canvas2DRemoteExtension`, `Canvas3DRemoteExtension`, `SvgRemoteExtension`, and `MediaRemoteExtension`, and hosts `RemoteShowcaseHostFragment`.
   - `RemoteShowcaseHostFragment` (`@MainAppFragment`) wraps a `FragmentHostFragment` with `RemoteConnectFragment` as its initial root lobby.
   - Connecting (or triggering Quick Local Loopback via `connectAndPush(...)`) pushes `RemoteFragment` onto `FragmentHostFragment`, where `RemoteFragment` automatically takes over the main window chrome (`hostingWindow`, `attachedWindow`, `setTitleBar`, `setMenuBar`, `setNavBar`, `setBottomNavigationBar`, `setFullscreen`) purely through the standard `Fragment` lifecycle with no special takeover configuration property—and cleanly releases chrome on `popBackStack()` / `onDestroy()`.

2. **Native `TitleCapabilities` Chrome Relay (`RemoteClientCapabilitiesSnapshot`)**:
   - On connection, `RemoteClientCapabilitiesSnapshot` captures the host platform's viewport metrics, supported extensions, and all 26 `TitleCapabilities` fields (`supportsCustomTitleBar`, `supportsCustomComponents`, `supportsLeadingComponents`, `supportsCenterComponents`, `supportsTrailingComponents`, `supportsEmbeddedMenuBar`, `supportsNavbarMenuBar`, `titleBarRendersAsNavbar`, `menuBarRendersAsNavbar`, `usesNativeOverlayTitleBarControls`, etc.).
   - `RemoteShowcaseServerFactory` constructs a `RemoteUiServer` (supporting `RemoteTransportKind.IN_MEMORY` and `RemoteTransportKind.TCP`) whose remote `Fragment` binds a native `TitleBar`, `MenuBar`, and `Navbar`, adapting automatically to the client's native chrome capabilities.

3. **Component-Level Remote Vector & Media Streaming (`canvas2d:remote`, `svg:remote`, `canvas3d:remote`, `media:remote`)**:
   - Interactive controls (`TextField`, `CheckBox`, `Button`, `Text`) synchronize state and callbacks bidirectionally over binary frames.
   - `Canvas2DRemoteExtension` (`canvas2d:remote`) streams vector draw commands (`Canvas2D` telemetry bar chart rendered directly on the client canvas) alongside live `Svg` scene graph updates (`SvgRemoteExtension`), `Canvas3DRemoteExtension`, and `MediaRemoteExtension`.

---

## Source Layout (1 Class Per `.kt` File)

- `src/commonMain/kotlin/com/nexustools/genericui/examples/remoteshowcase/`
  - [`RemoteShowcaseApp.kt`](./src/commonMain/kotlin/com/nexustools/genericui/examples/remoteshowcase/RemoteShowcaseApp.kt) — `@AppApplication` entry point installing remote extensions and `styles.scss`.
  - [`RemoteShowcaseHostFragment.kt`](./src/commonMain/kotlin/com/nexustools/genericui/examples/remoteshowcase/RemoteShowcaseHostFragment.kt) — `@MainAppFragment` hosting `FragmentHostFragment`, `RemoteConnectFragment`, and embedded loopback `RemoteUiServer`.
  - [`RemoteShowcaseServerFactory.kt`](./src/commonMain/kotlin/com/nexustools/genericui/examples/remoteshowcase/RemoteShowcaseServerFactory.kt) — Factory for in-memory & TCP `RemoteUiServer` workspaces with `TitleBar`, `MenuBar`, `Navbar`, `Canvas2D`, and `Svg`.
- `src/commonTest/kotlin/com/nexustools/genericui/examples/remoteshowcase/`
  - [`RemoteUiShowcaseJestTest.kt`](./src/commonTest/kotlin/com/nexustools/genericui/examples/remoteshowcase/RemoteUiShowcaseJestTest.kt) — `JestElectricRunner` suite verifying `FragmentHostFragment` $\rightarrow$ `RemoteFragment` handoff, `TitleCapabilities` chrome sync, `Canvas2D` + `Svg` rendering, interactive callbacks, and back-stack teardown.

---

## Building & Running Tests

From `examples/tools-and-extensions/remote-ui-showcase`:

```bash
# Run cross-platform KJest / JestElectricRunner tests
../../../gradlew jvmTest
../../../gradlew mingwX64Test

# Run desktop development build
../../../gradlew developmentWindows
```
