package com.nexustools.genericui.examples.browser

import com.nexustools.genericui.component.action.styled.StyledButton
import com.nexustools.genericui.component.form.styled.StyledTextField
import com.nexustools.genericui.component.layout.styled.StyledContainer
import com.nexustools.genericui.component.shell.Application
import com.nexustools.genericui.core.GenericUI
import com.nexustools.genericui.enums.bootstrap.BorderRadiusStyle
import com.nexustools.genericui.enums.bootstrap.DisplayMode
import com.nexustools.genericui.enums.bootstrap.JustifyContent
import com.nexustools.genericui.enums.bootstrap.OverflowBehavior
import com.nexustools.genericui.enums.bootstrap.TextOverflow
import com.nexustools.genericui.enums.css.CssBorderStyle
import com.nexustools.genericui.enums.css.CssCursor
import com.nexustools.genericui.enums.css.CssWhiteSpace
import com.nexustools.genericui.enums.ui.GlassSurfaceStyle
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.ext.wysiwyg.WysiwygField
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.style.css.CssCornerRadii
import com.nexustools.genericui.style.css.CssEdgeLengths
import com.nexustools.genericui.style.css.CssLength
import com.nexustools.genericui.style.css.CssShadowList
import com.nexustools.genericui.style.theme.SystemThemeDetector

/**
 * Shared light and dark Chromium surface palette and control styling helpers for `GenericUIBrowser`.
 */
internal object BrowserChromiumTheme {

    data class Palette(
        val isDark: Boolean,
        val canvasBackground: RgbaColor,
        val toolbarSurface: RgbaColor,
        val toolbarBorder: RgbaColor,
        val omniboxSurface: RgbaColor,
        val omniboxHoverSurface: RgbaColor,
        val omniboxFocusSurface: RgbaColor,
        val omniboxBorder: RgbaColor,
        val omniboxHoverBorder: RgbaColor,
        val omniboxFocusBorder: RgbaColor,
        val omniboxFocusRing: RgbaColor,
        val textPrimary: RgbaColor,
        val textSecondary: RgbaColor,
        val buttonHoverSurface: RgbaColor,
        val buttonActiveSurface: RgbaColor,
        val tonalSurface: RgbaColor,
        val tonalHoverSurface: RgbaColor,
        val tonalActiveSurface: RgbaColor,
        val tonalBorder: RgbaColor,
        val accentSurface: RgbaColor,
        val accentHoverSurface: RgbaColor,
        val accentActiveSurface: RgbaColor,
        val accentText: RgbaColor,
        val cardSurface: RgbaColor,
        val cardBorder: RgbaColor
    )

    private val LIGHT = Palette(
        isDark = false,
        canvasBackground = RgbaColor(248, 249, 250, 255),
        toolbarSurface = RgbaColor(255, 255, 255, 255),
        toolbarBorder = RgbaColor(0, 0, 0, 26),
        omniboxSurface = RgbaColor(241, 243, 244, 255),
        omniboxHoverSurface = RgbaColor(232, 234, 237, 255),
        omniboxFocusSurface = RgbaColor(255, 255, 255, 255),
        omniboxBorder = RgbaColor(60, 64, 67, 36),
        omniboxHoverBorder = RgbaColor(60, 64, 67, 62),
        omniboxFocusBorder = RgbaColor(26, 115, 232, 255),
        omniboxFocusRing = RgbaColor(26, 115, 232, 64),
        textPrimary = RgbaColor(32, 33, 36, 255),
        textSecondary = RgbaColor(95, 99, 104, 255),
        buttonHoverSurface = RgbaColor(60, 64, 67, 22),
        buttonActiveSurface = RgbaColor(60, 64, 67, 38),
        tonalSurface = RgbaColor(241, 243, 244, 255),
        tonalHoverSurface = RgbaColor(232, 234, 237, 255),
        tonalActiveSurface = RgbaColor(218, 220, 224, 255),
        tonalBorder = RgbaColor(60, 64, 67, 32),
        accentSurface = RgbaColor(26, 115, 232, 255),
        accentHoverSurface = RgbaColor(23, 101, 204, 255),
        accentActiveSurface = RgbaColor(20, 88, 179, 255),
        accentText = RgbaColor(255, 255, 255, 255),
        cardSurface = RgbaColor(255, 255, 255, 255),
        cardBorder = RgbaColor(218, 220, 224, 255)
    )

    private val DARK = Palette(
        isDark = true,
        canvasBackground = RgbaColor(32, 33, 36, 255),
        toolbarSurface = RgbaColor(53, 54, 58, 255),
        toolbarBorder = RgbaColor(255, 255, 255, 24),
        omniboxSurface = RgbaColor(32, 33, 36, 255),
        omniboxHoverSurface = RgbaColor(41, 42, 45, 255),
        omniboxFocusSurface = RgbaColor(32, 33, 36, 255),
        omniboxBorder = RgbaColor(255, 255, 255, 28),
        omniboxHoverBorder = RgbaColor(255, 255, 255, 52),
        omniboxFocusBorder = RgbaColor(138, 180, 248, 255),
        omniboxFocusRing = RgbaColor(138, 180, 248, 72),
        textPrimary = RgbaColor(232, 234, 237, 255),
        textSecondary = RgbaColor(154, 160, 166, 255),
        buttonHoverSurface = RgbaColor(255, 255, 255, 26),
        buttonActiveSurface = RgbaColor(255, 255, 255, 42),
        tonalSurface = RgbaColor(48, 49, 52, 255),
        tonalHoverSurface = RgbaColor(60, 64, 67, 255),
        tonalActiveSurface = RgbaColor(72, 76, 80, 255),
        tonalBorder = RgbaColor(255, 255, 255, 34),
        accentSurface = RgbaColor(138, 180, 248, 255),
        accentHoverSurface = RgbaColor(174, 203, 250, 255),
        accentActiveSurface = RgbaColor(115, 165, 245, 255),
        accentText = RgbaColor(32, 33, 36, 255),
        cardSurface = RgbaColor(41, 42, 45, 255),
        cardBorder = RgbaColor(60, 64, 67, 255)
    )

    fun isDarkTheme(explicitMode: ThemeMode? = null): Boolean {
        val resolved = when (explicitMode) {
            ThemeMode.DARK -> ThemeMode.DARK
            ThemeMode.LIGHT -> ThemeMode.LIGHT
            else -> Application.current?.getResolvedTheme()
                ?: SystemThemeDetector.resolveTheme(GenericUI.defaultThemeMode)
        }
        return resolved == ThemeMode.DARK
    }

    fun resolvePalette(explicitMode: ThemeMode? = null): Palette =
        if (isDarkTheme(explicitMode)) DARK else LIGHT

    fun styleOmniboxPill(
        pill: StyledContainer,
        palette: Palette,
        focused: Boolean = false,
        minWidthPx: Int = 220,
        heightPx: Int = 34,
        horizontalPaddingPx: Int = 6,
        flexGrow: Float? = 1f
    ) {
        pill.bootstrap.borderRadius = BorderRadiusStyle.PILL
        pill.style.apply {
            backgroundColor = if (focused) palette.omniboxFocusSurface else palette.omniboxSurface
            color = palette.textPrimary
            setBorder(
                CssLength.px(if (focused) 2 else 1),
                CssBorderStyle.SOLID,
                if (focused) palette.omniboxFocusBorder else palette.omniboxBorder
            )
            borderRadius = CssCornerRadii.px(999)
            minWidth = CssLength.px(minWidthPx)
            height = CssLength.px(heightPx)
            minHeight = CssLength.px(heightPx)
            padding = CssEdgeLengths.px(0, horizontalPaddingPx, 0, horizontalPaddingPx)
            if (flexGrow != null) {
                this.flexGrow = flexGrow
            }
        }
    }

    fun styleOmniboxField(
        field: WysiwygField,
        palette: Palette,
        fontSizePx: Float = 13.5f,
        centeredDisplay: Boolean = false,
        ellipsisUnfocused: Boolean = false,
        zeroPadding: Boolean = false
    ) {
        field.style.apply {
            backgroundColor = RgbaColor.TRANSPARENT
            color = palette.textPrimary
            setBorder(CssLength.px(0f), CssBorderStyle.NONE, RgbaColor(0, 0, 0, 0))
            borderRadius = CssCornerRadii.ZERO
            boxShadow = CssShadowList.NONE
            outlineWidth = CssLength.ZERO
            outlineStyle = CssBorderStyle.NONE
            fontSize = CssLength.px(fontSizePx)
            height = CssLength.PERCENT_100
            minWidth = CssLength.ZERO
            flexGrow = 1f
            padding = if (zeroPadding) CssEdgeLengths.ZERO else CssEdgeLengths.px(0, 4, 0, 4)
        }
        field.inputField.style.apply {
            backgroundColor = RgbaColor.TRANSPARENT
            color = palette.textPrimary
            setBorder(CssLength.px(0f), CssBorderStyle.NONE, RgbaColor(0, 0, 0, 0))
            borderRadius = CssCornerRadii.ZERO
            boxShadow = CssShadowList.NONE
            outlineWidth = CssLength.ZERO
            outlineStyle = CssBorderStyle.NONE
            fontSize = CssLength.px(fontSizePx)
            padding = CssEdgeLengths.ZERO
        }
        field.displayRow.bootstrap.justifyContent = if (centeredDisplay) {
            JustifyContent.CENTER
        } else {
            JustifyContent.START
        }
        field.displayRow.style.apply {
            justifyContent = if (centeredDisplay) JustifyContent.CENTER else JustifyContent.START
            overflow = OverflowBehavior.HIDDEN
            if (ellipsisUnfocused) {
                textOverflow = TextOverflow.ELLIPSIS
                whiteSpace = CssWhiteSpace.NOWRAP
            }
        }
        if (centeredDisplay) {
            field.addClass("browser-compact-url-centered")
        } else {
            field.removeClass("browser-compact-url-centered")
        }
        if (ellipsisUnfocused) {
            field.addClass("browser-compact-url-ellipsis")
        } else {
            field.removeClass("browser-compact-url-ellipsis")
        }
        field.refreshDisplay()
    }

    fun styleLiquidGlassCapsuleButton(
        button: StyledButton,
        palette: Palette,
        isApple: Boolean,
        sizePx: Int = 44
    ) {
        button.glassSurfaceStyle = GlassSurfaceStyle.REGULAR
        button.glassSurfaceCornerRadiusPx = 999f
        button.isFloatingGlassChrome = true
        button.style.apply {
            width = CssLength.px(sizePx)
            height = CssLength.px(sizePx)
            minWidth = CssLength.px(sizePx)
            minHeight = CssLength.px(sizePx)
            flexShrink = 0f
            padding = CssEdgeLengths.ZERO
            margin = CssEdgeLengths.ZERO
            borderRadius = CssCornerRadii.px(999)
            setBorder(CssLength.ZERO, CssBorderStyle.NONE, RgbaColor.TRANSPARENT)
            backgroundColor = if (isApple) RgbaColor.TRANSPARENT else palette.tonalSurface
            color = palette.textPrimary
            cursor = CssCursor.POINTER
        }
    }

    fun styleLiquidGlassUrlCapsule(
        capsule: StyledContainer,
        palette: Palette,
        isApple: Boolean,
        focused: Boolean = false,
        heightPx: Int = 44,
        useGlass: Boolean = isApple
    ) {
        capsule.bootstrap.display = DisplayMode.FLEX
        capsule.bootstrap.borderRadius = BorderRadiusStyle.PILL
        capsule.glassSurfaceStyle = if (useGlass) GlassSurfaceStyle.REGULAR else GlassSurfaceStyle.NONE
        capsule.glassSurfaceCornerRadiusPx = if (useGlass) 999f else null
        capsule.isFloatingGlassChrome = useGlass
        capsule.style.apply {
            backgroundColor = when {
                useGlass -> RgbaColor.TRANSPARENT
                focused -> palette.omniboxFocusSurface
                else -> palette.omniboxSurface
            }
            color = palette.textPrimary
            if (useGlass) {
                setBorder(CssLength.ZERO, CssBorderStyle.NONE, RgbaColor.TRANSPARENT)
            } else {
                setBorder(
                    CssLength.px(if (focused) 2 else 1),
                    CssBorderStyle.SOLID,
                    if (focused) palette.omniboxFocusBorder else palette.omniboxBorder
                )
            }
            borderRadius = CssCornerRadii.px(999)
            minWidth = CssLength.px(120)
            height = CssLength.px(heightPx)
            minHeight = CssLength.px(heightPx)
            padding = CssEdgeLengths.px(0, 8, 0, 8)
            flexGrow = 1f
        }
    }

    fun styleCompactTonalUrlPill(
        pill: StyledContainer,
        palette: Palette,
        focused: Boolean = false,
        heightPx: Int = 40
    ) {
        pill.bootstrap.display = DisplayMode.FLEX
        pill.bootstrap.borderRadius = BorderRadiusStyle.PILL
        pill.glassSurfaceStyle = GlassSurfaceStyle.NONE
        pill.glassSurfaceCornerRadiusPx = null
        pill.isFloatingGlassChrome = false
        pill.style.apply {
            backgroundColor = if (focused) palette.omniboxFocusSurface else palette.omniboxSurface
            color = palette.textPrimary
            if (focused) {
                setBorder(CssLength.px(2), CssBorderStyle.SOLID, palette.omniboxFocusBorder)
            } else {
                setBorder(CssLength.px(1), CssBorderStyle.SOLID, palette.omniboxBorder)
            }
            borderRadius = CssCornerRadii.px(999)
            minWidth = CssLength.px(100)
            height = CssLength.px(heightPx)
            minHeight = CssLength.px(heightPx)
            padding = CssEdgeLengths.px(0, 8, 0, 6)
            flexGrow = 1f
        }
    }

    fun styleBookmarkStarButton(
        button: StyledButton,
        palette: Palette,
        isBookmarked: Boolean,
        sizePx: Int = 26
    ) {
        val foreground = if (isBookmarked) palette.omniboxFocusBorder else palette.textSecondary
        button.style.apply {
            backgroundColor = RgbaColor.TRANSPARENT
            color = foreground
            setBorder(CssLength.ZERO, CssBorderStyle.NONE, RgbaColor.TRANSPARENT)
            borderRadius = CssCornerRadii.px(999)
            width = CssLength.px(sizePx)
            height = CssLength.px(sizePx)
            minWidth = CssLength.px(sizePx)
            minHeight = CssLength.px(sizePx)
            flexShrink = 0f
            padding = CssEdgeLengths.ZERO
            fontSize = CssLength.px(13.5f)
            cursor = CssCursor.POINTER
        }
    }

    fun stylePillTextField(
        field: StyledTextField,
        palette: Palette,
        minWidthPx: Int = 220,
        maxWidthPx: Int? = null,
        heightPx: Int = 34,
        fontSizePx: Float = 13.5f,
        horizontalPaddingPx: Int = 14,
        flexGrow: Float? = 1f,
        radiusPx: Float = 999f
    ) {
        field.bootstrap.borderRadius = if (radiusPx >= 999f) BorderRadiusStyle.PILL else null
        field.style.apply {
            backgroundColor = palette.omniboxSurface
            color = palette.textPrimary
            setBorder(CssLength.px(1), CssBorderStyle.SOLID, palette.omniboxBorder)
            borderRadius = CssCornerRadii.px(radiusPx)
            minWidth = CssLength.px(minWidthPx)
            if (maxWidthPx != null) {
                maxWidth = CssLength.px(maxWidthPx)
            }
            height = CssLength.px(heightPx)
            padding = CssEdgeLengths.px(0, horizontalPaddingPx, 0, horizontalPaddingPx)
            fontSize = CssLength.px(fontSizePx)
            if (flexGrow != null) {
                this.flexGrow = flexGrow
            }
        }
    }

    fun styleCircleIconButton(
        button: StyledButton,
        palette: Palette,
        sizePx: Int = 30,
        fontSizePx: Float = 14f,
        activeTint: Boolean = false
    ) {
        val foreground = if (activeTint) palette.omniboxFocusBorder else palette.textPrimary
        button.style.apply {
            backgroundColor = RgbaColor.TRANSPARENT
            color = foreground
            setBorder(CssLength.ZERO, CssBorderStyle.NONE, RgbaColor.TRANSPARENT)
            borderRadius = CssCornerRadii.px(999)
            width = CssLength.px(sizePx)
            height = CssLength.px(sizePx)
            minWidth = CssLength.px(sizePx)
            minHeight = CssLength.px(sizePx)
            flexShrink = 0f
            padding = CssEdgeLengths.ZERO
            fontSize = CssLength.px(fontSizePx)
            cursor = CssCursor.POINTER
        }
    }

    fun styleSecurityBadgePill(
        button: StyledButton,
        palette: Palette,
        isSecure: Boolean = false,
        sizePx: Int = 28
    ) {
        val restBg = if (palette.isDark) RgbaColor(255, 255, 255, 18) else RgbaColor(60, 64, 67, 16)
        val foreground = if (isSecure) {
            if (palette.isDark) RgbaColor(129, 201, 149, 255) else RgbaColor(24, 128, 56, 255)
        } else {
            palette.textSecondary
        }
        button.style.apply {
            backgroundColor = restBg
            color = foreground
            setBorder(CssLength.ZERO, CssBorderStyle.NONE, RgbaColor.TRANSPARENT)
            borderRadius = CssCornerRadii.px(999)
            width = CssLength.px(sizePx)
            height = CssLength.px(sizePx)
            minWidth = CssLength.px(sizePx)
            minHeight = CssLength.px(sizePx)
            flexShrink = 0f
            padding = CssEdgeLengths.ZERO
            fontSize = CssLength.px(12.5f)
            cursor = CssCursor.POINTER
        }
    }

    fun styleTonalPillButton(
        button: StyledButton,
        palette: Palette,
        heightPx: Int = 30,
        horizontalPaddingPx: Int = 12,
        fontSizePx: Float = 12.5f
    ) {
        button.style.apply {
            backgroundColor = palette.tonalSurface
            color = palette.textPrimary
            setBorder(CssLength.px(1), CssBorderStyle.SOLID, palette.tonalBorder)
            borderRadius = CssCornerRadii.px(999)
            height = CssLength.px(heightPx)
            minHeight = CssLength.px(heightPx)
            padding = CssEdgeLengths.px(0, horizontalPaddingPx, 0, horizontalPaddingPx)
            fontSize = CssLength.px(fontSizePx)
            cursor = CssCursor.POINTER
        }
    }

    fun styleAccentPillButton(
        button: StyledButton,
        palette: Palette,
        heightPx: Int = 34,
        horizontalPaddingPx: Int = 16,
        fontSizePx: Float = 13f
    ) {
        button.style.apply {
            backgroundColor = palette.accentSurface
            color = palette.accentText
            setBorder(CssLength.ZERO, CssBorderStyle.NONE, RgbaColor.TRANSPARENT)
            borderRadius = CssCornerRadii.px(999)
            height = CssLength.px(heightPx)
            minHeight = CssLength.px(heightPx)
            padding = CssEdgeLengths.px(0, horizontalPaddingPx, 0, horizontalPaddingPx)
            fontSize = CssLength.px(fontSizePx)
            cursor = CssCursor.POINTER
        }
    }
}
