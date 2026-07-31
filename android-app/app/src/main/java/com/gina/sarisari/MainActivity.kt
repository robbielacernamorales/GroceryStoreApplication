package com.gina.sarisari

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.gina.sarisari.ui.AppViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                val vm: AppViewModel = viewModel()
                val nav = rememberNavController()
                AppNav(nav = nav, vm = vm)
            }
        }
    }
}

@Composable
private fun AppNav(nav: NavHostController, vm: AppViewModel) {
    NavHost(navController = nav, startDestination = "login") {
        composable("login") {
            LoginScreen(
                vm = vm,
                onSuccess = { nav.navigate("dashboard") { popUpTo("login") { inclusive = true } } }
            )
        }
        composable("dashboard") { DashboardScreen(nav = nav, vm = vm) }
        composable("inventory") { InventoryScreen(nav = nav, vm = vm) }
        composable("sales") { SalesScreen(nav = nav, vm = vm) }
        composable("reports") { ReportsScreen(nav = nav, vm = vm) }
        composable("settings") { SettingsScreen(nav = nav, vm = vm) }
        composable("users") { UsersScreen(nav = nav, vm = vm) }
    }
}

@Composable
private fun LoginScreen(vm: AppViewModel, onSuccess: () -> Unit) {
    var username by rememberSaveable { mutableStateOf("yongsheng") }
    var password by rememberSaveable { mutableStateOf("yongsheng") }

    LaunchedEffect(vm.isLoggedIn) {
        if (vm.isLoggedIn) {
            onSuccess()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = vm.storeName, style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                vm.login(username, password)
            }
        ) {
            Text("Sign In")
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(vm.statusMessage)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppScaffold(nav: NavHostController, vm: AppViewModel, title: String, body: @Composable () -> Unit) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(title = { Text(title) })
        },
        bottomBar = {
            Row(modifier = Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.SpaceAround) {
                TextButton(onClick = { nav.navigate("dashboard") }) { Text("Dashboard") }
                TextButton(onClick = { nav.navigate("inventory") }) { Text("Inventory") }
                TextButton(onClick = { nav.navigate("sales") }) { Text("Sales") }
                TextButton(onClick = { nav.navigate("reports") }) { Text("Reports") }
                TextButton(onClick = { nav.navigate("settings") }) { Text("Settings") }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(12.dp)) {
            Text(text = vm.storeName, style = MaterialTheme.typography.titleMedium)
            Text(text = "Low stock alerts: ${vm.lowStock.size}")
            Spacer(modifier = Modifier.height(8.dp))
            body()
            Spacer(modifier = Modifier.height(6.dp))
            Text(vm.statusMessage)
        }
    }
}

@Composable
private fun DashboardScreen(nav: NavHostController, vm: AppViewModel) {
    LaunchedEffect(Unit) {
        vm.refreshAll()
    }

    AppScaffold(nav = nav, vm = vm, title = "Dashboard") {
        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(Modifier.padding(12.dp)) {
                Text("Daily Gross: ${"%.2f".format(vm.dailySummary.gross)}")
                Text("Daily Net: ${"%.2f".format(vm.dailySummary.net)}")
                Text("Weekly Gross: ${"%.2f".format(vm.weeklySummary.gross)}")
                Text("Monthly Gross: ${"%.2f".format(vm.monthlySummary.gross)}")
            }
        }
        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(Modifier.padding(12.dp)) {
                Text("Low Stock Items")
                if (vm.lowStock.isEmpty()) {
                    Text("No low stock items")
                } else {
                    vm.lowStock.forEach { row ->
                        Text("${row.itemName}: ${row.quantity}")
                    }
                }
            }
        }
    }
}

@Composable
private fun InventoryScreen(nav: NavHostController, vm: AppViewModel) {
    var name by rememberSaveable { mutableStateOf("") }
    var qty by rememberSaveable { mutableStateOf("0") }
    var cost by rememberSaveable { mutableStateOf("0") }
    var sell by rememberSaveable { mutableStateOf("0") }
    var category by rememberSaveable { mutableStateOf("General") }

    AppScaffold(nav = nav, vm = vm, title = "Inventory") {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Item") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Qty") }, modifier = Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = cost, onValueChange = { cost = it }, label = { Text("Cost") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = sell, onValueChange = { sell = it }, label = { Text("Sell") }, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            vm.addInventoryItem(name, qty, cost, sell, category)
            name = ""
            qty = "0"
            cost = "0"
            sell = "0"
            category = "General"
        }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Text("Add Item")
        }
        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn {
            itemsIndexed(vm.inventoryReport) { _, item ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.padding(10.dp)) {
                        Text("${item.itemName} (${item.category})")
                        Text("Item ID: ${item.itemId}")
                        Text("Qty: ${item.quantity} | Cost: ${"%.2f".format(item.costPrice)} | Sell: ${"%.2f".format(item.sellingPrice)}")
                        if (item.lowStock) Text("Low stock alert")
                    }
                }
            }
        }
    }
}

@Composable
private fun SalesScreen(nav: NavHostController, vm: AppViewModel) {
    var batchNote by rememberSaveable { mutableStateOf("") }

    AppScaffold(nav = nav, vm = vm, title = "One-Shot Multi-Item Sale") {
        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(Modifier.padding(10.dp)) {
                Text("Available Items")
                vm.inventory.take(12).forEach { item ->
                    Text("${item.itemName} | ID: ${item.itemId} | Stock: ${item.quantity}")
                }
            }
        }

        Button(onClick = { vm.addSaleDraftLine() }, modifier = Modifier.fillMaxWidth()) {
            Text("Add Line")
        }
        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn {
            itemsIndexed(vm.saleDrafts) { index, line ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.padding(10.dp)) {
                        OutlinedTextField(
                            value = line.itemId,
                            onValueChange = { vm.saleDrafts[index] = vm.saleDrafts[index].copy(itemId = it) },
                            label = { Text("Item ID") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = line.quantity,
                            onValueChange = { vm.saleDrafts[index] = vm.saleDrafts[index].copy(quantity = it) },
                            label = { Text("Quantity") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = line.note,
                            onValueChange = { vm.saleDrafts[index] = vm.saleDrafts[index].copy(note = it) },
                            label = { Text("Line Note") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        TextButton(onClick = { vm.removeSaleDraftLine(index) }) { Text("Remove") }
                    }
                }
            }
        }

        OutlinedTextField(
            value = batchNote,
            onValueChange = { batchNote = it },
            label = { Text("Batch note") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = { vm.saveBatchSale(batchNote) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Text("Save All Items In One Shot")
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text("Recent Transactions")
        vm.recentTransactions.take(10).forEach {
            Text("${it.itemName} x${it.quantity} Gross ${"%.2f".format(it.gross)}")
        }
    }
}

@Composable
private fun ReportsScreen(nav: NavHostController, vm: AppViewModel) {
    AppScaffold(nav = nav, vm = vm, title = "Reports") {
        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(Modifier.padding(12.dp)) {
                Text("Daily: Gross ${"%.2f".format(vm.dailySummary.gross)} | Cost ${"%.2f".format(vm.dailySummary.cost)} | Net ${"%.2f".format(vm.dailySummary.net)}")
                Text("Weekly: Gross ${"%.2f".format(vm.weeklySummary.gross)} | Cost ${"%.2f".format(vm.weeklySummary.cost)} | Net ${"%.2f".format(vm.weeklySummary.net)}")
                Text("Monthly: Gross ${"%.2f".format(vm.monthlySummary.gross)} | Cost ${"%.2f".format(vm.monthlySummary.cost)} | Net ${"%.2f".format(vm.monthlySummary.net)}")
            }
        }

        Button(onClick = { vm.exportExcelReport() }, modifier = Modifier.fillMaxWidth()) {
            Text("Export Excel Report")
        }
    }
}

@Composable
private fun SettingsScreen(nav: NavHostController, vm: AppViewModel) {
    var thresholdText by remember { mutableStateOf(vm.threshold.toString()) }
    var storeNameText by remember { mutableStateOf(vm.storeName) }

    AppScaffold(nav = nav, vm = vm, title = "Settings") {
        OutlinedTextField(value = storeNameText, onValueChange = { storeNameText = it }, label = { Text("Store Name") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = thresholdText, onValueChange = { thresholdText = it }, label = { Text("Low Stock Threshold") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            vm.setStoreName(storeNameText)
            vm.setThreshold(thresholdText)
        }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Text("Save Settings")
        }
        if (vm.currentRole == "admin") {
            TextButton(onClick = { nav.navigate("users") }) {
                Text("Manage Users")
            }
        }
        TextButton(onClick = {
            vm.logout()
            nav.navigate("login") { popUpTo("dashboard") { inclusive = true } }
        }) {
            Text("Logout")
        }
    }
}

@Composable
private fun UsersScreen(nav: NavHostController, vm: AppViewModel) {
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf("staff") }

    AppScaffold(nav = nav, vm = vm, title = "Users") {
        OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Role (admin/staff)") }, modifier = Modifier.fillMaxWidth())

        Button(onClick = {
            vm.addUser(username, password, role, true)
            username = ""
            password = ""
            role = "staff"
        }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Text("Create User")
        }

        Spacer(modifier = Modifier.height(8.dp))
        vm.users.forEach { user ->
            Text("${user.username} | ${user.role} | active=${user.isActive}")
        }
    }
}
