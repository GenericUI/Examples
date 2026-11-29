package com.nexustools.genericui.examples.remoteshowcase

import com.nexustools.genericui.component.action.Button
import com.nexustools.genericui.component.form.CheckBox
import com.nexustools.genericui.component.form.TextField
import com.nexustools.genericui.component.fragment.Fragment
import com.nexustools.genericui.component.layout.HStack
import com.nexustools.genericui.component.layout.VStack
import com.nexustools.genericui.component.media.Canvas2D
import com.nexustools.genericui.component.navigation.Navbar
import com.nexustools.genericui.component.shell.Menu
import com.nexustools.genericui.component.shell.MenuBar
import com.nexustools.genericui.component.shell.MenuItem
import com.nexustools.genericui.component.typography.Text
import com.nexustools.genericui.enums.bootstrap.BootstrapType
import com.nexustools.genericui.enums.bootstrap.SpacingScale
import com.nexustools.genericui.ext.remote.protocol.RemoteTransportKind
import com.nexustools.genericui.ext.remote.server.RemoteUiServer
import com.nexustools.genericui.ext.remote.transport.RemoteConnectConfig
import com.nexustools.genericui.ext.remote.transport.RemoteServerConfig
import com.nexustools.genericui.ext.svg.Svg
import com.nexustools.genericui.ext.svg.SvgCircle
import com.nexustools.genericui.ext.svg.SvgPaint
import com.nexustools.genericui.ext.svg.SvgRect
import com.nexustools.genericui.ext.svg.SvgViewBox
import com.nexustools.genericui.enums.css.CssUnit
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.style.css.CssLength
import com.nexustools.genericui.window.TitleBar

/**
 * Factory creating an embedded [RemoteUiServer] hosting a live multi-chrome GenericUI remote
 * workspace (native `TitleBar`, `MenuBar`, `Navbar`, interactive controls, vector `Canvas2D`
 * telemetry chart, and live `Svg` schematic).
 */
object RemoteShowcaseServerFactory {

    fun createLoopbackConfig(endpointName: String = "showcase-loopback"): RemoteConnectConfig =
        RemoteConnectConfig(
            transport = RemoteTransportKind.IN_MEMORY,
            inMemoryEndpointName = endpointName,
            clientName = "Showcase Local Client"
        )

    fun startInMemoryServer(
        endpointName: String = "showcase-loopback"
    ): RemoteUiServer = RemoteUiServer(
        config = RemoteServerConfig(
            transport = RemoteTransportKind.IN_MEMORY,
            inMemoryEndpointName = endpointName,
            serverName = "Remote Showcase Studio"
        )
    ) {
        buildRemoteWorkspaceFragment()
    }

    fun startTcpServer(port: Int = 0): RemoteUiServer = RemoteUiServer(
        config = RemoteServerConfig(
            transport = RemoteTransportKind.TCP,
            host = "127.0.0.1",
            port = port,
            serverName = "Remote Showcase Studio (TCP)"
        )
    ) {
        buildRemoteWorkspaceFragment()
    }

    fun buildRemoteWorkspaceFragment(): Fragment = object : Fragment() {
        private var clickCounter = 0
        private val canvas2d = Canvas2D(width = 360, height = 140)

        private fun redrawVectorChart() {
            val ctx = canvas2d.getContext()
            ctx.setFillColor(RgbaColor(15, 23, 42))
            ctx.fillRect(0f, 0f, 360f, 140f)
            ctx.setFillColor(RgbaColor(56, 189, 248))
            val barWidth = (40f + (clickCounter * 28f)).coerceAtMost(320f)
            ctx.fillRect(20f, 44f, barWidth, 38f)
            ctx.setFillColor(RgbaColor(248, 250, 252))
            ctx.fillText("Remote Vector Pulse: $clickCounter", 20f, 28f, null)
            ctx.swapBuffers()
        }

        init {
            pageTitle = "Remote Studio — Live Control"

            val statusLabel = Text("Clicks: 0 | Live Input: ready", paragraph = true)
            val svgDiagram = Svg(
                viewBox = SvgViewBox(0f, 0f, 360f, 100f),
                svgWidth = 360f,
                svgHeight = 100f
            ).apply {
                addChild(SvgRect(x = 8f, y = 12f, width = 96f, height = 76f).apply {
                    fill = SvgPaint.SolidColor(RgbaColor(14, 165, 233))
                })
            }

            fun updateStatus(note: String) {
                statusLabel.text = "Clicks: $clickCounter | Live Input: $note"
            }

            val tb = TitleBar(showWindowTitle = true).apply {
                addLeading(Button("Ping Server", type = BootstrapType.INFO).apply {
                    setOnClick {
                        clickCounter++
                        updateStatus("titlebar-ping")
                        redrawVectorChart()
                    }
                })
                addCenter(Text("Remote Native Chrome"))
            }
            setTitleBar(tb)

            val mb = MenuBar().apply {
                addMenu(Menu("Session").apply {
                    addItem(MenuItem("Reset Telemetry") {
                        clickCounter = 0
                        updateStatus("reset")
                        redrawVectorChart()
                    })
                    addItem(MenuItem("Add SVG Node") {
                        val cx = 130f + (svgDiagram.children.size * 34f)
                        svgDiagram.addChild(SvgCircle(cx = cx, cy = 50f, r = 16f).apply {
                            fill = SvgPaint.SolidColor(RgbaColor(16, 185, 129))
                        })
                    })
                })
            }
            setMenuBar(mb)
            setNavBar(Navbar(brandTitle = "Remote Studio"))

            val root = VStack(gap = SpacingScale.S3).apply {
                addClass("remote-showcase-root")
                style.width = CssLength(100f, CssUnit.PERCENT)
            }

            val input = TextField(value = "", placeholder = "Type synced text...", label = "Synced Server Field").apply {
                onValueChanged = { next ->
                    updateStatus(next)
                }
            }
            val liveCheck = CheckBox("Streaming Telemetry Active", checked = true).apply {
                onCheckedChanged = { checked ->
                    updateStatus(if (checked) "telemetry-on" else "telemetry-paused")
                }
            }
            val actionBtn = Button("Dispatch Remote Action", type = BootstrapType.PRIMARY).apply {
                setOnClick {
                    clickCounter++
                    updateStatus("button-action")
                    redrawVectorChart()
                    svgDiagram.addChild(SvgCircle(cx = 130f + clickCounter * 28f, cy = 50f, r = 14f).apply {
                        fill = SvgPaint.SolidColor(RgbaColor(245, 158, 11))
                    })
                }
            }

            root.addChild(Text("Connected to Remote GenericUI Session", paragraph = true))
            root.addChild(statusLabel)
            root.addChild(input)
            root.addChild(liveCheck)
            root.addChild(HStack(gap = SpacingScale.S2).apply {
                addChild(actionBtn)
            })
            root.addChild(canvas2d)
            root.addChild(svgDiagram)

            addChild(root)
        }

        override fun onStart() {
            super.onStart()
            redrawVectorChart()
        }
    }
}
