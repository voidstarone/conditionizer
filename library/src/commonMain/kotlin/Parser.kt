package com.example.newspaper.conditionizer

import com.example.newspaper.conditionizer.nodes.ASTNode

interface Parser {
    fun parse(tokens: List<Token>): ASTNode
}
