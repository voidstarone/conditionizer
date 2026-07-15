package com.voidstar.newspaper.conditionizer.nodes

data class StringNode(val stringValue: String) : LiteralNode() {
    override val rawValue: Any = stringValue
}