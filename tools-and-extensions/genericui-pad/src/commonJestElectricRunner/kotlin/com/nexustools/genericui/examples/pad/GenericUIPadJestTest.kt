package com.nexustools.genericui.examples.pad

import com.nexustools.genericui.component.action.Button
import com.nexustools.genericui.component.form.TextField
import com.nexustools.genericui.component.fragment.Fragment
import com.nexustools.genericui.component.fragment.helper.CompactChromePlacement
import com.nexustools.genericui.component.fragment.helper.CompactPrimaryFieldMode
import com.nexustools.genericui.component.fragment.helper.TabbedChromeMode
import com.nexustools.genericui.component.fragment.helper.TabbedChromeStyle
import com.nexustools.genericui.component.shell.CheckMenuItem
import com.nexustools.genericui.component.shell.ContextMenu
import com.nexustools.genericui.component.shell.Menu
import com.nexustools.genericui.component.shell.MenuItem
import com.nexustools.genericui.component.system.PreferenceStore
import com.nexustools.genericui.core.AbstractComponent
import com.nexustools.genericui.core.AbstractContainer
import com.nexustools.genericui.core.GenericUI
import com.nexustools.genericui.core.NativeFactory
import com.nexustools.genericui.enums.form.TextFieldClearButtonMode
import com.nexustools.genericui.enums.form.TextInputType
import com.nexustools.genericui.enums.system.BackendTarget
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.examples.pad.res.Resource
import com.nexustools.genericui.geometry.Size
import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.nativeimpl.shell.WindowNativeImpl
import com.nexustools.genericui.style.css.CssLength
import com.nexustools.genericui.tests.JestElectricNativeRegistry
import com.nexustools.genericui.tests.JestElectricRunner
import com.nexustools.genericui.tests.RoboNodeInteraction
import com.nexustools.genericui.threading.GenericUiThreading
import com.nexustools.genericui.window.TitleCapabilities
import com.nexustools.genericui.window.WindowConfiguration
import com.nexustools.knode.codecs.ReadableByteBuffer
import com.nexustools.knode.codecs.WritableByteBuffer
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode

private class PadTestWindowNativeImpl(
    private val delegate: WindowNativeImpl<*>,
    private var currentConfig: WindowConfiguration,
    private val customTitleCapabilities: TitleCapabilities? = null
) : WindowNativeImpl<Any?> by delegate {
    private var resizeListener: ((WindowConfiguration) -> Unit)? = null

    override fun getWindowSize(): Size = Size(currentConfig.widthPx, currentConfig.heightPx)

    override fun getCurrentWindowConfiguration(): WindowConfiguration = currentConfig

    override fun getTitleCapabilities(): TitleCapabilities =
        customTitleCapabilities ?: delegate.getTitleCapabilities()

    override fun setOnWindowResize(listener: ((WindowConfiguration) -> Unit)?) {
        resizeListener = listener
        delegate.setOnWindowResize(null)
    }
}

private class PadTestTargetFactory(
    private val delegate: NativeFactory,
    override val backendTarget: BackendTarget,
    private val customTitleCapabilities: TitleCapabilities? = null,
    private val initialWindowConfiguration: WindowConfiguration? = null
) : NativeFactory by delegate {
    override val defaultTitleCapabilities: TitleCapabilities
        get() = customTitleCapabilities ?: delegate.defaultTitleCapabilities

    override val supportsWindowStatePersistence: Boolean
        get() = !backendTarget.isMobile && delegate.supportsWindowStatePersistence

    override val supportsMultipleWindows: Boolean
        get() = !backendTarget.isMobile && delegate.supportsMultipleWindows

    override fun unwrapHostFactory(): NativeFactory = delegate.unwrapHostFactory()

    override fun createWindow(): WindowNativeImpl<*> {
        val raw = delegate.createWindow()
        val config = initialWindowConfiguration ?: return raw
        return PadTestWindowNativeImpl(
            delegate = raw,
            currentConfig = config,
            customTitleCapabilities = customTitleCapabilities
        )
    }
}

private fun runPadAppWithSimulatedTarget(
    realFactory: NativeFactory,
    store: PreferenceStore,
    backendTarget: BackendTarget,
    initialConfig: WindowConfiguration,
    customTitleCapabilities: TitleCapabilities = TitleCapabilities(isSupported = false),
    block: (app: GenericUIPadApp) -> Unit
) {
    val targetFactory = PadTestTargetFactory(
        delegate = realFactory,
        backendTarget = backendTarget,
        customTitleCapabilities = customTitleCapabilities,
        initialWindowConfiguration = initialConfig
    )
    try {
        GenericUI.initialize(targetFactory)
        val app = GenericUIPadApp(store)
        try {
            app.run(targetFactory)
            GenericUiThreading.flushAllQueues()
            block(app)
        } finally {
            app.dispose()
            GenericUiThreading.flushAllQueues()
        }
    } finally {
        GenericUI.initialize(realFactory)
    }
}

private inline fun <reified T : AbstractComponent> findDescendants(root: AbstractContainer): List<T> {
    val result = mutableListOf<T>()
    val queue = ArrayDeque<AbstractContainer>()
    queue.addLast(root)
    while (queue.isNotEmpty()) {
        val current = queue.removeFirst()
        for (child in current.children) {
            if (child is T) {
                result.add(child)
            }
            if (child is AbstractContainer) {
                queue.addLast(child)
            }
        }
    }
    return result
}

private fun collectCompactContextMenuLabels(menu: ContextMenu): List<String> {
    val labels = mutableListOf<String>()
    fun walkMenu(sub: Menu) {
        if (sub.getLabel().isNotBlank()) {
            labels.add(sub.getLabel())
        }
        for (child in sub.children) {
            when (child) {
                is MenuItem -> labels.add(child.getLabel())
                is Menu -> walkMenu(child)
            }
        }
    }
    for (child in menu.children) {
        when (child) {
            is MenuItem -> labels.add(child.getLabel())
            is Menu -> walkMenu(child)
        }
    }
    return labels
}

private fun collectCompactContextMenuItems(menu: ContextMenu): List<MenuItem> {
    val items = mutableListOf<MenuItem>()
    fun walkMenu(sub: Menu) {
        for (child in sub.children) {
            when (child) {
                is MenuItem -> items.add(child)
                is Menu -> walkMenu(child)
            }
        }
    }
    for (child in menu.children) {
        when (child) {
            is MenuItem -> items.add(child)
            is Menu -> walkMenu(child)
        }
    }
    return items
}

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
            val titleBar = controller.app.mainWindow.getTitleBar()
            expect(titleBar).toBeNotNull()
            expect(titleBar?.embedMenuBar).toBe(true)
            expect(titleBar?.showWindowTitle).toBe(false)
            expect(titleBar?.showWindowIcon).toBe(false)
            expect(controller.app.mainWindow.getMenuBar()).toBeNotNull()
            expect(frag.config.chromeMode).toBe(TabbedChromeMode.HYBRID)
            expect(frag.config.chromeStyle).toBe(TabbedChromeStyle.CHROMIUM)
            expect(frag.config.compactBarConfig.primaryField.mode).toBe(CompactPrimaryFieldMode.EDITABLE_TITLE)
            expect(frag.currentTabNavbar === frag.desktopChromeTray).toBe(true)
            expect(frag.commandBar.parent === frag.desktopChromeTray).toBe(true)
            expect(frag.findReplaceBar.parent === frag.desktopChromeTray).toBe(true)
            expect(frag.settingsPanel.parent === frag.desktopChromeTray).toBe(true)
            expect(frag.headerSlotContainer.style.height).toBeNull()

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
                expect(frag.tabNavbarSlotContainer.isVisible).toBe(true)
                expect(frag.statusBar.isVisible).toBe(true)
            }

            configurePlatformDisplay(widthPx = 390, heightPx = 844, densityDpi = 320, darkMode = true)
            frag.onResize(390, 844)
            GenericUiThreading.flushAllQueues()
            pumpMainLooper(16L)
            expect(frag.resolvedChromeMode).toBe(TabbedChromeMode.HYBRID)
            expect(frag.isCompactHybridChromeActive).toBe(true)
            expect(frag.isCompactMode).toBe(true)
            expect(frag.compactChromeBarContainer.isVisible).toBe(true)
            expect(frag.tabNavbarSlotContainer.isVisible).toBe(false)
            expect(frag.statusBar.isVisible).toBe(false)
            expect(frag.hasClass("pad-theme-dark")).toBe(true)

            // Compact tab switcher toggles tab overview grid cleanly
            padNode(frag.compactTabSelectorButton, "compactTabSelectorButton").performClick()
            GenericUiThreading.flushAllQueues()
            pumpMainLooper(16L)
            expect(frag.isMobileTabOverviewOpen).toBe(true)
            padNode(frag.compactTabSelectorButton, "compactTabSelectorButton").performClick()
            GenericUiThreading.flushAllQueues()
            pumpMainLooper(16L)
            expect(frag.isMobileTabOverviewOpen).toBe(false)

            configurePlatformDisplay(widthPx = 1180, heightPx = 760, densityDpi = 160, darkMode = false)
            frag.onResize(1180, 760)
            GenericUiThreading.flushAllQueues()
            pumpMainLooper(16L)
            expect(app.getResolvedTheme()).toBe(ThemeMode.LIGHT)
            expect(frag.hasClass("pad-theme-light")).toBe(true)
            expect(frag.isCompactHybridChromeActive).toBe(false)
            expect(frag.tabNavbarSlotContainer.isVisible).toBe(true)
            expect(frag.statusBar.isVisible).toBe(true)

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

        it("collapses to iOS bottom Glass / Android top compact chrome, edits & cancels document title, and compresses MenuBar with live sync") {
            val realFactory = GenericUI.activeFactory ?: run {
                val probe = launchFragment { object : Fragment() {} }.apply { create() }
                GenericUI.activeFactory!!.also { probe.destroy() }
            }
            val store = PreferenceStore.open("GenericUIPadJestTest_HybridCompact").apply { clear() }
            try {
                // iOS phone (390x844 @ 3x): bottom Liquid Glass compact bar, full-bleed editor, editable title & compressed menu
                runPadAppWithSimulatedTarget(
                    realFactory = realFactory,
                    store = store,
                    backendTarget = BackendTarget.IOS,
                    initialConfig = WindowConfiguration(
                        widthPx = 390,
                        heightPx = 844,
                        smallestScreenWidthDp = 390,
                        densityScale = 3.0f,
                        widthDp = 390,
                        heightDp = 844
                    )
                ) { app ->
                    val frag = app.fragment
                    expect(frag.isCompactHybridChromeActive).toBe(true)
                    expect(frag.resolvedCompactChromePlacement).toBe(CompactChromePlacement.BOTTOM)
                    expect(frag.compactChromeBarContainer.isVisible).toBe(true)
                    expect(frag.compactChromeBarContainer.isFloatingGlassChrome).toBe(true)
                    expect(frag.tabNavbarSlotContainer.isVisible).toBe(false)
                    expect(frag.statusBar.isVisible).toBe(false)

                    val activeEditor = frag.activeDocumentTabFragment!!.editorTextArea
                    expect(activeEditor.style.width).toEqual(CssLength.PERCENT_100)
                    expect(activeEditor.style.flexGrow).toBe(1f)

                    // Compact EDITABLE_TITLE field: verify configuration, Cancel revert, and Submit rename
                    val compactTitleField = findDescendants<TextField>(frag.compactChromeBarContainer).firstOrNull()
                    expect(compactTitleField).toBeNotNull()
                    expect(compactTitleField!!.value).toBe("CharG")
                    expect(compactTitleField.inputType).toBe(TextInputType.TITLE)
                    expect(compactTitleField.clearButtonMode).toBe(TextFieldClearButtonMode.WHILE_EDITING)
                    expect(compactTitleField.selectAllOnFocus).toBe(true)

                    compactTitleField.isFocused = true
                    compactTitleField.value = "Draft Unsaved Title"
                    val cancelBtn = findDescendants<Button>(frag.compactChromeBarContainer).firstOrNull { btn ->
                        btn.isVisible &&
                            btn !== frag.compactTabSelectorButton &&
                            btn !== frag.compactMenuBarButton
                    }
                    expect(cancelBtn).toBeNotNull()
                    cancelBtn!!.triggerClick()
                    GenericUiThreading.flushAllQueues()
                    expect(compactTitleField.isFocused).toBe(false)
                    expect(compactTitleField.value).toBe("CharG")
                    expect(frag.activeDocument?.title).toBe("CharG")

                    compactTitleField.isFocused = true
                    compactTitleField.value = "Architecture Notes"
                    compactTitleField.onSubmit?.invoke("Architecture Notes")
                    GenericUiThreading.flushAllQueues()
                    expect(frag.activeDocument?.title).toBe("Architecture Notes")
                    expect(frag.tabs.first { it.tabId == frag.activeTabId }.title).toBe("Architecture Notes")
                    expect(frag.activeDocumentTabFragment?.pageTitle).toBe("Architecture Notes - Notepad")
                    expect(frag.pageTitle).toBe("Architecture Notes - Notepad")
                    expect(app.mainWindow.getTitle()).toBe("Architecture Notes - Notepad")

                    // Compressed 3-line MenuBar: verify segmented sections, omitted desktop-only items, and live toggle sync
                    expect(frag.compactMenuBarButton.isVisible).toBe(true)
                    val compactContextMenu = frag.compactMenuBarButton.primaryContextMenu
                    expect(compactContextMenu).toBeNotNull()

                    frag.compactMenuBarButton.triggerClick()
                    GenericUiThreading.flushAllQueues()
                    val labels = collectCompactContextMenuLabels(compactContextMenu!!)
                    expect(labels).toContain("New Tab")
                    expect(labels).toContain("Find / Replace")
                    expect(labels).toContain("Word Wrap")
                    expect(labels).toContain("Spell Check")
                    expect(labels).toContain("Bold")
                    expect(labels).toContain("Markdown Mode")
                    expect(labels).toContain("Notepad Settings")

                    expect(labels.contains("Exit")).toBe(false)
                    expect(labels.contains("Save Session Settings")).toBe(false)
                    expect(labels.contains("Zoom In")).toBe(false)
                    expect(labels.contains("Zoom Out")).toBe(false)
                    expect(labels.contains("Restore Default Zoom")).toBe(false)
                    expect(labels.contains("Show Status Bar")).toBe(false)

                    val compactItems = collectCompactContextMenuItems(compactContextMenu)
                    val compactWordWrap = compactItems.first { it.getLabel() == "Word Wrap" } as CheckMenuItem
                    val compactMarkdown = compactItems.first { it.getLabel() == "Markdown Mode" } as CheckMenuItem
                    expect(compactWordWrap.isChecked()).toBe(true)
                    expect(compactMarkdown.isChecked()).toBe(false)

                    compactWordWrap.triggerClick()
                    GenericUiThreading.flushAllQueues()
                    expect(frag.sessionSettings.wordWrap).toBe(false)
                    expect(frag.wordWrapCheckBox.isChecked).toBe(false)
                    expect(app.wordWrapMenuItem.isChecked()).toBe(false)

                    compactMarkdown.triggerClick()
                    GenericUiThreading.flushAllQueues()
                    expect(frag.activeDocument?.mode).toBe(PadDocumentMode.MARKDOWN)
                    expect(app.markdownModeMenuItem.isChecked()).toBe(true)
                    expect(frag.activeDocumentTabFragment?.markdownPreviewPane?.isVisible).toBe(true)
                    compactContextMenu.hide()

                    // Toggle spell check from settings panel and verify re-opened compact menu reflects live state
                    frag.spellCheckCheckBox.performDefaultAction()
                    expect(app.spellCheckMenuItem.isChecked()).toBe(false)
                    frag.compactMenuBarButton.triggerClick()
                    GenericUiThreading.flushAllQueues()
                    val refreshedSpell = collectCompactContextMenuItems(compactContextMenu)
                        .first { it.getLabel() == "Spell Check" } as CheckMenuItem
                    expect(refreshedSpell.isChecked()).toBe(false)
                    compactContextMenu.hide()
                }

                // Android phone (1080x2400 @ 2.625f): TOP compact bar with StatusBar hidden
                runPadAppWithSimulatedTarget(
                    realFactory = realFactory,
                    store = store,
                    backendTarget = BackendTarget.Android,
                    initialConfig = WindowConfiguration(
                        widthPx = 1080,
                        heightPx = 2400,
                        smallestScreenWidthDp = 411,
                        densityScale = 2.625f
                    ),
                    customTitleCapabilities = TitleCapabilities(
                        isSupported = false,
                        supportsCustomTitleBar = false,
                        supportsCustomComponents = false,
                        titleBarRendersAsNavbar = true
                    )
                ) { app ->
                    val frag = app.fragment
                    expect(frag.isCompactHybridChromeActive).toBe(true)
                    expect(frag.resolvedCompactChromePlacement).toBe(CompactChromePlacement.TOP)
                    expect(frag.compactChromeBarContainer.isVisible).toBe(true)
                    expect(frag.tabNavbarSlotContainer.isVisible).toBe(false)
                    expect(frag.statusBar.isVisible).toBe(false)
                }

                // Standalone GenericUIPadFragment (mobile @MainAppFragment launch without GenericUIPadApp) retains MenuBar
                val standaloneFrag = GenericUIPadFragment(store)
                expect(standaloneFrag.getMenuBar()).toBeNotNull()
                standaloneFrag.updateViewportSize(390, 844)
                expect(standaloneFrag.compactMenuBarButton.isVisible).toBe(true)
            } finally {
                store.clear()
            }
        }
    }
}
