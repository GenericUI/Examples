plugins {
    id("com.android.kotlin.multiplatform.library") version "9.5.3"
    id("com.nexustools.genericui")
    id("com.nexustools.knode.jest")
}

group = "com.nexustools.genericui.examples.browser"
version = "1.0-SNAPSHOT"

genericui {
    app {
        id = "com.nexustools.genericui.examples.browser"
        name = "GenericUIBrowser"
        version = "1.0.0"
        vendor = "NexusTools"
        description = "Multi-tab cross-platform web browser powered by GenericUI TabbedFragment and WebView across all 9 backends."
    }
    window {
        title = "GenericUIBrowser"
        icon = "src/commonMain/resources/icon.svg"
    }
    theme {
        color = "#1F2937"
    }
    httpCache {
        enabled = true
        subdirectory = "http"
        maxTotalBytes = 128L * 1024L * 1024L
        maxEntryBytes = 16L * 1024L * 1024L
        maxEntries = 2048
        staleWhileRevalidate = true
        staleIfError = true
    }
    application {
        baseName = "GenericUIBrowser"
        androidNamespace = "com.nexustools.genericui.examples.browser"
        themeColor = "#1F2937"
        desktop {
            appName = "GenericUIBrowser"
            windowTitle = "GenericUIBrowser"
            appVersion = "1.0.0"
            vendor = "NexusTools"
            description = "Multi-tab cross-platform web browser powered by GenericUI TabbedFragment and WebView across all 9 backends."
            icon = "src/commonMain/resources/icon.svg"
            webIcon = "src/commonMain/resources/icon.svg"
            linuxIcon = "src/commonMain/resources/icon.svg"
        }
        webManifest {
            enabled = true
            allowInstallAsWebApp = true
            name = "GenericUIBrowser"
            shortName = "Browser"
            description = "Multi-tab cross-platform web browser powered by GenericUI TabbedFragment and WebView across all 9 backends."
            display = "standalone"
            backgroundColor = "#111827"
            themeColor = "#1F2937"
            categories.addAll(listOf("productivity", "utilities", "developer"))
        }
    }
    backends {
        all()
    }
    android {
        manifest {
            permissions(
                "android.permission.INTERNET",
                "android.permission.ACCESS_NETWORK_STATE"
            )
            usesCleartextTraffic = true
            activityDefaults {
                windowSoftInputMode = "adjustResize"
                configChanges = "orientation|screenSize|smallestScreenSize|screenLayout|keyboardHidden|uiMode|density"
            }
        }
    }
    extensions {
        webView {
            enableMedia = true
            enableWebGL = true
            enableWebSockets = true
            enableNotifications = true
            enableGamepad = true
            enableText2Speech = true
            enableServiceWorker = true
            enablePushNotifications = true
            enableLocation = true
            enableBluetooth = true
            enableUsb = true
            enableMediaCapture = true
            enableSpeech2Text = true
            enableWebRtc = true
            enableXr = true
            enableWebAuthn = true
            enablePayments = true
            enableSvg = true
            enableGpuProcess = true
            httpCacheEnabled = true
            httpCacheSubdirectory = "webview-http"
            httpCacheMaxTotalBytes = 512L * 1024L * 1024L
            httpCacheMaxEntryBytes = 64L * 1024L * 1024L
            httpCacheMaxEntries = 4096
        }
        webViewDevTools()
        wysiwyg()
    }
    testing {
        enabled = true
        visualOnWindows = true
        testTimeoutSeconds = 300L
        perTestTimeoutMs = 60_000L
    }
    styles {
        compileSass = true
        generateWebCss = true
        precompileToKotlin = true
        sourceDir = "src/commonMain/resources"
        globalStyleSheet = "styles.scss"
        kotlinPackageName = "com.nexustools.genericui.examples.browser.styles"
    }
}
