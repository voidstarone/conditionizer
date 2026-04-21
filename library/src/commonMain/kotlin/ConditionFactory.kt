package com.example.newspaper.conditionizer

public interface ConditionFactory {
    public fun create(expression: String): Conditionizer.Condition
}
