package com.nexustools.genericui.examples.browser

import com.nexustools.knode.codecs.BinaryObjectCodec
import com.nexustools.knode.codecs.BinarySerializableObject
import com.nexustools.knode.codecs.BinaryValue

/**
 * Represents a visited URL entry in a tab's or session's navigation history.
 */
data class BrowserHistoryEntry(
    val url: String,
    val title: String,
    val sequenceNumber: Long = 0L
) : BinarySerializableObject {

    override fun toBinaryMap(): Map<String, Any?> = linkedMapOf(
        "url" to url,
        "title" to title,
        "sequenceNumber" to sequenceNumber
    )

    companion object {
        init {
            registerFactory()
        }

        fun registerFactory() {
            BinaryObjectCodec.registerObjectFactory(BrowserHistoryEntry::class) { fields ->
                BrowserHistoryEntry(
                    url = fields["url"]?.asString("") ?: "",
                    title = fields["title"]?.asString("") ?: "",
                    sequenceNumber = fields["sequenceNumber"]?.asLong(0L) ?: 0L
                )
            }
        }
    }
}
