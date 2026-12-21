package com.nexustools.genericui.examples.browser

import com.nexustools.genericui.component.action.styled.StyledButton
import com.nexustools.genericui.component.form.CheckBox
import com.nexustools.genericui.component.form.Select
import com.nexustools.genericui.component.form.SelectOption
import com.nexustools.genericui.component.form.styled.StyledTextField
import com.nexustools.genericui.component.fragment.FragmentBundle
import com.nexustools.genericui.component.fragment.MainAppFragment
import com.nexustools.genericui.component.fragment.helper.CompactChromePlacement
import com.nexustools.genericui.component.fragment.helper.TabItemSpec
import com.nexustools.genericui.component.fragment.helper.TabbedChromeMode
import com.nexustools.genericui.component.fragment.helper.TabbedChromeStyle
import com.nexustools.genericui.component.fragment.helper.TabbedFragment
import com.nexustools.genericui.component.fragment.helper.TabbedFragmentConfig
import com.nexustools.genericui.component.layout.FlexBox
import com.nexustools.genericui.component.layout.HStack
import com.nexustools.genericui.component.layout.VStack
import com.nexustools.genericui.component.layout.styled.StyledContainer
import com.nexustools.genericui.component.shell.Application
import com.nexustools.genericui.component.shell.CheckMenuItem
import com.nexustools.genericui.component.shell.ContextMenu
import com.nexustools.genericui.component.shell.Menu
import com.nexustools.genericui.component.shell.MenuItem
import com.nexustools.genericui.component.shell.RadioMenuItem
import com.nexustools.genericui.component.surface.Card
import com.nexustools.genericui.component.system.PreferenceStore
import com.nexustools.genericui.component.typography.Badge
import com.nexustools.genericui.component.typography.Label
import com.nexustools.genericui.core.AbstractComponent
import com.nexustools.genericui.core.GenericUI
import com.nexustools.genericui.enums.bootstrap.AlignItems
import com.nexustools.genericui.enums.bootstrap.BootstrapSize
import com.nexustools.genericui.enums.bootstrap.BootstrapType
import com.nexustools.genericui.enums.bootstrap.FlexWrap
import com.nexustools.genericui.enums.bootstrap.FontWeight
import com.nexustools.genericui.enums.bootstrap.JustifyContent
import com.nexustools.genericui.enums.css.CssBorderStyle
import com.nexustools.genericui.enums.form.TextFieldClearButtonMode
import com.nexustools.genericui.enums.form.TextInputType
import com.nexustools.genericui.enums.ui.GlassSurfaceStyle
import com.nexustools.genericui.enums.ui.Placement
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.ext.webview.WebViewHttpCacheConfig
import com.nexustools.genericui.ext.wysiwyg.WysiwygEditMode
import com.nexustools.genericui.ext.wysiwyg.WysiwygField
import com.nexustools.genericui.ext.wysiwyg.WysiwygFocusStyleMode
import com.nexustools.genericui.image.cache.ImageCacheManager
import com.nexustools.genericui.net.GenericUiHttpClient
import com.nexustools.genericui.res.DataUrlCodec
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.style.css.CssCornerRadii
import com.nexustools.genericui.style.css.CssEdgeLengths
import com.nexustools.genericui.style.css.CssLength
import com.nexustools.genericui.util.CacheDirectory
import com.nexustools.knode.codecs.ReadableByteBuffer
import com.nexustools.knode.codecs.WritableByteBuffer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Multi-tab Desktop, Tablet, and Mobile web browser extending [TabbedFragment] with
 * [TabbedChromeMode.HYBRID] and [TabbedChromeStyle.CHROMIUM] chrome:
 * - Expanded Desktop / Tablet / Unfolded Foldable / iPadOS: full Chromium horizontal tab strip +
 *   `desktopToolbarRow` (`← → ↻ ⌂ | [ 🔒 URL ☆ ] | ⋮`) + optional `bookmarksBarRow` (with
 *   Apple Liquid Glass transparency when `config.glassChromeOnApple` is active).
 * - Collapsed iOS Phone / iPadOS Slide Over (`CompactChromePlacement.BOTTOM`): bottom floating
 *   3-capsule Liquid Glass chrome (`[ < ] [ ≡ host ↻ ] [ ❐ ]`) with zero top bar.
 * - Collapsed Android Phone / Folded Foldable (`CompactChromePlacement.TOP`): top docked compact
 *   Chrome bar (`[ ⌂ ] [ 🎚 url ] [ [N] ] [ ⋮ ]`).
 *
 * Starts with **0 open pages** displaying a clean `GenericUI Browser` New Tab / Search landing view.
 * Submitting any URL or search query from the omnibox or New Tab search field opens (or navigates)
 * a tab powered by `:extensions:ui:webview` ([com.nexustools.genericui.ext.webview.WebView]),
 * while closing the last tab cleanly returns to 0 open pages and the Default Search / New Tab view.
 */
@MainAppFragment(label = "GenericUIBrowser")
open class GenericUIBrowserFragment(
    private val customPreferenceStore: PreferenceStore? = null
) : TabbedFragment(
    config = TabbedFragmentConfig(
        chromeMode = TabbedChromeMode.HYBRID,
        chromeStyle = TabbedChromeStyle.CHROMIUM,
        compactChromePlacement = CompactChromePlacement.PLATFORM_DEFAULT,
        glassChromeOnApple = true,
        mobileBreakpointWidthPx = 700,
        showNewTabButton = true,
        allowCloseLastTab = true,
        persistLastActiveTabKey = null,
        showTabSearchButton = true,
        connectActiveTabToNavbar = true,
        showTitleBarWindowIcon = false
    )
) {

    private var sessionStateLoaded: Boolean = false
    private var _sessionState: BrowserSessionState = BrowserSessionState()
    private val _bookmarks = BrowserBookmark.defaultBookmarks().toMutableList()
    private val _globalHistory = mutableListOf<BrowserHistoryEntry>()
    private val sitePermissionsByOrigin = LinkedHashMap<String, MutableMap<String, Boolean>>()
    private var dynamicTabCounter: Int = 0
    private var historySequence: Long = 0L
    private var explicitThemeOverride: ThemeMode? = null
    private var observedBrowserThemeApp: Application? = null
    private var lastResponsiveCompactState: Boolean? = null
    private var lastResponsivePlacement: CompactChromePlacement? = null
    private var lastBoundCompactPlacement: CompactChromePlacement? = null
    private var lastSyncedAppleGlass: Boolean? = null
    private var lastBookmarksBarVisible: Boolean? = null
    private var lastStageEmptyVisible: Boolean? = null
    private var isSyncingUrlFocus: Boolean = false
    private var inFlightUrlDraft: String? = null
    private var pendingChromeTransitionWasFocused: Boolean = false
    private var pendingChromeTransitionDraft: String? = null
    private var pendingMenuAnchor: AbstractComponent? = null
    private val urlSyntaxStyler: ChromiumUrlSyntaxStyler = ChromiumUrlSyntaxStyler { explicitThemeOverride }
    private val cacheClearScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val browserThemeChangeListener: (ThemeMode) -> Unit = {
        syncBrowserThemeVisuals()
    }

    /** Anchored Chromium Site Info & Permissions popover opened from the omnibox left button. */
    val siteInfoPopover: BrowserSiteInfoPopover = BrowserSiteInfoPopover()

    /** Current persisted [BrowserSessionState]. */
    val sessionState: BrowserSessionState
        get() = _sessionState

    /** Current list of user-saved bookmarks displayed in the bookmarks bar and New Tab view. */
    val bookmarks: List<BrowserBookmark>
        get() = _bookmarks.toList()

    /** Aggregated navigation history across all tabs in this session. */
    val globalHistory: List<BrowserHistoryEntry>
        get() = _globalHistory.toList()

    /** Returns the currently active tab's [BrowserTabPageFragment], or `null` when 0 tabs are open. */
    val activeTabPageFragment: BrowserTabPageFragment?
        get() {
            val id = activeTabId ?: return null
            return getTabFragment(id) as? BrowserTabPageFragment
                ?: (activeFragment as? BrowserTabPageFragment)?.takeIf { it.routeKey == id }
                ?: getOrCreateTabFragment(id) as? BrowserTabPageFragment
        }

    // --- Default Search / New Tab Surface (Shown when 0 open pages) ---
    val defaultNewTabSurface: BrowserNewTabView = BrowserNewTabView(
        showNewTabButton = true,
        initialBookmarks = emptyList(),
        idPrefix = "browser-newtab"
    ).apply {
        id = "browser-default-newtab"
        addClass("browser-default-newtab-page")
    }

    // --- Desktop Browser Navigation & Pill Omnibox Toolbar (Mounted via setTabNavbar) ---
    val desktopToolbarRow: HStack = HStack(gapPx = 8).apply {
        id = "browser-desktop-toolbar"
        bootstrap.apply {
            alignItems = AlignItems.CENTER
            justifyContent = JustifyContent.BETWEEN
            flexWrap = FlexWrap.NOWRAP
        }
        addClass("browser-desktop-toolbar")
        style.apply {
            width = CssLength.PERCENT_100
            flexGrow = 1f
            backgroundColor = RgbaColor.TRANSPARENT
            padding = CssEdgeLengths.px(4, 8, 4, 8)
        }
    }
    val navLeadingGroup: HStack = HStack(gapPx = 4).apply {
        bootstrap.alignItems = AlignItems.CENTER
        addClass("browser-toolbar-group")
        style.flexShrink = 0f
    }
    val omniboxGroup: HStack = HStack(gapPx = 6).apply {
        bootstrap.alignItems = AlignItems.CENTER
        addClass("browser-omnibox-group")
        style.apply {
            flexGrow = 1f
            minWidth = CssLength.px(220)
        }
    }
    val navTrailingGroup: HStack = HStack(gapPx = 4).apply {
        bootstrap.alignItems = AlignItems.CENTER
        addClass("browser-toolbar-group")
        style.flexShrink = 0f
    }
    val navBackButton: StyledButton = StyledButton("←", type = null, size = BootstrapSize.SM).apply {
        id = "browser-nav-back"
        addClass("browser-icon-btn")
        tooltipText = "Back"
    }
    val navForwardButton: StyledButton = StyledButton("→", type = null, size = BootstrapSize.SM).apply {
        id = "browser-nav-forward"
        addClass("browser-icon-btn")
        tooltipText = "Forward"
    }
    val reloadButton: StyledButton = StyledButton("↻", type = null, size = BootstrapSize.SM).apply {
        id = "browser-nav-reload"
        addClass("browser-icon-btn")
        tooltipText = "Reload"
    }
    val homeButton: StyledButton = StyledButton("⌂", type = null, size = BootstrapSize.SM).apply {
        id = "browser-nav-home"
        addClass("browser-icon-btn")
        tooltipText = "Home"
    }
    val siteInfoButton: StyledButton = StyledButton("ⓘ", type = null, size = BootstrapSize.SM).apply {
        id = "browser-site-info-btn"
        addClass("browser-site-info-btn", "browser-security-badge")
        tooltipText = "New Tab"
    }
    val securityLockBadge: StyledButton
        get() = siteInfoButton

    val omniboxField: WysiwygField = WysiwygField(
        initialText = "",
        mode = WysiwygEditMode.PROGRAMMATIC_STYLED,
        focusStyleMode = WysiwygFocusStyleMode.PLAIN_ON_FOCUS,
        decorator = urlSyntaxStyler,
        placeholder = "Search or enter web address"
    ).apply {
        id = "browser-omnibox"
        addClass("browser-omnibox-field")
        inputType = TextInputType.URL
        clearButtonMode = TextFieldClearButtonMode.WHILE_EDITING
        selectAllOnFocus = true
    }
    val bookmarkStarButton: StyledButton = StyledButton("☆", type = null, size = BootstrapSize.SM).apply {
        id = "browser-bookmark-btn"
        addClass("browser-bookmark-btn")
        tooltipText = "Bookmark this tab"
        isEnabled = false
    }
    val omniboxPillRow: HStack = HStack(gapPx = 4).apply {
        bootstrap.apply {
            alignItems = AlignItems.CENTER
            flexWrap = FlexWrap.NOWRAP
        }
        addClass("browser-omnibox-pill-row")
        style.apply {
            width = CssLength.PERCENT_100
            height = CssLength.PERCENT_100
        }
    }
    val omniboxPill: StyledContainer = StyledContainer(
        classPrefix = "browser-omnibox-pill",
        tagName = "genericui:omnibox-pill"
    ).apply {
        id = "browser-omnibox-pill"
        addClass("browser-omnibox-pill")
    }
    val browserMenuButton: StyledButton = StyledButton("⋮", type = null, size = BootstrapSize.SM).apply {
        id = "browser-menu-btn"
        addClass("browser-icon-btn")
        tooltipText = "Customize and control GenericUIBrowser"
    }
    val overflowButton: StyledButton
        get() = browserMenuButton
    val browserOverflowMenu: ContextMenu = ContextMenu().apply {
        id = "browser-overflow-menu"
        onBeforeShow = {
            rebuildBrowserOverflowMenuForCurrentTab()
        }
    }

    // --- Collapsed iOS Phone / Slide Over Floating Liquid Glass Capsules (3 Capsules) ---
    val iosCompactBackButton: StyledButton = StyledButton(
        text = "",
        icon = null,
        type = null,
        size = BootstrapSize.SM
    ).apply {
        id = "browser-ios-compact-back"
        addClass("browser-ios-compact-back-btn")
        tooltipText = "Back"
        setImage(IOS_BACK_CHEVRON_DATA_URL, tintToTheme = true)
        glassSurfaceStyle = GlassSurfaceStyle.REGULAR
        glassSurfaceCornerRadiusPx = 999f
        isFloatingGlassChrome = true
    }

    val iosCompactPageMenuButton: StyledButton = StyledButton(
        text = "",
        icon = null,
        type = null,
        size = BootstrapSize.SM
    ).apply {
        id = "browser-ios-compact-page-menu"
        addClass("browser-ios-compact-menu-btn")
        tooltipText = "Page menu"
        setImage(IOS_PAGE_MENU_DATA_URL, tintToTheme = true)
        primaryContextMenu = browserOverflowMenu
    }

    val iosCompactUrlField: WysiwygField = WysiwygField(
        initialText = "",
        mode = WysiwygEditMode.PROGRAMMATIC_STYLED,
        focusStyleMode = WysiwygFocusStyleMode.PLAIN_ON_FOCUS,
        decorator = urlSyntaxStyler,
        placeholder = "Search or enter website"
    ).apply {
        id = "browser-ios-compact-url"
        addClass("browser-omnibox-field", "browser-ios-compact-url-field")
        inputType = TextInputType.URL
        clearButtonMode = TextFieldClearButtonMode.WHILE_EDITING
        selectAllOnFocus = true
    }

    val iosCompactReloadButton: StyledButton = StyledButton(
        text = "",
        icon = null,
        type = null,
        size = BootstrapSize.SM
    ).apply {
        id = "browser-ios-compact-reload"
        addClass("browser-ios-compact-reload-btn")
        tooltipText = "Reload"
        setImage(COMPACT_RELOAD_DATA_URL, tintToTheme = true)
    }

    val iosCompactCapsuleRow: HStack = HStack(gapPx = 4).apply {
        bootstrap.apply {
            alignItems = AlignItems.CENTER
            flexWrap = FlexWrap.NOWRAP
        }
        addClass("browser-ios-compact-capsule-row")
        style.apply {
            width = CssLength.PERCENT_100
            height = CssLength.PERCENT_100
        }
    }

    val iosCompactUrlCapsule: StyledContainer = StyledContainer(
        classPrefix = "browser-ios-compact-capsule",
        tagName = "genericui:ios-compact-capsule"
    ).apply {
        id = "browser-ios-compact-url-capsule"
        addClass("browser-ios-compact-capsule")
        glassSurfaceStyle = GlassSurfaceStyle.REGULAR
        glassSurfaceCornerRadiusPx = 999f
        isFloatingGlassChrome = true
        style.flexGrow = 1f
    }

    // --- Collapsed Android Phone / Folded Foldable Top Docked Chrome Bar ---
    val androidCompactHomeButton: StyledButton = StyledButton(
        text = "",
        icon = null,
        type = null,
        size = BootstrapSize.SM
    ).apply {
        id = "browser-android-compact-home"
        addClass("browser-android-compact-icon-btn")
        tooltipText = "Home"
        setImage(ANDROID_HOME_DATA_URL, tintToTheme = true)
    }

    val androidCompactSiteInfoButton: StyledButton = StyledButton(
        text = "",
        icon = null,
        type = null,
        size = BootstrapSize.SM
    ).apply {
        id = "browser-android-compact-site-info"
        addClass("browser-android-compact-site-info-btn")
        tooltipText = "Site settings"
        setImage(ANDROID_SITE_SETTINGS_DATA_URL, tintToTheme = true)
    }

    val androidCompactUrlField: WysiwygField = WysiwygField(
        initialText = "",
        mode = WysiwygEditMode.PROGRAMMATIC_STYLED,
        focusStyleMode = WysiwygFocusStyleMode.PLAIN_ON_FOCUS,
        decorator = urlSyntaxStyler,
        placeholder = "Search or type URL"
    ).apply {
        id = "browser-android-compact-url"
        addClass("browser-omnibox-field", "browser-android-compact-url-field")
        inputType = TextInputType.URL
        clearButtonMode = TextFieldClearButtonMode.WHILE_EDITING
        selectAllOnFocus = true
    }

    val androidCompactUrlPillRow: HStack = HStack(gapPx = 4).apply {
        bootstrap.apply {
            alignItems = AlignItems.CENTER
            flexWrap = FlexWrap.NOWRAP
        }
        addClass("browser-android-compact-pill-row")
        style.apply {
            width = CssLength.PERCENT_100
            height = CssLength.PERCENT_100
        }
    }

    val androidCompactUrlPill: StyledContainer = StyledContainer(
        classPrefix = "browser-android-compact-pill",
        tagName = "genericui:android-compact-pill"
    ).apply {
        id = "browser-android-compact-url-pill"
        addClass("browser-android-compact-pill")
        style.flexGrow = 1f
    }

    val androidCompactOverflowButton: StyledButton = StyledButton(
        text = "",
        icon = null,
        type = null,
        size = BootstrapSize.SM
    ).apply {
        id = "browser-android-compact-overflow"
        addClass("browser-android-compact-icon-btn")
        tooltipText = "Customize and control GenericUIBrowser"
        setImage(ANDROID_OVERFLOW_DATA_URL, tintToTheme = true)
        primaryContextMenu = browserOverflowMenu
    }

    // --- Bookmarks Bar ---
    val bookmarksBarRow: HStack = HStack(gapPx = 8).apply {
        bootstrap.apply {
            alignItems = AlignItems.CENTER
            flexWrap = FlexWrap.WRAP
        }
        addClass("browser-bookmarks-bar")
        style.apply {
            width = CssLength.PERCENT_100
            padding = CssEdgeLengths.px(5, 14, 5, 14)
            margin = CssEdgeLengths.ZERO
        }
    }

    // --- Collapsible Browser Settings Panel (with explicit Label.target bindings) ---
    val settingsPanel: Card = Card("Browser Settings").apply {
        id = "browser-settings-panel"
        addClass("browser-settings-panel")
        isVisible = false
        style.update {
            margin = CssEdgeLengths.px(8, 14, 6, 14)
            padding = CssEdgeLengths.px(16, 20, 16, 20)
            borderRadius = CssCornerRadii.px(14)
        }
    }
    val settingsHomeUrlField: StyledTextField = StyledTextField(
        value = BrowserSessionState.DEFAULT_HOME_URL,
        placeholder = "Home URL (e.g. about:newtab or https://...)",
        multilineMode = false
    ).apply {
        id = "browser-settings-home-url"
        addClass("browser-settings-input")
    }
    val settingsHomeUrlLabel: Label = Label(
        text = "Home URL",
        target = settingsHomeUrlField
    ).apply {
        id = "browser-settings-home-label"
        addClass("browser-settings-label")
    }
    val settingsSearchPrefixField: StyledTextField = StyledTextField(
        value = BrowserSessionState.DEFAULT_SEARCH_PREFIX,
        placeholder = "Search engine URL prefix",
        multilineMode = false
    ).apply {
        id = "browser-settings-search-prefix"
        addClass("browser-settings-input")
    }
    val settingsSearchPrefixLabel: Label = Label(
        text = "Search Engine",
        target = settingsSearchPrefixField
    ).apply {
        id = "browser-settings-search-label"
        addClass("browser-settings-label")
    }
    val settingsShowBookmarksCheckBox: CheckBox = CheckBox(
        label = "Visible below toolbar",
        checked = BrowserSessionState().showBookmarksBar
    ).apply {
        id = "browser-settings-bookmarks-checkbox"
        addClass("browser-settings-checkbox")
    }
    val settingsShowBookmarksLabel: Label = Label(
        text = "Bookmarks Bar",
        target = settingsShowBookmarksCheckBox
    ).apply {
        id = "browser-settings-bookmarks-label"
        addClass("browser-settings-label")
    }
    val settingsThemeSelect: Select = Select(
        options = listOf(
            SelectOption(ThemeMode.AUTO.name, "System Default"),
            SelectOption(ThemeMode.LIGHT.name, "Light"),
            SelectOption(ThemeMode.DARK.name, "Dark")
        ),
        selectedValue = ThemeMode.AUTO.name
    ).apply {
        id = "browser-settings-theme-select"
        addClass("form-select", "browser-settings-select")
    }
    val settingsThemeLabel: Label = Label(
        text = "Theme",
        target = settingsThemeSelect
    ).apply {
        id = "browser-settings-theme-label"
        addClass("browser-settings-label")
    }
    val settingsSaveButton: StyledButton = StyledButton("Save", type = null, size = BootstrapSize.SM).apply {
        id = "browser-settings-save"
        addClass("browser-settings-save-btn")
    }
    val settingsToggleBookmarksButton: StyledButton = StyledButton(
        text = "Toggle Bookmarks Bar",
        type = null,
        size = BootstrapSize.SM
    ).apply {
        id = "browser-settings-bookmarks-toggle"
        addClass("browser-pill-action-btn")
    }
    val settingsClearHistoryButton: StyledButton = StyledButton(
        text = "Clear History",
        type = BootstrapType.DANGER,
        size = BootstrapSize.SM,
        outline = true
    ).apply {
        id = "browser-settings-clear-history"
    }
    val settingsCloseButton: StyledButton = StyledButton("Close", type = null, size = BootstrapSize.SM).apply {
        id = "browser-settings-close"
        addClass("browser-pill-action-btn")
    }

    init {
        addClass("genericui-browser-root")
        ensureSessionStateLoaded()
        buildBrowserChromeLayout()
        wireBrowserChromeEvents()
        syncBrowserThemeVisuals()
        syncResponsiveBrowserChrome()
        syncOmniboxAndNavigationState()
        syncStageEmptyNewTabVisibility()
    }

    override fun getPreferenceStore(): PreferenceStore =
        customPreferenceStore ?: super.getPreferenceStore()

    override fun onCreate(savedState: FragmentBundle?) {
        ensureSessionStateLoaded()
        super.onCreate(savedState)
        syncResponsiveBrowserChrome()
        syncOmniboxAndNavigationState()
        syncStageEmptyNewTabVisibility()
    }

    override fun onStart() {
        super.onStart()
        val nextApp = (application as? Application) ?: Application.current
        if (observedBrowserThemeApp !== nextApp) {
            observedBrowserThemeApp?.removeThemeChangeListener(browserThemeChangeListener)
            observedBrowserThemeApp = nextApp
            nextApp?.addThemeChangeListener(browserThemeChangeListener)
        }
        syncCompactNavbarBinding()
        syncBrowserThemeVisuals()
        syncResponsiveBrowserChrome()
    }

    override fun onDestroy() {
        cacheClearScope.cancel()
        observedBrowserThemeApp?.removeThemeChangeListener(browserThemeChangeListener)
        observedBrowserThemeApp = null
        super.onDestroy()
    }

    private fun ensureSessionStateLoaded() {
        if (sessionStateLoaded) return
        sessionStateLoaded = true
        val store = getPreferenceStore()
        _sessionState = BrowserSessionState.loadFrom(store)
        _bookmarks.clear()
        _bookmarks.addAll(BrowserBookmark.loadListFrom(store))
        settingsHomeUrlField.value = _sessionState.homeUrl
        settingsSearchPrefixField.value = _sessionState.searchEnginePrefix
        settingsShowBookmarksCheckBox.isChecked = _sessionState.showBookmarksBar
        defaultNewTabSurface.setBookmarks(_bookmarks)
    }

    private fun persistSessionState() {
        BrowserSessionState.saveTo(getPreferenceStore(), _sessionState)
    }

    private fun persistBookmarks() {
        BrowserBookmark.saveListTo(getPreferenceStore(), _bookmarks)
    }

    private fun buildSettingsRow(label: Label, control: com.nexustools.genericui.core.AbstractComponent): HStack {
        label.style.apply {
            minWidth = CssLength.px(116)
            fontWeight = FontWeight.SEMIBOLD
            fontSize = CssLength.px(13)
        }
        return HStack(gapPx = 12).apply {
            bootstrap.apply {
                alignItems = AlignItems.CENTER
                flexWrap = FlexWrap.WRAP
            }
            addClass("browser-settings-row")
            style.apply {
                width = CssLength.PERCENT_100
                padding = CssEdgeLengths.px(2, 0, 2, 0)
            }
            addChild(label)
            addChild(control)
        }
    }

    private fun buildBrowserChromeLayout() {
        navLeadingGroup.addChild(navBackButton)
        navLeadingGroup.addChild(navForwardButton)
        navLeadingGroup.addChild(reloadButton)
        navLeadingGroup.addChild(homeButton)

        omniboxPillRow.addChild(siteInfoButton)
        omniboxPillRow.addChild(omniboxField, weight = 1f)
        omniboxPillRow.addChild(bookmarkStarButton)
        omniboxPill.addChild(omniboxPillRow)

        omniboxGroup.addChild(omniboxPill)

        navTrailingGroup.addChild(browserMenuButton)

        desktopToolbarRow.addChild(navLeadingGroup)
        desktopToolbarRow.addChild(omniboxGroup)
        desktopToolbarRow.addChild(navTrailingGroup)
        setTabNavbar(desktopToolbarRow)

        iosCompactCapsuleRow.addChild(iosCompactPageMenuButton)
        iosCompactCapsuleRow.addChild(iosCompactUrlField, weight = 1f)
        iosCompactCapsuleRow.addChild(iosCompactReloadButton)
        iosCompactUrlCapsule.addChild(iosCompactCapsuleRow)

        androidCompactUrlPillRow.addChild(androidCompactSiteInfoButton)
        androidCompactUrlPillRow.addChild(androidCompactUrlField, weight = 1f)
        androidCompactUrlPill.addChild(androidCompactUrlPillRow)

        syncCompactNavbarBinding()

        rebuildBookmarksBar()
        val navSlotIdx = children.indexOf(tabNavbarSlotContainer)
        val bookmarksInsertIdx = if (navSlotIdx >= 0) navSlotIdx + 1 else 2
        addChild(bookmarksBarRow, bookmarksInsertIdx)

        val settingsStack = VStack(gapPx = 12).apply {
            addClass("browser-settings-form")
            style.apply {
                width = CssLength.PERCENT_100
                padding = CssEdgeLengths.px(8, 0, 4, 0)
            }
        }
        settingsStack.addChild(buildSettingsRow(settingsHomeUrlLabel, settingsHomeUrlField))
        settingsStack.addChild(buildSettingsRow(settingsSearchPrefixLabel, settingsSearchPrefixField))
        settingsStack.addChild(buildSettingsRow(settingsShowBookmarksLabel, settingsShowBookmarksCheckBox))
        settingsStack.addChild(buildSettingsRow(settingsThemeLabel, settingsThemeSelect))

        val actionsRow = HStack(gapPx = 8).apply {
            bootstrap.apply {
                alignItems = AlignItems.CENTER
                flexWrap = FlexWrap.WRAP
            }
            addClass("browser-settings-actions")
            style.apply {
                width = CssLength.PERCENT_100
                padding = CssEdgeLengths.px(4, 0, 0, 0)
            }
        }
        actionsRow.addChild(settingsSaveButton)
        actionsRow.addChild(settingsToggleBookmarksButton)
        actionsRow.addChild(settingsClearHistoryButton)
        actionsRow.addChild(settingsCloseButton)
        settingsStack.addChild(actionsRow)
        settingsPanel.addChild(settingsStack)
        addChild(settingsPanel, bookmarksInsertIdx + 1)

        // Default Search / New Tab surface fills the stage whenever 0 tabs are open.
        stageContainer.addFillLayer(defaultNewTabSurface, zIndex = 0)
    }

    private fun wireBrowserChromeEvents() {
        onNewTabRequested = {
            createNewTabSpec(
                url = BrowserTabPageFragment.URL_NEW_TAB,
                title = "New Tab"
            )
        }

        onActiveTabChanged = { _, _, _ ->
            inFlightUrlDraft = null
            syncStageEmptyNewTabVisibility()
            syncOmniboxAndNavigationState()
            syncResponsiveBrowserChrome()
        }

        onTabOpened = {
            syncStageEmptyNewTabVisibility()
            styleDesktopTabStrip()
        }

        onTabClosed = {
            inFlightUrlDraft = null
            syncStageEmptyNewTabVisibility()
            syncOmniboxAndNavigationState()
            styleDesktopTabStrip()
        }

        onMobileOverviewStateChanged = {
            syncStageEmptyNewTabVisibility()
        }

        onChromeLayoutSynced = {
            val isCompact = isCompactHybridChromeActive
            val placement = resolvedCompactChromePlacement
            if (lastResponsiveCompactState != null &&
                (lastResponsiveCompactState != isCompact || lastResponsivePlacement != placement)
            ) {
                handleHybridChromeTransition(isCompact, placement)
            } else {
                pendingChromeTransitionWasFocused = false
                pendingChromeTransitionDraft = null
                syncCompactNavbarBinding()
                syncResponsiveBrowserChrome()
            }
        }

        defaultNewTabSurface.onSubmitQuery = { query ->
            navigateActiveTabTo(query)
        }
        defaultNewTabSurface.onNewTabClicked = {
            requestNewTab()
        }
        defaultNewTabSurface.onBookmarkSelected = { bookmark ->
            navigateActiveTabTo(bookmark.url)
        }

        navBackButton.setOnClick {
            navigateBackInActiveTab()
        }
        navForwardButton.setOnClick {
            navigateForwardInActiveTab()
        }
        reloadButton.setOnClick {
            if (activeTabPageFragment?.isPageLoading == true) {
                stopLoadingInActiveTab()
            } else {
                reloadActiveTab()
            }
        }
        homeButton.setOnClick {
            navigateHomeInActiveTab()
        }
        siteInfoButton.setOnClick {
            openSiteInfoPopover(siteInfoButton)
        }
        omniboxField.onTextChanged = { updated ->
            if (!isSyncingUrlFocus) {
                inFlightUrlDraft = updated
            }
        }
        omniboxField.onFocusChanged = { focused ->
            syncOmniboxPillFocusState(omniboxPill, focused)
            if (!focused && !isSyncingUrlFocus) {
                inFlightUrlDraft = null
            }
        }
        omniboxField.onSubmit = { submitted ->
            inFlightUrlDraft = null
            navigateActiveTabTo(submitted)
        }
        bookmarkStarButton.setOnClick {
            toggleBookmarkForActiveTab()
        }

        iosCompactBackButton.setOnClick {
            navigateBackInActiveTab()
        }
        iosCompactReloadButton.setOnClick {
            if (activeTabPageFragment?.isPageLoading == true) {
                stopLoadingInActiveTab()
            } else {
                reloadActiveTab()
            }
        }
        iosCompactUrlField.onTextChanged = { updated ->
            if (!isSyncingUrlFocus) {
                inFlightUrlDraft = updated
            }
        }
        iosCompactUrlField.onFocusChanged = { focused ->
            syncIosCompactCapsuleFocusState(focused)
        }
        iosCompactUrlField.onSubmit = { submitted ->
            inFlightUrlDraft = null
            navigateActiveTabTo(submitted)
        }

        androidCompactHomeButton.setOnClick {
            navigateHomeInActiveTab()
        }
        androidCompactSiteInfoButton.setOnClick {
            openSiteInfoPopover(androidCompactSiteInfoButton)
        }
        androidCompactUrlField.onTextChanged = { updated ->
            if (!isSyncingUrlFocus) {
                inFlightUrlDraft = updated
            }
        }
        androidCompactUrlField.onFocusChanged = { focused ->
            syncAndroidCompactPillFocusState(focused)
            if (!focused && !isSyncingUrlFocus) {
                inFlightUrlDraft = null
            }
        }
        androidCompactUrlField.onSubmit = { submitted ->
            inFlightUrlDraft = null
            navigateActiveTabTo(submitted)
        }

        siteInfoPopover.onPermissionToggled = { originKey, permKey, allowed ->
            val perms = sitePermissionsByOrigin.getOrPut(originKey) { LinkedHashMap() }
            perms[permKey] = allowed
        }
        siteInfoPopover.onClearSiteData = { originKey ->
            clearSiteDataForActiveTab(originKey)
        }
        siteInfoPopover.onReloadPage = {
            reloadActiveTab()
        }
        siteInfoPopover.onToggleDevTools = {
            toggleDevToolsInActiveTab()
        }

        browserMenuButton.setOnClick {
            openBrowserMenu(browserMenuButton)
        }

        settingsShowBookmarksCheckBox.onCheckedChanged = { checked ->
            if (_sessionState.showBookmarksBar != checked) {
                toggleBookmarksBar()
            }
        }
        settingsThemeSelect.onSelectionChanged = { selectedName ->
            val selectedMode = ThemeMode.entries.firstOrNull { it.name == selectedName } ?: ThemeMode.AUTO
            setBrowserThemeMode(selectedMode)
        }
        settingsSaveButton.setOnClick {
            applySettingsFromInputs()
        }
        settingsToggleBookmarksButton.setOnClick {
            toggleBookmarksBar()
        }
        settingsClearHistoryButton.setOnClick {
            clearHistory()
        }
        settingsCloseButton.setOnClick {
            settingsPanel.isVisible = false
        }

        setOnKeyDown { ev ->
            handleKeyShortcut(ev.key, ev.ctrlKey, ev.shiftKey)
        }
    }

    fun toggleDevToolsInActiveTab() {
        activeTabPageFragment?.toggleDevTools()
        if (siteInfoPopover.isOpen) {
            siteInfoPopover.updateState(currentSiteInfoState(), explicitThemeOverride)
        }
    }

    fun inspectElementInActiveTab() {
        activeTabPageFragment?.startElementInspect()
        if (siteInfoPopover.isOpen) {
            siteInfoPopover.updateState(currentSiteInfoState(), explicitThemeOverride)
        }
    }

    /**
     * Builds the current [BrowserSiteInfoState] snapshot for the active tab (or empty New Tab state).
     */
    fun currentSiteInfoState(): BrowserSiteInfoState {
        val page = activeTabPageFragment
        val rawUrl = page?.currentUrl ?: ""
        val probeState = BrowserSiteInfoState.fromUrl(
            url = rawUrl,
            devToolsOpen = page?.devToolsHost?.isOpen == true,
            hasActivePage = page != null
        )
        val overrides = sitePermissionsByOrigin[probeState.originKey].orEmpty()
        return BrowserSiteInfoState.fromUrl(
            url = rawUrl,
            devToolsOpen = page?.devToolsHost?.isOpen == true,
            hasActivePage = page != null,
            permissionOverrides = overrides
        )
    }

    /**
     * Opens [siteInfoPopover] anchored to [anchor] (defaults to [siteInfoButton]) populated with [currentSiteInfoState].
     */
    fun openSiteInfoPopover(anchor: AbstractComponent = siteInfoButton) {
        siteInfoPopover.placement = if (isCompactHybridChromeActive && resolvedCompactChromePlacement == CompactChromePlacement.BOTTOM) {
            Placement.TOP_START
        } else {
            Placement.BOTTOM_START
        }
        siteInfoPopover.toggleFor(
            anchor = anchor,
            state = currentSiteInfoState(),
            themeOverride = explicitThemeOverride
        )
    }

    private fun clearSiteDataForActiveTab(originKey: String) {
        sitePermissionsByOrigin.remove(originKey)
        activeTabPageFragment?.webView?.evaluateJavascript(
            "try { localStorage.clear(); sessionStorage.clear(); } catch (e) {}"
        )
        if (siteInfoPopover.isOpen) {
            siteInfoPopover.updateState(currentSiteInfoState(), explicitThemeOverride)
        }
    }

    private fun syncOmniboxPillFocusState(pill: StyledContainer, focused: Boolean) {
        if (focused) {
            pill.addClass("browser-omnibox-focused")
        } else {
            pill.removeClass("browser-omnibox-focused")
        }
        val palette = BrowserChromiumTheme.resolvePalette(explicitThemeOverride)
        BrowserChromiumTheme.styleOmniboxPill(
            pill = pill,
            palette = palette,
            focused = focused,
            minWidthPx = 220,
            heightPx = 34,
            horizontalPaddingPx = 6,
            flexGrow = 1f
        )
    }

    /**
     * Restores the active tab's URL display, blurs [iosCompactUrlField], and exits compact editing mode.
     */
    fun cancelIosCompactUrlEditing() {
        inFlightUrlDraft = null
        isSyncingUrlFocus = true
        try {
            iosCompactUrlField.value = resolveCompactDisplayHost(activeFullOmniboxText())
            iosCompactUrlField.isFocused = false
        } finally {
            isSyncingUrlFocus = false
        }
        syncIosCompactCapsuleFocusState(false)
    }

    private fun syncIosCompactCapsuleFocusState(focused: Boolean) {
        if (focused) {
            iosCompactUrlCapsule.addClass("browser-omnibox-focused")
        } else {
            iosCompactUrlCapsule.removeClass("browser-omnibox-focused")
        }
        iosCompactPageMenuButton.isVisible = !focused
        iosCompactReloadButton.isVisible = !focused

        val palette = BrowserChromiumTheme.resolvePalette(explicitThemeOverride)
        BrowserChromiumTheme.styleLiquidGlassUrlCapsule(
            capsule = iosCompactUrlCapsule,
            palette = palette,
            isApple = isAppleBackend(),
            focused = focused,
            heightPx = 44,
            useGlass = isAppleGlassChromeActive()
        )
        BrowserChromiumTheme.styleOmniboxField(
            field = iosCompactUrlField,
            palette = palette,
            fontSizePx = 15f,
            centeredDisplay = !focused,
            zeroPadding = true
        )
        if (!isSyncingUrlFocus) {
            isSyncingUrlFocus = true
            try {
                if (focused) {
                    val fullUrl = activeFullOmniboxText()
                    val currentDraft = inFlightUrlDraft
                    val compactHost = resolveCompactDisplayHost(fullUrl)
                    if (currentDraft == null || currentDraft == compactHost) {
                        iosCompactUrlField.value = fullUrl
                    }
                } else {
                    inFlightUrlDraft = null
                    iosCompactUrlField.value = resolveCompactDisplayHost(activeFullOmniboxText())
                }
            } finally {
                isSyncingUrlFocus = false
            }
        }
        setCompactChromeEditing(focused, onCancel = { cancelIosCompactUrlEditing() })
    }

    private fun syncAndroidCompactPillFocusState(focused: Boolean) {
        if (focused) {
            androidCompactUrlPill.addClass("browser-omnibox-focused")
        } else {
            androidCompactUrlPill.removeClass("browser-omnibox-focused")
        }
        val palette = BrowserChromiumTheme.resolvePalette(explicitThemeOverride)
        BrowserChromiumTheme.styleCompactTonalUrlPill(
            pill = androidCompactUrlPill,
            palette = palette,
            focused = focused,
            heightPx = 40
        )
    }

    fun handleKeyShortcut(key: String, ctrlKey: Boolean, shiftKey: Boolean): Boolean {
        val k = key.trim()
        if (k.equals("F12", ignoreCase = true) || (ctrlKey && shiftKey && k.equals("I", ignoreCase = true))) {
            toggleDevToolsInActiveTab()
            return true
        }
        if (ctrlKey && shiftKey && k.equals("C", ignoreCase = true)) {
            inspectElementInActiveTab()
            return true
        }
        return false
    }

    private fun createNewTabSpec(url: String, title: String? = null): TabItemSpec {
        dynamicTabCounter += 1
        val tabId = "tab-$dynamicTabCounter"
        val normalized = BrowserTabPageFragment.normalizeOmniboxInput(url, _sessionState.searchEnginePrefix)
        val resolvedTitle = title ?: BrowserTabPageFragment.resolveTitleForUrl(normalized)
        val resolvedSubtitle = BrowserTabPageFragment.resolveSubtitleForUrl(normalized)
        return TabItemSpec(
            tabId = tabId,
            title = resolvedTitle,
            subtitle = resolvedSubtitle,
            iconName = null,
            iconUrl = null,
            tintIconToTheme = false,
            closable = true,
            pinned = false,
            fragmentFactory = {
                BrowserTabPageFragment(
                    initialUrl = normalized,
                    initialBookmarks = _bookmarks,
                    initialSearchPrefix = _sessionState.searchEnginePrefix
                ).also { pageFragment ->
                    wireTabPageFragmentCallbacks(tabId, pageFragment)
                }
            }
        )
    }

    private fun wireTabPageFragmentCallbacks(tabId: String, pageFragment: BrowserTabPageFragment) {
        if (!BrowserTabPageFragment.isNewTabUrl(pageFragment.currentUrl)) {
            recordGlobalHistoryEntry(pageFragment.currentUrl, pageFragment.currentTitle)
        }
        if (pageFragment.currentFaviconUrl != null) {
            updateTabIcon(tabId, iconUrl = pageFragment.currentFaviconUrl, tintIconToTheme = false)
        }

        pageFragment.onFaviconChanged = { faviconUrl ->
            updateTabIcon(tabId, iconUrl = faviconUrl, tintIconToTheme = false)
        }

        pageFragment.onPageNavigated = { newUrl, newTitle, _ ->
            updateTabTitle(tabId, newTitle, BrowserTabPageFragment.resolveSubtitleForUrl(newUrl))
            updateTabIcon(tabId, iconUrl = pageFragment.currentFaviconUrl, tintIconToTheme = false)
            if (!BrowserTabPageFragment.isNewTabUrl(newUrl)) {
                recordGlobalHistoryEntry(newUrl, newTitle)
            }
            if (activeTabId == tabId) {
                syncOmniboxAndNavigationState()
            } else {
                styleDesktopTabStrip()
            }
        }

        pageFragment.onLoadingStateUpdated = {
            if (activeTabId == tabId) {
                syncLoadingIndicator()
            }
        }

        pageFragment.onViewportResized = { _, _ ->
            val isCompact = isCompactHybridChromeActive
            val placement = resolvedCompactChromePlacement
            if (lastResponsiveCompactState != null &&
                (isCompact != lastResponsiveCompactState || placement != lastResponsivePlacement)
            ) {
                handleHybridChromeTransition(isCompact, placement)
            } else if (isCompact != lastResponsiveCompactState || placement != lastResponsivePlacement) {
                syncCompactNavbarBinding()
                syncResponsiveBrowserChrome()
            }
        }
    }

    private fun recordGlobalHistoryEntry(url: String, title: String) {
        val lastIdx = _globalHistory.lastIndex
        if (lastIdx >= 0 && _globalHistory[lastIdx].url == url) {
            if (title.isNotBlank() && _globalHistory[lastIdx].title != title) {
                _globalHistory[lastIdx] = _globalHistory[lastIdx].copy(title = title)
            }
            return
        }
        historySequence += 1L
        _globalHistory.add(
            BrowserHistoryEntry(
                url = url,
                title = title,
                sequenceNumber = historySequence
            )
        )
    }

    private fun resolveActiveBrowserMenuAnchor(): AbstractComponent {
        pendingMenuAnchor?.let { return it }
        val last = browserOverflowMenu.lastAnchor
        if (last === iosCompactPageMenuButton || last === androidCompactOverflowButton || last === browserMenuButton) {
            return last
        }
        return if (isCompactHybridChromeActive) {
            if (resolvedCompactChromePlacement == CompactChromePlacement.BOTTOM) {
                iosCompactPageMenuButton
            } else {
                androidCompactOverflowButton
            }
        } else {
            browserMenuButton
        }
    }

    /**
     * Rebuilds [browserOverflowMenu] for the current active tab state.
     */
    fun rebuildBrowserOverflowMenuForCurrentTab(
        anchor: AbstractComponent = resolveActiveBrowserMenuAnchor()
    ) {
        buildBrowserOverflowMenu(anchor)
    }

    /**
     * Rebuilds [browserOverflowMenu] with current browser state and opens it below [anchor].
     */
    fun openBrowserMenu(anchor: AbstractComponent = browserMenuButton) {
        pendingMenuAnchor = anchor
        try {
            rebuildBrowserOverflowMenuForCurrentTab(anchor)
            val anchorY = anchor.bounds.height.takeIf { it > 0 } ?: 30
            val hasFactory = anchor.resolveActiveFactory() != null ||
                browserOverflowMenu.resolveActiveFactory() != null ||
                GenericUI.activeFactory != null
            if (hasFactory) {
                browserOverflowMenu.showAt(anchor, 0, anchorY)
            }
        } finally {
            pendingMenuAnchor = null
        }
    }

    private fun buildBrowserOverflowMenu(anchor: AbstractComponent = browserMenuButton) {
        browserOverflowMenu.clearChildren()

        val activePage = activeTabPageFragment
        val isPageLoading = activePage?.isPageLoading == true
        val activeUrl = activePage?.currentUrl.orEmpty()
        val isNavigatedPage = activePage != null && !activePage.isShowingNewTabPage
        val isCurrentBookmarked = isNavigatedPage && _bookmarks.any { it.url == activeUrl }
        val isIosPageMenu = (anchor === iosCompactPageMenuButton) ||
            (isCompactHybridChromeActive && resolvedCompactChromePlacement == CompactChromePlacement.BOTTOM)

        if (isIosPageMenu) {
            browserOverflowMenu.addItem(
                MenuItem(
                    label = "Forward",
                    shortcutText = "Alt+Right",
                    disabled = activePage?.canGoForward != true
                ) {
                    navigateForwardInActiveTab()
                }
            )
            browserOverflowMenu.addItem(
                MenuItem(label = "Site Info & Permissions") {
                    openSiteInfoPopover(anchor)
                }
            )
            browserOverflowMenu.addSeparator()
        }

        browserOverflowMenu.addItem(
            MenuItem(label = "New Tab", shortcutText = "Ctrl+T") {
                requestNewTab()
            }
        )
        browserOverflowMenu.addItem(
            MenuItem(
                label = if (isPageLoading) "Stop loading" else "Reload",
                shortcutText = "Ctrl+R",
                disabled = (activePage == null)
            ) {
                if (activeTabPageFragment?.isPageLoading == true) {
                    stopLoadingInActiveTab()
                } else {
                    reloadActiveTab()
                }
            }
        )
        browserOverflowMenu.addItem(
            MenuItem(
                label = "Close Tab",
                shortcutText = "Ctrl+W",
                disabled = (activeTabId == null)
            ) {
                activeTabId?.let { closeTab(it) }
            }
        )
        browserOverflowMenu.addSeparator()

        val bookmarksMenu = Menu("Bookmarks")
            .addItem(
                MenuItem(
                    label = if (isCurrentBookmarked) "Remove Bookmark" else "Bookmark This Page",
                    shortcutText = "Ctrl+D",
                    disabled = !isNavigatedPage
                ) {
                    toggleBookmarkForActiveTab()
                }
            )
            .addItem(
                MenuItem(
                    label = "${if (_sessionState.showBookmarksBar) "Hide" else "Show"} Bookmarks Bar",
                    shortcutText = "Ctrl+Shift+B"
                ) {
                    toggleBookmarksBar()
                }
            )
            .addSeparator()
        if (_bookmarks.isEmpty()) {
            bookmarksMenu.addItem(
                MenuItem(label = "No Bookmarks Saved", shortcutText = null, disabled = true)
            )
        } else {
            for (bm in _bookmarks) {
                val subtitle = BrowserTabPageFragment.resolveSubtitleForUrl(bm.url)
                val itemLabel = if (subtitle.isNotBlank()) "${bm.title} — $subtitle" else bm.title
                bookmarksMenu.addItem(
                    MenuItem(label = itemLabel) {
                        navigateActiveTabTo(bm.url)
                    }
                )
            }
        }
        bookmarksMenu
            .addSeparator()
            .addItem(
                MenuItem(
                    label = "Clear Bookmarks",
                    shortcutText = null,
                    disabled = _bookmarks.isEmpty()
                ) {
                    clearBookmarks()
                }
            )
        browserOverflowMenu.addSubmenu(bookmarksMenu)

        val historyMenu = Menu("History")
            .addItem(
                MenuItem(
                    label = "Back",
                    shortcutText = "Alt+Left",
                    disabled = activePage?.canGoBack != true
                ) {
                    navigateBackInActiveTab()
                }
            )
            .addItem(
                MenuItem(
                    label = "Forward",
                    shortcutText = "Alt+Right",
                    disabled = activePage?.canGoForward != true
                ) {
                    navigateForwardInActiveTab()
                }
            )
            .addSeparator()
        val recentHistory = _globalHistory.asReversed().take(10)
        if (recentHistory.isEmpty()) {
            historyMenu.addItem(
                MenuItem(label = "No Recent History", shortcutText = null, disabled = true)
            )
        } else {
            for (entry in recentHistory) {
                val subtitle = BrowserTabPageFragment.resolveSubtitleForUrl(entry.url)
                val itemLabel = if (subtitle.isNotBlank()) "${entry.title} — $subtitle" else entry.title
                historyMenu.addItem(
                    MenuItem(label = itemLabel) {
                        navigateActiveTabTo(entry.url)
                    }
                )
            }
        }
        historyMenu
            .addSeparator()
            .addItem(
                MenuItem(
                    label = "Clear History",
                    shortcutText = null,
                    disabled = _globalHistory.isEmpty()
                ) {
                    clearHistory()
                }
            )
            .addItem(
                MenuItem(
                    label = "Clear browsing cache",
                    shortcutText = null
                ) {
                    cacheClearScope.launch {
                        clearBrowsingCache()
                    }
                }
            )
        browserOverflowMenu.addSubmenu(historyMenu)

        val currentThemeMode = explicitThemeOverride
            ?: (application ?: Application.current)?.getThemeMode()
            ?: ThemeMode.AUTO
        val themeMenu = Menu("Theme")
            .addItem(
                RadioMenuItem(
                    label = "System Default",
                    checked = (currentThemeMode == ThemeMode.AUTO)
                ) {
                    setBrowserThemeMode(ThemeMode.AUTO)
                }
            )
            .addItem(
                RadioMenuItem(
                    label = "Light",
                    checked = (currentThemeMode == ThemeMode.LIGHT)
                ) {
                    setBrowserThemeMode(ThemeMode.LIGHT)
                }
            )
            .addItem(
                RadioMenuItem(
                    label = "Dark",
                    checked = (currentThemeMode == ThemeMode.DARK)
                ) {
                    setBrowserThemeMode(ThemeMode.DARK)
                }
            )
        browserOverflowMenu.addSubmenu(themeMenu)

        val viewMenu = Menu("View")
            .addItem(
                MenuItem("Desktop Browser Mode (1280×800)") {
                    chromeModeOverride = TabbedChromeMode.DESKTOP_BROWSER_TABS
                    updateViewportSize(1280, 800)
                }
            )
            .addItem(
                MenuItem("Mobile Browser Mode (412×915)") {
                    chromeModeOverride = null
                    updateViewportSize(412, 915)
                }
            )
            .addItem(
                MenuItem("Mobile Tab Switcher Overview") {
                    if (!isCompactHybridChromeActive) {
                        chromeModeOverride = TabbedChromeMode.MOBILE_SWITCHER_PILL
                    }
                    toggleMobileTabOverview()
                }
            )
        browserOverflowMenu.addSubmenu(viewMenu)

        browserOverflowMenu.addSeparator()
        browserOverflowMenu.addItem(
            MenuItem(
                label = "Developer Tools",
                shortcutText = "Ctrl+Shift+I",
                disabled = (activePage == null)
            ) {
                toggleDevToolsInActiveTab()
            }
        )
        browserOverflowMenu.addItem(
            MenuItem(
                label = "Inspect Element",
                shortcutText = "Ctrl+Shift+C",
                disabled = (activePage == null)
            ) {
                inspectElementInActiveTab()
            }
        )
        browserOverflowMenu.addSeparator()
        browserOverflowMenu.addItem(
            CheckMenuItem(
                label = "Settings",
                checked = settingsPanel.isVisible
            ) { _ ->
                toggleSettingsPanel()
            }
        )
        browserOverflowMenu.addItem(
            MenuItem("Exit") {
                (application ?: Application.current)?.exit(0)
            }
        )
    }

    /**
     * Opens a new browser tab pointing at [url] using [TabbedFragment.openTab].
     */
    fun openBrowserTab(
        url: String = BrowserTabPageFragment.URL_NEW_TAB,
        title: String? = null,
        selectImmediately: Boolean = true
    ): TabItemSpec {
        val spec = createNewTabSpec(url = url, title = title)
        return openTab(spec, selectImmediately = selectImmediately)
    }

    /**
     * Navigates the active tab to [urlOrQuery], or opens a new active tab if starting from 0 open pages.
     */
    fun navigateActiveTabTo(urlOrQuery: String) {
        val trimmed = urlOrQuery.trim()
        if (trimmed.isEmpty()) return
        val normalized = BrowserTabPageFragment.normalizeOmniboxInput(
            rawInput = trimmed,
            searchPrefix = _sessionState.searchEnginePrefix
        )
        val page = activeTabPageFragment
        if (page == null) {
            openBrowserTab(url = normalized, selectImmediately = true)
        } else {
            page.navigateTo(
                targetUrl = normalized,
                recordHistory = true,
                searchPrefix = _sessionState.searchEnginePrefix
            )
        }
        syncStageEmptyNewTabVisibility()
        syncOmniboxAndNavigationState()
    }

    /**
     * Navigates backward in the active tab's history stack if possible.
     */
    fun navigateBackInActiveTab(): Boolean {
        val moved = activeTabPageFragment?.goBack() ?: false
        syncOmniboxAndNavigationState()
        return moved
    }

    /**
     * Navigates forward in the active tab's history stack if possible.
     */
    fun navigateForwardInActiveTab(): Boolean {
        val moved = activeTabPageFragment?.goForward() ?: false
        syncOmniboxAndNavigationState()
        return moved
    }

    /**
     * Reloads the active tab if one is open.
     */
    fun reloadActiveTab() {
        activeTabPageFragment?.reload()
        syncOmniboxAndNavigationState()
    }

    /**
     * Stops any active page load in the active tab.
     */
    fun stopLoadingInActiveTab() {
        activeTabPageFragment?.stopLoading()
        syncOmniboxAndNavigationState()
    }

    /**
     * Navigates the active tab to [BrowserSessionState.homeUrl], or opens a tab when [homeUrl] is a web page.
     */
    fun navigateHomeInActiveTab() {
        val home = _sessionState.homeUrl.trim().ifEmpty { BrowserTabPageFragment.URL_NEW_TAB }
        val page = activeTabPageFragment
        if (page == null) {
            if (!BrowserTabPageFragment.isNewTabUrl(home)) {
                openBrowserTab(url = home, selectImmediately = true)
            } else {
                syncOmniboxAndNavigationState()
            }
            return
        }
        page.navigateTo(home, recordHistory = true, searchPrefix = _sessionState.searchEnginePrefix)
        syncOmniboxAndNavigationState()
    }

    /**
     * Toggles visibility of the desktop bookmarks bar and persists the preference.
     */
    fun toggleBookmarksBar(): Boolean {
        val nextShow = !_sessionState.showBookmarksBar
        _sessionState = _sessionState.copy(showBookmarksBar = nextShow)
        settingsShowBookmarksCheckBox.isChecked = nextShow
        persistSessionState()
        syncResponsiveBrowserChrome()
        return nextShow
    }

    /**
     * Toggles between light and dark Chromium browser themes.
     */
    fun toggleThemeMode(): ThemeMode {
        val next = if (BrowserChromiumTheme.isDarkTheme(explicitThemeOverride)) {
            ThemeMode.LIGHT
        } else {
            ThemeMode.DARK
        }
        setBrowserThemeMode(next)
        return next
    }

    /**
     * Applies [mode] to the host application (when available) and updates Chromium chrome visuals.
     */
    fun setBrowserThemeMode(mode: ThemeMode) {
        explicitThemeOverride = if (mode == ThemeMode.AUTO) null else mode
        (application ?: Application.current)?.setThemeMode(mode)
        settingsThemeSelect.selectedValue = mode.name
        syncBrowserThemeVisuals()
    }

    /**
     * Toggles visibility of the collapsible browser settings panel.
     */
    fun toggleSettingsPanel(): Boolean {
        val nextVisible = !settingsPanel.isVisible
        if (nextVisible) {
            settingsHomeUrlField.value = _sessionState.homeUrl
            settingsSearchPrefixField.value = _sessionState.searchEnginePrefix
            settingsShowBookmarksCheckBox.isChecked = _sessionState.showBookmarksBar
            val currentThemeMode = explicitThemeOverride
                ?: (application ?: Application.current)?.getThemeMode()
                ?: ThemeMode.AUTO
            settingsThemeSelect.selectedValue = currentThemeMode.name
        }
        settingsPanel.isVisible = nextVisible
        return nextVisible
    }

    /**
     * Updates [sessionState] home URL and search engine prefix, persisting via [PreferenceStore].
     */
    fun updateSessionPreferences(
        homeUrl: String = _sessionState.homeUrl,
        searchEnginePrefix: String = _sessionState.searchEnginePrefix
    ) {
        val cleanHome = homeUrl.trim().ifEmpty { BrowserSessionState.DEFAULT_HOME_URL }
        val cleanSearch = searchEnginePrefix.trim().ifEmpty { BrowserSessionState.DEFAULT_SEARCH_PREFIX }
        _sessionState = _sessionState.copy(
            homeUrl = cleanHome,
            searchEnginePrefix = cleanSearch
        )
        settingsHomeUrlField.value = cleanHome
        settingsSearchPrefixField.value = cleanSearch
        persistSessionState()
        for (spec in tabs) {
            val frag = getTabFragment(spec.tabId) as? BrowserTabPageFragment
            frag?.updateSearchEnginePrefix(cleanSearch)
        }
    }

    private fun applySettingsFromInputs() {
        updateSessionPreferences(
            homeUrl = settingsHomeUrlField.value,
            searchEnginePrefix = settingsSearchPrefixField.value
        )
        settingsPanel.isVisible = false
    }

    /**
     * Clears the in-session navigation history across all tabs.
     */
    fun clearHistory() {
        _globalHistory.clear()
    }

    /**
     * Clears the persistent HTTP cache across all open [WebView] tabs as well as [ImageCacheManager]
     * and [GenericUiHttpClient].
     */
    suspend fun clearBrowsingCache() {
        var clearedAnyWebView = false
        for (tabSpec in tabs) {
            val page = getTabFragment(tabSpec.tabId) as? BrowserTabPageFragment ?: continue
            clearedAnyWebView = true
            page.webView.clearHttpCache()
        }
        if (!clearedAnyWebView && !ImageCacheManager.isWebBrowserManaged) {
            CacheDirectory(
                appName = GenericUI.applicationName.ifBlank { "genericui-webview" },
                subdirectory = WebViewHttpCacheConfig.DEFAULT_SUBDIRECTORY
            ).clear()
        }
        ImageCacheManager.clearCacheAsync()
        GenericUiHttpClient.clearCache()
    }

    /**
     * Adds or removes a bookmark for the currently active navigated tab's URL.
     *
     * @return `true` if the active URL is now bookmarked, or `false` if removed or unavailable.
     */
    fun toggleBookmarkForActiveTab(): Boolean {
        val page = activeTabPageFragment ?: return false
        val targetUrl = page.currentUrl
        if (BrowserTabPageFragment.isNewTabUrl(targetUrl)) return false

        val existingIdx = _bookmarks.indexOfFirst { it.url == targetUrl }
        val isNowBookmarked = if (existingIdx >= 0) {
            _bookmarks.removeAt(existingIdx)
            false
        } else {
            _bookmarks.add(
                BrowserBookmark(
                    id = "bm-${_bookmarks.size + 1}",
                    title = page.currentTitle,
                    url = targetUrl,
                    iconLabel = page.currentIcon?.takeIf { it.isNotBlank() } ?: "★"
                )
            )
            true
        }
        persistBookmarks()
        rebuildBookmarksBar()
        syncAllTabSpeedDials()
        syncOmniboxAndNavigationState()
        return isNowBookmarked
    }

    /**
     * Removes all saved bookmarks and updates the bookmarks bar and New Tab surfaces.
     */
    fun clearBookmarks() {
        _bookmarks.clear()
        persistBookmarks()
        rebuildBookmarksBar()
        syncAllTabSpeedDials()
        syncOmniboxAndNavigationState()
    }

    /**
     * Exports all current [bookmarks] into [writable] using [BrowserBookmark.writeListToBuffer].
     */
    fun exportBookmarksToBuffer(writable: WritableByteBuffer) {
        BrowserBookmark.writeListToBuffer(_bookmarks, writable)
    }

    /**
     * Imports bookmarks from [readable] using [BrowserBookmark.readListFromBuffer] and updates the bookmarks bar.
     */
    fun importBookmarksFromBuffer(readable: ReadableByteBuffer): List<BrowserBookmark> {
        val imported = BrowserBookmark.readListFromBuffer(readable)
        _bookmarks.clear()
        _bookmarks.addAll(imported)
        persistBookmarks()
        rebuildBookmarksBar()
        syncAllTabSpeedDials()
        syncOmniboxAndNavigationState()
        return _bookmarks.toList()
    }

    private fun rebuildBookmarksBar() {
        bookmarksBarRow.clearChildren()
        val palette = BrowserChromiumTheme.resolvePalette(explicitThemeOverride)
        bookmarksBarRow.addChild(Badge("Bookmarks", type = BootstrapType.SECONDARY, pill = true))
        if (_bookmarks.isEmpty()) {
            bookmarksBarRow.addChild(
                Label("No bookmarks saved").apply {
                    addClass("browser-bookmarks-empty")
                    style.apply {
                        color = palette.textSecondary
                        fontSize = CssLength.px(12)
                        margin = CssEdgeLengths.ZERO
                    }
                }
            )
            return
        }
        for (bookmark in _bookmarks) {
            val btn = StyledButton(
                text = "${bookmark.iconLabel} ${bookmark.title}",
                type = null,
                size = BootstrapSize.SM
            ).apply {
                addClass("bookmark-bar-item")
                BrowserChromiumTheme.styleTonalPillButton(
                    button = this,
                    palette = palette,
                    heightPx = 26,
                    horizontalPaddingPx = 10,
                    fontSizePx = 12f
                )
                setOnClick {
                    navigateActiveTabTo(bookmark.url)
                }
            }
            bookmarksBarRow.addChild(btn)
        }
    }

    private fun styleDesktopTabStrip() {
        if (resolvedChromeStyle == TabbedChromeStyle.CHROMIUM) return
        for (child in desktopTabStripContainer.children) {
            if (child is FlexBox && child.hasClass("genericui-tabbed-chip")) {
                val isActive = child.hasClass("active")
                var selectW = 140
                var closeW = 0
                for (inner in child.children) {
                    if (inner is com.nexustools.genericui.component.action.Button &&
                        inner.hasClass("genericui-tabbed-select-btn")
                    ) {
                        inner.type = if (isActive) BootstrapType.PRIMARY else BootstrapType.DARK
                        selectW = (inner.text.length * 6 + 22).coerceIn(104, 232)
                        inner.style.width = CssLength.px(selectW)
                    } else if (inner is com.nexustools.genericui.component.action.Button &&
                        inner.hasClass("genericui-tabbed-close-btn")
                    ) {
                        inner.type = if (isActive) BootstrapType.PRIMARY else BootstrapType.DARK
                        inner.outline = false
                        closeW = 26
                        inner.style.width = CssLength.px(closeW)
                    }
                }
                child.style.width = CssLength.px(selectW + (if (closeW > 0) closeW + 6 else 0))
            } else if (child is com.nexustools.genericui.component.action.Button &&
                child.hasClass("genericui-tabbed-new-tab-btn")
            ) {
                child.type = BootstrapType.SECONDARY
                child.style.width = CssLength.px(34)
            }
        }
    }

    private fun isAppleBackend(): Boolean =
        (resolveActiveFactory() ?: GenericUI.activeFactory)?.backendTarget?.isApple == true

    private fun isAppleGlassChromeActive(): Boolean =
        config.glassChromeOnApple && isAppleBackend()

    private fun activeFullOmniboxText(): String {
        val page = activeTabPageFragment ?: return ""
        val rawUrl = page.currentUrl
        return if (BrowserTabPageFragment.isNewTabUrl(rawUrl)) "" else rawUrl
    }

    private fun syncCompactNavbarBinding() {
        val placement = resolvedCompactChromePlacement
        val expectedLeading = if (placement == CompactChromePlacement.BOTTOM) {
            iosCompactBackButton
        } else {
            androidCompactHomeButton
        }
        val expectedCenter = if (placement == CompactChromePlacement.BOTTOM) {
            iosCompactUrlCapsule
        } else {
            androidCompactUrlPill
        }
        val expectedTrailing = if (placement == CompactChromePlacement.BOTTOM) {
            null
        } else {
            androidCompactOverflowButton
        }
        if (lastBoundCompactPlacement == placement &&
            expectedLeading.parent != null &&
            expectedCenter.parent != null &&
            (expectedTrailing == null || expectedTrailing.parent != null)
        ) {
            return
        }
        lastBoundCompactPlacement = placement
        setCompactTabNavbar(
            leading = expectedLeading,
            center = expectedCenter,
            trailing = expectedTrailing
        )
    }

    override fun onBeforeChromeLayoutSync() {
        val focused = omniboxField.isFocused || iosCompactUrlField.isFocused || androidCompactUrlField.isFocused
        pendingChromeTransitionWasFocused = focused
        pendingChromeTransitionDraft = if (focused) {
            inFlightUrlDraft ?: when {
                omniboxField.isFocused -> omniboxField.value
                iosCompactUrlField.isFocused -> iosCompactUrlField.value
                androidCompactUrlField.isFocused -> androidCompactUrlField.value
                else -> null
            }
        } else {
            null
        }
    }

    private fun handleHybridChromeTransition(
        isCompactHybrid: Boolean,
        placement: CompactChromePlacement
    ) {
        val wasFocused = pendingChromeTransitionWasFocused ||
            omniboxField.isFocused || iosCompactUrlField.isFocused || androidCompactUrlField.isFocused
        val draft = pendingChromeTransitionDraft ?: inFlightUrlDraft ?: when {
            omniboxField.isFocused -> omniboxField.value
            iosCompactUrlField.isFocused -> iosCompactUrlField.value
            androidCompactUrlField.isFocused -> androidCompactUrlField.value
            else -> null
        }
        pendingChromeTransitionWasFocused = false
        pendingChromeTransitionDraft = null

        syncCompactNavbarBinding()
        syncBrowserThemeVisuals()
        syncResponsiveBrowserChrome()
        syncOmniboxAndNavigationState()

        if (wasFocused) {
            isSyncingUrlFocus = true
            try {
                if (omniboxField.isFocused) omniboxField.clearFocus()
                if (iosCompactUrlField.isFocused) iosCompactUrlField.clearFocus()
                if (androidCompactUrlField.isFocused) androidCompactUrlField.clearFocus()

                val targetField = when {
                    !isCompactHybrid -> omniboxField
                    placement == CompactChromePlacement.BOTTOM -> iosCompactUrlField
                    else -> androidCompactUrlField
                }
                val textToRestore = draft ?: activeFullOmniboxText()
                targetField.value = textToRestore
                targetField.requestFocus()
                inFlightUrlDraft = textToRestore
            } finally {
                isSyncingUrlFocus = false
            }
            if (isCompactHybrid && placement == CompactChromePlacement.BOTTOM) {
                syncIosCompactCapsuleFocusState(true)
            } else if (isCompactHybrid) {
                setCompactChromeEditing(false)
                syncAndroidCompactPillFocusState(true)
            } else {
                setCompactChromeEditing(false)
                syncOmniboxPillFocusState(omniboxPill, true)
            }
        }
    }

    private fun syncBrowserThemeVisuals() {
        val palette = BrowserChromiumTheme.resolvePalette(explicitThemeOverride)
        val isApple = isAppleBackend()
        val appleGlass = isAppleGlassChromeActive()
        lastSyncedAppleGlass = appleGlass

        if (palette.isDark) {
            removeClass("browser-theme-light")
            addClass("browser-theme-dark")
        } else {
            removeClass("browser-theme-dark")
            addClass("browser-theme-light")
        }
        if (appleGlass) {
            addClass("browser-apple-glass")
        } else {
            removeClass("browser-apple-glass")
        }

        desktopToolbarRow.style.backgroundColor = RgbaColor.TRANSPARENT

        BrowserChromiumTheme.styleOmniboxPill(
            pill = omniboxPill,
            palette = palette,
            focused = omniboxField.isFocused,
            minWidthPx = 220,
            heightPx = 34,
            horizontalPaddingPx = 6,
            flexGrow = 1f
        )
        BrowserChromiumTheme.styleOmniboxField(
            field = omniboxField,
            palette = palette,
            fontSizePx = 13.5f
        )

        BrowserChromiumTheme.styleLiquidGlassCapsuleButton(
            button = iosCompactBackButton,
            palette = palette,
            isApple = isApple,
            sizePx = 44
        )
        BrowserChromiumTheme.styleLiquidGlassUrlCapsule(
            capsule = iosCompactUrlCapsule,
            palette = palette,
            isApple = isApple,
            focused = iosCompactUrlField.isFocused,
            heightPx = 44,
            useGlass = appleGlass
        )
        BrowserChromiumTheme.styleOmniboxField(
            field = iosCompactUrlField,
            palette = palette,
            fontSizePx = 15f,
            centeredDisplay = !iosCompactUrlField.isFocused,
            zeroPadding = true
        )
        BrowserChromiumTheme.styleCircleIconButton(iosCompactPageMenuButton, palette, sizePx = 28, fontSizePx = 14f)
        BrowserChromiumTheme.styleCircleIconButton(iosCompactReloadButton, palette, sizePx = 28, fontSizePx = 14f)

        BrowserChromiumTheme.styleCircleIconButton(androidCompactHomeButton, palette, sizePx = 40, fontSizePx = 16f)
        BrowserChromiumTheme.styleCircleIconButton(androidCompactOverflowButton, palette, sizePx = 40, fontSizePx = 16f)
        BrowserChromiumTheme.styleCompactTonalUrlPill(
            pill = androidCompactUrlPill,
            palette = palette,
            focused = androidCompactUrlField.isFocused,
            heightPx = 40
        )
        BrowserChromiumTheme.styleCircleIconButton(androidCompactSiteInfoButton, palette, sizePx = 28, fontSizePx = 13f)
        BrowserChromiumTheme.styleOmniboxField(
            field = androidCompactUrlField,
            palette = palette,
            fontSizePx = 14.5f,
            centeredDisplay = false,
            ellipsisUnfocused = true
        )

        val circleButtons = listOf(
            navBackButton,
            navForwardButton,
            reloadButton,
            homeButton,
            browserMenuButton
        )
        for (btn in circleButtons) {
            BrowserChromiumTheme.styleCircleIconButton(btn, palette, sizePx = 30, fontSizePx = 14f)
        }

        val siteInfo = currentSiteInfoState()
        val rawUrl = siteInfo.url
        val isBookmarked = siteInfo.isNavigatedPage && _bookmarks.any { it.url == rawUrl }
        BrowserChromiumTheme.styleSecurityBadgePill(
            button = siteInfoButton,
            palette = palette,
            isSecure = siteInfo.isSecure
        )
        BrowserChromiumTheme.styleBookmarkStarButton(
            button = bookmarkStarButton,
            palette = palette,
            isBookmarked = isBookmarked
        )
        if (siteInfoPopover.isOpen) {
            siteInfoPopover.updateState(siteInfo, explicitThemeOverride)
        } else {
            siteInfoPopover.applyThemeVisuals(explicitThemeOverride)
        }

        BrowserChromiumTheme.stylePillTextField(
            field = settingsHomeUrlField,
            palette = palette,
            minWidthPx = 220,
            heightPx = 36,
            fontSizePx = 13.5f,
            horizontalPaddingPx = 12,
            flexGrow = 1f,
            radiusPx = 10f
        )
        BrowserChromiumTheme.stylePillTextField(
            field = settingsSearchPrefixField,
            palette = palette,
            minWidthPx = 220,
            heightPx = 36,
            fontSizePx = 13.5f,
            horizontalPaddingPx = 12,
            flexGrow = 1f,
            radiusPx = 10f
        )
        BrowserChromiumTheme.styleAccentPillButton(
            button = settingsSaveButton,
            palette = palette,
            heightPx = 34,
            horizontalPaddingPx = 16,
            fontSizePx = 13f
        )
        BrowserChromiumTheme.styleTonalPillButton(
            button = settingsToggleBookmarksButton,
            palette = palette,
            heightPx = 34,
            horizontalPaddingPx = 14,
            fontSizePx = 12.5f
        )
        BrowserChromiumTheme.styleTonalPillButton(
            button = settingsCloseButton,
            palette = palette,
            heightPx = 34,
            horizontalPaddingPx = 14,
            fontSizePx = 12.5f
        )

        bookmarksBarRow.glassSurfaceStyle = if (appleGlass) GlassSurfaceStyle.SUBTLE else GlassSurfaceStyle.NONE
        bookmarksBarRow.isFloatingGlassChrome = appleGlass
        bookmarksBarRow.style.apply {
            backgroundColor = if (appleGlass) RgbaColor.TRANSPARENT else palette.toolbarSurface
            borderWidth = CssEdgeLengths.px(0, 0, 1, 0)
            borderStyle = CssBorderStyle.SOLID
            borderBottomColor = palette.toolbarBorder
        }
        rebuildBookmarksBar()

        defaultNewTabSurface.applyThemeVisuals(explicitThemeOverride)
        for (spec in tabs) {
            val tabFrag = getTabFragment(spec.tabId) as? BrowserTabPageFragment
            tabFrag?.newTabSurface?.applyThemeVisuals(explicitThemeOverride)
        }
    }

    private fun syncAllTabSpeedDials() {
        defaultNewTabSurface.setBookmarks(_bookmarks)
        for (spec in tabs) {
            val frag = getTabFragment(spec.tabId) as? BrowserTabPageFragment
            frag?.setSpeedDialBookmarks(_bookmarks)
        }
    }

    private fun syncStageEmptyNewTabVisibility() {
        defaultNewTabSurface.isVisible = (tabCount == 0 && !isMobileTabOverviewOpen)
    }

    private fun syncLoadingIndicator() {
        val page = activeTabPageFragment
        val isLoading = page?.isPageLoading == true
        reloadButton.text = if (isLoading) "×" else "↻"
        reloadButton.tooltipText = if (isLoading) "Stop loading" else "Reload"

        val compactIcon = if (isLoading) COMPACT_STOP_DATA_URL else COMPACT_RELOAD_DATA_URL
        if (iosCompactReloadButton.image?.sourceUrl != compactIcon) {
            iosCompactReloadButton.setImage(compactIcon, tintToTheme = true)
        }
        iosCompactReloadButton.tooltipText = if (isLoading) "Stop loading" else "Reload"
    }

    /**
     * Synchronizes Desktop/Tablet expanded vs. iOS/Android compact chrome visibility and
     * bookmarks bar visibility with [TabbedFragment.isCompactHybridChromeActive].
     */
    fun syncResponsiveBrowserChrome() {
        syncCompactNavbarBinding()
        if (lastSyncedAppleGlass != isAppleGlassChromeActive()) {
            syncBrowserThemeVisuals()
        }

        val isCompact = isCompactHybridChromeActive
        val isExpanded = !isCompact
        val placement = resolvedCompactChromePlacement
        val showBookmarks = isExpanded && _sessionState.showBookmarksBar
        val expectEmptyVisible = (tabCount == 0 && !isMobileTabOverviewOpen)

        if (lastResponsiveCompactState == isCompact &&
            lastResponsivePlacement == placement &&
            lastBookmarksBarVisible == showBookmarks &&
            lastStageEmptyVisible == expectEmptyVisible &&
            desktopToolbarRow.isVisible == isExpanded
        ) {
            return
        }

        lastResponsiveCompactState = isCompact
        lastResponsivePlacement = placement
        lastBookmarksBarVisible = showBookmarks
        lastStageEmptyVisible = expectEmptyVisible

        desktopToolbarRow.isVisible = isExpanded
        bookmarksBarRow.isVisible = showBookmarks
        syncStageEmptyNewTabVisibility()
        styleDesktopTabStrip()
    }

    private fun syncOmniboxAndNavigationState() {
        val page = activeTabPageFragment
        val rawUrl = page?.currentUrl ?: ""
        val isNewTab = page == null || BrowserTabPageFragment.isNewTabUrl(rawUrl)
        val omniboxText = if (isNewTab) "" else rawUrl
        val compactHost = resolveCompactDisplayHost(omniboxText)

        isSyncingUrlFocus = true
        try {
            if (!omniboxField.isFocused) {
                omniboxField.value = omniboxText
            }
            if (!androidCompactUrlField.isFocused) {
                androidCompactUrlField.value = omniboxText
            }
            iosCompactUrlField.value = if (iosCompactUrlField.isFocused) omniboxText else compactHost
        } finally {
            isSyncingUrlFocus = false
        }

        val siteInfo = currentSiteInfoState()
        siteInfoButton.text = siteInfo.badgeGlyph
        siteInfoButton.tooltipText = siteInfo.tooltipText
        androidCompactSiteInfoButton.tooltipText = siteInfo.tooltipText

        val isBookmarked = !isNewTab && _bookmarks.any { it.url == rawUrl }
        val starGlyph = if (isBookmarked) "★" else "☆"
        val starTooltip = if (isBookmarked) "Remove bookmark for this page" else "Bookmark this tab"
        bookmarkStarButton.text = starGlyph
        bookmarkStarButton.tooltipText = starTooltip
        bookmarkStarButton.isEnabled = !isNewTab
        if (isBookmarked) {
            bookmarkStarButton.addClass("is-bookmarked")
        } else {
            bookmarkStarButton.removeClass("is-bookmarked")
        }

        val palette = BrowserChromiumTheme.resolvePalette(explicitThemeOverride)
        BrowserChromiumTheme.styleSecurityBadgePill(
            button = siteInfoButton,
            palette = palette,
            isSecure = siteInfo.isSecure
        )
        BrowserChromiumTheme.styleBookmarkStarButton(
            button = bookmarkStarButton,
            palette = palette,
            isBookmarked = isBookmarked
        )
        if (siteInfoPopover.isOpen) {
            siteInfoPopover.updateState(siteInfo, explicitThemeOverride)
        }

        val canGoBack = page?.canGoBack == true
        navBackButton.isEnabled = canGoBack
        iosCompactBackButton.isEnabled = canGoBack
        navForwardButton.isEnabled = page?.canGoForward == true
        val canReload = page != null && !isNewTab
        reloadButton.isEnabled = canReload
        iosCompactReloadButton.isEnabled = canReload

        syncLoadingIndicator()
        styleDesktopTabStrip()
    }

    override fun onResize(viewportWidth: Int, viewportHeight: Int) {
        val prevCompact = isCompactHybridChromeActive
        val prevPlacement = resolvedCompactChromePlacement
        super.onResize(viewportWidth, viewportHeight)
        if (isCompactHybridChromeActive != prevCompact ||
            resolvedCompactChromePlacement != prevPlacement ||
            lastResponsiveCompactState != isCompactHybridChromeActive ||
            lastResponsivePlacement != resolvedCompactChromePlacement
        ) {
            syncCompactNavbarBinding()
            syncResponsiveBrowserChrome()
        }
    }

    override fun onBackPressed(): Boolean {
        if (isMobileTabOverviewOpen) {
            closeMobileTabOverview()
            return true
        }
        if (navigateBackInActiveTab()) {
            return true
        }
        return super.onBackPressed()
    }

    companion object {
        private const val IOS_BACK_CHEVRON_SVG: String =
            "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"20\" height=\"20\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"#000000\" stroke-width=\"2.2\" stroke-linecap=\"round\" stroke-linejoin=\"round\">" +
                "<polyline points=\"15 18 9 12 15 6\"/>" +
                "</svg>"

        private val IOS_BACK_CHEVRON_DATA_URL: String =
            DataUrlCodec.encodeUtf8Text(IOS_BACK_CHEVRON_SVG, "image/svg+xml")

        private const val IOS_PAGE_MENU_SVG: String =
            "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"18\" height=\"18\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"#000000\" stroke-width=\"2.0\" stroke-linecap=\"round\">" +
                "<line x1=\"4\" y1=\"7\" x2=\"20\" y2=\"7\"/>" +
                "<line x1=\"4\" y1=\"12\" x2=\"20\" y2=\"12\"/>" +
                "<line x1=\"4\" y1=\"17\" x2=\"14\" y2=\"17\"/>" +
                "</svg>"

        private val IOS_PAGE_MENU_DATA_URL: String =
            DataUrlCodec.encodeUtf8Text(IOS_PAGE_MENU_SVG, "image/svg+xml")

        private const val COMPACT_RELOAD_SVG: String =
            "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"18\" height=\"18\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"#000000\" stroke-width=\"2.0\" stroke-linecap=\"round\" stroke-linejoin=\"round\">" +
                "<path d=\"M21 12a9 9 0 1 1-2.64-6.36\"/>" +
                "<polyline points=\"21 3 21 9 15 9\"/>" +
                "</svg>"

        private val COMPACT_RELOAD_DATA_URL: String =
            DataUrlCodec.encodeUtf8Text(COMPACT_RELOAD_SVG, "image/svg+xml")

        private const val COMPACT_STOP_SVG: String =
            "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"18\" height=\"18\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"#000000\" stroke-width=\"2.1\" stroke-linecap=\"round\">" +
                "<line x1=\"6\" y1=\"6\" x2=\"18\" y2=\"18\"/>" +
                "<line x1=\"18\" y1=\"6\" x2=\"6\" y2=\"18\"/>" +
                "</svg>"

        private val COMPACT_STOP_DATA_URL: String =
            DataUrlCodec.encodeUtf8Text(COMPACT_STOP_SVG, "image/svg+xml")

        private const val ANDROID_HOME_SVG: String =
            "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"20\" height=\"20\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"#000000\" stroke-width=\"2.0\" stroke-linecap=\"round\" stroke-linejoin=\"round\">" +
                "<path d=\"M3 10.5L12 3l9 7.5V20a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z\"/>" +
                "</svg>"

        private val ANDROID_HOME_DATA_URL: String =
            DataUrlCodec.encodeUtf8Text(ANDROID_HOME_SVG, "image/svg+xml")

        private const val ANDROID_SITE_SETTINGS_SVG: String =
            "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"18\" height=\"18\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"#000000\" stroke-width=\"1.9\" stroke-linecap=\"round\">" +
                "<line x1=\"4\" y1=\"8\" x2=\"20\" y2=\"8\"/>" +
                "<circle cx=\"9\" cy=\"8\" r=\"2.2\" fill=\"#000000\"/>" +
                "<line x1=\"4\" y1=\"16\" x2=\"20\" y2=\"16\"/>" +
                "<circle cx=\"15\" cy=\"16\" r=\"2.2\" fill=\"#000000\"/>" +
                "</svg>"

        private val ANDROID_SITE_SETTINGS_DATA_URL: String =
            DataUrlCodec.encodeUtf8Text(ANDROID_SITE_SETTINGS_SVG, "image/svg+xml")

        private const val ANDROID_OVERFLOW_SVG: String =
            "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"20\" height=\"20\" viewBox=\"0 0 24 24\" fill=\"#000000\">" +
                "<circle cx=\"12\" cy=\"5.5\" r=\"1.8\"/>" +
                "<circle cx=\"12\" cy=\"12\" r=\"1.8\"/>" +
                "<circle cx=\"12\" cy=\"18.5\" r=\"1.8\"/>" +
                "</svg>"

        private val ANDROID_OVERFLOW_DATA_URL: String =
            DataUrlCodec.encodeUtf8Text(ANDROID_OVERFLOW_SVG, "image/svg+xml")

        fun resolveCompactDisplayHost(rawUrl: String): String {
            val trimmed = rawUrl.trim()
            if (trimmed.isEmpty() || BrowserTabPageFragment.isNewTabUrl(trimmed)) return ""
            val lower = trimmed.lowercase()
            if (lower.startsWith("about:") ||
                lower.startsWith("genericui:") ||
                lower.startsWith("chrome:")
            ) {
                return trimmed
            }
            if (lower.startsWith("data:")) return "data"
            if (lower.startsWith("file://")) {
                return trimmed.substringAfterLast('/').substringBefore('?').substringBefore('#')
                    .ifBlank { "Local file" }
            }
            val schemeIdx = trimmed.indexOf("://")
            val authorityStart = if (schemeIdx >= 0) schemeIdx + 3 else 0
            if (authorityStart >= trimmed.length) return trimmed
            var authorityEnd = trimmed.length
            for (i in authorityStart until trimmed.length) {
                val ch = trimmed[i]
                if (ch == '/' || ch == '?' || ch == '#') {
                    authorityEnd = i
                    break
                }
            }
            val authority = trimmed.substring(authorityStart, authorityEnd)
            val withoutUserInfo = authority.substringAfterLast('@')
            val hostOnly = if (withoutUserInfo.startsWith("[")) {
                val closeIdx = withoutUserInfo.indexOf(']')
                if (closeIdx >= 0) withoutUserInfo.substring(0, closeIdx + 1) else withoutUserInfo
            } else {
                withoutUserInfo.substringBefore(':')
            }.ifBlank { trimmed }
            return if (hostOnly.startsWith("www.", ignoreCase = true) && hostOnly.length > 4) {
                hostOnly.substring(4)
            } else {
                hostOnly
            }
        }
    }
}
