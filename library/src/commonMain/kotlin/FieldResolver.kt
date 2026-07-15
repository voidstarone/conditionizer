package com.voidstar.newspaper.conditionizer

fun interface FieldResolver<T> {
    fun resolve(item: T, path: String): FieldValue
}
