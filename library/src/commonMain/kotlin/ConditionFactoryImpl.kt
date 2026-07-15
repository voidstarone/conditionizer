package com.voidstar.newspaper.conditionizer

public class ConditionFactoryImpl(
    private val lexer: Lexer = LexerImpl(),
    private val parser: Parser = ParserImpl(),
) : ConditionFactory {
    override fun create(expression: String): Conditionizer.Condition =
        Conditionizer.Condition(expression, lexer, parser)
}
