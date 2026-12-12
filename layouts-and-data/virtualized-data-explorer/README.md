# Virtualized Data Explorer (`examples/layouts-and-data/virtualized-data-explorer`)

Demonstrates true viewport window virtualization across a **10,000-record dataset** in `GenericUI` using `LazyList`, `LazyGrid`, and `TreeView` inside a 3-pane `SplitPane` workspace with monotonic `onLoadItem` / `onUnloadItem` recycling metrics, live search and category filtering, SLA inspector tables, and interactive selection telemetry across all **10 platform backends** (Windows, macOS, GTK, KDE, Swing, Curses, Android, iOS, iPadOS, and Web JS/WasmJS).

---

## Key `GenericUI` APIs Demonstrated

- **Annotation-Driven Entry Point (`@MainAppFragment` & `@AppApplication`)**: `VirtualizedDataExplorerFragment` (`@MainAppFragment`) and `VirtualizedDataExplorerApp` (`@AppApplication` extending `FragmentApplication`) with `ThemeMode.AUTO` (`setThemeMode(ThemeMode.AUTO)`) and compiled SCSS (`addStyleSheet(Resource.style.styles)`).
- **`ComponentBootstrap` (`bootstrap { ... }`) & `ComponentStyle` (`style { ... }`)**: Uses `:extensions:ui:dsl` `bootstrap { ... }` and `style { ... }` builders (`BootstrapType`, `BootstrapSize`, `BorderRadiusStyle`, `ShadowElevation`, `SpacingScale`, `FontWeight`, `FlexWrap.WRAP`) with strict custom CSS class isolation.
- **Virtualized Containers**: `LazyList`, `LazyGrid` (with responsive `minColumnWidthPx` auto-fit column sizing), `TreeView`, `TreeNode`, `LazyViewportWindow` (`[firstVisibleIndex .. lastVisibleIndex]`), and `onLoadItem` / `onUnloadItem` recycling.
- **Workspace & Inspector Controls**: Nested horizontal `SplitPane`s, `Table` with `setColumnWeights`, `ProgressBar`, `TextField` (`id = "input-filter"`), `Select` (`id = "select-category"`), and toolbar `Button`s (`btn-mode-list`, `btn-mode-grid`, `btn-mode-tree`, `btn-scroll-top`, `btn-scroll-mid`, `btn-scroll-bottom`, `btn-clear-filter`).
- **Live Telemetry Badges**: `Badge` (`id = "badge-total-items"`, `id = "badge-active-window"`, `id = "badge-selected-item"`, `id = "badge-recycle-stats"`, `id = "badge-active-mode"`).
- **7-Pillar `JestElectricRunner` Suite**: Comprehensive multiplatform coverage in `VirtualizedDataExplorerJestTest.kt` (shell & `SplitPane` lifecycle, 10,000-row bounded window & monotonic recycling, `LazyList`/`LazyGrid`/`TreeView` modes + branch collapse, filtering & 0-match edge cases, `LIGHT`/`DARK`/`AUTO` themes & `160x120` pixel deltas, and Android `roboElectricBridge` qualifiers/view tree).

---

## Project Layout (`1 Class Per .kt File`)

```text
examples/layouts-and-data/virtualized-data-explorer/
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
├── README.md
└── src/
    ├── commonMain/
    │   ├── kotlin/com/nexustools/genericui/examples/dataexplorer/
    │   │   ├── DatasetRecord.kt                     # Immutable dataset record model
    │   │   ├── ExplorerViewMode.kt                  # Viewport mode enum (LIST, GRID, TREE)
    │   │   ├── VirtualizedDataExplorerApp.kt        # @AppApplication FragmentApplication
    │   │   └── VirtualizedDataExplorerFragment.kt   # @MainAppFragment 10,000-row LazyList/LazyGrid/TreeView UI
    │   └── resources/
    │       ├── icon.svg
    │       └── styles.scss
    └── commonTest/
        └── kotlin/com/nexustools/genericui/examples/dataexplorer/
            └── VirtualizedDataExplorerJestTest.kt   # 7-pillar JestElectricRunner test suite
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
        id = "com.nexustools.genericui.examples.dataexplorer"
        name = "Virtualized Data Explorer"
        version = "1.0.0"
        vendor = "NexusTools"
        description = "10,000-row LazyList, LazyGrid, and TreeView virtualized dataset explorer for GenericUI."
    }
    window {
        title = "GenericUI — Virtualized Data Explorer (10,000 Rows)"
        icon = "src/commonMain/resources/icon.svg"
    }
    theme {
        mode = "auto"
        color = "#2563EB"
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

### `@MainAppFragment` (`VirtualizedDataExplorerFragment.kt`)

```kotlin
@MainAppFragment
class VirtualizedDataExplorerFragment(
    val totalDatasetSize: Int = DEFAULT_RECORD_COUNT
) : Fragment() {
    val allRecords: List<DatasetRecord> = generateDataset(totalDatasetSize)

    override fun onCreate(savedState: FragmentBundle?) {
        super.onCreate(savedState)
        addClass("explorer-root")
        // Builds toolbar, telemetry badges, and LazyList / LazyGrid / TreeView viewport
        rebuildVirtualizedDataViews()
    }
}
```

---

## Building & Running Across Backends

From `examples/layouts-and-data/virtualized-data-explorer`, invoke the root Gradle wrapper (`../../../gradlew`):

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
