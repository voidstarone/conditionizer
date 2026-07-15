package com.voidstar.newspaper.conditionizer.mocks

data class Guid(val value: String) : Comparable<Guid> {
    init {
        require(REGEX.matches(value)) { "Invalid GUID: $value" }
    }

    override fun compareTo(other: Guid): Int = value.compareTo(other.value)
    override fun toString(): String = value

    companion object {
        private val REGEX = Regex(
            "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}",
            RegexOption.IGNORE_CASE,
        )
    }
}
