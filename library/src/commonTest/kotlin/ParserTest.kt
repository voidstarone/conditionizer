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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.test.assertTrue

// ============================================================================
// PARSER — every grammar production, every literal kind, plus malformed
// inputs designed to catch missing error paths and weird interactions.
// ============================================================================

class ParserTest {

    private fun ast(input: String): ASTNode = ParserImpl().parse(LexerImpl().tokenize(input))

    // ---------- literals as primaries ----------

    @Test fun stringLiteralIsPrimary() {
        assertEquals("hello", (ast("'hello'") as StringNode).stringValue)
    }
    @Test fun numberLiteralIsPrimary() {
        assertEquals(42.0, (ast("42") as DoubleNode).numberValue)
    }
    @Test fun trueLiteralIsPrimary() {
        assertEquals(true, (ast("true") as BooleanNode).booleanValue)
    }
    @Test fun falseLiteralIsPrimary() {
        assertEquals(false, (ast("false") as BooleanNode).booleanValue)
    }
    @Test fun nullLiteralIsPrimary() {
        assertSame(NullNode, ast("null"))
    }
    @Test fun bareIdentifierIsPrimary() {
        assertEquals("foo", (ast("foo") as IdentifierNode).name)
    }
    @Test fun dottedIdentifierJoinsWithDots() {
        assertEquals("a.b.c.d", (ast("a.b.c.d") as IdentifierNode).name)
    }
    @Test fun dottedIdentifierInComparison() {
        val node = ast("article.author.name == 'John'") as ComparisonNode
        assertEquals("article.author.name", (node.left as IdentifierNode).name)
    }

    @Test fun parsedNumberFromInvalidLexemeFails() {
        // The lexer accepts "1.2.3" as one NUMBER token; toDouble() throws at parse time.
        assertFailsWith<NumberFormatException> { ast("1.2.3") }
    }

    // ---------- comparison operators ----------

    @Test fun allComparisonOperatorsParse() {
        val cases = mapOf(
            "a == 1" to ComparisonOp.EQ,
            "a != 1" to ComparisonOp.NEQ,
            "a > 1" to ComparisonOp.GT,
            "a >= 1" to ComparisonOp.GTE,
            "a < 1" to ComparisonOp.LT,
            "a <= 1" to ComparisonOp.LTE,
        )
        cases.forEach { (input, op) ->
            assertEquals(op, (ast(input) as ComparisonNode).op, "for $input")
        }
    }

    @Test fun simpleComparisonStructure() {
        val node = ast("a == 1") as ComparisonNode
        assertEquals(ComparisonOp.EQ, node.op)
        assertEquals("a", (node.left as IdentifierNode).name)
        assertEquals(1.0, (node.right as DoubleNode).numberValue)
    }

    @Test fun comparisonsAreNotChainable() {
        // `a == b == c` parses `a == b`, then trips on the leftover `==`.
        assertFailsWith<IllegalArgumentException> { ast("a == b == c") }
    }

    @Test fun comparisonRightCanBeAnyLiteral() {
        assertEquals("X", ((ast("a == 'X'") as ComparisonNode).right as StringNode).stringValue)
        assertEquals(true, ((ast("a == true") as ComparisonNode).right as BooleanNode).booleanValue)
        assertSame(NullNode, (ast("a == null") as ComparisonNode).right)
    }

    @Test fun comparisonRightCanBeAnotherIdentifierAtParseTime() {
        // The grammar allows it — the JSON encoder rejects it later.
        val node = ast("a == b") as ComparisonNode
        assertEquals("b", (node.right as IdentifierNode).name)
    }

    @Test fun comparisonRightCanBeAParenthesisedPrimary() {
        val node = ast("a == (1)") as ComparisonNode
        assertEquals(1.0, (node.right as DoubleNode).numberValue)
    }

    @Test fun booleanLiteralsOnBothSides() {
        assertEquals(true, ((ast("a == true") as ComparisonNode).right as BooleanNode).booleanValue)
        assertEquals(false, ((ast("a == false") as ComparisonNode).right as BooleanNode).booleanValue)
    }

    // ---------- logical operators ----------

    @Test fun simpleAnd() {
        val node = ast("a == 1 && b == 2") as LogicalNode
        assertEquals(LogicalOp.AND, node.op)
        assertEquals(2, node.operands.size)
    }

    @Test fun simpleOr() {
        val node = ast("a == 1 || b == 2") as LogicalNode
        assertEquals(LogicalOp.OR, node.op)
    }

    @Test fun andIsLeftAssociative() {
        // a && b && c => AND(AND(a, b), c)
        val node = ast("a == 1 && b == 2 && c == 3") as LogicalNode
        assertEquals(LogicalOp.AND, node.op)
        val left = node.operands[0] as LogicalNode
        assertEquals(LogicalOp.AND, left.op)
    }

    @Test fun orIsLeftAssociative() {
        val node = ast("a == 1 || b == 2 || c == 3") as LogicalNode
        assertEquals(LogicalOp.OR, node.op)
        val left = node.operands[0] as LogicalNode
        assertEquals(LogicalOp.OR, left.op)
    }

    @Test fun andBindsTighterThanOr() {
        // a || b && c => OR(a, AND(b, c))
        val node = ast("a == 1 || b == 2 && c == 3") as LogicalNode
        assertEquals(LogicalOp.OR, node.op)
        assertEquals(LogicalOp.AND, (node.operands[1] as LogicalNode).op)
    }

    @Test fun parenthesesOverridePrecedence() {
        val node = ast("(a == 1 || b == 2) && c == 3") as LogicalNode
        assertEquals(LogicalOp.AND, node.op)
        assertEquals(LogicalOp.OR, (node.operands[0] as LogicalNode).op)
    }

    @Test fun nestedParensCollapseToInnerExpression() {
        val node = ast("(((a == 1)))") as ComparisonNode
        assertEquals("a", (node.left as IdentifierNode).name)
    }

    @Test fun mixedAndOrExpressionShape() {
        // a && b || c && d => OR(AND(a,b), AND(c,d))
        val node = ast("a == 1 && b == 2 || c == 3 && d == 4") as LogicalNode
        assertEquals(LogicalOp.OR, node.op)
        assertEquals(LogicalOp.AND, (node.operands[0] as LogicalNode).op)
        assertEquals(LogicalOp.AND, (node.operands[1] as LogicalNode).op)
    }

    // ---------- method calls (.contains) ----------

    @Test fun containsMethodCallOnSingleIdentifier() {
        val node = ast("tag.contains('X')") as MethodCallNode
        assertEquals("contains", node.method)
        assertEquals("tag", (node.target as IdentifierNode).name)
        assertEquals("X", (node.argument as StringNode).stringValue)
    }

    @Test fun containsOnDottedIdentifierKeepsAllDots() {
        // Regression: the dotted-identifier loop used to swallow the `.` before `contains`.
        val node = ast("article.author.tags.contains('X')") as MethodCallNode
        assertEquals("article.author.tags", (node.target as IdentifierNode).name)
    }

    @Test fun containsArgumentCanBeNumber() {
        val node = ast("a.contains(5)") as MethodCallNode
        assertEquals(5.0, (node.argument as DoubleNode).numberValue)
    }

    @Test fun containsArgumentCanBeBoolean() {
        val node = ast("a.contains(true)") as MethodCallNode
        assertEquals(true, (node.argument as BooleanNode).booleanValue)
    }

    @Test fun containsArgumentCanBeNull() {
        val node = ast("a.contains(null)") as MethodCallNode
        assertSame(NullNode, node.argument)
    }

    @Test fun containsWithNoArgumentIsError() {
        assertFailsWith<IllegalArgumentException> { ast("a.contains()") }
    }

    @Test fun containsWithoutClosingParenIsError() {
        assertFailsWith<IllegalArgumentException> { ast("a.contains('x'") }
    }

    @Test fun containsWithoutOpeningParenIsError() {
        assertFailsWith<IllegalArgumentException> { ast("a.contains 'x'") }
    }

    @Test fun containsCannotBeCalledOnParenthesisedExpression() {
        // `(a)` returns inside parsePrimary's LPAREN branch — the .contains check lives in the
        // IDENTIFIER branch, so `.contains('x')` becomes garbage after the expression.
        assertFailsWith<IllegalArgumentException> { ast("(a).contains('x')") }
    }

    @Test fun containsCannotBeCalledOnLiteral() {
        assertFailsWith<IllegalArgumentException> { ast("'foo'.contains('x')") }
    }

    @Test fun containsAsBareIdentifierIsError() {
        // 'contains' is always a keyword, so it cannot stand alone as a primary.
        assertFailsWith<IllegalArgumentException> { ast("contains") }
    }

    @Test fun containsKeywordIsCaseInsensitive() {
        val node = ast("a.CONTAINS('x')") as MethodCallNode
        assertEquals("contains", node.method)
    }

    // ---------- IN operator ----------

    @Test fun inWithNumbers() {
        val node = ast("a in [1, 2, 3]") as MethodCallNode
        assertEquals("in", node.method)
        val items = (node.argument as ListValueNode).items
        assertEquals(listOf(1.0, 2.0, 3.0), items.map { (it as DoubleNode).numberValue })
    }

    @Test fun inWithEmptyList() {
        val node = ast("a in []") as MethodCallNode
        assertTrue((node.argument as ListValueNode).items.isEmpty())
    }

    @Test fun inWithStrings() {
        val node = ast("a in ['x', 'y']") as MethodCallNode
        val items = (node.argument as ListValueNode).items
        assertEquals(listOf("x", "y"), items.map { (it as StringNode).stringValue })
    }

    @Test fun inWithMixedTypesParses() {
        // Grammar permits mixed-type lists; the encoder may or may not accept them.
        val node = ast("a in [1, 'two', true, null]") as MethodCallNode
        assertEquals(4, (node.argument as ListValueNode).items.size)
    }

    @Test fun inWithSingleItem() {
        val node = ast("a in [42]") as MethodCallNode
        assertEquals(1, (node.argument as ListValueNode).items.size)
    }

    @Test fun inKeywordIsCaseInsensitive() {
        val node = ast("a IN [1]") as MethodCallNode
        assertEquals("in", node.method)
    }

    @Test fun inWithoutOpeningBracketIsError() {
        assertFailsWith<IllegalArgumentException> { ast("a in 1, 2") }
    }

    @Test fun inWithoutClosingBracketIsError() {
        assertFailsWith<IllegalArgumentException> { ast("a in [1, 2") }
    }

    @Test fun inWithTrailingCommaIsError() {
        // The do-while loop calls parsePrimary again after the trailing comma → fails.
        assertFailsWith<IllegalArgumentException> { ast("a in [1, 2,]") }
    }

    @Test fun inWithLeadingCommaIsError() {
        assertFailsWith<IllegalArgumentException> { ast("a in [, 1]") }
    }

    @Test fun inWithJustACommaIsError() {
        assertFailsWith<IllegalArgumentException> { ast("a in [,]") }
    }

    @Test fun inOperatorIsNotChainable() {
        // `a in [1] in [2]` — after the first `in` clause, leftover `in` token has no home.
        assertFailsWith<IllegalArgumentException> { ast("a in [1] in [2]") }
    }

    // ---------- error paths ----------

    @Test fun emptyInputParsesAsTrue() {
        assertEquals(BooleanNode(true), ast(""))
    }

    @Test fun whitespaceOnlyParsesAsTrue() {
        assertEquals(BooleanNode(true), ast("   \n\t"))
    }

    @Test fun missingClosingParenIsError() {
        assertFailsWith<IllegalArgumentException> { ast("(a == 1") }
    }

    @Test fun extraneousClosingParenIsError() {
        assertFailsWith<IllegalArgumentException> { ast("a == 1)") }
    }

    @Test fun trailingTokenAfterValidExpressionIsError() {
        assertFailsWith<IllegalArgumentException> { ast("a == 1 b") }
    }

    @Test fun consecutiveOperatorsIsError() {
        assertFailsWith<IllegalArgumentException> { ast("a == == 1") }
    }

    @Test fun missingRightOperandIsError() {
        assertFailsWith<IllegalArgumentException> { ast("a ==") }
    }

    @Test fun missingLeftOperandIsError() {
        assertFailsWith<IllegalArgumentException> { ast("== 1") }
    }

    @Test fun missingRightOfAndIsError() {
        assertFailsWith<IllegalArgumentException> { ast("a == 1 &&") }
    }

    @Test fun missingRightOfOrIsError() {
        assertFailsWith<IllegalArgumentException> { ast("a == 1 ||") }
    }

    @Test fun emptyParensIsError() {
        assertFailsWith<IllegalArgumentException> { ast("()") }
    }

    @Test fun listAsExpressionRootIsError() {
        // LBRACKET is not a valid primary outside of an `in` clause.
        assertFailsWith<IllegalArgumentException> { ast("[1, 2]") }
    }

    @Test fun loneLogicalOperatorIsError() {
        assertFailsWith<IllegalArgumentException> { ast("&&") }
    }

    @Test fun leadingOrIsParseError() {
        assertFailsWith<IllegalArgumentException> { ast("|| a == 1") }
    }

    @Test fun doubleAndIsParseError() {
        assertFailsWith<IllegalArgumentException> { ast("a == 1 && && b == 2") }
    }

    @Test fun reservedKeywordAsFieldIsError() {
        // 'in' as a primary is rejected by parsePrimary.
        assertFailsWith<IllegalArgumentException> { ast("in == 1") }
    }

    @Test fun nullCannotBeMethodTarget() {
        // Method-call branch lives inside the IDENTIFIER match, so `null.contains(x)` is bogus.
        assertFailsWith<IllegalArgumentException> { ast("null.contains('x')") }
    }

    @Test fun supportsMultipleArguments() {
        assertFailsWith<IllegalArgumentException> { ast("x.contains('x', 7, true)") }
    }


    // ---------- tolerates weird but valid whitespace ----------

    @Test fun whitespaceJunkBetweenTokensIsHarmless() {
        val expr = "  a   ==   1  &&  b  in  [  1  ,  2  ]  "
        val node = ast(expr) as LogicalNode
        assertEquals(LogicalOp.AND, node.op)
    }

    @Test fun newlinesBetweenTokensAreHarmless() {
        val node = ast("a\n==\n1\n&&\nb\n==\n2") as LogicalNode
        assertEquals(LogicalOp.AND, node.op)
    }

    @Test fun operatorsTouchingParens() {
        val node = ast("(a==1)&&(b==2)") as LogicalNode
        assertEquals(LogicalOp.AND, node.op)
    }

    // ---------- depth and size ----------

    @Test fun deeplyNestedAndDoesNotOverflow() {
        val expr = (1..100).joinToString(" && ") { "a == $it" }
        val node = ast(expr) as LogicalNode
        assertEquals(LogicalOp.AND, node.op)
    }

    @Test fun deeplyNestedParensDoNotOverflow() {
        val expr = "(".repeat(100) + "a == 1" + ")".repeat(100)
        val node = ast(expr) as ComparisonNode
        assertEquals("a", (node.left as IdentifierNode).name)
    }

    @Test fun veryLongIdentifierField() {
        val name = "a".repeat(1000)
        val node = ast("$name == 1") as ComparisonNode
        assertEquals(name, (node.left as IdentifierNode).name)
    }

    @Test fun veryLongStringLiteralValue() {
        val s = "x".repeat(10_000)
        val node = ast("a == '$s'") as ComparisonNode
        assertEquals(s, (node.right as StringNode).stringValue)
    }

    @Test fun manyOperandsInList() {
        val list = (1..500).joinToString(", ")
        val node = ast("a in [$list]") as MethodCallNode
        assertEquals(500, (node.argument as ListValueNode).items.size)
    }
}
