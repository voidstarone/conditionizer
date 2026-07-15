package com.voidstar.newspaper.conditionizer.nodes

sealed class LiteralNode : ASTNode() {
    abstract val rawValue: Any?

    override fun toJson(): Any? = rawValue
}
