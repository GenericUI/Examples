# MDI Component & Live SCSS Stylesheet Showcase (`examples/tools-and-extensions/mdi-component-and-scss-showcase`)

A multiplatform showcase and live theme studio built with `GenericUI`, `:extensions:ui:codeeditor`, `:extensions:ui:dsl`, and `:extensions:graphics:canvas2d` across all **10 GenericUI backends** (`swing`, `windows`, `macos`, `gtk`, `kde`, `curses`, `android`, `ios`, `ipados`, and `web`).

---

## Key `GenericUI` Features & Extensions Demonstrated

- **Annotation-Driven Entry Point & Fragment Hierarchy (`@MainAppFragment`, `@AppFragment`, & `@AppApplication`)**:
  - `MdiComponentAndScssShowcaseFragment` (`@MainAppFragment`) hosts the main 2-tab MDI & SCSS studio.
  - `EmbeddedDockWorkspaceSubFragment` (`@AppFragment` extending `DockWorkspaceFragment`) is embedded inside MDI Window #6 and automatically gets its own generated `EmbeddedDockWorkspaceSubFragmentActivity` on Android.
  - `MdiComponentAndScssShowcaseApp` (`@AppApplication` extending `FragmentApplication`) configures the outer `TitleBar`, `MenuBar`, `ThemeMode.AUTO` (`setThemeMode` / `getThemeMode` / `getResolvedTheme`), and precompiled stylesheet (`addStyleSheet(Resource.style.styles)` / `removeStyleSheet(...)`).
- **Precompiled `.scss` Stylesheets, `getStyle()`, & `getBootstrap()`**:
  - Compiles `src/commonMain/resources/styles.scss` at build time into `StylesPrecompiledStyleSheet` via `styles { compileSass = true; precompileToKotlin = true; generateWebCss = true; globalStyleSheet = "styles.scss" }`.
  - Uses `getStyle()` and `getBootstrap()` to manage inline CSS properties and Bootstrap button/badge states.
- **Multi-Document Interface (`MdiContainer` & `MdiWindow` with `tileWindows` & `autoTileInitialWindows`)**: Interactive desktop workspace (`#showcase-mdi-container`) with non-overlapping initial window tiling, `tileWindows(columns)`, `cascadeWindows()`, minimize, maximize, restore, close, and taskbar strip controls hosting **6 category `MdiWindow`s**:
  1. **HTML Compat & Typography (`#mdi-win-htmlcompat`)**: Semantic HTML5 wrapper components (`Header`, `Footer`, `Main`, `Section`, `Article`, `Aside`, `Div`, `Span`, `H1`..`H6`, `P`, `A`, `Strong`, `B`, `Em`, `I`, `Small`, `Sup`, `Sub`, `Pre`, `Code`, `Blockquote`, `Ul`, `Ol`, `Li`, `Figure`, `Figcaption`, `Details`, `Summary`, `Hr`, `Br`).
  2. **Actions, Buttons & Navigation (`#mdi-win-actions-nav`)**: Standard Bootstrap `<button>` (`Button.htmlTag == "button"`), `IconButton`, `ToggleButton`, `DropdownButton`, `SplitDropdownButton`, `FloatingActionButton`, `ButtonGroup`, `Toolbar`, `MenuBar` (`genericui:menubar`), `Navbar`, `Nav`, `Breadcrumb`, `Pagination`, `Stepper`, and `BottomNavigationBar`.
  3. **Forms, Inputs & Validation (`#mdi-win-forms`)**: `Form`, `Fieldset`, `FormGroup`, `InputGroup`, `TextField`, `PasswordField`, `NumberField`, `SearchField`, `TextArea`, `Select`, `ComboBox`, `CheckBox`, `RadioButton`, `RadioGroup`, `Switch`, `RangeSlider`, `ColorPicker`, `DatePicker`, `TimePicker`, `CompoundUnitInput`, and `FileDropZone`.
  4. **Surfaces, Cards, Tables & Feedback (`#mdi-win-surfaces-feedback`)**: `Card` (`genericui:card`), `CollapsiblePanel`, `Accordion`, `AccordionItem`, `Jumbotron`, `Well`, `ListGroup`, `Table` (with proportional column weights via `setColumnWeights(1.2f, 1.0f)`), `Thead`/`Tbody`/`Tfoot`/`Tr`/`Th`/`Td`, `Alert`, `Banner`, `Toast`, `ProgressBar`, `Spinner`, `SkeletonPlaceholder`, `Popover`, and `Tooltip`.
  5. **Virtualized Data & Layouts (`#mdi-win-lazy-layouts`)**: `ColumnContainer` / `Column`, `FlexBox` (with `FlexWrap.WRAP`), `SplitPane`, `LazyList` (`genericui:lazylist`), `LazyGrid` (`genericui:lazygrid` with `minColumnWidthPx`), and `TreeView` (`genericui:treeview`).
  6. **Dock Workspace Studio Fragment (`#mdi-win-dock-workspace`)**: Hosts `EmbeddedDockWorkspaceSubFragment` (`DockWorkspaceFragment`) with `DockPanel`s, custom `TitleBar`s, `ToolPalette`, `ColorSwatchBox`, `CategorizedTreeView`, central `StudioDocument` tabs, and `SINGLE_WINDOW_MODE` / `MULTI_WINDOW_MODE` toggling inside an MDI window.
- **Scoped Live Rainbow SCSS Stylesheet Editor (`IdeCodeEditor` + `LiveScssStyleEngine`)**:
  - Preloaded with **`ScssThemePreset.RAINBOW_PRISM`** alongside `CYBERPUNK_NEON`, `OCEAN_SLATE`, `EMERALD_STUDIO`, and `SUNSET_WARM`, styling all components inside `genericui:mdicontainer` without affecting the outer `IdeCodeEditor`, top-level `MenuBar`, or outer shell tabs.
  - Includes SCSS syntax highlighting (`$variables`, `@mixin`, `@include`, `genericui:*` tags, hex colors, CSS units, and pseudo-classes), context-aware autocomplete (`ScssLanguageSupport`), and live syntax error squiggles (`CodeDiagnostic`).

---

## Project Layout (`1 Class Per .kt File`)

```text
examples/tools-and-extensions/mdi-component-and-scss-showcase/
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
├── README.md
└── src/
    ├── commonMain/
    │   ├── kotlin/com/nexustools/genericui/examples/mdishowcase/
    │   │   ├── EmbeddedDockWorkspaceSubFragment.kt     # @AppFragment DockWorkspaceFragment hosted in MDI Window #6
    │   │   ├── MdiComponentAndScssShowcaseApp.kt       # @AppApplication FragmentApplication
    │   │   ├── MdiComponentAndScssShowcaseFragment.kt  # @MainAppFragment main 2-tab Fragment (MDI Preview + SCSS Editor)
    │   │   └── ScssThemePreset.kt                      # 5 SCSS theme presets (RAINBOW_PRISM default)
    │   └── resources/
    │       ├── icon.svg
    │       └── styles.scss
    └── commonTest/
        └── kotlin/com/nexustools/genericui/examples/mdishowcase/
            └── MdiComponentAndScssShowcaseJestTest.kt  # 7-pillar JestElectricRunner test suite (8 test cases)
```

---

## Building & Running Across All 10 Backends

From `examples/tools-and-extensions/mdi-component-and-scss-showcase`, invoke the root Gradle wrapper (`../../../gradlew`):

| Target Backend | Development Build Command | Production Build Command |
| :--- | :--- | :--- |
| **Swing (`:desktop:swing`)** | `../../../gradlew developmentSwing` | `../../../gradlew productionSwing` |
| **Windows (`:desktop:windows`)** | `../../../gradlew developmentWindows` | `../../../gradlew productionWindows` |
| **macOS (`:desktop:macos`)** | `../../../gradlew developmentMac` | `../../../gradlew productionMac` |
| **Linux GTK (`:desktop:gtk`)** | `../../../gradlew developmentLinuxGtk` | `../../../gradlew productionLinuxGtk` |
| **Linux KDE (`:desktop:kde`)** | `../../../gradlew developmentLinuxKde` | `../../../gradlew productionLinuxKde` |
| **Terminal Curses (`:curses`)** | `../../../gradlew developmentCurses` | `../../../gradlew productionCurses` |
| **Android (`:mobile:android`)** | `../../../gradlew developmentAndroid` | `../../../gradlew productionAndroid` |
| **iOS (`:mobile:ios`)** | `../../../gradlew developmentIos` | `../../../gradlew productionIos` |
| **iPadOS (`:mobile:ipados`)** | `../../../gradlew developmentIpados` | `../../../gradlew productionIpados` |
| **Web (`:web` WasmJS + JS + PWA)** | `../../../gradlew developmentWeb` | `../../../gradlew productionWeb` |

---

## Running `JestElectricRunner` Tests

All UI, MDI window management, SCSS compilation/diagnostics, theme, pixel-diff, Android (internal `RoboElectricBootstrapMain`), and dual-runtime Web tests run via `jestElectricRunner*` tasks (producing JUnit XML under `build/test-results/`):

```bash
# Run all host-enabled JestElectricRunner suites
../../../gradlew jestElectricRunner

# Desktop JVM (Swing) & Windows Native (pass -PvisualOnWindows=false for headless)
../../../gradlew jestElectricRunnerSwing
../../../gradlew jestElectricRunnerWindowsX64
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
