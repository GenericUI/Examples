package com.nexustools.genericui.examples.dataeditor

import com.nexustools.knode.codecs.BinaryValue
import com.nexustools.knode.codecs.BinaryValueKind

/**
 * Value types supported by [EditableDataNode] with lossless conversion to and from [BinaryValue].
 */
enum class DataNodeValueType(
    val displayName: String,
    val badgeLabel: String,
    val isContainer: Boolean,
    val isNumber: Boolean
) {
    OBJECT("Object", "OBJ", isContainer = true, isNumber = false),
    MAP("Map", "MAP", isContainer = true, isNumber = false),
    ARRAY("Array", "ARR", isContainer = true, isNumber = false),
    STRING("String", "STR", isContainer = false, isNumber = false),
    BYTES("Bytes (Binary)", "BIN", isContainer = false, isNumber = false),
    BYTE("Byte (Int8)", "I8", isContainer = false, isNumber = true),
    SHORT("Short (Int16)", "I16", isContainer = false, isNumber = true),
    INT("Int (Int32)", "I32", isContainer = false, isNumber = true),
    LONG("Long (Int64)", "I64", isContainer = false, isNumber = true),
    FLOAT("Float (FP32)", "F32", isContainer = false, isNumber = true),
    DOUBLE("Double (FP64)", "F64", isContainer = false, isNumber = true),
    BOOLEAN("Boolean", "BOOL", isContainer = false, isNumber = false),
    NULL("Null", "NULL", isContainer = false, isNumber = false);

    fun defaultPrimitiveText(): String = when (this) {
        OBJECT, MAP, ARRAY -> ""
        STRING -> ""
        BYTES -> ""
        BYTE, SHORT, INT, LONG -> "0"
        FLOAT, DOUBLE -> "0.0"
        BOOLEAN -> "false"
        NULL -> "null"
    }

    fun toBinaryValue(
        primitiveText: String,
        childrenEntries: Map<String, BinaryValue> = emptyMap(),
        childrenList: List<BinaryValue> = emptyList()
    ): BinaryValue {
        val trimmed = primitiveText.trim()
        return when (this) {
            OBJECT -> BinaryValue.ofObject(childrenEntries)
            MAP -> BinaryValue.ofMap(childrenEntries)
            ARRAY -> BinaryValue.ofArray(childrenList)
            STRING -> BinaryValue.ofString(primitiveText)
            BYTES -> {
                val cleaned = trimmed.removePrefix("0x").removePrefix("0X").replace(Regex("\\s+"), "")
                val bytes = if (cleaned.isEmpty() || cleaned.length % 2 != 0) {
                    primitiveText.encodeToByteArray()
                } else {
                    ByteArray(cleaned.length / 2) { i ->
                        cleaned.substring(i * 2, i * 2 + 2).toIntOrNull(16)?.toByte() ?: 0.toByte()
                    }
                }
                BinaryValue.ofBytes(bytes)
            }
            BYTE -> BinaryValue.ofByte(
                trimmed.toByteOrNull()
                    ?: trimmed.toIntOrNull()?.coerceIn(Byte.MIN_VALUE.toInt(), Byte.MAX_VALUE.toInt())?.toByte()
                    ?: 0.toByte()
            )
            SHORT -> BinaryValue.ofShort(
                trimmed.toShortOrNull()
                    ?: trimmed.toIntOrNull()?.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())?.toShort()
                    ?: 0.toShort()
            )
            INT -> BinaryValue.ofInt(
                trimmed.toIntOrNull()
                    ?: trimmed.toDoubleOrNull()?.toInt()
                    ?: 0
            )
            LONG -> BinaryValue.ofLong(
                trimmed.toLongOrNull()
                    ?: trimmed.toDoubleOrNull()?.toLong()
                    ?: 0L
            )
            FLOAT -> BinaryValue.ofFloat(
                trimmed.toFloatOrNull() ?: 0f
            )
            DOUBLE -> BinaryValue.ofDouble(
                trimmed.toDoubleOrNull() ?: 0.0
            )
            BOOLEAN -> {
                val boolVal = when (trimmed.lowercase()) {
                    "true", "1", "yes", "on" -> true
                    else -> false
                }
                BinaryValue.ofBoolean(boolVal)
            }
            NULL -> BinaryValue.Null
        }
    }

    companion object {
        fun fromBinaryValue(element: BinaryValue): DataNodeValueType = when (element.kind) {
            BinaryValueKind.OBJECT -> OBJECT
            BinaryValueKind.MAP -> MAP
            BinaryValueKind.ARRAY -> ARRAY
            BinaryValueKind.STRING -> STRING
            BinaryValueKind.BYTES -> BYTES
            BinaryValueKind.BOOLEAN -> BOOLEAN
            BinaryValueKind.NULL -> NULL
            BinaryValueKind.INT8 -> BYTE
            BinaryValueKind.INT16 -> SHORT
            BinaryValueKind.INT32 -> INT
            BinaryValueKind.INT64, BinaryValueKind.UINT64, BinaryValueKind.DATE, BinaryValueKind.UID -> LONG
            BinaryValueKind.FLOAT32 -> FLOAT
            BinaryValueKind.FLOAT64 -> DOUBLE
        }

        fun extractPrimitiveText(element: BinaryValue): String = when (element.kind) {
            BinaryValueKind.NULL -> "null"
            BinaryValueKind.BOOLEAN -> (element.booleanValue ?: false).toString()
            BinaryValueKind.UINT64 -> (element.unsignedLongValue ?: 0UL).toString()
            BinaryValueKind.DATE -> (element.dateEpochMillis ?: 0L).toString()
            BinaryValueKind.UID -> (element.uidValue ?: 0UL).toString()
            BinaryValueKind.INT8,
            BinaryValueKind.INT16,
            BinaryValueKind.INT32,
            BinaryValueKind.INT64,
            BinaryValueKind.FLOAT32,
            BinaryValueKind.FLOAT64 -> (element.numberValue ?: 0).toString()
            BinaryValueKind.STRING -> element.stringValue ?: ""
            BinaryValueKind.BYTES -> (element.bytesOrNull() ?: ByteArray(0)).joinToString(" ") { b ->
                val v = b.toInt() and 0xFF
                "${"0123456789ABCDEF"[v ushr 4]}${"0123456789ABCDEF"[v and 0x0F]}"
            }
            BinaryValueKind.ARRAY, BinaryValueKind.MAP, BinaryValueKind.OBJECT -> ""
        }

        fun fromNameOrDefault(name: String?, default: DataNodeValueType = STRING): DataNodeValueType {
            if (name.isNullOrBlank()) return default
            return entries.firstOrNull {
                it.name.equals(name.trim(), ignoreCase = true) ||
                    it.badgeLabel.equals(name.trim(), ignoreCase = true)
            } ?: default
        }
    }
}
