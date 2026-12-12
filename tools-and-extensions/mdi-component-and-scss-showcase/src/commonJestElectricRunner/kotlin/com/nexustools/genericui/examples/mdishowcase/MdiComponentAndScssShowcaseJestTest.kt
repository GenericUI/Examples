package com.nexustools.genericui.examples.mdishowcase

import com.nexustools.genericui.component.content.Table
import com.nexustools.genericui.component.shell.MdiWindowState
import com.nexustools.genericui.component.typography.Label
import com.nexustools.genericui.core.AbstractComponent
import com.nexustools.genericui.core.GenericUI
import com.nexustools.genericui.enums.bootstrap.BootstrapType
import com.nexustools.genericui.enums.dock.StudioWindowMode
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.examples.mdishowcase.res.Resource
import com.nexustools.genericui.ext.codeeditor.CodeLanguage
import com.nexustools.genericui.ext.codeeditor.CursorPosition
import com.nexustools.genericui.ext.codeeditor.ScssLanguageSupport
import com.nexustools.genericui.ext.codeeditor.SyntaxTokenType
import com.nexustools.genericui.ext.codeeditor.SyntaxTokenizer
import com.nexustools.genericui.geometry.Rect
import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.style.css.ComputedStyle
import com.nexustools.genericui.style.css.CssCornerRadii
import com.nexustools.genericui.style.css.CssLength
import com.nexustools.genericui.tests.JestElectricRunner
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import kotlinx.coroutines.delay

private fun resolveEffectiveComputedStyle(
    frag: MdiComponentAndScssShowcaseFragment,
    component: AbstractComponent
): ComputedStyle? {
    val engineEnabled = (component.resolveActiveFactory() ?: GenericUI.activeFactory)?.isStyleSheetEngineEnabled != false
    return if (engineEnabled) {
        component.computedStyle
    } else {
        frag.liveScssEngine.currentStyleSheet.resolveStyleForComponent(component)
    }
}

private fun countDifferingPixelsMdi(a: ImageBuffer, b: ImageBuffer): Int {
    val w = minOf(a.width, b.width)
    val h = minOf(a.height, b.height)
    var diffs = 0
    for (y in 0 until h) {
        for (x in 0 until w) {
            if (a.getPixel(x, y) != b.getPixel(x, y)) {
                diffs += 1
            }
        }
    }
    return diffs
}

/**
 * Cross-platform [JestElectricRunner] 7-pillar BDD & Robolectric UI test suite for
 * `mdi-component-and-scss-showcase`.
 */
@JestSuite
val mdiComponentAndScssShowcaseSuite: JestSuiteNode = JestElectricRunner.suite(
    suiteName = "MDI Component & Live SCSS Showcase 7-Pillar Suite",
    visualOnWindows = false
) {
    describe("MDI Component & Live SCSS Stylesheet Showcase") {

        it("mounts shell chrome, MenuBar actions, 2 main tabs, 6 MdiWindows, and scoped Rainbow Prism SCSS") {
            val appController = launchApp(visualOnWindows = false) { MdiComponentAndScssShowcaseApp() }
            val app = appController.app
            val frag = app.showcaseFragment

            expect(app.mainWindow.getTitleBar()).toBeNotNull()
            expect(app.mainWindow.getMenuBar()).toBeNotNull()
            expect(frag.mainTabContainer.tabs).toHaveLength(2)
            expect(frag.mdiContainer.windows).toHaveLength(6)
            expectNode(appController.findById("badge-active-main-tab")).toHaveText("Preview (MDI Showcase)")

            val windowIds = frag.mdiContainer.windows.map { it.windowId }
            expect(windowIds).toEqual(
                listOf(
                    "mdi-win-htmlcompat",
                    "mdi-win-actions-nav",
                    "mdi-win-forms",
                    "mdi-win-surfaces-feedback",
                    "mdi-win-lazy-layouts",
                    "mdi-win-dock-workspace"
                )
            )

            // Preloaded RAINBOW_PRISM applies strictly inside MdiContainer
            expect(frag.activePreset).toBe(ScssThemePreset.RAINBOW_PRISM)
            expect(frag.scssEditor.getText().contains("\$rainbow-red: #ff2a6d;")).toBe(true)
            expect(frag.scssEditor.getText().contains("genericui:mdicontainer")).toBe(true)
            expect(frag.liveScssEngine.compiledCss.contains("#ff2a6d")).toBe(true)
            expectNode(appController.findById("badge-scss-error-count")).toHaveText("0 errors")

            expect(resolveEffectiveComputedStyle(frag, frag.compatH1)?.textColor).toEqual(RgbaColor.fromHex("#ff2a6d"))
            expect(resolveEffectiveComputedStyle(frag, frag.compatH2)?.textColor).toEqual(RgbaColor.fromHex("#ff7b00"))
            expect(resolveEffectiveComputedStyle(frag, frag.compatH3)?.textColor).toEqual(RgbaColor.fromHex("#ffd000"))
            expect(resolveEffectiveComputedStyle(frag, frag.compatH4)?.textColor).toEqual(RgbaColor.fromHex("#00e676"))
            expect(resolveEffectiveComputedStyle(frag, frag.compatH5)?.textColor).toEqual(RgbaColor.fromHex("#00d2ff"))
            expect(resolveEffectiveComputedStyle(frag, frag.compatH6)?.textColor).toEqual(RgbaColor.fromHex("#9d4edd"))
            expect(resolveEffectiveComputedStyle(frag, frag.htmlCompatWindow)?.backgroundColor).toEqual(RgbaColor.fromHex("#12172e"))
            expect(resolveEffectiveComputedStyle(frag, frag.htmlCompatWindow)?.borderColor).toEqual(RgbaColor.fromHex("#00d2ff"))
            expect(resolveEffectiveComputedStyle(frag, frag.demoPrimaryButton)?.backgroundColor).toEqual(RgbaColor.fromHex("#ff2a6d"))
            expect(resolveEffectiveComputedStyle(frag, frag.demoPrimaryButton)?.backgroundImage?.gradient).toBeNotNull()
            expect(resolveEffectiveComputedStyle(frag, frag.demoCard)?.borderColor).toEqual(RgbaColor.fromHex("#00e676"))
            expect(resolveEffectiveComputedStyle(frag, frag.demoCard)?.borderRadius).toEqual(CssCornerRadii.px(14))
            expect(resolveEffectiveComputedStyle(frag, frag.demoMenuBar)?.backgroundImage?.gradient).toBeNotNull()

            // Outer IDE editor, outer MenuBar, and outer buttons remain unstyled by MDI SCSS
            expect(resolveEffectiveComputedStyle(frag, frag.scssEditor)?.backgroundImage?.gradient).toBeNull()
            expect(resolveEffectiveComputedStyle(frag, frag.outerMenuBar)?.backgroundImage?.gradient).toBeNull()
            expect(resolveEffectiveComputedStyle(frag, frag.outerMenuBar)?.backgroundColor).toBeNull()
            expect(resolveEffectiveComputedStyle(frag, frag.switchPreviewTabButton)?.backgroundImage?.gradient).toBeNull()

            // Outer MenuBar dispatch switches presets & resets cleanly
            appController.clickMenu("SCSS Presets", "Ocean Slate")
            expect(frag.activePreset).toBe(ScssThemePreset.OCEAN_SLATE)
            expect(resolveEffectiveComputedStyle(frag, frag.compatH1)?.textColor).toEqual(RgbaColor.fromHex("#38bdf8"))

            appController.clickMenu("File", "Reset to Rainbow Prism")
            expect(frag.activePreset).toBe(ScssThemePreset.RAINBOW_PRISM)
            expect(resolveEffectiveComputedStyle(frag, frag.compatH1)?.textColor).toEqual(RgbaColor.fromHex("#ff2a6d"))

            appController.clickMenu("MDI Windows", "Cascade Windows")
            expect(frag.actionsNavWindow.windowBounds.x).toBeGreaterThan(frag.htmlCompatWindow.windowBounds.x)
            appController.clickMenu("MDI Windows", "Tile Grid")

            // Teardown & re-mount idempotency
            appController.destroy()
            delay(25L)
            val relaunched = launchApp(visualOnWindows = false) { MdiComponentAndScssShowcaseApp() }
            expect(relaunched.app.showcaseFragment.mdiContainer.windows).toHaveLength(6)
            relaunched.destroy()
        }

        it("verifies widget sections (htmlcompat, forms, weighted tables, lazy containers) and EmbeddedDockWorkspaceSubFragment") {
            val controller = launchFragment { MdiComponentAndScssShowcaseFragment() }
            val frag = controller.fragment

            // htmlcompat & genericui:* tags
            expect(frag.compatHeader.htmlTag).toBe("header")
            expect(frag.compatH1.htmlTag).toBe("h1")
            expect(frag.compatH2.htmlTag).toBe("h2")
            expect(frag.compatH3.htmlTag).toBe("h3")
            expect(frag.compatH4.htmlTag).toBe("h4")
            expect(frag.compatH5.htmlTag).toBe("h5")
            expect(frag.compatH6.htmlTag).toBe("h6")
            expect(frag.compatDiv.htmlTag).toBe("div")
            expect(frag.compatSpan.htmlTag).toBe("span")
            expect(frag.compatP.htmlTag).toBe("p")
            expect(frag.demoPrimaryButton.htmlTag).toBe("button")
            expect(frag.mdiContainer.htmlTag).toBe("genericui:mdicontainer")
            expect(frag.htmlCompatWindow.htmlTag).toBe("genericui:mdiwindow")
            expect(frag.demoMenuBar.htmlTag).toBe("genericui:menubar")
            expect(frag.demoCard.htmlTag).toBe("genericui:card")
            expect(frag.demoAlert.htmlTag).toBe("genericui:alert")
            expect(frag.demoProgressBar.htmlTag).toBe("genericui:progressbar")
            expect(frag.demoLazyList.htmlTag).toBe("genericui:lazylist")
            expect(frag.demoLazyGrid.htmlTag).toBe("genericui:lazygrid")
            expect(frag.demoTreeView.htmlTag).toBe("genericui:treeview")

            // Interactive form controls inside Window 3
            controller.findById("demo-text-field").performTypeText("Updated Showcase Input")
            expect(frag.demoTextField.value).toBe("Updated Showcase Input")
            controller.findById("demo-select").performSelectValue("opt-cyberpunk")
            expect(frag.demoSelect.selectedValue).toBe("opt-cyberpunk")
            controller.findById("demo-checkbox").performSetChecked(false)
            expect(frag.demoCheckBox.isChecked).toBe(false)
            controller.findById("demo-switch").performSetChecked(false)
            expect(frag.demoSwitch.isChecked).toBe(false)
            expect(frag.demoSlider.value).toBe(25.0)
            expect(frag.demoSlider.upperValue).toBe(85.0)

            // Weighted Table & feedback widgets in Window 4
            val tables = controller.findAllComponents().filterIsInstance<Table>()
            expect(tables.isNotEmpty()).toBe(true)
            val weights = tables.first().getColumnWeights()
            expect(weights.size).toBe(2)
            expect(weights[0]).toBeCloseTo(1.2f, 4)
            expect(weights[1]).toBeCloseTo(1.0f, 4)
            expect(frag.demoProgressBar.progress).toBeCloseTo(0.72f, 2)

            // Virtualized containers in Window 5
            expect(frag.demoLazyList.totalItemCount).toBe(24)
            expect(frag.demoLazyGrid.columns).toBe(2)
            expect(frag.demoLazyGrid.resolveEffectiveColumns(1000)).toBe(2)

            // Embedded DockWorkspaceFragment inside Window 6
            val dockFrag = frag.dockSubFragment
            expect(frag.dockWorkspaceWindow.hostedFragment).toBe(dockFrag)
            expect(dockFrag.toolsDockPanel.getTitleBar()).toBeNotNull()
            expect(dockFrag.inspectorDockPanel.getTitleBar()).toBeNotNull()
            expect(dockFrag.consoleDockPanel.getTitleBar()).toBeNotNull()
            expect(dockFrag.documents).toHaveLength(2)
            expectNode(controller.findById("badge-dock-tab-count")).toHaveText("2 tabs")
            expect(dockFrag.windowMode).toBe(StudioWindowMode.SINGLE_WINDOW_MODE)

            dockFrag.toolsDockPanel.headerActions.first().onClick.invoke()
            expect(dockFrag.consoleLogLabel.text).toContain("Swapped foreground/background swatches")
            dockFrag.toolPalette.onToolSelected?.invoke("tool-pen")
            expect(dockFrag.consoleLogLabel.text).toBe("Selected studio tool: tool-pen")

            controller.findById("btn-dock-add-tab").performClick()
            expect(dockFrag.documents).toHaveLength(3)
            expectNode(controller.findById("badge-dock-tab-count")).toHaveText("3 tabs")

            controller.findById("btn-dock-toggle-mode").performClick()
            expect(dockFrag.windowMode).toBe(StudioWindowMode.MULTI_WINDOW_MODE)
            expectNode(controller.findById("badge-dock-window-mode")).toHaveText("MULTI_WINDOW_MODE")

            controller.findById("btn-dock-toggle-mode").performClick()
            expect(dockFrag.windowMode).toBe(StudioWindowMode.SINGLE_WINDOW_MODE)

            controller.destroy()
        }

        it("opens, focuses, minimizes, maximizes, restores, closes, tiles(2), and cascades MdiWindows") {
            val controller = launchFragment { MdiComponentAndScssShowcaseFragment() }
            val frag = controller.fragment
            val mdi = frag.mdiContainer

            // Open a 7th dynamic MdiWindow & verify focus
            val extraWin = mdi.createWindow(
                windowId = "mdi-win-ephemeral",
                title = "7. Ephemeral Inspector",
                category = "Extra",
                bounds = Rect(80, 80, 320, 220)
            ) {
                addChild(Label("Dynamic MDI child"))
            }
            expect(mdi.windows).toHaveLength(7)
            expect(mdi.activeWindow).toBe(extraWin)

            // Close the ephemeral window via its close button
            controller.findById("mdi-win-close-mdi-win-ephemeral").performClick()
            expect(mdi.windows).toHaveLength(6)
            expect(mdi.findWindow("mdi-win-ephemeral")).toBeNull()

            // Focus, minimize, restore, maximize, restore
            mdi.activateWindow(frag.actionsNavWindow)
            expect(mdi.activeWindow).toBe(frag.actionsNavWindow)
            expect(frag.actionsNavWindow.isActiveWindow).toBe(true)

            frag.actionsNavWindow.minimize()
            expect(frag.actionsNavWindow.windowState).toBe(MdiWindowState.MINIMIZED)
            expect(frag.actionsNavWindow.isVisible).toBe(false)

            frag.actionsNavWindow.restore()
            expect(frag.actionsNavWindow.windowState).toBe(MdiWindowState.NORMAL)
            expect(frag.actionsNavWindow.isVisible).toBe(true)

            frag.htmlCompatWindow.maximize(desktopWidth = 1200, desktopHeight = 680)
            expect(frag.htmlCompatWindow.windowState).toBe(MdiWindowState.MAXIMIZED)
            expect(frag.htmlCompatWindow.windowBounds.width).toBe(1200)
            expect(frag.htmlCompatWindow.windowBounds.height).toBe(680)

            frag.htmlCompatWindow.restore()
            expect(frag.htmlCompatWindow.windowState).toBe(MdiWindowState.NORMAL)

            // Minimize all & Restore all via toolbar buttons
            controller.findById("mdi-btn-minimize-all").performClick()
            expect(mdi.windows.all { it.windowState == MdiWindowState.MINIMIZED }).toBe(true)

            controller.findById("mdi-btn-restore-all").performClick()
            expect(mdi.windows.all { it.windowState == MdiWindowState.NORMAL && it.isVisible }).toBe(true)

            // Explicitly test tileWindows(2) 2-column layout and cascadeWindows()
            mdi.tileWindows(columns = 2, viewportWidth = 1000, viewportHeight = 600)
            expect(frag.htmlCompatWindow.windowBounds.x).toBeLessThan(frag.actionsNavWindow.windowBounds.x)
            expect(frag.formsWindow.windowBounds.y).toBeGreaterThan(frag.htmlCompatWindow.windowBounds.y)

            mdi.cascadeWindows()
            expect(frag.actionsNavWindow.windowBounds.x).toBeGreaterThan(frag.htmlCompatWindow.windowBounds.x)
            expect(frag.actionsNavWindow.windowBounds.y).toBeGreaterThan(frag.htmlCompatWindow.windowBounds.y)

            controller.destroy()
        }

        it("switches all 5 ScssThemePresets, toggles live auto-apply, formats, and live-edits SCSS in IdeCodeEditor") {
            val controller = launchFragment { MdiComponentAndScssShowcaseFragment() }
            val frag = controller.fragment

            controller.findById("btn-switch-scss-tab").performClick()
            expect(frag.mainTabContainer.selectedIndex).toBe(1)
            expectNode(controller.findById("badge-active-main-tab")).toHaveText("Stylesheet Editor (SCSS)")

            // Cycle through presets
            controller.findById("btn-preset-cyberpunk").performClick()
            expect(frag.activePreset).toBe(ScssThemePreset.CYBERPUNK_NEON)
            expect(resolveEffectiveComputedStyle(frag, frag.compatH1)?.textColor).toEqual(RgbaColor.fromHex("#f72585"))

            controller.findById("btn-preset-ocean").performClick()
            expect(frag.activePreset).toBe(ScssThemePreset.OCEAN_SLATE)
            expect(resolveEffectiveComputedStyle(frag, frag.compatH1)?.textColor).toEqual(RgbaColor.fromHex("#38bdf8"))

            controller.findById("btn-preset-emerald").performClick()
            expect(frag.activePreset).toBe(ScssThemePreset.EMERALD_STUDIO)
            expect(resolveEffectiveComputedStyle(frag, frag.compatH1)?.textColor).toEqual(RgbaColor.fromHex("#34d399"))
            expect(resolveEffectiveComputedStyle(frag, frag.demoCard)?.borderRadius).toEqual(CssCornerRadii.px(16))

            controller.findById("btn-preset-sunset").performClick()
            expect(frag.activePreset).toBe(ScssThemePreset.SUNSET_WARM)
            expect(resolveEffectiveComputedStyle(frag, frag.compatH1)?.textColor).toEqual(RgbaColor.fromHex("#fb923c"))
            expect(resolveEffectiveComputedStyle(frag, frag.demoCard)?.borderRadius).toEqual(CssCornerRadii.px(18))

            controller.findById("btn-preset-rainbow").performClick()
            expect(frag.activePreset).toBe(ScssThemePreset.RAINBOW_PRISM)

            // Disable live auto-apply, edit SCSS, then apply explicitly via btn-apply-scss
            controller.findById("switch-live-scss").performSetChecked(false)
            val customScss = """
                ${'$'}primary-color: #00f5d4;
                ${'$'}win-bg: #141e30;
                ${'$'}btn-color: #9b5de5;

                genericui:mdicontainer {
                  h1 {
                    color: ${'$'}primary-color;
                    font-size: 30px;
                  }
                  genericui:mdiwindow {
                    background-color: ${'$'}win-bg;
                    border-radius: 20px;
                  }
                  button.btn {
                    background-color: ${'$'}btn-color;
                    border-radius: 14px;
                  }
                }
            """.trimIndent()
            frag.scssEditor.setText("   \n$customScss   \n")
            // Still rainbow until Compile & Apply is clicked
            expect(resolveEffectiveComputedStyle(frag, frag.compatH1)?.textColor).toEqual(RgbaColor.fromHex("#ff2a6d"))

            controller.findById("btn-format-scss").performClick()
            controller.findById("btn-apply-scss").performClick()
            expect(frag.liveScssEngine.compiledCss.contains("#00f5d4")).toBe(true)
            expect(resolveEffectiveComputedStyle(frag, frag.compatH1)?.textColor).toEqual(RgbaColor.fromHex("#00f5d4"))
            expect(resolveEffectiveComputedStyle(frag, frag.compatH1)?.fontSize).toEqual(CssLength.px(30))
            expect(resolveEffectiveComputedStyle(frag, frag.htmlCompatWindow)?.backgroundColor).toEqual(RgbaColor.fromHex("#141e30"))
            expect(resolveEffectiveComputedStyle(frag, frag.htmlCompatWindow)?.borderRadius).toEqual(CssCornerRadii.px(20))
            expect(resolveEffectiveComputedStyle(frag, frag.demoPrimaryButton)?.backgroundColor).toEqual(RgbaColor.fromHex("#9b5de5"))
            expect(resolveEffectiveComputedStyle(frag, frag.demoPrimaryButton)?.borderRadius).toEqual(CssCornerRadii.px(14))

            // Outer components remain unaffected
            expect(resolveEffectiveComputedStyle(frag, frag.outerMenuBar)?.backgroundColor).toBeNull()
            expect(resolveEffectiveComputedStyle(frag, frag.scssEditor)?.backgroundColor).toBeNull()

            controller.destroy()
        }

        it("reports invalid SCSS diagnostics, recovers on fix, and tokenizes/completes SCSS syntax") {
            val controller = launchFragment { MdiComponentAndScssShowcaseFragment() }
            val frag = controller.fragment

            frag.scssEditor.setText(
                """
                genericui:mdicontainer {
                  h1 {
                    color: #ff2a6d;
                """.trimIndent()
            )
            expect(frag.scssEditor.getDiagnostics().isNotEmpty()).toBe(true)
            expectNode(controller.findById("badge-scss-error-count")).toHaveText("1 errors")
            expect(frag.scssStatusBadge.bootstrap.type).toBe(BootstrapType.DANGER)

            frag.scssEditor.setText(
                """
                genericui:mdicontainer {
                  h1 {
                    color: #ff2a6d;
                  }
                }
                """.trimIndent()
            )
            expect(frag.scssEditor.getDiagnostics()).toHaveLength(0)
            expectNode(controller.findById("badge-scss-error-count")).toHaveText("0 errors")
            expect(frag.scssStatusBadge.bootstrap.type).toBe(BootstrapType.SUCCESS)
            expect(resolveEffectiveComputedStyle(frag, frag.compatH1)?.textColor).toEqual(RgbaColor.fromHex("#ff2a6d"))

            // Tokenizer & autocomplete support
            val tokenizer = SyntaxTokenizer(CodeLanguage.SCSS)
            val tokens = tokenizer.tokenizeLine(
                "\$primary: #ff2a6d; @include elevated-surface(14px); genericui:mdiwindow &:hover { background-color: #00d2ff !important; }"
            ).filter { it.type != SyntaxTokenType.WHITESPACE }

            expect(tokens.any { it.text == "\$primary" && it.type == SyntaxTokenType.VARIABLE }).toBe(true)
            expect(tokens.any { it.text == "#ff2a6d" && it.type == SyntaxTokenType.NUMBER_LITERAL }).toBe(true)
            expect(tokens.any { it.text == "@include" && it.type == SyntaxTokenType.ANNOTATION }).toBe(true)
            expect(tokens.any { it.text == "14px" && it.type == SyntaxTokenType.NUMBER_LITERAL }).toBe(true)
            expect(tokens.any { it.text == "genericui:mdiwindow" && it.type == SyntaxTokenType.TAG_NAME }).toBe(true)
            expect(tokens.any { it.text == "&:hover" && it.type == SyntaxTokenType.KEYWORD }).toBe(true)
            expect(tokens.any { it.text == "background-color" && it.type == SyntaxTokenType.PROPERTY }).toBe(true)
            expect(tokens.any { it.text == "!important" && it.type == SyntaxTokenType.KEYWORD }).toBe(true)

            frag.selectThemePreset(ScssThemePreset.RAINBOW_PRISM)
            val completions = ScssLanguageSupport.createCompletionProvider().computeCompletions(
                frag.scssEditor.document,
                CursorPosition(0, 0),
                ""
            )
            expect(completions.any { it.label == "\$rainbow-red" }).toBe(true)
            expect(completions.any { it.label == "elevated-surface" }).toBe(true)
            expect(completions.any { it.label == "genericui:mdicontainer" }).toBe(true)
            expect(completions.any { it.label == "background-color" }).toBe(true)

            controller.destroy()
        }

        it("switches ThemeMode DARK/LIGHT/AUTO, toggles global stylesheets, and adapts across responsive postures") {
            val controller = launchApp(visualOnWindows = false) { MdiComponentAndScssShowcaseApp() }
            val app = controller.app
            val frag = app.showcaseFragment

            expect(app.getThemeMode()).toBe(ThemeMode.AUTO)
            expect(app.hasStyleSheet(Resource.style.styles)).toBe(true)
            expect(frag.hasClass("mdi-showcase-root")).toBe(true)

            app.selectAppThemeMode(ThemeMode.DARK)
            expect(app.getThemeMode()).toBe(ThemeMode.DARK)
            expect(app.getResolvedTheme()).toBe(ThemeMode.DARK)

            app.selectAppThemeMode(ThemeMode.LIGHT)
            expect(app.getThemeMode()).toBe(ThemeMode.LIGHT)
            expect(app.getResolvedTheme()).toBe(ThemeMode.LIGHT)

            app.selectAppThemeMode(ThemeMode.AUTO)
            expect(app.getThemeMode()).toBe(ThemeMode.AUTO)

            expect(app.setGlobalStyleSheetEnabled(false)).toBe(true)
            expect(app.hasStyleSheet(Resource.style.styles)).toBe(false)
            expect(app.setGlobalStyleSheetEnabled(true)).toBe(true)
            expect(app.hasStyleSheet(Resource.style.styles)).toBe(true)

            expect(frag.scssStatusBadge.bootstrap.type).toBe(BootstrapType.SUCCESS)
            expect(frag.presetRainbowButton.bootstrap.outline).toBe(false)
            expect(frag.presetEmeraldButton.bootstrap.outline).toBe(true)
            expect(controller.findById("outer-shell-topbar").component?.style?.borderRadius)
                .toEqual(CssCornerRadii.px(8))

            // Responsive desktop, tablet, mobile-portrait, mobile-landscape postures
            configurePlatformDisplay(widthPx = 1280, heightPx = 800, densityDpi = 160, darkMode = true)
            frag.mdiContainer.tileWindows(columns = 3, viewportWidth = 1250, viewportHeight = 590)
            expect(frag.actionsNavWindow.windowBounds.x).toBeGreaterThan(frag.htmlCompatWindow.windowBounds.x)

            configurePlatformDisplay(widthPx = 840, heightPx = 1024, densityDpi = 240, darkMode = true)
            frag.mdiContainer.tileWindows(columns = 2, viewportWidth = 820, viewportHeight = 820)
            expect(frag.formsWindow.windowBounds.y).toBeGreaterThan(frag.htmlCompatWindow.windowBounds.y)

            configurePlatformDisplay(widthPx = 390, heightPx = 844, densityDpi = 320, darkMode = false)
            frag.mdiContainer.tileWindows(columns = 1, viewportWidth = 370, viewportHeight = 680)
            expect(frag.actionsNavWindow.windowBounds.x).toBe(frag.htmlCompatWindow.windowBounds.x)
            expect(frag.actionsNavWindow.windowBounds.y).toBeGreaterThan(frag.htmlCompatWindow.windowBounds.y)

            configurePlatformDisplay(widthPx = 800, heightPx = 390, densityDpi = 240, darkMode = true)
            expect(app.getResolvedTheme()).toBe(ThemeMode.DARK)

            controller.destroy()
        }

        it("captures compact 320x240 screenshots and verifies pixel diffs across themes and SCSS stylesheets") {
            val controller = launchApp(visualOnWindows = false) { MdiComponentAndScssShowcaseApp() }
            val app = controller.app
            val frag = app.showcaseFragment

            app.selectAppThemeMode(ThemeMode.DARK)
            frag.selectThemePreset(ScssThemePreset.RAINBOW_PRISM)
            pumpMainLooper(32L)
            val rainbowDarkShot = captureScreenshot(width = 320, height = 240)
            expect(rainbowDarkShot).toBeNotNull()
            if (rainbowDarkShot != null) {
                expect(rainbowDarkShot.isFullyTransparent()).toBe(false)
            }

            // Switch live SCSS preset to SUNSET_WARM + LIGHT theme and verify pixel delta
            app.selectAppThemeMode(ThemeMode.LIGHT)
            frag.selectThemePreset(ScssThemePreset.SUNSET_WARM)
            pumpMainLooper(32L)
            val sunsetLightShot = captureScreenshot(width = 320, height = 240)
            expect(sunsetLightShot).toBeNotNull()
            if (rainbowDarkShot != null && sunsetLightShot != null) {
                expect(sunsetLightShot.isFullyTransparent()).toBe(false)
                expect(countDifferingPixelsMdi(rainbowDarkShot, sunsetLightShot)).toBeGreaterThan(0)
            }

            // Remove global stylesheet & switch to SCSS Editor tab -> distinct visual state
            app.setGlobalStyleSheetEnabled(false)
            frag.switchToMainTab("tab-scss-editor")
            pumpMainLooper(32L)
            val editorTabShot = captureScreenshot(width = 320, height = 240)
            expect(editorTabShot).toBeNotNull()
            if (sunsetLightShot != null && editorTabShot != null) {
                expect(editorTabShot.isFullyTransparent()).toBe(false)
                expect(countDifferingPixelsMdi(sunsetLightShot, editorTabShot)).toBeGreaterThan(0)
            }

            controller.destroy()
        }

        it("integrates with JestElectricRunner (Android) qualifiers, night mode, and native View hierarchy") {
            val bridge = roboElectricBridge
            expect(isAndroidRoboElectric).toBe(bridge != null)

            val controller = launchApp(visualOnWindows = false) { MdiComponentAndScssShowcaseApp() }
            val app = controller.app
            val frag = app.showcaseFragment

            if (bridge != null) {
                bridge.setQualifiers("+w412dp-h915dp-port-xxhdpi")
                bridge.setDisplayMetrics(widthDp = 412, heightDp = 915, densityDpi = 320)
                bridge.setNightMode(true)
                expect(app.getResolvedTheme()).toBe(ThemeMode.DARK)

                frag.selectThemePreset(ScssThemePreset.CYBERPUNK_NEON)
                bridge.idleMainLooper(16L)
                expect(frag.compatH1.computedStyle?.textColor).toEqual(RgbaColor.fromHex("#f72585"))

                bridge.setNightMode(false)
                expect(app.getResolvedTheme()).toBe(ThemeMode.LIGHT)
                expect(bridge.dumpNativeViewTree().isNotEmpty()).toBe(true)
            } else {
                expect(frag.mdiContainer.windows).toHaveLength(6)
            }

            controller.destroy()
        }
    }
}
