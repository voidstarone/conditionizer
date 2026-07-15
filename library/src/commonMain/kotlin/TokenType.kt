package com.voidstar.newspaper.conditionizer

enum class TokenType {
    // Logical operators
    AND, OR,

    // Comparison operators
    EQ, NEQ, GT, GTE, LT, LTE,

    // Special tokens
    CONTAINS, IN,

    // Structural
    LPAREN, RPAREN, LBRACKET, RBRACKET, DOT,

    // Values
    IDENTIFIER, STRING, NUMBER, BOOLEAN, NULL,

    // Separators
    COMMA,

    EOF
}
