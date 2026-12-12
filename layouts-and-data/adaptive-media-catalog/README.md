# Adaptive Media Catalog (`examples/layouts-and-data/adaptive-media-catalog`)

Demonstrates responsive 3-posture layout adaptation in `GenericUI` using `HybridColumnFragment` (`HybridColumnLayout`), seamlessly adapting the primary media viewport and secondary columns (`Channels`, `Queue`, `Details`) across **Desktop/Tablet Multi-Column Split** (`HybridLayoutMode.COLUMNS` at `1280x800`), **Phone Landscape Immersive Fullscreen** (`HybridLayoutMode.FULLSCREEN` at `800x390`), and **Phone Portrait Single-Flow Tabs** (`HybridLayoutMode.SINGLE` at `390x844`) without interrupting playback state across all **10 platform backends** (Windows, macOS, GTK, KDE, Swing, Curses, Android, iOS, iPadOS, and Web JS/WasmJS).

---

## Key `GenericUI` APIs Demonstrated

- **Annotation-Driven Entry Point (`@MainAppFragment` & `@AppApplication`)**: `AdaptiveMediaCatalogFragment` (`@MainAppFragment` extending `HybridColumnFragment`) and `AdaptiveMediaCatalogApp` (`@AppApplication` extending `FragmentApplication`) with `ThemeMode.AUTO` (`setThemeMode(ThemeMode.AUTO)`) and compiled SCSS (`addStyleSheet(Resource.style.styles)`).
- **`ComponentBootstrap` (`bootstrap { ... }`) & `ComponentStyle` (`style { ... }`)**: Uses `:extensions:ui:dsl` `bootstrap { ... }` and `style { ... }` builders (`BootstrapType`, `BootstrapSize`, `BorderRadiusStyle`, `ShadowElevation`, `SpacingScale`, `FontWeight`, `accentColor`) with strict custom CSS class isolation.
- **Adaptive Hybrid Column Helper**: `HybridColumnFragment`, `HybridFoldMode.PIN_FIRST_COLUMN_TOP`, `HybridFullscreenPolicy.AUTO_PHONE_LANDSCAPE_AND_TABLET_LOCKED`, `HybridLayoutMode`, `WindowConfiguration`, `addColumn`, `selectTab`, and `onBackPressed`.
- **Media Transport & Queue**: Channel selection (`ch-synthwave`, `ch-kotlin-conf`, `ch-lofi-studio`, `ch-space-doc`), wrap-around next/prev transport, play/pause state, queue deduplication/clearing, `ProgressBar`, `Card`, `Badge`, `Button`, `Heading`, `Label`, `HStack`, and `VStack`.
- **7-Pillar `JestElectricRunner` Suite**: Comprehensive multiplatform coverage in `AdaptiveMediaCatalogJestTest.kt` (shell & remount lifecycle, 3-posture adaptation + tabs, transport & queue edge cases, `LIGHT`/`DARK`/`AUTO` themes & SCSS isolation, `160x120` screenshot pixel deltas, and Android `roboElectricBridge` qualifiers/view tree).

---

## Project Layout (`1 Class Per .kt File`)

```text
examples/layouts-and-data/adaptive-media-catalog/
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
├── README.md
└── src/
    ├── commonMain/
    │   ├── kotlin/com/nexustools/genericui/examples/mediacatalog/
    │   │   ├── AdaptiveMediaCatalogApp.kt        # @AppApplication FragmentApplication
    │   │   ├── AdaptiveMediaCatalogFragment.kt   # @MainAppFragment HybridColumnFragment media catalog
    │   │   └── CatalogChannelItem.kt             # Channel metadata model
    │   └── resources/
    │       ├── icon.svg
    │       └── styles.scss
    └── commonTest/
        └── kotlin/com/nexustools/genericui/examples/mediacatalog/
            └── AdaptiveMediaCatalogJestTest.kt   # 7-pillar JestElectricRunner test suite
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
        id = "com.nexustools.genericui.examples.mediacatalog"
        name = "Adaptive Media Catalog"
        version = "1.0.0"
        vendor = "NexusTools"
        description = "Responsive 3-posture HybridColumnFragment media catalog for GenericUI."
    }
    window {
        title = "GenericUI — Adaptive Media Catalog"
        icon = "src/commonMain/resources/icon.svg"
        aspectRatio(16, 9)
    }
    theme {
        mode = "auto"
        color = "#7C3AED"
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

### `@MainAppFragment` (`AdaptiveMediaCatalogFragment.kt`)

```kotlin
@MainAppFragment
class AdaptiveMediaCatalogFragment : HybridColumnFragment(
    foldMode = HybridFoldMode.PIN_FIRST_COLUMN_TOP,
    fullscreenPolicy = HybridFullscreenPolicy.AUTO_PHONE_LANDSCAPE_AND_TABLET_LOCKED
) {
    override fun onCreate(savedState: FragmentBundle?) {
        super.onCreate(savedState)
        addColumn(id = "primary", title = "Now Playing", weight = 1.8f, component = buildPrimaryViewportStage())
        addColumn(id = "channels", title = "Channels", weight = 1.0f, component = buildChannelsTabPane())
        addColumn(id = "queue", title = "Queue", weight = 1.0f, component = buildQueueTabPane())
        addColumn(id = "details", title = "Details", weight = 1.0f, component = buildDetailsTabPane())
        refreshNowPlayingAndTabs()
        syncPostureBadges()
    }
}
```

---

## Building & Running Across Backends

From `examples/layouts-and-data/adaptive-media-catalog`, invoke the root Gradle wrapper (`../../../gradlew`):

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
