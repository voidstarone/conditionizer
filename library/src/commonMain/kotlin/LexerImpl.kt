package com.voidstar.newspaper.conditionizer

import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf

class LexerImpl : Lexer {

    override fun tokenize(input: String): List<Token> =
        tokenize(LexState(input), persistentListOf())

    private tailrec fun tokenize(state: LexState, acc: PersistentList<Token>): PersistentList<Token> {
        val afterWs = skipWhitespace(state)
        return if (afterWs.isAtEnd) {
            acc.add(Token(TokenType.EOF, "", afterWs.line, afterWs.column))
        } else {
            val (next, token) = readToken(afterWs)
            tokenize(next, acc.add(token))
        }
    }

    private tailrec fun skipWhitespace(state: LexState): LexState =
        when {
            state.isAtEnd -> state
            !state.peek().isWhitespace() -> state
            state.peek() == '\n' -> skipWhitespace(state.advanceLine())
            else -> skipWhitespace(state.advance())
        }

    private fun readToken(state: LexState): Pair<LexState, Token> {
        val c = state.peek()
        val n = state.peekNext()
        return when {
            c == '(' -> singleChar(state, TokenType.LPAREN, "(")
            c == ')' -> singleChar(state, TokenType.RPAREN, ")")
            c == '[' -> singleChar(state, TokenType.LBRACKET, "[")
            c == ']' -> singleChar(state, TokenType.RBRACKET, "]")
            c == '.' -> singleChar(state, TokenType.DOT, ".")
            c == ',' -> singleChar(state, TokenType.COMMA, ",")
            c == '&' && n == '&' -> doubleChar(state, TokenType.AND, "&&")
            c == '|' && n == '|' -> doubleChar(state, TokenType.OR, "||")
            c == '=' && n == '=' -> doubleChar(state, TokenType.EQ, "==")
            c == '!' && n == '=' -> doubleChar(state, TokenType.NEQ, "!=")
            c == '>' && n == '=' -> doubleChar(state, TokenType.GTE, ">=")
            c == '<' && n == '=' -> doubleChar(state, TokenType.LTE, "<=")
            c == '>' -> singleChar(state, TokenType.GT, ">")
            c == '<' -> singleChar(state, TokenType.LT, "<")
            c == '\'' || c == '"' -> readString(state)
            c.isDigit() -> readNumber(state)
            c.isLetter() || c == '_' -> readIdentifierOrKeyword(state)
            else -> lexError(state, "Unexpected character: $c")
        }
    }

    private fun singleChar(state: LexState, type: TokenType, lexeme: String): Pair<LexState, Token> {
        val next = state.advance()
        return next to Token(type, lexeme, next.line, next.column - lexeme.length)
    }

    private fun doubleChar(state: LexState, type: TokenType, lexeme: String): Pair<LexState, Token> {
        val next = state.advance().advance()
        return next to Token(type, lexeme, next.line, next.column - lexeme.length)
    }

    private fun readIdentifierOrKeyword(state: LexState): Pair<LexState, Token> {
        val end = consumeWhile(state) { it.isLetterOrDigit() || it == '_' }
        val lexeme = state.input.substring(state.position, end.position)
        val type = when (lexeme.lowercase()) {
            "contains" -> TokenType.CONTAINS
            "in" -> TokenType.IN
            "true", "false" -> TokenType.BOOLEAN
            "null" -> TokenType.NULL
            else -> TokenType.IDENTIFIER
        }
        return end to Token(type, lexeme, end.line, end.column - lexeme.length)
    }

    private fun readNumber(state: LexState): Pair<LexState, Token> {
        val end = consumeWhile(state) { it.isDigit() || it == '.' }
        val lexeme = state.input.substring(state.position, end.position)
        return end to Token(TokenType.NUMBER, lexeme, end.line, end.column - lexeme.length)
    }

    private fun readString(state: LexState): Pair<LexState, Token> {
        val quote = state.peek()
        val afterOpen = state.advance()
        val afterContent = consumeStringContent(afterOpen, quote)
        if (afterContent.isAtEnd) lexError(afterContent, "Unterminated string")
        val lexeme = state.input.substring(afterOpen.position, afterContent.position)
        val closed = afterContent.advance()
        return closed to Token(TokenType.STRING, lexeme, closed.line, closed.column - lexeme.length)
    }

    private tailrec fun consumeStringContent(state: LexState, quote: Char): LexState =
        when {
            state.isAtEnd -> state
            state.peek() == quote -> state
            state.peek() == '\\' -> consumeStringContent(state.advance().advance(), quote)
            else -> consumeStringContent(state.advance(), quote)
        }

    private tailrec fun consumeWhile(state: LexState, pred: (Char) -> Boolean): LexState =
        if (state.isAtEnd || !pred(state.peek())) state
        else consumeWhile(state.advance(), pred)

    private fun lexError(state: LexState, message: String): Nothing {
        throw IllegalArgumentException("Lexer error at ${state.line}:${state.column}: $message")
    }
}

private data class LexState(
    val input: String,
    val position: Int = 0,
    val line: Int = 1,
    val column: Int = 1,
) {
    val isAtEnd: Boolean get() = position >= input.length
    fun peek(): Char = if (isAtEnd) Char.MIN_VALUE else input[position]
    fun peekNext(): Char = if (position + 1 >= input.length) Char.MIN_VALUE else input[position + 1]
    fun advance(): LexState = copy(position = position + 1, column = column + 1)
    fun advanceLine(): LexState = copy(position = position + 1, line = line + 1, column = 1)
}
