# Audio Spectrum Visualizer & Media Codec Inspector (`examples/tools-and-extensions/audio-spectrum-visualizer`)

A multiplatform media and visualization showcase built with `GenericUI`, `:extensions:media:media`, `:extensions:graphics:canvas2d`, `:extensions:graphics:gpu`, and `:extensions:ui:dsl` across all **10 GenericUI backends** (desktop Windows, macOS, Linux GTK, Linux KDE, JVM Swing; terminal Curses; mobile Android, iOS, iPadOS; and Web JS / WasmJS).

---

## Key `GenericUI` Features & Extensions Demonstrated

- **Annotation-Driven Entry Point (`@MainAppFragment` & `@AppApplication`)**: `AudioSpectrumVisualizerFragment` (`@MainAppFragment`) and `AudioSpectrumVisualizerApp` (`@AppApplication` extending `FragmentApplication` with `TitleBar`, `MenuBar`, `setThemeMode(ThemeMode.DARK)`, and `addStyleSheet(Resource.style.styles)`).
- **`getStyle()` & `getBootstrap()` Styling API**: Configures transport toolbar and spectrum canvas inline styles (`style.borderRadius`, `style.cursor = CssCursor.CROSSHAIR`) and updates transport button and subtitle/energy badge Bootstrap states via `bootstrap`.
- **Real-Time FFT Spectrum & `AudioEnergyBands` Telemetry (`AudioPlayer` & `AudioAnalyzer`)**: Synthesizes multi-harmonic test chords (`#btn-synth-chord`), extracts 64-band FFT frequency bins and time-domain waveforms, and drives live Bass (`#badge-bass`), Midrange (`#badge-mid`), Treble (`#badge-treble`), and RMS/Peak Beat (`#badge-rms`) meters.
- **3 Interactive `Canvas2D` Visualizer Modes (`VisualizerDisplayMode`)**:
  - `FFT_SPECTRUM_BARS`: 64-band color-graded logarithmic frequency bars.
  - `OSCILLOSCOPE_WAVEFORM`: Continuous phase-aligned time-domain waveform ribbon.
  - `RADIAL_ENERGY_RINGS`: Concentric Bass, Mid, and Treble pulse rings.
- **WebVTT / SRT Subtitle Cue Synchronization (`WebVttSrtParser`)**: Parses timed `.vtt`/`.srt` subtitle streams and updates `#badge-subtitle-cue` live as transport playback (`#btn-play-pause`, `#btn-seek-forward`, `#btn-reset-transport`) progresses.
- **Hardware & Software Codec Capability Inspector (`MediaCapabilitiesReport`)**: Displays supported `VideoCodec` (`H264`, `HEVC`, `AV1`, `VP9`), `AudioCodec` (`AAC`, `OPUS`, `FLAC`, `MP3`, `EAC3`), and `MediaContainer` capabilities in `#table-media-capabilities`.
- **7-Pillar `JestElectricRunner` Test Suite**: Covers shell/MenuBar lifecycle, `AudioAnalyzer` FFT & silence telemetry, 3 visualizer modes + compact pixel diff, WebVTT/SRT parsing + fake timers, theme/posture transitions, and Android `roboElectricBridge` verification in [`AudioSpectrumVisualizerJestTest.kt`](src/commonTest/kotlin/com/nexustools/genericui/examples/visualizer/AudioSpectrumVisualizerJestTest.kt).

---

## Project Layout (`1 Class Per .kt File`)

```text
examples/tools-and-extensions/audio-spectrum-visualizer/
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
├── README.md
└── src/
    ├── commonMain/
    │   ├── kotlin/com/nexustools/genericui/examples/visualizer/
    │   │   ├── AudioSpectrumVisualizerApp.kt        # @AppApplication FragmentApplication (TitleBar & MenuBar)
    │   │   ├── AudioSpectrumVisualizerFragment.kt   # @MainAppFragment Player + FFT + Canvas2D + Subtitle UI
    │   │   └── VisualizerDisplayMode.kt             # Enum of 2D canvas visualization modes
    │   └── resources/
    │       ├── icon.svg
    │       └── styles.scss
    └── commonTest/
        └── kotlin/com/nexustools/genericui/examples/visualizer/
            └── AudioSpectrumVisualizerJestTest.kt   # Cross-platform 7-pillar JestElectricRunner suite
```

---

## Building & Running Across All 10 Backends

From `examples/tools-and-extensions/audio-spectrum-visualizer`, invoke the root Gradle wrapper (`../../../gradlew`):

| Target Backend | Development Build Command | Production Build Command |
| :--- | :--- | :--- |
| **Windows (`:desktop:windows`)** | `../../../gradlew developmentWindows` | `../../../gradlew productionWindows` |
| **macOS (`:desktop:macos`)** | `../../../gradlew developmentMac` | `../../../gradlew productionMac` |
| **Linux GTK (`:desktop:gtk`)** | `../../../gradlew developmentLinuxGtk` | `../../../gradlew productionLinuxGtk` |
| **Linux KDE (`:desktop:kde`)** | `../../../gradlew developmentLinuxKde` | `../../../gradlew productionLinuxKde` |
| **JVM / Swing (`:desktop:swing`)** | `../../../gradlew developmentSwing` | `../../../gradlew productionSwing` |
| **Terminal Curses (`:desktop:curses`)** | `../../../gradlew developmentCurses` | `../../../gradlew productionCurses` |
| **Android (`:mobile:android`)** | `../../../gradlew developmentAndroid` | `../../../gradlew productionAndroid` |
| **iOS (`:mobile:ios`)** | `../../../gradlew developmentIos` | `../../../gradlew productionIos` |
| **iPadOS (`:mobile:ipados`)** | `../../../gradlew developmentIpados` | `../../../gradlew productionIpados` |
| **Web (`:web` WasmJS + JS + PWA)** | `../../../gradlew developmentWeb` | `../../../gradlew productionWeb` |

---

## Running `JestElectricRunner` Tests

```bash
# Run all host-runnable JestElectricRunner targets
../../../gradlew jestElectricRunner

# Individual backend targets
../../../gradlew jestElectricRunnerSwing
../../../gradlew jestElectricRunnerWindowsX64        # Add -PvisualOnWindows=false for headless Windows
../../../gradlew jestElectricRunnerAndroid           # Runs under internal RoboElectricBootstrapMain (Robolectric 4.18.1 + SDK 37)
../../../gradlew jestElectricRunnerWebJs             # JS-IR bundle in Swing WebView runner
../../../gradlew jestElectricRunnerWebWasmJs         # Kotlin/Wasm bundle in Swing WebView + NJS WasmGC
../../../gradlew jestElectricRunnerWeb               # Runs both WebJs and WebWasmJs

# Policy verification & coverage report
../../../gradlew verifyGenericUiJestOnlyTests
../../../gradlew jestElectricRunnerCoverageReport
```
