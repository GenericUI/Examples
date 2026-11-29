package com.nexustools.genericui.examples.browser

import com.nexustools.genericui.component.action.styled.StyledButton
import com.nexustools.genericui.component.form.styled.StyledTextField
import com.nexustools.genericui.component.fragment.helper.TabbedChromeMode
import com.nexustools.genericui.component.fragment.helper.TabbedChromeStyle
import com.nexustools.genericui.component.layout.FlexBox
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
import com.nexustools.genericui.enums.bootstrap.BorderRadiusStyle
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.examples.browser.res.Resource
import com.nexustools.genericui.ext.wysiwyg.WysiwygEditMode
import com.nexustools.genericui.ext.wysiwyg.WysiwygField
import com.nexustools.genericui.ext.wysiwyg.WysiwygFocusStyleMode
import com.nexustools.genericui.geometry.Size
import com.nexustools.knode.codecs.ReadableByteBuffer
import com.nexustools.knode.codecs.WritableByteBuffer
import com.nexustools.genericui.style.color.ImageTintMode
import com.nexustools.genericui.style.css.CssCornerRadii
import com.nexustools.genericui.style.css.CssLength
import com.nexustools.genericui.tests.JestElectricRunner
import com.nexustools.genericui.tests.RoboComponentTreeFinder
import com.nexustools.genericui.window.TitleBar
import com.nexustools.genericui.window.TitleCapabilities
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import com.nexustools.genericui.tests.JestElectricRunner.expect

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

private fun assertNoForbiddenScreenshotContent(texts: Iterable<String>, context: String) {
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

@JestSuite
val genericUIBrowserSuite: JestSuiteNode = JestElectricRunner.suite(
    suiteName = "GenericUIBrowser Clean Empty-Start & WebView Navigation Suite",
            visualOnWindows = false
) {
    describe("Empty-Start Default Search / New Tab Page & Responsive Browser Frame") {
        test("starts with 0 open pages, shows Default Search / New Tab page, switches Desktop/Mobile postures, and contains zero hardcoded screenshot pages") {
            val store = PreferenceStore.open("GenericUIBrowser_EmptyStart_Test")
            store.clear()
            val controller = launchApp(visualOnWindows = false) { GenericUIBrowserApp(store) }.setup()
            controller.takeScreenshot("genericui-browser.jpg")
            val frag = controller.app.browserFragment

            expect(controller.app.getThemeMode()).toBe(ThemeMode.AUTO)
            expect(controller.app.hasStyleSheet(Resource.style.styles)).toBe(true)
            expect(frag.hasClass("genericui-browser-root")).toBe(true)
            expect(frag.config.chromeStyle).toBe(TabbedChromeStyle.CHROMIUM)
            expect(frag.config.showNewTabButton).toBe(true)
            expect(frag.config.showTabSearchButton).toBe(true)
            expect(frag.config.connectActiveTabToNavbar).toBe(true)
            expect(frag.currentTabNavbar === frag.navToolbar).toBe(true)
            expect(frag.tabNavbarSlotContainer.isVisible).toBe(true)
            expect(frag.headerSlotContainer.style.height).toBeNull()

            // Window TitleBar hides top-left icon and omits MenuBar in favor of the unified ⋮ menu
            val appTitleBar = (controller.app.mainWindow.getTitleBar()).also { expect(it).toBeNotNull() }!!
            expect(appTitleBar.showWindowIcon).toBe(false)
            expect(appTitleBar.embedMenuBar).toBe(false)
            expect(appTitleBar.showWindowTitle).toBe(false)
            expect(appTitleBar.iconPath).toBeNull()
            expect(appTitleBar.heightPx).toBeNull()
            expect(frag.config.showTitleBarWindowIcon).toBe(false)
            expect(controller.app.mainWindow.getMenuBar()).toBeNull()
            expect(frag.getMenuBar()).toBeNull()

            // Starts cleanly with 0 open pages and empty bookmarks/history
            expect(frag.tabCount).toBe(0)
            expect(frag.tabs.isEmpty()).toBe(true)
            expect(frag.activeTabId).toBeNull()
            expect(frag.activeTabPageFragment).toBeNull()
            expect(frag.bookmarks.isEmpty()).toBe(true)
            expect(frag.globalHistory.isEmpty()).toBe(true)
            expect(frag.mobileTabSwitcherPillButton.text).toBe("0")
            expect(frag.mobileTabCounterBadgeButton.text).toBe("0")

            // Default Search / New Tab page is visible and ready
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
            expect(frag.mobileMenuButton.text).toBe("⋮")

            // Desktop toolbar stays clean: navLeadingGroup -> omniboxGroup(omniboxPill) -> navTrailingGroup(⋮)
            expect(frag.desktopToolbarRow.children).toEqual(listOf(frag.navLeadingGroup, frag.omniboxGroup, frag.navTrailingGroup))
            expect(frag.omniboxGroup.children).toEqual(listOf(frag.omniboxPill))
            expect(frag.omniboxPill.hasClass("browser-omnibox-pill")).toBe(true)
            expect(frag.omniboxPill.children).toEqual(listOf(frag.omniboxPillRow))
            expect(frag.omniboxPillRow.children).toEqual(listOf(frag.siteInfoButton, frag.omniboxField, frag.bookmarkStarButton))
            expect(frag.navTrailingGroup.children).toEqual(listOf(frag.overflowButton))
            val forbiddenToolbarLabels = setOf("Go", "Ready", "Bookmarks", "☾", "☀", "⚙")
            for (child in frag.desktopToolbarRow.children) {
                val text = RoboComponentTreeFinder.extractText(child)
                expect(text in forbiddenToolbarLabels).toBe(false)
            }
            frag.openBrowserMenu()
            val overflowLabels = collectContextMenuLabels(frag.browserOverflowMenu)
            frag.browserOverflowMenu.hide()

            // Assert zero hardcoded Chrome-screenshot pages anywhere in rendered tree, menus, tabs, bookmarks, or history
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
                ),
                context = "initial browser tree and menus"
            )

            // 1. Desktop mode: 1280x800 -> DESKTOP_BROWSER_TABS
            frag.updateViewportSize(1280, 800)
            expect(frag.resolvedChromeMode).toBe(TabbedChromeMode.DESKTOP_BROWSER_TABS)
            expect(frag.desktopTabStripContainer.isVisible).toBe(true)
            expect(frag.desktopToolbarRow.isVisible).toBe(true)
            expect(frag.mobileHeaderBarContainer.isVisible).toBe(false)
            expect(frag.mobileToolbarRow.isVisible).toBe(false)
            expect(frag.defaultNewTabSurface.isVisible).toBe(true)

            // 2. Mobile mode: 412x915 -> MOBILE_SWITCHER_PILL with "0" badge
            frag.updateViewportSize(412, 915)
            expect(frag.resolvedChromeMode).toBe(TabbedChromeMode.MOBILE_SWITCHER_PILL)
            expect(frag.desktopTabStripContainer.isVisible).toBe(false)
            expect(frag.mobileHeaderBarContainer.isVisible).toBe(true)
            expect(frag.mobileToolbarRow.isVisible).toBe(true)
            expect(frag.mobileBottomNavBar.isVisible).toBe(true)
            expect(frag.mobileTabSwitcherPillButton.text).toBe("0")
            expect(frag.mobileTabCounterBadgeButton.text).toBe("0")
            expect(frag.defaultNewTabSurface.isVisible).toBe(true)

            // 3. Toggle Mobile Tab Switcher overview cleanly even at 0 tabs
            expect(frag.isMobileTabOverviewOpen).toBe(false)
            frag.openMobileTabOverview()
            expect(frag.isMobileTabOverviewOpen).toBe(true)
            expect(frag.mobileTabOverviewContainer.isVisible).toBe(true)
            expect(frag.defaultNewTabSurface.isVisible).toBe(false)
            expect(frag.mobileTabOverviewContainer.children.size).toBe(0)

            frag.closeMobileTabOverview()
            expect(frag.isMobileTabOverviewOpen).toBe(false)
            expect(frag.mobileTabOverviewContainer.isVisible).toBe(false)
            expect(frag.defaultNewTabSurface.isVisible).toBe(true)

            controller.destroy()
            store.clear()
        }
    }

    describe("Omnibox & New Tab URL/Search Normalization, WebView Loading, History & Tab Close") {
        test("opens a tab from 0 open pages on URL or search entry, wires WebView & history, and returns to 0 pages when all tabs close") {
            val store = PreferenceStore.open("GenericUIBrowser_Navigation_Test")
            store.clear()
            val controller = launchFragment { GenericUIBrowserFragment(store) }.setup()
            val frag = controller.fragment

            // Verify clean empty start
            expect(frag.tabCount).toBe(0)
            expect(frag.defaultNewTabSurface.isVisible).toBe(true)

            // Enter domain URL via the Default New Tab search box -> opens tab 1 normalized to https://
            frag.defaultNewTabSurface.searchField.value = "example.org/docs"
            frag.defaultNewTabSurface.searchButton.onClick?.invoke()

            expect(frag.tabCount).toBe(1)
            expect(frag.defaultNewTabSurface.isVisible).toBe(false)
            val firstTabId = frag.activeTabId
            expect(firstTabId).toBeNotNull(); if (firstTabId == null) throw AssertionError("Expected firstTabId to be non-null")
            val firstPage = frag.activeTabPageFragment
            expect(firstPage).toBeNotNull(); if (firstPage == null) throw AssertionError("Expected firstPage to be non-null")
            expect(firstPage.currentUrl).toBe("https://example.org/docs")
            expect(firstPage.webView.url).toBe("https://example.org/docs")
            expect(firstPage.webView.isVisible).toBe(true)
            expect(firstPage.newTabSurface.isVisible).toBe(false)
            expect(frag.omniboxField.value).toBe("https://example.org/docs")
            expect(frag.securityLockBadge.text).toBe("🔒")
            expect(frag.securityLockBadge.tooltipText).toBe("Connection is secure (HTTPS)")
            expect(frag.reloadButton.isEnabled).toBe(true)
            expect(frag.mobileTabSwitcherPillButton.text).toBe("1")

            // Simulate WebView page load completion callback and verify loading state finishes
            firstPage.webView.onPageFinished?.invoke("https://example.org/docs")
            expect(firstPage.isPageLoading).toBe(false)
            expect(frag.reloadButton.text).toBe("↻")

            // Navigate active tab via top omnibox with plain search query
            frag.omniboxField.value = "kotlin multiplatform browser"
            frag.omniboxField.onSubmit?.invoke(frag.omniboxField.value)

            val expectedSearchUrl = "${BrowserSessionState.DEFAULT_SEARCH_PREFIX}kotlin+multiplatform+browser"
            expect(firstPage.currentUrl).toBe(expectedSearchUrl)
            expect(firstPage.webView.url).toBe(expectedSearchUrl)
            expect(firstPage.canGoBack).toBe(true)
            expect(frag.navBackButton.isEnabled).toBe(true)

            // Verify file:// and about: URL normalization
            frag.navigateActiveTabTo("file:///tmp/demo.html")
            expect(firstPage.currentUrl).toBe("file:///tmp/demo.html")
            expect(firstPage.webView.url).toBe("file:///tmp/demo.html")
            expect(frag.securityLockBadge.text).toBe("ⓘ")
            expect(frag.securityLockBadge.tooltipText).toBe("Viewing local file (FILE)")

            frag.navigateActiveTabTo("about:blank")
            expect(firstPage.currentUrl).toBe("about:blank")
            expect(firstPage.webView.url).toBe("about:blank")
            expect(frag.securityLockBadge.text).toBe("ⓘ")
            expect(frag.securityLockBadge.tooltipText).toBe("Browser internal page (ABOUT)")

            // Traverse Back and Forward history via toolbar buttons
            frag.navBackButton.onClick?.invoke()
            expect(firstPage.currentUrl).toBe("file:///tmp/demo.html")
            expect(firstPage.canGoForward).toBe(true)
            expect(frag.navForwardButton.isEnabled).toBe(true)

            frag.navBackButton.onClick?.invoke()
            expect(firstPage.currentUrl).toBe(expectedSearchUrl)

            frag.navForwardButton.onClick?.invoke()
            expect(firstPage.currentUrl).toBe("file:///tmp/demo.html")

            // Active navigation above still has loading state pending -> menu shows "Stop loading" & reloadButton stops first
            expect(firstPage.isPageLoading).toBe(true)
            frag.openBrowserMenu()
            expect(findMenuItem(frag.browserOverflowMenu, "Stop loading")).toBeNotNull()
            frag.browserOverflowMenu.hide()
            expect(frag.reloadButton.text).toBe("×")
            val prevReloads = firstPage.reloadCount
            frag.reloadButton.onClick?.invoke()
            expect(firstPage.isPageLoading).toBe(false)
            expect(frag.reloadButton.text).toBe("↻")
            expect(firstPage.reloadCount).toBe(prevReloads)

            // Reload active tab now that loading is idle, then simulate completion
            frag.reloadButton.onClick?.invoke()
            expect(firstPage.reloadCount).toBe(prevReloads + 1)
            expect(firstPage.isPageLoading).toBe(true)
            firstPage.webView.onPageFinished?.invoke("file:///tmp/demo.html")
            expect(firstPage.isPageLoading).toBe(false)
            expect(frag.reloadButton.text).toBe("↻")

            // Open a second tab via '+ New Tab' and submit a URL in its New Tab search field
            val secondSpec = frag.requestNewTab()
            expect(secondSpec).toBeNotNull(); if (secondSpec == null) throw AssertionError("Expected secondSpec to be non-null")
            expect(frag.tabCount).toBe(2)
            expect(frag.mobileTabSwitcherPillButton.text).toBe("2")
            val secondPage = frag.activeTabPageFragment
            expect(secondPage).toBeNotNull(); if (secondPage == null) throw AssertionError("Expected secondPage to be non-null")
            expect(secondPage.currentUrl).toBe(BrowserTabPageFragment.URL_NEW_TAB)
            expect(secondPage.newTabSurface.isVisible).toBe(true)
            expect(secondPage.webView.isVisible).toBe(false)
            expect(frag.omniboxField.value).toBe("")

            secondPage.newTabSurface.searchField.onSubmit?.invoke("https://genericui.dev")
            expect(secondPage.currentUrl).toBe("https://genericui.dev")
            expect(secondPage.webView.url).toBe("https://genericui.dev")
            expect(secondPage.webView.isVisible).toBe(true)
            expect(secondPage.newTabSurface.isVisible).toBe(false)

            // Close second tab -> returns to first tab
            expect(frag.closeTab(secondSpec.tabId)).toBe(true)
            expect(frag.tabCount).toBe(1)
            expect(frag.activeTabId).toBe(firstTabId)

            // Close last remaining tab -> returns cleanly to 0 open pages & Default Search / New Tab page
            expect(frag.closeTab(firstTabId)).toBe(true)
            expect(frag.tabCount).toBe(0)
            expect(frag.tabs.isEmpty()).toBe(true)
            expect(frag.activeTabId).toBeNull()
            expect(frag.activeTabPageFragment).toBeNull()
            expect(frag.defaultNewTabSurface.isVisible).toBe(true)
            expect(frag.omniboxField.value).toBe("")
            expect(frag.mobileTabSwitcherPillButton.text).toBe("0")
            expect(frag.mobileTabCounterBadgeButton.text).toBe("0")
            expect(frag.navBackButton.isEnabled).toBe(false)
            expect(frag.navForwardButton.isEnabled).toBe(false)
            expect(frag.reloadButton.isEnabled).toBe(false)
            expect(frag.securityLockBadge.text).toBe("ⓘ")

            controller.destroy()
            store.clear()
        }
    }

    describe("Bookmarks Binary Buffer Export/Import & PreferenceStore Persistence") {
        test("persists settings and user bookmarks cleanly while starting at 0 open pages") {
            val store = PreferenceStore.open("GenericUIBrowser_Persistence_Test")
            store.clear()

            val firstController = launchFragment { GenericUIBrowserFragment(store) }.setup()
            val firstFrag = firstController.fragment

            // Navigate to a real URL and bookmark it
            firstFrag.navigateActiveTabTo("https://example.com/guide")
            expect(firstFrag.toggleBookmarkForActiveTab()).toBe(true)
            expect(firstFrag.bookmarks.size).toBe(1)
            expect(firstFrag.bookmarks[0].url).toBe("https://example.com/guide")

            // Update session settings
            firstFrag.updateSessionPreferences(
                homeUrl = "https://example.com/home",
                searchEnginePrefix = "https://search.example.org/?q="
            )
            expect(firstFrag.toggleBookmarksBar()).toBe(false)

            // Export bookmarks to WritableByteBuffer
            val writable = WritableByteBuffer()
            firstFrag.exportBookmarksToBuffer(writable)
            val exportedBytes = writable.toByteArray()
            expect(exportedBytes.isNotEmpty()).toBe(true)

            // Verify BinaryJson session state round-trip
            val sessionWritable = WritableByteBuffer()
            firstFrag.sessionState.writeToBuffer(sessionWritable)
            val decodedSession = BrowserSessionState.readFromBuffer(
                ReadableByteBuffer(sessionWritable.toByteArray())
            )
            expect(decodedSession.homeUrl).toEqual("https://example.com/home")
            expect(decodedSession.searchEnginePrefix).toEqual("https://search.example.org/?q=")
            expect(decodedSession.showBookmarksBar).toBe(false)

            firstController.destroy()

            // Relaunch against the same PreferenceStore -> starts at 0 open tabs with persisted settings & bookmarks
            val secondController = launchFragment { GenericUIBrowserFragment(store) }.setup()
            val secondFrag = secondController.fragment

            expect(secondFrag.tabCount).toBe(0)
            expect(secondFrag.activeTabId).toBeNull()
            expect(secondFrag.defaultNewTabSurface.isVisible).toBe(true)
            expect(secondFrag.sessionState.homeUrl).toBe("https://example.com/home")
            expect(secondFrag.sessionState.searchEnginePrefix).toBe("https://search.example.org/?q=")
            expect(secondFrag.sessionState.showBookmarksBar).toBe(false)
            expect(secondFrag.bookmarks.size).toBe(1)
            expect(secondFrag.bookmarks[0].url).toBe("https://example.com/guide")

            val restoredBookmarks = secondFrag.importBookmarksFromBuffer(ReadableByteBuffer(exportedBytes))
            expect(restoredBookmarks.size).toBe(1)
            expect(restoredBookmarks[0].url).toBe("https://example.com/guide")

            secondController.destroy()
            store.clear()
        }
    }

    describe("Chromium Tab Strip, TitleBar Embedding, Pill Omnibox & Circular Controls") {
        test("embeds Chromium strip into TitleBar when supported, falls back to content header on Swing, and wires pill StyledTextField and circular StyledButtons") {
            val store = PreferenceStore.open("GenericUIBrowser_ChromiumChrome_Test")
            store.clear()
            val controller = launchApp(visualOnWindows = false) { GenericUIBrowserApp(store) }.setup()
            try {
            val frag = controller.app.browserFragment

            // Verify moved .styled components and Chromium configuration
            expect(frag.desktopTabStripContainer is StyledContainer).toBe(true)
            expect(frag.chromiumDragSpacer is StyledComponent).toBe(true)
            expect(frag.omniboxPill is StyledContainer).toBe(true)
            expect(frag.omniboxPill.hasClass("browser-omnibox-pill")).toBe(true)
            expect(frag.mobileOmniboxPill is StyledContainer).toBe(true)
            expect(frag.mobileOmniboxPill.hasClass("browser-omnibox-pill")).toBe(true)
            expect(frag.omniboxField is WysiwygField).toBe(true)
            expect(frag.mobileOmniboxField is WysiwygField).toBe(true)
            expect(frag.defaultNewTabSurface.searchField is StyledTextField).toBe(true)
            expect(frag.config.chromeStyle).toBe(TabbedChromeStyle.CHROMIUM)
            expect(frag.config.showNewTabButton).toBe(true)
            expect(frag.config.showTabSearchButton).toBe(true)
            expect(frag.config.connectActiveTabToNavbar).toBe(true)
            expect(frag.currentTabNavbar === frag.navToolbar).toBe(true)
            expect(frag.tabNavbarSlotContainer.isVisible).toBe(true)
            expect(frag.headerSlotContainer.style.height).toBeNull()

            // Verify unified Chromium pill & New Tab search StyledTextField geometry
            expect(frag.omniboxField.placeholder).toBe("Search or enter web address")
            expect(frag.omniboxField.mode).toBe(WysiwygEditMode.PROGRAMMATIC_STYLED)
            expect(frag.omniboxField.focusStyleMode).toBe(WysiwygFocusStyleMode.PLAIN_ON_FOCUS)
            expect(frag.omniboxPill.bootstrap.borderRadius).toBe(BorderRadiusStyle.PILL)
            expect(frag.omniboxPill.style.borderRadius).toEqual(CssCornerRadii.px(999))
            expect(frag.omniboxPill.style.flexGrow).toBe(1f)
            expect(frag.omniboxPill.style.minWidth).toEqual(CssLength.px(220))

            expect(frag.defaultNewTabSurface.searchField.placeholder).toBe("Search or enter web address")
            expect(frag.defaultNewTabSurface.searchField.bootstrap.borderRadius).toBe(BorderRadiusStyle.PILL)
            expect(frag.defaultNewTabSurface.searchField.style.borderRadius).toEqual(CssCornerRadii.px(999))
            expect(frag.defaultNewTabSurface.searchField.style.maxWidth).toEqual(CssLength.px(640))

            // Verify circular 30x30 StyledButton controls (only ← → ↻ ⌂ on left and ⋮ on right)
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
            expect(frag.siteInfoButton.style.width).toEqual(CssLength.px(28))
            expect(frag.siteInfoButton.style.height).toEqual(CssLength.px(28))
            expect(frag.siteInfoButton.style.borderRadius).toEqual(CssCornerRadii.px(999))
            expect(frag.bookmarkStarButton.style.width).toEqual(CssLength.px(26))
            expect(frag.bookmarkStarButton.style.height).toEqual(CssLength.px(26))
            expect(frag.bookmarkStarButton.style.borderRadius).toEqual(CssCornerRadii.px(999))

            // Single-line pill omnibox submits search queries ("youtube") and explicit URLs ("https://example.com")
            frag.omniboxField.onSubmit?.invoke("youtube")
            val activeTab = frag.activeTabPageFragment
            expect(activeTab).toBeNotNull(); if (activeTab == null) throw AssertionError("Expected activeTab to be non-null")
            expect(activeTab.currentUrl).toBe("${BrowserSessionState.DEFAULT_SEARCH_PREFIX}youtube")
            if (activeTab.isPageLoading) {
                expect(frag.reloadButton.text).toBe("×")
                frag.reloadButton.triggerClick()
                expect(activeTab.isPageLoading).toBe(false)
                expect(frag.reloadButton.text).toBe("↻")
            } else {
                expect(activeTab.isPageLoading).toBe(false)
                expect(frag.reloadButton.text).toBe("↻")
            }

            frag.omniboxField.onSubmit?.invoke("https://example.com")
            expect(activeTab.currentUrl.removeSuffix("/")).toEqual("https://example.com")
            if (activeTab.isPageLoading) {
                activeTab.webView.onPageFinished?.invoke("https://example.com")
            }
            expect(activeTab.isPageLoading).toBe(false)

            // Real HTML <title> & favicon callbacks update the tab in-place without ASCII "[W]" / "[+]" badges
            frag.navigateActiveTabTo("about:blank")
            activeTab.webView.onFaviconChanged?.invoke("data:,")
            expect(activeTab.currentFaviconUrl).toBeNull()

            val activeId = (frag.activeTabId).also { expect(it).toBeNotNull() }!!
            expect(frag.tabs.first { it.tabId == activeId }.iconName).toBeNull()
            expect(frag.tabs.first { it.tabId == activeId }.iconUrl).toBeNull()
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

            // Subsequent onPageFinished preserves the HTML <title> instead of overwriting it with URL fallback
            activeTab.webView.onPageFinished?.invoke("about:blank")
            expect(activeTab.currentTitle).toBe("Example Domain")
            expect(tabTitleLabel.text).toBe("Example Domain")

            // Real site favicon updates TabItemSpec.iconUrl and TabbedFragment Image in place with tintMode NONE
            activeTab.webView.onFaviconChanged?.invoke("https://example.com/favicon.png")
            expect(activeTab.currentFaviconUrl).toBe("https://example.com/favicon.png")
            val updatedSpec = frag.tabs.first { it.tabId == activeId }
            expect(updatedSpec.iconUrl).toBe("https://example.com/favicon.png")
            expect(updatedSpec.tintIconToTheme).toBe(false)
            val updatedIconImg = tabIconSlot.children.filterIsInstance<Image>().first()
            expect(updatedIconImg.sourceUrl).toBe("https://example.com/favicon.png")
            expect(updatedIconImg.tintMode).toBe(ImageTintMode.NONE)

            // Navigating back to about:newtab clears the site favicon and restores the vector globe fallback
            frag.navigateActiveTabTo(BrowserTabPageFragment.URL_NEW_TAB)
            expect(activeTab.currentFaviconUrl).toBeNull()
            expect(frag.tabs.first { it.tabId == activeId }.iconUrl).toBeNull()
            expect(updatedIconImg.sourceUrl?.startsWith("data:image/svg+xml") == true).toBe(true)

            // Staying in Desktop mode on resize does NOT rebuild the desktop tab strip
            frag.updateViewportSize(1280, 800)
            frag.updateViewportSize(1600, 900)
            frag.onResize(1600, 900)
            val tabContainerAfterResize = frag.desktopTabStripContainer.children
                .filterIsInstance<StyledContainer>()
                .first { it.getAttribute("data-tab-id") == activeId }
            expect(tabContainerAfterResize === tabContainerBefore).toBe(true)

            // BrowserNewTabView pill StyledTextField opens a new tab search cleanly
            frag.requestNewTab()
            val newTabPage = frag.activeTabPageFragment
            expect(newTabPage).toBeNotNull(); if (newTabPage == null) throw AssertionError("Expected newTabPage to be non-null")
            expect(newTabPage.newTabSurface.searchField is StyledTextField).toBe(true)
            newTabPage.newTabSurface.searchField.onSubmit?.invoke("genericui chromium")
            expect(newTabPage.currentUrl).toBe("${BrowserSessionState.DEFAULT_SEARCH_PREFIX}genericui+chromium")

            // Theme mode toggle alternates DARK / LIGHT Chromium palettes cleanly
            val firstToggled = frag.toggleThemeMode()
            expect(firstToggled == ThemeMode.LIGHT || firstToggled == ThemeMode.DARK).toBe(true)
            val secondToggled = frag.toggleThemeMode()
            expect(secondToggled).toEqual(if (firstToggled == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK)

            // Verify TitleBar embedding when canEmbedComponentsInTitleBar == true
            val embedStore = PreferenceStore.open("GenericUIBrowser_EmbedHost_Test")
            embedStore.clear()
            val desktopCaps = TitleCapabilities(
                isSupported = true,
                isTitleBarRequired = true,
                supportsCustomTitleBar = true,
                supportsCustomComponents = true
            )
            val desktopWindow = object : Window(title = "DesktopChromiumHost", initialSize = Size(1200, 800)) {
                override val titleCapabilities: TitleCapabilities
                    get() = desktopCaps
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
                desktopFrag.openBrowserTab("about:blank", selectImmediately = true)
                expect(desktopFrag.isEmbeddedInTitleBar).toBe(true)
                expect(desktopFrag.desktopTabStripContainer.mountedInTitleBar).toBe(true)
                expect(desktopFrag.headerSlotContainer.isVisible).toBe(false)
                expect(desktopFrag.tabNavbarSlotContainer.isVisible).toBe(true)
                expect(desktopFrag.currentTabNavbar === desktopFrag.navToolbar).toBe(true)
                expect(desktopTb.leadingComponents.contains(desktopFrag.desktopTabStripContainer)).toBe(true)
            } finally {
                desktopWindow.close()
                embedStore.clear()
            }

            // Verify Swing/non-embedding fallback renders tabs at top of content header above navToolbar
            val swingStore = PreferenceStore.open("GenericUIBrowser_SwingHost_Test")
            swingStore.clear()
            val swingCaps = TitleCapabilities(
                isSupported = true,
                isTitleBarRequired = true,
                supportsCustomTitleBar = false,
                supportsCustomComponents = false
            )
            val swingWindow = object : Window(title = "SwingHost", initialSize = Size(1200, 800)) {
                override val titleCapabilities: TitleCapabilities
                    get() = swingCaps
            }
            val swingFrag = GenericUIBrowserFragment(swingStore)
            swingWindow.setFragment(swingFrag)
            try {
                swingWindow.show()
                swingFrag.openBrowserTab("about:blank", selectImmediately = true)
                expect(swingFrag.isEmbeddedInTitleBar).toBe(false)
                expect(swingFrag.desktopTabStripContainer.mountedInTitleBar).toBe(false)
                expect(swingFrag.headerSlotContainer.isVisible).toBe(true)
                expect(swingFrag.desktopTabStripContainer.parent === swingFrag.headerSlotContainer).toBe(true)
                expect(swingFrag.tabNavbarSlotContainer.isVisible).toBe(true)
                expect(swingFrag.currentTabNavbar === swingFrag.navToolbar).toBe(true)
            } finally {
                swingWindow.close()
                swingStore.clear()
            }
            } finally {
                controller.destroy()
                store.clear()
            }
        }
    }

    describe("Unified Chromium ⋮ Overflow Menu (Bookmarks, History, Theme, View, Settings)") {
        test("opens anchored ⋮ overflow menu with dynamic Bookmarks, History, Theme checkmarks, View, and Settings actions") {
            val store = PreferenceStore.open("GenericUIBrowser_OverflowMenu_Test")
            store.clear()
            val controller = launchApp(visualOnWindows = false) { GenericUIBrowserApp(store) }.setup()
            try {
                val frag = controller.app.browserFragment

                // 0 tabs open: Reload, Close Tab, Bookmark This Page, Clear Bookmarks, Clear History disabled
                frag.browserMenuButton.triggerClick()
                expect(frag.browserOverflowMenu.isShowing).toBe(true)
                expect(frag.browserOverflowMenu.lastAnchor === frag.browserMenuButton).toBe(true)
                expect(frag.browserOverflowMenu.lastShownX).toBe(0)

                expect(findMenuItem(frag.browserOverflowMenu, "Reload").isEnabled).toBe(false)
                expect(findMenuItem(frag.browserOverflowMenu, "Close Tab").isEnabled).toBe(false)

                val initialBookmarksMenu = findSubmenu(frag.browserOverflowMenu, "Bookmarks")
                expect(findSubmenuItem(initialBookmarksMenu, "Bookmark This Page").isEnabled).toBe(false)
                expect(findSubmenuItem(initialBookmarksMenu, "No Bookmarks Saved").isEnabled).toBe(false)
                expect(findSubmenuItem(initialBookmarksMenu, "Clear Bookmarks").isEnabled).toBe(false)

                val initialHistoryMenu = findSubmenu(frag.browserOverflowMenu, "History")
                expect(findSubmenuItem(initialHistoryMenu, "Back").isEnabled).toBe(false)
                expect(findSubmenuItem(initialHistoryMenu, "Forward").isEnabled).toBe(false)
                expect(findSubmenuItem(initialHistoryMenu, "No Recent History").isEnabled).toBe(false)
                expect(findSubmenuItem(initialHistoryMenu, "Clear History").isEnabled).toBe(false)

                val initialThemeMenu = findSubmenu(frag.browserOverflowMenu, "Theme")
                val autoItem = findSubmenuItem(initialThemeMenu, "System Default")
                val lightItem = findSubmenuItem(initialThemeMenu, "Light")
                val darkItem = findSubmenuItem(initialThemeMenu, "Dark")
                expect(autoItem is RadioMenuItem && autoItem.isChecked()).toBe(true)
                expect(lightItem.isChecked()).toBe(false)
                expect(darkItem.isChecked()).toBe(false)

                val viewMenu = findSubmenu(frag.browserOverflowMenu, "View")
                expect(findSubmenuItem(viewMenu, "Desktop Browser Mode (1280×800)")).toBeNotNull()
                expect(findSubmenuItem(viewMenu, "Mobile Browser Mode (412×915)")).toBeNotNull()
                expect(findSubmenuItem(viewMenu, "Mobile Tab Switcher Overview")).toBeNotNull()

                val initialSettingsItem = findMenuItem(frag.browserOverflowMenu, "Settings")
                expect(initialSettingsItem is CheckMenuItem).toBe(true)
                expect(initialSettingsItem.isChecked()).toBe(false)
                expect(findMenuItem(frag.browserOverflowMenu, "Exit")).toBeNotNull()

                // Trigger Dark theme via Theme submenu item -> updates app theme & checkmark on next open
                darkItem.triggerClick()
                expect(controller.app.getThemeMode()).toBe(ThemeMode.DARK)

                frag.browserMenuButton.triggerClick()
                val darkThemeMenu = findSubmenu(frag.browserOverflowMenu, "Theme")
                expect(findSubmenuItem(darkThemeMenu, "System Default").isChecked()).toBe(false)
                expect(findSubmenuItem(darkThemeMenu, "Light").isChecked()).toBe(false)
                expect(findSubmenuItem(darkThemeMenu, "Dark").isChecked()).toBe(true)

                // Navigate to two pages so Reload/Stop, Close Tab, Bookmarks, and History populate
                frag.navigateActiveTabTo("https://example.org/one")
                val page = (frag.activeTabPageFragment).also { expect(it).toBeNotNull() }!!
                page.webView.onPageFinished?.invoke("https://example.org/one")
                frag.navigateActiveTabTo("https://example.org/two")

                frag.browserMenuButton.triggerClick()
                expect(findMenuItem(frag.browserOverflowMenu, "Close Tab").isEnabled).toBe(true)
                if (page.isPageLoading) {
                    val stopItem = findMenuItem(frag.browserOverflowMenu, "Stop loading")
                    expect(stopItem.isEnabled).toBe(true)
                    stopItem.triggerClick()
                    expect(page.isPageLoading).toBe(false)
                } else {
                    val reloadItem = findMenuItem(frag.browserOverflowMenu, "Reload")
                    expect(reloadItem.isEnabled).toBe(true)
                    val prevReloads = page.reloadCount
                    reloadItem.triggerClick()
                    expect(page.reloadCount).toBe(prevReloads + 1)
                    page.webView.onPageFinished?.invoke("https://example.org/two")
                    expect(page.isPageLoading).toBe(false)
                }

                // Trigger Bookmark This Page via menu -> adds bookmark and flips label to Remove Bookmark
                frag.browserMenuButton.triggerClick()
                val bookmarksBeforeSave = findSubmenu(frag.browserOverflowMenu, "Bookmarks")
                val saveBookmarkItem = findSubmenuItem(bookmarksBeforeSave, "Bookmark This Page")
                expect(saveBookmarkItem.isEnabled).toBe(true)
                saveBookmarkItem.triggerClick()
                expect(frag.bookmarks.size).toBe(1)
                expect(frag.bookmarks[0].url).toBe("https://example.org/two")

                frag.browserMenuButton.triggerClick()
                val bookmarksAfterSave = findSubmenu(frag.browserOverflowMenu, "Bookmarks")
                expect(findSubmenuItem(bookmarksAfterSave, "Remove Bookmark")).toBeNotNull()
                val expectedBookmarkLabel = "${frag.bookmarks[0].title} — ${BrowserTabPageFragment.resolveSubtitleForUrl(frag.bookmarks[0].url)}"
                expect(findSubmenuItem(bookmarksAfterSave, expectedBookmarkLabel)).toBeNotNull()
                expect(findSubmenuItem(bookmarksAfterSave, "Clear Bookmarks").isEnabled).toBe(true)

                val populatedHistoryMenu = findSubmenu(frag.browserOverflowMenu, "History")
                expect(findSubmenuItem(populatedHistoryMenu, "Back").isEnabled).toBe(true)
                val historyEntries = frag.globalHistory
                expect(historyEntries.size).toBe(2)
                expect(findSubmenuItem(
                        populatedHistoryMenu,
                        "${historyEntries[1].title} — ${BrowserTabPageFragment.resolveSubtitleForUrl(historyEntries[1].url)}"
                    )).toBeNotNull()
                expect(findSubmenuItem(
                        populatedHistoryMenu,
                        "${historyEntries[0].title} — ${BrowserTabPageFragment.resolveSubtitleForUrl(historyEntries[0].url)}"
                    )).toBeNotNull()
                findSubmenuItem(populatedHistoryMenu, "Clear History").triggerClick()
                expect(frag.globalHistory.isEmpty()).toBe(true)

                // Toggle Settings panel via CheckMenuItem -> checkmark syncs on next open
                findMenuItem(frag.browserOverflowMenu, "Settings").triggerClick()
                expect(frag.settingsPanel.isVisible).toBe(true)
                frag.browserMenuButton.triggerClick()
                expect(findMenuItem(frag.browserOverflowMenu, "Settings").isChecked()).toBe(true)

                // Mobile ⋮ menu button opens the same comprehensive menu anchored to mobileMenuButton
                frag.mobileMenuButton.triggerClick()
                expect(frag.browserOverflowMenu.lastAnchor === frag.mobileMenuButton).toBe(true)
                expect(findMenuItem(frag.browserOverflowMenu, "New Tab")).toBeNotNull()

                // Trigger New Tab & Close Tab via menu
                findMenuItem(frag.browserOverflowMenu, "New Tab").triggerClick()
                expect(frag.tabCount).toBe(2)
                frag.browserMenuButton.triggerClick()
                findMenuItem(frag.browserOverflowMenu, "Close Tab").triggerClick()
                expect(frag.tabCount).toBe(1)
            } finally {
                controller.destroy()
                store.clear()
            }
        }
    }

    describe("Settings Panel Label.target Bindings") {
        test("binds Label.target for every Settings label-control pair and supports focus or HTML for association") {
            val store = PreferenceStore.open("GenericUIBrowser_SettingsTarget_Test")
            store.clear()
            val controller = launchApp(visualOnWindows = false) { GenericUIBrowserApp(store) }.setup()
            try {
            val frag = controller.app.browserFragment

            frag.toggleSettingsPanel()
            expect(frag.settingsPanel.isVisible).toBe(true)

            val pairs = listOf<Pair<com.nexustools.genericui.component.typography.Label, ILabelTarget>>(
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
                    expect(label.getAttribute("for")).toEqual(expectedTarget.ensureLabelTargetId())
                } else {
                    targetComponent.isFocused = false
                    label.triggerClick()
                    expect(targetComponent.isFocused).toBe(true)
                }
            }
            } finally {
                controller.destroy()
                store.clear()
            }
        }
    }

    describe("Developer Tools & Inspect Element Integration") {
        test("overflow menu, keyboard shortcuts, context menu, and tab close manage DevToolsHost cleanly") {
            val store = PreferenceStore.open("GenericUIBrowser_DevTools_Test")
            store.clear()
            val controller = launchApp(visualOnWindows = false) { GenericUIBrowserApp(store) }.setup()
            try {
                val frag = controller.app.browserFragment
                frag.openBrowserTab("https://example.org/devtools")
                val page = frag.activeTabPageFragment!!
                expect(page.devToolsHost.isOpen).toBe(false)

                // Overflow menu Developer Tools toggles DevTools open
                frag.browserMenuButton.triggerClick()
                val devToolsItem = findMenuItem(frag.browserOverflowMenu, "Developer Tools")
                val inspectItem = findMenuItem(frag.browserOverflowMenu, "Inspect Element")
                expect(devToolsItem.isEnabled).toBe(true)
                expect(inspectItem.isEnabled).toBe(true)
                devToolsItem.triggerClick()
                expect(page.devToolsHost.isOpen).toBe(true)

                // F12 closes, Ctrl+Shift+C inspects
                expect(frag.handleKeyShortcut("F12", ctrlKey = false, shiftKey = false)).toBe(true)
                expect(page.devToolsHost.isOpen).toBe(false)
                expect(frag.handleKeyShortcut("C", ctrlKey = true, shiftKey = true)).toBe(true)
                expect(page.devToolsHost.isOpen).toBe(true)
                expect(page.devToolsHost.controller.inspectModeEnabled).toBe(true)

                // Context menu builds Back / Forward / Reload / Inspect
                page.showWebViewContextMenu(
                    com.nexustools.genericui.ext.webview.WebViewContextMenuTarget(
                        nodeId = 1,
                        tagName = "div",
                        selector = "#hero",
                        x = 12f,
                        y = 18f
                    )
                )
                expect(findMenuItem(page.webViewContextMenu, "Reload").isEnabled).toBe(true)
                expect(findMenuItem(page.webViewContextMenu, "Inspect").isEnabled).toBe(true)

                // Dock Bottom & Detach window -> closeTab cleans up
                page.openDevTools(com.nexustools.genericui.ext.webviewdevtools.DevToolsDockMode.BOTTOM)
                expect(page.devToolsHost.dockMode).toBe(com.nexustools.genericui.ext.webviewdevtools.DevToolsDockMode.BOTTOM)
                page.openDevTools(com.nexustools.genericui.ext.webviewdevtools.DevToolsDockMode.DETACHED_WINDOW)
                expect(page.devToolsHost.detachedWindow != null).toBe(true)
                val tabId = frag.activeTabId!!
                frag.closeTab(tabId)
                expect(page.devToolsHost.detachedWindow == null).toBe(true)
            } finally {
                controller.destroy()
                store.clear()
            }
        }
    }

    describe("Chromium Omnibox URL Syntax Styler, Site Info Popover & Unified Pill") {
        test("ChromiumUrlSyntaxStyler shades scheme, host, path, query, fragment, and internal URLs according to theme") {
            val lightStyler = ChromiumUrlSyntaxStyler(ThemeMode.LIGHT)
            val darkStyler = ChromiumUrlSyntaxStyler(ThemeMode.DARK)
            val sampleUrl = "https://docs.nexustools.io/guide?v=1#top"

            val lightSpans = lightStyler.decorate(0, sampleUrl)
            expect(lightSpans.size).toBe(5)
            expect(sampleUrl.substring(lightSpans[0].startOffset, lightSpans[0].endOffset)).toBe("https://")
            expect(lightSpans[0].cssClass).toBe("url-scheme")
            expect(sampleUrl.substring(lightSpans[1].startOffset, lightSpans[1].endOffset)).toBe("docs.nexustools.io")
            expect(lightSpans[1].cssClass).toBe("url-host")
            expect(sampleUrl.substring(lightSpans[2].startOffset, lightSpans[2].endOffset)).toBe("/guide")
            expect(lightSpans[2].cssClass).toBe("url-path")
            expect(sampleUrl.substring(lightSpans[3].startOffset, lightSpans[3].endOffset)).toBe("?v=1")
            expect(lightSpans[3].cssClass).toBe("url-query")
            expect(sampleUrl.substring(lightSpans[4].startOffset, lightSpans[4].endOffset)).toBe("#top")
            expect(lightSpans[4].cssClass).toBe("url-fragment")

            // Host uses primary foreground while scheme/path/query/fragment use muted secondary foreground
            val lightPalette = BrowserChromiumTheme.resolvePalette(ThemeMode.LIGHT)
            expect(lightSpans[1].style.foregroundColor).toEqual(lightPalette.textPrimary)
            expect(lightSpans[0].style.foregroundColor).toEqual(lightPalette.textSecondary)
            expect(lightSpans[2].style.foregroundColor).toEqual(lightPalette.textSecondary)
            expect(lightSpans[3].style.foregroundColor).toEqual(lightPalette.textSecondary)
            expect(lightSpans[4].style.foregroundColor).toEqual(lightPalette.textSecondary)

            val darkSpans = darkStyler.decorate(0, sampleUrl)
            val darkPalette = BrowserChromiumTheme.resolvePalette(ThemeMode.DARK)
            expect(darkSpans[1].style.foregroundColor).toEqual(darkPalette.textPrimary)
            expect(darkSpans[0].style.foregroundColor).toEqual(darkPalette.textSecondary)

            // Internal URLs receive neutral muted styling and blank input yields no spans
            val internalSpans = lightStyler.decorate(0, "genericui:settings")
            expect(internalSpans.size).toBe(1)
            expect(internalSpans[0].cssClass).toBe("url-internal")
            expect(internalSpans[0].style.foregroundColor).toEqual(lightPalette.textSecondary)
            expect(lightStyler.decorate(0, "   ").isEmpty()).toBe(true)
        }

        test("BrowserSiteInfoState classifies HTTPS, HTTP, local, and internal URLs accurately") {
            val httpsState = BrowserSiteInfoState.fromUrl("https://docs.nexustools.io/guide", devToolsOpen = true, hasActivePage = true)
            expect(httpsState.securityLevel).toBe(BrowserSiteInfoState.SecurityLevel.HTTPS)
            expect(httpsState.hostDisplay).toBe("docs.nexustools.io")
            expect(httpsState.badgeGlyph).toBe("🔒")
            expect(httpsState.isSecure).toBe(true)
            expect(httpsState.canToggleDevTools).toBe(true)
            expect(httpsState.isDevToolsOpen).toBe(true)
            expect(httpsState.permissions.map { it.key }).toEqual(
                listOf("cookies", "javascript", "camera", "microphone", "location", "notifications")
            )

            val httpState = BrowserSiteInfoState.fromUrl("http://example.org/login", hasActivePage = true)
            expect(httpState.securityLevel).toBe(BrowserSiteInfoState.SecurityLevel.HTTP)
            expect(httpState.hostDisplay).toBe("example.org")
            expect(httpState.badgeGlyph).toBe("ⓘ")
            expect(httpState.isSecure).toBe(false)

            val fileState = BrowserSiteInfoState.fromUrl("file:///tmp/demo.html", hasActivePage = true)
            expect(fileState.securityLevel).toBe(BrowserSiteInfoState.SecurityLevel.LOCAL)
            expect(fileState.tooltipText).toBe("Viewing local file (FILE)")

            val localhostState = BrowserSiteInfoState.fromUrl("http://localhost:8080/api", hasActivePage = true)
            expect(localhostState.securityLevel).toBe(BrowserSiteInfoState.SecurityLevel.LOCAL)
            expect(localhostState.hostDisplay).toBe("localhost:8080")

            val internalState = BrowserSiteInfoState.fromUrl("about:blank", hasActivePage = true)
            expect(internalState.securityLevel).toBe(BrowserSiteInfoState.SecurityLevel.INTERNAL)
            expect(internalState.tooltipText).toBe("Browser internal page (ABOUT)")

            val genericUiInternal = BrowserSiteInfoState.fromUrl("genericui:history", hasActivePage = true)
            expect(genericUiInternal.securityLevel).toBe(BrowserSiteInfoState.SecurityLevel.INTERNAL)
        }

        test("unified Chromium omnibox pill integrates WysiwygField focus/blur shading, bookmark star, and SiteInfoPopover DevTools shortcut") {
            val store = PreferenceStore.open("GenericUIBrowser_UnifiedOmnibox_Test")
            store.clear()
            val controller = launchApp(visualOnWindows = false) { GenericUIBrowserApp(store) }.setup()
            try {
                val frag = controller.app.browserFragment

                // Both desktop and mobile pills follow [siteInfoButton, WysiwygField, bookmarkStarButton] with overflow ⋮ outside
                expect(frag.omniboxPillRow.children).toEqual(listOf(frag.siteInfoButton, frag.omniboxField, frag.bookmarkStarButton))
                expect(frag.mobileOmniboxPillRow.children).toEqual(listOf(frag.mobileSiteInfoButton, frag.mobileOmniboxField, frag.mobileBookmarkStarButton))
                expect(frag.navTrailingGroup.children).toEqual(listOf(frag.overflowButton))

                // Navigate to HTTPS URL -> WysiwygField displays syntax-shaded runs when unfocused
                val targetUrl = "https://example.org/guide?v=1#top"
                frag.navigateActiveTabTo(targetUrl)
                expect(frag.omniboxField.value).toBe(targetUrl)
                expect(frag.mobileOmniboxField.value).toBe(targetUrl)
                expect(frag.omniboxField.isDisplayLayerVisible).toBe(true)
                expect(frag.omniboxField.isInputLayerVisible).toBe(false)
                val runs = frag.omniboxField.renderedRuns()
                expect(runs.map { it.text }).toEqual(listOf("https://", "example.org", "/guide", "?v=1", "#top"))

                // Focusing omnibox switches to plain StyledTextField editing & adds focus ring class to pill
                frag.omniboxField.requestFocus()
                expect(frag.omniboxField.isFocused).toBe(true)
                expect(frag.omniboxField.isDisplayLayerVisible).toBe(false)
                expect(frag.omniboxField.isInputLayerVisible).toBe(true)
                expect(frag.omniboxPill.hasClass("browser-omnibox-focused")).toBe(true)

                // Submitting/clearing focus restores syntax-shaded display layer
                frag.omniboxField.clearFocus()
                expect(frag.omniboxField.isFocused).toBe(false)
                expect(frag.omniboxField.isDisplayLayerVisible).toBe(true)
                expect(frag.omniboxPill.hasClass("browser-omnibox-focused")).toBe(false)

                // Bookmark star button inside the pill toggles bookmark state cleanly
                expect(frag.bookmarkStarButton.isEnabled).toBe(true)
                expect(frag.bookmarkStarButton.text).toBe("☆")
                frag.bookmarkStarButton.triggerClick()
                expect(frag.bookmarks.size).toBe(1)
                expect(frag.bookmarkStarButton.text).toBe("★")
                expect(frag.mobileBookmarkStarButton.text).toBe("★")
                frag.mobileBookmarkStarButton.triggerClick()
                expect(frag.bookmarks.isEmpty()).toBe(true)
                expect(frag.bookmarkStarButton.text).toBe("☆")

                // Site Info button opens BrowserSiteInfoPopover with security details, permission switches, and DevTools shortcut
                frag.siteInfoButton.triggerClick()
                expect(frag.siteInfoPopover.isOpen).toBe(true)
                expect(frag.siteInfoPopover.isVisible).toBe(true)
                expect(frag.siteInfoPopover.lastAnchor === frag.siteInfoButton).toBe(true)
                expect(frag.siteInfoPopover.siteHostLabel.text).toBe("example.org")
                expect(frag.siteInfoPopover.securityStatusLabel.text).toBe("🔒 Connection is secure")
                expect(frag.siteInfoPopover.devToolsButton.isEnabled).toBe(true)
                expect(frag.siteInfoPopover.permissionSwitches.containsKey("camera")).toBe(true)

                // Toggle DevTools via Site Info popover shortcut
                val activePage = frag.activeTabPageFragment!!
                expect(activePage.devToolsHost.isOpen).toBe(false)
                frag.siteInfoPopover.devToolsButton.triggerClick()
                expect(activePage.devToolsHost.isOpen).toBe(true)
                expect(frag.siteInfoPopover.isOpen).toBe(false)
            } finally {
                controller.destroy()
                store.clear()
            }
        }
    }
}
