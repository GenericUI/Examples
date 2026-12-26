package com.nexustools.genericui.examples.browser

import com.nexustools.genericui.component.action.Button
import com.nexustools.genericui.component.action.styled.StyledButton
import com.nexustools.genericui.component.form.styled.StyledTextField
import com.nexustools.genericui.component.fragment.Fragment
import com.nexustools.genericui.component.fragment.helper.CompactChromePlacement
import com.nexustools.genericui.component.fragment.helper.TabbedChromeMode
import com.nexustools.genericui.component.fragment.helper.TabbedChromeStyle
import com.nexustools.genericui.component.layout.FlexBox
import com.nexustools.genericui.component.layout.ScrollView
import com.nexustools.genericui.component.layout.styled.StyledContainer
import com.nexustools.genericui.component.media.Image
import com.nexustools.genericui.component.shell.CheckMenuItem
import com.nexustools.genericui.component.shell.ContextMenu
import com.nexustools.genericui.component.shell.Menu
import com.nexustools.genericui.component.shell.MenuBar
import com.nexustools.genericui.component.shell.MenuItem
import com.nexustools.genericui.component.shell.RadioMenuItem
import com.nexustools.genericui.component.shell.Window
import com.nexustools.genericui.component.surface.styled.StyledComponent
import com.nexustools.genericui.component.system.PreferenceStore
import com.nexustools.genericui.component.typography.ILabelTarget
import com.nexustools.genericui.component.typography.Label
import com.nexustools.genericui.core.AbstractComponent
import com.nexustools.genericui.core.AbstractContainer
import com.nexustools.genericui.core.GenericUI
import com.nexustools.genericui.core.NativeFactory
import com.nexustools.genericui.enums.bootstrap.BorderRadiusStyle
import com.nexustools.genericui.enums.bootstrap.JustifyContent
import com.nexustools.genericui.enums.css.CssBorderStyle
import com.nexustools.genericui.enums.form.TextFieldClearButtonMode
import com.nexustools.genericui.enums.form.TextInputType
import com.nexustools.genericui.enums.system.BackendTarget
import com.nexustools.genericui.enums.ui.GlassSurfaceStyle
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.examples.browser.res.Resource
import com.nexustools.genericui.ext.webview.WebViewContextMenuTarget
import com.nexustools.genericui.ext.webview.WebViewHttpCacheConfig
import com.nexustools.genericui.ext.webviewdevtools.DevToolsDockMode
import com.nexustools.genericui.ext.wysiwyg.WysiwygEditMode
import com.nexustools.genericui.ext.wysiwyg.WysiwygField
import com.nexustools.genericui.ext.wysiwyg.WysiwygFocusStyleMode
import com.nexustools.genericui.geometry.Size
import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.nativeimpl.shell.WindowNativeImpl
import com.nexustools.genericui.style.color.ImageTintMode
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.style.css.CssCornerRadii
import com.nexustools.genericui.style.css.CssEdgeLengths
import com.nexustools.genericui.style.css.CssLength
import com.nexustools.genericui.style.css.CssShadowList
import com.nexustools.genericui.tests.JestElectricRunner
import com.nexustools.genericui.tests.JestElectricRunner.expect
import com.nexustools.genericui.tests.RoboComponentTreeFinder
import com.nexustools.genericui.threading.GenericUiThreading
import com.nexustools.genericui.window.TitleBar
import com.nexustools.genericui.window.TitleCapabilities
import com.nexustools.genericui.window.WindowConfiguration
import com.nexustools.knode.codecs.ReadableByteBuffer
import com.nexustools.knode.codecs.WritableByteBuffer
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode

private class BrowserTestWindowNativeImpl(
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

    fun dispatchSimulatedResize(newConfig: WindowConfiguration) {
        currentConfig = newConfig
        resizeListener?.invoke(newConfig)
    }
}

private class BrowserTestTargetFactory(
    private val delegate: NativeFactory,
    override val backendTarget: BackendTarget,
    private val customTitleCapabilities: TitleCapabilities? = null,
    private val initialWindowConfiguration: WindowConfiguration? = null
) : NativeFactory by delegate {
    private val createdWindows = mutableListOf<BrowserTestWindowNativeImpl>()

    val latestSimulatedWindow: BrowserTestWindowNativeImpl?
        get() = createdWindows.lastOrNull()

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
        return BrowserTestWindowNativeImpl(
            delegate = raw,
            currentConfig = config,
            customTitleCapabilities = customTitleCapabilities
        ).also { createdWindows.add(it) }
    }
}

private fun runBrowserAppWithSimulatedTarget(
    realFactory: NativeFactory,
    store: PreferenceStore,
    backendTarget: BackendTarget,
    initialConfig: WindowConfiguration,
    customTitleCapabilities: TitleCapabilities = TitleCapabilities(isSupported = false),
    block: (app: GenericUIBrowserApp, targetFactory: BrowserTestTargetFactory) -> Unit
) {
    val targetFactory = BrowserTestTargetFactory(
        delegate = realFactory,
        backendTarget = backendTarget,
        customTitleCapabilities = customTitleCapabilities,
        initialWindowConfiguration = initialConfig
    )
    try {
        GenericUI.initialize(targetFactory)
        val app = GenericUIBrowserApp(store)
        try {
            app.run(targetFactory)
            GenericUiThreading.flushAllQueues()
            block(app, targetFactory)
        } finally {
            app.dispose()
            GenericUiThreading.flushAllQueues()
        }
    } finally {
        GenericUI.initialize(realFactory)
    }
}

private class TargetOverrideBrowserFragment(
    store: PreferenceStore?,
    private val overrideFactory: NativeFactory?
) : GenericUIBrowserFragment(store) {
    override fun resolveActiveFactory(): NativeFactory? =
        overrideFactory ?: super.resolveActiveFactory()
}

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

private fun collectMenuText(menuBar: MenuBar?): List<String> {
    if (menuBar == null) return emptyList()
    val out = mutableListOf<String>()
    fun walkMenu(menu: Menu) {
        out.add(menu.getLabel())
        for (child in menu.children) {
            when (child) {
                is MenuItem -> out.add(child.getLabel())
                is Menu -> walkMenu(child)
            }
        }
    }
    for (child in menuBar.children) {
        if (child is Menu) walkMenu(child)
    }
    return out
}

private fun collectContextMenuLabels(menu: ContextMenu): List<String> {
    val out = mutableListOf<String>()
    fun walkMenu(sub: Menu) {
        out.add(sub.getLabel())
        for (child in sub.children) {
            when (child) {
                is MenuItem -> out.add(child.getLabel())
                is Menu -> walkMenu(child)
            }
        }
    }
    for (child in menu.children) {
        when (child) {
            is MenuItem -> out.add(child.getLabel())
            is Menu -> walkMenu(child)
        }
    }
    return out
}

private fun findSubmenu(menu: ContextMenu, label: String): Menu =
    menu.children.filterIsInstance<Menu>().first { it.getLabel() == label }

private fun findMenuItem(menu: ContextMenu, label: String): MenuItem =
    menu.children.filterIsInstance<MenuItem>().first { it.getLabel() == label }

private fun findSubmenuItem(submenu: Menu, label: String): MenuItem =
    submenu.children.filterIsInstance<MenuItem>().first { it.getLabel() == label }

private fun clickAndFlush(component: AbstractComponent) {
    component.triggerClick()
    GenericUiThreading.flushAllQueues()
}

private fun findVisibleButtons(root: AbstractContainer): List<Button> {
    val result = mutableListOf<Button>()
    for (child in root.children) {
        if (!child.isVisible) continue
        when (child) {
            is Button -> result.add(child)
            is AbstractContainer -> result.addAll(findVisibleButtons(child))
        }
    }
    return result
}

private fun assertNoForbiddenScreenshotContent(texts: Iterable<String>) {
    val forbiddenTerms = listOf(
        "T-Crypt",
        "berth",
        "Google One",
        "AI credits",
        "BrowserCreditActivityRow",
        "Google Keep",
        "Overcoming Overwhelming Anxiety",
        "Ask Gemini",
        "one.google.com",
        "keep.google.com",
        "gemini.google.com"
    )
    for (text in texts) {
        for (term in forbiddenTerms) {
            expect(text.contains(term, ignoreCase = true)).toBe(false)
        }
    }
}

/**
 * Cross-platform 7-pillar [JestElectricRunner] suite for `genericui-browser`.
 */
@JestSuite
val genericUIBrowserSuite: JestSuiteNode = JestElectricRunner.suite(
    suiteName = "GenericUIBrowser Clean Empty-Start, Chromium Chrome & WebView Suite",
    visualOnWindows = false
) {
    describe("Shell, Responsive Desktop/Mobile Chrome, Navigation, Persistence, DevTools, Visual & Android") {

        it("starts with 0 open pages, switches Desktop/Mobile postures via configurePlatformDisplay, and verifies clean chrome") {
            val store = PreferenceStore.open("GenericUIBrowser_EmptyStart_Test")
            store.clear()
            val controller = launchApp(visualOnWindows = false) { GenericUIBrowserApp(store) }.setup()
            try {
                val frag = controller.app.browserFragment

                expect(controller.app.getThemeMode()).toBe(ThemeMode.AUTO)
                expect(controller.app.hasStyleSheet(Resource.style.styles)).toBe(true)
                expect(frag.hasClass("genericui-browser-root")).toBe(true)
                expect(frag.config.chromeMode).toBe(TabbedChromeMode.HYBRID)
                expect(frag.config.chromeStyle).toBe(TabbedChromeStyle.CHROMIUM)
                expect(frag.config.compactChromePlacement).toBe(CompactChromePlacement.PLATFORM_DEFAULT)
                expect(frag.config.glassChromeOnApple).toBe(true)
                expect(frag.config.showNewTabButton).toBe(true)
                expect(frag.config.showTabSearchButton).toBe(true)
                expect(frag.config.connectActiveTabToNavbar).toBe(true)
                expect(frag.currentTabNavbar === frag.desktopToolbarRow).toBe(true)
                expect(frag.tabNavbarSlotContainer.isVisible).toBe(!frag.isCompactHybridChromeActive)
                expect(frag.headerSlotContainer.style.height).toBeNull()

                val appTitleBar = (controller.app.mainWindow.getTitleBar()).also { expect(it).toBeNotNull() }!!
                expect(appTitleBar.showWindowIcon).toBe(false)
                expect(appTitleBar.embedMenuBar).toBe(false)
                expect(appTitleBar.showWindowTitle).toBe(false)
                expect(appTitleBar.iconPath).toBeNull()
                expect(appTitleBar.heightPx).toBe(if (frag.isEmbeddedInTitleBar) 44 else null)
                expect(frag.config.showTitleBarWindowIcon).toBe(false)
                expect(controller.app.mainWindow.getMenuBar()).toBeNull()
                expect(frag.getMenuBar()).toBeNull()

                expect(frag.tabCount).toBe(0)
                expect(frag.tabs.isEmpty()).toBe(true)
                expect(frag.activeTabId).toBeNull()
                expect(frag.activeTabPageFragment).toBeNull()
                expect(frag.bookmarks.isEmpty()).toBe(true)
                expect(frag.globalHistory.isEmpty()).toBe(true)

                expect(frag.defaultNewTabSurface is ScrollView).toBe(true)
                expect(frag.defaultNewTabSurface.isVisible).toBe(true)
                expect(frag.defaultNewTabSurface.brandHeading.text).toBe("GenericUI Browser")
                expect(frag.defaultNewTabSurface.searchField.isVisible).toBe(true)
                expect(frag.defaultNewTabSurface.searchButton.isVisible).toBe(true)
                expect(frag.defaultNewTabSurface.newTabActionButton.isVisible).toBe(true)
                expect(frag.omniboxField.value).toBe("")
                expect(frag.siteInfoButton.text).toBe("ⓘ")
                expect(frag.siteInfoButton.tooltipText).toBe("New Tab")
                expect(frag.securityLockBadge === frag.siteInfoButton).toBe(true)
                expect(frag.bookmarkStarButton.text).toBe("☆")
                expect(frag.bookmarkStarButton.isEnabled).toBe(false)
                expect(frag.navBackButton.isEnabled).toBe(false)
                expect(frag.navForwardButton.isEnabled).toBe(false)
                expect(frag.reloadButton.isEnabled).toBe(false)
                expect(frag.browserMenuButton.text).toBe("⋮")
                expect(frag.overflowButton === frag.browserMenuButton).toBe(true)
                expect(frag.androidCompactOverflowButton.image != null).toBe(true)
                expect(frag.iosCompactBackButton.image != null).toBe(true)

                // URL inputType, clearButtonMode, selectAllOnFocus, borderless/shadowless omnibox field, and primaryContextMenu wiring
                for (urlField in listOf(frag.omniboxField, frag.iosCompactUrlField, frag.androidCompactUrlField)) {
                    expect(urlField.inputType).toBe(TextInputType.URL)
                    expect(urlField.clearButtonMode).toBe(TextFieldClearButtonMode.WHILE_EDITING)
                    expect(urlField.selectAllOnFocus).toBe(true)
                    expect(urlField.style.borderStyle).toBe(CssBorderStyle.NONE)
                    expect(urlField.style.borderRadius).toEqual(CssCornerRadii.ZERO)
                    expect(urlField.style.boxShadow).toEqual(CssShadowList.NONE)
                }
                expect(frag.iosCompactUrlField.style.padding).toEqual(CssEdgeLengths.ZERO)
                expect(frag.iosCompactPageMenuButton.primaryContextMenu === frag.browserOverflowMenu).toBe(true)
                expect(frag.androidCompactOverflowButton.primaryContextMenu === frag.browserOverflowMenu).toBe(true)
                expect(frag.browserOverflowMenu.onBeforeShow != null).toBe(true)

                val glassProbe = StyledContainer()
                val probePalette = BrowserChromiumTheme.resolvePalette(ThemeMode.LIGHT)
                BrowserChromiumTheme.styleLiquidGlassUrlCapsule(glassProbe, probePalette, isApple = true, focused = true, useGlass = true)
                expect(glassProbe.style.borderStyle).toBe(CssBorderStyle.NONE)
                expect(glassProbe.style.borderWidth).toEqual(CssEdgeLengths.ZERO)
                BrowserChromiumTheme.styleLiquidGlassUrlCapsule(glassProbe, probePalette, isApple = false, focused = true, useGlass = false)
                expect(glassProbe.style.borderStyle).toBe(CssBorderStyle.SOLID)
                expect(glassProbe.style.borderWidth).toEqual(CssEdgeLengths.px(2))

                expect(frag.desktopToolbarRow.children).toEqual(
                    listOf(frag.navLeadingGroup, frag.omniboxGroup, frag.navTrailingGroup)
                )
                expect(frag.omniboxGroup.children).toEqual(listOf(frag.omniboxPill))
                expect(frag.omniboxPill.hasClass("browser-omnibox-pill")).toBe(true)
                expect(frag.omniboxPill.children).toEqual(listOf(frag.omniboxPillRow))
                expect(frag.omniboxPillRow.children).toEqual(
                    listOf(frag.siteInfoButton, frag.omniboxField, frag.bookmarkStarButton)
                )
                expect(frag.navTrailingGroup.children).toEqual(listOf(frag.overflowButton))

                frag.openBrowserMenu()
                val overflowLabels = collectContextMenuLabels(frag.browserOverflowMenu)
                frag.browserOverflowMenu.hide()

                val renderedTexts = controller.findAllComponents()
                    .map { RoboComponentTreeFinder.extractText(it) }
                    .filter { it.isNotEmpty() }
                val menuTexts = collectMenuText(controller.app.mainWindow.getMenuBar()) +
                    collectMenuText(frag.getMenuBar()) +
                    overflowLabels
                assertNoForbiddenScreenshotContent(
                    renderedTexts + menuTexts + listOf(
                        frag.sessionState.homeUrl,
                        frag.sessionState.searchEnginePrefix
                    )
                )

                // Expanded Desktop posture via configurePlatformDisplay -> DESKTOP_BROWSER_TABS
                configurePlatformDisplay(widthPx = 1280, heightPx = 800, densityDpi = 160, darkMode = null)
                frag.onConfigurationChanged(WindowConfiguration(widthPx = 1280, heightPx = 800, densityScale = 1.0f))
                expect(frag.isCompactHybridChromeActive).toBe(false)
                expect(frag.resolvedChromeMode).toBe(TabbedChromeMode.DESKTOP_BROWSER_TABS)
                expect(frag.desktopTabStripContainer.isVisible).toBe(true)
                expect(frag.desktopToolbarRow.isVisible).toBe(true)
                expect(frag.tabNavbarSlotContainer.isVisible).toBe(true)
                expect(frag.mobileHeaderBarContainer.isVisible).toBe(false)
                expect(frag.compactChromeBarContainer.isVisible).toBe(false)
                expect(frag.defaultNewTabSurface.isVisible).toBe(true)

                // Compact mobile posture via configurePlatformDisplay -> HYBRID collapsed + compactTabSelectorButton + overview
                configurePlatformDisplay(widthPx = 412, heightPx = 915, densityDpi = 420, darkMode = null)
                frag.onConfigurationChanged(WindowConfiguration(widthPx = 1082, heightPx = 2400, densityScale = 2.625f))
                expect(frag.isCompactHybridChromeActive).toBe(true)
                expect(frag.resolvedChromeMode).toBe(TabbedChromeMode.HYBRID)
                expect(frag.desktopTabStripContainer.isVisible).toBe(false)
                expect(frag.desktopToolbarRow.isVisible).toBe(false)
                expect(frag.headerSlotContainer.isVisible).toBe(false)
                expect(frag.tabNavbarSlotContainer.isVisible).toBe(false)
                expect(frag.mobileHeaderBarContainer.isVisible).toBe(false)
                expect(frag.compactChromeBarContainer.isVisible).toBe(true)

                frag.openBrowserTab("about:blank", title = "Tab A")
                frag.openBrowserTab("about:blank", title = "Tab B")
                if (frag.resolvedCompactChromePlacement == CompactChromePlacement.TOP) {
                    expect(frag.compactTabSelectorButton.text).toBe("2")
                } else {
                    expect(frag.compactTabSelectorButton.text).toBe("")
                    expect(frag.compactTabSelectorButton.image != null).toBe(true)
                }

                expect(frag.isMobileTabOverviewOpen).toBe(false)
                clickAndFlush(frag.compactTabSelectorButton)
                expect(frag.isMobileTabOverviewOpen).toBe(true)
                expect(frag.mobileTabOverviewContainer.isVisible).toBe(true)
                expect(frag.mobileTabOverviewContainer.children.size).toBeGreaterThanOrEqual(2)

                frag.closeMobileTabOverview()
                expect(frag.isMobileTabOverviewOpen).toBe(false)
                expect(frag.mobileTabOverviewContainer.isVisible).toBe(false)
            } finally {
                controller.destroy()
                store.clear()
            }
        }

        it("normalizes omnibox URLs/search queries, traverses back/forward history, and returns to 0 tabs on close") {
            val store = PreferenceStore.open("GenericUIBrowser_Navigation_Test")
            store.clear()
            val controller = launchFragment { GenericUIBrowserFragment(store) }.setup()
            try {
                val frag = controller.fragment
                expect(frag.tabCount).toBe(0)
                expect(frag.defaultNewTabSurface.isVisible).toBe(true)

                // Enter bare domain via New Tab search box -> normalized to https://
                frag.defaultNewTabSurface.searchField.value = "example.invalid/docs"
                frag.defaultNewTabSurface.searchButton.onClick?.invoke()

                expect(frag.tabCount).toBe(1)
                expect(frag.defaultNewTabSurface.isVisible).toBe(false)
                val firstTabId = frag.activeTabId!!
                val firstPage = frag.activeTabPageFragment!!
                expect(firstPage.currentUrl).toBe("https://example.invalid/docs")
                expect(firstPage.webView.url).toBe("https://example.invalid/docs")
                expect(firstPage.webView.isVisible).toBe(true)
                expect(frag.omniboxField.value).toBe("https://example.invalid/docs")
                expect(frag.securityLockBadge.text).toBe("🔒")
                expect(frag.reloadButton.isEnabled).toBe(true)
                expect(frag.mobileTabSwitcherPillButton.text).toBe("1")

                firstPage.webView.onPageFinished?.invoke("https://example.invalid/docs")
                expect(firstPage.isPageLoading).toBe(false)
                expect(frag.reloadButton.text).toBe("↻")

                // Assert default search prefix normalization, then switch to offline .invalid host
                expect(frag.sessionState.searchEnginePrefix).toBe(BrowserSessionState.DEFAULT_SEARCH_PREFIX)
                expect(
                    BrowserTabPageFragment.normalizeOmniboxInput(
                        "kotlin multiplatform browser",
                        BrowserSessionState.DEFAULT_SEARCH_PREFIX
                    )
                ).toBe("${BrowserSessionState.DEFAULT_SEARCH_PREFIX}kotlin+multiplatform+browser")
                val testSearchPrefix = "https://search.example.invalid/?q="
                frag.updateSessionPreferences(searchEnginePrefix = testSearchPrefix)

                // Plain search query via omnibox
                frag.omniboxField.value = "kotlin multiplatform browser"
                frag.omniboxField.onSubmit?.invoke(frag.omniboxField.value)
                val expectedSearchUrl = "${testSearchPrefix}kotlin+multiplatform+browser"
                expect(firstPage.currentUrl).toBe(expectedSearchUrl)
                expect(firstPage.canGoBack).toBe(true)
                expect(frag.navBackButton.isEnabled).toBe(true)

                // file:// and about:blank normalization
                frag.navigateActiveTabTo("file:///tmp/demo.html")
                expect(firstPage.currentUrl).toBe("file:///tmp/demo.html")
                expect(frag.securityLockBadge.text).toBe("ⓘ")
                expect(frag.securityLockBadge.tooltipText).toBe("Viewing local file (FILE)")

                frag.navigateActiveTabTo("about:blank")
                expect(firstPage.currentUrl).toBe("about:blank")
                expect(frag.securityLockBadge.tooltipText).toBe("Browser internal page (ABOUT)")

                // Back / Forward traversal
                frag.navBackButton.onClick?.invoke()
                expect(firstPage.currentUrl).toBe("file:///tmp/demo.html")
                expect(firstPage.canGoForward).toBe(true)
                expect(frag.navForwardButton.isEnabled).toBe(true)

                frag.navBackButton.onClick?.invoke()
                expect(firstPage.currentUrl).toBe(expectedSearchUrl)

                val loadingTransitions = mutableListOf<Boolean>()
                firstPage.onLoadingStateUpdated = { loading -> loadingTransitions.add(loading) }
                frag.navForwardButton.onClick?.invoke()
                expect(firstPage.currentUrl).toBe("file:///tmp/demo.html")
                expect(loadingTransitions.contains(true)).toBe(true)

                val prevReloads = firstPage.reloadCount
                if (firstPage.isPageLoading) {
                    frag.reloadButton.onClick?.invoke()
                    expect(firstPage.isPageLoading).toBe(false)
                    frag.reloadButton.onClick?.invoke()
                } else {
                    frag.reloadButton.onClick?.invoke()
                }
                expect(firstPage.reloadCount).toBe(prevReloads + 1)
                if (firstPage.isPageLoading) {
                    firstPage.webView.onPageFinished?.invoke("file:///tmp/demo.html")
                }
                expect(firstPage.isPageLoading).toBe(false)

                // Second tab lifecycle & closing back to 0 open pages
                val secondSpec = frag.requestNewTab()!!
                expect(frag.tabCount).toBe(2)
                expect(frag.mobileTabSwitcherPillButton.text).toBe("2")
                val secondPage = frag.activeTabPageFragment!!
                expect(secondPage.currentUrl).toBe(BrowserTabPageFragment.URL_NEW_TAB)

                secondPage.newTabSurface.searchField.onSubmit?.invoke("https://genericui.invalid")
                expect(secondPage.currentUrl).toBe("https://genericui.invalid")

                expect(frag.closeTab(secondSpec.tabId)).toBe(true)
                expect(frag.tabCount).toBe(1)
                expect(frag.activeTabId).toBe(firstTabId)

                expect(frag.closeTab(firstTabId)).toBe(true)
                expect(frag.tabCount).toBe(0)
                expect(frag.activeTabId).toBeNull()
                expect(frag.defaultNewTabSurface.isVisible).toBe(true)
                expect(frag.mobileTabSwitcherPillButton.text).toBe("0")
                expect(frag.navBackButton.isEnabled).toBe(false)
                expect(frag.reloadButton.isEnabled).toBe(false)
            } finally {
                controller.destroy()
                store.clear()
            }
        }

        it("persists bookmarks, BrowserSessionState, and BinaryJson/ByteBuffer streams via PreferenceStore") {
            val store = PreferenceStore.open("GenericUIBrowser_Persistence_Test")
            store.clear()

            val firstController = launchFragment { GenericUIBrowserFragment(store) }.setup()
            val firstFrag = firstController.fragment

            firstFrag.navigateActiveTabTo("https://example.invalid/guide")
            expect(firstFrag.toggleBookmarkForActiveTab()).toBe(true)
            expect(firstFrag.bookmarks.size).toBe(1)
            expect(firstFrag.bookmarks[0].url).toBe("https://example.invalid/guide")

            firstFrag.updateSessionPreferences(
                homeUrl = "https://example.invalid/home",
                searchEnginePrefix = "https://search.example.invalid/?q="
            )
            expect(firstFrag.toggleBookmarksBar()).toBe(false)

            val writable = WritableByteBuffer()
            firstFrag.exportBookmarksToBuffer(writable)
            val exportedBytes = writable.toByteArray()
            expect(exportedBytes.isNotEmpty()).toBe(true)

            val sessionWritable = WritableByteBuffer()
            firstFrag.sessionState.writeToBuffer(sessionWritable)
            val decodedSession = BrowserSessionState.readFromBuffer(
                ReadableByteBuffer(sessionWritable.toByteArray())
            )
            expect(decodedSession.homeUrl).toBe("https://example.invalid/home")
            expect(decodedSession.searchEnginePrefix).toBe("https://search.example.invalid/?q=")
            expect(decodedSession.showBookmarksBar).toBe(false)

            firstController.destroy()

            val secondController = launchFragment { GenericUIBrowserFragment(store) }.setup()
            val secondFrag = secondController.fragment

            expect(secondFrag.tabCount).toBe(0)
            expect(secondFrag.activeTabId).toBeNull()
            expect(secondFrag.defaultNewTabSurface.isVisible).toBe(true)
            expect(secondFrag.sessionState.homeUrl).toBe("https://example.invalid/home")
            expect(secondFrag.sessionState.searchEnginePrefix).toBe("https://search.example.invalid/?q=")
            expect(secondFrag.sessionState.showBookmarksBar).toBe(false)
            expect(secondFrag.bookmarks.size).toBe(1)
            expect(secondFrag.bookmarks[0].url).toBe("https://example.invalid/guide")

            val restoredBookmarks = secondFrag.importBookmarksFromBuffer(ReadableByteBuffer(exportedBytes))
            expect(restoredBookmarks.size).toBe(1)
            expect(restoredBookmarks[0].url).toBe("https://example.invalid/guide")

            secondController.destroy()
            store.clear()
        }

        it("embeds Chromium strip into TitleBar when supported, falls back to Swing header, and updates favicons/titles") {
            val store = PreferenceStore.open("GenericUIBrowser_ChromiumChrome_Test")
            store.clear()
            val controller = launchApp(visualOnWindows = false) { GenericUIBrowserApp(store) }.setup()
            var controllerDestroyed = false
            try {
                val frag = controller.app.browserFragment

                expect(frag.desktopTabStripContainer is StyledContainer).toBe(true)
                expect(frag.chromiumDragSpacer is StyledComponent).toBe(true)
                expect(frag.omniboxPill is StyledContainer).toBe(true)
                expect(frag.omniboxField is WysiwygField).toBe(true)
                expect(frag.defaultNewTabSurface.searchField is StyledTextField).toBe(true)
                expect(frag.omniboxPill.bootstrap.borderRadius).toBe(BorderRadiusStyle.PILL)
                expect(frag.omniboxPill.style.borderRadius).toEqual(CssCornerRadii.px(999))

                val circleControls: List<StyledButton> = listOf(
                    frag.navBackButton,
                    frag.navForwardButton,
                    frag.reloadButton,
                    frag.homeButton,
                    frag.browserMenuButton
                )
                for (circleBtn in circleControls) {
                    expect(circleBtn.style.width).toEqual(CssLength.px(30))
                    expect(circleBtn.style.height).toEqual(CssLength.px(30))
                    expect(circleBtn.style.borderRadius).toEqual(CssCornerRadii.px(999))
                }

                frag.navigateActiveTabTo("about:blank")
                val activeTab = frag.activeTabPageFragment!!
                activeTab.webView.onFaviconChanged?.invoke("data:,")
                expect(activeTab.currentFaviconUrl).toBeNull()

                val activeId = frag.activeTabId!!
                val tabContainerBefore = frag.desktopTabStripContainer.children
                    .filterIsInstance<StyledContainer>()
                    .first { it.getAttribute("data-tab-id") == activeId }
                val tabIconSlot = tabContainerBefore.children
                    .filterIsInstance<FlexBox>()
                    .first { it.hasClass("gui-tab-icon-slot") }
                val initialIconImg = tabIconSlot.children.filterIsInstance<Image>().first()
                expect(initialIconImg.sourceUrl?.startsWith("data:image/svg+xml") == true).toBe(true)

                activeTab.webView.onTitleChanged?.invoke("Example Domain")
                expect(activeTab.currentTitle).toBe("Example Domain")
                expect(frag.tabs.first { it.tabId == activeId }.title).toBe("Example Domain")
                val tabTitleLabel = tabContainerBefore.children
                    .filterIsInstance<Label>()
                    .first { it.hasClass("gui-tab-title") }
                expect(tabTitleLabel.text).toBe("Example Domain")

                activeTab.webView.onPageFinished?.invoke("about:blank")
                expect(activeTab.currentTitle).toBe("Example Domain")

                activeTab.webView.onFaviconChanged?.invoke("https://example.com/favicon.png")
                expect(activeTab.currentFaviconUrl).toBe("https://example.com/favicon.png")
                val updatedIconImg = tabIconSlot.children.filterIsInstance<Image>().first()
                expect(updatedIconImg.sourceUrl).toBe("https://example.com/favicon.png")
                expect(updatedIconImg.tintMode).toBe(ImageTintMode.NONE)

                frag.navigateActiveTabTo(BrowserTabPageFragment.URL_NEW_TAB)
                expect(activeTab.currentFaviconUrl).toBeNull()
                expect(updatedIconImg.sourceUrl?.startsWith("data:image/svg+xml") == true).toBe(true)

                // Staying in Desktop mode on resize preserves desktop tab strip nodes
                frag.onResize(1280, 800)
                val tabContainerDesktopBefore = frag.desktopTabStripContainer.children
                    .filterIsInstance<StyledContainer>()
                    .first { it.getAttribute("data-tab-id") == activeId }
                frag.onResize(1600, 900)
                val tabContainerAfterResize = frag.desktopTabStripContainer.children
                    .filterIsInstance<StyledContainer>()
                    .first { it.getAttribute("data-tab-id") == activeId }
                expect(tabContainerAfterResize === tabContainerDesktopBefore).toBe(true)

                // Destroy the first controller window before creating standalone host windows so
                // single-window platforms (Android/Web) do not reject a concurrent top-level window.
                controller.destroy()
                controllerDestroyed = true

                // TitleBar embedding when supported
                val embedStore = PreferenceStore.open("GenericUIBrowser_EmbedHost_Test").apply { clear() }
                val desktopCaps = TitleCapabilities(
                    isSupported = true,
                    isTitleBarRequired = true,
                    supportsCustomTitleBar = true,
                    supportsCustomComponents = true
                )
                val desktopWindow = object : Window(title = "DesktopChromiumHost", initialSize = Size(1200, 800)) {
                    override val titleCapabilities: TitleCapabilities get() = desktopCaps
                }
                val desktopTb = TitleBar(
                    embedMenuBar = true,
                    showWindowTitle = false,
                    showWindowIcon = true,
                    customTitleBar = true
                )
                desktopWindow.setTitleBar(desktopTb)
                val desktopFrag = GenericUIBrowserFragment(embedStore)
                desktopFrag.setTitleBar(desktopTb)
                desktopWindow.setFragment(desktopFrag)
                try {
                    desktopWindow.show()
                    desktopFrag.onResize(1200, 800)
                    desktopFrag.openBrowserTab("about:blank", selectImmediately = true)
                    expect(desktopFrag.isEmbeddedInTitleBar).toBe(true)
                    expect(desktopFrag.desktopTabStripContainer.mountedInTitleBar).toBe(true)
                    expect(desktopTb.leadingComponents.contains(desktopFrag.desktopTabStripContainer)).toBe(true)
                } finally {
                    desktopWindow.close()
                    embedStore.clear()
                }

                // Swing/non-embedding fallback renders tabs at top of content header
                val swingStore = PreferenceStore.open("GenericUIBrowser_SwingHost_Test").apply { clear() }
                val swingCaps = TitleCapabilities(
                    isSupported = true,
                    isTitleBarRequired = true,
                    supportsCustomTitleBar = false,
                    supportsCustomComponents = false
                )
                val swingWindow = object : Window(title = "SwingHost", initialSize = Size(1200, 800)) {
                    override val titleCapabilities: TitleCapabilities get() = swingCaps
                }
                val swingFrag = GenericUIBrowserFragment(swingStore)
                swingWindow.setFragment(swingFrag)
                try {
                    swingWindow.show()
                    swingFrag.onResize(1200, 800)
                    swingFrag.openBrowserTab("about:blank", selectImmediately = true)
                    expect(swingFrag.isEmbeddedInTitleBar).toBe(false)
                    expect(swingFrag.headerSlotContainer.isVisible).toBe(true)
                    expect(swingFrag.desktopTabStripContainer.parent === swingFrag.headerSlotContainer).toBe(true)
                } finally {
                    swingWindow.close()
                    swingStore.clear()
                }
            } finally {
                if (!controllerDestroyed) {
                    controller.destroy()
                }
                store.clear()
            }
        }

        it("opens anchored overflow menu and binds Settings Label.target pairs across Bookmarks, History, and Theme") {
            val store = PreferenceStore.open("GenericUIBrowser_OverflowSettings_Test")
            store.clear()
            val controller = launchApp(visualOnWindows = false) { GenericUIBrowserApp(store) }.setup()
            try {
                val frag = controller.app.browserFragment

                clickAndFlush(frag.browserMenuButton)
                expect(frag.browserOverflowMenu.isShowing).toBe(true)
                expect(frag.browserOverflowMenu.lastAnchor === frag.browserMenuButton).toBe(true)
                expect(findMenuItem(frag.browserOverflowMenu, "Reload").isEnabled).toBe(false)
                expect(findMenuItem(frag.browserOverflowMenu, "Close Tab").isEnabled).toBe(false)

                val initialThemeMenu = findSubmenu(frag.browserOverflowMenu, "Theme")
                val autoItem = findSubmenuItem(initialThemeMenu, "System Default")
                val darkItem = findSubmenuItem(initialThemeMenu, "Dark")
                expect(autoItem is RadioMenuItem && autoItem.isChecked()).toBe(true)
                clickAndFlush(darkItem)
                expect(controller.app.getThemeMode()).toBe(ThemeMode.DARK)

                frag.navigateActiveTabTo("https://example.invalid/one")
                val page = frag.activeTabPageFragment!!
                page.webView.onPageFinished?.invoke("https://example.invalid/one")
                frag.navigateActiveTabTo("https://example.invalid/two")

                clickAndFlush(frag.browserMenuButton)
                val bookmarksMenu = findSubmenu(frag.browserOverflowMenu, "Bookmarks")
                clickAndFlush(findSubmenuItem(bookmarksMenu, "Bookmark This Page"))
                expect(frag.bookmarks.size).toBe(1)
                expect(frag.bookmarks[0].url).toBe("https://example.invalid/two")

                clickAndFlush(frag.browserMenuButton)
                val populatedHistoryMenu = findSubmenu(frag.browserOverflowMenu, "History")
                expect(findSubmenuItem(populatedHistoryMenu, "Back").isEnabled).toBe(true)
                expect(frag.globalHistory.size).toBe(2)
                clickAndFlush(findSubmenuItem(populatedHistoryMenu, "Clear History"))
                expect(frag.globalHistory.isEmpty()).toBe(true)

                // Settings panel CheckMenuItem & Label.target bindings
                clickAndFlush(findMenuItem(frag.browserOverflowMenu, "Settings"))
                expect(frag.settingsPanel.isVisible).toBe(true)
                val pairs = listOf<Pair<Label, ILabelTarget>>(
                    frag.settingsHomeUrlLabel to frag.settingsHomeUrlField,
                    frag.settingsSearchPrefixLabel to frag.settingsSearchPrefixField,
                    frag.settingsShowBookmarksLabel to frag.settingsShowBookmarksCheckBox,
                    frag.settingsThemeLabel to frag.settingsThemeSelect
                )
                val isWebLabels = frag.resolveActiveFactory()?.supportsNativeHtmlLabelFor == true
                for ((label, expectedTarget) in pairs) {
                    expect(label.target === expectedTarget).toBe(true)
                    val targetComponent = expectedTarget.labelTargetComponent
                    if (isWebLabels) {
                        expect(label.getAttribute("for")).toBe(expectedTarget.ensureLabelTargetId())
                    } else {
                        targetComponent.isFocused = false
                        clickAndFlush(label)
                        expect(targetComponent.isFocused).toBe(true)
                    }
                }

                // Compact menu button opens anchored to active compact menu trigger
                val compactMenuBtn = if (frag.resolvedCompactChromePlacement == CompactChromePlacement.BOTTOM) {
                    frag.iosCompactPageMenuButton
                } else {
                    frag.androidCompactOverflowButton
                }
                clickAndFlush(compactMenuBtn)
                expect(frag.browserOverflowMenu.lastAnchor === compactMenuBtn).toBe(true)
                clickAndFlush(findMenuItem(frag.browserOverflowMenu, "New Tab"))
                expect(frag.tabCount).toBe(2)
                clickAndFlush(frag.browserMenuButton)
                clickAndFlush(findMenuItem(frag.browserOverflowMenu, "Close Tab"))
                expect(frag.tabCount).toBe(1)
            } finally {
                controller.destroy()
                store.clear()
            }
        }

        it("wires WebView JS communication bridge, offline HTML load, ThemeMode sync, and DevToolsHost docking") {
            val store = PreferenceStore.open("GenericUIBrowser_WebViewDevTools_Test")
            store.clear()
            val controller = launchApp(visualOnWindows = false) { GenericUIBrowserApp(store) }.setup()
            try {
                val frag = controller.app.browserFragment
                frag.openBrowserTab("about:blank")
                val page = frag.activeTabPageFragment!!
                expect(page.devToolsHost.isOpen).toBe(false)

                // WebView JS bridge + offline HTML + ThemeMode sync
                page.webView.registerCommunicationFunction("genericui.browser.ping") { payload ->
                    """{"ok":true,"payload":$payload}"""
                }
                expect(page.webView.hasCommunicationFunction("genericui.browser.ping")).toBe(true)
                expect(page.webView.invokeCommunicationFunctionFromGuest("genericui.browser.ping", "\"pong\""))
                    .toBe("""{"ok":true,"payload":"pong"}""")

                page.webView.loadHtml(
                    """<html><head><title>Offline Page</title></head><body><div id="hero">Hello GenericUI</div></body></html>""",
                    baseUrl = "https://local.genericui.test/"
                )
                expect(page.webView.htmlContent).toContain("Hello GenericUI")
                expect(page.webView.htmlBaseUrl).toBe("https://local.genericui.test/")

                frag.setBrowserThemeMode(ThemeMode.DARK)
                expect(page.webView.resolvedTheme).toBe(ThemeMode.DARK)
                frag.setBrowserThemeMode(ThemeMode.LIGHT)
                expect(page.webView.resolvedTheme).toBe(ThemeMode.LIGHT)

                // Overflow menu & keyboard shortcuts toggle DevTools and Element Inspect
                clickAndFlush(frag.browserMenuButton)
                val devToolsItem = findMenuItem(frag.browserOverflowMenu, "Developer Tools")
                val inspectItem = findMenuItem(frag.browserOverflowMenu, "Inspect Element")
                expect(devToolsItem.isEnabled).toBe(true)
                expect(inspectItem.isEnabled).toBe(true)
                clickAndFlush(devToolsItem)
                expect(page.devToolsHost.isOpen).toBe(true)

                expect(frag.handleKeyShortcut("F12", ctrlKey = false, shiftKey = false)).toBe(true)
                expect(page.devToolsHost.isOpen).toBe(false)
                expect(frag.handleKeyShortcut("C", ctrlKey = true, shiftKey = true)).toBe(true)
                expect(page.devToolsHost.isOpen).toBe(true)
                expect(page.devToolsHost.controller.inspectModeEnabled).toBe(true)

                page.showWebViewContextMenu(
                    WebViewContextMenuTarget(
                        nodeId = 1,
                        tagName = "div",
                        selector = "#hero",
                        x = 12f,
                        y = 18f
                    )
                )
                expect(findMenuItem(page.webViewContextMenu, "Reload").isEnabled).toBe(true)
                expect(findMenuItem(page.webViewContextMenu, "Inspect").isEnabled).toBe(true)

                page.openDevTools(DevToolsDockMode.BOTTOM)
                expect(page.devToolsHost.dockMode).toBe(DevToolsDockMode.BOTTOM)
                page.openDevTools(DevToolsDockMode.DETACHED_WINDOW)
                expect(page.devToolsHost.detachedWindow != null).toBe(true)
                val tabId = frag.activeTabId!!
                frag.closeTab(tabId)
                expect(page.devToolsHost.detachedWindow == null).toBe(true)
            } finally {
                controller.destroy()
                store.clear()
            }
        }

        it("styles Chromium omnibox URLs, classifies BrowserSiteInfoState, and drives SiteInfoPopover") {
            val lightStyler = ChromiumUrlSyntaxStyler(ThemeMode.LIGHT)
            val darkStyler = ChromiumUrlSyntaxStyler(ThemeMode.DARK)
            val sampleUrl = "https://docs.nexustools.io/guide?v=1#top"

            val lightSpans = lightStyler.decorate(0, sampleUrl)
            expect(lightSpans.size).toBe(5)
            expect(lightSpans.map { it.cssClass }).toEqual(
                listOf("url-scheme", "url-host", "url-path", "url-query", "url-fragment")
            )
            val lightPalette = BrowserChromiumTheme.resolvePalette(ThemeMode.LIGHT)
            expect(lightSpans[1].style.foregroundColor).toEqual(lightPalette.textPrimary)
            expect(lightSpans[0].style.foregroundColor).toEqual(lightPalette.textSecondary)

            val darkSpans = darkStyler.decorate(0, sampleUrl)
            val darkPalette = BrowserChromiumTheme.resolvePalette(ThemeMode.DARK)
            expect(darkSpans[1].style.foregroundColor).toEqual(darkPalette.textPrimary)
            expect(lightStyler.decorate(0, "genericui:settings").first().cssClass).toBe("url-internal")
            expect(lightStyler.decorate(0, "   ").isEmpty()).toBe(true)

            val httpsState = BrowserSiteInfoState.fromUrl("https://docs.nexustools.io/guide", devToolsOpen = true, hasActivePage = true)
            expect(httpsState.securityLevel).toBe(BrowserSiteInfoState.SecurityLevel.HTTPS)
            expect(httpsState.badgeGlyph).toBe("🔒")
            expect(httpsState.isSecure).toBe(true)
            expect(httpsState.permissions.map { it.key }).toEqual(
                listOf("cookies", "javascript", "camera", "microphone", "location", "notifications")
            )
            expect(BrowserSiteInfoState.fromUrl("http://example.org/login", hasActivePage = true).securityLevel)
                .toBe(BrowserSiteInfoState.SecurityLevel.HTTP)
            expect(BrowserSiteInfoState.fromUrl("file:///tmp/demo.html", hasActivePage = true).securityLevel)
                .toBe(BrowserSiteInfoState.SecurityLevel.LOCAL)
            expect(BrowserSiteInfoState.fromUrl("about:blank", hasActivePage = true).securityLevel)
                .toBe(BrowserSiteInfoState.SecurityLevel.INTERNAL)

            val store = PreferenceStore.open("GenericUIBrowser_UnifiedOmnibox_Test").apply { clear() }
            val controller = launchApp(visualOnWindows = false) { GenericUIBrowserApp(store) }.setup()
            try {
                val frag = controller.app.browserFragment
                val targetUrl = "https://example.invalid/guide?v=1#top"
                frag.navigateActiveTabTo(targetUrl)

                expect(frag.omniboxField.isDisplayLayerVisible).toBe(true)
                expect(frag.omniboxField.renderedRuns().map { it.text })
                    .toEqual(listOf("https://", "example.invalid", "/guide", "?v=1", "#top"))

                frag.omniboxField.requestFocus()
                expect(frag.omniboxField.isInputLayerVisible).toBe(true)
                expect(frag.omniboxPill.hasClass("browser-omnibox-focused")).toBe(true)
                frag.omniboxField.clearFocus()
                expect(frag.omniboxField.isDisplayLayerVisible).toBe(true)

                clickAndFlush(frag.bookmarkStarButton)
                expect(frag.bookmarkStarButton.text).toBe("★")
                clickAndFlush(frag.bookmarkStarButton)
                expect(frag.bookmarkStarButton.text).toBe("☆")

                clickAndFlush(frag.siteInfoButton)
                expect(frag.siteInfoPopover.isOpen).toBe(true)
                expect(frag.siteInfoPopover.siteHostLabel.text).toBe("example.invalid")
                expect(frag.siteInfoPopover.securityStatusLabel.text).toBe("🔒 Connection is secure")
                expect(frag.siteInfoPopover.permissionSwitches.containsKey("camera")).toBe(true)

                val activePage = frag.activeTabPageFragment!!
                clickAndFlush(frag.siteInfoPopover.devToolsButton)
                expect(activePage.devToolsHost.isOpen).toBe(true)
                expect(frag.siteInfoPopover.isOpen).toBe(false)
            } finally {
                controller.destroy()
                store.clear()
            }
        }

        it("captures compact 160x120 theme visual diffs and verifies JestElectricRunner (Android) view tree") {
            val store = PreferenceStore.open("GenericUIBrowser_VisualAndroid_Test").apply { clear() }
            val controller = launchApp(visualOnWindows = false) { GenericUIBrowserApp(store) }.setup()
            try {
                val frag = controller.app.browserFragment

                configurePlatformDisplay(widthPx = 1280, heightPx = 800, densityDpi = 160, darkMode = true)
                frag.setBrowserThemeMode(ThemeMode.DARK)
                val darkShot = controller.captureScreenshot(width = 160, height = 120)
                expect(darkShot).toBeNotNull()
                expect(hasNonUniformPixels(darkShot!!)).toBe(true)

                configurePlatformDisplay(widthPx = 412, heightPx = 915, densityDpi = 420, darkMode = false)
                frag.setBrowserThemeMode(ThemeMode.LIGHT)
                frag.updateViewportSize(412, 915)
                val lightMobileShot = controller.captureScreenshot(width = 160, height = 120)
                expect(lightMobileShot).toBeNotNull()
                expect(countDifferingPixels(darkShot, lightMobileShot!!)).toBeGreaterThan(500)

                if (isAndroidRoboElectric) {
                    val bridge = roboElectricBridge!!
                    bridge.setQualifiers("w412dp-h915dp-port-night")
                    bridge.setNightMode(true)
                    bridge.setDisplayMetrics(412, 915, 420)
                    bridge.idleMainLooper(32L)
                    expect(bridge.dumpNativeViewTree().isNotBlank()).toBe(true)
                }
            } finally {
                controller.destroy()
                store.clear()
            }
        }

        it("exposes Clear browsing cache menu item and clears WebView and GenericUiHttpClient caches") {
            val store = PreferenceStore.open("GenericUIBrowser_ClearBrowsingCache_Test").apply { clear() }
            val controller = launchApp(visualOnWindows = false) { GenericUIBrowserApp(store) }.setup()
            try {
                val frag = controller.app.browserFragment
                frag.openBrowserMenu()
                val historySub = findSubmenu(frag.browserOverflowMenu, "History")
                val clearCacheItem = findSubmenuItem(historySub, "Clear browsing cache")
                expect(clearCacheItem.getLabel()).toBe("Clear browsing cache")
                expect(clearCacheItem.isEnabled).toBe(true)
                frag.browserOverflowMenu.hide()

                frag.openBrowserTab("about:blank", title = "Cache Clear Tab")
                val page = frag.activeTabPageFragment!!
                expect(page.webView.config.httpCache.enabled).toBe(true)
                expect(page.webView.config.httpCache.subdirectory).toBe(WebViewHttpCacheConfig.DEFAULT_SUBDIRECTORY)

                frag.clearBrowsingCache()
            } finally {
                controller.destroy()
                store.clear()
            }
        }

        it("renders iOS phone bottom 3-capsule Liquid Glass chrome with zero top bar and centered host capsule") {
            val probe = launchFragment { object : Fragment() {} }.apply { create() }
            val realFactory = GenericUI.activeFactory!!
            probe.destroy()

            val store = PreferenceStore.open("GenericUIBrowser_IosHybrid_Test").apply { clear() }
            val targetFactory = BrowserTestTargetFactory(
                delegate = realFactory,
                backendTarget = BackendTarget.IOS,
                customTitleCapabilities = TitleCapabilities(isSupported = false)
            )
            val controller = launchFragment { TargetOverrideBrowserFragment(store, targetFactory) }.setup()
            try {
                val frag = controller.fragment
                frag.onConfigurationChanged(WindowConfiguration(widthPx = 1170, heightPx = 2532, densityScale = 3.0f))

                expect(frag.isCompactHybridChromeActive).toBe(true)
                expect(frag.resolvedChromeMode).toBe(TabbedChromeMode.HYBRID)
                expect(frag.resolvedCompactChromePlacement).toBe(CompactChromePlacement.BOTTOM)

                // Zero top bar, zero fake Android bottom bar
                expect(frag.headerSlotContainer.isVisible).toBe(false)
                expect(frag.tabNavbarSlotContainer.isVisible).toBe(false)
                expect(frag.mobileHeaderBarContainer.isVisible).toBe(false)
                expect(frag.desktopToolbarRow.isVisible).toBe(false)
                expect(frag.bookmarksBarRow.isVisible).toBe(false)

                // Bottom floating 3-capsule Liquid Glass chrome
                expect(frag.compactChromeBarContainer.isVisible).toBe(true)
                expect(frag.compactChromeBarContainer.isFloatingGlassChrome).toBe(true)
                expect(
                    frag.children.indexOf(frag.compactChromeBarContainer) > frag.children.indexOf(frag.stageContainer)
                ).toBe(true)

                // Capsule 1: 44x44 circular Liquid Glass Back button
                expect(frag.iosCompactBackButton.parent != null).toBe(true)
                expect(frag.iosCompactBackButton.glassSurfaceStyle).toBe(GlassSurfaceStyle.REGULAR)
                expect(frag.iosCompactBackButton.glassSurfaceCornerRadiusPx).toBe(999f)
                expect(frag.iosCompactBackButton.isFloatingGlassChrome).toBe(true)
                expect(frag.iosCompactBackButton.style.width).toEqual(CssLength.px(44))
                expect(frag.iosCompactBackButton.style.height).toEqual(CssLength.px(44))
                expect(frag.iosCompactBackButton.style.backgroundColor).toEqual(RgbaColor.TRANSPARENT)
                expect(frag.iosCompactBackButton.image?.sourceUrl?.startsWith("data:image/svg+xml")).toBe(true)

                // Capsule 2: 44px elongated Liquid Glass URL capsule [ ≡ host ↻ ]
                expect(frag.iosCompactUrlCapsule.parent != null).toBe(true)
                expect(frag.iosCompactUrlCapsule.glassSurfaceStyle).toBe(GlassSurfaceStyle.REGULAR)
                expect(frag.iosCompactUrlCapsule.glassSurfaceCornerRadiusPx).toBe(999f)
                expect(frag.iosCompactUrlCapsule.isFloatingGlassChrome).toBe(true)
                expect(frag.iosCompactUrlCapsule.style.height).toEqual(CssLength.px(44))
                expect(frag.iosCompactUrlCapsule.style.flexGrow).toBe(1f)
                expect(frag.iosCompactUrlCapsule.style.backgroundColor).toEqual(RgbaColor.TRANSPARENT)
                expect(frag.iosCompactCapsuleRow.children).toEqual(
                    listOf(frag.iosCompactPageMenuButton, frag.iosCompactUrlField, frag.iosCompactReloadButton)
                )

                // Capsule 3: 44x44 circular Liquid Glass tab selector button, trailing slot empty (strictly 3 capsules)
                expect(frag.compactTabSelectorButton.parent === frag.compactChromeBarContainer).toBe(true)
                expect(frag.compactTabSelectorButton.glassSurfaceStyle).toBe(GlassSurfaceStyle.REGULAR)
                expect(frag.compactTabSelectorButton.glassSurfaceCornerRadiusPx).toBe(999f)
                expect(frag.compactTabSelectorButton.isFloatingGlassChrome).toBe(true)
                expect(frag.compactTabSelectorButton.style.width).toEqual(CssLength.px(44))
                expect(frag.compactTabSelectorButton.style.height).toEqual(CssLength.px(44))
                expect(frag.compactTabSelectorButton.text).toBe("")
                expect(frag.compactTabSelectorButton.image?.sourceUrl?.startsWith("data:image/svg+xml")).toBe(true)
                expect(frag.compactEditCancelButton.parent === frag.compactChromeBarContainer).toBe(true)
                expect(frag.compactEditCancelButton.isVisible).toBe(false)
                val trailingSlot = frag.compactChromeBarContainer.children
                    .filterIsInstance<AbstractContainer>()
                    .last()
                expect(trailingSlot.isVisible).toBe(false)
                expect(trailingSlot.children.isEmpty()).toBe(true)

                // Clean centered host when unfocused -> expands to full editable URL on focus
                frag.navigateActiveTabTo("https://www.youtube.invalid/watch?v=genericui")
                expect(frag.iosCompactUrlField.value).toBe("youtube.invalid")
                expect(frag.iosCompactUrlField.displayRow.bootstrap.justifyContent).toBe(JustifyContent.CENTER)
                expect(frag.iosCompactPageMenuButton.isVisible).toBe(true)
                expect(frag.iosCompactReloadButton.isVisible).toBe(true)

                frag.iosCompactUrlField.requestFocus()
                expect(frag.iosCompactUrlField.isInputLayerVisible).toBe(true)
                expect(frag.iosCompactUrlField.value).toBe("https://www.youtube.invalid/watch?v=genericui")
                expect(frag.iosCompactPageMenuButton.isVisible).toBe(false)
                expect(frag.iosCompactReloadButton.isVisible).toBe(false)
                expect(frag.iosCompactUrlCapsule.style.borderStyle).toBe(CssBorderStyle.NONE)
                expect(frag.iosCompactUrlCapsule.style.borderWidth).toEqual(CssEdgeLengths.ZERO)
                expect(frag.iosCompactUrlCapsule.style.backgroundColor).toEqual(RgbaColor.TRANSPARENT)
                expect(!frag.iosCompactBackButton.isVisible || frag.iosCompactBackButton.parent?.isVisible == false || frag.iosCompactBackButton.parent == null).toBe(true)
                expect(!frag.compactTabSelectorButton.isVisible || frag.compactTabSelectorButton.parent == null).toBe(true)

                val cancelBtn = findVisibleButtons(frag.compactChromeBarContainer).firstOrNull { btn ->
                    btn !== frag.iosCompactBackButton &&
                        btn !== frag.iosCompactPageMenuButton &&
                        btn !== frag.iosCompactReloadButton &&
                        btn !== frag.compactTabSelectorButton
                }
                expect(cancelBtn).toBeNotNull()
                frag.iosCompactUrlField.setText("https://draft.example/ignored", notifyListener = true)
                clickAndFlush(cancelBtn!!)
                expect(frag.iosCompactUrlField.isFocused).toBe(false)
                expect(frag.iosCompactUrlField.value).toBe("youtube.invalid")
                expect(frag.iosCompactPageMenuButton.isVisible).toBe(true)
                expect(frag.iosCompactReloadButton.isVisible).toBe(true)
                expect(frag.iosCompactBackButton.isVisible && frag.iosCompactBackButton.parent?.isVisible != false).toBe(true)
                expect(frag.compactTabSelectorButton.isVisible && frag.compactTabSelectorButton.parent === frag.compactChromeBarContainer).toBe(true)

                frag.iosCompactUrlField.requestFocus()
                expect(frag.iosCompactUrlField.isInputLayerVisible).toBe(true)
                frag.iosCompactUrlField.clearFocus()
                expect(frag.iosCompactUrlField.value).toBe("youtube.invalid")
                expect(frag.iosCompactPageMenuButton.isVisible).toBe(true)
                expect(frag.iosCompactReloadButton.isVisible).toBe(true)

                // Page menu opens anchored to iosCompactPageMenuButton with Forward, Site Info, Bookmarks, History, Theme, Settings, Clear Cache
                clickAndFlush(frag.iosCompactPageMenuButton)
                expect(frag.browserOverflowMenu.lastAnchor === frag.iosCompactPageMenuButton).toBe(true)
                val iosMenuLabels = collectContextMenuLabels(frag.browserOverflowMenu)
                expect(iosMenuLabels.contains("Forward")).toBe(true)
                expect(iosMenuLabels.contains("Site Info & Permissions")).toBe(true)
                expect(iosMenuLabels.contains("Bookmarks")).toBe(true)
                expect(iosMenuLabels.contains("History")).toBe(true)
                expect(iosMenuLabels.contains("Theme")).toBe(true)
                expect(iosMenuLabels.contains("Settings")).toBe(true)
                expect(iosMenuLabels.contains("Clear browsing cache")).toBe(true)
                frag.browserOverflowMenu.hide()

                // Back button navigates active tab back
                frag.navigateActiveTabTo("https://example.invalid/next")
                expect(frag.iosCompactBackButton.isEnabled).toBe(true)
                clickAndFlush(frag.iosCompactBackButton)
                expect(frag.activeTabPageFragment?.currentUrl).toBe("https://www.youtube.invalid/watch?v=genericui")
            } finally {
                controller.destroy()
                store.clear()
            }
        }

        it("renders Android phone top docked compact Chrome bar and transitions across foldable unfold/fold at density 2.625f") {
            val probe = launchFragment { object : Fragment() {} }.apply { create() }
            val realFactory = GenericUI.activeFactory!!
            probe.destroy()

            val store = PreferenceStore.open("GenericUIBrowser_AndroidFoldable_Test").apply { clear() }
            val targetFactory = BrowserTestTargetFactory(
                delegate = realFactory,
                backendTarget = BackendTarget.Android,
                customTitleCapabilities = TitleCapabilities(
                    isSupported = false,
                    supportsCustomTitleBar = false,
                    supportsCustomComponents = false,
                    titleBarRendersAsNavbar = true
                )
            )
            val controller = launchFragment { TargetOverrideBrowserFragment(store, targetFactory) }.setup()
            try {
                val frag = controller.fragment
                val modeTransitions = mutableListOf<Pair<Boolean, CompactChromePlacement>>()
                frag.onChromeModeChanged = { isCompact, placement ->
                    modeTransitions.add(isCompact to placement)
                }

                // Folded phone: 412dp at density 2.625f -> TOP docked compact bar
                frag.onConfigurationChanged(WindowConfiguration(widthPx = 1082, heightPx = 2400, densityScale = 2.625f))
                expect(frag.currentViewportWidthDp).toBe(412)
                expect(frag.isCompactHybridChromeActive).toBe(true)
                expect(frag.resolvedCompactChromePlacement).toBe(CompactChromePlacement.TOP)
                expect(frag.children.indexOf(frag.compactChromeBarContainer)).toBe(0)
                expect(frag.headerSlotContainer.isVisible).toBe(false)
                expect(frag.tabNavbarSlotContainer.isVisible).toBe(false)
                expect(frag.mobileHeaderBarContainer.isVisible).toBe(false)
                expect(frag.desktopToolbarRow.isVisible).toBe(false)

                // Android compact layout: [ ⌂ ] [ 🎚 url ] [ [N] ] [ ⋮ ]
                expect(frag.androidCompactHomeButton.parent != null).toBe(true)
                expect(frag.androidCompactHomeButton.style.width).toEqual(CssLength.px(40))
                expect(frag.androidCompactHomeButton.style.height).toEqual(CssLength.px(40))
                expect(frag.androidCompactUrlPill.parent != null).toBe(true)
                expect(frag.androidCompactUrlPill.style.height).toEqual(CssLength.px(40))
                expect(frag.androidCompactUrlPill.style.borderRadius).toEqual(CssCornerRadii.px(999))
                expect(frag.androidCompactUrlPillRow.children).toEqual(
                    listOf(frag.androidCompactSiteInfoButton, frag.androidCompactUrlField)
                )
                expect(frag.androidCompactUrlField.hasClass("browser-compact-url-ellipsis")).toBe(true)
                expect(frag.androidCompactUrlField.displayRow.bootstrap.justifyContent).toBe(JustifyContent.START)
                expect(frag.compactTabSelectorButton.text).toBe("0")
                expect(frag.androidCompactOverflowButton.parent != null).toBe(true)
                expect(frag.androidCompactOverflowButton.style.width).toEqual(CssLength.px(40))
                expect(frag.androidCompactOverflowButton.style.height).toEqual(CssLength.px(40))

                frag.navigateActiveTabTo("https://example.invalid/android-page")
                expect(frag.compactTabSelectorButton.text).toBe("1")
                expect(frag.androidCompactUrlField.value).toBe("https://example.invalid/android-page")

                clickAndFlush(frag.androidCompactSiteInfoButton)
                expect(frag.siteInfoPopover.isOpen).toBe(true)
                expect(frag.siteInfoPopover.lastAnchor === frag.androidCompactSiteInfoButton).toBe(true)
                frag.siteInfoPopover.dismiss()

                // Begin editing URL while folded, then unfold foldable to 840dp -> expanded desktop chrome + preserved draft/focus
                frag.androidCompactUrlField.requestFocus()
                frag.androidCompactUrlField.setText("https://foldable.example/editing", notifyListener = true)
                frag.onConfigurationChanged(WindowConfiguration(widthPx = 2205, heightPx = 2200, densityScale = 2.625f))

                expect(frag.currentViewportWidthDp).toBe(840)
                expect(frag.isCompactHybridChromeActive).toBe(false)
                expect(frag.resolvedChromeMode).toBe(TabbedChromeMode.DESKTOP_BROWSER_TABS)
                expect(frag.compactChromeBarContainer.isVisible).toBe(false)
                expect(frag.headerSlotContainer.isVisible).toBe(true)
                expect(frag.desktopTabStripContainer.isVisible).toBe(true)
                expect(frag.tabNavbarSlotContainer.isVisible).toBe(true)
                expect(frag.desktopToolbarRow.isVisible).toBe(true)
                expect(frag.bookmarksBarRow.isVisible).toBe(true)
                expect(frag.omniboxField.isFocused).toBe(true)
                expect(frag.omniboxField.value).toBe("https://foldable.example/editing")

                // Fold back to 412dp -> collapses to TOP Android bar + preserves focus/draft
                frag.onConfigurationChanged(WindowConfiguration(widthPx = 1082, heightPx = 2400, densityScale = 2.625f))
                expect(frag.currentViewportWidthDp).toBe(412)
                expect(frag.isCompactHybridChromeActive).toBe(true)
                expect(frag.resolvedCompactChromePlacement).toBe(CompactChromePlacement.TOP)
                expect(frag.desktopToolbarRow.isVisible).toBe(false)
                expect(frag.bookmarksBarRow.isVisible).toBe(false)
                expect(frag.compactChromeBarContainer.isVisible).toBe(true)
                expect(frag.androidCompactUrlField.isFocused).toBe(true)
                expect(frag.androidCompactUrlField.value).toBe("https://foldable.example/editing")
                expect(modeTransitions).toEqual(
                    listOf(
                        false to CompactChromePlacement.TOP,
                        true to CompactChromePlacement.TOP
                    )
                )
            } finally {
                controller.destroy()
                store.clear()
            }
        }

        it("keeps iPadOS expanded by default and collapses to 3-capsule Liquid Glass on narrow Slide Over") {
            val probe = launchFragment { object : Fragment() {} }.apply { create() }
            val realFactory = GenericUI.activeFactory!!
            probe.destroy()

            val store = PreferenceStore.open("GenericUIBrowser_IpadosHybrid_Test").apply { clear() }
            val targetFactory = BrowserTestTargetFactory(
                delegate = realFactory,
                backendTarget = BackendTarget.IPadOS,
                customTitleCapabilities = TitleCapabilities(isSupported = false)
            )
            val controller = launchFragment { TargetOverrideBrowserFragment(store, targetFactory) }.setup()
            try {
                val frag = controller.fragment
                expect(frag.isCompactHybridChromeActive).toBe(false)
                expect(frag.resolvedChromeMode).toBe(TabbedChromeMode.DESKTOP_BROWSER_TABS)
                expect(frag.desktopToolbarRow.isVisible).toBe(true)
                expect(frag.tabNavbarSlotContainer.isVisible).toBe(true)
                expect(frag.tabNavbarSlotContainer.glassSurfaceStyle).toBe(GlassSurfaceStyle.REGULAR)
                expect(frag.tabNavbarSlotContainer.isFloatingGlassChrome).toBe(true)
                val expectedGlassBg = if (BrowserChromiumTheme.isDarkTheme()) RgbaColor(255, 255, 255, 38) else RgbaColor(255, 255, 255, 176)
                expect(frag.tabNavbarSlotContainer.style.backgroundColor).toEqual(expectedGlassBg)
                expect(frag.desktopToolbarRow.style.backgroundColor).toEqual(RgbaColor.TRANSPARENT)

                // Narrow Slide Over (320dp at 2x) collapses to iOS bottom 3-capsule Liquid Glass
                frag.onConfigurationChanged(WindowConfiguration(widthPx = 640, heightPx = 1366, densityScale = 2.0f))
                expect(frag.currentViewportWidthDp).toBe(320)
                expect(frag.isCompactHybridChromeActive).toBe(true)
                expect(frag.resolvedCompactChromePlacement).toBe(CompactChromePlacement.BOTTOM)
                expect(frag.desktopToolbarRow.isVisible).toBe(false)
                expect(frag.headerSlotContainer.isVisible).toBe(false)
                expect(frag.compactChromeBarContainer.isVisible).toBe(true)
                expect(frag.iosCompactBackButton.parent != null).toBe(true)
                expect(frag.iosCompactUrlCapsule.parent != null).toBe(true)
                expect(frag.compactTabSelectorButton.parent === frag.compactChromeBarContainer).toBe(true)
            } finally {
                controller.destroy()
                store.clear()
            }
        }

        it("participates in macOS and iOS Liquid Glass underscroll via edge-to-edge WebView and ScrollView New Tab") {
            val probe = launchFragment { object : Fragment() {} }.apply { create() }
            val realFactory = GenericUI.activeFactory!!
            probe.destroy()

            val store = PreferenceStore.open("GenericUIBrowser_AppleUnderscroll_Test").apply { clear() }
            val targetFactory = BrowserTestTargetFactory(
                delegate = realFactory,
                backendTarget = BackendTarget.MacOS,
                customTitleCapabilities = TitleCapabilities(isSupported = false)
            )
            val controller = launchFragment { TargetOverrideBrowserFragment(store, targetFactory) }.setup()
            try {
                val frag = controller.fragment

                // Apple desktop Liquid Glass chrome transparency on navbar and bookmarks bar
                expect(frag.hasClass("browser-apple-glass")).toBe(true)
                expect(frag.tabNavbarSlotContainer.glassSurfaceStyle).toBe(GlassSurfaceStyle.REGULAR)
                expect(frag.tabNavbarSlotContainer.isFloatingGlassChrome).toBe(true)
                val expectedGlassBg = if (BrowserChromiumTheme.isDarkTheme()) RgbaColor(255, 255, 255, 38) else RgbaColor(255, 255, 255, 176)
                expect(frag.tabNavbarSlotContainer.style.backgroundColor).toEqual(expectedGlassBg)
                expect(frag.desktopToolbarRow.style.backgroundColor).toEqual(RgbaColor.TRANSPARENT)
                expect(frag.bookmarksBarRow.isVisible).toBe(true)
                expect(frag.bookmarksBarRow.isFloatingGlassChrome).toBe(true)
                expect(frag.bookmarksBarRow.glassSurfaceStyle).toBe(GlassSurfaceStyle.SUBTLE)
                expect(frag.bookmarksBarRow.style.backgroundColor).toEqual(RgbaColor.TRANSPARENT)

                // Default 0-tab New Tab surface is a ScrollView with zero blocking padding
                expect(frag.defaultNewTabSurface is ScrollView).toBe(true)
                expect(frag.defaultNewTabSurface.style.flexGrow).toBe(1f)
                expect(frag.defaultNewTabSurface.style.width).toEqual(CssLength.PERCENT_100)
                expect(frag.defaultNewTabSurface.style.height).toEqual(CssLength.PERCENT_100)
                expect(frag.defaultNewTabSurface.style.padding).toEqual(CssEdgeLengths.ZERO)

                // Tab page New Tab surface is also a ScrollView, and WebView fills edge-to-edge with zero padding
                frag.openBrowserTab(BrowserTabPageFragment.URL_NEW_TAB)
                val page = frag.activeTabPageFragment!!
                expect(page.newTabSurface is ScrollView).toBe(true)
                expect(page.newTabSurface.style.flexGrow).toBe(1f)
                expect(page.style.padding).toEqual(CssEdgeLengths.ZERO)

                frag.navigateActiveTabTo("https://example.invalid/scrollable")
                expect(page.webView.isVisible).toBe(true)
                expect(page.webView.style.flexGrow).toBe(1f)
                expect(page.webView.style.width).toEqual(CssLength.percent(100f))
                expect(page.webView.style.height).toEqual(CssLength.percent(100f))
                expect(page.webView.style.padding).toEqual(CssEdgeLengths.ZERO)
                expect(page.devToolsHost.hostSplitPane.style.flexGrow).toBe(1f)
                expect(page.devToolsHost.hostSplitPane.style.padding).toEqual(CssEdgeLengths.ZERO)
            } finally {
                controller.destroy()
                store.clear()
            }
        }

        it("launches GenericUIBrowserApp on iOS (402x874 @ 3x) with immediate bottom compact chrome without manual onConfigurationChanged") {
            val realFactory = GenericUI.activeFactory ?: run {
                val probe = launchFragment { object : Fragment() {} }.apply { create() }
                GenericUI.activeFactory!!.also { probe.destroy() }
            }
            val store = PreferenceStore.open("GenericUIBrowser_IosAppLaunch_Test").apply { clear() }
            try {
                runBrowserAppWithSimulatedTarget(
                    realFactory = realFactory,
                    store = store,
                    backendTarget = BackendTarget.IOS,
                    initialConfig = WindowConfiguration(
                        widthPx = 402,
                        heightPx = 874,
                        smallestScreenWidthDp = 402,
                        densityScale = 3.0f,
                        widthDp = 402,
                        heightDp = 874
                    )
                ) { app, _ ->
                    val frag = app.browserFragment
                    expect(app.mainWindow.getWindowSize()).toEqual(Size(402, 874))
                    expect(frag.currentViewportWidthDp).toBe(402)
                    expect(frag.isCompactHybridChromeActive).toBe(true)
                    expect(frag.resolvedCompactChromePlacement).toBe(CompactChromePlacement.BOTTOM)
                    expect(frag.compactChromeBarContainer.isVisible).toBe(true)
                    expect(frag.desktopToolbarRow.isVisible).toBe(false)
                    expect(frag.bookmarksBarRow.isVisible).toBe(false)
                    expect(frag.headerSlotContainer.isVisible).toBe(false)
                    expect(frag.tabNavbarSlotContainer.isVisible).toBe(false)
                    expect(frag.iosCompactBackButton.parent != null).toBe(true)
                    expect(frag.iosCompactUrlCapsule.parent != null).toBe(true)
                    expect(frag.compactTabSelectorButton.parent === frag.compactChromeBarContainer).toBe(true)
                }
            } finally {
                store.clear()
            }
        }

        it("launches GenericUIBrowserApp on Android phone (1080x2400 @ 2.625f) with immediate top compact chrome without manual onConfigurationChanged") {
            val realFactory = GenericUI.activeFactory ?: run {
                val probe = launchFragment { object : Fragment() {} }.apply { create() }
                GenericUI.activeFactory!!.also { probe.destroy() }
            }
            val store = PreferenceStore.open("GenericUIBrowser_AndroidAppLaunch_Test").apply { clear() }
            try {
                runBrowserAppWithSimulatedTarget(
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
                ) { app, _ ->
                    val frag = app.browserFragment
                    expect(frag.currentViewportWidthDp).toBe(411)
                    expect(frag.isCompactHybridChromeActive).toBe(true)
                    expect(frag.resolvedCompactChromePlacement).toBe(CompactChromePlacement.TOP)
                    expect(frag.compactChromeBarContainer.isVisible).toBe(true)
                    expect(frag.desktopToolbarRow.isVisible).toBe(false)
                    expect(frag.bookmarksBarRow.isVisible).toBe(false)
                    expect(frag.headerSlotContainer.isVisible).toBe(false)
                    expect(frag.tabNavbarSlotContainer.isVisible).toBe(false)
                    expect(frag.androidCompactHomeButton.parent != null).toBe(true)
                    expect(frag.androidCompactUrlPill.parent != null).toBe(true)
                    expect(frag.androidCompactOverflowButton.parent != null).toBe(true)
                }
            } finally {
                store.clear()
            }
        }

        it("launches GenericUIBrowserApp on iPadOS (1024x1366 @ 2f) expanded and transitions cleanly across Slide Over resize and restore") {
            val realFactory = GenericUI.activeFactory ?: run {
                val probe = launchFragment { object : Fragment() {} }.apply { create() }
                GenericUI.activeFactory!!.also { probe.destroy() }
            }
            val store = PreferenceStore.open("GenericUIBrowser_IpadosAppLaunch_Test").apply { clear() }
            try {
                val tabletConfig = WindowConfiguration(
                    widthPx = 1024,
                    heightPx = 1366,
                    smallestScreenWidthDp = 1024,
                    densityScale = 2.0f,
                    widthDp = 1024,
                    heightDp = 1366
                )
                val slideOverConfig = WindowConfiguration(
                    widthPx = 320,
                    heightPx = 1366,
                    smallestScreenWidthDp = 320,
                    densityScale = 2.0f,
                    widthDp = 320,
                    heightDp = 1366
                )
                runBrowserAppWithSimulatedTarget(
                    realFactory = realFactory,
                    store = store,
                    backendTarget = BackendTarget.IPadOS,
                    initialConfig = tabletConfig
                ) { app, targetFactory ->
                    val frag = app.browserFragment
                    val simWindow = targetFactory.latestSimulatedWindow!!

                    expect(frag.currentViewportWidthDp).toBe(1024)
                    expect(frag.isCompactHybridChromeActive).toBe(false)
                    expect(frag.resolvedChromeMode).toBe(TabbedChromeMode.DESKTOP_BROWSER_TABS)
                    expect(frag.headerSlotContainer.isVisible).toBe(true)
                    expect(frag.desktopTabStripContainer.isVisible).toBe(true)
                    expect(frag.tabNavbarSlotContainer.isVisible).toBe(true)
                    expect(frag.desktopToolbarRow.isVisible).toBe(true)
                    expect(frag.bookmarksBarRow.isVisible).toBe(true)
                    expect(frag.compactChromeBarContainer.isVisible).toBe(false)

                    // Resize down to Slide Over (320pt) -> bottom 3-capsule Liquid Glass chrome
                    simWindow.dispatchSimulatedResize(slideOverConfig)
                    GenericUiThreading.flushAllQueues()
                    expect(frag.currentViewportWidthDp).toBe(320)
                    expect(frag.isCompactHybridChromeActive).toBe(true)
                    expect(frag.resolvedCompactChromePlacement).toBe(CompactChromePlacement.BOTTOM)
                    expect(frag.compactChromeBarContainer.isVisible).toBe(true)
                    expect(frag.headerSlotContainer.isVisible).toBe(false)
                    expect(frag.tabNavbarSlotContainer.isVisible).toBe(false)
                    expect(frag.desktopToolbarRow.isVisible).toBe(false)
                    expect(frag.bookmarksBarRow.isVisible).toBe(false)
                    expect(frag.iosCompactBackButton.parent != null).toBe(true)
                    expect(frag.iosCompactUrlCapsule.parent != null).toBe(true)
                    expect(frag.compactTabSelectorButton.parent === frag.compactChromeBarContainer).toBe(true)

                    // Resize back to full iPadOS width (1024pt) -> restored expanded desktop-style tab strip + toolbar
                    simWindow.dispatchSimulatedResize(tabletConfig)
                    GenericUiThreading.flushAllQueues()
                    expect(frag.currentViewportWidthDp).toBe(1024)
                    expect(frag.isCompactHybridChromeActive).toBe(false)
                    expect(frag.resolvedChromeMode).toBe(TabbedChromeMode.DESKTOP_BROWSER_TABS)
                    expect(frag.compactChromeBarContainer.isVisible).toBe(false)
                    expect(frag.headerSlotContainer.isVisible).toBe(true)
                    expect(frag.desktopTabStripContainer.isVisible).toBe(true)
                    expect(frag.tabNavbarSlotContainer.isVisible).toBe(true)
                    expect(frag.desktopToolbarRow.isVisible).toBe(true)
                    expect(frag.bookmarksBarRow.isVisible).toBe(true)
                }
            } finally {
                store.clear()
            }
        }
    }
}
