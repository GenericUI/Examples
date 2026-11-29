package com.nexustools.genericui.examples.browser

import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.ext.wysiwyg.WysiwygDecorationSpan
import com.nexustools.genericui.ext.wysiwyg.WysiwygInlineStyle
import com.nexustools.genericui.ext.wysiwyg.WysiwygTextDecorator
import com.nexustools.genericui.style.color.RgbaColor

/**
 * Chromium-style URL syntax decorator for [com.nexustools.genericui.ext.wysiwyg.WysiwygField].
 *
 * Renders the scheme (`https://` / `http://`), port, path, query, and fragment in muted secondary
 * ink while keeping the host/domain in crisp primary foreground, and renders internal
 * (`about:`, `genericui:`, `data:`) URLs in neutral muted styling.
 */
class ChromiumUrlSyntaxStyler(
    private val themeModeProvider: () -> ThemeMode? = { null }
) : WysiwygTextDecorator {

    constructor(themeMode: ThemeMode) : this({ themeMode })

    override fun decorate(blockIndex: Int, text: String): List<WysiwygDecorationSpan> {
        if (text.isBlank()) return emptyList()

        val palette = BrowserChromiumTheme.resolvePalette(themeModeProvider())
        val mutedColor = palette.textSecondary
        val hostColor = palette.textPrimary
        val lower = text.lowercase()

        if (lower.startsWith("about:") ||
            lower.startsWith("genericui:") ||
            lower.startsWith("chrome:") ||
            lower.startsWith("data:") ||
            lower.startsWith("javascript:")
        ) {
            return listOf(
                span(
                    start = 0,
                    end = text.length,
                    color = mutedColor,
                    cssClass = "url-internal"
                )
            )
        }

        val schemeDelimiterIdx = text.indexOf("://")
        if (schemeDelimiterIdx < 0) {
            return emptyList()
        }

        val spans = mutableListOf<WysiwygDecorationSpan>()
        val schemeEnd = schemeDelimiterIdx + 3
        spans.add(
            span(
                start = 0,
                end = schemeEnd,
                color = mutedColor,
                cssClass = "url-scheme"
            )
        )

        if (schemeEnd >= text.length) {
            return spans
        }

        if (lower.startsWith("file://")) {
            appendPathQueryFragmentSpans(text, schemeEnd, mutedColor, spans)
            return spans
        }

        val authorityEnd = findFirstDelimiterIndex(text, schemeEnd)
        if (authorityEnd > schemeEnd) {
            val atIdx = text.indexOf('@', schemeEnd).takeIf { it in schemeEnd until authorityEnd }
            val hostStart = if (atIdx != null) {
                spans.add(
                    span(
                        start = schemeEnd,
                        end = atIdx + 1,
                        color = mutedColor,
                        cssClass = "url-userinfo"
                    )
                )
                atIdx + 1
            } else {
                schemeEnd
            }

            if (hostStart < authorityEnd) {
                val portColonIdx = findPortColonIndex(text, hostStart, authorityEnd)
                val hostEnd = portColonIdx ?: authorityEnd
                if (hostEnd > hostStart) {
                    spans.add(
                        span(
                            start = hostStart,
                            end = hostEnd,
                            color = hostColor,
                            cssClass = "url-host"
                        )
                    )
                }
                if (portColonIdx != null && portColonIdx < authorityEnd) {
                    spans.add(
                        span(
                            start = portColonIdx,
                            end = authorityEnd,
                            color = mutedColor,
                            cssClass = "url-port"
                        )
                    )
                }
            }
        }

        if (authorityEnd < text.length) {
            appendPathQueryFragmentSpans(text, authorityEnd, mutedColor, spans)
        }

        return spans
    }

    private fun appendPathQueryFragmentSpans(
        text: String,
        startIdx: Int,
        mutedColor: RgbaColor,
        out: MutableList<WysiwygDecorationSpan>
    ) {
        if (startIdx >= text.length) return
        val queryIdx = text.indexOf('?', startIdx).takeIf { it >= 0 }
        val fragmentIdx = text.indexOf('#', startIdx).takeIf { it >= 0 }

        val pathEnd = minPositive(queryIdx, fragmentIdx) ?: text.length
        if (pathEnd > startIdx) {
            out.add(
                span(
                    start = startIdx,
                    end = pathEnd,
                    color = mutedColor,
                    cssClass = "url-path"
                )
            )
        }

        if (queryIdx != null && (fragmentIdx == null || queryIdx < fragmentIdx)) {
            val queryEnd = fragmentIdx ?: text.length
            if (queryEnd > queryIdx) {
                out.add(
                    span(
                        start = queryIdx,
                        end = queryEnd,
                        color = mutedColor,
                        cssClass = "url-query"
                    )
                )
            }
        }

        if (fragmentIdx != null && fragmentIdx < text.length) {
            out.add(
                span(
                    start = fragmentIdx,
                    end = text.length,
                    color = mutedColor,
                    cssClass = "url-fragment"
                )
            )
        }
    }

    private fun findFirstDelimiterIndex(text: String, startIdx: Int): Int {
        for (i in startIdx until text.length) {
            val ch = text[i]
            if (ch == '/' || ch == '?' || ch == '#') {
                return i
            }
        }
        return text.length
    }

    private fun findPortColonIndex(text: String, hostStart: Int, authorityEnd: Int): Int? {
        if (hostStart >= authorityEnd) return null
        if (text[hostStart] == '[') {
            val closeBracket = text.indexOf(']', hostStart).takeIf { it in hostStart until authorityEnd }
                ?: return null
            val colonAfter = closeBracket + 1
            return if (colonAfter < authorityEnd && text[colonAfter] == ':') colonAfter else null
        }
        val colonIdx = text.lastIndexOf(':', authorityEnd - 1)
        return if (colonIdx in hostStart until authorityEnd) colonIdx else null
    }

    private fun minPositive(a: Int?, b: Int?): Int? = when {
        a != null && b != null -> minOf(a, b)
        a != null -> a
        else -> b
    }

    private fun span(
        start: Int,
        end: Int,
        color: RgbaColor,
        cssClass: String
    ): WysiwygDecorationSpan = WysiwygDecorationSpan(
        startOffset = start,
        endOffset = end,
        style = WysiwygInlineStyle(foregroundColor = color),
        cssClass = cssClass
    )
}
