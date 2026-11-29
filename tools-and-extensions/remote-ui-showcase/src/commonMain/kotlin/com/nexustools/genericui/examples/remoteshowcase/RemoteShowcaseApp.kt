package com.nexustools.genericui.examples.remoteshowcase

import com.nexustools.genericui.component.fragment.AppApplication
import com.nexustools.genericui.component.shell.FragmentApplication
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.examples.remoteshowcase.res.Resource
import com.nexustools.genericui.ext.canvas2d.remote.Canvas2DRemoteExtension
import com.nexustools.genericui.ext.canvas3d.remote.Canvas3DRemoteExtension
import com.nexustools.genericui.ext.media.remote.MediaRemoteExtension
import com.nexustools.genericui.ext.remote.RemoteExtension
import com.nexustools.genericui.ext.svg.remote.SvgRemoteExtension

/**
 * Multiplatform [FragmentApplication] entry point for `remote-ui-showcase`.
 */
@AppApplication
class RemoteShowcaseApp(
    val rootHostFragment: RemoteShowcaseHostFragment = RemoteShowcaseHostFragment()
) : FragmentApplication(
    initialFragment = rootHostFragment,
    title = "GenericUI — Remote UI Showcase",
    initialThemeColor = "#0EA5E9"
) {
    init {
        RemoteExtension.install()
        Canvas2DRemoteExtension.install()
        Canvas3DRemoteExtension.install()
        SvgRemoteExtension.install()
        MediaRemoteExtension.install()
        setThemeMode(ThemeMode.AUTO)
        addStyleSheet(Resource.style.styles)
    }
}
