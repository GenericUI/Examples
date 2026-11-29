package com.nexustools.genericui.examples.dataeditor

import com.nexustools.genericui.component.system.PreferenceStore
import com.nexustools.knode.codecs.ByteBuffer
import com.nexustools.knode.codecs.ReadableByteBuffer
import com.nexustools.knode.codecs.WritableByteBuffer
import com.nexustools.knode.codecs.BinaryJson
import com.nexustools.knode.codecs.BinaryPlist
import com.nexustools.knode.jest.dsl.JestSuite
import com.nexustools.knode.jest.dsl.JestSuiteNode
import com.nexustools.knode.jest.dsl.jestSuite

@JestSuite
val dataEditorExampleSuite: JestSuiteNode = jestSuite("DataEditorExampleTest") {

    test("testLazyGridTreeInlineLeafAndBranchEditingAndReordering") {
    val fragment = DataEditorFragment(PreferenceStore.open("DataEditorExampleTest_1"))

    val inputJson = """
        {
          "project": "GenericUI",
          "backendsCount": 8,
          "visualOnly": true,
          "formats": ["json", "bson", "plist"],
          "metadata": {
            "author": "NexusTools",
            "rating": 4.95
          }
        }
    """.trimIndent()

    val tab = fragment.loadJsonStringIntoNewTab(
        jsonText = inputJson,
        title = "config.json",
        format = DataFormat.JSON
    )
    expect(tab).toBeNotNull(); if (tab == null) throw AssertionError("Expected tab to be non-null")
    expect(tab.format).toEqual(DataFormat.JSON)

    // Verify LazyGridTree has 4 columns and flattened rows populated
    expect(fragment.documentGridTree.columns).toEqual(4)
    expect(fragment.documentGridTree.visibleRowCount > 0).toBe(true)

    // 1. Edit leaf value inline via LazyGridTree row controls ("root.metadata.author")
    val authorValField = fragment.rowValueFieldsByPath["root.metadata.author"]
    expect(authorValField).toBeNotNull(); if (authorValField == null) throw AssertionError("Expected authorValField to be non-null")
    expect(authorValField.value).toEqual("NexusTools")
    expect(fragment.updateLeafValueInActiveTab("root.metadata.author", "NexusTools Studio")).toBe(true)
    expect(tab.isDirty).toBe(true)

    // 2. Rename leaf key inline via LazyGridTree ("root.metadata.author" -> "root.metadata.creator")
    val renamedLeafPath = fragment.renameNodeInActiveTab("root.metadata.author", "creator")
    expect(renamedLeafPath).toEqual("root.metadata.creator")
    expect(tab.rootNode.findByPath("root.metadata.creator")?.primitiveText).toEqual("NexusTools Studio")

    // 3. Move leaf down and up within its parent branch ("root.metadata")
    expect(tab.rootNode.canMoveDownByPath("root.metadata.creator")).toBe(true)
    val movedDownPath = fragment.moveNodeDownInActiveTab("root.metadata.creator")
    expect(movedDownPath).toEqual("root.metadata.creator")
    expect(tab.rootNode.siblingIndexOfPath("root.metadata.creator")).toEqual(1)

    val moveUpBtn = fragment.rowMoveUpButtonsByPath["root.metadata.creator"]
    expect(moveUpBtn).toBeNotNull(); if (moveUpBtn == null) throw AssertionError("Expected moveUpBtn to be non-null")
    moveUpBtn!!.onClick?.invoke()
    expect(tab.rootNode.siblingIndexOfPath("root.metadata.creator")).toEqual(0)

    // 4. Add a new leaf to branch "root.metadata" using the branch's "+ Leaf" button
    val addLeafBtn = fragment.rowAddLeafButtonsByPath["root.metadata"]
    expect(addLeafBtn).toBeNotNull(); if (addLeafBtn == null) throw AssertionError("Expected addLeafBtn to be non-null")
    val addedLeafPath = fragment.addLeafToBranchInActiveTab(
        branchPath = "root.metadata",
        key = "releaseYear",
        type = DataNodeValueType.INT,
        value = "2026"
    )
    expect(addedLeafPath).toEqual("root.metadata.releaseYear")

    // 5. Add a nested branch to "root.metadata" and rename its key
    val addedBranchPath = fragment.addBranchToBranchInActiveTab(
        branchPath = "root.metadata",
        key = "links",
        branchType = DataNodeValueType.OBJECT
    )
    expect(addedBranchPath).toEqual("root.metadata.links")
    val renamedBranchPath = fragment.renameNodeInActiveTab("root.metadata.links", "urls")
    expect(renamedBranchPath).toEqual("root.metadata.urls")
    expect(tab.rootNode.findByPath("root.metadata.urls")).toBeNotNull()

    // 6. Move branch "root.metadata" up inside "root"
    val indexBeforeMove = tab.rootNode.siblingIndexOfPath("root.metadata")
    expect(indexBeforeMove > 0).toBe(true)
    fragment.moveNodeUpInActiveTab("root.metadata")
    expect(tab.rootNode.siblingIndexOfPath("root.metadata")).toEqual(indexBeforeMove - 1)

    // 7. Reorder array elements inside "root.formats" (move "json" [0] down to [1])
    expect(tab.rootNode.findByPath("root.formats[0]")?.primitiveText).toEqual("json")
    expect(tab.rootNode.findByPath("root.formats[1]")?.primitiveText).toEqual("bson")
    val newArrayItemPath = fragment.moveNodeDownInActiveTab("root.formats[0]")
    expect(newArrayItemPath).toEqual("root.formats[1]")
    expect(tab.rootNode.findByPath("root.formats[0]")?.primitiveText).toEqual("bson")
    expect(tab.rootNode.findByPath("root.formats[1]")?.primitiveText).toEqual("json")

    // 8. Provide pretty and compact JSON strings from the mutated visual tree
    val prettyJson = fragment.provideActiveTabJsonString(pretty = true)
    val compactJson = fragment.provideActiveTabJsonString(pretty = false)

    expect(prettyJson.contains("\"creator\": \"NexusTools Studio\"")).toBe(true)
    expect(prettyJson.contains("\"releaseYear\": 2026")).toBe(true)
    expect(compactJson.contains("\n")).toBe(false)

    val reparsed = DataDocumentCodec.parseJsonString(prettyJson)
    expect(reparsed["metadata"]?.get("creator")?.asString()).toEqual("NexusTools Studio")
    expect(reparsed["metadata"]?.get("releaseYear")?.asInt()).toEqual(2026)
    expect(reparsed["backendsCount"]?.asInt()).toEqual(8)
    expect(reparsed["visualOnly"]?.asBoolean()).toEqual(true)
    }

    test("testAllTwelveDataTypesAndLosslessRoundTripBetweenJsonBsonAndBinaryPlist") {
    val fragment = DataEditorFragment(PreferenceStore.open("DataEditorExampleTest_2"))
    val tab = fragment.createNewEmptyTab(DataFormat.JSON, customTitle = "all-types.json")

    // Populate and verify all 12 DataNodeValueType variants visually
    val bytePath = fragment.addLeafToBranchInActiveTab("root", "byteVal", DataNodeValueType.BYTE, "42")
    val shortPath = fragment.addLeafToBranchInActiveTab("root", "shortVal", DataNodeValueType.SHORT, "1024")
    val intPath = fragment.addLeafToBranchInActiveTab("root", "intVal", DataNodeValueType.INT, "65536")
    val longPath = fragment.addLeafToBranchInActiveTab("root", "longVal", DataNodeValueType.LONG, "9000000000")
    val floatPath = fragment.addLeafToBranchInActiveTab("root", "floatVal", DataNodeValueType.FLOAT, "3.25")
    val doublePath = fragment.addLeafToBranchInActiveTab("root", "doubleVal", DataNodeValueType.DOUBLE, "2.718281828")
    val boolPath = fragment.addLeafToBranchInActiveTab("root", "boolVal", DataNodeValueType.BOOLEAN, "true")
    val nullPath = fragment.addLeafToBranchInActiveTab("root", "nullVal", DataNodeValueType.NULL, "null")
    val mapBranchPath = fragment.addBranchToBranchInActiveTab("root", "mapContainer", DataNodeValueType.MAP)
    val arrBranchPath = fragment.addBranchToBranchInActiveTab("root", "arrContainer", DataNodeValueType.ARRAY)
    fragment.addLeafToBranchInActiveTab(mapBranchPath!!, "entryKey", DataNodeValueType.STRING, "entryValue")
    fragment.addLeafToBranchInActiveTab(arrBranchPath!!, "", DataNodeValueType.STRING, "firstElement")

    expect(tab.rootNode.findByPath(bytePath!!)?.valueType).toEqual(DataNodeValueType.BYTE)
    expect(tab.rootNode.findByPath(shortPath!!)?.valueType).toEqual(DataNodeValueType.SHORT)
    expect(tab.rootNode.findByPath(intPath!!)?.valueType).toEqual(DataNodeValueType.INT)
    expect(tab.rootNode.findByPath(longPath!!)?.valueType).toEqual(DataNodeValueType.LONG)
    expect(tab.rootNode.findByPath(floatPath!!)?.valueType).toEqual(DataNodeValueType.FLOAT)
    expect(tab.rootNode.findByPath(doublePath!!)?.valueType).toEqual(DataNodeValueType.DOUBLE)
    expect(tab.rootNode.findByPath(boolPath!!)?.valueType).toEqual(DataNodeValueType.BOOLEAN)
    expect(tab.rootNode.findByPath(nullPath!!)?.valueType).toEqual(DataNodeValueType.NULL)
    expect(tab.rootNode.findByPath(mapBranchPath)?.valueType).toEqual(DataNodeValueType.MAP)
    expect(tab.rootNode.findByPath(arrBranchPath)?.valueType).toEqual(DataNodeValueType.ARRAY)

    // Test inline type switching on a leaf (INT -> DOUBLE -> BOOLEAN)
    expect(fragment.changeNodeTypeInActiveTab(intPath, DataNodeValueType.DOUBLE)).toBe(true)
    expect(tab.rootNode.findByPath(intPath)?.valueType).toEqual(DataNodeValueType.DOUBLE)

    // Load Game Save preset and round-trip across JSON, BSON, and BinaryPlist
    val sampleTab = fragment.loadSamplePreset("game", DataFormat.JSON)

    // 1. Encode as UTF-8 JSON bytes
    val jsonBytes = sampleTab.toFileBytes(DataFormat.JSON)
    expect(DataDocumentCodec.detectFormat("save.json", jsonBytes)).toEqual(DataFormat.JSON)

    // 2. Convert and encode as BinaryJson (.bson)
    fragment.convertActiveTabFormat(DataFormat.BINARY_JSON_BSON)
    expect(sampleTab.format).toEqual(DataFormat.BINARY_JSON_BSON)
    expect(sampleTab.title.endsWith(".bson")).toBe(true)
    val bsonBytes = sampleTab.toFileBytes(DataFormat.BINARY_JSON_BSON)
    expect(bsonBytes.isNotEmpty()).toBe(true)
    expect(DataDocumentCodec.detectFormat("save.bson", bsonBytes)).toEqual(DataFormat.BINARY_JSON_BSON)

    // 3. Convert and encode as Apple BinaryPlist (bplist00 .plist)
    fragment.convertActiveTabFormat(DataFormat.BINARY_PLIST)
    expect(sampleTab.format).toEqual(DataFormat.BINARY_PLIST)
    expect(sampleTab.title.endsWith(".plist")).toBe(true)
    val plistBytes = sampleTab.toFileBytes(DataFormat.BINARY_PLIST)
    expect(BinaryPlist.isBinaryPlist(plistBytes)).toBe(true)
    expect(DataDocumentCodec.detectFormat("save.plist", plistBytes)).toEqual(DataFormat.BINARY_PLIST)

    // 4. Open BSON and BinaryPlist bytes into new tabs and verify identical structure
    val fromBsonTab = fragment.openBytesInNewTab(bsonBytes, "reloaded.bson")
    expect(fromBsonTab).toBeNotNull(); if (fromBsonTab == null) throw AssertionError("Expected fromBsonTab to be non-null")
    expect(fromBsonTab!!.format).toEqual(DataFormat.BINARY_JSON_BSON)
    expect(fromBsonTab.rootNode.findByPath("root.chapterTitle")?.primitiveText).toEqual("Citadel of Glass")
    expect(fromBsonTab.rootNode.findByPath("root.hero.name")?.primitiveText).toEqual("Kaelen")
    expect(fromBsonTab.rootNode.findByPath("root.hero.level")?.primitiveText).toEqual("18")
    expect(fromBsonTab.rootNode.findByPath("root.inventory[0].name")?.primitiveText).toEqual("Astral Longsword")

    val fromPlistTab = fragment.openBytesInNewTab(plistBytes, "reloaded.plist")
    expect(fromPlistTab).toBeNotNull(); if (fromPlistTab == null) throw AssertionError("Expected fromPlistTab to be non-null")
    expect(fromPlistTab!!.format).toEqual(DataFormat.BINARY_PLIST)
    expect(fromPlistTab.rootNode.findByPath("root.chapterTitle")?.primitiveText).toEqual("Citadel of Glass")
    expect(fromPlistTab.rootNode.findByPath("root.hero.name")?.primitiveText).toEqual("Kaelen")
    expect(fromPlistTab.rootNode.findByPath("root.hero.level")?.primitiveText).toEqual("18")
    expect(fromPlistTab.rootNode.findByPath("root.inventory[1].quantity")?.primitiveText).toEqual("5")

    expect(fromPlistTab.toJsonString(pretty = false)).toEqual(fromBsonTab.toJsonString(pretty = false))
    }

    test("testWritableAndReadableByteBufferStreamingWithBinaryJsonAndBinaryPlist") {
    val sampleElement = DataDocumentCodec.parseJsonString(
        """{"engine":"GenericUI","streaming":true,"magic":42}"""
    )

    val bsonBuffer = DataDocumentCodec.encodeBinaryJsonToBuffer(sampleElement, WritableByteBuffer(64))
    expect(bsonBuffer.remaining > 0).toBe(true)
    val decodedBson = DataDocumentCodec.decodeBinaryJson(ReadableByteBuffer(bsonBuffer))
    expect(decodedBson["engine"]?.asString()).toEqual("GenericUI")
    expect(decodedBson["streaming"]?.asBoolean()).toEqual(true)
    expect(decodedBson["magic"]?.asInt()).toEqual(42)

    val plistBuffer = DataDocumentCodec.encodeBinaryPlistToBuffer(sampleElement, WritableByteBuffer(64))
    expect(BinaryPlist.isBinaryPlist(plistBuffer)).toBe(true)
    val decodedPlist = DataDocumentCodec.decodeBinaryPlist(ReadableByteBuffer(plistBuffer))
    expect(decodedPlist["engine"]?.asString()).toEqual("GenericUI")
    expect(decodedPlist["magic"]?.asInt()).toEqual(42)

    val utf8Buf = ByteBuffer.fromString("{\"ok\":true}", "utf8")
    expect(utf8Buf.toString("utf8")).toEqual("{\"ok\":true}")
    }

    test("testMultiTabSwitchingNodeDuplicationDeletionAndPreferences") {
    val store = PreferenceStore.open("DataEditorExampleTest_3")
    store.clear()
    val fragment = DataEditorFragment(store)

    // Initial default tab is open
    expect(fragment.openTabs.size).toEqual(1)
    val firstTabId = fragment.openTabs.first().tabId

    // Open a second BSON tab and a third Binary Plist tab
    val secondTab = fragment.loadSamplePreset("manifest", DataFormat.BINARY_JSON_BSON)
    val thirdTab = fragment.createNewEmptyTab(DataFormat.BINARY_PLIST, customTitle = "settings.plist")
    expect(fragment.openTabs.size).toEqual(3)
    expect(fragment.activeTabId).toEqual(thirdTab.tabId)

    // Switch back to the second tab (manifest.bson)
    expect(fragment.selectTab(secondTab.tabId)).toBe(true)
    expect(fragment.activeTabId).toEqual(secondTab.tabId)
    expect(fragment.activeFormatBadge.text).toEqual("BSON")
    expect(fragment.documentGridTree.visibleRowCount > 1).toBe(true)

    // Duplicate and then delete a node in the third tab via LazyGridTree row actions
    expect(fragment.selectTab(thirdTab.tabId)).toBe(true)
    val dupPath = fragment.duplicateNodeInActiveTab("root.name")
    expect(dupPath).toEqual("root.name_copy")
    expect(thirdTab.rootNode.findByPath("root.name_copy")).toBeNotNull()

    expect(fragment.deleteNodeInActiveTab("root.name_copy")).toBe(true)
    expect(thirdTab.rootNode.findByPath("root.name_copy")).toBeNull()

    // Close second tab and verify remaining tabs
    expect(fragment.closeTabById(secondTab.tabId)).toBe(true)
    expect(fragment.openTabs.size).toEqual(2)
    expect(fragment.selectTab(firstTabId)).toBe(true)
    expect(fragment.activeTabId).toEqual(firstTabId)

    // Verify DataEditorPreferences round-trip persistence via PreferenceStore
    val savedPrefs = DataEditorPreferences(
        prettyPrintIndent = 4,
        showTypeBadges = true,
        showByteSizeMetrics = true,
        recentFileNames = listOf("profile.json", "manifest.bson", "settings.plist")
    )
    DataEditorPreferences.saveTo(store, savedPrefs)
    val loadedPrefs = DataEditorPreferences.loadFrom(store)
    expect(loadedPrefs.prettyPrintIndent).toEqual(4)
    expect(loadedPrefs.recentFileNames).toEqual(listOf("profile.json", "manifest.bson", "settings.plist"))
    }
}
