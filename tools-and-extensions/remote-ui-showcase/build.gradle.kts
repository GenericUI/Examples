plugins {
    id("com.android.kotlin.multiplatform.library") version "9.1.1"
    id("com.nexustools.genericui")
    id("com.nexustools.knode.jest")
}

group = "com.nexustools.genericui.examples.remoteshowcase"
version = "1.0-SNAPSHOT"

genericui {
    app {
        id = "com.nexustools.genericui.examples.remoteshowcase"
        name = "Remote GenericUI Showcase"
        version = "1.0.0"
        vendor = "NexusTools"
        description = "Remote GenericUI showcase streaming real native UI components, TitleBar/MenuBar chrome, Canvas2D vectors, and SVG scenes over binary frames."
    }
    window {
        title = "GenericUI — Remote UI Showcase"
        icon = "src/commonMain/resources/icon.svg"
    }
    theme {
        mode = "auto"
        color = "#0EA5E9"
        styleSheet = "styles.scss"
    }
    application {
        baseName = "RemoteUiShowcase"
        androidNamespace = "com.nexustools.genericui.examples.remoteshowcase"
        themeColor = "#0EA5E9"
        desktop {
            appName = "Remote GenericUI Showcase"
            windowTitle = "GenericUI — Remote UI Showcase"
            appVersion = "1.0.0"
            vendor = "NexusTools"
            description = "Remote GenericUI showcase over TCP, TLS, IPC, WebSocket, and In-Memory loopback."
            icon = "src/commonMain/resources/icon.svg"
            webIcon = "src/commonMain/resources/icon.svg"
            linuxIcon = "src/commonMain/resources/icon.svg"
        }
    }
    backends {
        all()
    }
    extensions {
        dsl()
        svg()
        canvas2d()
        canvas3d()
        media()
        remote()
    }
    testing {
        enabled = true
        visualOnWindows = false
    }
    styles {
        compileSass = true
        generateWebCss = true
        precompileToKotlin = true
        sourceDir = "src/commonMain/resources"
        globalStyleSheet = "styles.scss"
        kotlinPackageName = "com.nexustools.genericui.examples.remoteshowcase.styles"
    }
}
