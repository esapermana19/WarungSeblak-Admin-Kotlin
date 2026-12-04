package com.esa.warungseblak.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Fastfood
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.esa.warungseblak.data.model.MenuItem
import com.esa.warungseblak.ui.theme.WarungBg
import com.esa.warungseblak.ui.theme.WarungBorder
import com.esa.warungseblak.ui.theme.WarungRed
import com.esa.warungseblak.ui.theme.WarungRedLight
import com.esa.warungseblak.ui.theme.WarungSurface
import com.esa.warungseblak.ui.theme.WarungTextSecondary
import com.esa.warungseblak.ui.viewmodel.MenuViewModel
import com.esa.warungseblak.ui.viewmodel.OrdersViewModel
import com.esa.warungseblak.ui.viewmodel.ReportViewModel
import com.esa.warungseblak.ui.viewmodel.SettingsViewModel

private data class NavTab(
    val label: String,
    val icon: ImageVector
)

@Composable
fun MainScaffold(
    deepLinkTrxId: String?,
    onDeepLinkConsumed: () -> Unit,
    onLogout: () -> Unit
) {
    val ordersViewModel: OrdersViewModel = viewModel()
    val menuViewModel: MenuViewModel = viewModel()
    val reportViewModel: ReportViewModel = viewModel()
    val settingsViewModel: SettingsViewModel = viewModel()

    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showManualOrder by remember { mutableStateOf(false) }
    var showMenuForm by remember { mutableStateOf(false) }
    var editingMenuItem by remember { mutableStateOf<MenuItem?>(null) }
    var showExitDialog by remember { mutableStateOf(false) }
    var settingsHasUnsavedChanges by remember { mutableStateOf(false) }
    var pendingTabSwitch by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(deepLinkTrxId) {
        if (!deepLinkTrxId.isNullOrBlank()) {
            selectedTab = 0
            showManualOrder = false
            showMenuForm = false
            ordersViewModel.openOrderByTrxId(deepLinkTrxId)
            onDeepLinkConsumed()
        }
    }

    if (showManualOrder) {
        BackHandler { showManualOrder = false }
        ManualOrderScreen(
            viewModel = ordersViewModel,
            onBack = { showManualOrder = false }
        )
        return
    }

    if (showMenuForm) {
        BackHandler {
            showMenuForm = false
            editingMenuItem = null
        }
        MenuFormScreen(
            viewModel = menuViewModel,
            editingItem = editingMenuItem,
            onBack = {
                showMenuForm = false
                editingMenuItem = null
            }
        )
        return
    }

    BackHandler {
        if (selectedTab != 0) {
            if (selectedTab == 3 && settingsHasUnsavedChanges) {
                pendingTabSwitch = 0
            } else {
                selectedTab = 0
            }
        } else {
            showExitDialog = true
        }
    }

    val tabs = listOf(
        NavTab("Pesanan", Icons.AutoMirrored.Outlined.ReceiptLong),
        NavTab("Menu", Icons.Outlined.Fastfood),
        NavTab("Laporan", Icons.Outlined.BarChart),
        NavTab("Pengaturan", Icons.Outlined.Settings)
    )

    Scaffold(
        containerColor = WarungBg,
        bottomBar = {
            Column {
                HorizontalDivider(color = WarungBorder, thickness = 1.dp)
                NavigationBar(
                    containerColor = WarungSurface,
                    tonalElevation = 0.dp
                ) {
                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = {
                                if (selectedTab == 3 && index != 3 && settingsHasUnsavedChanges) {
                                    pendingTabSwitch = index
                                } else {
                                    selectedTab = index
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = WarungRed,
                                selectedTextColor = WarungRed,
                                indicatorColor = WarungRedLight,
                                unselectedIconColor = WarungTextSecondary,
                                unselectedTextColor = WarungTextSecondary
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> OrdersScreen(
                    viewModel = ordersViewModel,
                    onOpenManualOrder = { showManualOrder = true }
                )
                1 -> MenuScreen(
                    viewModel = menuViewModel,
                    onAddMenu = {
                        editingMenuItem = null
                        showMenuForm = true
                    },
                    onEditMenu = { item ->
                        editingMenuItem = item
                        showMenuForm = true
                    }
                )
                2 -> ReportScreen(viewModel = reportViewModel)
                3 -> SettingsScreen(
                    viewModel = settingsViewModel,
                    onUnsavedChangesChanged = { settingsHasUnsavedChanges = it },
                    onLogout = onLogout
                )
            }
        }
    }

    if (pendingTabSwitch != null) {
        AlertDialog(
            onDismissRequest = { pendingTabSwitch = null },
            containerColor = WarungSurface,
            title = { Text("Perubahan Belum Disimpan", fontWeight = FontWeight.Bold) },
            text = { Text("Ada perubahan pengaturan yang belum disimpan. Yakin ingin pindah menu?") },
            confirmButton = {
                Button(
                    onClick = {
                        val target = pendingTabSwitch!!
                        pendingTabSwitch = null
                        settingsHasUnsavedChanges = false
                        selectedTab = target
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WarungRed,
                        contentColor = Color.White
                    )
                ) {
                    Text("Pindah")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingTabSwitch = null }) {
                    Text("Batal", color = WarungTextSecondary)
                }
            }
        )
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = WarungSurface,
            title = { Text("Keluar Aplikasi", fontWeight = FontWeight.Bold) },
            text = { Text("Yakin ingin keluar dari aplikasi Admin Warung Seblak?") },
            confirmButton = {
                Button(
                    onClick = {
                        showExitDialog = false
                        (context as? Activity)?.finish()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WarungRed,
                        contentColor = Color.White
                    )
                ) {
                    Text("Keluar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("Batal", color = WarungTextSecondary)
                }
            }
        )
    }
}
