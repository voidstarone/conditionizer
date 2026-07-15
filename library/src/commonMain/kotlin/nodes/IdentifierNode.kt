package com.voidstar.newspaper.conditionizer.nodes

data class IdentifierNode(val name: String) : ASTNode() {
    override fun toJson(): Any = name
}
