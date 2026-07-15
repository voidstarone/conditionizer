package com.voidstar.newspaper.conditionizer

import com.voidstar.newspaper.conditionizer.nodes.ASTNode
import com.voidstar.newspaper.conditionizer.nodes.BooleanNode
import com.voidstar.newspaper.conditionizer.nodes.ComparisonNode
import com.voidstar.newspaper.conditionizer.nodes.ComparisonOp
import com.voidstar.newspaper.conditionizer.nodes.IdentifierNode
import com.voidstar.newspaper.conditionizer.nodes.ListValueNode
import com.voidstar.newspaper.conditionizer.nodes.LiteralNode
import com.voidstar.newspaper.conditionizer.nodes.LogicalNode
import com.voidstar.newspaper.conditionizer.nodes.LogicalOp
import com.voidstar.newspaper.conditionizer.nodes.MethodCallNode

class ConditionEvaluatorImpl<T>(
    private val resolver: FieldResolver<T>,
) : ConditionEvaluator<T> {

    override fun evaluate(condition: Conditionizer.Condition, item: T): Boolean =
        eval(condition.ast, item)

    override fun filter(items: List<T>, condition: Conditionizer.Condition): List<T> =
        items.filter { evaluate(condition, it) }

    private fun eval(node: ASTNode, item: T): Boolean = when (node) {
        is BooleanNode -> node.booleanValue
        is LogicalNode -> when (node.op) {
            LogicalOp.AND -> node.operands.all { eval(it, item) }
            LogicalOp.OR -> node.operands.any { eval(it, item) }
        }
        is ComparisonNode -> evalComparison(node, item)
        is MethodCallNode -> evalMethodCall(node, item)
        else -> throw IllegalArgumentException("Cannot evaluate as boolean: $node")
    }

    private fun evalComparison(node: ComparisonNode, item: T): Boolean {
        val field = resolveField(node.left, item)
        val literal = literalOf(node.right)
        return when (node.op) {
            ComparisonOp.EQ -> matches(field, literal)
            ComparisonOp.NEQ -> !matches(field, literal)
            ComparisonOp.GT -> compareValues(field, literal) > 0
            ComparisonOp.GTE -> compareValues(field, literal) >= 0
            ComparisonOp.LT -> compareValues(field, literal) < 0
            ComparisonOp.LTE -> compareValues(field, literal) <= 0
        }
    }

    private fun evalMethodCall(node: MethodCallNode, item: T): Boolean {
        val field = resolveField(node.target, item)
        return when (node.method) {
            "contains" -> containsValue(field, literalOf(node.argument))
            "in" -> {
                val items = (node.argument as ListValueNode).items.map { literalOf(it) }
                items.any { matches(field, it) }
            }
            else -> throw IllegalArgumentException("Unknown method: ${node.method}")
        }
    }

    private fun resolveField(node: ASTNode, item: T): FieldValue {
        val identifier = node as? IdentifierNode
            ?: throw IllegalArgumentException("Expected field identifier, got: $node")
        return resolver.resolve(item, identifier.name)
    }

    private fun literalOf(node: ASTNode): Any? = when (node) {
        is LiteralNode -> node.rawValue
        else -> throw IllegalArgumentException("Expected literal, got: $node")
    }

    // ---------- equality ----------

    private fun matches(field: FieldValue, literal: Any?): Boolean = when (field) {
        FieldValue.Missing,
        FieldValue.NullValue -> literal == null
        is FieldValue.Text -> literal is String && field.value == literal
        is FieldValue.Number -> literal is Number && field.value == literal.toDouble()
        is FieldValue.Bool -> literal is Boolean && field.value == literal
        is FieldValue.Date -> literal is String && field.value == parseDateOrNull(literal)
        is FieldValue.Guid -> literal is String && field.value == parseGuidOrNull(literal)
        // Lists do not equal scalar literals; use `contains` or `in`.
        is FieldValue.TextList,
        is FieldValue.GuidList -> false
    }

    // ---------- ordering ----------

    private fun compareValues(field: FieldValue, literal: Any?): Int = when (field) {
        FieldValue.Missing -> orderError("missing field")
        FieldValue.NullValue -> orderError("null value")
        is FieldValue.Text -> {
            require(literal is String) { "Cannot order Text against non-string literal" }
            field.value.compareTo(literal)
        }
        is FieldValue.Number -> {
            require(literal is Number) { "Cannot order Number against non-numeric literal" }
            field.value.compareTo(literal.toDouble())
        }
        is FieldValue.Date -> {
            require(literal is String) { "Cannot order Date against non-string literal" }
            val parsed = parseDateOrNull(literal)
                ?: throw IllegalArgumentException("Invalid ISO 8601 in literal: $literal")
            field.value.compareTo(parsed)
        }
        is FieldValue.Bool -> orderError("Bool")
        is FieldValue.Guid -> orderError("Guid")
        is FieldValue.TextList,
        is FieldValue.GuidList -> orderError("list")
    }

    private fun orderError(what: String): Nothing =
        throw IllegalArgumentException("Cannot order-compare $what")

    // ---------- contains (substring for strings, membership for lists) ----------

    private fun containsValue(field: FieldValue, needle: Any?): Boolean = when (field) {
        FieldValue.Missing,
        FieldValue.NullValue -> false
        is FieldValue.Text -> needle is String && field.value.contains(needle)
        is FieldValue.TextList -> needle is String && needle in field.values
        is FieldValue.GuidList -> needle is String &&
            parseGuidOrNull(needle)?.let { it in field.values } == true
        is FieldValue.Number,
        is FieldValue.Bool,
        is FieldValue.Date,
        is FieldValue.Guid -> false
    }

    // ---------- string-literal coercion for the only two domain types we accept ----------

    private fun parseGuidOrNull(s: String): String? =
        if (GUID_REGEX.matches(s)) s else null

    private fun parseDateOrNull(s: String): String? =
        if (UTC_DATE_REGEX.matches(s)) s else null

    private companion object {
        private val GUID_REGEX = Regex(
            "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}",
            RegexOption.IGNORE_CASE,
        )
        private val UTC_DATE_REGEX = Regex(
            "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(?:\\.\\d+)?Z",
        )
    }
}
