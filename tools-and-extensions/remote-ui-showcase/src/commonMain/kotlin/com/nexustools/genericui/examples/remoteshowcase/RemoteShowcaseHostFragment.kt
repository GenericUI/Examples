package com.nexustools.genericui.examples.remoteshowcase

import com.nexustools.genericui.component.fragment.Fragment
import com.nexustools.genericui.component.fragment.FragmentBundle
import com.nexustools.genericui.component.fragment.MainAppFragment
import com.nexustools.genericui.component.fragment.helper.FragmentHostFragment
import com.nexustools.genericui.enums.css.CssUnit
import com.nexustools.genericui.enums.system.AppTarget
import com.nexustools.genericui.ext.remote.client.RemoteConnectFragment
import com.nexustools.genericui.ext.remote.server.RemoteUiServer
import com.nexustools.genericui.style.css.CssLength

/**
 * Root showcase host wrapping a [FragmentHostFragment] with an initial [RemoteConnectFragment].
 * Selecting connect or Quick Local Loopback pushes [com.nexustools.genericui.ext.remote.client.RemoteFragment]
 * onto [hostFragment], taking over native window chrome seamlessly via standard [Fragment] lifecycle.
 */
@MainAppFragment(targets = [AppTarget.COMMON], label = "Remote GenericUI Showcase")
class RemoteShowcaseHostFragment(
    private val endpointName: String = "showcase-loopback"
) : Fragment() {
    constructor() : this("showcase-loopback")

    val hostFragment: FragmentHostFragment = FragmentHostFragment(appTitle = "Remote UI Showcase")
    private var embeddedServer: RemoteUiServer? = null

    val connectFragment: RemoteConnectFragment = RemoteConnectFragment(
        initialConfig = RemoteShowcaseServerFactory.createLoopbackConfig(endpointName),
        titleText = "Remote GenericUI Showcase Lobby",
        onQuickLoopbackRequested = {
            RemoteShowcaseServerFactory.createLoopbackConfig(endpointName)
        }
    )

    init {
        style.width = CssLength(100f, CssUnit.PERCENT)
        style.height = CssLength(100f, CssUnit.PERCENT)
        style.flexGrow = 1f
        addChild(hostFragment)
    }

    suspend fun ensureLoopbackServerRunning(): RemoteUiServer {
        val existing = embeddedServer
        if (existing != null && existing.isListening) return existing
        return RemoteShowcaseServerFactory.startInMemoryServer(endpointName).start().also {
            embeddedServer = it
        }
    }

    override fun onCreate(savedState: FragmentBundle?) {
        super.onCreate(savedState)
        hostFragment.setRootFragment(connectFragment)
    }

    override fun onDestroy() {
        embeddedServer?.close()
        embeddedServer = null
        super.onDestroy()
    }
}
