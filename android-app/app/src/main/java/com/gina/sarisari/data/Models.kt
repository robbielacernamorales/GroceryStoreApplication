package com.gina.sarisari.data

data class SaleLineInput(
    val itemId: String,
    val quantity: Int,
    val note: String = ""
)

data class RevenueSummary(
    val gross: Double,
    val cost: Double,
    val net: Double,
    val lineCount: Int
)

data class InventoryReportRow(
    val itemId: String,
    val itemName: String,
    val category: String,
    val quantity: Int,
    val costPrice: Double,
    val sellingPrice: Double,
    val stockValue: Double,
    val potentialRevenue: Double,
    val lowStock: Boolean
)

data class LoginResult(
    val success: Boolean,
    val role: String = "",
    val message: String = ""
)
