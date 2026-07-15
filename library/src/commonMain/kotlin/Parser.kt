package com.voidstar.newspaper.conditionizer

import com.voidstar.newspaper.conditionizer.nodes.ASTNode

interface Parser {
    fun parse(tokens: List<Token>): ASTNode
}
