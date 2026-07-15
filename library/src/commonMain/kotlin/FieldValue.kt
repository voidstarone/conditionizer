package com.voidstar.newspaper.conditionizer

// Resolved value of a field path. Variants are named after the underlying value's type,
// not the role the field plays in any particular domain — a Guid field is a Guid, not an "Id".
sealed class FieldValue {
    // The path is not known to the resolver.
    object Missing : FieldValue()

    // The path is known, the value is absent (resolver-side null).
    object NullValue : FieldValue()

    data class Text(val value: String) : FieldValue()
    data class Number(val value: Double) : FieldValue()
    data class Bool(val value: Boolean) : FieldValue()
    data class Date(val value: String) : FieldValue()
    data class Guid(val value: String) : FieldValue()

    data class TextList(val values: List<String>) : FieldValue()
    data class GuidList(val values: List<String>) : FieldValue()
}
