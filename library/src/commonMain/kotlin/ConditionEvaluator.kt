package com.voidstar.newspaper.conditionizer

interface ConditionEvaluator<T> {
    fun evaluate(condition: Conditionizer.Condition, item: T): Boolean
    fun filter(items: List<T>, condition: Conditionizer.Condition): List<T>
}
