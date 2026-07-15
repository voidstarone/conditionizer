package com.voidstar.newspaper.conditionizer

data class Token(
    val type: TokenType,
    val lexeme: String,
    val line: Int,
    val column: Int
)
