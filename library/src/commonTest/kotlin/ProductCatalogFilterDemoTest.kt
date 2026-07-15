package com.voidstar.newspaper.conditionizer

import com.voidstar.newspaper.conditionizer.mocks.Category
import com.voidstar.newspaper.conditionizer.mocks.Guid
import com.voidstar.newspaper.conditionizer.mocks.Product
import com.voidstar.newspaper.conditionizer.mocks.UtcDate
import com.voidstar.newspaper.conditionizer.mocks.Vendor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProductCatalogFilterDemoTest {

    private val acmeVendor = Vendor(
        id = Guid("aaaaaaaa-1111-1111-1111-111111111111"),
        name = "Acme",
        verified = true,
        country = "US",
    )
    private val globexVendor = Vendor(
        id = Guid("bbbbbbbb-2222-2222-2222-222222222222"),
        name = "Globex",
        verified = false,
        country = "DE",
    )
    private val initechVendor = Vendor(
        id = Guid("cccccccc-3333-3333-3333-333333333333"),
        name = "Initech",
        verified = true,
        country = "JP",
    )

    private val kitchen = Category(
        id = Guid("11111111-aaaa-aaaa-aaaa-aaaaaaaaaaaa"),
        name = "Kitchen",
        parentName = "Home",
    )
    private val office = Category(
        id = Guid("22222222-aaaa-aaaa-aaaa-aaaaaaaaaaaa"),
        name = "Office",
        parentName = "Work",
    )
    private val outdoors = Category(
        id = Guid("33333333-aaaa-aaaa-aaaa-aaaaaaaaaaaa"),
        name = "Outdoors",
        parentName = null,
    )

    private val kettle = Product(
        id = Guid("00000000-0000-0000-0000-00000000000a"),
        sku = "KET-001",
        title = "Electric Kettle 1.7L",
        category = kitchen,
        priceCents = 3999,
        inStock = true,
        stockCount = 120,
        rating = 4.6,
        reviewCount = 812,
        tags = listOf("kitchen", "appliance", "sale"),
        relatedProductIds = listOf(Guid("00000000-0000-0000-0000-00000000000b")),
        createdAt = UtcDate("2024-02-14T00:00:00Z"),
        vendor = acmeVendor,
    )
    private val toaster = Product(
        id = Guid("00000000-0000-0000-0000-00000000000b"),
        sku = "TOA-002",
        title = "4-Slice Toaster",
        category = kitchen,
        priceCents = 5499,
        inStock = false,
        stockCount = 0,
        rating = 4.1,
        reviewCount = 220,
        tags = listOf("kitchen", "appliance"),
        relatedProductIds = listOf(Guid("00000000-0000-0000-0000-00000000000a")),
        createdAt = UtcDate("2023-11-02T00:00:00Z"),
        vendor = globexVendor,
    )
    private val deskLamp = Product(
        id = Guid("00000000-0000-0000-0000-00000000000c"),
        sku = "LMP-003",
        title = "LED Desk Lamp",
        category = office,
        priceCents = 2999,
        inStock = true,
        stockCount = 45,
        rating = 4.8,
        reviewCount = 1500,
        tags = listOf("office", "lighting", "sale"),
        relatedProductIds = emptyList(),
        createdAt = UtcDate("2025-01-10T00:00:00Z"),
        vendor = initechVendor,
    )
    private val chair = Product(
        id = Guid("00000000-0000-0000-0000-00000000000d"),
        sku = "CHR-004",
        title = "Ergonomic Office Chair",
        category = office,
        priceCents = 34900,
        inStock = true,
        stockCount = 12,
        rating = 4.3,
        reviewCount = 98,
        tags = listOf("office", "furniture"),
        relatedProductIds = emptyList(),
        createdAt = UtcDate("2024-08-20T00:00:00Z"),
        vendor = acmeVendor,
    )
    private val tent = Product(
        id = Guid("00000000-0000-0000-0000-00000000000e"),
        sku = "TNT-005",
        title = "2-Person Backpacking Tent",
        category = outdoors,
        priceCents = 18999,
        inStock = true,
        stockCount = 7,
        rating = 4.9,
        reviewCount = 640,
        tags = listOf("outdoors", "camping", "sale"),
        relatedProductIds = emptyList(),
        createdAt = UtcDate("2025-03-01T00:00:00Z"),
        vendor = initechVendor,
    )
    private val headlamp = Product(
        id = Guid("00000000-0000-0000-0000-00000000000f"),
        sku = "HDL-006",
        title = "Rechargeable Headlamp",
        category = outdoors,
        priceCents = 2499,
        inStock = false,
        stockCount = 0,
        rating = 3.9,
        reviewCount = 45,
        tags = listOf("outdoors", "lighting"),
        relatedProductIds = emptyList(),
        createdAt = UtcDate("2023-06-15T00:00:00Z"),
        vendor = globexVendor,
    )

    private val catalog = listOf(kettle, toaster, deskLamp, chair, tent, headlamp)

    private val resolver = FieldResolver<Product> { p, path ->
        when (path) {
            "product.id" -> FieldValue.Guid(p.id.value)
            "product.sku" -> FieldValue.Text(p.sku)
            "product.title" -> FieldValue.Text(p.title)
            "product.priceCents" -> FieldValue.Number(p.priceCents.toDouble())
            "product.inStock" -> FieldValue.Bool(p.inStock)
            "product.stockCount" -> FieldValue.Number(p.stockCount.toDouble())
            "product.rating" -> FieldValue.Number(p.rating)
            "product.reviewCount" -> FieldValue.Number(p.reviewCount.toDouble())
            "product.tags" -> FieldValue.TextList(p.tags)
            "product.relatedProductIds" -> FieldValue.GuidList(p.relatedProductIds.map { it.value })
            "product.createdAt" -> FieldValue.Date(p.createdAt.value)
            "product.category.id" -> FieldValue.Guid(p.category.id.value)
            "product.category.name" -> FieldValue.Text(p.category.name)
            "product.category.parentName" ->
                p.category.parentName?.let { FieldValue.Text(it) } ?: FieldValue.NullValue
            "product.vendor.id" -> FieldValue.Guid(p.vendor.id.value)
            "product.vendor.name" -> FieldValue.Text(p.vendor.name)
            "product.vendor.verified" -> FieldValue.Bool(p.vendor.verified)
            "product.vendor.country" -> FieldValue.Text(p.vendor.country)
            else -> FieldValue.Missing
        }
    }

    private val evaluator: ConditionEvaluator<Product> = ConditionEvaluatorImpl(resolver)

    private fun filterSkus(expression: String): List<String> =
        evaluator.filter(catalog, Conditionizer.condition(expression)).map { it.sku }

    // ---------- single-predicate filters ----------

    @Test fun filterByCategoryName() {
        assertEquals(listOf("LMP-003", "CHR-004"), filterSkus("product.category.name == 'Office'"))
    }

    @Test fun filterByInStockBoolean() {
        assertEquals(
            listOf("KET-001", "LMP-003", "CHR-004", "TNT-005"),
            filterSkus("product.inStock == true"),
        )
    }

    @Test fun filterByPriceRange() {
        assertEquals(
            listOf("KET-001", "TOA-002", "LMP-003", "HDL-006"),
            filterSkus("product.priceCents < 10000"),
        )
    }

    @Test fun filterByRatingFloor() {
        assertEquals(
            listOf("KET-001", "LMP-003", "TNT-005"),
            filterSkus("product.rating >= 4.5"),
        )
    }

    @Test fun filterByTagMembership() {
        assertEquals(
            listOf("KET-001", "LMP-003", "TNT-005"),
            filterSkus("product.tags.contains('sale')"),
        )
    }

    @Test fun filterBySubstringInTitle() {
        assertEquals(
            listOf("LMP-003", "HDL-006"),
            filterSkus("product.title.contains('lamp') || product.title.contains('Lamp')"),
        )
    }

    @Test fun filterByVendorCountryInSet() {
        assertEquals(
            listOf("LMP-003", "TNT-005"),
            filterSkus("product.vendor.country in ['JP', 'KR']"),
        )
    }

    @Test fun filterByNullableNestedField() {
        assertEquals(
            listOf("TNT-005", "HDL-006"),
            filterSkus("product.category.parentName == null"),
        )
    }

    // ---------- composite filters ----------

    @Test fun filterInStockSaleItemsUnderFortyDollars() {
        assertEquals(
            listOf("KET-001", "LMP-003"),
            filterSkus(
                "product.inStock == true && " +
                    "product.tags.contains('sale') && " +
                    "product.priceCents < 4000",
            ),
        )
    }

    @Test fun filterVerifiedVendorHighRatingOrBestsellers() {
        // Verified vendor AND (rating >= 4.5 OR reviewCount > 1000)
        assertEquals(
            listOf("KET-001", "LMP-003", "TNT-005"),
            filterSkus(
                "product.vendor.verified == true && " +
                    "(product.rating >= 4.5 || product.reviewCount > 1000)",
            ),
        )
    }

    @Test fun filterRecentOfficeOrOutdoors() {
        assertEquals(
            listOf("LMP-003", "CHR-004", "TNT-005"),
            filterSkus(
                "product.createdAt >= '2024-01-01T00:00:00Z' && " +
                    "product.category.name in ['Office', 'Outdoors']",
            ),
        )
    }

    @Test fun filterLowStockButStillAvailable() {
        // In stock and running low — a "restock soon" query.
        assertEquals(
            listOf("LMP-003", "CHR-004", "TNT-005"),
            filterSkus("product.inStock == true && product.stockCount < 50 && product.stockCount > 0"),
        )
    }

    @Test fun filterExcludesUnverifiedOutdoorGear() {
        // Outdoors category, excluding unverified vendors.
        assertEquals(
            listOf("TNT-005"),
            filterSkus(
                "product.category.name == 'Outdoors' && product.vendor.verified == true",
            ),
        )
    }

    @Test fun filterRelatedProductLookup() {
        // Products that list the kettle as a related product.
        assertEquals(
            listOf("TOA-002"),
            filterSkus("product.relatedProductIds.contains('00000000-0000-0000-0000-00000000000a')"),
        )
    }

    // ---------- edge cases on the list itself ----------

    @Test fun emptyExpressionMatchesEverything() {
        assertEquals(catalog.size, evaluator.filter(catalog, Conditionizer.condition("")).size)
    }

    @Test fun impossiblePredicateMatchesNothing() {
        assertTrue(filterSkus("product.priceCents < 0").isEmpty())
    }
}
