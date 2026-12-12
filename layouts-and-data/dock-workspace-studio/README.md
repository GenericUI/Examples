# Dock Workspace Studio (`examples/layouts-and-data/dock-workspace-studio`)

Demonstrates a modular creative studio workspace in `GenericUI` built with `OverlayDockWorkspaceFragment` and `DockWorkspaceFragment`, featuring `LEFT` Toolbox, `RIGHT` Properties Inspector, and `BOTTOM` Studio Console `DockPanel`s with custom `TitleBar`s and `DockHeaderAction`s, `CENTER` `TabContainer` with `CloseableTab` document tabs, dynamic switching between `StudioWindowMode.SINGLE_WINDOW_MODE` and `StudioWindowMode.MULTI_WINDOW_MODE` (with `PanelWindow` detachment), compact mobile edge-drawer adaptation, and a floating HUD overlay panel across all **10 platform backends** (Windows, macOS, GTK, KDE, Swing, Curses, Android, iOS, iPadOS, and Web JS/WasmJS).

---

## Key `GenericUI` APIs Demonstrated

- **Annotation-Driven Entry Point (`@MainAppFragment` & `@AppApplication`)**: `DockWorkspaceStudioFragment` (`@MainAppFragment` extending `OverlayDockWorkspaceFragment`) and `DockWorkspaceStudioApp` (`@AppApplication` extending `FragmentApplication`) with `ThemeMode.AUTO` (`setThemeMode(ThemeMode.AUTO)`) and compiled SCSS (`addStyleSheet(Resource.style.styles)`).
- **`ComponentBootstrap` (`bootstrap { ... }`) & `ComponentStyle` (`style { ... }`)**: Uses `:extensions:ui:dsl` `bootstrap { ... }` and `style { ... }` builders (`BootstrapType`, `BootstrapSize`, `BorderRadiusStyle`, `ShadowElevation`, `SpacingScale`, `FontWeight`, `FlexWrap.WRAP`) with strict custom CSS class isolation.
- **Docking & Workspace Fragments**: `OverlayDockWorkspaceFragment`, `DockWorkspaceFragment`, `DockWorkspace`, `DockArea`, `DockPanel`, `PanelWindow`, `DockPosition`, `openMobileDockDrawer`, and `StudioWindowMode` (`SINGLE_WINDOW_MODE` vs. `MULTI_WINDOW_MODE`).
- **Panel & Window TitleBars**: `DockPanel.setTitleBar(TitleBar)`, `TitleBar.addTrailing(...)`, and `DockHeaderAction`.
- **Document Tabs**: `TabContainer`, `CloseableTab`, `StudioDocument`, `openDocument`, `closeDocument`, and `activateDocument`.
- **7-Pillar `JestElectricRunner` Suite**: Comprehensive multiplatform coverage in `DockWorkspaceStudioJestTest.kt` (shell & remount lifecycle, dock/undock/collapse/expand, HUD overlay & window-mode switching, tools & closing-last-tab edge cases, `LIGHT`/`DARK`/`AUTO` themes & compact drawers, `160x120` screenshot pixel deltas, and Android `roboElectricBridge` qualifiers/view tree).

---

## Project Layout (`1 Class Per .kt File`)

```text
examples/layouts-and-data/dock-workspace-studio/
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
├── README.md
└── src/
    ├── commonMain/
    │   ├── kotlin/com/nexustools/genericui/examples/dockstudio/
    │   │   ├── DockWorkspaceStudioApp.kt        # @AppApplication FragmentApplication
    │   │   ├── DockWorkspaceStudioFragment.kt   # @MainAppFragment OverlayDockWorkspaceFragment studio
    │   │   └── StudioDocument.kt                # Studio document tab state model
    │   └── resources/
    │       ├── icon.svg
    │       └── styles.scss
    └── commonTest/
        └── kotlin/com/nexustools/genericui/examples/dockstudio/
            └── DockWorkspaceStudioJestTest.kt   # 7-pillar JestElectricRunner test suite
```

---

## Configuration & Entrypoint

### `build.gradle.kts`

```kotlin
plugins {
    id("com.android.kotlin.multiplatform.library") version "9.5.3"
    id("com.nexustools.genericui")
    id("com.nexustools.knode.jest")
}

genericui {
    app {
        id = "com.nexustools.genericui.examples.dockstudio"
        name = "Dock Workspace Studio"
        version = "1.0.0"
        vendor = "NexusTools"
        description = "GIMP-style Single/Multi-Window DockWorkspace and Overlay HUD Studio for GenericUI."
    }
    window {
        title = "GenericUI — Dock Workspace Studio"
        icon = "src/commonMain/resources/icon.svg"
    }
    theme {
        mode = "auto"
        color = "#0EA5E9"
    }
    backends {
        all()
    }
    extensions {
        dsl()
    }
    testing {
        enabled = true
        visualOnWindows = true
    }
}
```

### `@MainAppFragment` (`DockWorkspaceStudioFragment.kt`)

```kotlin
@MainAppFragment
class DockWorkspaceStudioFragment : OverlayDockWorkspaceFragment(
    backgroundComponent = Container("studio-canvas-backdrop"),
    initialMode = StudioWindowMode.SINGLE_WINDOW_MODE
) {
    override fun onCreate(savedState: FragmentBundle?) {
        super.onCreate(savedState)
        addDockPanel(toolboxPanel, DockPosition.LEFT)
        addDockPanel(propertiesPanel, DockPosition.RIGHT)
        addDockPanel(consolePanel, DockPosition.BOTTOM)
        registerOverlayPanel(hudOverlayPanel, DockPosition.BOTTOM, xOffsetPx = 280, yOffsetPx = 64)
        // Opens initial StudioDocument tabs and wires Single/Multi-Window mode switching
    }
}
```

---

## Building & Running Across Backends

From `examples/layouts-and-data/dock-workspace-studio`, invoke the root Gradle wrapper (`../../../gradlew`):

```bash
# Desktop — Windows (Win32 / Direct2D / ANGLE / Vulkan)
../../../gradlew developmentWindows

# Desktop — macOS (AppKit / CoreGraphics / MoltenVK)
../../../gradlew developmentMac

# Desktop — Linux GTK & KDE
../../../gradlew developmentLinuxGtk
../../../gradlew developmentLinuxKde

# Desktop — JVM / AWT / Swing
../../../gradlew developmentSwing

# Mobile — Android, iOS & iPadOS
../../../gradlew developmentAndroid
../../../gradlew developmentIos
../../../gradlew developmentIpados

# Web — WasmJS primary + JS fallback + PWA manifest.webmanifest
../../../gradlew developmentWeb
```

---

## Running the `JestElectricRunner` Test Suite

All tests run via the unified `jestElectricRunner*` Gradle tasks (emitting JUnit XML to `build/test-results/<taskName>/`):

```bash
# Run all host-enabled JestElectricRunner targets
../../../gradlew jestElectricRunner

# Desktop JVM (Swing)
../../../gradlew jestElectricRunnerSwing

# Native Windows (headless or live visual Win32 window)
../../../gradlew jestElectricRunnerWindowsX64
../../../gradlew jestElectricRunnerWindowsX64 -PvisualOnWindows=true

# Android (internal RoboElectricBootstrapMain + Robolectric 4.18.1 + Android SDK 37)
../../../gradlew jestElectricRunnerAndroid

# Web (JS-IR & Kotlin/Wasm via Swing WebView runner)
../../../gradlew jestElectricRunnerWebJs
../../../gradlew jestElectricRunnerWebWasmJs
../../../gradlew jestElectricRunnerWeb
```
