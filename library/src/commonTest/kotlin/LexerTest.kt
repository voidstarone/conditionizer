package com.voidstar.newspaper.conditionizer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

// ============================================================================
// LEXER — exhaustive coverage of every token type, position tracking,
// and inputs designed to stress the tokenizer's assumptions.
// ============================================================================

class LexerTest {

    private fun tokenize(input: String) = LexerImpl().tokenize(input)
    private fun types(input: String) = tokenize(input).map { it.type }
    private fun lexemes(input: String) = tokenize(input).map { it.lexeme }

    // ---------- single-char tokens (each must advance exactly one position) ----------

    @Test fun lparenAlone() = assertEquals(listOf(TokenType.LPAREN, TokenType.EOF), types("("))
    @Test fun rparenAlone() = assertEquals(listOf(TokenType.RPAREN, TokenType.EOF), types(")"))
    @Test fun lbracketAlone() = assertEquals(listOf(TokenType.LBRACKET, TokenType.EOF), types("["))
    @Test fun rbracketAlone() = assertEquals(listOf(TokenType.RBRACKET, TokenType.EOF), types("]"))
    @Test fun dotAlone() = assertEquals(listOf(TokenType.DOT, TokenType.EOF), types("."))
    @Test fun commaAlone() = assertEquals(listOf(TokenType.COMMA, TokenType.EOF), types(","))
    @Test fun gtAlone() = assertEquals(listOf(TokenType.GT, TokenType.EOF), types(">"))
    @Test fun ltAlone() = assertEquals(listOf(TokenType.LT, TokenType.EOF), types("<"))

    @Test fun allPunctuationInOneShot() {
        // Regression: these single-char branches must each advance position; any that didn't
        // would loop forever.
        assertEquals(
            listOf(TokenType.LPAREN, TokenType.RPAREN, TokenType.LBRACKET, TokenType.RBRACKET,
                   TokenType.DOT, TokenType.COMMA, TokenType.GT, TokenType.LT, TokenType.EOF),
            types("()[].,><"),
        )
    }

    // ---------- multi-char operators ----------

    @Test fun andOp() = assertEquals(listOf(TokenType.AND, TokenType.EOF), types("&&"))
    @Test fun orOp() = assertEquals(listOf(TokenType.OR, TokenType.EOF), types("||"))
    @Test fun eqOp() = assertEquals(listOf(TokenType.EQ, TokenType.EOF), types("=="))
    @Test fun neqOp() = assertEquals(listOf(TokenType.NEQ, TokenType.EOF), types("!="))
    @Test fun gteOp() = assertEquals(listOf(TokenType.GTE, TokenType.EOF), types(">="))
    @Test fun lteOp() = assertEquals(listOf(TokenType.LTE, TokenType.EOF), types("<="))

    @Test fun allMultiCharOperatorsInOneShot() {
        // Regression: each two-char branch must advance twice or it leaves a stray char behind.
        assertEquals(
            listOf(TokenType.AND, TokenType.OR, TokenType.EQ, TokenType.NEQ,
                   TokenType.GTE, TokenType.LTE, TokenType.EOF),
            types("&& || == != >= <="),
        )
    }

    // ---------- lone halves of multi-char operators have no fallback ----------

    @Test fun loneAmpersandIsLexerError() {
        assertFailsWith<IllegalArgumentException> { tokenize("&") }
    }
    @Test fun lonePipeIsLexerError() {
        assertFailsWith<IllegalArgumentException> { tokenize("|") }
    }
    @Test fun loneBangIsLexerError() {
        assertFailsWith<IllegalArgumentException> { tokenize("!") }
    }
    @Test fun loneEqualsIsLexerError() {
        assertFailsWith<IllegalArgumentException> { tokenize("=") }
    }
    @Test fun ampersandFollowedByPipeIsError() {
        // '&' isn't recognised as a token even when followed by something else.
        assertFailsWith<IllegalArgumentException> { tokenize("&|") }
    }

    // ---------- adjacency ----------

    @Test fun adjacentTokensTokenizeIndependently() {
        assertEquals(
            listOf(TokenType.IDENTIFIER, TokenType.EQ, TokenType.NUMBER, TokenType.AND,
                   TokenType.IDENTIFIER, TokenType.EQ, TokenType.NUMBER, TokenType.EOF),
            types("a==1&&b==2"),
        )
    }

    @Test fun parensTouchingExpressionTokenize() {
        assertEquals(
            listOf(TokenType.LPAREN, TokenType.IDENTIFIER, TokenType.EQ, TokenType.NUMBER,
                   TokenType.RPAREN, TokenType.EOF),
            types("(a==1)"),
        )
    }

    // ---------- numbers ----------

    @Test fun integerNumberLexeme() = assertEquals("42", tokenize("42").first().lexeme)
    @Test fun decimalNumberLexeme() = assertEquals("3.14", tokenize("3.14").first().lexeme)
    @Test fun zeroLexeme() = assertEquals("0", tokenize("0").first().lexeme)
    @Test fun leadingZerosPreserved() = assertEquals("007", tokenize("007").first().lexeme)

    @Test fun numberFollowedByLetterSplitsIntoTwoTokens() {
        // readNumber stops at the first non-digit/non-dot character.
        assertEquals(
            listOf(TokenType.NUMBER, TokenType.IDENTIFIER, TokenType.EOF),
            types("123abc"),
        )
        assertEquals(listOf("123", "abc", ""), lexemes("123abc"))
    }

    @Test fun scientificNotationIsNotSupported() {
        // '1e10' becomes NUMBER("1") + IDENTIFIER("e10").
        assertEquals(
            listOf(TokenType.NUMBER, TokenType.IDENTIFIER, TokenType.EOF),
            types("1e10"),
        )
    }

    @Test fun multipleDotsInNumberAreLexedGreedily() {
        // The lexer accepts this as one token; the parser will explode later.
        assertEquals("1.2.3", tokenize("1.2.3").first().lexeme)
    }

    @Test fun consecutiveDotsInsideNumber() {
        assertEquals("1..2", tokenize("1..2").first().lexeme)
    }

    @Test fun leadingDotIsNotPartOfNumber() {
        // '.5' lexes as DOT + NUMBER("5"), not a single number.
        assertEquals(
            listOf(TokenType.DOT, TokenType.NUMBER, TokenType.EOF),
            types(".5"),
        )
    }

    @Test fun trailingDotInNumberIsAccepted() {
        assertEquals("1.", tokenize("1.").first().lexeme)
    }

    @Test fun negativeSignIsLexerError() {
        // The lexer has no '-' token; numbers cannot be negative at this layer.
        assertFailsWith<IllegalArgumentException> { tokenize("-1") }
    }

    @Test fun plusSignIsLexerError() {
        assertFailsWith<IllegalArgumentException> { tokenize("+1") }
    }

    // ---------- strings ----------

    @Test fun singleAndDoubleQuoteStylesBothWork() {
        val tokens = tokenize("'single' \"double\"")
        assertEquals(
            listOf("single", "double"),
            tokens.filter { it.type == TokenType.STRING }.map { it.lexeme },
        )
    }

    @Test fun emptySingleQuoteString() {
        val t = tokenize("''").first()
        assertEquals(TokenType.STRING, t.type)
        assertEquals("", t.lexeme)
    }

    @Test fun emptyDoubleQuoteString() {
        assertEquals("", tokenize("\"\"").first().lexeme)
    }

    @Test fun stringWithEmbeddedSpaces() {
        assertEquals("hello world", tokenize("'hello world'").first().lexeme)
    }

    @Test fun escapeSequencesAreNotProcessed() {
        // '\n' inside a string is preserved as backslash + 'n'; no unescaping happens.
        assertEquals("a\\nb", tokenize("'a\\nb'").first().lexeme)
    }

    @Test fun escapedQuoteIsConsumedAndPreservedRaw() {
        // 'a\'b' — the lexer skips the escaped quote but keeps the backslash in the lexeme.
        assertEquals("a\\'b", tokenize("'a\\'b'").first().lexeme)
    }

    @Test fun stringCanContainTheOtherQuoteStyle() {
        assertEquals("she said \"hi\"", tokenize("'she said \"hi\"'").first().lexeme)
        assertEquals("can't", tokenize("\"can't\"").first().lexeme)
    }

    @Test fun stringMayContainLiteralNewlineCharacters() {
        assertEquals("line1\nline2", tokenize("'line1\nline2'").first().lexeme)
    }

    @Test fun unterminatedSingleQuoteString() {
        assertFailsWith<IllegalArgumentException> { tokenize("'abc") }
    }

    @Test fun unterminatedDoubleQuoteString() {
        assertFailsWith<IllegalArgumentException> { tokenize("\"abc") }
    }

    @Test fun stringWithDanglingBackslashIsUnterminated() {
        // 'a\ — the backslash consumes the next char (EOF), then the loop hits end-of-input.
        assertFailsWith<IllegalArgumentException> { tokenize("'a\\") }
    }

    @Test fun stringWithUnicodeContent() {
        assertEquals("héllo🌟", tokenize("'héllo🌟'").first().lexeme)
    }

    // ---------- identifiers and keywords ----------

    @Test fun identifiersAllowUnderscoreAndDigits() {
        val tokens = tokenize("_foo bar123 baz_qux")
        assertEquals(listOf("_foo", "bar123", "baz_qux", ""), tokens.map { it.lexeme })
        assertTrue(tokens.dropLast(1).all { it.type == TokenType.IDENTIFIER })
    }

    @Test fun simpleIdentifier() = assertEquals("foo", tokenize("foo").first().lexeme)
    @Test fun underscorePrefixedIdentifier() = assertEquals("_x", tokenize("_x").first().lexeme)
    @Test fun identifierWithDigits() = assertEquals("a1b2", tokenize("a1b2").first().lexeme)
    @Test fun snakeCaseIdentifier() = assertEquals("snake_case", tokenize("snake_case").first().lexeme)

    @Test fun keywordsAreRecognisedAndCaseInsensitive() {
        assertEquals(
            listOf(TokenType.CONTAINS, TokenType.IN, TokenType.BOOLEAN, TokenType.BOOLEAN,
                   TokenType.NULL, TokenType.EOF),
            types("contains in true false null"),
        )
        assertEquals(TokenType.CONTAINS, tokenize("CONTAINS").first().type)
        assertEquals(TokenType.CONTAINS, tokenize("Contains").first().type)
        assertEquals(TokenType.IN, tokenize("IN").first().type)
        assertEquals(TokenType.BOOLEAN, tokenize("TRUE").first().type)
        assertEquals(TokenType.BOOLEAN, tokenize("False").first().type)
        assertEquals(TokenType.NULL, tokenize("NULL").first().type)
    }

    @Test fun keywordLexemePreservesOriginalCasing() {
        // The token type is normalised, but the lexeme keeps the user's casing.
        assertEquals("CONTAINS", tokenize("CONTAINS").first().lexeme)
        assertEquals("True", tokenize("True").first().lexeme)
    }

    @Test fun digitOnlyTokenIsANumberNotAnIdentifier() {
        assertEquals(TokenType.NUMBER, tokenize("1").first().type)
    }

    // ---------- whitespace and position tracking ----------

    @Test fun tabsAreWhitespace() {
        assertEquals(
            listOf(TokenType.IDENTIFIER, TokenType.IDENTIFIER, TokenType.EOF),
            types("a\tb"),
        )
    }

    @Test fun carriageReturnsAreWhitespace() {
        assertEquals(
            listOf(TokenType.IDENTIFIER, TokenType.IDENTIFIER, TokenType.EOF),
            types("a\rb"),
        )
    }

    @Test fun multipleSpacesAreSkipped() {
        assertEquals(
            listOf(TokenType.IDENTIFIER, TokenType.IDENTIFIER, TokenType.EOF),
            types("a    b"),
        )
    }

    @Test fun whitespaceOnlyInputProducesEofOnly() {
        assertEquals(listOf(TokenType.EOF), types("   \t\n  "))
    }

    @Test fun lineNumberAdvancesOnNewline() {
        val tokens = tokenize("a\nb\nc")
        assertEquals(listOf(1, 2, 3, 3), tokens.map { it.line })
    }

    @Test fun columnTracksAcrossWhitespace() {
        val tokens = tokenize("ab cd")
        assertEquals(1, tokens[0].column)
        assertEquals(4, tokens[1].column)
    }

    @Test fun columnResetsOnNewline() {
        val tokens = tokenize("a\nbcd")
        assertEquals(2, tokens[1].line)
        assertEquals(1, tokens[1].column)
    }

    @Test fun eofTokenHasEmptyLexeme() {
        val tokens = tokenize("a")
        assertEquals(TokenType.EOF, tokens.last().type)
        assertEquals("", tokens.last().lexeme)
    }

    @Test fun emptyInputProducesOnlyEof() {
        val tokens = tokenize("")
        assertEquals(1, tokens.size)
        assertEquals(TokenType.EOF, tokens[0].type)
    }

    // ---------- bad characters ----------

    @Test fun atSignIsError() {
        assertFailsWith<IllegalArgumentException> { tokenize("@") }
    }
    @Test fun hashIsError() {
        assertFailsWith<IllegalArgumentException> { tokenize("#") }
    }
    @Test fun semicolonIsError() {
        assertFailsWith<IllegalArgumentException> { tokenize(";") }
    }
    @Test fun questionMarkIsError() {
        assertFailsWith<IllegalArgumentException> { tokenize("?") }
    }
    @Test fun unexpectedCharInMiddleOfValidInputIsError() {
        assertFailsWith<IllegalArgumentException> { tokenize("a == @") }
    }

    // ---------- statefulness ----------

    @Test fun tokenizeIsIdempotentAcrossCalls() {
        // Each tokenize() call builds its own Session, so the same LexerImpl can be
        // reused across inputs and produces identical output on repeated calls.
        val lexer = LexerImpl()
        val first = lexer.tokenize("a == 1")
        val second = lexer.tokenize("a == 1")
        assertEquals(first.map { it.type }, second.map { it.type })
        assertEquals(first.map { it.lexeme }, second.map { it.lexeme })
    }

    @Test fun tokenizeCanHandleDifferentInputsOnSameInstance() {
        val lexer = LexerImpl()
        assertEquals(listOf(TokenType.IDENTIFIER, TokenType.EOF), lexer.tokenize("a").map { it.type })
        assertEquals(listOf(TokenType.NUMBER, TokenType.EOF), lexer.tokenize("1").map { it.type })
    }
}
