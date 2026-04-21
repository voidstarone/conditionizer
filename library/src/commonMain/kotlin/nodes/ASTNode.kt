package com.example.newspaper.conditionizer.nodes

// AST = Abstract Syntax Tree
sealed class ASTNode {
    abstract fun toJson(): Any?
}