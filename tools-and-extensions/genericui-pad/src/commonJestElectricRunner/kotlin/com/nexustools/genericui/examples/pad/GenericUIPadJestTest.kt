package com.nexustools.genericui.examples.pad

import com.nexustools.genericui.component.fragment.helper.TabbedChromeMode
import com.nexustools.genericui.component.system.PreferenceStore
import com.nexustools.genericui.core.AbstractComponent
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.examples.pad.res.Resource
import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.tests.JestElectricNativeRegistry
import com.nexustools.genericui.tests.JestElectricRunner
import com.nexustools.genericui.tests.RoboNodeInteraction
import com.nexustools.knode.codecs.ReadableByteBuffer
import com.nexustools.knode.codecs.WritableByteBuffer
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode

private fun padNode(component: AbstractComponent, label: String = component.id ?: "pad-node"): RoboNodeInteraction =
    RoboNodeInteraction(component, JestElectricNativeRegistry.current(), label)

private fun countDifferingPixelsPad(a: ImageBuffer, b: ImageBuffer): Int {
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

@JestSuite
val genericUIPadSuite: JestSuiteNode = JestElectricRunner.suite(
    suiteName = "GenericUIPad 7-Pillar JestElectric Suite",
    visualOnWindows = false
) {
    describe("GenericUIPad Comprehensive 7-Pillar Suite") {

        it("mounts GenericUIPadApp shell chrome, initial 6 tabs, MenuBar actions, and cleans up on teardown") {
            val store = PreferenceStore.open("GenericUIPadJestTest_Shell").apply { clear() }
            val controller = launchApp(visualOnWindows = false) { GenericUIPadApp(store) }
            val frag = controller.app.fragment

            expect(controller.app.hasStyleSheet(Resource.style.styles)).toBe(true)
            expect(frag.hasClass("genericui-pad-root")).toBe(true)
            expect(controller.app.mainWindow.getTitleBar()).toBeNotNull()
            expect(controller.app.mainWindow.getMenuBar()).toBeNotNull()

            expect(frag.tabCount).toBe(6)
            expect(frag.tabs.map { it.title }).toEqual(
                listOf("is", "pink", "=== E", "include", "I've cre", "CharG")
            )
            expect(frag.tabs.all { it.badgeText == "•" }).toBe(true)
            expect(frag.activeTabId).toBe(GenericUIPadFragment.CHARGEN_TAB_ID)

            val charGenDoc = frag.activeDocument
            expect(charGenDoc).toBeNotNull()
            expect(charGenDoc?.title).toBe("CharG")
            expect(charGenDoc?.characterCount).toBe(342)
            expect(charGenDoc?.content).toBe(GenericUIPadFragment.CHARGEN_TAB_CONTENT)
            expect(charGenDoc?.spellCheckFindings).toContain("CharGenView")
            expect(charGenDoc?.spellCheckFindings).toContain("DCGame")

            // Verify 6-column bottom status bar
            expect(frag.cursorStatusLabel.text).toBe("Ln 1, Col 343")
            expect(frag.charCountStatusLabel.text).toBe("342 characters")
            expect(frag.modeStatusLabel.text).toBe("Plain text")
            expect(frag.zoomStatusLabel.text).toBe("100%")
            expect(frag.lineEndingStatusLabel.text).toBe("Windows (CRLF)")
            expect(frag.encodingStatusLabel.text).toBe("UTF-8")

            // Dispatch MenuBar actions across File, Edit, and View menus
            controller.clickMenu("View", "Zoom In")
            expect(frag.zoomStatusLabel.text).toBe("110%")
            controller.clickMenu("View", "Zoom Out")
            expect(frag.zoomStatusLabel.text).toBe("100%")
            controller.clickMenu("View", "Zoom In")
            controller.clickMenu("View", "Restore Default Zoom")
            expect(frag.zoomStatusLabel.text).toBe("100%")

            controller.clickMenu("Edit", "Find / Replace")
            expect(frag.findReplaceBar.isVisible).toBe(true)
            controller.clickMenu("View", "Notepad Settings")
            expect(frag.settingsPanel.isVisible).toBe(true)

            controller.clickMenu("File", "New Tab")
            expect(frag.tabCount).toBe(7)
            controller.clickMenu("File", "Close Tab")
            expect(frag.tabCount).toBe(6)

            // Re-mount idempotency check
            controller.destroy()
            val relaunched = launchApp(visualOnWindows = false) { GenericUIPadApp(store) }
            expect(relaunched.app.fragment.tabCount).toBe(6)
            relaunched.destroy()
        }

        it("switches plain-text & Markdown tabs, exercises all formatting controls, and updates spell-check badges") {
            val store = PreferenceStore.open("GenericUIPadJestTest_Formatting").apply { clear() }
            val controller = launchFragment { GenericUIPadFragment(store) }
            val frag = controller.fragment

            expect(frag.selectTab("tab-pink")).toBe(true)
            expect(frag.activeTabId).toBe("tab-pink")
            expect(frag.activeDocument?.title).toBe("pink")

            // Create a new tab and switch between Plain text and Markdown preview modes
            val openedSpec = frag.requestNewTab()
            expect(openedSpec).toBeNotNull()
            expect(frag.tabCount).toBe(7)
            expect(frag.activeDocument?.title).toBe("Untitled")
            expect(frag.modeStatusLabel.text).toBe("Plain text")

            val activeTabFrag = frag.activeDocumentTabFragment!!
            expect(activeTabFrag.markdownPreviewPane.isVisible).toBe(false)

            padNode(frag.modeToggleButton, "modeToggleButton").performClick()
            expect(frag.activeDocument?.mode).toBe(PadDocumentMode.MARKDOWN)
            expect(frag.modeStatusLabel.text).toBe("Markdown")
            expect(activeTabFrag.markdownPreviewPane.isVisible).toBe(true)

            // Edit text via TextArea and exercise every formatting toolbar control
            padNode(activeTabFrag.editorTextArea, "editorTextArea").performFocus()
            controller.findById(activeTabFrag.editorTextArea.id!!).performTypeText("Notepad Formatting Sample")
            expect(frag.activeDocument?.content).toBe("Notepad Formatting Sample")

            padNode(frag.boldButton, "boldButton").performClick()
            expect(frag.activeDocument?.content).toBe("**Notepad Formatting Sample**")

            padNode(frag.italicButton, "italicButton").performClick()
            expect(frag.activeDocument?.content).toBe("***Notepad Formatting Sample***")

            padNode(frag.strikethroughButton, "strikethroughButton").performClick()
            expect(frag.activeDocument?.content).toBe("~~***Notepad Formatting Sample***~~")

            padNode(frag.headingSelect, "headingSelect").performSelectValue("H2")
            expect(frag.activeDocument?.content?.startsWith("## ")).toBe(true)
            padNode(frag.headingSelect, "headingSelect").performSelectValue("H1")
            expect(frag.activeDocument?.content?.startsWith("# ")).toBe(true)
            padNode(frag.headingSelect, "headingSelect").performSelectValue("H3")
            expect(frag.activeDocument?.content?.startsWith("### ")).toBe(true)

            padNode(frag.clearFormattingButton, "clearFormattingButton").performClick()
            expect(frag.activeDocument?.content).toBe("Notepad Formatting Sample")

            padNode(frag.bulletListButton, "bulletListButton").performClick()
            expect(frag.activeDocument?.content).toBe("- Notepad Formatting Sample")

            padNode(frag.listSelect, "listSelect").performSelectValue("NUMBERED")
            expect(frag.activeDocument?.content).toBe("1. Notepad Formatting Sample")

            padNode(frag.linkButton, "linkButton").performClick()
            expect(frag.activeDocument?.content).toContain("[Link](https://example.com)")

            padNode(frag.tableButton, "tableButton").performClick()
            expect(frag.activeDocument?.content).toContain("| Column 1 | Column 2 |")
            expect(activeTabFrag.markdownPreviewPane.markdown).toContain("| Column 1 | Column 2 |")

            // Verify notification badge toggle & spell-check identifier detection
            expect(frag.notificationBadge.isVisible).toBe(false)
            padNode(frag.whatsNewBellButton, "whatsNewBellButton").performClick()
            expect(frag.notificationBadge.isVisible).toBe(true)

            activeTabFrag.updateContent("Inspect CharGenView and CustomRenderer")
            expect(activeTabFrag.spellCheckBadges.size).toBe(2)
            expect(activeTabFrag.spellCheckBar.isVisible).toBe(true)

            // Toggle mode back to plain text
            padNode(frag.modeToggleButton, "modeToggleButton").performClick()
            expect(frag.activeDocument?.mode).toBe(PadDocumentMode.PLAIN_TEXT)
            expect(activeTabFrag.markdownPreviewPane.isVisible).toBe(false)

            controller.destroy()
        }

        it("updates live line/col/char status bar, scales editor font on zoom, and performs Find Next / Replace All") {
            val store = PreferenceStore.open("GenericUIPadJestTest_FindReplace").apply { clear() }
            val controller = launchFragment { GenericUIPadFragment(store) }
            val frag = controller.fragment

            val opened = frag.requestNewTab()
            val tabFrag = frag.activeDocumentTabFragment!!

            // Singular vs plural character status and multiline cursor position
            tabFrag.updateContent("A")
            expect(frag.charCountStatusLabel.text).toBe("1 character")
            expect(frag.cursorStatusLabel.text).toBe("Ln 1, Col 2")

            tabFrag.updateContent("First line\nSecond alpha\nThird alpha beta")
            expect(frag.cursorStatusLabel.text).toBe("Ln 3, Col 17")
            expect(frag.charCountStatusLabel.text).toBe("40 characters")

            // Zoom scaling updates status bar and editor fontSize (clamped 25..500)
            val baseFont = tabFrag.editorTextArea.style.fontSize?.resolvePx() ?: 15f
            expect(frag.zoomIn(50)).toBe(150)
            expect(frag.zoomStatusLabel.text).toBe("150%")
            val zoomedFont = tabFrag.editorTextArea.style.fontSize?.resolvePx() ?: 15f
            expect(zoomedFont).toBeGreaterThan(baseFont)
            expect(frag.zoomOut(200)).toBe(25)
            expect(frag.resetZoom()).toBe(100)

            // Open Find & Replace bar via button and type queries
            padNode(frag.findToggleButton, "findToggleButton").performClick()
            expect(frag.findReplaceBar.isVisible).toBe(true)

            padNode(frag.findQueryField, "findQueryField").performTypeText("alpha")
            padNode(frag.findNextButton, "findNextButton").performClick()
            expect(frag.findStatusLabel.text).toContain("Match at index")
            val firstIdx = tabFrag.findNext("alpha", startIndex = 0)
            val secondIdx = tabFrag.findNext("alpha", startIndex = firstIdx + 1)
            val wrappedIdx = tabFrag.findNext("alpha", startIndex = secondIdx + 1)
            expect(secondIdx).toBeGreaterThan(firstIdx)
            expect(wrappedIdx).toBe(firstIdx)

            padNode(frag.replaceTextField, "replaceTextField").performTypeText("omega")
            padNode(frag.replaceAllButton, "replaceAllButton").performClick()
            expect(frag.findStatusLabel.text).toBe("Replaced 2 occurrence(s)")
            expect(frag.activeDocument?.content).toBe("First line\nSecond omega\nThird omega beta")

            // Missing match query handling
            expect(frag.findNext("does-not-exist")).toBe(-1)
            expect(frag.findStatusLabel.text).toBe("No matches")

            // Settings panel checkboxes toggle wordWrap, spellCheck, and statusBar visibility
            padNode(frag.settingsGearButton, "settingsGearButton").performClick()
            expect(frag.settingsPanel.isVisible).toBe(true)
            frag.statusBarCheckBox.performDefaultAction()
            expect(frag.statusBar.isVisible).toBe(false)
            frag.statusBarCheckBox.performDefaultAction()
            expect(frag.statusBar.isVisible).toBe(true)
            frag.spellCheckCheckBox.performDefaultAction()
            expect(tabFrag.spellCheckEnabled).toBe(false)

            // Closing last remaining tab is prevented by TabbedFragmentConfig(allowCloseLastTab = false)
            expect(frag.closeTab(opened!!.tabId)).toBe(true)
            while (frag.tabCount > 1) {
                val id = frag.tabs.first().tabId
                expect(frag.closeTab(id)).toBe(true)
            }
            expect(frag.tabCount).toBe(1)
            expect(frag.closeTab(frag.tabs.first().tabId)).toBe(false)
            expect(frag.tabCount).toBe(1)

            controller.destroy()
        }

        it("round-trips .txt/.md documents across CRLF/LF/CR buffers and persists PadSessionSettings with corrupt recovery") {
            val store = PreferenceStore.open("GenericUIPadJestTest_Persistence").apply { clear() }
            val controller = launchFragment { GenericUIPadFragment(store) }
            val frag = controller.fragment

            // Export active CRLF document
            val crlfOut = WritableByteBuffer()
            val crlfBytes = frag.exportDocumentToWritable(GenericUIPadFragment.CHARGEN_TAB_ID, crlfOut)
            expect(crlfBytes).toBe(342)
            expect(crlfOut.toString("utf8")).toBe(GenericUIPadFragment.CHARGEN_TAB_CONTENT)

            // Import UNIX LF .txt and CRLF .md documents, verifying round-trip fidelity
            val lfTxt = "Line One\nLine Two\nLine Three"
            val importedTxt = frag.importDocumentFromReadable("readme.txt", ReadableByteBuffer(lfTxt.encodeToByteArray()))
            expect(importedTxt.mode).toBe(PadDocumentMode.PLAIN_TEXT)
            expect(importedTxt.lineEnding).toBe(PadLineEnding.UNIX_LF)
            expect(frag.lineEndingStatusLabel.text).toBe("Unix (LF)")
            expect(frag.exportDocumentToByteBuffer(importedTxt.docId).toString("utf8")).toBe(lfTxt)

            val crlfMd = "# Pad Spec\r\n- **Bold** item"
            val importedMd = frag.importDocumentFromReadable("spec.md", ReadableByteBuffer(crlfMd.encodeToByteArray()))
            expect(importedMd.mode).toBe(PadDocumentMode.MARKDOWN)
            expect(importedMd.lineEnding).toBe(PadLineEnding.WINDOWS_CRLF)
            expect(frag.modeStatusLabel.text).toBe("Markdown")
            expect(frag.exportDocumentToByteBuffer(importedMd.docId).toString("utf8")).toBe(crlfMd)

            // Verify Classic Mac CR conversion on export
            frag.setActiveDocumentLineEnding(PadLineEnding.CLASSIC_MAC_CR)
            expect(frag.lineEndingStatusLabel.text).toBe("Macintosh (CR)")
            expect(frag.exportDocumentToByteBuffer(importedMd.docId).toString("utf8")).toBe("# Pad Spec\r- **Bold** item")

            // Persist PadSessionSettings to PreferenceStore & restore in a fresh fragment
            val customSettings = PadSessionSettings(
                wordWrap = false,
                spellCheckEnabled = false,
                showStatusBar = true,
                defaultZoomPercent = 125,
                defaultEncoding = "UTF-8",
                activeTabId = "tab-include",
                openTabCount = frag.tabCount
            )
            frag.updateSessionSettings(customSettings)

            val settingsOut = WritableByteBuffer()
            frag.exportSessionSettingsToWritable(settingsOut)
            val decodedSettings = PadSessionSettings.importFromReadable(ReadableByteBuffer(settingsOut.toByteArray()))
            expect(decodedSettings).toEqual(customSettings)

            // Corrupt BinaryJson payload safely falls back to defaults without throwing
            val corruptBuffer = ReadableByteBuffer(byteArrayOf(0x7F, 0x01, 0x02, 0x03))
            val fallbackSettings = PadSessionSettings.importFromReadable(corruptBuffer, PadSessionSettings())
            expect(fallbackSettings).toEqual(PadSessionSettings())

            controller.destroy()

            val restoredController = launchFragment { GenericUIPadFragment(store) }
            val loaded = restoredController.fragment.loadSessionSettingsFromPreferences()
            expect(loaded).toEqual(customSettings)
            expect(restoredController.fragment.activeTabId).toBe("tab-include")
            expect(restoredController.fragment.wordWrapCheckBox.isChecked).toBe(false)
            restoredController.destroy()
        }

        it("switches ThemeMode DARK/LIGHT, verifies styles.scss rules, and adapts TabbedChromeMode across viewports") {
            val store = PreferenceStore.open("GenericUIPadJestTest_Themes").apply { clear() }
            val controller = launchApp(visualOnWindows = false) { GenericUIPadApp(store) }
            val app = controller.app
            val frag = app.fragment

            // Theme modes & accent colors
            app.setThemeMode(ThemeMode.DARK)
            expect(app.getResolvedTheme()).toBe(ThemeMode.DARK)
            app.setThemeMode(ThemeMode.LIGHT)
            expect(app.getResolvedTheme()).toBe(ThemeMode.LIGHT)
            app.setThemeColor("#10B981")
            expect(app.getThemeColor()).toBe("#10B981")
            app.setThemeMode(ThemeMode.DARK)

            // SCSS classes preserved across root, command bar, editor, and status bar
            expect(frag.hasClass("genericui-pad-root")).toBe(true)
            expect(frag.commandBar.hasClass("pad-command-bar")).toBe(true)
            expect(frag.statusBar.hasClass("pad-status-bar")).toBe(true)
            expect(frag.activeDocumentTabFragment!!.editorTextArea.hasClass("pad-editor-textarea")).toBe(true)

            // Responsive desktop -> tablet -> mobile portrait -> mobile landscape posture transitions
            configurePlatformDisplay(widthPx = 1280, heightPx = 800, densityDpi = 160, darkMode = true)
            frag.onResize(1280, 800)
            if (!isAndroidRoboElectric) {
                expect(frag.resolvedChromeMode).toBe(TabbedChromeMode.DESKTOP_BROWSER_TABS)
            }

            configurePlatformDisplay(widthPx = 390, heightPx = 844, densityDpi = 320, darkMode = true)
            frag.onResize(390, 844)
            expect(frag.resolvedChromeMode).toBe(TabbedChromeMode.MOBILE_SWITCHER_PILL)
            expect(frag.isCompactMode).toBe(true)

            // Mobile pill toggles tab overview grid cleanly
            padNode(frag.mobileTabSwitcherPillButton, "mobileTabSwitcherPillButton").performClick()
            expect(frag.isMobileTabOverviewOpen).toBe(true)
            padNode(frag.mobileTabSwitcherPillButton, "mobileTabSwitcherPillButton").performClick()
            expect(frag.isMobileTabOverviewOpen).toBe(false)

            configurePlatformDisplay(widthPx = 800, heightPx = 390, densityDpi = 240, darkMode = false)
            frag.onResize(800, 390)
            expect(app.getResolvedTheme()).toBe(ThemeMode.LIGHT)

            controller.destroy()
        }

        it("captures compact 160x120 screenshots and verifies pixel diffs across Markdown & theme changes") {
            val store = PreferenceStore.open("GenericUIPadJestTest_Visual").apply { clear() }
            val controller = launchApp(visualOnWindows = false) { GenericUIPadApp(store) }
            val app = controller.app
            val frag = app.fragment

            app.setThemeMode(ThemeMode.DARK)
            pumpMainLooper(32L)
            val darkPlainShot = captureScreenshot(width = 160, height = 120)
            expect(darkPlainShot).toBeNotNull()
            if (darkPlainShot != null) {
                expect(darkPlainShot.width).toBeGreaterThan(0)
                expect(darkPlainShot.height).toBeGreaterThan(0)
                expect(darkPlainShot.isFullyTransparent()).toBe(false)
            }

            // Mutate UI visually: switch to LIGHT theme, reveal Find/Replace & Settings, enable Markdown bold heading
            app.setThemeMode(ThemeMode.LIGHT)
            frag.toggleFindReplaceBar()
            frag.toggleSettingsPanel()
            frag.toggleActiveDocumentMode()
            frag.applyFormatToActiveTab(PadFormatAction.HEADING_1)
            frag.applyFormatToActiveTab(PadFormatAction.BOLD)
            pumpMainLooper(32L)

            val lightMarkdownShot = captureScreenshot(width = 160, height = 120)
            expect(lightMarkdownShot).toBeNotNull()
            if (darkPlainShot != null && lightMarkdownShot != null) {
                expect(lightMarkdownShot.isFullyTransparent()).toBe(false)
                expect(countDifferingPixelsPad(darkPlainShot, lightMarkdownShot)).toBeGreaterThan(0)
            }

            controller.destroy()
        }

        it("integrates with JestElectricRunner (Android) qualifiers, night mode, and native View hierarchy") {
            val bridge = roboElectricBridge
            expect(isAndroidRoboElectric).toBe(bridge != null)

            val store = PreferenceStore.open("GenericUIPadJestTest_Robo").apply { clear() }
            val controller = launchApp(visualOnWindows = false) { GenericUIPadApp(store) }
            val frag = controller.app.fragment

            if (bridge != null) {
                bridge.setQualifiers("+w412dp-h915dp-port-xxhdpi")
                bridge.setDisplayMetrics(widthDp = 412, heightDp = 915, densityDpi = 320)
                bridge.setNightMode(true)
                expect(controller.app.getResolvedTheme()).toBe(ThemeMode.DARK)

                bridge.setNightMode(false)
                expect(controller.app.getResolvedTheme()).toBe(ThemeMode.LIGHT)

                frag.requestNewTab()
                frag.activeDocumentTabFragment?.updateContent("Android Robolectric Pad Note")
                bridge.idleMainLooper(16L)

                expect(frag.charCountStatusLabel.text).toBe("28 characters")
                expect(bridge.dumpNativeViewTree().isNotEmpty()).toBe(true)
            } else {
                expect(frag.tabCount).toBe(6)
            }

            controller.destroy()
        }
    }
}
