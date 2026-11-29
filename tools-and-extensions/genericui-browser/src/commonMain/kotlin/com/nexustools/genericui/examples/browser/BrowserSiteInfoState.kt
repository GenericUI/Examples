package com.nexustools.genericui.examples.browser

/**
 * Immutable Chromium-style site info & security classification snapshot for an active browser URL.
 */
data class BrowserSiteInfoState(
    val url: String,
    val securityLevel: SecurityLevel,
    val schemeBadge: String,
    val hostDisplay: String,
    val originKey: String,
    val badgeGlyph: String,
    val tooltipText: String,
    val connectionTitle: String,
    val connectionDescription: String,
    val certificateSummary: String,
    val isSecure: Boolean,
    val isNavigatedPage: Boolean,
    val canToggleDevTools: Boolean,
    val isDevToolsOpen: Boolean,
    val permissions: List<SitePermission>
) {
    /** Security classification levels corresponding to Chromium omnibox indicators. */
    enum class SecurityLevel {
        HTTPS,
        HTTP,
        LOCAL,
        INTERNAL
    }

    /** Per-origin permission toggle snapshot displayed inside [BrowserSiteInfoPopover]. */
    data class SitePermission(
        val key: String,
        val label: String,
        val allowed: Boolean,
        val statusText: String = if (allowed) "Allowed" else "Blocked"
    )

    companion object {
        const val PERMISSION_COOKIES: String = "cookies"
        const val PERMISSION_JAVASCRIPT: String = "javascript"
        const val PERMISSION_CAMERA: String = "camera"
        const val PERMISSION_MICROPHONE: String = "microphone"
        const val PERMISSION_LOCATION: String = "location"
        const val PERMISSION_NOTIFICATIONS: String = "notifications"

        private val DEFAULT_PERMISSION_SPECS: List<Triple<String, String, Boolean>> = listOf(
            Triple(PERMISSION_COOKIES, "Cookies and site data", true),
            Triple(PERMISSION_JAVASCRIPT, "JavaScript", true),
            Triple(PERMISSION_CAMERA, "Camera", false),
            Triple(PERMISSION_MICROPHONE, "Microphone", false),
            Triple(PERMISSION_LOCATION, "Location", false),
            Triple(PERMISSION_NOTIFICATIONS, "Notifications", false)
        )

        /**
         * Classifies [url] and builds a complete [BrowserSiteInfoState] snapshot.
         */
        fun fromUrl(
            url: String,
            devToolsOpen: Boolean = false,
            hasActivePage: Boolean = url.isNotBlank(),
            permissionOverrides: Map<String, Boolean> = emptyMap()
        ): BrowserSiteInfoState {
            val trimmed = url.trim()
            val lower = trimmed.lowercase()
            val isNewTab = !hasActivePage || BrowserTabPageFragment.isNewTabUrl(trimmed)
            val schemeBadge = if (isNewTab) "New Tab" else BrowserTabPageFragment.resolveSchemeBadgeForUrl(trimmed)
            val hostWithPort = extractHostWithPort(trimmed)
            val hostnameOnly = stripPort(hostWithPort).lowercase()
            val isLocalHost = hostnameOnly == "localhost" ||
                hostnameOnly == "127.0.0.1" ||
                hostnameOnly == "::1" ||
                hostnameOnly == "[::1]"

            val securityLevel = when {
                isNewTab ||
                    lower.startsWith("about:") ||
                    lower.startsWith("genericui:") ||
                    lower.startsWith("chrome:") ||
                    lower.startsWith("data:") -> SecurityLevel.INTERNAL
                lower.startsWith("file://") -> SecurityLevel.LOCAL
                lower.startsWith("https://") -> SecurityLevel.HTTPS
                lower.startsWith("http://") && isLocalHost -> SecurityLevel.LOCAL
                lower.startsWith("http://") -> SecurityLevel.HTTP
                else -> SecurityLevel.INTERNAL
            }

            val isSecure = securityLevel == SecurityLevel.HTTPS
            val badgeGlyph = if (isSecure) "🔒" else "ⓘ"

            val tooltipText = when {
                isNewTab -> "New Tab"
                schemeBadge == "HTTPS" -> "Connection is secure (HTTPS)"
                schemeBadge == "HTTP" -> "Connection is not secure (HTTP)"
                schemeBadge == "FILE" -> "Viewing local file (FILE)"
                schemeBadge == "ABOUT" -> "Browser internal page (ABOUT)"
                schemeBadge == "DATA" -> "Data document (DATA)"
                else -> "Web page ($schemeBadge)"
            }

            val hostDisplay = when {
                isNewTab -> "GenericUI Browser"
                lower.startsWith("file://") -> "Local file"
                lower.startsWith("about:") || lower.startsWith("genericui:") -> trimmed
                lower.startsWith("data:") -> "Data document"
                hostWithPort.isNotBlank() -> hostWithPort
                else -> trimmed.ifBlank { "GenericUI Browser" }
            }

            val originKey = when {
                isNewTab -> "about:newtab"
                lower.startsWith("file://") -> "file://"
                lower.startsWith("about:") || lower.startsWith("genericui:") -> trimmed
                lower.startsWith("data:") -> "data:"
                lower.startsWith("https://") && hostWithPort.isNotBlank() -> "https://$hostWithPort"
                lower.startsWith("http://") && hostWithPort.isNotBlank() -> "http://$hostWithPort"
                else -> trimmed
            }

            val (connectionTitle, connectionDescription, certSummary) = when (securityLevel) {
                SecurityLevel.HTTPS -> Triple(
                    "Connection is secure",
                    "Your information (for example, passwords or credit card numbers) is private when sent to this site.",
                    "Certificate is valid (TLS / HTTPS)"
                )
                SecurityLevel.HTTP -> Triple(
                    "Your connection to this site is not secure",
                    "You should not enter any sensitive information on this site because it could be stolen by attackers.",
                    "No TLS certificate (plaintext HTTP)"
                )
                SecurityLevel.LOCAL -> if (lower.startsWith("file://")) {
                    Triple(
                        "You are viewing a local or shared file",
                        "This resource is loaded directly from your local filesystem rather than a remote server.",
                        "Local filesystem origin"
                    )
                } else {
                    Triple(
                        "Local loopback connection",
                        "Connected to a local development host ($hostDisplay) on this machine.",
                        "Local loopback origin (HTTP)"
                    )
                }
                SecurityLevel.INTERNAL -> Triple(
                    if (isNewTab) "GenericUI Browser New Tab" else "Browser internal page",
                    "This built-in GenericUI Browser page runs locally inside the application.",
                    "Internal GenericUI origin"
                )
            }

            val permissions = DEFAULT_PERMISSION_SPECS.map { (key, label, defaultAllowed) ->
                val allowed = permissionOverrides[key] ?: defaultAllowed
                SitePermission(
                    key = key,
                    label = label,
                    allowed = allowed,
                    statusText = if (allowed) "Allowed" else "Blocked"
                )
            }

            return BrowserSiteInfoState(
                url = trimmed,
                securityLevel = securityLevel,
                schemeBadge = schemeBadge,
                hostDisplay = hostDisplay,
                originKey = originKey,
                badgeGlyph = badgeGlyph,
                tooltipText = tooltipText,
                connectionTitle = connectionTitle,
                connectionDescription = connectionDescription,
                certificateSummary = certSummary,
                isSecure = isSecure,
                isNavigatedPage = !isNewTab,
                canToggleDevTools = hasActivePage,
                isDevToolsOpen = devToolsOpen,
                permissions = permissions
            )
        }

        private fun extractHostWithPort(url: String): String {
            val schemeIdx = url.indexOf("://")
            if (schemeIdx < 0) return ""
            val start = schemeIdx + 3
            if (start >= url.length) return ""
            var end = url.length
            for (i in start until url.length) {
                val ch = url[i]
                if (ch == '/' || ch == '?' || ch == '#') {
                    end = i
                    break
                }
            }
            if (end <= start) return ""
            val authority = url.substring(start, end)
            val atIdx = authority.lastIndexOf('@')
            return if (atIdx >= 0) authority.substring(atIdx + 1) else authority
        }

        private fun stripPort(hostWithPort: String): String {
            if (hostWithPort.isEmpty()) return ""
            if (hostWithPort.startsWith("[")) {
                val endBracket = hostWithPort.indexOf(']')
                return if (endBracket >= 0) hostWithPort.substring(0, endBracket + 1) else hostWithPort
            }
            val colonIdx = hostWithPort.lastIndexOf(':')
            return if (colonIdx > 0) hostWithPort.substring(0, colonIdx) else hostWithPort
        }
    }
}
