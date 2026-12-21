package com.nexustools.genericui.examples.pad

import com.nexustools.genericui.component.action.Button
import com.nexustools.genericui.component.action.Toolbar
import com.nexustools.genericui.component.form.CheckBox
import com.nexustools.genericui.component.form.Select
import com.nexustools.genericui.component.form.SelectOption
import com.nexustools.genericui.component.form.TextField
import com.nexustools.genericui.component.fragment.FragmentBundle
import com.nexustools.genericui.component.fragment.MainAppFragment
import com.nexustools.genericui.component.fragment.helper.CompactChromeBarConfig
import com.nexustools.genericui.component.fragment.helper.CompactChromePlacement
import com.nexustools.genericui.component.fragment.helper.CompactPrimaryFieldConfig
import com.nexustools.genericui.component.fragment.helper.CompactPrimaryFieldMode
import com.nexustools.genericui.component.fragment.helper.TabItemSpec
import com.nexustools.genericui.component.fragment.helper.TabbedChromeMode
import com.nexustools.genericui.component.fragment.helper.TabbedChromeStyle
import com.nexustools.genericui.component.fragment.helper.TabbedFragment
import com.nexustools.genericui.component.fragment.helper.TabbedFragmentConfig
import com.nexustools.genericui.component.layout.FlexBox
import com.nexustools.genericui.component.layout.HStack
import com.nexustools.genericui.component.layout.Spacer
import com.nexustools.genericui.component.layout.VStack
import com.nexustools.genericui.component.shell.Application
import com.nexustools.genericui.component.shell.CheckMenuItem
import com.nexustools.genericui.component.shell.Menu
import com.nexustools.genericui.component.shell.MenuBar
import com.nexustools.genericui.component.shell.MenuFlattenOptions
import com.nexustools.genericui.component.shell.MenuItem
import com.nexustools.genericui.component.system.PreferenceStore
import com.nexustools.genericui.component.system.StatusBar
import com.nexustools.genericui.component.typography.Badge
import com.nexustools.genericui.component.typography.Label
import com.nexustools.genericui.core.GenericUI
import com.nexustools.genericui.enums.bootstrap.AlignItems
import com.nexustools.genericui.enums.bootstrap.BootstrapSize
import com.nexustools.genericui.enums.bootstrap.BootstrapType
import com.nexustools.genericui.enums.bootstrap.FlexWrap
import com.nexustools.genericui.enums.bootstrap.SpacingScale
import com.nexustools.genericui.enums.form.TextFieldClearButtonMode
import com.nexustools.genericui.enums.form.TextInputType
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.res.DataUrlCodec
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.style.css.CssLength
import com.nexustools.genericui.style.theme.SystemThemeDetector
import com.nexustools.knode.codecs.ReadableByteBuffer
import com.nexustools.knode.codecs.WritableByteBuffer

/**
 * Primary multi-platform Tabbed Notepad [TabbedFragment] for `GenericUIPad` using
 * [TabbedChromeMode.HYBRID] and [TabbedChromeStyle.CHROMIUM]:
 * - Expanded Desktop / Tablet / Unfolded Foldable / iPadOS: Chromium tab strip + desktop command
 *   and formatting toolbar (`desktopChromeTray` mounted via `setTabNavbar`) + 6-column bottom status bar.
 * - Collapsed iOS Phone / iPadOS Slide Over (`CompactChromePlacement.BOTTOM`): floating Liquid Glass
 *   bar with compressed 3-line menu (`MenuBar`), editable centered document title (`EDITABLE_TITLE`),
 *   and tab overview switcher.
 * - Collapsed Android Phone / Folded Foldable (`CompactChromePlacement.TOP`): top docked compact
 *   bar with compressed menu, editable title, and tab count switcher.
 */
@MainAppFragment
open class GenericUIPadFragment(
    private val explicitPreferenceStore: PreferenceStore? = null
) : TabbedFragment(
    config = TabbedFragmentConfig(
        chromeMode = TabbedChromeMode.HYBRID,
        chromeStyle = TabbedChromeStyle.CHROMIUM,
        compactChromePlacement = CompactChromePlacement.PLATFORM_DEFAULT,
        glassChromeOnApple = true,
        mobileBreakpointWidthPx = 700,
        showNewTabButton = true,
        allowCloseLastTab = false,
        persistLastActiveTabKey = null,
        showTabSearchButton = true,
        connectActiveTabToNavbar = true,
        showTitleBarWindowIcon = false,
        compactBarConfig = CompactChromeBarConfig(
            primaryField = CompactPrimaryFieldConfig(
                mode = CompactPrimaryFieldMode.EDITABLE_TITLE,
                placeholder = "Document title",
                inputType = TextInputType.TITLE,
                clearButtonMode = TextFieldClearButtonMode.WHILE_EDITING,
                selectAllOnFocus = true,
                centerTextWhenUnfocused = true,
                expandToFullWidthOnFocus = true
            ),
            compressMenuBar = true,
            menuBarFlattenOptions = MenuFlattenOptions(includeSectionTitles = true),
            showTabSwitcherButton = true,
            defaultTabIconDataUrl = PAD_DOCUMENT_TAB_ICON_DATA_URL,
            overviewTitleSingular = "1 Document",
            overviewTitlePluralFormat = "%d Documents",
            overviewNewTabLabel = "+ New Document",
            overviewDoneLabel = "Done"
        )
    )
) {

    private val documentsById = linkedMapOf<String, PadDocument>()
    private val tabFragmentsById = linkedMapOf<String, PadDocumentTabFragment>()
    private var untitledCounter: Int = 1
    private var observedThemeApp: Application? = null
    private var statusBarExplicitlyEnabledInCompact: Boolean = false
    private val padThemeChangeListener: (ThemeMode) -> Unit = {
        syncPadThemeVisuals()
    }

    /** Current persisted session settings for the Notepad workspace. */
    var sessionSettings: PadSessionSettings = PadSessionSettings()
        private set

    /** Callback notified whenever document mode, active tab, or session settings change (used for live menu sync). */
    var onMenuStateChanged: (() -> Unit)? = null

    /** Optional host exit callback wired by desktop shells ([GenericUIPadApp]). */
    var onExitRequested: (() -> Unit)? = null

    val wordWrapMenuItem: CheckMenuItem = CheckMenuItem(
        label = "Word Wrap",
        checked = sessionSettings.wordWrap
    ) { checked ->
        setWordWrapEnabled(checked)
    }

    val spellCheckMenuItem: CheckMenuItem = CheckMenuItem(
        label = "Spell Check",
        checked = sessionSettings.spellCheckEnabled
    ) { checked ->
        setSpellCheckEnabled(checked)
    }

    val markdownModeMenuItem: CheckMenuItem = CheckMenuItem(
        label = "Markdown Mode",
        checked = false
    ) { checked ->
        setActiveDocumentMode(
            if (checked) PadDocumentMode.MARKDOWN else PadDocumentMode.PLAIN_TEXT
        )
    }

    val showStatusBarMenuItem: CheckMenuItem = CheckMenuItem(
        label = "Show Status Bar",
        checked = sessionSettings.showStatusBar
    ) { checked ->
        setStatusBarVisible(checked)
    }.apply {
        omitOnCompactMobile = true
    }

    /** Primary Notepad [MenuBar] shared across desktop window chrome and mobile compressed 3-line menu. */
    val notepadMenuBar: MenuBar = buildNotepadMenuBar()

    /** Synchronizes checkable [MenuBar] items with live session and active document state. */
    fun syncMenuCheckStates() {
        val settings = sessionSettings
        if (wordWrapMenuItem.isChecked() != settings.wordWrap) {
            wordWrapMenuItem.setChecked(settings.wordWrap)
        }
        if (spellCheckMenuItem.isChecked() != settings.spellCheckEnabled) {
            spellCheckMenuItem.setChecked(settings.spellCheckEnabled)
        }
        if (showStatusBarMenuItem.isChecked() != settings.showStatusBar) {
            showStatusBarMenuItem.setChecked(settings.showStatusBar)
        }
        val isMarkdown = activeDocument?.mode == PadDocumentMode.MARKDOWN
        if (markdownModeMenuItem.isChecked() != isMarkdown) {
            markdownModeMenuItem.setChecked(isMarkdown)
        }
    }

    private fun notifyMenuStateChanged() {
        syncMenuCheckStates()
        onMenuStateChanged?.invoke()
    }

    private fun buildNotepadMenuBar(): MenuBar {
        val fileMenu = Menu("File")
            .addItem(MenuItem("New Tab", shortcutText = "Ctrl+N") {
                requestNewTab()
            })
            .addItem(MenuItem("Close Tab", shortcutText = "Ctrl+W") {
                activeTabId?.let { closeTab(it) }
            })
            .addSeparator()
            .addItem(
                MenuItem("Save Session Settings", shortcutText = "Ctrl+S") {
                    saveSessionSettingsToPreferences()
                }.apply {
                    omitOnCompactMobile = true
                }
            )
            .addSeparator()
            .addItem(
                MenuItem("Exit") {
                    onExitRequested?.invoke()
                }.apply {
                    omitOnCompactMobile = true
                }
            )

        val editMenu = Menu("Edit")
            .addItem(MenuItem("Find / Replace", shortcutText = "Ctrl+F") {
                toggleFindReplaceBar()
            })
            .addSeparator()
            .addItem(wordWrapMenuItem)
            .addItem(spellCheckMenuItem)

        val formatMenu = Menu("Format")
            .addItem(MenuItem("Bold", shortcutText = "Ctrl+B") {
                applyFormatToActiveTab(PadFormatAction.BOLD)
            })
            .addItem(MenuItem("Italic", shortcutText = "Ctrl+I") {
                applyFormatToActiveTab(PadFormatAction.ITALIC)
            })
            .addItem(MenuItem("Strikethrough") {
                applyFormatToActiveTab(PadFormatAction.STRIKETHROUGH)
            })
            .addSeparator()
            .addItem(MenuItem("Insert Link") {
                applyFormatToActiveTab(PadFormatAction.LINK)
            })
            .addItem(MenuItem("Insert Table") {
                applyFormatToActiveTab(PadFormatAction.TABLE)
            })
            .addItem(MenuItem("Clear Formatting") {
                applyFormatToActiveTab(PadFormatAction.CLEAR_FORMATTING)
            })
            .addSeparator()
            .addItem(markdownModeMenuItem)

        val viewMenu = Menu("View")
            .addItem(
                MenuItem("Zoom In", shortcutText = "Ctrl+Plus") {
                    zoomIn()
                }.apply {
                    omitOnCompactMobile = true
                }
            )
            .addItem(
                MenuItem("Zoom Out", shortcutText = "Ctrl+Minus") {
                    zoomOut()
                }.apply {
                    omitOnCompactMobile = true
                }
            )
            .addItem(
                MenuItem("Restore Default Zoom", shortcutText = "Ctrl+0") {
                    resetZoom()
                }.apply {
                    omitOnCompactMobile = true
                }
            )
            .addSeparator()
            .addItem(showStatusBarMenuItem)
            .addItem(MenuItem("Notepad Settings") {
                toggleSettingsPanel()
            })

        return MenuBar()
            .addMenu(fileMenu)
            .addMenu(editMenu)
            .addMenu(formatMenu)
            .addMenu(viewMenu)
    }

    override fun getPreferenceStore(): PreferenceStore {
        return explicitPreferenceStore ?: super.getPreferenceStore()
    }

    /** Snapshot of all open [PadDocument]s in tab strip order. */
    val openDocuments: List<PadDocument>
        get() = tabs.mapNotNull { documentsById[it.tabId] }

    /** Currently active [PadDocument], or `null` if no tab is active. */
    val activeDocument: PadDocument?
        get() = activeTabId?.let { documentsById[it] }

    /** Currently active [PadDocumentTabFragment], or `null` if no tab is active. */
    val activeDocumentTabFragment: PadDocumentTabFragment?
        get() = activeTabId?.let { tabFragmentsById[it] } ?: (activeFragment as? PadDocumentTabFragment)

    // --- Desktop Toolbar Tray (Mounted via setTabNavbar) ---

    val desktopChromeTray: VStack = VStack(gapPx = 0).apply {
        addClass("pad-desktop-tray")
        style.width = CssLength.PERCENT_100
    }

    val commandBar: Toolbar = Toolbar().apply {
        addClass("pad-command-bar")
        style.width = CssLength.PERCENT_100
    }

    val newDocumentButton: Button = Button("New Doc", type = BootstrapType.SECONDARY, size = BootstrapSize.SM, outline = true).apply {
        addClass("pad-new-doc-btn")
        tooltipText = "New Document"
    }

    // Center rich formatting controls
    val headingSelect: Select = Select(
        options = listOf(
            SelectOption("BODY", "Body"),
            SelectOption("H1", "H1"),
            SelectOption("H2", "H2"),
            SelectOption("H3", "H3")
        ),
        selectedValue = "H1"
    ).apply {
        addClass("pad-heading-select")
        style.width = CssLength.px(64)
    }

    val listSelect: Select = Select(
        options = listOf(
            SelectOption("BULLET", "• Bullet"),
            SelectOption("NUMBERED", "1. Numbered")
        ),
        selectedValue = "BULLET"
    ).apply {
        addClass("pad-list-select")
        style.width = CssLength.px(104)
    }

    val bulletListButton: Button = Button("• List", type = BootstrapType.SECONDARY, size = BootstrapSize.SM, outline = true)
    val numberedListButton: Button = Button("1. List", type = BootstrapType.SECONDARY, size = BootstrapSize.SM, outline = true)
    val boldButton: Button = Button("B", type = BootstrapType.SECONDARY, size = BootstrapSize.SM, outline = true)
    val italicButton: Button = Button("I", type = BootstrapType.SECONDARY, size = BootstrapSize.SM, outline = true)
    val strikethroughButton: Button = Button("S", type = BootstrapType.SECONDARY, size = BootstrapSize.SM, outline = true)
    val linkButton: Button = Button("Link", type = BootstrapType.SECONDARY, size = BootstrapSize.SM, outline = true)
    val tableButton: Button = Button("Table", type = BootstrapType.SECONDARY, size = BootstrapSize.SM, outline = true)
    val clearFormattingButton: Button = Button("Clear", type = BootstrapType.SECONDARY, size = BootstrapSize.SM, outline = true)
    val modeToggleButton: Button = Button("Markdown", type = BootstrapType.INFO, size = BootstrapSize.SM, outline = true)

    // Right action controls
    val findToggleButton: Button = Button("Find", type = BootstrapType.SECONDARY, size = BootstrapSize.SM, outline = true)
    val whatsNewBellButton: Button = Button("Alerts", type = BootstrapType.SECONDARY, size = BootstrapSize.SM, outline = true)
    val settingsGearButton: Button = Button("Settings", type = BootstrapType.SECONDARY, size = BootstrapSize.SM, outline = true)
    val notificationBadge: Badge = Badge("Win11 Pad", type = BootstrapType.INFO, pill = true).apply {
        isVisible = false
    }

    // --- Collapsible Find & Replace Bar ---

    private var _findQuery: String = ""
    var findQuery: String
        get() = _findQuery
        set(value) {
            _findQuery = value
            if (findQueryField.value != value) {
                findQueryField.value = value
            }
        }

    private var _replaceText: String = ""
    var replaceText: String
        get() = _replaceText
        set(value) {
            _replaceText = value
            if (replaceTextField.value != value) {
                replaceTextField.value = value
            }
        }

    val findReplaceBar: HStack = HStack(gap = SpacingScale.S2).apply {
        addClass("pad-find-replace-bar")
        bootstrap.flexWrap = FlexWrap.WRAP
        bootstrap.alignItems = AlignItems.CENTER
        style.width = CssLength.PERCENT_100
        isVisible = false
    }
    val findQueryField: TextField = TextField(value = "", placeholder = "Find in document...")
    val replaceTextField: TextField = TextField(value = "", placeholder = "Replace with...")
    val findNextButton: Button = Button("Find Next", type = BootstrapType.PRIMARY, size = BootstrapSize.SM)
    val replaceAllButton: Button = Button("Replace All", type = BootstrapType.SUCCESS, size = BootstrapSize.SM)
    val findStatusLabel: Label = Label("0 matches")

    // --- Collapsible Settings Panel ---

    val settingsPanel: HStack = HStack(gap = SpacingScale.S3).apply {
        addClass("pad-settings-panel")
        bootstrap.flexWrap = FlexWrap.WRAP
        bootstrap.alignItems = AlignItems.CENTER
        style.width = CssLength.PERCENT_100
        isVisible = false
    }
    val wordWrapCheckBox: CheckBox = CheckBox(label = "Word wrap", checked = true, switchStyle = true)
    val spellCheckCheckBox: CheckBox = CheckBox(label = "Spell check", checked = true, switchStyle = true)
    val statusBarCheckBox: CheckBox = CheckBox(label = "Status bar", checked = true, switchStyle = true)

    // --- 6-Column Bottom Status Bar ---

    val statusBar: StatusBar = StatusBar().apply {
        addClass("pad-status-bar")
    }
    val cursorStatusLabel: Label = Label("Ln 1, Col 343").apply {
        addClass("pad-status-cell")
        style.width = CssLength.px(210)
    }
    val charCountStatusLabel: Label = Label("342 characters").apply {
        addClass("pad-status-cell")
        style.width = CssLength.px(210)
    }
    val modeStatusLabel: Label = Label("Plain text").apply {
        addClass("pad-status-cell")
        style.width = CssLength.px(180)
    }
    val zoomStatusLabel: Label = Label("100%").apply {
        addClass("pad-status-cell")
        style.width = CssLength.px(140)
    }
    val lineEndingStatusLabel: Label = Label("Windows (CRLF)").apply {
        addClass("pad-status-cell")
        style.width = CssLength.px(220)
    }
    val encodingStatusLabel: Label = Label("UTF-8").apply {
        addClass("pad-status-cell")
        style.width = CssLength.px(140)
    }

    init {
        addClass("genericui-pad-root")
        pageTitle = "CharG - Notepad"
        buildChromeAndToolbars()
        wireCommandAndFindEvents()
        populateInitialSixWindows11Tabs()
        setMenuBar(notepadMenuBar)
        syncMenuCheckStates()
        syncPadThemeVisuals()
        syncDesktopTabStripStyles()
        syncStatusBarVisibility()
        syncStatusBarFromActiveDocument()
    }

    override fun resolveCompactPrimaryFieldText(tab: TabItemSpec): String =
        documentsById[tab.tabId]?.title ?: tab.title

    override fun commitCompactPrimaryFieldValue(tab: TabItemSpec, value: String): Boolean {
        renameDocument(tab.tabId, value)
        return true
    }

    override fun onCreate(savedState: FragmentBundle?) {
        super.onCreate(savedState)
        if (tabCount == 0) {
            populateInitialSixWindows11Tabs()
        }
        syncPadThemeVisuals()
        syncDesktopTabStripStyles()
        syncStatusBarVisibility()
        syncStatusBarFromActiveDocument()
    }

    override fun onStart() {
        super.onStart()
        val nextApp = (application as? Application) ?: Application.current
        if (observedThemeApp !== nextApp) {
            observedThemeApp?.removeThemeChangeListener(padThemeChangeListener)
            observedThemeApp = nextApp
            nextApp?.addThemeChangeListener(padThemeChangeListener)
        }
        syncPadThemeVisuals()
        syncStatusBarVisibility()
    }

    override fun onDestroy() {
        observedThemeApp?.removeThemeChangeListener(padThemeChangeListener)
        observedThemeApp = null
        super.onDestroy()
    }

    override fun onResize(viewportWidth: Int, viewportHeight: Int) {
        super.onResize(viewportWidth, viewportHeight)
        syncDesktopTabStripStyles()
        syncStatusBarVisibility()
    }

    private fun buildChromeAndToolbars() {
        val leadingActionsGroup = HStack(gap = SpacingScale.S1).apply {
            addClass("pad-menu-triggers")
            bootstrap.alignItems = AlignItems.CENTER
            style.flexShrink = 0f
            addChild(newDocumentButton)
        }

        val centerFormattingGroup = HStack(gap = SpacingScale.S1).apply {
            addClass("pad-format-toolbar")
            bootstrap.flexWrap = FlexWrap.WRAP
            bootstrap.alignItems = AlignItems.CENTER
            style.flexGrow = 1f
            style.minWidth = CssLength.ZERO
            addChild(headingSelect)
            addChild(listSelect)
            addChild(bulletListButton)
            addChild(numberedListButton)
            addChild(boldButton)
            addChild(italicButton)
            addChild(strikethroughButton)
            addChild(linkButton)
            addChild(tableButton)
            addChild(clearFormattingButton)
            addChild(modeToggleButton)
        }

        val rightActionsGroup = HStack(gap = SpacingScale.S1).apply {
            addClass("pad-right-actions")
            bootstrap.alignItems = AlignItems.CENTER
            style.flexShrink = 0f
            addChild(findToggleButton)
            addChild(whatsNewBellButton)
            addChild(notificationBadge)
            addChild(settingsGearButton)
        }

        commandBar.addChild(leadingActionsGroup)
        commandBar.addChild(Spacer(weight = 0.25f))
        commandBar.addChild(centerFormattingGroup)
        commandBar.addChild(Spacer(weight = 0.25f))
        commandBar.addChild(rightActionsGroup)

        findReplaceBar.addChild(Label("Find:"))
        findReplaceBar.addChild(findQueryField)
        findReplaceBar.addChild(Label("Replace:"))
        findReplaceBar.addChild(replaceTextField)
        findReplaceBar.addChild(findNextButton)
        findReplaceBar.addChild(replaceAllButton)
        findReplaceBar.addChild(findStatusLabel)

        settingsPanel.addChild(Label("Notepad Settings:"))
        settingsPanel.addChild(wordWrapCheckBox)
        settingsPanel.addChild(spellCheckCheckBox)
        settingsPanel.addChild(statusBarCheckBox)

        desktopChromeTray.addChild(commandBar)
        desktopChromeTray.addChild(findReplaceBar)
        desktopChromeTray.addChild(settingsPanel)
        setTabNavbar(desktopChromeTray)

        // Mount 6-column bottom status bar cells directly inside statusBar so all 6 columns span the bar
        statusBar.addChild(cursorStatusLabel)
        statusBar.addChild(charCountStatusLabel)
        statusBar.addChild(modeStatusLabel)
        statusBar.addChild(zoomStatusLabel)
        statusBar.addChild(lineEndingStatusLabel)
        statusBar.addChild(encodingStatusLabel)
        addChild(statusBar)
    }

    private fun wireCommandAndFindEvents() {
        onNewTabRequested = {
            createAndRegisterTabSpec(
                PadDocument(
                    docId = "tab-untitled-${untitledCounter++}",
                    title = "Untitled",
                    content = "",
                    isModified = false,
                    cursorLine = 1,
                    cursorCol = 1,
                    zoomPercent = sessionSettings.defaultZoomPercent,
                    lineEnding = PadLineEnding.WINDOWS_CRLF,
                    encoding = sessionSettings.defaultEncoding,
                    mode = PadDocumentMode.PLAIN_TEXT
                )
            )
        }

        onActiveTabChanged = { tabId, _, _ ->
            if (tabId != null) {
                sessionSettings = sessionSettings.copy(
                    activeTabId = tabId,
                    openTabCount = tabCount
                )
            }
            syncDesktopTabStripStyles()
            syncStatusBarFromActiveDocument()
            notifyMenuStateChanged()
        }

        onTabOpened = { _ ->
            sessionSettings = sessionSettings.copy(openTabCount = tabCount)
            syncDesktopTabStripStyles()
            notifyMenuStateChanged()
        }

        onTabClosed = { closedSpec ->
            documentsById.remove(closedSpec.tabId)
            tabFragmentsById.remove(closedSpec.tabId)
            sessionSettings = sessionSettings.copy(
                activeTabId = activeTabId ?: "",
                openTabCount = tabCount
            )
            syncDesktopTabStripStyles()
            syncStatusBarFromActiveDocument()
            notifyMenuStateChanged()
        }

        onChromeLayoutSynced = {
            syncPadThemeVisuals()
            syncStatusBarVisibility()
        }

        newDocumentButton.setOnClick {
            requestNewTab()
        }

        headingSelect.onSelectionChanged = { selected ->
            when (selected) {
                "H1" -> applyFormatToActiveTab(PadFormatAction.HEADING_1)
                "H2" -> applyFormatToActiveTab(PadFormatAction.HEADING_2)
                "H3" -> applyFormatToActiveTab(PadFormatAction.HEADING_3)
                "BODY" -> applyFormatToActiveTab(PadFormatAction.CLEAR_FORMATTING)
            }
        }

        listSelect.onSelectionChanged = { selected ->
            when (selected) {
                "BULLET" -> applyFormatToActiveTab(PadFormatAction.BULLET_LIST)
                "NUMBERED" -> applyFormatToActiveTab(PadFormatAction.NUMBERED_LIST)
            }
        }

        bulletListButton.setOnClick {
            applyFormatToActiveTab(PadFormatAction.BULLET_LIST)
        }
        numberedListButton.setOnClick {
            applyFormatToActiveTab(PadFormatAction.NUMBERED_LIST)
        }
        boldButton.setOnClick {
            applyFormatToActiveTab(PadFormatAction.BOLD)
        }
        italicButton.setOnClick {
            applyFormatToActiveTab(PadFormatAction.ITALIC)
        }
        strikethroughButton.setOnClick {
            applyFormatToActiveTab(PadFormatAction.STRIKETHROUGH)
        }
        linkButton.setOnClick {
            applyFormatToActiveTab(PadFormatAction.LINK)
        }
        tableButton.setOnClick {
            applyFormatToActiveTab(PadFormatAction.TABLE)
        }
        clearFormattingButton.setOnClick {
            applyFormatToActiveTab(PadFormatAction.CLEAR_FORMATTING)
        }
        modeToggleButton.setOnClick {
            toggleActiveDocumentMode()
        }

        findToggleButton.setOnClick {
            toggleFindReplaceBar()
        }
        whatsNewBellButton.setOnClick {
            notificationBadge.isVisible = !notificationBadge.isVisible
        }
        settingsGearButton.setOnClick {
            toggleSettingsPanel()
        }

        findQueryField.onValueChanged = { updated ->
            _findQuery = updated
        }
        replaceTextField.onValueChanged = { updated ->
            _replaceText = updated
        }
        findNextButton.setOnClick {
            findNext()
        }
        replaceAllButton.setOnClick {
            replaceAll()
        }

        wordWrapCheckBox.onCheckedChanged = { checked ->
            setWordWrapEnabled(checked)
        }
        spellCheckCheckBox.onCheckedChanged = { checked ->
            setSpellCheckEnabled(checked)
        }
        statusBarCheckBox.onCheckedChanged = { checked ->
            setStatusBarVisible(checked)
        }
    }

    private fun populateInitialSixWindows11Tabs() {
        val initialDocs = listOf(
            PadDocument(
                docId = "tab-is",
                title = "is",
                content = "is a lightweight cross-platform component note in Notepad.",
                isModified = true
            ),
            PadDocument(
                docId = "tab-pink",
                title = "pink",
                content = "pink accent theme tokens: #F472B6, #EC4899, #DB2777",
                isModified = true
            ),
            PadDocument(
                docId = "tab-eq",
                title = "=== E",
                content = "=== Execution Plan & Multi-Backend Verification ===",
                isModified = true
            ),
            PadDocument(
                docId = "tab-include",
                title = "include",
                content = "includeBuild(\"../../..\")\nrootProject.name = \"genericui-pad\"",
                isModified = true
            ),
            PadDocument(
                docId = "tab-ive-cre",
                title = "I've cre",
                content = "I've created the multi-tab Notepad workspace with rich Markdown formatting.",
                isModified = true
            ),
            PadDocument(
                docId = CHARGEN_TAB_ID,
                title = "CharG",
                content = CHARGEN_TAB_CONTENT,
                isModified = true,
                cursorLine = 1,
                cursorCol = 343,
                zoomPercent = 100,
                lineEnding = PadLineEnding.WINDOWS_CRLF,
                encoding = "UTF-8",
                mode = PadDocumentMode.PLAIN_TEXT,
                spellCheckFindings = listOf("CharGenView", "DCGame")
            )
        )

        for (doc in initialDocs) {
            val spec = createAndRegisterTabSpec(doc)
            val isCharGen = (doc.docId == CHARGEN_TAB_ID)
            openTab(spec, selectImmediately = isCharGen)
        }
        sessionSettings = sessionSettings.copy(
            activeTabId = activeTabId ?: CHARGEN_TAB_ID,
            openTabCount = tabCount
        )
    }

    private fun createAndRegisterTabSpec(initialDoc: PadDocument): TabItemSpec {
        val tabFrag = PadDocumentTabFragment(
            initialDocument = initialDoc,
            initialSpellCheckEnabled = sessionSettings.spellCheckEnabled
        ).apply {
            setWordWrap(sessionSettings.wordWrap)
        }
        documentsById[initialDoc.docId] = tabFrag.document
        tabFragmentsById[initialDoc.docId] = tabFrag

        tabFrag.onDocumentChanged = { updatedDoc ->
            documentsById[updatedDoc.docId] = updatedDoc
            updateTabBadge(updatedDoc.docId, if (updatedDoc.isModified) "•" else null)
            syncDesktopTabStripStyles()
            if (activeTabId == updatedDoc.docId) {
                syncStatusBarFromDocument(updatedDoc)
            }
            notifyMenuStateChanged()
        }

        return TabItemSpec(
            tabId = initialDoc.docId,
            title = initialDoc.title,
            subtitle = "${tabFrag.document.characterCount} chars",
            badgeText = if (initialDoc.isModified) "•" else null,
            iconUrl = PAD_DOCUMENT_TAB_ICON_DATA_URL,
            tintIconToTheme = true,
            closable = true,
            pinned = false,
            fragmentFactory = { tabFrag }
        )
    }

    /**
     * Renames the document with [docId] to [newTitle], updating [documentsById],
     * [PadDocumentTabFragment], the tab strip, compact title field, `pageTitle`, and host window title.
     */
    fun renameDocument(docId: String, newTitle: String): Boolean {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return false
        val existingDoc = documentsById[docId] ?: return false
        val updatedDoc = existingDoc.copy(title = trimmed)
        documentsById[docId] = updatedDoc
        tabFragmentsById[docId]?.updateTitle(trimmed)
        updateTabTitle(docId, trimmed)
        if (activeTabId == docId) {
            val windowTitle = "$trimmed - Notepad"
            pageTitle = windowTitle
            (hostingWindow ?: (application as? Application)?.mainWindow)?.setTitle(windowTitle)
        }
        notifyMenuStateChanged()
        return true
    }

    /**
     * Enables or disables word wrap across all open document tabs and persists [sessionSettings].
     */
    fun setWordWrapEnabled(enabled: Boolean) {
        if (wordWrapCheckBox.isChecked != enabled) {
            wordWrapCheckBox.isChecked = enabled
        }
        for (frag in tabFragmentsById.values) {
            frag.setWordWrap(enabled)
        }
        updateSessionSettings(sessionSettings.copy(wordWrap = enabled))
    }

    /**
     * Enables or disables spell-check identifier detection across all open tabs and persists [sessionSettings].
     */
    fun setSpellCheckEnabled(enabled: Boolean) {
        if (spellCheckCheckBox.isChecked != enabled) {
            spellCheckCheckBox.isChecked = enabled
        }
        for (frag in tabFragmentsById.values) {
            frag.setSpellCheck(enabled)
        }
        updateSessionSettings(sessionSettings.copy(spellCheckEnabled = enabled))
    }

    /**
     * Shows or hides the bottom status bar and persists [sessionSettings].
     */
    fun setStatusBarVisible(visible: Boolean) {
        if (isCompactHybridChromeActive) {
            statusBarExplicitlyEnabledInCompact = visible
        }
        if (statusBarCheckBox.isChecked != visible) {
            statusBarCheckBox.isChecked = visible
        }
        updateSessionSettings(sessionSettings.copy(showStatusBar = visible))
    }

    /**
     * Applies [action] to the currently active document tab and returns the updated document text.
     */
    fun applyFormatToActiveTab(action: PadFormatAction): String {
        val frag = activeDocumentTabFragment ?: return ""
        val updated = frag.applyFormatAction(action)
        syncStatusBarFromActiveDocument()
        return updated
    }

    /**
     * Toggles the Find & Replace bar visibility and returns the new visibility state.
     */
    fun toggleFindReplaceBar(): Boolean {
        findReplaceBar.isVisible = !findReplaceBar.isVisible
        return findReplaceBar.isVisible
    }

    /**
     * Toggles the Settings panel visibility and returns the new visibility state.
     */
    fun toggleSettingsPanel(): Boolean {
        settingsPanel.isVisible = !settingsPanel.isVisible
        return settingsPanel.isVisible
    }

    /**
     * Searches for [query] in the active tab, updating the cursor position and status label.
     *
     * @return 0-based index of the match, or `-1` if not found.
     */
    fun findNext(query: String = findQuery): Int {
        if (findQuery != query) {
            findQuery = query
        }
        val frag = activeDocumentTabFragment ?: return -1
        val matchIdx = frag.findNext(query)
        findStatusLabel.text = if (matchIdx >= 0) "Match at index $matchIdx" else "No matches"
        syncStatusBarFromActiveDocument()
        return matchIdx
    }

    /**
     * Replaces all occurrences of [query] with [replacement] in the active document tab.
     *
     * @return Number of replaced occurrences.
     */
    fun replaceAll(query: String = findQuery, replacement: String = replaceText): Int {
        if (findQuery != query) {
            findQuery = query
        }
        if (replaceText != replacement) {
            replaceText = replacement
        }
        val frag = activeDocumentTabFragment ?: return 0
        val count = frag.replaceAll(query, replacement)
        findStatusLabel.text = "Replaced $count occurrence(s)"
        syncStatusBarFromActiveDocument()
        return count
    }

    /**
     * Increases the zoom percentage of the active tab by [step] (default `10%`).
     */
    fun zoomIn(step: Int = 10): Int {
        val frag = activeDocumentTabFragment ?: return 100
        frag.setZoomPercent(frag.document.zoomPercent + step)
        syncStatusBarFromActiveDocument()
        return frag.document.zoomPercent
    }

    /**
     * Decreases the zoom percentage of the active tab by [step] (default `10%`).
     */
    fun zoomOut(step: Int = 10): Int {
        val frag = activeDocumentTabFragment ?: return 100
        frag.setZoomPercent(frag.document.zoomPercent - step)
        syncStatusBarFromActiveDocument()
        return frag.document.zoomPercent
    }

    /**
     * Resets the zoom percentage of the active tab to `100%`.
     */
    fun resetZoom(): Int {
        val frag = activeDocumentTabFragment ?: return 100
        frag.setZoomPercent(100)
        syncStatusBarFromActiveDocument()
        return frag.document.zoomPercent
    }

    /**
     * Sets the active tab's [PadDocumentMode] to [mode].
     */
    fun setActiveDocumentMode(mode: PadDocumentMode): PadDocumentMode {
        val frag = activeDocumentTabFragment ?: return PadDocumentMode.PLAIN_TEXT
        frag.setDocumentMode(mode)
        syncStatusBarFromActiveDocument()
        notifyMenuStateChanged()
        return mode
    }

    /**
     * Toggles the active tab between [PadDocumentMode.PLAIN_TEXT] and [PadDocumentMode.MARKDOWN].
     */
    fun toggleActiveDocumentMode(): PadDocumentMode {
        val frag = activeDocumentTabFragment ?: return PadDocumentMode.PLAIN_TEXT
        val nextMode = if (frag.document.mode == PadDocumentMode.PLAIN_TEXT) {
            PadDocumentMode.MARKDOWN
        } else {
            PadDocumentMode.PLAIN_TEXT
        }
        return setActiveDocumentMode(nextMode)
    }

    /**
     * Updates the active tab's line-ending convention (`WINDOWS_CRLF`, `UNIX_LF`, or `CLASSIC_MAC_CR`).
     */
    fun setActiveDocumentLineEnding(lineEnding: PadLineEnding) {
        val frag = activeDocumentTabFragment ?: return
        frag.setLineEnding(lineEnding)
        syncStatusBarFromActiveDocument()
    }

    /**
     * Exports the content of [docId] into [writable] (e.g. a [WritableByteBuffer]) using its configured line endings.
     *
     * @return Number of UTF-8 bytes written.
     */
    fun exportDocumentToWritable(
        docId: String = activeTabId ?: CHARGEN_TAB_ID,
        writable: WritableByteBuffer
    ): Int {
        val doc = documentsById[docId] ?: return 0
        val normalized = doc.content.replace("\r\n", "\n").replace('\r', '\n')
        val formattedText = if (doc.lineEnding == PadLineEnding.UNIX_LF) {
            normalized
        } else {
            normalized.replace("\n", doc.lineEnding.sequence)
        }
        val bytes = formattedText.encodeToByteArray()
        writable.writeBytes(bytes, 0, bytes.size)
        return bytes.size
    }

    /**
     * Convenience helper that exports [docId] directly into a new [WritableByteBuffer].
     */
    fun exportDocumentToByteBuffer(docId: String = activeTabId ?: CHARGEN_TAB_ID): WritableByteBuffer {
        val buffer = WritableByteBuffer()
        exportDocumentToWritable(docId, buffer)
        return buffer
    }

    /**
     * Imports a document from a [ReadableByteBuffer], opens it in a new tab,
     * and selects it immediately.
     */
    fun importDocumentFromReadable(
        title: String,
        readable: ReadableByteBuffer
    ): PadDocument {
        val rawText = readable.nextString(readable.remaining, "utf8")
        val detectedEnding = when {
            rawText.contains("\r\n") -> PadLineEnding.WINDOWS_CRLF
            rawText.contains('\r') -> PadLineEnding.CLASSIC_MAC_CR
            else -> PadLineEnding.UNIX_LF
        }
        val normalizedContent = rawText.replace("\r\n", "\n").replace('\r', '\n')
        val (endLine, endCol) = PadDocument.computeEndCursorPosition(normalizedContent)
        val docId = "tab-import-${untitledCounter++}"
        val importedDoc = PadDocument(
            docId = docId,
            title = title,
            content = normalizedContent,
            isModified = false,
            cursorLine = endLine,
            cursorCol = endCol,
            zoomPercent = sessionSettings.defaultZoomPercent,
            lineEnding = detectedEnding,
            encoding = sessionSettings.defaultEncoding,
            mode = if (title.endsWith(".md", ignoreCase = true)) PadDocumentMode.MARKDOWN else PadDocumentMode.PLAIN_TEXT
        )
        val spec = createAndRegisterTabSpec(importedDoc)
        openAndSelectTab(spec)
        return documentsById[docId] ?: importedDoc
    }

    /**
     * Updates and persists [newSettings] to [getPreferenceStore] under `"pad.settings"`.
     */
    fun updateSessionSettings(newSettings: PadSessionSettings): PadSessionSettings {
        applySessionSettings(newSettings)
        saveSessionSettingsToPreferences()
        return sessionSettings
    }

    /**
     * Persists [sessionSettings] to [getPreferenceStore] under `"pad.settings"`.
     */
    fun saveSessionSettingsToPreferences(): PadSessionSettings {
        val current = sessionSettings.copy(
            activeTabId = activeTabId ?: sessionSettings.activeTabId,
            openTabCount = tabCount
        )
        sessionSettings = current
        PadSessionSettings.saveToStore(getPreferenceStore(), current)
        return current
    }

    /**
     * Restores [PadSessionSettings] from [getPreferenceStore] (`"pad.settings"`) and applies them.
     */
    fun loadSessionSettingsFromPreferences(): PadSessionSettings {
        val loaded = PadSessionSettings.loadFromStore(getPreferenceStore(), sessionSettings)
        applySessionSettings(loaded)
        return loaded
    }

    /**
     * Exports [sessionSettings] into [writable] using [com.nexustools.knode.codecs.BinaryJson].
     */
    fun exportSessionSettingsToWritable(writable: WritableByteBuffer) {
        PadSessionSettings.exportToWritable(sessionSettings, writable)
    }

    /**
     * Imports [PadSessionSettings] from [readable] using [com.nexustools.knode.codecs.BinaryJson] and applies them.
     */
    fun importSessionSettingsFromReadable(readable: ReadableByteBuffer): PadSessionSettings {
        val loaded = PadSessionSettings.importFromReadable(readable, sessionSettings)
        applySessionSettings(loaded)
        return loaded
    }

    private fun applySessionSettings(loaded: PadSessionSettings) {
        sessionSettings = loaded
        wordWrapCheckBox.isChecked = loaded.wordWrap
        spellCheckCheckBox.isChecked = loaded.spellCheckEnabled
        statusBarCheckBox.isChecked = loaded.showStatusBar
        for (frag in tabFragmentsById.values) {
            frag.setWordWrap(loaded.wordWrap)
            frag.setSpellCheck(loaded.spellCheckEnabled)
        }
        if (loaded.activeTabId.isNotBlank() && tabs.any { it.tabId == loaded.activeTabId }) {
            selectTab(loaded.activeTabId)
        }
        syncStatusBarVisibility()
        syncStatusBarFromActiveDocument()
        notifyMenuStateChanged()
    }

    private fun isAppleBackend(): Boolean =
        (resolveActiveFactory() ?: GenericUI.activeFactory)?.backendTarget?.isApple == true

    private fun isAppleGlassChromeActive(): Boolean =
        config.glassChromeOnApple && isAppleBackend()

    private fun isDarkThemeActive(): Boolean {
        val resolved = ((application as? Application) ?: Application.current)?.getResolvedTheme()
            ?: SystemThemeDetector.resolveTheme(GenericUI.defaultThemeMode)
        return resolved == ThemeMode.DARK
    }

    private fun syncPadThemeVisuals() {
        val isDark = isDarkThemeActive()
        val appleGlass = isAppleGlassChromeActive()
        if (isDark) {
            removeClass("pad-theme-light")
            addClass("pad-theme-dark")
        } else {
            removeClass("pad-theme-dark")
            addClass("pad-theme-light")
        }
        if (appleGlass) {
            addClass("pad-apple-glass")
            desktopChromeTray.style.backgroundColor = RgbaColor.TRANSPARENT
            commandBar.style.backgroundColor = RgbaColor.TRANSPARENT
        } else {
            removeClass("pad-apple-glass")
            desktopChromeTray.style.backgroundColor = RgbaColor.TRANSPARENT
            commandBar.style.backgroundColor = null
        }
    }

    private fun syncStatusBarVisibility() {
        val compact = isCompactHybridChromeActive
        if (!compact) {
            statusBarExplicitlyEnabledInCompact = false
        }
        statusBar.isVisible = sessionSettings.showStatusBar && (!compact || statusBarExplicitlyEnabledInCompact)
    }

    private fun syncDesktopTabStripStyles() {
        if (resolvedChromeStyle == TabbedChromeStyle.CHROMIUM) return
        for (child in desktopTabStripContainer.children) {
            if (child === newTabButton) {
                newTabButton.type = BootstrapType.SECONDARY
                newTabButton.style.width = CssLength.px(34)
            } else if (child is FlexBox) {
                val isActive = child.hasClass("active")
                val selectBtn = child.children.getOrNull(0) as? Button
                val closeBtn = child.children.getOrNull(1) as? Button
                val selectW = if (selectBtn != null) {
                    selectBtn.type = if (isActive) BootstrapType.PRIMARY else BootstrapType.DARK
                    val w = (selectBtn.text.length * 6 + 28).coerceAtLeast(60)
                    selectBtn.style.width = CssLength.px(w)
                    w
                } else {
                    84
                }
                val closeW = if (closeBtn != null) {
                    closeBtn.type = if (isActive) BootstrapType.PRIMARY else BootstrapType.DARK
                    closeBtn.style.width = CssLength.px(28)
                    36
                } else {
                    0
                }
                child.style.width = CssLength.px(selectW + closeW)
            }
        }
    }

    private fun syncStatusBarFromActiveDocument() {
        val doc = activeDocument ?: return
        syncStatusBarFromDocument(doc)
    }

    private fun syncStatusBarFromDocument(doc: PadDocument) {
        cursorStatusLabel.text = doc.formattedCursorStatus
        charCountStatusLabel.text = doc.formattedCharacterCountStatus
        modeStatusLabel.text = doc.mode.label
        zoomStatusLabel.text = doc.formattedZoomStatus
        lineEndingStatusLabel.text = doc.lineEnding.label
        encodingStatusLabel.text = doc.encoding
        val windowTitle = "${doc.title} - Notepad"
        pageTitle = windowTitle
        (hostingWindow ?: (application as? Application)?.mainWindow)?.setTitle(windowTitle)
    }

    companion object {
        const val CHARGEN_TAB_ID: String = "tab-chargen"

        private const val PAD_DOCUMENT_TAB_ICON_SVG: String =
            "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"16\" height=\"16\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"#000000\" stroke-width=\"1.85\" stroke-linecap=\"round\" stroke-linejoin=\"round\">" +
                "<path d=\"M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z\"/>" +
                "<polyline points=\"14 2 14 8 20 8\"/>" +
                "<line x1=\"8\" y1=\"13\" x2=\"16\" y2=\"13\"/>" +
                "<line x1=\"8\" y1=\"17\" x2=\"13\" y2=\"17\"/>" +
                "</svg>"

        val PAD_DOCUMENT_TAB_ICON_DATA_URL: String =
            DataUrlCodec.encodeUtf8Text(PAD_DOCUMENT_TAB_ICON_SVG, "image/svg+xml")

        /**
         * Exact 342-character content from the Windows 11 Notepad screenshot (`Ln 1, Col 343`, `342 characters`).
         */
        const val CHARGEN_TAB_CONTENT: String =
            "CharGenView of DCGame implements a PDF/Page rendering system for generating PDF character sheets or printing character sheets, look at the original source for the file at the git head and create a class specifically designed for using components to generate pages of any standard page size, defaulting to A4, which can be used for CharGenView"
    }
}
