package com.voidstar.newspaper.conditionizer.nodes

// AST = Abstract Syntax Tree
sealed class ASTNode {
    abstract fun toJson(): Any?
}