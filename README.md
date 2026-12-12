# GenericUI Examples

This directory contains **20 standalone Kotlin Multiplatform example applications** built with **GenericUI** (`id("com.nexustools.genericui")`). Each example is organized by category, links against the root `GenericUI` consolidated 95-project architecture via Gradle composite builds (`includeBuild(realBuildDir("../../.."))`), targets all **10 platform backends** (`windows`, `macos`, `gtk`, `kde`, `swing`, `curses`, `android`, `ios`, `ipados`, `web`), and includes comprehensive 7-pillar **`JestElectricRunner`** UI test suites (`@JestSuite` + `JestElectricRunner.suite(...)`, with Android executed via internal `RoboElectricBootstrapMain` on Robolectric `4.18.1` + Android SDK `37`).

For full framework documentation, see the [Root README](../README.md), [Testing Guide](../docs/testing.md), and the [Documentation Index](../docs/README.md).

---

## Single-`commonMain` Architecture Across All 20 Examples

Every example application uses a single shared `src/commonMain/kotlin` source set (`1 class per .kt file`) with annotation-driven fragment discovery (`@MainAppFragment`, `@AppFragment`, and `@AppApplication`) and zero per-backend `*Main` directories or manual `main()` / bootstrap boilerplate:

```text
<example-dir>/
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
├── README.md
└── src/
    ├── commonMain/
    │   ├── kotlin/com/nexustools/genericui/examples/<pkg>/
    │   │   ├── <Example>Fragment.kt     # @MainAppFragment primary UI Fragment
    │   │   ├── <Example>App.kt          # @AppApplication FragmentApplication (TitleBar, MenuBar, Styles)
    │   │   └── ...                      # Domain models & helper @AppFragment classes (1 class per .kt file)
    │   └── resources/
    │       ├── icon.svg                 # Automatically squircle-wrapped on Apple targets unless appleIcon overrides
    │       └── styles.scss
    ├── commonJestElectricRunner/          # Canonical cross-platform JestElectricRunner suites (legacy commonTest bridged when allowLegacyTestSourceSets = true)
    │   └── kotlin/com/nexustools/genericui/examples/<pkg>/
    │       └── <Example>JestTest.kt     # Cross-platform 7-pillar @JestSuite JestElectricRunner.suite(...)
    └── androidJestElectricRunner/         # Optional Android-specific @JestSuite checks (roboElectricBridge + AndroidJestTestScopeExtensions)
        └── kotlin/com/nexustools/genericui/examples/<pkg>/
            └── <Example>AndroidRoboElectricJestTest.kt
```

In `build.gradle.kts`, the `genericui { ... }` DSL configures application metadata (`app { ... }`), window defaults (`window { size(...); minSize(...); aspectRatio(...); alwaysOnTop; icon = ... }`), theme (`theme { ... }`), all 10 backends (`backends { all() }`), categorized extensions (`extensions { dsl(); canvas2d(); engine3d(); ... }`), SASS/CSS compilation (`styles { ... }`), and `JestElectricRunner` testing (`testing { ... }`):

```kotlin
plugins {
    id("com.android.kotlin.multiplatform.library") version "9.5.3"
    id("com.nexustools.genericui")
    id("com.nexustools.knode.jest")
}

genericui {
    app {
        id = "com.nexustools.genericui.examples.platformer2d"
        name = "Skyline Courier 2D"
        version = "1.0.0"
        vendor = "NexusTools"
        description = "2D SVG skeletal platformer powered by GenericUI, :extensions:game:engine2d, Box2D, and Canvas2D."
    }
    window {
        title = "GenericUI — Skyline Courier 2D"
        size(1200, 720)
        aspectRatio(16, 9) // Locked when WindowState.NORMAL && !isFullscreen(); unconstrained when maximized/fullscreen
        icon = "src/commonMain/resources/icon.svg" // Auto rounded-white squircle on macOS, white full-bleed on iOS/iPadOS
    }
    theme {
        mode = "auto"
        primaryColor = "#2563EB"
        secondaryColor = "#64748B"
        accentColor = "#3B82F6"
    }
    backends {
        all() // windows, macos, gtk, kde, swing, curses, android, ios, ipados, web
    }
    extensions {
        engine2d() // Enables :extensions:game:engine2d (+ engine, gamepad, canvas2d, imageprocessing, box2d)
        dsl()      // Enables :extensions:ui:dsl
    }
    sourceSets {
        commonMain {
            implementation("com.nexustools.genericui.extensions.game.engine2d:dsl:0.1.0-SNAPSHOT")
            implementation("com.nexustools.genericui.extensions.game.engine:dsl:0.1.0-SNAPSHOT")
            implementation("com.nexustools.genericui.extensions.graphics.canvas2d:dsl:0.1.0-SNAPSHOT")
            implementation("com.nexustools.genericui.extensions.physics.box2d:dsl:0.1.0-SNAPSHOT")
        }
    }
    testing {
        enabled = true
        visualOnWindows = true
    }
}
```

---

## Example Categories

### Category 1 — Basics, Reactive State, Forms, & Persistence (`basics/` — 3 Examples)

| Example | Directory | Key Features Demonstrated |
| :--- | :--- | :--- |
| **Counter & Theme Switcher** | [`basics/counter-and-theme-switcher`](./basics/counter-and-theme-switcher/README.md) | `@MainAppFragment` (`CounterFragment`), `@AppApplication` (`CounterApp`), `TitleBar`, `MenuBar`, `ThemeMode` (`LIGHT`, `DARK`, `AUTO`), `setThemeMode` / `getThemeMode`, unified `ThemeConfig` & runtime accent `themeColor` switching (`#2563EB`, `#10B981`, `#8B5CF6`), `FlexWrap.WRAP` multi-line wrapping `HStack`s, `getStyle()` & `getBootstrap()`, `Button`, `Badge`, `Select`, `Switch`, `Card`, `addStyleSheet(Resource.style.styles)`, `getPreferenceStore()` (`CounterSettings` with `BinarySerializableObject` & `BinaryObjectCodec`), plus `CounterJestTest` (`commonTest`) & `CounterAndroidRoboElectricJestTest` (`androidHostTest`). |
| **Validated Registration Wizard** | [`basics/validated-registration-wizard`](./basics/validated-registration-wizard/README.md) | `@MainAppFragment` (`RegistrationWizardFragment`), `@AppApplication` (`RegistrationWizardApp`), 3-step validated developer onboarding flow, `getStyle()` & `getBootstrap()`, `TextField`, `PasswordField`, `Select`, `RangeSlider`, `CheckBox`, `ProgressBar`, contextual `Alert`, `Badge`, `getPreferenceStore()` draft persistence (`RegistrationProfile`), plus `RegistrationWizardJestTest` (`commonTest`) & `RegistrationWizardAndroidRoboElectricJestTest` (`androidHostTest`). |
| **Markdown Notes & Preferences** | [`basics/markdown-notes-and-preferences`](./basics/markdown-notes-and-preferences/README.md) | `@MainAppFragment` (`NotesFragment`), `@AppApplication` (`NotesApp`), two-pane `SplitPane`, `ListGroup` / `ListGroupItem`, `SearchField`, `TextField`, `TextArea`, `CheckBox`, live `MarkdownView` preview, `getStyle()` & `getBootstrap()`, `getPreferenceStore()` (`put` / `get` with `NoteItem` and `PreferenceChangeListener`), native `.md` import/export via `Dialogs.openFile` & `Dialogs.saveFile`, plus `NotesJestTest` (`commonTest`) & `NotesAndroidRoboElectricJestTest` (`androidHostTest`). |

---

### Category 2 — Virtualized Data, Adaptive Responsive Shells, & Dockable Workspaces (`layouts-and-data/` — 3 Examples)

| Example | Directory | Key Features Demonstrated |
| :--- | :--- | :--- |
| **Virtualized Data Explorer** | [`layouts-and-data/virtualized-data-explorer`](./layouts-and-data/virtualized-data-explorer/README.md) | `@MainAppFragment` (`VirtualizedDataExplorerFragment`), `:extensions:ui:dsl` (`dsl()`), 10,000-row dataset (`DatasetRecord`) across `LazyList`, `LazyGrid` (with responsive `minColumnWidthPx = 280` auto-fit column sizing), and `TreeView` (`ExplorerViewMode`), true `[firstVisibleIndex .. lastVisibleIndex]` viewport virtualization (`LazyViewportWindow`), live `onLoadItem` / `onUnloadItem` recycling counters, `FlexWrap.WRAP` toolbar controls, `getStyle()` & `getBootstrap()`, and search/category filtering (`VirtualizedDataExplorerJestTest`). |
| **Adaptive Media Catalog** | [`layouts-and-data/adaptive-media-catalog`](./layouts-and-data/adaptive-media-catalog/README.md) | `@MainAppFragment` (`AdaptiveMediaCatalogFragment : HybridColumnFragment`), `:extensions:ui:dsl` (`dsl()`), `window { aspectRatio(16, 9) }`, responsive 3-posture layout adaptation (`HybridLayoutMode.COLUMNS` at `1280x800`, `HybridLayoutMode.FULLSCREEN` at `800x390`, `HybridLayoutMode.SINGLE` tabs at `390x844`), `WindowConfiguration`, `TabContainer` (`Channels`, `Queue`, `Details`), `bootstrap { ... }` & `style { ... }`, and live transport/queue controls (`CatalogChannelItem`, `AdaptiveMediaCatalogJestTest`). |
| **Dock Workspace Studio** | [`layouts-and-data/dock-workspace-studio`](./layouts-and-data/dock-workspace-studio/README.md) | `@MainAppFragment` (`DockWorkspaceStudioFragment : OverlayDockWorkspaceFragment`), `:extensions:ui:dsl` (`dsl()`), `LEFT` Toolbox, `RIGHT` Properties Inspector, and `BOTTOM` Studio Console `DockPanel`s with custom `TitleBar`s and `DockHeaderAction`s, `FLOATING` HUD overlay panel, central `TabContainer` with closable `StudioDocument` tabs, `FlexWrap.WRAP` header toolbars, `bootstrap { ... }` & `style { ... }`, and `StudioWindowMode` (`SINGLE_WINDOW_MODE` vs. `MULTI_WINDOW_MODE`) switching (`DockWorkspaceStudioJestTest`). |

---

### Category 3 — 2D Vector Canvas, Raster Paint, GPU Shader Filters, & Physics Simulation (`canvas-and-gpu/` — 4 Examples)

| Example | Directory | Key Features Demonstrated |
| :--- | :--- | :--- |
| **Canvas2D Vector Sketchpad** | [`canvas-and-gpu/canvas2d-vector-sketchpad`](./canvas-and-gpu/canvas2d-vector-sketchpad/README.md) | `@MainAppFragment` (`SketchpadFragment`), `:extensions:graphics:canvas2d` (`canvas2d()`, `Canvas2D`, `CurveEditor`, `com.nexustools.genericui.extensions.graphics.canvas2d:dsl`) & `:extensions:ui:dsl` (`dsl()`), custom SVG tool cursors (`CssCustomCursor.fromSvg(...)` & `getStyle().setCursor(...)`), `getBootstrap()`, interactive 2D vector drawing (`FREEHAND`, `RECTANGLE`, `ELLIPSE`, `LINE`, `BEZIER_CURVE`), cubic-Bezier stroke taper modulation, `ColorPicker`, `RangeSlider`, undo/redo `SketchVectorCommand` stack, VBlank frame telemetry, and PNG export (`Dialogs.saveFile`, `SketchpadJestTest`). |
| **GPU Image Filter Lab** | [`canvas-and-gpu/gpu-image-filter-lab`](./canvas-and-gpu/gpu-image-filter-lab/README.md) | `@MainAppFragment` (`GpuImageFilterLabFragment`), `window { aspectRatio(16, 10) }`, `:extensions:graphics:gpu` (`gpu()`), `:extensions:graphics:imageprocessing` (`imageProcessing()`), `:extensions:graphics:canvas2d` (`canvas2d()` + `:dsl`), & `:extensions:ui:dsl` (`dsl()`) (`GpuImageProcessor`, `BrightnessContrastFilter`, `HueSaturationLightnessFilter`, `GaussianBlurFilter`, `VignetteFilter`, `ImageHistogramResult`), one-click presets (`Vivid`, `Noir`, `Warm Cinema`, `Default`), and live 256-bin luminance & RGB histogram rendering (`GpuImageFilterLabJestTest`). |
| **Box2D Physics Playground** | [`canvas-and-gpu/box2d-physics-playground`](./canvas-and-gpu/box2d-physics-playground/README.md) | `@MainAppFragment` (`Box2DPhysicsPlaygroundFragment`), `window { aspectRatio(16, 10) }`, `:extensions:physics:box2d` (`box2d()` + `com.nexustools.genericui.extensions.physics.box2d:dsl`), `:extensions:graphics:canvas2d` (`canvas2d()` + `:dsl`), & `:extensions:ui:dsl` (`dsl()`) (`World2D`, `Body2D`, `BodyDef2D`, `BodyType2D`, `PolygonShape2D`, `CircleShape2D`, `RevoluteJoint2D`, `Box2DDebugDrawer`), scene presets (`PYRAMID_STACK`, `PENDULUM_CRADLE`, `BOUNCY_CASCADE`), interactive dynamic box/circle spawning, and live gravity control (`Box2DPhysicsPlaygroundJestTest`). |
| **GenericUIPaint (MS Paint Clone)** | [`canvas-and-gpu/genericui-paint`](./canvas-and-gpu/genericui-paint/README.md) | `@MainAppFragment` (`GenericUIPaintFragment : Fragment`), `@AppApplication` (`GenericUIPaintApp`), `:extensions:graphics:canvas2d` (`canvas2d()` + `:dsl`), `:extensions:graphics:imageprocessing` (`imageProcessing()`), & `:extensions:ui:dsl` (`dsl()`), Windows 11 Dark-Mode Paint raster canvas editor with multi-layer management (`PaintLayer`), 9 tools (Selection, Pencil, Fill Bucket, Text, Eraser, Color Eyedropper, Magnifier, Brush with 7 `PaintBrushStyle`s, 20 `PaintShapeType`s), `StyledButton` primary/secondary color swatch palette, zoom (`25%`–`800%`), undo/redo `PaintStrokeCommand` history, binary project streams (`WritableByteBuffer`/`ReadableByteBuffer`), and PNG/BMP import/export (`GenericUIPaintJestTest`). |

---

### Category 4 — Developer Tools, Code Editors, Web Browser, Rich Text Pad, MDI & Live SCSS, Serialization, Media, & Remote UI (`tools-and-extensions/` — 7 Examples)

| Example | Directory | Key Features Demonstrated |
| :--- | :--- | :--- |
| **BSON / JSON / Binary Plist Visual Editor** | [`tools-and-extensions/bson-json-plist-editor`](./tools-and-extensions/bson-json-plist-editor/README.md) | `@MainAppFragment` (`DataEditorFragment`), `@AppApplication` (`DataEditorApp`), purely visual 4-column hierarchical `LazyGridTree` editor supporting all 12 `DataNodeValueType`s (`OBJECT`, `MAP`, `ARRAY`, `STRING`, `BYTE`..`DOUBLE`, `BOOLEAN`, `NULL`), `getStyle()` & `getBootstrap()`, multi-tab `TabContainer`, lossless conversion and live byte-size comparison across JSON (`.json`), `BinaryJson` / BSON (`.bson`), and Apple `BinaryPlist` (`bplist00` `.plist`) using `ReadableByteBuffer` & `WritableByteBuffer`, and `getPreferenceStore()` (`DataEditorJestTest`). |
| **Code Editor & Regex Tester** | [`tools-and-extensions/code-editor-and-regex-tester`](./tools-and-extensions/code-editor-and-regex-tester/README.md) | `@MainAppFragment` (`CodeEditorRegexFragment`), `:extensions:ui:codeeditor` (`codeEditor()`, `IdeCodeEditor`, 9 `CodeLanguage` syntax highlighters, 4 `CodeEditorTheme`s, inline `CodeDiagnostic` match highlights) & `:extensions:ui:dsl` (`dsl()`), live Regular Expression pattern & flags evaluation (`RegexMatchRecord`), capture-group `Table` with proportional `setColumnWeights(0.7f, 1.3f, 1.0f, 3.0f)`, multi-buffer `TabContainer` (`CloseableTab`), and `getPreferenceStore()` snippet library (`CodeSnippetPreset`, `CodeEditorRegexJestTest`). |
| **Audio Spectrum Visualizer** | [`tools-and-extensions/audio-spectrum-visualizer`](./tools-and-extensions/audio-spectrum-visualizer/README.md) | `@MainAppFragment` (`AudioSpectrumVisualizerFragment`), `window { aspectRatio(16, 9) }`, `:extensions:media:media` (`media()`), `:extensions:graphics:canvas2d` (`canvas2d()`), `:extensions:graphics:gpu` (`gpu()`), & `:extensions:ui:dsl` (`dsl()`) (`AudioPlayer`, `AudioAnalyzer`, `AudioEnergyBands`, `WebVttSrtParser`, `MediaCapabilitiesReport`), 3 real-time `Canvas2D` visualizer modes (`FFT_SPECTRUM_BARS`, `OSCILLOSCOPE_WAVEFORM`, `RADIAL_ENERGY_RINGS`), synchronized subtitle cues, and platform codec capability inspector `Table` with proportional `setColumnWeights(1.6f, 1.0f, 2.4f, 0.9f)` (`AudioSpectrumVisualizerJestTest`). |
| **MDI Component & Live SCSS Showcase** | [`tools-and-extensions/mdi-component-and-scss-showcase`](./tools-and-extensions/mdi-component-and-scss-showcase/README.md) | `@MainAppFragment` (`MdiComponentAndScssShowcaseFragment`), `@AppFragment` (`EmbeddedDockWorkspaceSubFragment`), `:extensions:ui:dsl` (`dsl()`), `:extensions:ui:codeeditor` (`codeEditor()`), `:extensions:graphics:canvas2d` (`canvas2d()`), precompiled `.scss` (`styles { compileSass = true; precompileToKotlin = true; globalStyleSheet = "styles.scss" }`), `IApplication.addStyleSheet` / `removeStyleSheet`, `ThemeMode.AUTO` / `DARK` / `LIGHT` (`setThemeMode`), `MdiContainer` (`tileWindows(columns = 2)` & `autoTileInitialWindows = true`), every major GenericUI component & `com.nexustools.genericui.component.htmlcompat` tag, `Table.setColumnWeights`, embedded `DockWorkspaceFragment`, and `IdeCodeEditor` (`CodeLanguage.SCSS`) + `LiveScssStyleEngine` preloaded with scoped `ScssThemePreset.RAINBOW_PRISM` (`MdiComponentAndScssShowcaseJestTest`). |
| **GenericUIPad (Notepad & WordPad Clone)** | [`tools-and-extensions/genericui-pad`](./tools-and-extensions/genericui-pad/README.md) | `@MainAppFragment` (`GenericUIPadFragment : TabbedFragment`), `@AppFragment` (`PadDocumentTabFragment`), multi-tab `TabbedFragment` rich-text WordPad & plain-text/code Notepad editor with formatting bar (heading, list, bold, italic, underline, strikethrough, link, table), live spell-check findings, `MarkdownView` preview, word/line/character/encoding status bar, find & replace, `getPreferenceStore()` session settings, `.txt`/`.md` stream open/save via `WritableByteBuffer`/`ReadableByteBuffer` (`GenericUIPadJestTest`). |
| **GenericUIBrowser (Multi-Tab Web Browser)** | [`tools-and-extensions/genericui-browser`](./tools-and-extensions/genericui-browser/README.md) | `@MainAppFragment` (`GenericUIBrowserFragment : TabbedFragment`), `@AppFragment` (`BrowserTabPageFragment`), `:extensions:ui:webview` (`webView()`, `WebView`), `:extensions:ui:webviewdevtools` (`WebViewDevToolsHost`), `:extensions:ui:wysiwyg` (`WysiwygField` pill omnibox with `ChromiumUrlSyntaxStyler`), & `:extensions:ui:dsl` (`dsl()`), multi-tab Chromium-style browser (`DESKTOP_BROWSER_TABS` & compact mobile `MOBILE_SWITCHER_PILL` `[N]` badge + tab switcher overlay), `BrowserSiteInfoPopover`, per-tab `FragmentHostSystem` navigation (`maxHistoryPerTab = 50`), bookmarks bar, history drawer, and `getPreferenceStore()` persistence (`GenericUIBrowserJestTest`). |
| **Remote UI Showcase** | [`tools-and-extensions/remote-ui-showcase`](./tools-and-extensions/remote-ui-showcase/README.md) | `@MainAppFragment` (`RemoteShowcaseHostFragment`), `@AppApplication` (`RemoteShowcaseApp`), `:extensions:ui:remote` (`remote()` + `canvas2d:remote`, `canvas3d:remote`, `svg:remote`, `media:remote`), component-level remote UI projection over TCP/TLS/IPC/WebSocket/In-Memory loopback (`RemoteUiServer`, `RemoteUiClient`, `RemoteConnectFragment` -> `RemoteFragment`) with `TitleCapabilities` chrome relay, bidirectional state patches, and token/malformed-packet resilience (`RemoteUiShowcaseJestTest`). |

---

### Category 5 — Cross-Platform 2D, 3D, & Pure-UI Games (`games/` — 3 Examples)

| Example | Directory | Key Features Demonstrated |
| :--- | :--- | :--- |
| **Abyssal Crypt (UI Dungeon Crawler)** | [`games/ui-dungeon-crawler`](./games/ui-dungeon-crawler/README.md) | `@MainAppFragment` (`DungeonCrawlerFragment`), `@AppApplication` (`DungeonCrawlerApp`), `window { aspectRatio(16, 10) }`, `:extensions:game:engine` (`engine()` + `com.nexustools.genericui.extensions.game.engine:dsl`), `:extensions:game:gamepad` (`gamepad()`), & `:extensions:ui:dsl` (`dsl()`). Turn-based `11×9` dungeon roguelike driven by `GameScene`, `UiStageHost`, `GameLoopScheduler`, and background `Skeleton2D` heraldry (`HumanoidSkeleton2DFactory`), featuring dynamic `GamepadFrameSnapshot.resolveButtonLabel(...)` glyphs across Xbox/DualSense/Switch Pro, vendor-specific feedback (DualSense adaptive triggers & health-reactive lightbar RGB, Switch Pro `SwitchHdRumbleCommand` & home/player LED patterns, `XboxImpulseRumbleCommand`), six-axis gyro aim toggle, and live switching between built-in `DefaultSpatialGamepadUiNavigationStrategy` and custom `DungeonFocusNavigationStrategy` (`DungeonCrawlerJestTest`). |
| **Skyline Courier 2D (SVG Skeletal Platformer)** | [`games/svg-skeletal-platformer-2d`](./games/svg-skeletal-platformer-2d/README.md) | `@MainAppFragment` (`PlatformerFragment`), `@AppApplication` (`PlatformerApp`), `window { aspectRatio(16, 9) }`, `:extensions:game:engine2d` (`engine2d()`, enabling `engine`, `canvas2d`, `imageprocessing`, `box2d`, `gamepad`) + `:dsl` dependencies (`engine2d:dsl`, `engine:dsl`, `canvas2d:dsl`, `box2d:dsl`) & `:extensions:ui:dsl` (`dsl()`). Articulated 11-bone `Skeleton2D` (`PlatformerRigFactory`) built with vector `SvgPathPrimitive`/`SvgPolygonPrimitive` parts (and standalone `hero-rig.svg`), blended `Idle`/`Run`/`Jump`/`Dash` `SkeletalAnimationClip2D` clips, real-time `TwoBoneIkSolver2D.applyToBones(...)` arm aiming from Right Stick / 6-axis gyro, `PhysicsWorld2DSubsystem` (`Box2D` 60 Hz `FixedStepAccumulator`), 2 parallax `Tilemap2DModule` skyline layers, `ParticleEmitter2DModule`, `Camera2DModule`, and `GamepadUiNavigator` pause modal (`PlatformerJestTest`). |
| **Vanguard Arena 3D (Skeletal Combat & Box3D)** | [`games/skeletal-arena-3d`](./games/skeletal-arena-3d/README.md) | `@MainAppFragment` (`ArenaFragment`), `@AppApplication` (`ArenaApp`), `window { aspectRatio(16, 9) }`, `:extensions:game:engine3d` (`engine3d()`, enabling `engine`, `canvas3d`, `threejs`, `box3d`, `gamepad`) + `:dsl` dependencies (`engine3d:dsl`, `engine:dsl`, `threejs:dsl`) & `:extensions:ui:dsl` (`dsl()`). 3D third-person / orbital combat arena featuring 15-bone rigged `ProceduralHumanoidRig3D` + `SkeletalModel3DModule` (`walk`/`run`/`attack` Three.js `AnimationClip` tracks + `animateBoneLambda` torso breathing and live VBlank arm/head aim overrides), `CharacterController3DModule`, dynamic `SphereGeometry` projectiles, `World3D.raycastClosest(...)` sightlines, live switching between `FollowCamera3DModule` and `OrbitCamera3DModule`, directional/point lighting, DualSense/Switch Pro/Xbox triggers & haptics + 6-axis gyro aim, and `GamepadUiNavigator` pause modal (`ArenaJestTest`). |

---

## Running & Testing Examples

Navigate into any example directory and invoke the root Gradle wrapper (`../../../gradlew`):

```bash
cd examples/tools-and-extensions/mdi-component-and-scss-showcase

# Print resolved GenericUI backends, extensions, and style pipeline configuration
../../../gradlew printGenericUiConfig

# Run all host-enabled JestElectricRunner suites (produces JUnit XML under build/test-results/)
../../../gradlew jestElectricRunner

# Run automated JestElectricRunner tests per platform
../../../gradlew jestElectricRunnerSwing                            # Desktop JVM / Swing
../../../gradlew jestElectricRunnerWindowsX64                       # Windows native (-PvisualOnWindows=false for headless)
../../../gradlew jestElectricRunnerMacosArm64                       # Native macOS AppKit (Accessory dock isolation)
../../../gradlew jestElectricRunnerLinuxGtk                         # Native Linux GTK4
../../../gradlew jestElectricRunnerLinuxKde                         # Native Linux KDE
../../../gradlew jestElectricRunnerLinux                            # Both Linux GTK4 & KDE
../../../gradlew jestElectricRunnerCursesJvm                        # Terminal Curses UI (JVM)
../../../gradlew jestElectricRunnerAndroid                          # Android Robolectric 4.18.1 + SDK 37 (internal RoboElectricBootstrapMain)
../../../gradlew jestElectricRunnerIos                              # iOS simulator/device suite
../../../gradlew jestElectricRunnerIpados                           # iPadOS simulator/device suite
../../../gradlew jestElectricRunnerWebJs                            # Web JS-IR suite via :tests:web-runner
../../../gradlew jestElectricRunnerWebWasmJs                        # Web WasmJS suite via :tests:web-runner (NJS WasmGC)
../../../gradlew jestElectricRunnerWeb                              # Both WebJs and WebWasmJs

# Policy verification & JaCoCo (0.8.16) / V8-CDP LCOV coverage report
../../../gradlew verifyGenericUiJestOnlyTests
../../../gradlew jestElectricRunnerCoverageReport -PkjestCoverage=true
../../../gradlew jestElectricRunner jestElectricRunnerCoverageReportMerged -PkjestCoverage=true

# Build and launch for all 10 GenericUI targets (Development / Production)
../../../gradlew developmentSwing
../../../gradlew developmentWindows
../../../gradlew developmentMac
../../../gradlew developmentLinuxGtk
../../../gradlew developmentLinuxKde
../../../gradlew developmentCurses
../../../gradlew developmentAndroid
../../../gradlew developmentIos
../../../gradlew developmentIpados
../../../gradlew developmentWeb
```

### Headed Linux (GTK4 / KDE) Display under OrbStack on macOS

For Linux containers running under **OrbStack on macOS**, forward live GTK4 and KDE windows directly to **XQuartz** on your macOS desktop (ensuring *"Allow connections from network clients"* is enabled in XQuartz Preferences):

```bash
export DISPLAY=host.orb.internal:0
../../../gradlew developmentLinuxGtk   # or jestElectricRunnerLinuxGtk / developmentLinuxKde / jestElectricRunnerLinuxKde
```

See [Cross-Platform UI Testing (`docs/testing.md`)](../docs/testing.md) for full runner setup details.
