package com.voidstar.newspaper.conditionizer.nodes

data object NullNode : LiteralNode() {
    override val rawValue: Any? = null
}