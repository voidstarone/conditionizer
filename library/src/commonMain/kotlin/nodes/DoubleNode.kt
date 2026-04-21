package com.example.newspaper.conditionizer.nodes

data class DoubleNode(val numberValue: Double) : LiteralNode() {
    override val rawValue: Any = numberValue
}
