package com.voidstar.newspaper.conditionizer.nodes

data class ComparisonNode(val op: ComparisonOp, val left: ASTNode, val right: ASTNode) : ASTNode() {
    override fun toJson(): Any {
        return mapOf(
            "field" to (left as IdentifierNode).name,
            "op" to op.name.lowercase(),
            "value" to (right as LiteralNode).rawValue
        )
    }
}
