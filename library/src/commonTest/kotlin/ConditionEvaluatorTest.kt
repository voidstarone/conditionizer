package com.voidstar.newspaper.conditionizer

import com.voidstar.newspaper.conditionizer.mocks.Guid
import com.voidstar.newspaper.conditionizer.mocks.UtcDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ConditionEvaluatorTest {

    private data class Doc(
        val id: Guid,
        val title: String,
        val lastUpdated: UtcDate,
        val authorNames: List<String>,
        val contentIds: List<Guid>,
    )

    private val g1 = Guid("11111111-1111-1111-1111-111111111111")
    private val g2 = Guid("22222222-2222-2222-2222-222222222222")
    private val g3 = Guid("33333333-3333-3333-3333-333333333333")
    private val blockId = Guid("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa")

    private val a1 = Doc(
        id = g1,
        title = "Markets rally as rates hold",
        lastUpdated = UtcDate("2023-01-15T00:00:00Z"),
        authorNames = listOf("Jordan Reyes"),
        contentIds = listOf(blockId),
    )
    private val a2 = Doc(
        id = g2,
        title = "Climate summit reaches agreement",
        lastUpdated = UtcDate("2024-06-20T00:00:00Z"),
        authorNames = emptyList(),
        contentIds = listOf(blockId),
    )
    private val a3 = Doc(
        id = g3,
        title = "Elections held nationwide",
        lastUpdated = UtcDate("2024-11-05T00:00:00Z"),
        authorNames = emptyList(),
        contentIds = listOf(blockId),
    )

    private val resolver = FieldResolver<Doc> { doc, path ->
        when (path) {
            "article.id" -> FieldValue.Guid(doc.id.value)
            "article.title" -> FieldValue.Text(doc.title)
            "article.lastUpdated" -> FieldValue.Date(doc.lastUpdated.value)
            "article.authorNames" -> FieldValue.TextList(doc.authorNames)
            "article.contentIds" -> FieldValue.GuidList(doc.contentIds.map { it.value })
            else -> FieldValue.Missing
        }
    }

    private val evaluator: ConditionEvaluator<Doc> = ConditionEvaluatorImpl(resolver)

    // ---------- string equality ----------

    @Test fun stringEqualsMatchesExactly() {
        val c = Conditionizer.condition("article.title == 'Markets rally as rates hold'")
        assertTrue(evaluator.evaluate(c, a1))
        assertFalse(evaluator.evaluate(c, a2))
    }

    @Test fun stringNotEqualsInvertsMatch() {
        val c = Conditionizer.condition("article.title != 'Markets rally as rates hold'")
        assertFalse(evaluator.evaluate(c, a1))
        assertTrue(evaluator.evaluate(c, a2))
    }

    // ---------- Guid coercion ----------

    @Test fun guidStringIsCoercedForEquality() {
        val c = Conditionizer.condition("article.id == '11111111-1111-1111-1111-111111111111'")
        assertTrue(evaluator.evaluate(c, a1))
        assertFalse(evaluator.evaluate(c, a2))
    }

    @Test fun malformedGuidStringDoesNotMatch() {
        val c = Conditionizer.condition("article.id == 'not-a-guid'")
        assertFalse(evaluator.evaluate(c, a1))
    }

    @Test fun inOperatorWithGuidCoercion() {
        val c = Conditionizer.condition(
            "article.id in [" +
                "'11111111-1111-1111-1111-111111111111'," +
                "'99999999-9999-9999-9999-999999999999'" +
                "]",
        )
        assertTrue(evaluator.evaluate(c, a1))
        assertFalse(evaluator.evaluate(c, a2))
    }

    // ---------- UtcDate coercion and ordering ----------

    @Test fun utcDateStringIsCoercedForEquality() {
        val c = Conditionizer.condition("article.lastUpdated == '2023-01-15T00:00:00Z'")
        assertTrue(evaluator.evaluate(c, a1))
        assertFalse(evaluator.evaluate(c, a2))
    }

    @Test fun utcDateGreaterThan() {
        val c = Conditionizer.condition("article.lastUpdated > '2023-06-01T00:00:00Z'")
        assertFalse(evaluator.evaluate(c, a1))
        assertTrue(evaluator.evaluate(c, a2))
        assertTrue(evaluator.evaluate(c, a3))
    }

    @Test fun utcDateLessThanOrEqual() {
        val c = Conditionizer.condition("article.lastUpdated <= '2024-06-20T00:00:00Z'")
        assertTrue(evaluator.evaluate(c, a1))
        assertTrue(evaluator.evaluate(c, a2))
        assertFalse(evaluator.evaluate(c, a3))
    }

    @Test fun orderComparisonWithUncoerceableStringThrows() {
        val c = Conditionizer.condition("article.lastUpdated > 'not-a-date'")
        assertFailsWith<IllegalArgumentException> { evaluator.evaluate(c, a1) }
    }

    // ---------- contains: substring on strings ----------

    @Test fun stringContainsIsSubstring() {
        val c = Conditionizer.condition("article.title.contains('rally')")
        assertTrue(evaluator.evaluate(c, a1))
        assertFalse(evaluator.evaluate(c, a2))
    }

    @Test fun stringContainsIsCaseSensitive() {
        val c = Conditionizer.condition("article.title.contains('RALLY')")
        assertFalse(evaluator.evaluate(c, a1))
    }

    @Test fun stringContainsEmptyAlwaysMatches() {
        val c = Conditionizer.condition("article.title.contains('')")
        assertTrue(evaluator.evaluate(c, a1))
        assertTrue(evaluator.evaluate(c, a2))
    }

    // ---------- contains: membership on collections ----------

    @Test fun listContainsIsMembershipWithCoercion() {
        val c = Conditionizer.condition(
            "article.contentIds.contains('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa')",
        )
        assertTrue(evaluator.evaluate(c, a1))
    }

    @Test fun listContainsReturnsFalseWhenMissing() {
        val c = Conditionizer.condition(
            "article.contentIds.contains('99999999-9999-9999-9999-999999999999')",
        )
        assertFalse(evaluator.evaluate(c, a1))
    }

    @Test fun listContainsReturnsFalseWhenNeedleUncoerceable() {
        val c = Conditionizer.condition("article.contentIds.contains('not-a-guid')")
        assertFalse(evaluator.evaluate(c, a1))
    }

    @Test fun authorNamesContainsMatchesArticleWithThatAuthor() {
        val c = Conditionizer.condition("article.authorNames.contains('Jordan Reyes')")
        assertTrue(evaluator.evaluate(c, a1))
        assertFalse(evaluator.evaluate(c, a2))
        assertFalse(evaluator.evaluate(c, a3))
    }

    // ---------- composite expressions ----------

    @Test fun andOfMultipleClauses() {
        val c = Conditionizer.condition(
            "article.title == 'Markets rally as rates hold' && " +
                "article.id == '11111111-1111-1111-1111-111111111111'",
        )
        assertTrue(evaluator.evaluate(c, a1))
        assertFalse(evaluator.evaluate(c, a2))
    }

    @Test fun orOfMultipleClauses() {
        val c = Conditionizer.condition(
            "article.title == 'nope' || article.title == 'Climate summit reaches agreement'",
        )
        assertFalse(evaluator.evaluate(c, a1))
        assertTrue(evaluator.evaluate(c, a2))
    }

    @Test fun andShortCircuitsOnFirstFalse() {
        val c = Conditionizer.condition(
            "article.title == 'nope' && article.lastUpdated > 'not-a-date'",
        )
        assertFalse(evaluator.evaluate(c, a1))
    }

    @Test fun orShortCircuitsOnFirstTrue() {
        val c = Conditionizer.condition(
            "article.title == 'Markets rally as rates hold' || " +
                "article.lastUpdated > 'not-a-date'",
        )
        assertTrue(evaluator.evaluate(c, a1))
    }

    @Test fun precedenceMatchesParser() {
        val c = Conditionizer.condition(
            "article.title == 'Markets rally as rates hold' || " +
                "article.title == 'nope' && " +
                "article.id == '11111111-1111-1111-1111-111111111111'",
        )
        assertTrue(evaluator.evaluate(c, a1))
        assertFalse(evaluator.evaluate(c, a2))
    }

    // ---------- Missing / null handling ----------

    @Test fun unknownFieldEqualsNullIsTrue() {
        val c = Conditionizer.condition("article.nonexistent == null")
        assertTrue(evaluator.evaluate(c, a1))
    }

    @Test fun unknownFieldEqualsLiteralIsFalse() {
        val c = Conditionizer.condition("article.nonexistent == 'x'")
        assertFalse(evaluator.evaluate(c, a1))
    }

    @Test fun orderComparisonOnUnknownFieldThrows() {
        val c = Conditionizer.condition("article.nonexistent > '2023-01-01T00:00:00Z'")
        assertFailsWith<IllegalArgumentException> { evaluator.evaluate(c, a1) }
    }

    // ---------- filter over a list ----------

    @Test fun filterReturnsMatchingArticlesInOrder() {
        val c = Conditionizer.condition("article.lastUpdated > '2024-01-01T00:00:00Z'")
        assertEquals(listOf(a2, a3), evaluator.filter(listOf(a1, a2, a3), c))
    }

    @Test fun filterOnEmptyListReturnsEmpty() {
        val c = Conditionizer.condition("article.title == 'anything'")
        assertEquals(emptyList(), evaluator.filter(emptyList(), c))
    }

    @Test fun emptyExpressionMatchesEverything() {
        val c = Conditionizer.condition("")
        assertEquals(listOf(a1, a2, a3), evaluator.filter(listOf(a1, a2, a3), c))
    }

    // ---------- DI: custom resolver ----------

    @Test fun customResolverIsUsed() {
        val constResolver = FieldResolver<Doc> { _, _ -> FieldValue.Text("constant") }
        val constEvaluator = ConditionEvaluatorImpl(constResolver)
        val c = Conditionizer.condition("article.title == 'constant'")
        assertTrue(constEvaluator.evaluate(c, a1))
    }
}
