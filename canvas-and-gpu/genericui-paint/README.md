# GenericUIPaint — Windows 11 Dark-Mode Paint Clone (`examples/canvas-and-gpu/genericui-paint`)

Complete standalone Kotlin Multiplatform clone of **Windows 11 Dark-Mode Paint** (`Untitled - Paint`) built around `GenericUIPaintFragment : Fragment` and `GenericUIPaintApp : FragmentApplication` with `:extensions:graphics:canvas2d` (`Canvas2D`), `:extensions:graphics:imageprocessing` (`ImageBuffer2DContext`), `:extensions:ui:dsl`, binary project serialization (`WritableByteBuffer` / `ReadableByteBuffer`), PNG/BMP codecs (`ImageLoader`), and `getPreferenceStore()` persistence across all 10 `GenericUI` backends (Windows, macOS, Linux GTK, Linux KDE, Swing, Curses, Android, iOS, iPadOS, and Web).

---

## Key `GenericUI` APIs Demonstrated

- **`GenericUIPaintFragment : Fragment` & `GenericUIPaintApp : FragmentApplication`**:
  - Annotation-driven `@MainAppFragment` and `@AppApplication` entry points with `TitleBar`, `MenuBar` (`File`, `Edit`, `View`), `Resource.style.styles`, and `getPreferenceStore()`.
- **Windows 11 Dark-Mode Paint Chrome & Ribbon UI**:
  - **Top Command Row (`#18181B`)**: `File`, `Edit`, `View` menu buttons + `Save`, `Export`, `Undo`, `Redo` on the left; `Feedback`, `Profile`, `Settings` on the right.
  - **Grouped Ribbon Bar (`#222226`)**:
    - **Selection**: Dashed rectangular selection tool (`Select ▾`).
    - **Image**: `Crop`, `Rotate ▾`, `Flip ▾`, `Clean BG` canvas transforms.
    - **Tools**: 2×3 tool grid (`Pencil`, `Fill`, `Text`, `Erase`, `Pick` eyedropper, `Zoom` magnifier).
    - **Brushes**: Highlighted `Brush ▾` tool button paired with a `PaintBrushStyle` `Select` dropdown (`Brush`, `Calligraphy Pen`, `Airbrush`, `Oil Brush`, `Watercolor`, `Marker`, `Crayon`).
    - **Shapes**: Scrollable 20-shape gallery (`Line`, `Curve`, `Oval`, `Rectangle`, `Rounded Rectangle`, `Polygon`, `Triangle`, `Right Triangle`, `Diamond`, `Pentagon`, `Hexagon`, `Right/Left/Up/Down Arrow`, `4/5/6-Point Star`, `Speech Bubble`, `Heart`) + `Outline ▾` and `Fill ▾` toggles.
    - **Colours**: Active Foreground (`#000000`) & Background (`#FFFFFF`) swatches, 20 default Windows 11 Paint palette circles (2 rows of 10), 10 custom swatch slots, and `ColorPicker` control.
    - **Copilot & Layers**: `Copilot ▾` AI-assisted vector generator and `Layers` button toggling the collapsible right-side multi-layer panel (`+ Add`, `Vis`, `Del`, `Merge v`).
  - **Main Workspace Area (`#141416`)**:
    - Floating left vertical pill sliders for **Brush Size** (`1..64 px`) and **Brush Opacity** (`1..100%`).
    - Centered white drawing canvas (`default 131 × 128px`) with 8 perimeter resize handles and hardware-accelerated `Canvas2D` (`com.nexustools.genericui.component.media.Canvas2D`).
  - **Bottom Status Bar (`#1C1C20`)**:
    - Live cursor coordinates (`x, ypx`), selection box dimensions, canvas size badge (`131 × 128px`), fit-to-window (`[Fit]`), zoom percentage selector (`25%`–`800%`), and zoom `- / slider / +` controls.
- **Binary Project Serialization (`WritableByteBuffer` & `ReadableByteBuffer`) & PNG/BMP Export**:
  - `exportCanvasToWritable(...)` and `importCanvasFromReadable(...)` serialize and restore the entire multi-layer project; `ImageLoader` encodes/decodes lossless PNG and BMP snapshots.
- **Cross-Platform Preference Persistence (`getPreferenceStore()`)**:
  - `PaintPreferences` implements `BinarySerializableObject` to persist canvas dimensions, active foreground/background colours, brush size/opacity, zoom level, and layers panel state.
- **`JestElectricRunner` Test Suite**:
  - 7-pillar suite in [`GenericUIPaintJestTest.kt`](src/commonTest/kotlin/com/nexustools/genericui/examples/paint/GenericUIPaintJestTest.kt) covering all 9 tools, 7 brush styles, bounded flood fill, eyedropper, undo/redo pixel diffs, PNG/BMP round-trips, binary project streams, themes, responsive postures, and Android/Web execution.

---

## Project Layout (`1 Class Per .kt File`)

```text
examples/canvas-and-gpu/genericui-paint/
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
├── README.md
└── src/
    ├── commonMain/
    │   ├── kotlin/com/nexustools/genericui/examples/paint/
    │   │   ├── PaintTool.kt                 # 9 Paint tools (SELECTION, PENCIL, FILL_BUCKET, TEXT, ERASER, COLOR_PICKER, MAGNIFIER, BRUSH, SHAPE)
    │   │   ├── PaintBrushStyle.kt           # 7 brush presets (BRUSH, CALLIGRAPHY_PEN, AIRBRUSH, OIL_BRUSH, WATERCOLOR, MARKER, CRAYON)
    │   │   ├── PaintShapeType.kt            # 20 Windows 11 Paint shapes (lines, curves, polygons, arrows, stars, callouts, heart)
    │   │   ├── PaintLayer.kt                # Multi-layer model (id, name, visible, opacity, strokes)
    │   │   ├── PaintStrokeCommand.kt        # Stroke/shape/fill command + binary Writable/ReadableByteBuffer codec
    │   │   ├── PaintPreferences.kt          # BinarySerializableObject workspace settings for getPreferenceStore()
    │   │   ├── GenericUIPaintFragment.kt    # @MainAppFragment (: Fragment) Windows 11 Dark-Mode Paint UI & Canvas2D renderer
    │   │   └── GenericUIPaintApp.kt         # @AppApplication FragmentApplication (TitleBar, MenuBar, Styles, PreferenceStore)
    │   └── resources/
    │       ├── icon.svg
    │       └── styles.scss
    └── commonTest/
        └── kotlin/com/nexustools/genericui/examples/paint/
            └── GenericUIPaintJestTest.kt    # Cross-platform JestElectricRunner test suite (7 tests)
```

---

## Building & Running Across All 10 Backends

From `examples/canvas-and-gpu/genericui-paint`, invoke the root Gradle wrapper (`../../../gradlew`):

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
