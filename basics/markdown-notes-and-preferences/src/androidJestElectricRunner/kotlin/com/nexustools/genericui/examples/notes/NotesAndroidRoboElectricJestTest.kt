package com.nexustools.genericui.examples.notes

import android.content.Context
import com.nexustools.genericui.component.system.PreferenceStore
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.tests.JestElectricRunner
import com.nexustools.genericui.tests.android.withRoboElectric
import com.nexustools.knode.codecs.BinaryObjectCodec
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode

/**
 * Android Robolectric host suite verifying real Android `View` hierarchy materialization,
 * night-mode qualifier synchronization, `Bitmap` rendering, and `SharedPreferences`
 * persistence for Markdown Notes & Preferences.
 */
@JestSuite
val notesAndroidRoboElectricSuite: JestSuiteNode = JestElectricRunner.suite(
    suiteName = "Notes Android RoboElectric Suite",
    visualOnWindows = false
) {
    it("verifies Android View tree, SharedPreferences NoteItem persistence, and Bitmap capture") {
        val storeName = "MarkdownNotesAndroidRoboPrefs"
        val store = PreferenceStore(storeName).apply { clear() }
        val controller = launchApp(visualOnWindows = false) { NotesApp(store) }.setup()

        controller.findById("btn-new-note").performClick()
        controller.findById("input-note-title").performTypeText("Android Note")
        controller.findById("input-note-body").performTypeText("# Android\nPersisted in SharedPreferences.")
        controller.findById("check-pin-note").performSetChecked(true)

        withRoboElectric {
            setNightMode(true)
            expect(controller.app.getResolvedTheme()).toBe(ThemeMode.DARK)

            setNightMode(false)
            expect(controller.app.getResolvedTheme()).toBe(ThemeMode.LIGHT)

            val viewTree = dumpViewHierarchy()
            expect(viewTree.isNotBlank()).toBe(true)

            val bitmap = renderActivityBitmap(160, 120)
            expect(bitmap).toBeNotNull()
            expect(bitmap!!.width).toBe(160)
            expect(bitmap.height).toBe(120)

            val prefs = application.getSharedPreferences(storeName, Context.MODE_PRIVATE)
            val rawNote = prefs.getString("note.note-2", null)
            expect(rawNote).toBeNotNull()
            val parsed = NoteItem.fromElementMap(BinaryObjectCodec.jsonToValue(rawNote!!).mapEntries)
            expect(parsed.title).toBe("Android Note")
            expect(parsed.pinned).toBe(true)
        }
    }
}
