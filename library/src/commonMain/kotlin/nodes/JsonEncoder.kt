package com.voidstar.newspaper.conditionizer.nodes

import kotlin.text.iterator

// ============================================================================
// JSON encoder (multiplatform-safe)
// ============================================================================

internal object JsonEncoder {
    fun encode(value: Any?, pretty: Boolean): String =
        StringBuilder().also { writeValue(it, value, pretty, 0) }.toString()

    private fun writeValue(sb: StringBuilder, value: Any?, pretty: Boolean, indent: Int) {
        when (value) {
            null -> sb.append("null")
            is Boolean -> sb.append(value.toString())
            is Number -> writeNumber(sb, value)
            is String -> writeString(sb, value)
            is Map<*, *> -> writeMap(sb, value, pretty, indent)
            is List<*> -> writeList(sb, value, pretty, indent)
            else -> error("Unsupported JSON value type: ${value::class.simpleName}")
        }
    }

    private fun writeNumber(sb: StringBuilder, value: Number) {
        val d = value.toDouble()
        if (!d.isFinite()) error("Cannot encode non-finite number: $d")
        // Render whole-valued doubles as integers (e.g. 8.0 -> "8") for cleaner output.
        if (d == d.toLong().toDouble()) sb.append(d.toLong().toString()) else sb.append(d.toString())
    }

    private fun writeString(sb: StringBuilder, value: String) {
        sb.append('"')
        for (c in value) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                else -> if (c.code < 0x20) {
                    sb.append("\\u").append(c.code.toString(16).padStart(4, '0'))
                } else {
                    sb.append(c)
                }
            }
        }
        sb.append('"')
    }

    private fun writeMap(sb: StringBuilder, map: Map<*, *>, pretty: Boolean, indent: Int) {
        if (map.isEmpty()) { sb.append("{}"); return }
        sb.append('{')
        val childIndent = indent + 2
        val entries = map.entries.toList()
        for ((i, entry) in entries.withIndex()) {
            if (pretty) sb.append('\n').append(" ".repeat(childIndent))
            writeString(sb, entry.key.toString())
            sb.append(if (pretty) " : " else ":")
            writeValue(sb, entry.value, pretty, childIndent)
            if (i < entries.size - 1) sb.append(',')
        }
        if (pretty) sb.append('\n').append(" ".repeat(indent))
        sb.append('}')
    }

    private fun writeList(sb: StringBuilder, list: List<*>, pretty: Boolean, indent: Int) {
        if (list.isEmpty()) { sb.append("[]"); return }
        sb.append('[')
        val childIndent = indent + 2
        for ((i, item) in list.withIndex()) {
            if (pretty) sb.append('\n').append(" ".repeat(childIndent))
            writeValue(sb, item, pretty, childIndent)
            if (i < list.size - 1) sb.append(',')
        }
        if (pretty) sb.append('\n').append(" ".repeat(indent))
        sb.append(']')
    }
}