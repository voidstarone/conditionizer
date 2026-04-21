package com.example.newspaper.conditionizer

import com.example.newspaper.conditionizer.nodes.ASTNode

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
