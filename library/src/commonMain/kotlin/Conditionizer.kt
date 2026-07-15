package com.voidstar.newspaper.conditionizer

import com.voidstar.newspaper.conditionizer.nodes.ASTNode

object Conditionizer {
    class Condition(
        val expression: String,
        lexer: Lexer,
        parser: Parser,
    ) {
        val ast: ASTNode = parser.parse(lexer.tokenize(expression))
    }

    fun condition(expression: String): Condition =
        Condition(expression, LexerImpl(), ParserImpl())
}
