package com.gina.sarisari.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val username: String,
    val passwordHash: String,
    val role: String,
    val isActive: Boolean,
    val createdAt: Long,
    val lastLogin: Long? = null
)

@Entity(tableName = "inventory")
data class InventoryItemEntity(
    @PrimaryKey val itemId: String,
    val itemName: String,
    val quantity: Int,
    val costPrice: Double,
    val sellingPrice: Double,
    val category: String,
    val updatedAt: Long
)

@Entity(tableName = "sales")
data class SaleEntity(
    @PrimaryKey val saleId: String,
    val timestamp: Long,
    val username: String,
    val note: String? = null
)

@Entity(
    tableName = "sale_lines",
    foreignKeys = [
        ForeignKey(
            entity = SaleEntity::class,
            parentColumns = ["saleId"],
            childColumns = ["saleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("saleId")]
)
data class SaleLineEntity(
    @PrimaryKey val lineId: String,
    val saleId: String,
    val itemId: String,
    val itemName: String,
    val quantity: Int,
    val costPrice: Double,
    val sellingPrice: Double,
    val gross: Double,
    val cost: Double,
    val net: Double,
    val note: String? = null
)

@Entity(tableName = "settings")
data class SettingEntity(
    @PrimaryKey val key: String,
    val value: String
)
