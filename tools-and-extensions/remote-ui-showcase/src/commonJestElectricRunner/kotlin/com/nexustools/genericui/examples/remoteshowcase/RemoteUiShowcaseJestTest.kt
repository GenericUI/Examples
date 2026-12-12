package com.nexustools.genericui.examples.remoteshowcase

import com.nexustools.genericui.component.action.Button
import com.nexustools.genericui.component.form.CheckBox
import com.nexustools.genericui.component.form.Select
import com.nexustools.genericui.component.form.SelectOption
import com.nexustools.genericui.component.form.TextField
import com.nexustools.genericui.component.fragment.Fragment
import com.nexustools.genericui.component.fragment.helper.FragmentHostFragment
import com.nexustools.genericui.component.layout.VStack
import com.nexustools.genericui.component.media.Canvas2D
import com.nexustools.genericui.component.shell.MenuItem
import com.nexustools.genericui.component.typography.Text
import com.nexustools.genericui.core.AbstractContainer
import com.nexustools.genericui.core.GenericUI
import com.nexustools.genericui.enums.bootstrap.BootstrapType
import com.nexustools.genericui.enums.bootstrap.SpacingScale
import com.nexustools.genericui.enums.css.CssUnit
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.examples.remoteshowcase.res.Resource
import com.nexustools.genericui.ext.canvas2d.remote.Canvas2DRemoteExtension
import com.nexustools.genericui.ext.canvas3d.remote.Canvas3DRemoteExtension
import com.nexustools.genericui.ext.media.remote.MediaRemoteExtension
import com.nexustools.genericui.ext.remote.RemoteExtension
import com.nexustools.genericui.ext.remote.client.RemoteConnectFragment
import com.nexustools.genericui.ext.remote.client.RemoteFragment
import com.nexustools.genericui.ext.remote.client.RemoteUiClient
import com.nexustools.genericui.ext.remote.peer.RemoteApplicationNativeImpl
import com.nexustools.genericui.ext.remote.protocol.RemoteEventKind
import com.nexustools.genericui.ext.remote.protocol.RemoteEventMessage
import com.nexustools.genericui.ext.remote.protocol.RemoteFrameCodec
import com.nexustools.genericui.ext.remote.protocol.RemoteHelloMessage
import com.nexustools.genericui.ext.remote.protocol.RemoteMessageCodec
import com.nexustools.genericui.ext.remote.protocol.RemoteMessageType
import com.nexustools.genericui.ext.remote.protocol.RemotePropEntry
import com.nexustools.genericui.ext.remote.protocol.RemoteProtocolFrame
import com.nexustools.genericui.ext.remote.protocol.RemoteTransportKind
import com.nexustools.genericui.ext.remote.protocol.RemoteUpdatePropsMessage
import com.nexustools.genericui.ext.remote.server.RemoteUiServer
import com.nexustools.genericui.ext.remote.spi.RemoteClientCapabilitiesSnapshot
import com.nexustools.genericui.ext.remote.transport.RemoteConnectConfig
import com.nexustools.genericui.ext.remote.transport.RemoteServerConfig
import com.nexustools.genericui.ext.svg.Svg
import com.nexustools.genericui.ext.svg.remote.SvgRemoteExtension
import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.res.Resources
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.style.css.CssEdgeLengths
import com.nexustools.genericui.style.css.CssLength
import com.nexustools.genericui.style.css.StyleSheetRegistry
import com.nexustools.genericui.style.policy.StyleEngineMode
import com.nexustools.genericui.tests.JestElectricRunner
import com.nexustools.genericui.window.TitleCapabilities
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode

private fun installRemoteShowcaseExtensions() {
    RemoteExtension.install()
    Canvas2DRemoteExtension.install()
    Canvas3DRemoteExtension.install()
    SvgRemoteExtension.install()
    MediaRemoteExtension.install()
}

private fun countDifferingPixelsRemote(a: ImageBuffer, b: ImageBuffer): Int {
    val w = minOf(a.width, b.width)
    val h = minOf(a.height, b.height)
    var diffs = 0
    for (y in 0 until h) {
        for (x in 0 until w) {
            if (a.getPixel(x, y) != b.getPixel(x, y)) {
                diffs += 1
            }
        }
    }
    return diffs
}

@JestSuite
val remoteUiShowcaseSuite: JestSuiteNode = JestElectricRunner.suite(
    suiteName = "Remote GenericUI Showcase 7-Pillar Suite",
    visualOnWindows = false
) {
    describe("Remote GenericUI Showcase Comprehensive Suite") {

        it("mounts RemoteShowcaseApp shell, transitions RemoteConnectFragment -> RemoteFragment, and cleans up chrome on pop") {
            installRemoteShowcaseExtensions()
            val appController = launchApp(visualOnWindows = false) {
                RemoteShowcaseApp(RemoteShowcaseHostFragment(endpointName = "showcase-ep-shell"))
            }
            val app = appController.app
            val hostFrag = app.rootHostFragment
            val innerHost: FragmentHostFragment = hostFrag.hostFragment

            expect(app.getThemeMode()).toBe(ThemeMode.AUTO)
            expect(app.getThemeColor()).toBe("#0EA5E9")
            expect(app.hasStyleSheet(Resource.style.styles)).toBe(true)
            expect(innerHost.currentFragment === hostFrag.connectFragment).toBe(true)

            val builtConfig = hostFrag.connectFragment.buildConnectConfig()
            expect(builtConfig.transport).toBe(RemoteTransportKind.IN_MEMORY)
            expect(builtConfig.inMemoryEndpointName).toBe("showcase-ep-shell")

            val server = hostFrag.ensureLoopbackServerRunning()
            try {
                expect(server.isListening).toBe(true)
                val client = hostFrag.connectFragment.connectAndPush(
                    RemoteShowcaseServerFactory.createLoopbackConfig("showcase-ep-shell")
                )
                expect(client.isConnected).toBe(true)
                expect(client.serverName).toBe("Remote Showcase Studio")

                val pushed = innerHost.currentFragment
                expect(pushed is RemoteFragment).toBe(true)
                val remoteFrag = pushed as RemoteFragment
                expect(remoteFrag.remoteClient === client).toBe(true)
                expect(remoteFrag.pageTitle).toBe("Remote Studio — Live Control")
                expect(remoteFrag.getMenuBar()).toBeNotNull()
                expect(remoteFrag.getNavBar()).toBeNotNull()
                val expectsCustomTitleBar = client.capabilities.titleCapabilities.supportsCustomTitleBar ||
                    client.capabilities.titleCapabilities.titleBarRendersAsNavbar
                expect(remoteFrag.getTitleBar() != null).toBe(expectsCustomTitleBar)

                // Back-stack pop cleanly restores ConnectFragment and disconnects remote chrome
                innerHost.popBackStack()
                expect(innerHost.currentFragment === hostFrag.connectFragment).toBe(true)
                expect(innerHost.currentFragment is RemoteFragment).toBe(false)
            } finally {
                server.close()
                appController.destroy()
            }
        }

        it("replicates initial tree snapshot and syncs remote button, titlebar ping, input, checkbox, menu, Canvas2D, and Svg") {
            installRemoteShowcaseExtensions()
            val controller = launchFragment {
                RemoteShowcaseHostFragment(endpointName = "showcase-ep-sync")
            }
            val hostFrag = controller.fragment
            val server = hostFrag.ensureLoopbackServerRunning()

            try {
                val client = hostFrag.connectFragment.connectAndPush(
                    RemoteShowcaseServerFactory.createLoopbackConfig("showcase-ep-sync")
                )
                expect(client.componentCount()).toBeGreaterThan(5)
                expect(client.activeRootComponent).toBeNotNull()

                val components = client.snapshotComponents().values
                val clientCanvas = components.filterIsInstance<Canvas2D>().first()
                expect(clientCanvas.getContext().presentFrontBufferRgba().any { it != 0.toByte() }).toBe(true)

                val clientSvg = components.filterIsInstance<Svg>().first()
                expect(clientSvg.children.size).toBe(1)

                fun statusText(): String = client.snapshotComponents().values
                    .filterIsInstance<Text>()
                    .first { it.text.startsWith("Clicks:") }
                    .text

                expect(statusText()).toBe("Clicks: 0 | Live Input: ready")

                // 1. Primary action button click increments counter & adds SvgCircle
                val actionBtn = components.filterIsInstance<Button>().first { it.text == "Dispatch Remote Action" }
                actionBtn.onClick?.invoke()
                client.flushPendingUiUpdates()
                pumpMainLooper()
                expect(statusText()).toBe("Clicks: 1 | Live Input: button-action")
                expect(clientSvg.children.size).toBe(2)

                // 2. TitleBar leading Ping Server button click increments counter
                val hostTitleCaps = hostFrag.hostingWindow?.titleCapabilities
                    ?: GenericUI.activeFactory?.defaultTitleCapabilities
                val hostSupportsTitleBarComponents = hostTitleCaps?.let {
                    it.supportsCustomTitleBar || it.titleBarRendersAsNavbar || it.menuBarRendersAsNavbar
                } == true
                val expectedClicks = if (hostSupportsTitleBarComponents) {
                    val pingBtn = components.filterIsInstance<Button>().first { it.text == "Ping Server" }
                    pingBtn.onClick?.invoke()
                    client.flushPendingUiUpdates()
                    pumpMainLooper()
                    expect(statusText()).toBe("Clicks: 2 | Live Input: titlebar-ping")
                    2
                } else {
                    expect(components.filterIsInstance<Button>().firstOrNull { it.text == "Ping Server" }).toBeNull()
                    val titleBarClient = RemoteUiClient(
                        config = RemoteShowcaseServerFactory.createLoopbackConfig("showcase-ep-sync"),
                        capabilities = RemoteClientCapabilitiesSnapshot(
                            titleCapabilities = TitleCapabilities(
                                supportsCustomTitleBar = true,
                                supportsCustomComponents = true,
                                supportsLeadingComponents = true
                            )
                        )
                    ).connect()
                    try {
                        titleBarClient.flushPendingUiUpdates()
                        val pingBtn = titleBarClient.snapshotComponents().values
                            .filterIsInstance<Button>()
                            .first { it.text == "Ping Server" }
                        pingBtn.onClick?.invoke()
                        titleBarClient.flushPendingUiUpdates()
                        pumpMainLooper()
                        val titleBarStatus = titleBarClient.snapshotComponents().values
                            .filterIsInstance<Text>()
                            .first { it.text.startsWith("Clicks:") }
                            .text
                        expect(titleBarStatus).toBe("Clicks: 1 | Live Input: titlebar-ping")
                    } finally {
                        titleBarClient.close()
                    }
                    1
                }

                // 3. TextField input patch syncs live input text
                val textInput = components.filterIsInstance<TextField>().first { it.label == "Synced Server Field" }
                textInput.value = "remote-hello"
                textInput.onValueChanged?.invoke("remote-hello")
                client.flushPendingUiUpdates()
                pumpMainLooper()
                expect(statusText()).toBe("Clicks: $expectedClicks | Live Input: remote-hello")

                // 4. CheckBox toggle syncs telemetry state
                val liveCheck = components.filterIsInstance<CheckBox>().first { it.label == "Streaming Telemetry Active" }
                expect(liveCheck.isChecked).toBe(true)
                liveCheck.performDefaultAction()
                client.flushPendingUiUpdates()
                pumpMainLooper()
                expect(statusText()).toBe("Clicks: $expectedClicks | Live Input: telemetry-paused")

                liveCheck.performDefaultAction()
                client.flushPendingUiUpdates()
                pumpMainLooper()
                expect(statusText()).toBe("Clicks: $expectedClicks | Live Input: telemetry-on")

                // 5. MenuBar actions ("Add SVG Node" and "Reset Telemetry") execute on server
                val addSvgItem = components.filterIsInstance<MenuItem>().first { it.getLabel() == "Add SVG Node" }
                addSvgItem.onClick?.invoke()
                client.flushPendingUiUpdates()
                pumpMainLooper()
                expect(clientSvg.children.size).toBe(3)

                val resetItem = components.filterIsInstance<MenuItem>().first { it.getLabel() == "Reset Telemetry" }
                resetItem.onClick?.invoke()
                client.flushPendingUiUpdates()
                pumpMainLooper()
                expect(statusText()).toBe("Clicks: 0 | Live Input: reset")
            } finally {
                server.close()
                controller.destroy()
            }
        }

        it("syncs Select dropdown choices, style patches, and dynamic ADD_CHILD/REMOVE_CHILD tree mutations") {
            installRemoteShowcaseExtensions()
            val endpoint = "showcase-ep-select-layout"
            var serverDynamicRoot: VStack? = null
            var serverStatusText: Text? = null

            val server = RemoteUiServer(
                config = RemoteServerConfig(
                    transport = RemoteTransportKind.IN_MEMORY,
                    inMemoryEndpointName = endpoint,
                    serverName = "Select & Layout Server"
                )
            ) {
                object : Fragment() {
                    init {
                        pageTitle = "Select & Dynamic Tree"
                        val root = VStack(gap = SpacingScale.S2).apply {
                            addClass("dynamic-remote-root")
                            styleEngineMode = StyleEngineMode.CUSTOM
                            style.padding = CssEdgeLengths.px(12)
                            style.backgroundColor = RgbaColor(15, 23, 42)
                        }
                        val status = Text("Selection: alpha").also { serverStatusText = it }
                        val select = Select(
                            options = listOf(
                                SelectOption("alpha", "Alpha Mode"),
                                SelectOption("beta", "Beta Mode"),
                                SelectOption("gamma", "Gamma Mode")
                            ),
                            selectedValue = "alpha"
                        ).apply {
                            onSelectionChanged = { chosen ->
                                status.text = "Selection: $chosen"
                                root.addChild(Text("Added-$chosen"))
                            }
                        }
                        root.addChild(status)
                        root.addChild(select)
                        serverDynamicRoot = root
                        addChild(root)
                    }
                }
            }.start()

            val client = RemoteUiClient(
                RemoteConnectConfig(
                    transport = RemoteTransportKind.IN_MEMORY,
                    inMemoryEndpointName = endpoint,
                    clientName = "Select Test Client"
                )
            )

            try {
                client.connect()
                client.flushPendingUiUpdates()

                val clientSelect = client.snapshotComponents().values.filterIsInstance<Select>().first()
                expect(clientSelect.options.map { it.value }).toEqual(listOf("alpha", "beta", "gamma"))
                expect(clientSelect.selectedValue).toBe("alpha")

                // Trigger Select choice change from client -> server updates text & adds child
                clientSelect.selectedValue = "beta"
                clientSelect.onSelectionChanged?.invoke("beta")
                client.flushPendingUiUpdates()

                expect(serverStatusText?.text).toBe("Selection: beta")
                val mirroredTexts = client.snapshotComponents().values.filterIsInstance<Text>().map { it.text }
                expect(mirroredTexts).toContain("Selection: beta")
                expect(mirroredTexts).toContain("Added-beta")

                // Server mutates layout and aesthetic styles and removes dynamic child -> propagates to client
                val dynamicRoot = requireNotNull(serverDynamicRoot)
                dynamicRoot.style.padding = CssEdgeLengths.px(20)
                dynamicRoot.style.backgroundColor = RgbaColor(30, 41, 59)
                val addedChild = dynamicRoot.children.lastOrNull()
                if (addedChild != null) {
                    dynamicRoot.removeChild(addedChild)
                }
                client.flushPendingUiUpdates()

                expect(client.activeRootComponent).toBeNotNull()
                val clientDynamicRoot = client.snapshotComponents().values
                    .filterIsInstance<AbstractContainer>()
                    .firstOrNull { it.hasClass("dynamic-remote-root") }
                expect(clientDynamicRoot).toBeNotNull()
                expect(clientDynamicRoot?.children?.size).toBe(2)
                expect(clientDynamicRoot?.style?.paddingTop).toEqual(CssLength(20f, CssUnit.PX))
                expect(clientDynamicRoot?.style?.backgroundColor).toEqual(RgbaColor(30, 41, 59))
            } finally {
                client.close()
                server.close()
            }
        }

        it("propagates ThemeMode, accent colors, stylesheets, and responsive viewport capabilities") {
            installRemoteShowcaseExtensions()
            val endpoint = "showcase-ep-theme-layout"
            val server = RemoteShowcaseServerFactory.startInMemoryServer(endpoint).start()
            val appCtrl = launchApp(visualOnWindows = false) {
                RemoteShowcaseApp(RemoteShowcaseHostFragment(endpointName = endpoint))
            }

            try {
                val hostFrag = appCtrl.app.rootHostFragment
                val client = hostFrag.connectFragment.connectAndPush(
                    RemoteShowcaseServerFactory.createLoopbackConfig(endpoint)
                )
                val session = server.activeSessions().first()
                val remoteAppImpl = session.remoteFactory.createApplication() as RemoteApplicationNativeImpl

                // Propagate theme mode, accent color, and remote stylesheet over the wire
                val remoteSheet = requireNotNull(
                    StyleSheetRegistry.resolveByResourceId(Resource.style.styles)
                        ?: Resources.getStyleSheet(Resource.style.styles)
                ) { "Expected precompiled stylesheet for Resource.style.styles" }
                remoteAppImpl.setThemeMode(ThemeMode.DARK)
                remoteAppImpl.setThemeColor("#F43F5E")
                remoteAppImpl.addStyleSheet(remoteSheet)
                client.flushPendingUiUpdates()

                expect(client.activeRemoteThemeMode).toBe(ThemeMode.DARK)
                expect(client.activeRemoteThemeColorHex).toBe("#F43F5E")
                expect(client.activeRemoteStyleSheets.isNotEmpty()).toBe(true)
                expect(appCtrl.app.getResolvedTheme()).toBe(ThemeMode.DARK)

                remoteAppImpl.setThemeMode(ThemeMode.LIGHT)
                remoteAppImpl.removeStyleSheet(remoteSheet)
                client.flushPendingUiUpdates()
                expect(client.activeRemoteThemeMode).toBe(ThemeMode.LIGHT)
                expect(client.activeRemoteStyleSheets.isEmpty()).toBe(true)

                // Responsive posture viewport sizing & RemoteClientCapabilitiesSnapshot capture
                configurePlatformDisplay(widthPx = 1280, heightPx = 800, densityDpi = 160, darkMode = true)
                val desktopCaps = RemoteClientCapabilitiesSnapshot.capture(window = appCtrl.app.mainWindow)
                expect(desktopCaps.viewportWidth).toBeGreaterThan(0)

                configurePlatformDisplay(widthPx = 390, heightPx = 844, densityDpi = 320, darkMode = false)
                val mobileCaps = RemoteClientCapabilitiesSnapshot.capture(window = appCtrl.app.mainWindow)
                expect(mobileCaps.viewportHeight).toBeGreaterThan(0)

                configurePlatformDisplay(widthPx = 800, heightPx = 390, densityDpi = 240, darkMode = true)
                expect(appCtrl.app.getResolvedTheme()).toBe(ThemeMode.DARK)
            } finally {
                appCtrl.destroy()
                server.close()
            }
        }

        it("validates binary frame codec, token rejection, corrupted packet resilience, and clean reconnect") {
            installRemoteShowcaseExtensions()

            // 1. Binary frame & message codec round-trips
            val hello = RemoteHelloMessage(sessionToken = "tok-123", clientName = "CodecProbe")
            val helloBytes = RemoteFrameCodec.encodeLengthPrefixed(RemoteMessageCodec.encodeToFrame(hello, 7L))
            val decodedHello = RemoteMessageCodec.decodeFromFrame(RemoteFrameCodec.decodeLengthPrefixedSingle(helloBytes))
            expect(decodedHello).toEqual(hello)

            val event = RemoteEventMessage(
                componentId = "btn_1",
                eventKind = RemoteEventKind.CLICK,
                stringValue = "ok",
                x = 12.5f,
                y = 24.5f
            )
            val eventBytes = RemoteFrameCodec.encodeLengthPrefixed(RemoteMessageCodec.encodeToFrame(event, 8L))
            val decodedEvent = RemoteMessageCodec.decodeFromFrame(RemoteFrameCodec.decodeLengthPrefixedSingle(eventBytes))
            expect(decodedEvent).toEqual(event)

            // 2. Malformed / truncated / invalid magic packets fail fast on direct codec calls
            expect { RemoteFrameCodec.decodeFrameBody(byteArrayOf(1, 2, 3)) }.toThrow()
            expect { RemoteFrameCodec.decodeLengthPrefixedSingle(byteArrayOf(0, 0, 0, 4, 1, 2)) }.toThrow()
            expect { RemoteMessageType.fromCode(99.toByte()) }.toThrow()

            // 3. Token-authenticated server rejects wrong token and accepts valid token
            val authEndpoint = "showcase-ep-auth-resilience"
            val authServer = RemoteUiServer(
                config = RemoteServerConfig(
                    transport = RemoteTransportKind.IN_MEMORY,
                    inMemoryEndpointName = authEndpoint,
                    requireToken = "secret-pass",
                    serverName = "Secured Showcase Server"
                )
            ) {
                RemoteShowcaseServerFactory.buildRemoteWorkspaceFragment()
            }.start()

            val badClient = RemoteUiClient(
                RemoteConnectConfig(
                    transport = RemoteTransportKind.IN_MEMORY,
                    inMemoryEndpointName = authEndpoint,
                    sessionToken = "wrong-token"
                )
            )
            var authRejected = false
            try {
                badClient.connect()
            } catch (_: Throwable) {
                authRejected = true
            }
            expect(authRejected).toBe(true)
            expect(badClient.isConnected).toBe(false)

            // Valid client connects, survives a corrupted frame on the wire, disconnects, and reconnects cleanly
            val goodConfig = RemoteConnectConfig(
                transport = RemoteTransportKind.IN_MEMORY,
                inMemoryEndpointName = authEndpoint,
                sessionToken = "secret-pass"
            )
            val client1 = RemoteUiClient(goodConfig)
            var disconnectNotified = false
            client1.onDisconnected = { disconnectNotified = true }

            try {
                client1.connect()
                expect(client1.isConnected).toBe(true)
                val sess = authServer.activeSessions().first()

                // Inject truncated UPDATE_PROPS payload directly over the wire -> client ignores invalid frame safely
                sess.connection.sendFrame(
                    RemoteProtocolFrame(
                        messageType = RemoteMessageType.UPDATE_PROPS,
                        sequence = 999L,
                        payload = byteArrayOf(0x00, 0x05, 0x41)
                    )
                )
                // Session remains healthy and processes valid updates afterward
                val statusId = client1.snapshotComponents().entries
                    .first { (_, comp) -> comp is Text && comp.text.startsWith("Clicks:") }
                    .key
                sess.send(
                    RemoteUpdatePropsMessage(
                        componentId = statusId,
                        props = listOf(RemotePropEntry.ofString("text", "Clicks: 7 | Live Input: resilient"))
                    )
                )
                client1.flushPendingUiUpdates()
                val updatedText = client1.findComponent(statusId) as Text
                expect(updatedText.text).toBe("Clicks: 7 | Live Input: resilient")

                // Clean disconnect & reconnect with a second client
                client1.close()
                expect(client1.isConnected).toBe(false)
                expect(disconnectNotified).toBe(true)

                val client2 = RemoteUiClient(goodConfig).connect()
                expect(client2.isConnected).toBe(true)
                expect(client2.componentCount()).toBeGreaterThan(5)
                client2.close()
            } finally {
                client1.close()
                authServer.close()
            }
        }

        it("captures compact 160x120 screenshots across lobby and active RemoteFragment states") {
            installRemoteShowcaseExtensions()
            val endpoint = "showcase-ep-visual"
            val appCtrl = launchApp(visualOnWindows = false) {
                RemoteShowcaseApp(RemoteShowcaseHostFragment(endpointName = endpoint))
            }
            val hostFrag = appCtrl.app.rootHostFragment
            val server = hostFrag.ensureLoopbackServerRunning()

            try {
                appCtrl.app.setThemeMode(ThemeMode.DARK)
                pumpMainLooper(32L)
                val lobbyShot = captureScreenshot(width = 160, height = 120)
                expect(lobbyShot).toBeNotNull()
                if (lobbyShot != null) {
                    expect(lobbyShot.isFullyTransparent()).toBe(false)
                }

                // Connect & push RemoteFragment (with TitleBar, MenuBar, Navbar, Canvas2D, Svg) + switch LIGHT theme
                hostFrag.connectFragment.connectAndPush(
                    RemoteShowcaseServerFactory.createLoopbackConfig(endpoint)
                )
                appCtrl.app.setThemeMode(ThemeMode.LIGHT)
                pumpMainLooper(32L)

                val remoteShot = captureScreenshot(width = 160, height = 120)
                expect(remoteShot).toBeNotNull()
                if (lobbyShot != null && remoteShot != null) {
                    expect(remoteShot.isFullyTransparent()).toBe(false)
                    expect(countDifferingPixelsRemote(lobbyShot, remoteShot)).toBeGreaterThan(0)
                }
            } finally {
                server.close()
                appCtrl.destroy()
            }
        }

        it("integrates with JestElectricRunner (Android) qualifiers, night mode, and native View hierarchy") {
            installRemoteShowcaseExtensions()
            val bridge = roboElectricBridge
            expect(isAndroidRoboElectric).toBe(bridge != null)

            val endpoint = "showcase-ep-robo"
            val appCtrl = launchApp(visualOnWindows = false) {
                RemoteShowcaseApp(RemoteShowcaseHostFragment(endpointName = endpoint))
            }
            val hostFrag = appCtrl.app.rootHostFragment
            val server = hostFrag.ensureLoopbackServerRunning()

            try {
                val client = hostFrag.connectFragment.connectAndPush(
                    RemoteShowcaseServerFactory.createLoopbackConfig(endpoint)
                )
                if (bridge != null) {
                    bridge.setQualifiers("+w412dp-h915dp-port-xxhdpi")
                    bridge.setDisplayMetrics(widthDp = 412, heightDp = 915, densityDpi = 320)
                    bridge.setNightMode(true)
                    expect(appCtrl.app.getResolvedTheme()).toBe(ThemeMode.DARK)

                    bridge.setNightMode(false)
                    expect(appCtrl.app.getResolvedTheme()).toBe(ThemeMode.LIGHT)
                    bridge.idleMainLooper(16L)

                    expect(client.isConnected).toBe(true)
                    expect(bridge.dumpNativeViewTree().isNotEmpty()).toBe(true)
                } else {
                    expect(client.isConnected).toBe(true)
                }
            } finally {
                server.close()
                appCtrl.destroy()
            }
        }
    }
}
