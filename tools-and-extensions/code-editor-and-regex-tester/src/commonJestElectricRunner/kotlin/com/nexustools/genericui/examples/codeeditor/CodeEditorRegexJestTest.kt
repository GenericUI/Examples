package com.nexustools.genericui.examples.codeeditor

import com.nexustools.genericui.component.system.PreferenceStore
import com.nexustools.genericui.enums.bootstrap.BootstrapType
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.ext.codeeditor.CodeDiagnosticSeverity
import com.nexustools.genericui.ext.codeeditor.CodeEditorTheme
import com.nexustools.genericui.ext.codeeditor.CodeLanguage
import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.style.css.CssCornerRadii
import com.nexustools.genericui.tests.JestElectricRunner
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode

private fun countDifferingPixels(a: ImageBuffer, b: ImageBuffer): Int {
    val len = minOf(a.bytes.size, b.bytes.size)
    var diff = 0
    var i = 0
    while (i + 2 < len) {
        if (a.bytes[i] != b.bytes[i] ||
            a.bytes[i + 1] != b.bytes[i + 1] ||
            a.bytes[i + 2] != b.bytes[i + 2]
        ) {
            diff++
        }
        i += 4
    }
    return diff
}

private fun hasNonUniformPixels(buf: ImageBuffer): Boolean {
    if (buf.bytes.size < 8) return false
    val r0 = buf.bytes[0]
    val g0 = buf.bytes[1]
    val b0 = buf.bytes[2]
    var i = 4
    while (i + 2 < buf.bytes.size) {
        if (buf.bytes[i] != r0 || buf.bytes[i + 1] != g0 || buf.bytes[i + 2] != b0) {
            return true
        }
        i += 4
    }
    return false
}

/**
 * Cross-platform 7-pillar [JestElectricRunner] suite for `code-editor-and-regex-tester`.
 */
@JestSuite
val codeEditorRegexSuite: JestSuiteNode = JestElectricRunner.suite(
    suiteName = "CodeEditor & Regex Playground JestElectric Suite",
    visualOnWindows = false
) {
    describe("Shell, 9 Languages, 4 Themes, Regex Flags g/i/m/s, Diagnostics, Tabs, Persistence & Visual") {

        it("mounts CodeEditorRegexApp with TitleBar, MenuBar actions, styles.scss, and re-mount idempotency") {
            val store = PreferenceStore("CodeEditorRegex_Shell_1").apply { clear() }
            val firstController = launchApp(visualOnWindows = false) { CodeEditorRegexApp(store) }
            val frag = firstController.app.regexFragment

            expect(firstController.app.getThemeMode()).toBe(ThemeMode.DARK)
            expect(frag.hasClass("code-regex-root")).toBe(true)
            expect(frag.topToolbar.hasClass("regex-toolbar")).toBe(true)
            expect(frag.topToolbar.style.borderRadius).toEqual(CssCornerRadii.px(8))
            expect(frag.codeEditor.style.borderRadius).toEqual(CssCornerRadii.px(6))
            expect(firstController.app.mainWindow.getTitleBar()).toBeNotNull()
            expect(firstController.app.mainWindow.getMenuBar()).toBeNotNull()

            expectNode(firstController.findById("ide-code-editor")).toBeVisible()
            expectNode(firstController.findById("badge-active-language")).toHaveText("Kotlin")
            expectNode(firstController.findById("badge-match-count")).toHaveText("2 matches")
            expect(frag.matchCountBadge.bootstrap.type).toBe(BootstrapType.SUCCESS)
            expect(frag.captureGroupsTable.getColumnWeights().size).toBe(4)

            // MenuBar actions switch language, load presets, and save snippets
            firstController.clickMenu("Language", "TypeScript (.ts)")
            expect(frag.codeEditor.language).toBe(CodeLanguage.TYPESCRIPT)
            expectNode(firstController.findById("badge-active-language")).toHaveText("TypeScript")

            firstController.clickMenu("Presets", "CSS Design Tokens & Hex Colors")
            expect(frag.codeEditor.language).toBe(CodeLanguage.CSS)
            expect(frag.lastRegexMatches.size).toBeGreaterThan(2)

            firstController.destroy()

            val secondController = launchApp(visualOnWindows = false) { CodeEditorRegexApp(store) }
            expect(secondController.app.regexFragment.codeEditor.language).toBe(CodeLanguage.KOTLIN)
            expect(secondController.app.regexFragment.lastRegexMatches).toHaveLength(2)
            secondController.destroy()
            store.clear()
        }

        it("switches all 9 CodeLanguage highlighters and all 4 CodeEditorThemes with live token spans") {
            val store = PreferenceStore("CodeEditorRegex_LangThemes_2").apply { clear() }
            val controller = launchFragment { CodeEditorRegexFragment(store) }
            val frag = controller.fragment

            val languageSamples = listOf(
                CodeLanguage.KOTLIN to "fun greet(name: String): Int = 42",
                CodeLanguage.TYPESCRIPT to "export const route: string = '/api/v1';",
                CodeLanguage.JAVASCRIPT to "function sum(a, b) { return a + b; }",
                CodeLanguage.JSON to """{"service":"gateway","port":8080}""",
                CodeLanguage.CSS to ".btn { color: #6366F1; padding: 8px; }",
                CodeLanguage.PYTHON to "def compute(value): return value * 2",
                CodeLanguage.RUST to "pub fn main() { let count: i32 = 10; }",
                CodeLanguage.SQL to "SELECT id, name FROM users WHERE active = 1;",
                CodeLanguage.MARKDOWN to "# Heading\n- **Bold** item with `code`"
            )

            for ((lang, sample) in languageSamples) {
                controller.findById("select-language").performSelectValue(lang.name)
                frag.setBufferText(sample)
                expect(frag.codeEditor.language).toBe(lang)
                expectNode(controller.findById("badge-active-language")).toHaveText(lang.displayName)
                val tokens = frag.codeEditor.tokenizer.tokenizeLine(sample)
                expect(tokens.isNotEmpty()).toBe(true)
                val spans = frag.codeEditor.syntaxDecorator.decorate(0, sample)
                expect(spans.isNotEmpty()).toBe(true)
            }

            // Switch all 4 CodeEditorTheme presets via select-editor-theme
            val themes = listOf(
                "DARK_IDE" to CodeEditorTheme.DARK_IDE,
                "DRACULA" to CodeEditorTheme.DRACULA,
                "MONOKAI" to CodeEditorTheme.MONOKAI,
                "LIGHT_IDE" to CodeEditorTheme.LIGHT_IDE
            )
            for ((themeKey, expectedTheme) in themes) {
                controller.findById("select-editor-theme").performSelectValue(themeKey)
                expect(frag.codeEditor.theme).toEqual(expectedTheme)
                expect(frag.codeEditor.syntaxDecorator.theme).toEqual(expectedTheme)
                expect(frag.codeEditor.gutterColumn.theme).toEqual(expectedTheme)
                expect(frag.codeEditor.minimap.theme).toEqual(expectedTheme)
            }

            controller.destroy()
            store.clear()
        }

        it("evaluates regex flags (g, i, m, s), populates capture groups table, and emits CodeDiagnostic on invalid regex") {
            val store = PreferenceStore("CodeEditorRegex_FlagsDiag_3").apply { clear() }
            val controller = launchFragment { CodeEditorRegexFragment(store) }
            val frag = controller.fragment

            frag.setBufferText(
                """
                ERROR: Disk quota exceeded on node-01
                error: Connection reset on node-02
                START block line1
                line2 END
                """.trimIndent()
            )

            // 1. Multiline (m) + Global (g) + IgnoreCase (i) toggle
            controller.findById("input-regex-pattern").performTypeText("""^(error):\s+(.+)""")
            controller.findById("check-global").performSetChecked(true)
            controller.findById("check-ignore-case").performSetChecked(false)
            controller.findById("check-multiline").performSetChecked(true)
            controller.findById("btn-run-regex").performClick()

            expectNode(controller.findById("badge-match-count")).toHaveText("1 matches")
            expect(frag.lastRegexMatches[0].groups).toEqual(listOf("error", "Connection reset on node-02"))
            expect(frag.captureGroupsTable.rows).toHaveLength(1)
            expect(frag.captureGroupsTable.rows[0].cells[3].text).toContain("Connection reset on node-02")

            // Enable ignoreCase (i) -> matches both ERROR and error
            controller.findById("check-ignore-case").performSetChecked(true)
            controller.findById("btn-run-regex").performClick()
            expectNode(controller.findById("badge-match-count")).toHaveText("2 matches")
            expect(frag.captureGroupsTable.rows).toHaveLength(2)

            // Disable global (g) -> limits to first match only
            controller.findById("check-global").performSetChecked(false)
            controller.findById("btn-run-regex").performClick()
            expectNode(controller.findById("badge-match-count")).toHaveText("1 matches")

            // Disable multiline (m) -> ^ no longer matches line 2 when starting at line 1
            controller.findById("check-ignore-case").performSetChecked(false)
            controller.findById("check-multiline").performSetChecked(false)
            controller.findById("btn-run-regex").performClick()
            expectNode(controller.findById("badge-match-count")).toHaveText("0 matches")

            // 2. DotAll (s) flag across newline
            controller.findById("check-global").performSetChecked(true)
            controller.findById("input-regex-pattern").performTypeText("""START(.*)END""")
            controller.findById("check-dotall").performSetChecked(false)
            controller.findById("btn-run-regex").performClick()
            expectNode(controller.findById("badge-match-count")).toHaveText("0 matches")

            controller.findById("check-dotall").performSetChecked(true)
            controller.findById("btn-run-regex").performClick()
            expectNode(controller.findById("badge-match-count")).toHaveText("1 matches")
            expect(frag.lastRegexMatches[0].groups[0]).toContain("line2")

            // 3. Invalid regex emits typed CodeDiagnostic error without crashing
            controller.findById("input-regex-pattern").performTypeText("""[unclosed(group""")
            controller.findById("btn-run-regex").performClick()
            expect(frag.lastRegexError).toBeNotNull()
            expectNode(controller.findById("badge-match-count")).toHaveText("0 matches")
            expect(frag.matchCountBadge.bootstrap.type).toBe(BootstrapType.DANGER)
            expect(frag.regexStatusLabel.text).toContain("Regex syntax error:")
            val diagnostics = frag.codeEditor.getDiagnostics()
            expect(diagnostics).toHaveLength(1)
            expect(diagnostics[0].severity).toBe(CodeDiagnosticSeverity.ERROR)
            expect(diagnostics[0].code).toBe("REGEX_SYNTAX_ERROR")

            controller.destroy()
            store.clear()
        }

        it("opens, edits, switches, and closes CloseableTab code buffers") {
            val store = PreferenceStore("CodeEditorRegex_Tabs_4").apply { clear() }
            val controller = launchFragment { CodeEditorRegexFragment(store) }
            val frag = controller.fragment

            val initialTabCount = frag.bufferTabContainer.entries.size
            expect(initialTabCount).toBe(CodeSnippetPreset.BUILT_IN_PRESETS.size)

            // Open/create a custom closeable buffer tab
            controller.findById("select-language").performSelectValue(CodeLanguage.JSON.name)
            frag.setBufferText("""{"env":"staging","replicas":3}""")
            controller.findById("input-regex-pattern").performTypeText(""""(\w+)":\s*(\d+)""")
            controller.findById("input-snippet-title").performTypeText("Staging Buffer")
            controller.findById("btn-save-snippet").performClick()

            expect(frag.bufferTabContainer.entries.size).toBe(initialTabCount + 1)
            expect(frag.activeSnippetId).toBe("staging-buffer")

            // Edit active buffer inside the new CloseableTab
            frag.setBufferText(
                """
                {
                  "env": "prod",
                  "replicas": 5,
                  "port": 443
                }
                """.trimIndent()
            )
            expectNode(controller.findById("badge-line-count")).toHaveText("5 lines")
            expectNode(controller.findById("badge-match-count")).toHaveText("2 matches")

            // Switch to built-in tab and back, then close the custom CloseableTab
            expect(frag.loadPresetById("kotlin-functions")).toBeNotNull()
            expect(frag.activeSnippetId).toBe("kotlin-functions")
            expect(frag.closeBufferTab("staging-buffer")).toBe(true)
            expect(frag.bufferTabContainer.entries.size).toBe(initialTabCount)

            controller.destroy()
            store.clear()
        }

        it("saves and reloads custom CodeSnippetPresets via PreferenceStore across restarts") {
            val storeName = "CodeEditorRegex_Persistence_5"
            val store = PreferenceStore(storeName).apply { clear() }

            val controller1 = launchFragment { CodeEditorRegexFragment(store) }
            controller1.findById("select-language").performSelectValue(CodeLanguage.CSS.name)
            controller1.fragment.setBufferText(
                """
                .btn-primary { color: #6366F1; }
                .btn-success { color: #10B981; }
                """.trimIndent()
            )
            controller1.findById("input-regex-pattern")
                .performTypeText("""\.(btn-[a-z]+)\s*\{\s*color:\s*(#[0-9A-F]{6});\s*\}""")
            controller1.findById("input-snippet-title").performTypeText("Custom Button Palette")
            controller1.findById("btn-save-snippet").performClick()

            expectNode(controller1.findById("badge-match-count")).toHaveText("2 matches")
            controller1.destroy()

            val reloadedStore = PreferenceStore(storeName)
            val controller2 = launchFragment { CodeEditorRegexFragment(reloadedStore) }
            val loadedPreset = controller2.fragment.loadPresetById("custom-button-palette")
            expect(loadedPreset).toBeNotNull()
            expect(loadedPreset?.title).toBe("Custom Button Palette")
            expect(loadedPreset?.language).toBe(CodeLanguage.CSS.name)
            expectNode(controller2.findById("badge-active-language")).toHaveText("CSS")
            expectNode(controller2.findById("badge-match-count")).toHaveText("2 matches")
            expect(controller2.fragment.lastRegexMatches[0].groups).toEqual(listOf("btn-primary", "#6366F1"))
            expect(controller2.fragment.lastRegexMatches[1].groups).toEqual(listOf("btn-success", "#10B981"))

            controller2.destroy()
            reloadedStore.clear()
        }

        it("switches themes, responsive postures, compact 160x120 visual diffs, and JestElectricRunner (Android)") {
            val store = PreferenceStore("CodeEditorRegex_Visual_6").apply { clear() }
            val controller = launchApp(visualOnWindows = false) { CodeEditorRegexApp(store) }
            val app = controller.app

            configurePlatformDisplay(widthPx = 1280, heightPx = 800, densityDpi = 160, darkMode = true)
            expect(app.getThemeMode()).toBe(ThemeMode.DARK)
            val darkShot = controller.captureScreenshot(width = 160, height = 120)
            expect(darkShot).toBeNotNull()
            expect(hasNonUniformPixels(darkShot!!)).toBe(true)

            configurePlatformDisplay(widthPx = 390, heightPx = 844, densityDpi = 420, darkMode = false)
            controller.findById("select-editor-theme").performSelectValue("LIGHT_IDE")
            expect(app.getThemeMode()).toBe(ThemeMode.LIGHT)
            val lightShot = controller.captureScreenshot(width = 160, height = 120)
            expect(lightShot).toBeNotNull()
            expect(countDifferingPixels(darkShot, lightShot!!)).toBeGreaterThan(500)

            configurePlatformDisplay(widthPx = 844, heightPx = 390, densityDpi = 420, darkMode = null)
            app.setThemeMode(ThemeMode.AUTO)
            expect(app.getThemeMode()).toBe(ThemeMode.AUTO)

            if (isAndroidRoboElectric) {
                val bridge = roboElectricBridge!!
                bridge.setQualifiers("w390dp-h844dp-port-night")
                bridge.setNightMode(true)
                bridge.setDisplayMetrics(390, 844, 420)
                bridge.idleMainLooper(32L)
                expect(bridge.dumpNativeViewTree().isNotBlank()).toBe(true)
            }

            controller.destroy()
            store.clear()
        }
    }
}
