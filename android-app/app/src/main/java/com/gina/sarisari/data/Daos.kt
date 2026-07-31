package com.gina.sarisari.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update

@Dao
interface UserDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(user: UserEntity)

    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    suspend fun getByUsername(username: String): UserEntity?

    @Query("SELECT * FROM users ORDER BY username")
    suspend fun listUsers(): List<UserEntity>

    @Update
    suspend fun update(user: UserEntity)
}

@Dao
interface InventoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: InventoryItemEntity)

    @Query("SELECT * FROM inventory ORDER BY itemName")
    suspend fun listItems(): List<InventoryItemEntity>

    @Query("SELECT * FROM inventory WHERE itemId = :itemId LIMIT 1")
    suspend fun getById(itemId: String): InventoryItemEntity?

    @Update
    suspend fun update(item: InventoryItemEntity)
}

@Dao
interface SalesDao {
    @Insert
    suspend fun insertSale(sale: SaleEntity)

    @Insert
    suspend fun insertLines(lines: List<SaleLineEntity>)

    @Query("SELECT * FROM sale_lines")
    suspend fun listLines(): List<SaleLineEntity>

    @Query(
        """
        SELECT l.*
        FROM sale_lines l
        INNER JOIN sales s ON s.saleId = l.saleId
        WHERE s.timestamp BETWEEN :startTs AND :endTs
        ORDER BY s.timestamp DESC
        """
    )
    suspend fun listLinesBetween(startTs: Long, endTs: Long): List<SaleLineEntity>
}

@Dao
interface SettingsDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(setting: SettingEntity)

    @Query("SELECT * FROM settings WHERE key = :key LIMIT 1")
    suspend fun get(key: String): SettingEntity?
}

@Dao
interface ReportsDao {
    @Query(
        """
        SELECT l.*
        FROM sale_lines l
        INNER JOIN sales s ON s.saleId = l.saleId
        ORDER BY s.timestamp DESC
        LIMIT :limit
        """
    )
    suspend fun recentLines(limit: Int): List<SaleLineEntity>
}
