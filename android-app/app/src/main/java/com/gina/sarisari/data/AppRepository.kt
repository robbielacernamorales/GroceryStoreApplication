package com.gina.sarisari.data

import android.content.Context
import androidx.room.withTransaction
import com.gina.sarisari.util.PasswordUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.File
import java.io.FileOutputStream
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.UUID

class AppRepository(private val db: AppDatabase) {
    private val userDao = db.userDao()
    private val inventoryDao = db.inventoryDao()
    private val salesDao = db.salesDao()
    private val settingsDao = db.settingsDao()
    private val reportsDao = db.reportsDao()

    suspend fun seedDefaults() = withContext(Dispatchers.IO) {
        val existing = userDao.getByUsername("yongsheng")
        if (existing == null) {
            userDao.upsert(
                UserEntity(
                    username = "yongsheng",
                    passwordHash = PasswordUtil.hash("yongsheng"),
                    role = "admin",
                    isActive = true,
                    createdAt = System.currentTimeMillis(),
                    lastLogin = null
                )
            )
        }

        if (settingsDao.get("store_name") == null) {
            settingsDao.upsert(SettingEntity("store_name", "Gina's Sari-Sari Store"))
        }

        if (settingsDao.get("inventory_threshold") == null) {
            settingsDao.upsert(SettingEntity("inventory_threshold", "10"))
        }
    }

    suspend fun login(username: String, password: String): LoginResult = withContext(Dispatchers.IO) {
        val user = userDao.getByUsername(username.trim()) ?: return@withContext LoginResult(false, message = "Invalid credentials")
        if (!user.isActive) return@withContext LoginResult(false, message = "User is inactive")
        if (!PasswordUtil.verify(password, user.passwordHash)) return@withContext LoginResult(false, message = "Invalid credentials")

        userDao.update(user.copy(lastLogin = System.currentTimeMillis()))
        LoginResult(true, role = user.role)
    }

    suspend fun addUser(username: String, password: String, role: String, isActive: Boolean): Boolean = withContext(Dispatchers.IO) {
        val key = username.trim().lowercase()
        if (key.isBlank()) return@withContext false
        if (userDao.getByUsername(key) != null) return@withContext false

        userDao.upsert(
            UserEntity(
                username = key,
                passwordHash = PasswordUtil.hash(password),
                role = role,
                isActive = isActive,
                createdAt = System.currentTimeMillis()
            )
        )
        true
    }

    suspend fun listUsers(): List<UserEntity> = withContext(Dispatchers.IO) { userDao.listUsers() }

    suspend fun getStoreName(): String = withContext(Dispatchers.IO) {
        settingsDao.get("store_name")?.value ?: "Gina's Sari-Sari Store"
    }

    suspend fun setStoreName(name: String) = withContext(Dispatchers.IO) {
        settingsDao.upsert(SettingEntity("store_name", name))
    }

    suspend fun getThreshold(): Int = withContext(Dispatchers.IO) {
        settingsDao.get("inventory_threshold")?.value?.toIntOrNull() ?: 10
    }

    suspend fun setThreshold(value: Int) = withContext(Dispatchers.IO) {
        settingsDao.upsert(SettingEntity("inventory_threshold", value.toString()))
    }

    suspend fun addInventoryItem(name: String, qty: Int, cost: Double, sell: Double, category: String) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        inventoryDao.upsert(
            InventoryItemEntity(
                itemId = UUID.randomUUID().toString().take(8),
                itemName = name.trim(),
                quantity = qty,
                costPrice = cost,
                sellingPrice = sell,
                category = category.ifBlank { "General" },
                updatedAt = now
            )
        )
    }

    suspend fun updateInventoryItem(itemId: String, name: String, cost: Double, sell: Double, category: String): Boolean = withContext(Dispatchers.IO) {
        val item = inventoryDao.getById(itemId) ?: return@withContext false
        inventoryDao.update(
            item.copy(
                itemName = name,
                costPrice = cost,
                sellingPrice = sell,
                category = category.ifBlank { "General" },
                updatedAt = System.currentTimeMillis()
            )
        )
        true
    }

    suspend fun adjustStock(itemId: String, deltaQty: Int): Result<Unit> = withContext(Dispatchers.IO) {
        val item = inventoryDao.getById(itemId) ?: return@withContext Result.failure(IllegalArgumentException("Item not found"))
        val newQty = item.quantity + deltaQty
        if (newQty < 0) return@withContext Result.failure(IllegalStateException("Stock cannot become negative"))
        inventoryDao.update(item.copy(quantity = newQty, updatedAt = System.currentTimeMillis()))
        Result.success(Unit)
    }

    suspend fun listInventory(): List<InventoryItemEntity> = withContext(Dispatchers.IO) { inventoryDao.listItems() }

    suspend fun saveBatchSale(username: String, note: String, lines: List<SaleLineInput>): Result<String> = withContext(Dispatchers.IO) {
        val validLines = lines.filter { it.itemId.isNotBlank() && it.quantity > 0 }
        if (validLines.isEmpty()) return@withContext Result.failure(IllegalArgumentException("No items to save"))

        val groupedQty = validLines.groupBy { it.itemId }.mapValues { (_, v) -> v.sumOf { it.quantity } }
        val inventory = inventoryDao.listItems().associateBy { it.itemId }

        for ((itemId, requestedQty) in groupedQty) {
            val item = inventory[itemId] ?: return@withContext Result.failure(IllegalArgumentException("One or more items not found"))
            if (requestedQty > item.quantity) {
                return@withContext Result.failure(IllegalStateException("Not enough stock for ${item.itemName}"))
            }
        }

        val saleId = UUID.randomUUID().toString().take(10)

        db.withTransaction {
            val now = System.currentTimeMillis()
            salesDao.insertSale(SaleEntity(saleId = saleId, timestamp = now, username = username, note = note))

            groupedQty.forEach { (itemId, requestedQty) ->
                val item = inventory.getValue(itemId)
                inventoryDao.update(item.copy(quantity = item.quantity - requestedQty, updatedAt = now))
            }

            val entities = validLines.map { line ->
                val item = inventory.getValue(line.itemId)
                val gross = item.sellingPrice * line.quantity
                val cost = item.costPrice * line.quantity
                SaleLineEntity(
                    lineId = UUID.randomUUID().toString().take(12),
                    saleId = saleId,
                    itemId = item.itemId,
                    itemName = item.itemName,
                    quantity = line.quantity,
                    costPrice = item.costPrice,
                    sellingPrice = item.sellingPrice,
                    gross = gross,
                    cost = cost,
                    net = gross - cost,
                    note = line.note
                )
            }
            salesDao.insertLines(entities)
        }

        Result.success("Batch sale saved")
    }

    suspend fun lowStockItems(): List<InventoryReportRow> = withContext(Dispatchers.IO) {
        val threshold = getThreshold()
        listInventoryReport().filter { it.lowStock && it.quantity >= 0 }
            .sortedBy { it.itemName }
            .filter { it.quantity <= threshold }
    }

    suspend fun listInventoryReport(): List<InventoryReportRow> = withContext(Dispatchers.IO) {
        val threshold = getThreshold()
        inventoryDao.listItems().map {
            InventoryReportRow(
                itemId = it.itemId,
                itemName = it.itemName,
                category = it.category,
                quantity = it.quantity,
                costPrice = it.costPrice,
                sellingPrice = it.sellingPrice,
                stockValue = it.quantity * it.costPrice,
                potentialRevenue = it.quantity * it.sellingPrice,
                lowStock = it.quantity <= threshold
            )
        }
    }

    suspend fun revenueSummary(period: String): RevenueSummary = withContext(Dispatchers.IO) {
        val zone = ZoneId.systemDefault()
        val nowDate = LocalDate.now(zone)
        val start: Long
        val end: Long

        when (period.lowercase()) {
            "daily" -> {
                start = nowDate.atStartOfDay(zone).toInstant().toEpochMilli()
                end = nowDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
            }
            "weekly" -> {
                val weekStart = nowDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val weekEnd = weekStart.plusDays(6)
                start = weekStart.atStartOfDay(zone).toInstant().toEpochMilli()
                end = weekEnd.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
            }
            else -> {
                val monthStart = nowDate.withDayOfMonth(1)
                val nextMonth = monthStart.plusMonths(1)
                start = monthStart.atStartOfDay(zone).toInstant().toEpochMilli()
                end = nextMonth.atStartOfDay(zone).toInstant().toEpochMilli() - 1
            }
        }

        val inPeriod = salesDao.listLinesBetween(start, end)

        RevenueSummary(
            gross = inPeriod.sumOf { it.gross },
            cost = inPeriod.sumOf { it.cost },
            net = inPeriod.sumOf { it.net },
            lineCount = inPeriod.size
        )
    }

    suspend fun recentTransactions(limit: Int = 25): List<SaleLineEntity> = withContext(Dispatchers.IO) {
        reportsDao.recentLines(limit)
    }

    suspend fun exportReportsToExcel(context: Context): Result<File> = withContext(Dispatchers.IO) {
        try {
            val reportDir = File(context.filesDir, "exports").apply { mkdirs() }
            val outFile = File(reportDir, "report_${System.currentTimeMillis()}.xlsx")

            val workbook = XSSFWorkbook()

            val inventorySheet = workbook.createSheet("Inventory")
            inventorySheet.createRow(0).apply {
                createCell(0).setCellValue("Item")
                createCell(1).setCellValue("Category")
                createCell(2).setCellValue("Quantity")
                createCell(3).setCellValue("Cost")
                createCell(4).setCellValue("Selling")
                createCell(5).setCellValue("Low Stock")
            }

            listInventoryReport().forEachIndexed { idx, row ->
                inventorySheet.createRow(idx + 1).apply {
                    createCell(0).setCellValue(row.itemName)
                    createCell(1).setCellValue(row.category)
                    createCell(2).setCellValue(row.quantity.toDouble())
                    createCell(3).setCellValue(row.costPrice)
                    createCell(4).setCellValue(row.sellingPrice)
                    createCell(5).setCellValue(if (row.lowStock) "Yes" else "No")
                }
            }

            val summarySheet = workbook.createSheet("Revenue")
            summarySheet.createRow(0).apply {
                createCell(0).setCellValue("Period")
                createCell(1).setCellValue("Gross")
                createCell(2).setCellValue("Cost")
                createCell(3).setCellValue("Net")
            }

            listOf("daily", "weekly", "monthly").forEachIndexed { idx, period ->
                val s = revenueSummary(period)
                summarySheet.createRow(idx + 1).apply {
                    createCell(0).setCellValue(period)
                    createCell(1).setCellValue(s.gross)
                    createCell(2).setCellValue(s.cost)
                    createCell(3).setCellValue(s.net)
                }
            }

            FileOutputStream(outFile).use { fos -> workbook.write(fos) }
            workbook.close()

            Result.success(outFile)
        } catch (ex: Exception) {
            Result.failure(ex)
        }
    }
}
