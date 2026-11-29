package com.nexustools.genericui.examples.remoteshowcase

import com.nexustools.genericui.component.action.Button
import com.nexustools.genericui.component.fragment.helper.FragmentHostFragment
import com.nexustools.genericui.component.media.Canvas2D
import com.nexustools.genericui.component.typography.Text
import com.nexustools.genericui.ext.canvas2d.remote.Canvas2DRemoteExtension
import com.nexustools.genericui.ext.remote.RemoteExtension
import com.nexustools.genericui.ext.remote.client.RemoteFragment
import com.nexustools.genericui.ext.svg.Svg
import com.nexustools.genericui.ext.svg.remote.SvgRemoteExtension
import com.nexustools.genericui.tests.JestElectricRunner
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode

@JestSuite
val remoteUiShowcaseSuite: JestSuiteNode = JestElectricRunner.suite(
    suiteName = "Remote GenericUI Showcase JestElectric Suite",
    visualOnWindows = false
) {
    describe("Remote UI Showcase end-to-end FragmentHostFragment handoff") {

        it("connects via RemoteConnectFragment, pushes RemoteFragment, updates native chrome, and renders Canvas2D + Svg vectors") {
            RemoteExtension.install()
            Canvas2DRemoteExtension.install()
            SvgRemoteExtension.install()

            val controller = launchFragment {
                RemoteShowcaseHostFragment(endpointName = "showcase-jest-ep")
            }
            val hostFrag = controller.fragment
            val server = hostFrag.ensureLoopbackServerRunning()

            try {
                val innerHost: FragmentHostFragment = hostFrag.hostFragment
                val client = hostFrag.connectFragment.connectAndPush(
                    RemoteShowcaseServerFactory.createLoopbackConfig("showcase-jest-ep")
                )

                val pushed = innerHost.currentFragment
                expect(pushed is RemoteFragment).toBe(true)
                val remoteFrag = pushed as RemoteFragment
                expect(remoteFrag.remoteClient === client).toBe(true)
                expect(remoteFrag.pageTitle).toBe("Remote Studio — Live Control")
                expect(remoteFrag.getMenuBar() != null).toBe(true)
                expect(remoteFrag.getNavBar() != null).toBe(true)
                val expectsCustomTitleBar = client.capabilities.titleCapabilities.supportsCustomTitleBar ||
                    client.capabilities.titleCapabilities.titleBarRendersAsNavbar
                expect(remoteFrag.getTitleBar() != null).toBe(expectsCustomTitleBar)

                val clientCanvas = client.snapshotComponents().values.filterIsInstance<Canvas2D>().first()
                expect(clientCanvas.getContext().presentFrontBufferRgba().any { it != 0.toByte() }).toBe(true)

                val clientSvg = client.snapshotComponents().values.filterIsInstance<Svg>().first()
                expect(clientSvg.children.size).toBe(1)

                val actionBtn = client.snapshotComponents().values
                    .filterIsInstance<Button>()
                    .first { it.text == "Dispatch Remote Action" }
                actionBtn.onClick?.invoke()
                client.flushPendingUiUpdates()
                pumpMainLooper()

                val statusText = client.snapshotComponents().values
                    .filterIsInstance<Text>()
                    .first { it.text.startsWith("Clicks:") }
                expect(statusText.text.contains("Clicks: 1")).toBe(true)
                expect(clientSvg.children.size).toBe(2)

                innerHost.popBackStack()
                expect(innerHost.currentFragment === hostFrag.connectFragment).toBe(true)
            } finally {
                server.close()
                controller.destroy()
            }
            val activeClient = hostFrag.hostFragment.currentFragment
            expect(activeClient is RemoteFragment).toBe(false)
        }
    }
}
