package com.voidstar.newspaper.conditionizer.nodes

import com.voidstar.newspaper.conditionizer.LexerImpl
import com.voidstar.newspaper.conditionizer.ParserImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

// ============================================================================
// JsonEncoder — primitives, escaping, pretty-printing, malformed inputs,
// and a few parser → encoder round-trips that exercise the full pipeline.
// ============================================================================

class JsonEncoderTest {

    private fun encodeParsed(expr: String, pretty: Boolean = false): String =
        JsonEncoder.encode(ParserImpl().parse(LexerImpl().tokenize(expr)).toJson(), pretty)

    // ---------- primitives ----------

    @Test fun encodeNull() = assertEquals("null", JsonEncoder.encode(null, false))
    @Test fun encodeTrue() = assertEquals("true", JsonEncoder.encode(true, false))
    @Test fun encodeFalse() = assertEquals("false", JsonEncoder.encode(false, false))

    @Test fun encodeIntAsInteger() = assertEquals("42", JsonEncoder.encode(42, false))
    @Test fun encodeLongAsInteger() = assertEquals("42", JsonEncoder.encode(42L, false))
    @Test fun encodeFloatWholeAsInteger() = assertEquals("1", JsonEncoder.encode(1.0f, false))
    @Test fun encodeDoubleWholeAsInteger() = assertEquals("8", JsonEncoder.encode(8.0, false))
    @Test fun encodeDoubleFractional() = assertEquals("3.14", JsonEncoder.encode(3.14, false))
    @Test fun encodeNegativeWholeNumber() = assertEquals("-5", JsonEncoder.encode(-5.0, false))
    @Test fun encodeZero() = assertEquals("0", JsonEncoder.encode(0.0, false))

    @Test fun encodeLargeWholeDoubleStaysAsInteger() {
        // A whole-valued double well within Long range must still render as an integer.
        assertEquals("1000000000000000", JsonEncoder.encode(1.0e15, false))
    }

    @Test fun encodeNanThrows() {
        assertFailsWith<IllegalStateException> { JsonEncoder.encode(Double.NaN, false) }
    }
    @Test fun encodePositiveInfinityThrows() {
        assertFailsWith<IllegalStateException> { JsonEncoder.encode(Double.POSITIVE_INFINITY, false) }
    }
    @Test fun encodeNegativeInfinityThrows() {
        assertFailsWith<IllegalStateException> { JsonEncoder.encode(Double.NEGATIVE_INFINITY, false) }
    }

    // ---------- string escaping ----------

    @Test fun encodeEmptyString() = assertEquals("\"\"", JsonEncoder.encode("", false))
    @Test fun encodePlainString() = assertEquals("\"hi\"", JsonEncoder.encode("hi", false))
    @Test fun encodeStringWithDoubleQuote() {
        assertEquals("\"a\\\"b\"", JsonEncoder.encode("a\"b", false))
    }
    @Test fun encodeStringWithBackslash() {
        assertEquals("\"a\\\\b\"", JsonEncoder.encode("a\\b", false))
    }
    @Test fun encodeStringWithNewline() {
        assertEquals("\"a\\nb\"", JsonEncoder.encode("a\nb", false))
    }
    @Test fun encodeStringWithCarriageReturn() {
        assertEquals("\"a\\rb\"", JsonEncoder.encode("a\rb", false))
    }
    @Test fun encodeStringWithTab() {
        assertEquals("\"a\\tb\"", JsonEncoder.encode("a\tb", false))
    }
    @Test fun encodeStringWithBackspace() {
        assertEquals("\"a\\bb\"", JsonEncoder.encode("a\bb", false))
    }
    @Test fun encodeStringWithLowControlCharIsUnicodeEscaped() {
        assertEquals("\"\\u0001\"", JsonEncoder.encode("\u0001", false))
    }
    @Test fun encodeStringWithHighControlCharIsUnicodeEscaped() {
        // 0x1F is the last char in the < 0x20 range.
        assertEquals("\"\\u001f\"", JsonEncoder.encode("\u001F", false))
    }
    @Test fun encodeStringWithDeleteCharIsLiteral() {
        // 0x7F (DEL) is above the < 0x20 threshold so it's emitted as-is.
        assertEquals("\"\u007F\"", JsonEncoder.encode("\u007F", false))
    }
    @Test fun encodeStringWithUnicodeAboveAsciiIsLiteral() {
        assertEquals("\"héllo\"", JsonEncoder.encode("héllo", false))
    }

    // ---------- collections ----------

    @Test fun encodeEmptyMapAlwaysShortForm() {
        assertEquals("{}", JsonEncoder.encode(emptyMap<String, Any>(), pretty = false))
        assertEquals("{}", JsonEncoder.encode(emptyMap<String, Any>(), pretty = true))
    }
    @Test fun encodeEmptyListAlwaysShortForm() {
        assertEquals("[]", JsonEncoder.encode(emptyList<Any>(), pretty = false))
        assertEquals("[]", JsonEncoder.encode(emptyList<Any>(), pretty = true))
    }
    @Test fun encodeMapPreservesInsertionOrder() {
        val m = linkedMapOf("z" to 1, "a" to 2, "m" to 3)
        assertEquals("{\"z\":1,\"a\":2,\"m\":3}", JsonEncoder.encode(m, false))
    }
    @Test fun encodeNestedMap() {
        val m = linkedMapOf("a" to linkedMapOf("b" to 1))
        assertEquals("{\"a\":{\"b\":1}}", JsonEncoder.encode(m, false))
    }
    @Test fun encodeListWithMixedTypes() {
        assertEquals(
            "[1,\"x\",true,null]",
            JsonEncoder.encode(listOf(1, "x", true, null), false),
        )
    }
    @Test fun encodeMapKeysAreCoercedViaToString() {
        val m = linkedMapOf<Any, String>(1 to "one", true to "yep")
        assertEquals("{\"1\":\"one\",\"true\":\"yep\"}", JsonEncoder.encode(m, false))
    }
    @Test fun encodeUnsupportedValueTypeThrows() {
        assertFailsWith<IllegalStateException> { JsonEncoder.encode('x', false) }
    }
    @Test fun encodeUnsupportedValueInListThrows() {
        assertFailsWith<IllegalStateException> { JsonEncoder.encode(listOf('x'), false) }
    }
    @Test fun encodeUnsupportedValueInMapThrows() {
        assertFailsWith<IllegalStateException> { JsonEncoder.encode(mapOf("k" to 'x'), false) }
    }

    // ---------- pretty printing ----------

    @Test fun prettyMapHasIndentation() {
        assertEquals("{\n  \"a\" : 1\n}", JsonEncoder.encode(linkedMapOf("a" to 1), true))
    }
    @Test fun prettyListHasIndentation() {
        assertEquals("[\n  1,\n  2\n]", JsonEncoder.encode(listOf(1, 2), true))
    }
    @Test fun prettyNestedIndentsCorrectly() {
        assertEquals(
            "{\n  \"a\" : [\n    1,\n    2\n  ]\n}",
            JsonEncoder.encode(linkedMapOf("a" to listOf(1, 2)), true),
        )
    }
    @Test fun prettyAndCompactEncodeSameStructure() {
        // Strip whitespace from pretty output and compare with compact.
        val pretty = JsonEncoder.encode(linkedMapOf("a" to listOf(1, 2)), true)
        val compact = JsonEncoder.encode(linkedMapOf("a" to listOf(1, 2)), false)
        assertEquals(compact, pretty.filterNot { it.isWhitespace() })
    }

    // ---------- end-to-end round trips ----------

    @Test fun encodeParsedComparisonWholeNumberRendersAsInt() {
        assertEquals("{\"field\":\"a\",\"op\":\"eq\",\"value\":1}", encodeParsed("a == 1"))
    }
    @Test fun encodeParsedComparisonFractionalNumberPreserved() {
        assertEquals("{\"field\":\"a\",\"op\":\"eq\",\"value\":1.5}", encodeParsed("a == 1.5"))
    }
    @Test fun encodeParsedStringValueIsQuoted() {
        assertEquals("{\"field\":\"a\",\"op\":\"eq\",\"value\":\"hi\"}", encodeParsed("a == 'hi'"))
    }
    @Test fun encodeParsedBooleanValue() {
        assertEquals("{\"field\":\"a\",\"op\":\"eq\",\"value\":true}", encodeParsed("a == true"))
    }
    @Test fun encodeParsedNullValue() {
        assertEquals("{\"field\":\"a\",\"op\":\"eq\",\"value\":null}", encodeParsed("a == null"))
    }
    @Test fun encodeParsedContainsCall() {
        assertEquals(
            "{\"field\":\"tag\",\"op\":\"contains\",\"value\":\"X\"}",
            encodeParsed("tag.contains('X')"),
        )
    }
    @Test fun encodeParsedInWithList() {
        assertEquals(
            "{\"field\":\"a\",\"op\":\"in\",\"value\":[1,2,3]}",
            encodeParsed("a in [1, 2, 3]"),
        )
    }
    @Test fun encodeParsedNestedAndOr() {
        assertEquals(
            "{\"and\":[{\"field\":\"article.id\",\"op\":\"gt\",\"value\":8}," +
                "{\"field\":\"article.tag\",\"op\":\"contains\",\"value\":\"X\"}]}",
            encodeParsed("article.id > 8 && article.tag.contains('X')"),
        )
    }
    @Test fun encodeParsedPrettyHasNewlinesAndTwoSpaceIndent() {
        val out = encodeParsed("a == 1", pretty = true)
        assertTrue(out.contains("\n"))
        assertTrue(out.contains("  \"field\""))
    }
    @Test fun encodeParsedBackslashesAreDoubleEscaped() {
        // The lexer never unescapes, so `\b` in the source survives as two literal chars and
        // the encoder dutifully escapes the backslash to "\\\\".
        val out = encodeParsed("a == 'a\\b'")
        assertTrue(out.contains("\\\\"), "expected escaped backslash, got: $out")
    }
    @Test fun exampleExpressionsAllRoundTripToNonEmptyJson() {
        val expressions = listOf(
            "article.id > 8 && article.tag.contains('X')",
            "(article.id == 5 || article.id > 10) && article.tag.contains('Kotlin')",
            "article.status != 'archived' && article.views >= 100",
            "article.id in [1, 2, 3] && article.tag.contains('X')",
            "article.author.name == 'John' && article.tags.contains('featured')",
        )
        expressions.forEach { expr ->
            val json = encodeParsed(expr)
            assertTrue(json.isNotEmpty(), "empty JSON for: $expr")
        }
    }
}
