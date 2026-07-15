package com.voidstar.newspaper.conditionizer

interface Lexer {
    fun tokenize(input: String): List<Token>
}
