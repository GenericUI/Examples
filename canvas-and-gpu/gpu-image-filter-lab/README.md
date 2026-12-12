# GPU Image Filter Lab (`examples/canvas-and-gpu/gpu-image-filter-lab`)

An interactive multi-stage image filter pipeline and live 256-bin RGB/Luminance histogram analyzer built with `:extensions:graphics:gpu`, `:extensions:graphics:imageprocessing`, `:extensions:graphics:canvas2d`, and `:extensions:ui:dsl` across all 10 `GenericUI` backends (Windows, macOS, Linux GTK, Linux KDE, Swing, Curses, Android, iOS, iPadOS, and Web).

---

## Key `GenericUI` Features & Extensions Demonstrated

- **Annotation-Driven Entry Point (`@MainAppFragment` & `@AppApplication`)**: `GpuImageFilterLabFragment` (`@MainAppFragment`) and `GpuImageFilterLabApp` (`@AppApplication` extending `FragmentApplication` with `setThemeMode(ThemeMode.DARK)` and `addStyleSheet(Resource.style.styles)`).
- **`style` & `bootstrap` Styling API**: Configures preview and histogram canvas inline styles via `style.apply { borderRadius = CssCornerRadii.px(8); cursor = CssCursor.CROSSHAIR }` and updates preset badge/button visual state via `bootstrap`.
- **Multi-Stage Filter Pipeline (`:extensions:graphics:imageprocessing`)**: Chains `BrightnessContrastFilter`, `HueSaturationLightnessFilter`, `GaussianBlurFilter`, and `VignetteFilter` via `GpuImageProcessor.process(sourceImage) { ... }`.
- **256-Bin Histogram & Mean Luminance (`ImageHistogramResult`)**: Computes real-time R/G/B and luminance histograms (`GpuImageProcessor.computeHistogram`) and renders the luminance distribution onto a dedicated `Canvas2D` (`histogram-canvas`).
- **One-Click Filter Presets & Sliders**: Switch between `Vivid`, `Noir`, `Warm Cinema`, and `Default` presets (`FilterLabState`) or fine-tune parameters via interactive `RangeSlider` controls (`slider-brightness`, `slider-contrast`, `slider-saturation`, `slider-blur`).
- **`JestElectricRunner` Test Suite**: 7-pillar suite in [`GpuImageFilterLabJestTest.kt`](src/commonTest/kotlin/com/nexustools/genericui/examples/filterlab/GpuImageFilterLabJestTest.kt) testing all 4 filter stages, presets, 256-bin histogram conservation, `Default` vs `Noir` monochrome convergence, themes, postures, and Android/Web execution.

---

## Project Layout (`1 Class Per .kt File`)

```text
examples/canvas-and-gpu/gpu-image-filter-lab/
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
├── README.md
└── src/
    ├── commonMain/
    │   ├── kotlin/com/nexustools/genericui/examples/filterlab/
    │   │   ├── FilterLabState.kt              # Immutable filter parameter state model
    │   │   ├── GpuImageFilterLabApp.kt        # @AppApplication FragmentApplication (TitleBar & Styles)
    │   │   └── GpuImageFilterLabFragment.kt   # @MainAppFragment GPU filter pipeline & histogram UI
    │   └── resources/
    │       ├── icon.svg
    │       └── styles.scss
    └── commonTest/
        └── kotlin/com/nexustools/genericui/examples/filterlab/
            └── GpuImageFilterLabJestTest.kt   # Cross-platform JestElectricRunner test suite (6 tests)
```

---

## Single-`commonMain` Configuration & Code

### `build.gradle.kts`

```kotlin
plugins {
    id("com.android.kotlin.multiplatform.library") version "9.5.3"
    id("com.nexustools.genericui")
    id("com.nexustools.knode.jest")
}

genericui {
    app {
        id = "com.nexustools.genericui.examples.filterlab"
        name = "GPU Image Filter Lab"
        version = "1.0.0"
        vendor = "NexusTools"
        description = "Real-time offscreen GPU image processing pipeline and 256-bin R/G/B/Luminance histogram lab built with GenericUI."
    }
    window {
        title = "Offscreen GPU Image Filter & Histogram Lab"
        icon = "src/commonMain/resources/icon.svg"
    }
    theme {
        color = "#8B5CF6"
    }
    backends {
        all()
    }
    extensions {
        gpu()
        imageProcessing()
        canvas2d()
        dsl()
    }
    testing {
        enabled = true
        visualOnWindows = true
    }
}
```

### `@MainAppFragment` (`GpuImageFilterLabFragment.kt`)

```kotlin
@MainAppFragment
class GpuImageFilterLabFragment : Fragment() {
    val sourceImage: ImageBuffer = createProceduralTestImage(width = 160, height = 120)
    var filterState: FilterLabState = FilterLabState()
        private set

    override fun onCreate(savedState: FragmentBundle?) {
        super.onCreate(savedState)
        addClass("filter-lab-root")
        buildUi()
        recomputePipeline()
    }
}
```

---

## Building & Running Across All 10 Backends

From `examples/canvas-and-gpu/gpu-image-filter-lab`, invoke the root Gradle wrapper (`../../../gradlew`):

```bash
# Desktop JVM (AWT/Swing + optional LWJGL) & Terminal Curses
../../../gradlew developmentSwing
../../../gradlew developmentCurses

# Desktop Native (Windows, macOS, Linux GTK & KDE)
../../../gradlew developmentWindows
../../../gradlew developmentMac
../../../gradlew developmentLinuxGtk
../../../gradlew developmentLinuxKde

# Web (WasmJS primary + JS IR fallback + PWA manifest.webmanifest)
../../../gradlew developmentWeb

# Mobile (Android, iOS & iPadOS)
../../../gradlew developmentAndroid
../../../gradlew developmentIos
../../../gradlew developmentIpados
```

---

## Running the `JestElectricRunner` Test Suite

```bash
# Run all host-enabled JestElectricRunner suites + policy verification
../../../gradlew jestElectricRunner verifyGenericUiJestOnlyTests

# Run individual platform runners
../../../gradlew jestElectricRunnerSwing
../../../gradlew jestElectricRunnerWindowsX64            # Live Win32 visual mode (add -PvisualOnWindows=false for headless)
../../../gradlew jestElectricRunnerAndroid               # Internal RoboElectricBootstrapMain Android sandbox (Robolectric 4.18.1 + SDK 37)
../../../gradlew jestElectricRunnerWebJs                 # Swing WebView JS-IR runtime
../../../gradlew jestElectricRunnerWebWasmJs             # Swing WebView NJS WasmGC runtime
../../../gradlew jestElectricRunnerWeb                   # Both WebJs and WebWasmJs
```
