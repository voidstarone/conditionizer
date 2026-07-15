package com.voidstar.newspaper.conditionizer.nodes

data class BooleanNode(val booleanValue: Boolean) : LiteralNode() {
    override val rawValue: Any = booleanValue
}