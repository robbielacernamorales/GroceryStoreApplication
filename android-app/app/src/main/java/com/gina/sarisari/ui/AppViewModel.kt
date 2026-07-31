package com.gina.sarisari.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gina.sarisari.data.AppDatabase
import com.gina.sarisari.data.AppRepository
import com.gina.sarisari.data.InventoryItemEntity
import com.gina.sarisari.data.InventoryReportRow
import com.gina.sarisari.data.RevenueSummary
import com.gina.sarisari.data.SaleLineEntity
import com.gina.sarisari.data.SaleLineInput
import com.gina.sarisari.data.UserEntity
import kotlinx.coroutines.launch

data class SaleLineDraft(
    var itemId: String = "",
    var quantity: String = "1",
    var note: String = ""
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AppRepository(AppDatabase.getInstance(application))

    var isLoggedIn by mutableStateOf(false)
    var currentUser by mutableStateOf("")
    var currentRole by mutableStateOf("")
    var storeName by mutableStateOf("Gina's Sari-Sari Store")
    var threshold by mutableStateOf(10)
    var statusMessage by mutableStateOf("")

    var dailySummary by mutableStateOf(RevenueSummary(0.0, 0.0, 0.0, 0))
    var weeklySummary by mutableStateOf(RevenueSummary(0.0, 0.0, 0.0, 0))
    var monthlySummary by mutableStateOf(RevenueSummary(0.0, 0.0, 0.0, 0))

    var inventory = mutableStateListOf<InventoryItemEntity>()
    var inventoryReport = mutableStateListOf<InventoryReportRow>()
    var lowStock = mutableStateListOf<InventoryReportRow>()
    var users = mutableStateListOf<UserEntity>()
    var recentTransactions = mutableStateListOf<SaleLineEntity>()

    var saleDrafts = mutableStateListOf(SaleLineDraft())

    init {
        viewModelScope.launch {
            repository.seedDefaults()
            refreshAll()
        }
    }

    fun login(username: String, password: String) {
        viewModelScope.launch {
            val result = repository.login(username, password)
            if (result.success) {
                isLoggedIn = true
                currentUser = username.trim().lowercase()
                currentRole = result.role
                statusMessage = "Welcome, $currentUser"
                refreshAll()
            } else {
                statusMessage = result.message
            }
        }
    }

    fun logout() {
        isLoggedIn = false
        currentUser = ""
        currentRole = ""
        statusMessage = "Logged out"
    }

    fun refreshAll() {
        viewModelScope.launch {
            storeName = repository.getStoreName()
            threshold = repository.getThreshold()

            inventory.clear()
            inventory.addAll(repository.listInventory())

            inventoryReport.clear()
            inventoryReport.addAll(repository.listInventoryReport())

            lowStock.clear()
            lowStock.addAll(repository.lowStockItems())

            users.clear()
            users.addAll(repository.listUsers())

            recentTransactions.clear()
            recentTransactions.addAll(repository.recentTransactions())

            dailySummary = repository.revenueSummary("daily")
            weeklySummary = repository.revenueSummary("weekly")
            monthlySummary = repository.revenueSummary("monthly")
        }
    }

    fun addInventoryItem(name: String, qty: String, cost: String, sell: String, category: String) {
        viewModelScope.launch {
            val q = qty.toIntOrNull()
            val c = cost.toDoubleOrNull()
            val s = sell.toDoubleOrNull()
            if (name.isBlank() || q == null || c == null || s == null || q < 0 || c < 0 || s < 0) {
                statusMessage = "Invalid inventory input"
                return@launch
            }
            repository.addInventoryItem(name, q, c, s, category)
            statusMessage = "Item added"
            refreshAll()
        }
    }

    fun setThreshold(newThreshold: String) {
        viewModelScope.launch {
            val value = newThreshold.toIntOrNull() ?: run {
                statusMessage = "Threshold must be a whole number"
                return@launch
            }
            if (value < 0) {
                statusMessage = "Threshold cannot be negative"
                return@launch
            }
            repository.setThreshold(value)
            threshold = value
            statusMessage = "Threshold updated"
            refreshAll()
        }
    }

    fun setStoreName(newName: String) {
        viewModelScope.launch {
            if (newName.isBlank()) {
                statusMessage = "Store name cannot be empty"
                return@launch
            }
            repository.setStoreName(newName)
            storeName = newName
            statusMessage = "Store name updated"
        }
    }

    fun addUser(username: String, password: String, role: String, active: Boolean) {
        viewModelScope.launch {
            if (username.isBlank() || password.length < 6) {
                statusMessage = "Username and password (min 6 chars) are required"
                return@launch
            }
            val created = repository.addUser(username, password, role, active)
            statusMessage = if (created) "User created" else "User already exists"
            refreshAll()
        }
    }

    fun addSaleDraftLine() {
        saleDrafts.add(SaleLineDraft())
    }

    fun removeSaleDraftLine(index: Int) {
        if (saleDrafts.size == 1) {
            saleDrafts[0] = SaleLineDraft()
            return
        }
        if (index in saleDrafts.indices) {
            saleDrafts.removeAt(index)
        }
    }

    fun saveBatchSale(batchNote: String) {
        viewModelScope.launch {
            val lines = saleDrafts.mapNotNull { draft ->
                val qty = draft.quantity.toIntOrNull()
                if (draft.itemId.isBlank() || qty == null || qty <= 0) {
                    null
                } else {
                    SaleLineInput(draft.itemId, qty, draft.note)
                }
            }

            val result = repository.saveBatchSale(currentUser, batchNote, lines)
            if (result.isSuccess) {
                statusMessage = result.getOrNull().orEmpty()
                saleDrafts.clear()
                saleDrafts.add(SaleLineDraft())
                refreshAll()
            } else {
                statusMessage = result.exceptionOrNull()?.message ?: "Unable to save batch sale"
            }
        }
    }

    fun exportExcelReport() {
        viewModelScope.launch {
            val result = repository.exportReportsToExcel(getApplication())
            statusMessage = if (result.isSuccess) {
                "Exported: ${result.getOrNull()?.absolutePath}"
            } else {
                result.exceptionOrNull()?.message ?: "Export failed"
            }
        }
    }
}
