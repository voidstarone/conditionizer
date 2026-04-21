# conditionizer

A Kotlin Multiplatform library for parsing and evaluating boolean condition expressions against typed objects. I developed this for custom filtering; I want a standard syntax so I can validate it on the client side, send that up to the server, and use the same exact module to actually run it. Hence KMP

## What it does

Takes a string expression like:

```
article.title contains 'markets' && article.lastUpdated >= '2024-01-01T00:00:00Z'
```

...lexes it, parses it to an AST, and evaluates it against your objects via a `FieldResolver` you supply.

## Grammar

- **Comparison:** `==`, `!=`, `<`, `<=`, `>`, `>=`
- **Logical:** `&&`, `||`, parentheses for grouping
- **Methods:** `field contains value`, `field in [a, b, c]`
- **Literals:** strings (`'...'`), numbers, booleans, `null`
- **Coerced string literals:** ISO 8601 UTC dates and GUIDs

## Usage

```kotlin
data class Article(val title: String, val tags: List<String>)

val resolver = FieldResolver<Article> { item, path ->
    when (path) {
        "article.title" -> FieldValue.Text(item.title)
        "article.tags"  -> FieldValue.TextList(item.tags)
        else -> FieldValue.Missing
    }
}

val evaluator = ConditionEvaluatorImpl(resolver)
val condition = Conditionizer.condition("article.tags contains 'breaking'")

evaluator.evaluate(condition, article)      // Boolean
evaluator.filter(articles, condition)       // List<Article>
```

`FieldValue` variants: `Text`, `Number`, `Bool`, `Date`, `Guid`, `TextList`, `GuidList`, `NullValue`, `Missing`.

## Targets

JVM, Android, iOS (x64, arm64, simulator arm64), macOS (arm64), Linux (x64, arm64).

## Build

```
./gradlew :library:assemble
```

To run tests:

```
./gradlew :library:allTests
```
