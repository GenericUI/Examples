package com.nexustools.genericui.examples.pad

import com.nexustools.genericui.component.fragment.AppApplication
import com.nexustools.genericui.component.shell.CheckMenuItem
import com.nexustools.genericui.component.shell.FragmentApplication
import com.nexustools.genericui.component.system.PreferenceStore
import com.nexustools.genericui.core.GenericUI
import com.nexustools.genericui.examples.pad.res.GeneratedResourceRegistry
import com.nexustools.genericui.examples.pad.res.Resource
import com.nexustools.genericui.geometry.Size
import com.nexustools.genericui.window.TitleBar

/**
 * Multiplatform [FragmentApplication] entry point for `GenericUIPad`.
 */
@AppApplication
class GenericUIPadApp(
    val padFragment: GenericUIPadFragment = GenericUIPadFragment()
) : FragmentApplication(
    initialFragment = padFragment,
    title = "CharG - Notepad",
    initialThemeColor = "#38BDF8"
) {

    constructor(preferenceStore: PreferenceStore) : this(GenericUIPadFragment(preferenceStore))

    val fragment: GenericUIPadFragment
        get() = padFragment

    val wordWrapMenuItem: CheckMenuItem
        get() = padFragment.wordWrapMenuItem

    val spellCheckMenuItem: CheckMenuItem
        get() = padFragment.spellCheckMenuItem

    val markdownModeMenuItem: CheckMenuItem
        get() = padFragment.markdownModeMenuItem

    val showStatusBarMenuItem: CheckMenuItem
        get() = padFragment.showStatusBarMenuItem

    init {
        GeneratedResourceRegistry.ensureInitialized()
        setThemeMode(GeneratedResourceRegistry.DEFAULT_THEME_MODE)
        addStyleSheet(Resource.style.styles)

        if (GenericUI.activeFactory?.backendTarget?.isMobile != true) {
            setDefaultMainWindowGeometry(1180, 760)
            mainWindow.setWindowSize(Size(1180, 760))
        }

        val titleBar = TitleBar(
            embedMenuBar = true,
            showWindowTitle = false,
            showWindowIcon = false,
            customTitleBar = true,
            iconPath = "src/commonMain/resources/icon.svg"
        )
        padFragment.onExitRequested = {
            exit(0)
        }
        padFragment.syncMenuCheckStates()

        padFragment.setTitleBar(titleBar)
        mainWindow.setTitleBar(titleBar)
        mainWindow.setMenuBar(padFragment.notepadMenuBar)
    }

    /**
     * Synchronizes checkable [com.nexustools.genericui.component.shell.MenuBar] items with
     * [padFragment]'s live session and active document state.
     */
    fun syncMenuCheckStates() = padFragment.syncMenuCheckStates()
}
