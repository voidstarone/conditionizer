package com.voidstar.newspaper.conditionizer.mocks

data class UtcDate(val value: String) : Comparable<UtcDate> {
    init {
        require(REGEX.matches(value)) { "Invalid ISO 8601 UTC date: $value" }
    }

    override fun compareTo(other: UtcDate): Int = value.compareTo(other.value)
    override fun toString(): String = value

    companion object {
        private val REGEX = Regex(
            "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(?:\\.\\d+)?Z",
        )
    }
}
