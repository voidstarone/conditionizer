package com.voidstar.newspaper.conditionizer

import com.voidstar.newspaper.conditionizer.nodes.ASTNode
import com.voidstar.newspaper.conditionizer.nodes.BooleanNode
import com.voidstar.newspaper.conditionizer.nodes.ComparisonNode
import com.voidstar.newspaper.conditionizer.nodes.ComparisonOp
import com.voidstar.newspaper.conditionizer.nodes.DoubleNode
import com.voidstar.newspaper.conditionizer.nodes.IdentifierNode
import com.voidstar.newspaper.conditionizer.nodes.ListValueNode
import com.voidstar.newspaper.conditionizer.nodes.LogicalNode
import com.voidstar.newspaper.conditionizer.nodes.LogicalOp
import com.voidstar.newspaper.conditionizer.nodes.MethodCallNode
import com.voidstar.newspaper.conditionizer.nodes.NullNode
import com.voidstar.newspaper.conditionizer.nodes.StringNode
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf

class ParserImpl : Parser {

    override fun parse(tokens: List<Token>): ASTNode {
        if (isAtEnd(tokens, 0)) return BooleanNode(true)
        val result = parseExpression(tokens, 0)
        if (!isAtEnd(tokens, result.next)) {
            parseError(tokens, result.next, "Unexpected token '${tokens[result.next].lexeme}' after expression")
        }
        return result.value
    }

    private fun parseExpression(tokens: List<Token>, i: Int): ParseResult<ASTNode> =
        parseLogicalOr(tokens, i)

    private fun parseLogicalOr(tokens: List<Token>, i: Int): ParseResult<ASTNode> =
        foldLeft(tokens, parseLogicalAnd(tokens, i), TokenType.OR, this::parseLogicalAnd) { l, r ->
            LogicalNode(LogicalOp.OR, listOf(l, r))
        }

    private fun parseLogicalAnd(tokens: List<Token>, i: Int): ParseResult<ASTNode> =
        foldLeft(tokens, parseComparison(tokens, i), TokenType.AND, this::parseComparison) { l, r ->
            LogicalNode(LogicalOp.AND, listOf(l, r))
        }

    private tailrec fun foldLeft(
        tokens: List<Token>,
        acc: ParseResult<ASTNode>,
        op: TokenType,
        parseRight: (List<Token>, Int) -> ParseResult<ASTNode>,
        build: (ASTNode, ASTNode) -> ASTNode,
    ): ParseResult<ASTNode> {
        if (isAtEnd(tokens, acc.next) || tokens[acc.next].type != op) return acc
        val right = parseRight(tokens, acc.next + 1)
        return foldLeft(
            tokens,
            ParseResult(build(acc.value, right.value), right.next),
            op,
            parseRight,
            build,
        )
    }

    private fun parseComparison(tokens: List<Token>, i: Int): ParseResult<ASTNode> {
        val left = parsePrimary(tokens, i)
        if (isAtEnd(tokens, left.next)) return left
        return when (tokens[left.next].type) {
            TokenType.EQ -> binary(tokens, left, ComparisonOp.EQ)
            TokenType.NEQ -> binary(tokens, left, ComparisonOp.NEQ)
            TokenType.GT -> binary(tokens, left, ComparisonOp.GT)
            TokenType.GTE -> binary(tokens, left, ComparisonOp.GTE)
            TokenType.LT -> binary(tokens, left, ComparisonOp.LT)
            TokenType.LTE -> binary(tokens, left, ComparisonOp.LTE)
            TokenType.IN -> inClause(tokens, left)
            else -> left
        }
    }

    private fun binary(tokens: List<Token>, left: ParseResult<ASTNode>, op: ComparisonOp): ParseResult<ASTNode> {
        val right = parsePrimary(tokens, left.next + 1)
        return ParseResult(ComparisonNode(op, left.value, right.value), right.next)
    }

    private fun inClause(tokens: List<Token>, left: ParseResult<ASTNode>): ParseResult<ASTNode> {
        val afterIn = left.next + 1
        if (isAtEnd(tokens, afterIn) || tokens[afterIn].type != TokenType.LBRACKET) {
            parseError(tokens, afterIn, "Expected '[' after 'in'")
        }
        val items = parseList(tokens, afterIn + 1)
        if (isAtEnd(tokens, items.next) || tokens[items.next].type != TokenType.RBRACKET) {
            parseError(tokens, items.next, "Expected ']' after 'in' list")
        }
        return ParseResult(MethodCallNode("in", left.value, ListValueNode(items.value)), items.next + 1)
    }

    private fun parseList(tokens: List<Token>, i: Int): ParseResult<List<ASTNode>> =
        if (tokens[i].type == TokenType.RBRACKET) ParseResult(emptyList(), i)
        else parseListItems(tokens, i, persistentListOf())

    private tailrec fun parseListItems(
        tokens: List<Token>,
        i: Int,
        acc: PersistentList<ASTNode>,
    ): ParseResult<List<ASTNode>> {
        val item = parsePrimary(tokens, i)
        val next = acc.add(item.value)
        return if (!isAtEnd(tokens, item.next) && tokens[item.next].type == TokenType.COMMA) {
            parseListItems(tokens, item.next + 1, next)
        } else {
            ParseResult(next, item.next)
        }
    }

    private fun parsePrimary(tokens: List<Token>, i: Int): ParseResult<ASTNode> {
        val token = tokens[i]
        return when (token.type) {
            TokenType.LPAREN -> {
                val inner = parseExpression(tokens, i + 1)
                if (isAtEnd(tokens, inner.next) || tokens[inner.next].type != TokenType.RPAREN) {
                    parseError(tokens, inner.next, "Expected ')'")
                }
                ParseResult(inner.value, inner.next + 1)
            }
            TokenType.IDENTIFIER -> parseIdentifierOrMethodCall(tokens, i)
            TokenType.STRING -> ParseResult(StringNode(token.lexeme), i + 1)
            TokenType.NUMBER -> ParseResult(DoubleNode(token.lexeme.toDouble()), i + 1)
            TokenType.BOOLEAN -> ParseResult(BooleanNode(token.lexeme.toBoolean()), i + 1)
            TokenType.NULL -> ParseResult(NullNode, i + 1)
            else -> parseError(tokens, i, "Expected expression, got ${token.type}")
        }
    }

    private fun parseIdentifierOrMethodCall(tokens: List<Token>, i: Int): ParseResult<ASTNode> {
        val name = consumeDottedName(tokens, i + 1, tokens[i].lexeme)
        val identifier = IdentifierNode(name.value)
        return if (
            name.next + 1 < tokens.size &&
            tokens[name.next].type == TokenType.DOT &&
            tokens[name.next + 1].type == TokenType.CONTAINS
        ) {
            parseContainsCall(tokens, name.next + 2, identifier)
        } else {
            ParseResult(identifier, name.next)
        }
    }

    private tailrec fun consumeDottedName(
        tokens: List<Token>,
        i: Int,
        acc: String,
    ): ParseResult<String> =
        if (i + 1 < tokens.size &&
            tokens[i].type == TokenType.DOT &&
            tokens[i + 1].type == TokenType.IDENTIFIER
        ) {
            consumeDottedName(tokens, i + 2, "$acc.${tokens[i + 1].lexeme}")
        } else {
            ParseResult(acc, i)
        }

    private fun parseContainsCall(tokens: List<Token>, i: Int, target: ASTNode): ParseResult<ASTNode> {
        if (isAtEnd(tokens, i) || tokens[i].type != TokenType.LPAREN) {
            parseError(tokens, i, "Expected '(' after 'contains'")
        }
        val arg = parsePrimary(tokens, i + 1)
        if (isAtEnd(tokens, arg.next) || tokens[arg.next].type != TokenType.RPAREN) {
            parseError(tokens, arg.next, "Expected ')' after contains argument")
        }
        return ParseResult(MethodCallNode("contains", target, arg.value), arg.next + 1)
    }

    private fun isAtEnd(tokens: List<Token>, i: Int): Boolean = tokens[i].type == TokenType.EOF

    private fun parseError(tokens: List<Token>, i: Int, message: String): Nothing {
        val token = tokens[i]
        throw IllegalArgumentException("Parser error at ${token.line}:${token.column}: $message")
    }
}

private data class ParseResult<out T>(val value: T, val next: Int)
