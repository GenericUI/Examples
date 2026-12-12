# Canvas2D Vector & Bezier Sketchpad (`examples/canvas-and-gpu/canvas2d-vector-sketchpad`)

Interactive 2D vector drawing and cubic-Bezier curve sketchpad demonstrating `:extensions:graphics:canvas2d` (`Canvas2D`, `CurveEditor`), `:extensions:ui:dsl`, hardware VBlank rendering (`onRender`), undo/redo command history (`SketchVectorCommand`), and `JestElectricRunner` cross-platform UI testing across all 10 `GenericUI` backends (Windows, macOS, Linux GTK, Linux KDE, Swing, Curses, Android, iOS, iPadOS, and Web).

---

## Key `GenericUI` APIs Demonstrated

- **Annotation-Driven Entry Point (`@MainAppFragment` & `@AppApplication`)**: `SketchpadFragment` (`@MainAppFragment`) and `SketchpadApp` (`@AppApplication` extending `FragmentApplication` with `setThemeMode(ThemeMode.DARK)` and `addStyleSheet(Resource.style.styles)`).
- **Custom SVG Tool Cursors (`CssCustomCursor`) & `style` / `bootstrap`**: Dynamic tool-specific cursors built with `CssCustomCursor.fromSvg(...)` (with custom hotspot coordinates and `CssCursor.CROSSHAIR` fallback) applied via `sketchCanvas.style.cursor`, and active tool button state updates via `btn.bootstrap.apply { type = ...; outline = ... }`.
- **`:extensions:graphics:canvas2d` (`Canvas2D` & `CurveEditor`)**: Immediate-mode 2D vector drawing (`beginPath`, `moveTo`, `lineTo`, `bezierCurveTo`, `arc`, `fillRect`, `strokeRect`) and interactive cubic-Bezier curve editing (`sampleCurveY`, `sampleLut`).
- **Hardware VBlank Rendering**: Frame-accurate rendering loop tracking `deltaMs` and VBlank frame counters (`badge-vblank-frames`).
- **Form & Action Controls**: Tool switcher `Button`s (`Freehand`, `Rectangle`, `Ellipse`, `Line`, `Bezier Curve` via `SketchShapeType`), stroke width `RangeSlider` (`slider-stroke-width`), `ColorPicker` (`picker-stroke-color`), `ColorSwatchBox` (`swatch-box-palette`), Undo/Redo history stack, and PNG export (`Dialogs.saveFile`).
- **`JestElectricRunner` Test Suite**: 7-pillar vector rasterization, custom cursor, `CurveEditor` LUT, undo/redo truncation, theme/posture, and Android/Web tests in [`SketchpadJestTest.kt`](src/commonTest/kotlin/com/nexustools/genericui/examples/sketchpad/SketchpadJestTest.kt).

---

## Project Layout (`1 Class Per .kt File`)

```text
examples/canvas-and-gpu/canvas2d-vector-sketchpad/
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
├── README.md
└── src/
    ├── commonMain/
    │   ├── kotlin/com/nexustools/genericui/examples/sketchpad/
    │   │   ├── SketchShapeType.kt       # Shape tool enum (FREEHAND, RECTANGLE, ELLIPSE, LINE, BEZIER_CURVE)
    │   │   ├── SketchVectorCommand.kt   # Immutable vector drawing command model
    │   │   ├── SketchpadApp.kt          # @AppApplication FragmentApplication (TitleBar & Styles)
    │   │   └── SketchpadFragment.kt     # @MainAppFragment Canvas2D & CurveEditor UI
    │   └── resources/
    │       ├── icon.svg
    │       └── styles.scss
    └── commonTest/
        └── kotlin/com/nexustools/genericui/examples/sketchpad/
            └── SketchpadJestTest.kt     # Cross-platform JestElectricRunner test suite (6 tests)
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
        id = "com.nexustools.genericui.examples.sketchpad"
        name = "Canvas2D Vector Sketchpad"
        version = "1.0.0"
        vendor = "NexusTools"
        description = "Interactive 2D vector drawing and cubic-Bezier curve sketchpad built with GenericUI."
    }
    window {
        title = "Canvas2D Vector & Bezier Sketchpad"
        icon = "src/commonMain/resources/icon.svg"
    }
    theme {
        color = "#3B82F6"
    }
    backends {
        all()
    }
    extensions {
        canvas2d()
        dsl()
    }
    testing {
        enabled = true
        visualOnWindows = true
    }
}
```

### `@MainAppFragment` (`SketchpadFragment.kt`)

```kotlin
@MainAppFragment
class SketchpadFragment : Fragment() {
    override fun onCreate(savedState: FragmentBundle?) {
        super.onCreate(savedState)
        addClass("sketchpad-root")
        buildUi()
        syncStatusControls()
    }
}
```

---

## Building & Running Across All 10 Backends

From `examples/canvas-and-gpu/canvas2d-vector-sketchpad`, invoke the root Gradle wrapper (`../../../gradlew`):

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
