# Remote GenericUI Showcase (`examples/tools-and-extensions/remote-ui-showcase`)

`Remote UI Showcase` is a standalone Kotlin Multiplatform example demonstrating **component-level Remote GenericUI** over TCP, TLS, IPC, WebSocket, and In-Memory loopback across all **10 GenericUI backends** (`swing`, `windows`, `macos`, `gtk`, `kde`, `curses`, `android`, `ios`, `ipados`, and `web`) using real native UI components—**without pixel/framebuffer or surface video transmission**.

---

## Architecture & Key Features

1. **Standard `FragmentHostFragment` -> `RemoteConnectFragment` -> `RemoteFragment` Handoff**:
   - `RemoteShowcaseApp` (`@AppApplication` extending `FragmentApplication`) installs `RemoteExtension`, `Canvas2DRemoteExtension`, `Canvas3DRemoteExtension`, `SvgRemoteExtension`, and `MediaRemoteExtension`, and hosts `RemoteShowcaseHostFragment`.
   - `RemoteShowcaseHostFragment` (`@MainAppFragment`) wraps a `FragmentHostFragment` with `RemoteConnectFragment` as its initial root lobby.
   - Connecting (or triggering Quick Local Loopback via `connectAndPush(...)`) pushes `RemoteFragment` onto `FragmentHostFragment`, where `RemoteFragment` takes over window chrome (`TitleBar`, `MenuBar`, `Navbar`, `BottomNavigationBar`, `fullscreen`) through the standard `Fragment` lifecycle and cleanly releases chrome on `popBackStack()` / `onDestroy()`.

2. **Native `TitleCapabilities` Chrome & Theme Relay (`RemoteClientCapabilitiesSnapshot`)**:
   - On connection, `RemoteClientCapabilitiesSnapshot` captures the client viewport dimensions, supported extensions, and all `TitleCapabilities` fields.
   - `RemoteShowcaseServerFactory` constructs a `RemoteUiServer` (`RemoteTransportKind.IN_MEMORY` or `RemoteTransportKind.TCP`) whose remote `Fragment` binds a native `TitleBar`, `MenuBar`, and `Navbar`, while `RemoteApplicationNativeImpl` propagates `ThemeMode`, accent colors, and stylesheets across the wire.

3. **Component-Level Remote Vector, Controls, & Media Streaming (`canvas2d:remote`, `svg:remote`, `canvas3d:remote`, `media:remote`)**:
   - Interactive controls (`Button`, `TextField`, `CheckBox`, `Select`, `MenuItem`, `Text`) synchronize state patches and callbacks bidirectionally over `RemoteFrameCodec` / `RemoteMessageCodec` binary frames with token validation and malformed-packet resilience.
   - `Canvas2DRemoteExtension` (`canvas2d:remote`) streams vector draw commands (`Canvas2D` telemetry bar chart) alongside live `Svg` scene graph updates (`SvgRemoteExtension`), `Canvas3DRemoteExtension`, and `MediaRemoteExtension`.

---

## Source Layout (`1 Class Per .kt File`)

```text
examples/tools-and-extensions/remote-ui-showcase/
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
├── README.md
└── src/
    ├── commonMain/
    │   ├── kotlin/com/nexustools/genericui/examples/remoteshowcase/
    │   │   ├── RemoteShowcaseApp.kt            # @AppApplication installing remote extensions & styles.scss
    │   │   ├── RemoteShowcaseHostFragment.kt   # @MainAppFragment FragmentHostFragment + RemoteConnectFragment + loopback server
    │   │   └── RemoteShowcaseServerFactory.kt  # In-memory & TCP RemoteUiServer workspace factory
    │   └── resources/
    │       ├── icon.svg
    │       └── styles.scss
    └── commonTest/
        └── kotlin/com/nexustools/genericui/examples/remoteshowcase/
            └── RemoteUiShowcaseJestTest.kt     # 7-pillar JestElectricRunner test suite (7 test cases)
```

---

## Building & Running Across All 10 Backends

From `examples/tools-and-extensions/remote-ui-showcase`, invoke the root Gradle wrapper (`../../../gradlew`):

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

All UI, loopback client-server protocol, state-patch synchronization, token/corrupt-packet resilience, screenshot, Android (internal `RoboElectricBootstrapMain`), and dual-runtime Web tests run via `jestElectricRunner*` tasks (producing JUnit XML under `build/test-results/`):

```bash
# Run all host-enabled JestElectricRunner suites
../../../gradlew jestElectricRunner

# Desktop JVM (Swing) & Windows Native (pass -PvisualOnWindows=false for headless)
../../../gradlew jestElectricRunnerSwing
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
