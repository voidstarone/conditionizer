package com.voidstar.newspaper.conditionizer.nodes

import com.voidstar.newspaper.conditionizer.LexerImpl
import com.voidstar.newspaper.conditionizer.ParserImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame

// ============================================================================
// AST nodes — direct construction and toJson() for each node type, plus the
// failure modes that appear when parsed ASTs combine nodes in invalid ways.
// ============================================================================

class AstNodeTest {

    // ---------- literal nodes ----------

    @Test fun nullNodeIsSingleton() = assertSame(NullNode, NullNode)
    @Test fun nullNodeRawValueIsNull() = assertNull(NullNode.rawValue)
    @Test fun nullNodeToJsonIsNull() = assertNull(NullNode.toJson())

    @Test fun stringNodeRawValueMatches() = assertEquals("hi", StringNode("hi").rawValue)
    @Test fun stringNodeToJsonReturnsString() = assertEquals("hi", StringNode("hi").toJson())

    @Test fun doubleNodeRawValueMatches() = assertEquals(3.14, DoubleNode(3.14).rawValue)
    @Test fun doubleNodeWithZero() = assertEquals(0.0, DoubleNode(0.0).rawValue)

    @Test fun booleanNodeBothValues() {
        assertEquals(true, BooleanNode(true).rawValue)
        assertEquals(false, BooleanNode(false).rawValue)
    }

    @Test fun identifierToJsonReturnsName() {
        assertEquals("foo.bar", IdentifierNode("foo.bar").toJson())
    }

    // ---------- ComparisonNode ----------

    @Test fun comparisonJsonShape() {
        val json = ComparisonNode(ComparisonOp.GTE, IdentifierNode("x"), DoubleNode(10.0)).toJson() as Map<*, *>
        assertEquals("x", json["field"])
        assertEquals("gte", json["op"])
        assertEquals(10.0, json["value"])
    }

    @Test fun comparisonJsonForEachOp() {
        ComparisonOp.entries.forEach { op ->
            val json = ComparisonNode(op, IdentifierNode("a"), DoubleNode(1.0)).toJson() as Map<*, *>
            assertEquals(op.name.lowercase(), json["op"])
        }
    }

    @Test fun comparisonWithIdentifierRightThrows() {
        // toJson casts right to LiteralNode; an identifier isn't one.
        assertFailsWith<ClassCastException> {
            ComparisonNode(ComparisonOp.EQ, IdentifierNode("a"), IdentifierNode("b")).toJson()
        }
    }

    @Test fun comparisonWithLiteralLeftThrows() {
        // Symmetric: toJson casts left to IdentifierNode; a literal isn't one.
        assertFailsWith<ClassCastException> {
            ComparisonNode(ComparisonOp.EQ, DoubleNode(1.0), DoubleNode(2.0)).toJson()
        }
    }

    @Test fun comparisonAgainstIdentifierFromParsedExpressionExplodesAtEncoding() {
        // `a == b` parses fine but blows up when ComparisonNode.toJson casts `b` to LiteralNode.
        val parsed = ParserImpl().parse(LexerImpl().tokenize("a == b"))
        assertFailsWith<ClassCastException> { parsed.toJson() }
    }

    // ---------- LogicalNode ----------

    @Test fun logicalNodeAndShape() {
        val json = LogicalNode(LogicalOp.AND, listOf(
            ComparisonNode(ComparisonOp.EQ, IdentifierNode("a"), DoubleNode(1.0)),
            ComparisonNode(ComparisonOp.EQ, IdentifierNode("b"), DoubleNode(2.0)),
        )).toJson() as Map<*, *>
        assertEquals(setOf("and"), json.keys)
        assertEquals(2, (json["and"] as List<*>).size)
    }

    @Test fun logicalNodeOrShape() {
        val json = LogicalNode(LogicalOp.OR, emptyList()).toJson() as Map<*, *>
        assertEquals(setOf("or"), json.keys)
        assertEquals(0, (json["or"] as List<*>).size)
    }

    @Test fun logicalNodeWithIdentifierOperandSerialisesAsString() {
        // LogicalNode.toJson just calls toJson on each operand — so an identifier becomes its name.
        val json = LogicalNode(LogicalOp.AND, listOf(IdentifierNode("a"), IdentifierNode("b"))).toJson() as Map<*, *>
        assertEquals(listOf("a", "b"), json["and"])
    }

    // ---------- MethodCallNode ----------

    @Test fun methodCallWithLiteralArgument() {
        val json = MethodCallNode("contains", IdentifierNode("t"), StringNode("X")).toJson()
        assertEquals(mapOf("field" to "t", "op" to "contains", "value" to "X"), json)
    }

    @Test fun methodCallWithListArgumentUnwrapsLiteralItems() {
        val json = MethodCallNode("in", IdentifierNode("a"),
            ListValueNode(listOf(DoubleNode(1.0), DoubleNode(2.0))),
        ).toJson() as Map<*, *>
        assertEquals(listOf(1.0, 2.0), json["value"])
    }

    @Test fun methodCallWithIdentifierArgumentThrows() {
        // Identifier is neither a LiteralNode nor a ListValueNode → falls into the else error.
        assertFailsWith<IllegalStateException> {
            MethodCallNode("contains", IdentifierNode("t"), IdentifierNode("u")).toJson()
        }
    }

    @Test fun methodCallWithListContainingIdentifierThrows() {
        // ListValueNode unwrap casts each item to LiteralNode.
        assertFailsWith<ClassCastException> {
            MethodCallNode("in", IdentifierNode("a"),
                ListValueNode(listOf(IdentifierNode("x"))),
            ).toJson()
        }
    }

    @Test fun methodCallWithNonIdentifierTargetThrows() {
        // Cast of `target as IdentifierNode` fails for a literal target.
        assertFailsWith<ClassCastException> {
            MethodCallNode("contains", StringNode("foo"), StringNode("o")).toJson()
        }
    }

    @Test fun inWithIdentifierItemFromParsedExpressionExplodesAtEncoding() {
        // `a in [b]` parses, but ListValueNode unwrapping casts `b` to LiteralNode.
        val parsed = ParserImpl().parse(LexerImpl().tokenize("a in [b]"))
        assertFailsWith<ClassCastException> { parsed.toJson() }
    }

    // ---------- ListValueNode ----------

    @Test fun listValueNodeStandalone() {
        val out = ListValueNode(listOf(DoubleNode(1.0), DoubleNode(2.0))).toJson()
        assertEquals(listOf(1.0, 2.0), out)
    }

    @Test fun emptyListValueNode() {
        assertEquals(emptyList<Any>(), ListValueNode(emptyList()).toJson())
    }

    @Test fun listValueNodeWithIdentifierItemThrows() {
        assertFailsWith<ClassCastException> {
            ListValueNode(listOf(IdentifierNode("x"))).toJson()
        }
    }
}
