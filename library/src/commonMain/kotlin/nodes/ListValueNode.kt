package com.example.newspaper.conditionizer.nodes

data class ListValueNode(val items: List<ASTNode>) : ASTNode() {
    override fun toJson(): Any = items.map { (it as LiteralNode).rawValue }
}