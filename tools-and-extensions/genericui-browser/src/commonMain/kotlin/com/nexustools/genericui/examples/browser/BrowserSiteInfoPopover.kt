package com.nexustools.genericui.examples.browser

import com.nexustools.genericui.component.action.styled.StyledButton
import com.nexustools.genericui.component.form.Switch
import com.nexustools.genericui.component.layout.Divider
import com.nexustools.genericui.component.layout.HStack
import com.nexustools.genericui.component.layout.VStack
import com.nexustools.genericui.component.overlay.Popover
import com.nexustools.genericui.component.typography.Label
import com.nexustools.genericui.core.AbstractComponent
import com.nexustools.genericui.core.GenericUI
import com.nexustools.genericui.enums.bootstrap.AlignItems
import com.nexustools.genericui.enums.bootstrap.BootstrapSize
import com.nexustools.genericui.enums.bootstrap.FlexWrap
import com.nexustools.genericui.enums.bootstrap.FontWeight
import com.nexustools.genericui.enums.bootstrap.JustifyContent
import com.nexustools.genericui.enums.css.CssBorderStyle
import com.nexustools.genericui.enums.ui.Placement
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.style.css.CssCornerRadii
import com.nexustools.genericui.style.css.CssEdgeLengths
import com.nexustools.genericui.style.css.CssLength

/**
 * Chromium-style Site Info & Permissions [Popover] anchored to the left omnibox site-info button.
 *
 * Displays host identity, TLS/security status, certificate/origin summary, per-origin permission
 * toggles (Cookies, JavaScript, Camera, Microphone, Location, Notifications), clear-site-data /
 * reload actions, and a "Inspect / Developer Tools" shortcut.
 */
class BrowserSiteInfoPopover : Popover(
    title = null,
    placement = Placement.BOTTOM_START
) {

    private val rootStack: VStack = VStack(gapPx = 10).apply {
        addClass("browser-site-info-content")
        style.apply {
            width = CssLength.px(320)
            minWidth = CssLength.px(280)
            padding = CssEdgeLengths.px(12, 14, 12, 14)
        }
    }

    val siteHostLabel: Label = Label("GenericUI Browser").apply {
        id = "browser-site-info-host"
        addClass("browser-site-info-host")
        style.apply {
            fontWeight = FontWeight.BOLD
            fontSize = CssLength.px(14)
        }
    }

    val closeButton: StyledButton = StyledButton("×", type = null, size = BootstrapSize.SM).apply {
        id = "browser-site-info-close"
        addClass("browser-icon-btn", "browser-site-info-close-btn")
        tooltipText = "Close site information"
    }

    val securityStatusLabel: Label = Label("ⓘ Browser internal page").apply {
        id = "browser-site-info-security-title"
        addClass("browser-site-info-security-title")
        style.apply {
            fontWeight = FontWeight.SEMIBOLD
            fontSize = CssLength.px(13)
        }
    }

    val securityDescriptionLabel: Label = Label("").apply {
        id = "browser-site-info-security-desc"
        addClass("browser-site-info-security-desc")
        style.fontSize = CssLength.px(12)
    }

    val certificateSummaryLabel: Label = Label("").apply {
        id = "browser-site-info-cert"
        addClass("browser-site-info-cert")
        style.fontSize = CssLength.px(11.5f)
    }

    val permissionsContainer: VStack = VStack(gapPx = 6).apply {
        id = "browser-site-info-permissions"
        addClass("browser-site-info-permissions")
        style.width = CssLength.PERCENT_100
    }

    val permissionSwitches: MutableMap<String, Switch> = LinkedHashMap()

    val clearSiteDataButton: StyledButton = StyledButton("Clear site data", type = null, size = BootstrapSize.SM).apply {
        id = "browser-site-info-clear-data"
        addClass("browser-pill-action-btn", "browser-site-info-action-btn")
    }

    val reloadPageButton: StyledButton = StyledButton("Reload", type = null, size = BootstrapSize.SM).apply {
        id = "browser-site-info-reload"
        addClass("browser-pill-action-btn", "browser-site-info-action-btn")
    }

    val devToolsButton: StyledButton = StyledButton("Inspect / Developer Tools", type = null, size = BootstrapSize.SM).apply {
        id = "browser-site-info-devtools"
        addClass("browser-pill-action-btn", "browser-site-info-devtools-btn")
    }

    val siteDataStatusLabel: Label = Label("").apply {
        id = "browser-site-info-status"
        addClass("browser-site-info-status")
        isVisible = false
        style.fontSize = CssLength.px(11.5f)
    }

    /** Latest [BrowserSiteInfoState] rendered by this popover. */
    var currentState: BrowserSiteInfoState = BrowserSiteInfoState.fromUrl("")
        private set

    /** Last anchor component passed to [showFor]. */
    var lastAnchor: AbstractComponent? = null
        private set

    /** Whether this popover is currently open. */
    var isOpen: Boolean = false
        private set

    /** Invoked when a permission switch inside [permissionsContainer] changes. */
    var onPermissionToggled: ((originKey: String, permissionKey: String, allowed: Boolean) -> Unit)? = null

    /** Invoked when the user clicks [clearSiteDataButton]. */
    var onClearSiteData: ((originKey: String) -> Unit)? = null

    /** Invoked when the user clicks [reloadPageButton]. */
    var onReloadPage: (() -> Unit)? = null

    /** Invoked when the user clicks [devToolsButton]. */
    var onToggleDevTools: (() -> Unit)? = null

    private var suppressPermissionCallback: Boolean = false

    init {
        id = "browser-site-info-popover"
        addClass("browser-site-info-popover")
        isVisible = false

        val headerRow = HStack(gapPx = 8).apply {
            bootstrap.apply {
                alignItems = AlignItems.CENTER
                justifyContent = JustifyContent.BETWEEN
                flexWrap = FlexWrap.NOWRAP
            }
            style.width = CssLength.PERCENT_100
            addChild(siteHostLabel, weight = 1f)
            addChild(closeButton)
        }
        rootStack.addChild(headerRow)

        val securityCard = VStack(gapPx = 4).apply {
            addClass("browser-site-info-security-card")
            style.width = CssLength.PERCENT_100
            addChild(securityStatusLabel)
            addChild(securityDescriptionLabel)
            addChild(certificateSummaryLabel)
        }
        rootStack.addChild(securityCard)
        rootStack.addChild(Divider())

        val permissionsHeading = Label("Site permissions & cookies").apply {
            addClass("browser-site-info-section-label")
            style.apply {
                fontWeight = FontWeight.SEMIBOLD
                fontSize = CssLength.px(12)
            }
        }
        rootStack.addChild(permissionsHeading)
        rootStack.addChild(permissionsContainer)
        rootStack.addChild(Divider())

        val actionsRow = HStack(gapPx = 6).apply {
            bootstrap.apply {
                alignItems = AlignItems.CENTER
                flexWrap = FlexWrap.WRAP
            }
            style.width = CssLength.PERCENT_100
            addChild(clearSiteDataButton)
            addChild(reloadPageButton)
        }
        rootStack.addChild(actionsRow)
        rootStack.addChild(devToolsButton)
        rootStack.addChild(siteDataStatusLabel)

        addChild(rootStack)

        closeButton.setOnClick {
            dismiss()
        }
        clearSiteDataButton.setOnClick {
            val origin = currentState.originKey
            onClearSiteData?.invoke(origin)
            siteDataStatusLabel.text = "Cleared cookies and site data for ${currentState.hostDisplay}"
            siteDataStatusLabel.isVisible = true
        }
        reloadPageButton.setOnClick {
            dismiss()
            onReloadPage?.invoke()
        }
        devToolsButton.setOnClick {
            dismiss()
            onToggleDevTools?.invoke()
        }

        updateState(currentState, null)
    }

    /**
     * Rebinds the popover UI to [state] and applies light/dark Chromium palette styling.
     */
    fun updateState(state: BrowserSiteInfoState, themeOverride: ThemeMode? = null) {
        currentState = state
        val palette = BrowserChromiumTheme.resolvePalette(themeOverride)

        siteHostLabel.text = state.hostDisplay
        siteHostLabel.style.color = palette.textPrimary

        securityStatusLabel.text = "${state.badgeGlyph} ${state.connectionTitle}"
        securityStatusLabel.style.color = when (state.securityLevel) {
            BrowserSiteInfoState.SecurityLevel.HTTPS ->
                if (palette.isDark) RgbaColor(129, 201, 149, 255) else RgbaColor(24, 128, 56, 255)
            BrowserSiteInfoState.SecurityLevel.HTTP ->
                if (palette.isDark) RgbaColor(242, 139, 130, 255) else RgbaColor(197, 34, 31, 255)
            else -> palette.textPrimary
        }

        securityDescriptionLabel.text = state.connectionDescription
        securityDescriptionLabel.style.color = palette.textSecondary

        certificateSummaryLabel.text = state.certificateSummary
        certificateSummaryLabel.style.color = palette.textSecondary

        rebuildPermissionRows(state, palette)

        clearSiteDataButton.isEnabled = state.isNavigatedPage
        reloadPageButton.isEnabled = state.isNavigatedPage
        devToolsButton.isEnabled = state.canToggleDevTools
        devToolsButton.text = if (state.isDevToolsOpen) {
            "Close Developer Tools"
        } else {
            "Inspect / Developer Tools"
        }

        applyThemeVisuals(themeOverride)
    }

    /**
     * Opens this popover anchored below [anchor] populated with [state].
     */
    fun showFor(
        anchor: AbstractComponent,
        state: BrowserSiteInfoState,
        themeOverride: ThemeMode? = null
    ) {
        siteDataStatusLabel.isVisible = false
        updateState(state, themeOverride)
        lastAnchor = anchor
        isOpen = true

        val anchorY = anchor.bounds.height.takeIf { it > 0 } ?: 30
        val hasFactory = anchor.resolveActiveFactory() != null ||
            resolveActiveFactory() != null ||
            GenericUI.activeFactory != null
        if (hasFactory) {
            showAnchored(anchor, 0, anchorY)
        } else {
            isVisible = true
        }
    }

    /**
     * Toggles popover visibility anchored to [anchor] with [state].
     */
    fun toggleFor(
        anchor: AbstractComponent,
        state: BrowserSiteInfoState,
        themeOverride: ThemeMode? = null
    ): Boolean {
        if (isOpen && isVisible) {
            dismiss()
            return false
        }
        showFor(anchor, state, themeOverride)
        return true
    }

    /**
     * Closes this popover and resets [isOpen].
     */
    fun dismiss() {
        isOpen = false
        hide()
    }

    /**
     * Applies Chromium light/dark surface and button styling to the popover and its controls.
     */
    fun applyThemeVisuals(themeOverride: ThemeMode? = null) {
        val palette = BrowserChromiumTheme.resolvePalette(themeOverride)
        if (palette.isDark) {
            removeClass("browser-theme-light")
            addClass("browser-theme-dark")
        } else {
            removeClass("browser-theme-dark")
            addClass("browser-theme-light")
        }
        style.apply {
            backgroundColor = palette.cardSurface
            color = palette.textPrimary
            setBorder(CssLength.px(1), CssBorderStyle.SOLID, palette.cardBorder)
            borderRadius = CssCornerRadii.px(14)
        }
        BrowserChromiumTheme.styleCircleIconButton(closeButton, palette, sizePx = 26, fontSizePx = 14f)
        BrowserChromiumTheme.styleTonalPillButton(clearSiteDataButton, palette, heightPx = 28, horizontalPaddingPx = 10, fontSizePx = 12f)
        BrowserChromiumTheme.styleTonalPillButton(reloadPageButton, palette, heightPx = 28, horizontalPaddingPx = 10, fontSizePx = 12f)
        BrowserChromiumTheme.styleTonalPillButton(devToolsButton, palette, heightPx = 30, horizontalPaddingPx = 12, fontSizePx = 12f)
        devToolsButton.style.width = CssLength.PERCENT_100
        siteDataStatusLabel.style.color = palette.textSecondary
    }

    private fun rebuildPermissionRows(
        state: BrowserSiteInfoState,
        palette: BrowserChromiumTheme.Palette
    ) {
        permissionsContainer.clearChildren()
        permissionSwitches.clear()
        suppressPermissionCallback = true
        try {
            for (perm in state.permissions) {
                val permSwitch = Switch(label = perm.statusText, checked = perm.allowed).apply {
                    id = "browser-site-perm-${perm.key}"
                    addClass("browser-site-info-perm-switch")
                    isEnabled = state.isNavigatedPage
                    onCheckedChanged = { nextAllowed ->
                        label = if (nextAllowed) "Allowed" else "Blocked"
                        if (!suppressPermissionCallback) {
                            onPermissionToggled?.invoke(state.originKey, perm.key, nextAllowed)
                        }
                    }
                }
                permissionSwitches[perm.key] = permSwitch

                val permLabel = Label(perm.label, target = permSwitch).apply {
                    addClass("browser-site-info-perm-label")
                    style.apply {
                        color = palette.textPrimary
                        fontSize = CssLength.px(12.5f)
                    }
                }

                val row = HStack(gapPx = 8).apply {
                    addClass("browser-site-info-perm-row")
                    bootstrap.apply {
                        alignItems = AlignItems.CENTER
                        justifyContent = JustifyContent.BETWEEN
                        flexWrap = FlexWrap.NOWRAP
                    }
                    style.width = CssLength.PERCENT_100
                    addChild(permLabel, weight = 1f)
                    addChild(permSwitch)
                }
                permissionsContainer.addChild(row)
            }
        } finally {
            suppressPermissionCallback = false
        }
    }
}
