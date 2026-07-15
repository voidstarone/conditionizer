package com.voidstar.newspaper.conditionizer.nodes

data class LogicalNode(val op: LogicalOp, val operands: List<ASTNode>) : ASTNode() {
    override fun toJson(): Any {
        return mapOf(op.name.lowercase() to operands.map { it.toJson() })
    }
}

