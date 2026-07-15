package com.voidstar.newspaper.conditionizer.mocks

data class Product(
    val id: Guid,
    val sku: String,
    val title: String,
    val category: Category,
    val priceCents: Int,
    val inStock: Boolean,
    val stockCount: Int,
    val rating: Double,
    val reviewCount: Int,
    val tags: List<String>,
    val relatedProductIds: List<Guid>,
    val createdAt: UtcDate,
    val vendor: Vendor,
)

data class Category(
    val id: Guid,
    val name: String,
    val parentName: String?,
)

data class Vendor(
    val id: Guid,
    val name: String,
    val verified: Boolean,
    val country: String,
)
