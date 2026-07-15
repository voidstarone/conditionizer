package com.voidstar.newspaper.conditionizer

import com.voidstar.newspaper.conditionizer.nodes.ASTNode
import com.voidstar.newspaper.conditionizer.nodes.BooleanNode
import com.voidstar.newspaper.conditionizer.nodes.ComparisonNode
import com.voidstar.newspaper.conditionizer.nodes.ComparisonOp
import com.voidstar.newspaper.conditionizer.nodes.IdentifierNode
import com.voidstar.newspaper.conditionizer.nodes.LogicalNode
import com.voidstar.newspaper.conditionizer.nodes.LogicalOp
import com.voidstar.newspaper.conditionizer.nodes.StringNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ConditionizerTest {

    // ---------- factory wires the concrete impls ----------

    @Test fun factoryStoresOriginalExpression() {
        val expr = "a == 1"
        assertEquals(expr, Conditionizer.condition(expr).expression)
    }

    @Test fun factoryExposesParsedAst() {
        val ast = Conditionizer.condition("a == 1").ast as ComparisonNode
        assertEquals(ComparisonOp.EQ, ast.op)
        assertEquals("a", (ast.left as IdentifierNode).name)
    }

    @Test fun factoryParsesCompoundExpression() {
        val ast = Conditionizer.condition("a == 1 && b > 2").ast as LogicalNode
        assertEquals(LogicalOp.AND, ast.op)
        assertEquals(2, ast.operands.size)
    }

    // ---------- construction fails on invalid input ----------

    @Test fun lexerErrorPropagates() {
        assertFailsWith<IllegalArgumentException> { Conditionizer.condition("a == @") }
    }

    @Test fun parserErrorPropagates() {
        assertFailsWith<IllegalArgumentException> { Conditionizer.condition("a ==") }
    }

    @Test fun emptyExpressionIsTrueLiteral() {
        assertEquals(BooleanNode(true), Conditionizer.condition("").ast)
    }

    @Test fun unbalancedParensFails() {
        assertFailsWith<IllegalArgumentException> { Conditionizer.condition("(a == 1") }
    }

    @Test fun invalidNumberFails() {
        assertFailsWith<NumberFormatException> { Conditionizer.condition("a == 1.2.3") }
    }

    // ---------- injected dependencies are actually used ----------

    @Test fun constructorUsesInjectedLexer() {
        val recording = RecordingLexer()
        val expr = "a == 1"
        Conditionizer.Condition(expr, recording, ParserImpl())
        assertEquals(listOf(expr), recording.inputs)
    }

    @Test fun constructorUsesInjectedParser() {
        val recording = RecordingParser()
        Conditionizer.Condition("a == 1", LexerImpl(), recording)
        assertTrue(recording.callCount == 1)
    }

    @Test fun constructorPropagatesLexerFailures() {
        val lexer = object : Lexer {
            override fun tokenize(input: String): List<Token> =
                throw IllegalArgumentException("boom")
        }
        assertFailsWith<IllegalArgumentException> {
            Conditionizer.Condition("a == 1", lexer, ParserImpl())
        }
    }

    @Test fun constructorPropagatesParserFailures() {
        val parser = object : Parser {
            override fun parse(tokens: List<Token>): ASTNode =
                throw IllegalArgumentException("boom")
        }
        assertFailsWith<IllegalArgumentException> {
            Conditionizer.Condition("a == 1", LexerImpl(), parser)
        }
    }

    @Test fun fakeImplsCanBypassRealGrammar() {
        // Proof that DI actually lets callers substitute: the "expression" is nonsense to
        // the real grammar but a fake lexer+parser pair turn it into any AST we want.
        val fakeTokens = listOf(Token(TokenType.EOF, "", 1, 1))
        val fakeAst = StringNode("injected")
        val lexer = object : Lexer {
            override fun tokenize(input: String) = fakeTokens
        }
        val parser = object : Parser {
            override fun parse(tokens: List<Token>): ASTNode {
                assertSame(fakeTokens, tokens)
                return fakeAst
            }
        }
        val condition = Conditionizer.Condition("!!! not valid !!!", lexer, parser)
        assertSame(fakeAst, condition.ast)
    }

    // ---------- helpers ----------

    private class RecordingLexer(private val delegate: Lexer = LexerImpl()) : Lexer {
        val inputs = mutableListOf<String>()
        override fun tokenize(input: String): List<Token> {
            inputs.add(input)
            return delegate.tokenize(input)
        }
    }

    private class RecordingParser(private val delegate: Parser = ParserImpl()) : Parser {
        var callCount = 0
        override fun parse(tokens: List<Token>): ASTNode {
            callCount++
            return delegate.parse(tokens)
        }
    }
}
