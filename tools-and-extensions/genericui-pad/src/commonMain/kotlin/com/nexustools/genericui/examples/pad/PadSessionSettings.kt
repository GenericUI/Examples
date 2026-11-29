package com.nexustools.genericui.examples.pad

import com.nexustools.genericui.component.system.PreferenceStore
import com.nexustools.knode.codecs.BinaryJson
import com.nexustools.knode.codecs.BinaryObjectCodec
import com.nexustools.knode.codecs.BinarySerializableObject
import com.nexustools.knode.codecs.BinaryValue
import com.nexustools.knode.codecs.ReadableByteBuffer
import com.nexustools.knode.codecs.WritableByteBuffer

/**
 * Persisted session settings for `GenericUIPad`, stored via [PreferenceStore] (`"pad.settings"`)
 * and exportable/importable over [WritableByteBuffer] / [ReadableByteBuffer] buffers using [BinaryJson].
 */
data class PadSessionSettings(
    val wordWrap: Boolean = true,
    val spellCheckEnabled: Boolean = true,
    val showStatusBar: Boolean = true,
    val defaultZoomPercent: Int = 100,
    val defaultEncoding: String = "UTF-8",
    val activeTabId: String = "tab-chargen",
    val openTabCount: Int = 6
) : BinarySerializableObject {

    override fun toBinaryMap(): Map<String, Any?> = linkedMapOf(
        "wordWrap" to wordWrap,
        "spellCheckEnabled" to spellCheckEnabled,
        "showStatusBar" to showStatusBar,
        "defaultZoomPercent" to defaultZoomPercent,
        "defaultEncoding" to defaultEncoding,
        "activeTabId" to activeTabId,
        "openTabCount" to openTabCount
    )

    companion object {
        const val SETTINGS_KEY: String = "pad.settings"

        init {
            registerFactory()
        }

        fun registerFactory() {
            BinaryObjectCodec.registerObjectFactory(PadSessionSettings::class) { fields ->
                fromElementMap(fields)
            }
        }

        fun fromElementMap(fields: Map<String, BinaryValue>): PadSessionSettings {
            return PadSessionSettings(
                wordWrap = fields["wordWrap"]?.asBoolean(true) ?: true,
                spellCheckEnabled = fields["spellCheckEnabled"]?.asBoolean(true) ?: true,
                showStatusBar = fields["showStatusBar"]?.asBoolean(true) ?: true,
                defaultZoomPercent = fields["defaultZoomPercent"]?.asInt(100)?.coerceIn(25, 500) ?: 100,
                defaultEncoding = fields["defaultEncoding"]?.asString("UTF-8") ?: "UTF-8",
                activeTabId = fields["activeTabId"]?.asString("tab-chargen") ?: "tab-chargen",
                openTabCount = fields["openTabCount"]?.asInt(6)?.coerceAtLeast(1) ?: 6
            )
        }

        fun saveToStore(store: PreferenceStore, settings: PadSessionSettings) {
            registerFactory()
            store.put(SETTINGS_KEY, settings)
            store.flush()
        }

        fun loadFromStore(
            store: PreferenceStore,
            defaultSettings: PadSessionSettings = PadSessionSettings()
        ): PadSessionSettings {
            registerFactory()
            return store.get(SETTINGS_KEY, defaultSettings) ?: defaultSettings
        }

        fun exportToWritable(settings: PadSessionSettings, writable: WritableByteBuffer) {
            registerFactory()
            BinaryJson.encode(settings, writable)
        }

        fun importFromReadable(
            readable: ReadableByteBuffer,
            defaultSettings: PadSessionSettings = PadSessionSettings()
        ): PadSessionSettings {
            registerFactory()
            val bytes = readable.readAllBytes()
            return BinaryJson.decodeAs(bytes, PadSessionSettings::class, defaultSettings)
                ?: defaultSettings
        }
    }
}
