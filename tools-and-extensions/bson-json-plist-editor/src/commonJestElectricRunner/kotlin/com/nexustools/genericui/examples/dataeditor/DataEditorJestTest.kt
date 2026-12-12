package com.nexustools.genericui.examples.dataeditor

import com.nexustools.genericui.component.system.PreferenceStore
import com.nexustools.genericui.enums.bootstrap.BootstrapType
import com.nexustools.genericui.enums.ui.ThemeMode
import com.nexustools.genericui.examples.dataeditor.res.Resource
import com.nexustools.genericui.image.ImageBuffer
import com.nexustools.genericui.style.css.CssCornerRadii
import com.nexustools.genericui.tests.JestElectricRunner
import com.nexustools.knode.codecs.BinaryJson
import com.nexustools.knode.codecs.BinaryPlist
import com.nexustools.knode.codecs.ByteBuffer
import com.nexustools.knode.codecs.ReadableByteBuffer
import com.nexustools.knode.codecs.WritableByteBuffer
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode

private fun countDifferingPixels(a: ImageBuffer, b: ImageBuffer): Int {
    val len = minOf(a.bytes.size, b.bytes.size)
    var diff = 0
    var i = 0
    while (i + 2 < len) {
        if (a.bytes[i] != b.bytes[i] ||
            a.bytes[i + 1] != b.bytes[i + 1] ||
            a.bytes[i + 2] != b.bytes[i + 2]
        ) {
            diff++
        }
        i += 4
    }
    return diff
}

private fun hasNonUniformPixels(buf: ImageBuffer): Boolean {
    if (buf.bytes.size < 8) return false
    val r0 = buf.bytes[0]
    val g0 = buf.bytes[1]
    val b0 = buf.bytes[2]
    var i = 4
    while (i + 2 < buf.bytes.size) {
        if (buf.bytes[i] != r0 || buf.bytes[i + 1] != g0 || buf.bytes[i + 2] != b0) {
            return true
        }
        i += 4
    }
    return false
}

/**
 * Cross-platform 7-pillar [JestElectricRunner] suite for `bson-json-plist-editor`.
 */
@JestSuite
val dataEditorSuite: JestSuiteNode = JestElectricRunner.suite(
    suiteName = "BSON / JSON / Binary Plist LazyGridTree Visual Editor Suite",
    visualOnWindows = false
) {
    describe("Shell, 12 DataTypes, LazyGridTree, 6 Directed Conversions, Errors, Persistence & Visual") {

        it("mounts DataEditorApp with TitleBar, MenuBar actions, styles.scss, and re-mount idempotency") {
            val store = PreferenceStore.open("DataEditor_Shell_1").apply { clear() }
            val firstController = launchApp(visualOnWindows = false) { DataEditorApp(store) }
            val frag = firstController.app.fragment

            expect(firstController.app.hasStyleSheet(Resource.style.styles)).toBe(true)
            expect(firstController.app.getThemeMode()).toBe(ThemeMode.DARK)
            expect(frag.hasClass("data-editor-root")).toBe(true)
            expect(frag.topToolbar.hasClass("editor-toolbar")).toBe(true)
            expect(frag.topToolbar.style.borderRadius).toEqual(CssCornerRadii.px(6))
            expect(firstController.app.mainWindow.getTitleBar()).toBeNotNull()
            expect(firstController.app.mainWindow.getMenuBar()).toBeNotNull()
            expect(frag.openTabs.size).toBe(1)
            expect(frag.activeFormatBadge.text).toBe("JSON")
            expect(frag.activeFormatBadge.bootstrap.type).toBe(BootstrapType.PRIMARY)

            // MenuBar actions create BSON tab and convert format
            firstController.clickMenu("File", "New BinaryJson / BSON Tab (.bson)")
            expect(frag.openTabs.size).toBe(2)
            expect(frag.activeFormatBadge.text).toBe("BSON")

            firstController.clickMenu("Convert", "Convert Active Tab to Binary Plist (.plist)")
            expect(frag.activeFormatBadge.text).toBe("PLIST")
            expect(frag.activeFormatBadge.bootstrap.type).toBe(BootstrapType.SUCCESS)

            firstController.clickMenu("File", "Close Active Tab")
            expect(frag.openTabs.size).toBe(1)
            firstController.destroy()

            val secondController = launchApp(visualOnWindows = false) { DataEditorApp(store) }
            expect(secondController.app.fragment.openTabs.size).toBe(1)
            expect(secondController.app.fragment.activeFormatBadge.text).toBe("JSON")
            secondController.destroy()
            store.clear()
        }

        it("supports all 12 DataNodeValueTypes and LazyGridTree expand, collapse, filter, and inline editing") {
            val store = PreferenceStore.open("DataEditor_Types_2").apply { clear() }
            val controller = launchFragment { DataEditorFragment(store) }
            val frag = controller.fragment

            val tab = frag.createNewEmptyTab(DataFormat.JSON, customTitle = "all-types.json")

            // Populate all 12 core DataNodeValueType variants (plus BYTES)
            val bytePath = frag.addLeafToBranchInActiveTab("root", "byteVal", DataNodeValueType.BYTE, "42")!!
            val shortPath = frag.addLeafToBranchInActiveTab("root", "shortVal", DataNodeValueType.SHORT, "1024")!!
            val intPath = frag.addLeafToBranchInActiveTab("root", "intVal", DataNodeValueType.INT, "65536")!!
            val longPath = frag.addLeafToBranchInActiveTab("root", "longVal", DataNodeValueType.LONG, "9000000000")!!
            val floatPath = frag.addLeafToBranchInActiveTab("root", "floatVal", DataNodeValueType.FLOAT, "3.25")!!
            val doublePath = frag.addLeafToBranchInActiveTab("root", "doubleVal", DataNodeValueType.DOUBLE, "2.718281828")!!
            val boolPath = frag.addLeafToBranchInActiveTab("root", "boolVal", DataNodeValueType.BOOLEAN, "true")!!
            val nullPath = frag.addLeafToBranchInActiveTab("root", "nullVal", DataNodeValueType.NULL, "null")!!
            val strPath = frag.addLeafToBranchInActiveTab("root", "strVal", DataNodeValueType.STRING, "hello")!!
            val objPath = frag.addBranchToBranchInActiveTab("root", "objContainer", DataNodeValueType.OBJECT)!!
            val mapPath = frag.addBranchToBranchInActiveTab("root", "mapContainer", DataNodeValueType.MAP)!!
            val arrPath = frag.addBranchToBranchInActiveTab("root", "arrContainer", DataNodeValueType.ARRAY)!!
            frag.addLeafToBranchInActiveTab(mapPath, "entryKey", DataNodeValueType.STRING, "entryValue")
            frag.addLeafToBranchInActiveTab(arrPath, "", DataNodeValueType.STRING, "firstElement")
            frag.addLeafToBranchInActiveTab(arrPath, "", DataNodeValueType.STRING, "secondElement")

            expect(tab.rootNode.findByPath(bytePath)?.valueType).toBe(DataNodeValueType.BYTE)
            expect(tab.rootNode.findByPath(shortPath)?.valueType).toBe(DataNodeValueType.SHORT)
            expect(tab.rootNode.findByPath(intPath)?.valueType).toBe(DataNodeValueType.INT)
            expect(tab.rootNode.findByPath(longPath)?.valueType).toBe(DataNodeValueType.LONG)
            expect(tab.rootNode.findByPath(floatPath)?.valueType).toBe(DataNodeValueType.FLOAT)
            expect(tab.rootNode.findByPath(doublePath)?.valueType).toBe(DataNodeValueType.DOUBLE)
            expect(tab.rootNode.findByPath(boolPath)?.valueType).toBe(DataNodeValueType.BOOLEAN)
            expect(tab.rootNode.findByPath(nullPath)?.valueType).toBe(DataNodeValueType.NULL)
            expect(tab.rootNode.findByPath(strPath)?.valueType).toBe(DataNodeValueType.STRING)
            expect(tab.rootNode.findByPath(objPath)?.valueType).toBe(DataNodeValueType.OBJECT)
            expect(tab.rootNode.findByPath(mapPath)?.valueType).toBe(DataNodeValueType.MAP)
            expect(tab.rootNode.findByPath(arrPath)?.valueType).toBe(DataNodeValueType.ARRAY)

            // LazyGridTree expand/collapse & filtering
            val expandedVisibleCount = frag.documentGridTree.visibleRowCount
            expect(frag.documentGridTree.columns).toBe(4)
            expect(expandedVisibleCount).toBeGreaterThan(10)

            frag.collapseAllButton.triggerClick()
            val collapsedCount = frag.documentGridTree.visibleRowCount
            expect(collapsedCount).toBeLessThan(expandedVisibleCount)

            frag.expandAllButton.triggerClick()
            expect(frag.documentGridTree.visibleRowCount).toBe(expandedVisibleCount)

            frag.treeFilterField.value = "entryKey"
            frag.treeFilterField.onValueChanged?.invoke("entryKey")
            expect(frag.documentGridTree.visibleRowCount).toBeLessThan(expandedVisibleCount)
            frag.clearFilterButton.triggerClick()
            expect(frag.documentGridTree.visibleRowCount).toBe(expandedVisibleCount)

            // Inline LazyGridTree cell editing, type change, duplicate, reorder, and delete
            expect(frag.rowKeyFieldsByPath[strPath]).toBeNotNull()
            expect(frag.rowValueFieldsByPath[strPath]?.value).toBe("hello")
            expect(frag.rowBoolCheckBoxesByPath[boolPath]?.isChecked).toBe(true)
            expect(frag.rowTypeSelectsByPath[intPath]?.selectedValue).toBe(DataNodeValueType.INT.name)

            expect(frag.updateLeafValueInActiveTab(strPath, "updated")).toBe(true)
            expect(frag.renameNodeInActiveTab(strPath, "greeting")).toBe("root.greeting")
            expect(frag.changeNodeTypeInActiveTab(intPath, DataNodeValueType.DOUBLE)).toBe(true)
            expect(tab.rootNode.findByPath(intPath)?.valueType).toBe(DataNodeValueType.DOUBLE)

            // Reorder array items & duplicate/delete
            expect(frag.moveNodeDownInActiveTab("root.arrContainer[0]")).toBe("root.arrContainer[1]")
            expect(tab.rootNode.findByPath("root.arrContainer[0]")?.primitiveText).toBe("secondElement")
            expect(tab.rootNode.findByPath("root.arrContainer[1]")?.primitiveText).toBe("firstElement")

            val dupPath = frag.duplicateNodeInActiveTab("root.greeting")
            expect(dupPath).toBe("root.greeting_copy")
            expect(frag.deleteNodeInActiveTab("root.greeting_copy")).toBe(true)

            controller.destroy()
            store.clear()
        }

        it("performs lossless round-trips across all 6 directed conversions (JSON <-> BSON <-> bplist00) with binary headers") {
            val store = PreferenceStore.open("DataEditor_Codecs_3").apply { clear() }
            val controller = launchFragment { DataEditorFragment(store) }
            val frag = controller.fragment

            val sourceTab = frag.loadSamplePreset("game", DataFormat.JSON)
            val canonicalCompactJson = sourceTab.toJsonString(pretty = false)

            // 1. JSON -> BSON (BinaryJson 0x0B OBJECT tag header)
            val jsonElement = DataDocumentCodec.parseJsonString(canonicalCompactJson)
            val bsonBytesFromJson = DataDocumentCodec.encodeToBytes(jsonElement, DataFormat.BINARY_JSON_BSON)
            expect(bsonBytesFromJson.isNotEmpty()).toBe(true)
            expect(bsonBytesFromJson[0]).toBe(BinaryJson.TYPE_OBJECT)
            expect(DataDocumentCodec.detectFormat("game.bson", bsonBytesFromJson)).toBe(DataFormat.BINARY_JSON_BSON)

            // 2. BSON -> JSON
            val (fmtFromBson, elemFromBson) = DataDocumentCodec.decodeFromBytes(bsonBytesFromJson, fileNameHint = "game.bson")
            expect(fmtFromBson).toBe(DataFormat.BINARY_JSON_BSON)
            val jsonFromBson = DataDocumentCodec.formatCompactJson(elemFromBson)
            expect(DataDocumentCodec.formatCompactJson(DataDocumentCodec.parseJsonString(jsonFromBson)))
                .toBe(canonicalCompactJson)

            // 3. JSON -> bplist00 (Apple BinaryPlist "bplist00" magic header)
            val plistBytesFromJson = DataDocumentCodec.encodeToBytes(jsonElement, DataFormat.BINARY_PLIST)
            expect(BinaryPlist.isBinaryPlist(plistBytesFromJson)).toBe(true)
            val plistHeader = plistBytesFromJson.copyOfRange(0, 8).decodeToString()
            expect(plistHeader).toBe("bplist00")
            expect(DataDocumentCodec.detectFormat("game.plist", plistBytesFromJson)).toBe(DataFormat.BINARY_PLIST)

            // 4. bplist00 -> JSON
            val (fmtFromPlist, elemFromPlist) = DataDocumentCodec.decodeFromBytes(plistBytesFromJson, fileNameHint = "game.plist")
            expect(fmtFromPlist).toBe(DataFormat.BINARY_PLIST)
            expect(DataDocumentCodec.formatCompactJson(elemFromPlist)).toBe(canonicalCompactJson)

            // 5. BSON -> bplist00
            val plistFromBson = DataDocumentCodec.encodeBinaryPlist(elemFromBson)
            expect(BinaryPlist.isBinaryPlist(plistFromBson)).toBe(true)
            val decodedPlistFromBson = DataDocumentCodec.decodeBinaryPlist(plistFromBson)
            expect(DataDocumentCodec.formatCompactJson(decodedPlistFromBson)).toBe(canonicalCompactJson)

            // 6. bplist00 -> BSON (and WritableByteBuffer / ReadableByteBuffer streaming)
            val bsonFromPlistBuffer = DataDocumentCodec.encodeBinaryJsonToBuffer(elemFromPlist, WritableByteBuffer(128))
            expect(bsonFromPlistBuffer.remaining).toBeGreaterThan(0)
            val decodedBsonFromPlist = DataDocumentCodec.decodeBinaryJson(ReadableByteBuffer(bsonFromPlistBuffer))
            expect(DataDocumentCodec.formatCompactJson(decodedBsonFromPlist)).toBe(canonicalCompactJson)

            // Standard little-endian BSON header decoding (`docLen=22`, `"hello": "world"`)
            val leBson = byteArrayOf(
                0x16, 0x00, 0x00, 0x00,
                0x02,
                'h'.code.toByte(), 'e'.code.toByte(), 'l'.code.toByte(), 'l'.code.toByte(), 'o'.code.toByte(), 0x00,
                0x06, 0x00, 0x00, 0x00,
                'w'.code.toByte(), 'o'.code.toByte(), 'r'.code.toByte(), 'l'.code.toByte(), 'd'.code.toByte(), 0x00,
                0x00
            )
            expect(DataDocumentCodec.detectFormat("raw.bson", leBson)).toBe(DataFormat.BINARY_JSON_BSON)
            val decodedLeBson = DataDocumentCodec.decodeBinaryJson(leBson)
            expect(decodedLeBson["hello"]?.asString()).toBe("world")

            // Live UI size comparison telemetry updates on format conversion
            frag.convertActiveTabFormat(DataFormat.BINARY_PLIST)
            expect(frag.sizeComparisonSummaryLabel.text).toContain("BinaryPlist (bplist00):")
            expect(frag.plistSizeBar.label).toContain("BinaryPlist (bplist00):")
            expect(ByteBuffer.fromString("{\"ok\":true}", "utf8").toString("utf8")).toBe("{\"ok\":true}")

            controller.destroy()
            store.clear()
        }

        it("manages multi-tab lifecycle and handles malformed JSON, BSON, and bplist00 inputs without crashing") {
            val store = PreferenceStore.open("DataEditor_TabsAndErrors_4").apply { clear() }
            val controller = launchFragment { DataEditorFragment(store) }
            val frag = controller.fragment

            val initialTabId = frag.openTabs.first().tabId
            val bsonTab = frag.loadSamplePreset("manifest", DataFormat.BINARY_JSON_BSON)
            val plistTab = frag.createNewEmptyTab(DataFormat.BINARY_PLIST, customTitle = "settings.plist")
            expect(frag.openTabs.size).toBe(3)
            expect(frag.activeTabId).toBe(plistTab.tabId)

            expect(frag.selectTab(bsonTab.tabId)).toBe(true)
            expect(frag.activeFormatBadge.text).toBe("BSON")

            // Malformed JSON strings fail gracefully and populate status / lastJsonError
            expect(frag.loadJsonStringIntoNewTab("{unclosed")).toBeNull()
            expect(frag.statusMessageLabel.text).toContain("Invalid JSON string")
            expect(frag.loadJsonStringIntoActiveTab("{\"broken\": [1, 2")).toBe(false)
            expect(bsonTab.lastJsonError).toBeNotNull()
            expect { DataDocumentCodec.parseJsonString("   ") }.toThrow()

            // Malformed BinaryPlist bytes fail gracefully without altering active tabs
            val corruptPlistBytes = byteArrayOf(0x62, 0x70, 0x6C, 0x69, 0x73, 0x74, 0x00, 0x00)
            expect(frag.openBytesInNewTab(corruptPlistBytes, "corrupt.plist", DataFormat.BINARY_PLIST)).toBeNull()
            expect(frag.statusMessageLabel.text).toContain("Failed to load 'corrupt.plist'")

            // Closing all tabs automatically provisions a fresh JSON tab
            expect(frag.closeTabById(plistTab.tabId)).toBe(true)
            expect(frag.closeTabById(bsonTab.tabId)).toBe(true)
            expect(frag.closeTabById(initialTabId)).toBe(true)
            expect(frag.openTabs.size).toBe(1)
            expect(frag.activeFormatBadge.text).toBe("JSON")

            controller.destroy()
            store.clear()
        }

        it("persists and restores DataEditorPreferences across restarts via PreferenceStore") {
            val storeName = "DataEditor_Prefs_5"
            val store = PreferenceStore.open(storeName).apply { clear() }

            val prefs = DataEditorPreferences(
                prettyPrintIndent = 4,
                showTypeBadges = true,
                showByteSizeMetrics = false,
                recentFileNames = listOf("profile.json", "manifest.bson")
            ).withRecentFile("save.plist").withRecentFile("profile.json")
            DataEditorPreferences.saveTo(store, prefs)

            val reloadedStore = PreferenceStore.open(storeName)
            val loaded = DataEditorPreferences.loadFrom(reloadedStore)
            expect(loaded.prettyPrintIndent).toBe(4)
            expect(loaded.showByteSizeMetrics).toBe(false)
            expect(loaded.recentFileNames).toEqual(listOf("profile.json", "save.plist", "manifest.bson"))

            val controller = launchFragment { DataEditorFragment(reloadedStore) }
            val exportedPretty = controller.fragment.provideActiveTabJsonString(pretty = true)
            expect(exportedPretty).toContain("\n    \"")
            controller.destroy()
            reloadedStore.clear()
        }

        it("switches themes, responsive postures, compact 160x120 visual diffs, and JestElectricRunner (Android)") {
            val store = PreferenceStore.open("DataEditor_Visual_6").apply { clear() }
            val controller = launchApp(visualOnWindows = false) { DataEditorApp(store) }
            val app = controller.app

            configurePlatformDisplay(widthPx = 1280, heightPx = 800, densityDpi = 160, darkMode = true)
            expect(app.getThemeMode()).toBe(ThemeMode.DARK)
            val darkShot = controller.captureScreenshot(width = 160, height = 120)
            expect(darkShot).toBeNotNull()
            expect(hasNonUniformPixels(darkShot!!)).toBe(true)

            configurePlatformDisplay(widthPx = 390, heightPx = 844, densityDpi = 420, darkMode = false)
            expect(app.getThemeMode()).toBe(ThemeMode.LIGHT)
            val lightShot = controller.captureScreenshot(width = 160, height = 120)
            expect(lightShot).toBeNotNull()
            expect(countDifferingPixels(darkShot, lightShot!!)).toBeGreaterThan(500)

            configurePlatformDisplay(widthPx = 844, heightPx = 390, densityDpi = 420, darkMode = null)
            app.setThemeMode(ThemeMode.AUTO)
            expect(app.getThemeMode()).toBe(ThemeMode.AUTO)

            if (isAndroidRoboElectric) {
                val bridge = roboElectricBridge!!
                bridge.setQualifiers("w390dp-h844dp-port-night")
                bridge.setNightMode(true)
                bridge.setDisplayMetrics(390, 844, 420)
                bridge.idleMainLooper(32L)
                expect(bridge.dumpNativeViewTree().isNotBlank()).toBe(true)
            }

            controller.destroy()
            store.clear()
        }
    }
}
