package com.voidstar.newspaper.conditionizer.nodes

data class MethodCallNode(val method: String, val target: ASTNode, val argument: ASTNode) : ASTNode() {
    override fun toJson(): Any {
        val value: Any? = when (argument) {
            is LiteralNode -> argument.rawValue
            is ListValueNode -> argument.items.map { (it as LiteralNode).rawValue }
            else -> error("Unexpected argument type: ${argument::class.simpleName}")
        }

        return mapOf(
            "field" to (target as IdentifierNode).name,
            "op" to method,
            "value" to value
        )
    }
}
