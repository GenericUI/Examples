package com.nexustools.genericui.examples.notes

import com.nexustools.genericui.component.system.PreferenceStore
import com.nexustools.genericui.component.typography.MarkdownView
import com.nexustools.genericui.enums.bootstrap.BootstrapSize
import com.nexustools.genericui.enums.bootstrap.BootstrapType
import com.nexustools.genericui.enums.ui.Orientation
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.style.color.RgbaColor
import com.nexustools.genericui.tests.JestElectricRunner
import com.nexustools.knode.codecs.BinaryValue
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode

/**
 * Multiplatform [JestElectricRunner] 7-pillar UI test suite
 * for the Markdown Notes & Preferences example.
 */
@JestSuite
val notesSuite: JestSuiteNode = JestElectricRunner.suite(
    suiteName = "Markdown Notes & Preferences Suite",
    visualOnWindows = false
) {
    describe("Markdown Notes CRUD, Search, SplitPane, Persistence & Visual Verification") {
        it("mounts NotesApp shell, creates notes, edits title and markdown body, and pins notes") {
            val store = PreferenceStore("MarkdownNotesTest_1").apply { clear() }
            val controller = launchApp(visualOnWindows = false) { NotesApp(store) }.setup()

            expect(controller.app.mainWindow.getTitleBar()).toBeNotNull()
            expectNode(controller.findById("badge-note-count")).toHaveText("1 notes")
            expectNode(controller.findById("note-item-note-1")).toExist()
            expectNode(controller.findById("btn-import-md")).toBeVisible()
            expectNode(controller.findById("btn-export-md")).toBeVisible()

            controller.findById("btn-new-note").performClick()
            expectNode(controller.findById("badge-note-count")).toHaveText("2 notes")
            expectNode(controller.findById("note-item-note-2")).toExist()

            controller.findById("input-note-title").performTypeText("Release Checklist")
            controller.findById("input-note-body").performTypeText("# Release v1.0\n- All 10 backends active")

            val preview = controller.findById("markdown-preview").component as MarkdownView
            expect(preview.markdown).toContain("# Release v1.0")
            expectNode(controller.findById("note-item-note-2")).toContainText("Release Checklist")

            controller.findById("check-pin-note").performSetChecked(true)
            expectNode(controller.findById("check-pin-note")).toBeChecked()
            expectNode(controller.findById("note-item-note-2")).toContainText("[Pinned] Release Checklist")
            expectNode(controller.findById("badge-last-change")).toContainText("Pref changed:")

            val fragment = controller.app.notesFragment
            expect(controller.app.getThemeMode()).toBe(ThemeMode.AUTO)
            expect(fragment.newNoteButton.bootstrap.type).toBe(BootstrapType.PRIMARY)
            expect(fragment.newNoteButton.bootstrap.size).toBe(BootstrapSize.SM)
            expect(fragment.newNoteButton.hasClass("btn-primary")).toBe(false)
            expect(fragment.restoreNoteButton.bootstrap.outline).toBe(true)
            expect(fragment.pinNoteCheckBox.style.accentColor).toEqual(RgbaColor.fromHex("#8B5CF6"))
            expect(fragment.hasClass("notes-shell")).toBe(true)
            controller.destroy()

            // Verify standalone Fragment lifecycle pause/resume/re-mount idempotency
            val fragController = launchFragment { NotesFragment(store) }.setup()
            fragController.pause().resume()
            expectNode(fragController.findById("badge-note-count")).toHaveText("2 notes")
            fragController.destroy()
        }

        it("renders MarkdownView headings, lists, code blocks, and links with live updates") {
            val store = PreferenceStore("MarkdownNotesTest_Markdown").apply { clear() }
            val controller = launchApp(visualOnWindows = false) { NotesApp(store) }.setup()

            val richMarkdown = buildString {
                appendLine("# Architecture Spec")
                appendLine("## Components")
                appendLine("- `SplitPane` two-pane host")
                appendLine("- [GenericUI Docs](https://nexustools.io/genericui)")
                appendLine()
                appendLine("```kotlin")
                appendLine("val preview = MarkdownView(markdown)")
                appendLine("```")
            }.trimEnd()

            controller.findById("btn-new-note").performClick()
            controller.findById("input-note-title").performTypeText("Architecture Spec")
            controller.findById("input-note-body").performTypeText(richMarkdown)

            val preview = controller.findById("markdown-preview").component as MarkdownView
            expect(preview.markdown).toContain("# Architecture Spec")
            expect(preview.markdown).toContain("## Components")
            expect(preview.markdown).toContain("- `SplitPane` two-pane host")
            expect(preview.markdown).toContain("[GenericUI Docs](https://nexustools.io/genericui)")
            expect(preview.markdown).toContain("```kotlin")
            expectNode(controller.findById("label-pref-active-key")).toContainText("note.note-2")
        }

        it("filters visible notes live via SearchField across matched, unmatched, and cleared queries") {
            val store = PreferenceStore("MarkdownNotesTest_2").apply { clear() }
            val controller = launchFragment { NotesFragment(store) }.setup()

            controller.findById("btn-new-note").performClick()
            controller.findById("input-note-title").performTypeText("Kotlin Multiplatform Guide")
            controller.findById("input-note-body").performTypeText("Targets Windows, macOS, Linux, Swing, Android, iOS, and Web.")

            controller.findById("btn-new-note").performClick()
            controller.findById("input-note-title").performTypeText("Grocery Shopping List")
            controller.findById("input-note-body").performTypeText("- Coffee beans\n- Oat milk")

            expectNode(controller.findById("badge-note-count")).toHaveText("3 notes")

            controller.findById("input-search").performTypeText("Kotlin")
            expectNode(controller.findById("badge-note-count")).toHaveText("1 notes")
            expectNode(controller.findById("note-item-note-2")).toExist()
            expectNode(controller.findById("note-item-note-3")).not.toExist()

            // Body content search is case-insensitive
            controller.findById("input-search").performTypeText("OAT MILK")
            expectNode(controller.findById("badge-note-count")).toHaveText("1 notes")
            expectNode(controller.findById("note-item-note-3")).toExist()

            // Unmatched query renders empty-state item
            controller.findById("input-search").performTypeText("nonexistent-query-xyz")
            expectNode(controller.findById("badge-note-count")).toHaveText("0 notes")
            expectNode(controller.findById("note-item-empty")).toExist()

            // Clearing search restores all notes
            controller.findById("input-search").performTypeText("")
            expectNode(controller.findById("badge-note-count")).toHaveText("3 notes")
            controller.destroy()
        }

        it("resizes SplitPane divider and sorts pinned notes ahead of unpinned notes") {
            val store = PreferenceStore("MarkdownNotesTest_SplitPane").apply { clear() }
            val controller = launchApp(visualOnWindows = false) { NotesApp(store) }.setup()
            val fragment = controller.app.notesFragment

            expect(fragment.splitPane.orientation).toBe(Orientation.HORIZONTAL)
            expect(fragment.splitPane.dividerPosition).toBeCloseTo(0.35, 2)

            var observedDivider = 0f
            fragment.splitPane.onDividerPositionChanged = { pos -> observedDivider = pos }
            fragment.splitPane.dividerPosition = 0.52f
            expect(fragment.splitPane.dividerPosition).toBeCloseTo(0.52, 2)
            expect(observedDivider.toDouble()).toBeCloseTo(0.52, 2)

            // Create unpinned note-2 and pinned note-3, then verify pinned ordering
            controller.findById("btn-new-note").performClick()
            controller.findById("input-note-title").performTypeText("Alpha Unpinned")
            controller.findById("check-pin-note").performSetChecked(false)

            controller.findById("btn-new-note").performClick()
            controller.findById("input-note-title").performTypeText("Zeta Pinned")
            controller.findById("check-pin-note").performSetChecked(true)

            val orderedIds = fragment.orderedNotes().map { it.id }
            expect(orderedIds.first()).toBe("note-1")
            expect(orderedIds[1]).toBe("note-3")
            expect(orderedIds[2]).toBe("note-2")

            controller.findById("note-item-note-2").performClick()
            expect(fragment.activeNoteId).toBe("note-2")
            expect(fragment.noteTitleInput.value).toBe("Alpha Unpinned")
        }

        it("persists NoteItem objects, triggers PreferenceChangeListener, and recovers from corrupt payloads") {
            val store = PreferenceStore("MarkdownNotesTest_3").apply { clear() }
            val firstSession = launchApp(visualOnWindows = false) { NotesApp(store) }.setup()

            firstSession.findById("btn-new-note").performClick()
            firstSession.findById("input-note-title").performTypeText("Persistent Design Spec")
            firstSession.findById("input-note-body").performTypeText("## Storage\nSaved via BinaryObjectCodec.")
            firstSession.findById("check-pin-note").performSetChecked(true)

            expectNode(firstSession.findById("badge-note-count")).toHaveText("2 notes")
            expect(firstSession.app.notesFragment.preferenceChangeCount).toBeGreaterThan(0)
            expect(firstSession.app.notesFragment.lastChangedKey.isNotEmpty()).toBe(true)

            firstSession.findById("btn-delete-note").performClick()
            expectNode(firstSession.findById("badge-note-count")).toHaveText("1 notes")
            expectNode(firstSession.findById("note-item-note-2")).not.toExist()

            firstSession.findById("btn-restore-note").performClick()
            expectNode(firstSession.findById("badge-note-count")).toHaveText("2 notes")
            expectNode(firstSession.findById("note-item-note-2")).toExist()
            firstSession.destroy()

            val savedNote = store.get("note.note-2", NoteItem::class)
            expect(savedNote).toBeNotNull()
            expect(savedNote!!.title).toBe("Persistent Design Spec")
            expect(savedNote.pinned).toBe(true)

            // Simulate corrupt/missing entry alongside valid entries and ensure graceful reload
            store.putStringList(NoteItem.NOTE_IDS_KEY, listOf("note-1", "note-2", "note-corrupt"))
            store.putString("note.note-corrupt", "{invalid-note-payload")
            store.putValue(
                "note.note-malformed",
                BinaryValue.ofMap(mapOf("id" to BinaryValue.ofString("note-malformed"), "pinned" to BinaryValue.ofBoolean(false)))
            )

            val secondSession = launchApp(visualOnWindows = false) { NotesApp(store) }.setup()
            expectNode(secondSession.findById("badge-note-count")).toHaveText("2 notes")
            expectNode(secondSession.findById("note-item-note-2")).toContainText("[Pinned] Persistent Design Spec")

            secondSession.findById("note-item-note-2").performClick()
            expect(secondSession.app.notesFragment.noteTitleInput.value).toBe("Persistent Design Spec")
            expectNode(secondSession.findById("check-pin-note")).toBeChecked()
        }

        it("adapts across desktop and mobile postures and switches ThemeMode") {
            val store = PreferenceStore("MarkdownNotesTest_Postures").apply { clear() }
            val controller = launchApp(visualOnWindows = false) { NotesApp(store) }.setup()

            configurePlatformDisplay(widthPx = 1280, heightPx = 800, densityDpi = 160, darkMode = false)
            pumpMainLooper(16L)
            expect(controller.app.getThemeMode()).toBe(ThemeMode.LIGHT)
            expectNode(controller.findById("notes-split-pane")).toBeVisible()

            configurePlatformDisplay(widthPx = 800, heightPx = 390, densityDpi = 240, darkMode = true)
            pumpMainLooper(16L)
            expect(controller.app.getThemeMode()).toBe(ThemeMode.DARK)
            expectNode(controller.findById("input-note-title")).toBeVisible()

            configurePlatformDisplay(widthPx = 390, heightPx = 844, densityDpi = 320, darkMode = false)
            pumpMainLooper(16L)
            expectNode(controller.findById("markdown-preview")).toBeVisible()
        }

        it("captures non-blank screenshots with light-vs-dark pixel delta and verifies Android RoboElectric bridge") {
            val store = PreferenceStore("MarkdownNotesTest_Visual").apply { clear() }
            val controller = launchApp(visualOnWindows = false) { NotesApp(store) }.setup()

            configurePlatformDisplay(widthPx = 160, heightPx = 120, densityDpi = 160, darkMode = false)
            pumpMainLooper(32L)
            val lightShot = controller.captureScreenshot(width = 160, height = 120)
            expect(lightShot).toBeNotNull()
            assertNonBlankBuffer(lightShot!!, "Notes LIGHT screenshot")

            configurePlatformDisplay(widthPx = 160, heightPx = 120, densityDpi = 160, darkMode = true)
            pumpMainLooper(32L)
            val darkShot = controller.captureScreenshot(width = 160, height = 120)
            expect(darkShot).toBeNotNull()
            assertNonBlankBuffer(darkShot!!, "Notes DARK screenshot")

            val changedPixels = countChangedPixels(lightShot, darkShot)
            expect(changedPixels).toBeGreaterThan(0)

            if (isAndroidRoboElectric) {
                val bridge = roboElectricBridge
                expect(bridge).toBeNotNull()
                if (bridge != null) {
                    bridge.setQualifiers("+w390dp-h844dp-port")
                    bridge.setNightMode(true)
                    bridge.idleMainLooper(16L)
                    expect(bridge.dumpNativeViewTree().isNotBlank()).toBe(true)
                    bridge.setNightMode(false)
                }
            }
        }
    }
}

private fun assertNonBlankBuffer(buffer: ImageBuffer, label: String) {
    if (buffer.width <= 0 || buffer.height <= 0 || buffer.bytes.size < 4) {
        throw AssertionError("$label: empty screenshot buffer (${buffer.width}x${buffer.height}).")
    }
    val bytes = buffer.bytes
    val r0 = bytes[0]
    val g0 = bytes[1]
    val b0 = bytes[2]
    var variation = false
    var i = 4
    while (i + 2 < bytes.size) {
        if (bytes[i] != r0 || bytes[i + 1] != g0 || bytes[i + 2] != b0) {
            variation = true
            break
        }
        i += 4
    }
    if (!variation) {
        throw AssertionError("$label: expected non-uniform rendered pixels.")
    }
}

private fun countChangedPixels(first: ImageBuffer, second: ImageBuffer): Int {
    val w = minOf(first.width, second.width)
    val h = minOf(first.height, second.height)
    var changed = 0
    for (y in 0 until h) {
        for (x in 0 until w) {
            if (first.getPixel(x, y) != second.getPixel(x, y)) {
                changed++
            }
        }
    }
    return changed
}
