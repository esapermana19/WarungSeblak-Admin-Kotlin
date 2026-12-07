package com.esa.warungseblak.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Fastfood
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.esa.warungseblak.data.model.ContractConstants
import com.esa.warungseblak.data.model.CreateOrderItem
import com.esa.warungseblak.ui.components.ErrorBanner
import com.esa.warungseblak.ui.components.FilterChipPill
import com.esa.warungseblak.ui.components.FlatCard
import com.esa.warungseblak.ui.theme.WarungBg
import com.esa.warungseblak.ui.theme.WarungBorder
import com.esa.warungseblak.ui.theme.WarungRed
import com.esa.warungseblak.ui.theme.WarungSurface
import com.esa.warungseblak.ui.theme.WarungTextPrimary
import com.esa.warungseblak.ui.theme.WarungTextSecondary
import com.esa.warungseblak.ui.viewmodel.OrdersViewModel
import com.esa.warungseblak.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualOrderScreen(
    viewModel: OrdersViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadMenuForKasir()
    }

    var activeDraftId by remember {
        mutableStateOf(state.kasirDrafts.firstOrNull()?.id ?: System.currentTimeMillis())
    }
    val initialDraft = state.kasirDrafts.find { it.id == activeDraftId }
    var customerName by remember { mutableStateOf(initialDraft?.customerName.orEmpty()) }
    var customerWa by remember { mutableStateOf(initialDraft?.customerWa.orEmpty()) }
    var orderType by remember {
        mutableStateOf(initialDraft?.orderType ?: ContractConstants.ORDER_TYPES.first())
    }
    var level by remember { mutableStateOf(initialDraft?.level ?: "1") }
    var kuah by remember {
        mutableStateOf(initialDraft?.kuah ?: ContractConstants.KUAH_OPTIONS.first())
    }
    var notes by remember { mutableStateOf(initialDraft?.notes.orEmpty()) }
    var menuCategoryFilter by remember { mutableStateOf("Semua") }
    var localError by remember { mutableStateOf<String?>(null) }

    val cartQuantities = remember {
        mutableStateMapOf<String, Int>().apply {
            initialDraft?.quantities?.let { putAll(it) }
        }
    }

    fun syncCurrentToDraft() {
        viewModel.saveKasirDraft(
            com.esa.warungseblak.ui.viewmodel.KasirDraft(
                id = activeDraftId,
                customerName = customerName,
                customerWa = customerWa,
                orderType = orderType,
                level = level,
                kuah = kuah,
                notes = notes,
                quantities = cartQuantities.toMap()
            )
        )
    }

    LaunchedEffect(Unit) {
        if (state.kasirDrafts.isEmpty()) {
            syncCurrentToDraft()
        }
    }

    val selectedMenuItems = state.menuItems.filter { (cartQuantities[it.id] ?: 0) > 0 }
    val totalAmount = selectedMenuItems.sumOf { item ->
        item.price * (cartQuantities[item.id] ?: 0)
    }

    Scaffold(
        containerColor = WarungBg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Catat Pesanan Kasir",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = WarungSurface,
                    titleContentColor = WarungTextPrimary
                ),
                actions = {
                    androidx.compose.material3.TextButton(
                        onClick = {
                            syncCurrentToDraft()
                            val newId = System.currentTimeMillis()
                            activeDraftId = newId
                            customerName = ""
                            customerWa = ""
                            orderType = ContractConstants.ORDER_TYPES.first()
                            level = "1"
                            kuah = ContractConstants.KUAH_OPTIONS.first()
                            notes = ""
                            cartQuantities.clear()
                            localError = null
                            viewModel.saveKasirDraft(
                                com.esa.warungseblak.ui.viewmodel.KasirDraft(id = newId)
                            )
                        }
                    ) {
                        Text(
                            text = "+ Pesanan Baru",
                            color = WarungRed,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = WarungSurface,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                Column {
                    HorizontalDivider(color = WarungBorder, thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Total Pesanan",
                                fontSize = 12.sp,
                                color = WarungTextSecondary
                            )
                            Text(
                                text = Formatters.formatRupiah(totalAmount),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = WarungRed
                            )
                        }
                        Button(
                            onClick = {
                                if (customerName.isBlank()) {
                                    localError = "Nama pelanggan wajib diisi"
                                    return@Button
                                }
                                if (selectedMenuItems.isEmpty()) {
                                    localError = "Pilih minimal satu menu"
                                    return@Button
                                }
                                localError = null

                                val hasSeblak = selectedMenuItems.any {
                                    it.category == ContractConstants.CATEGORY_SEBLAK
                                }
                                val finalLevel = if (hasSeblak) level else "-"
                                val finalKuah = if (hasSeblak) kuah else "-"
                                val itemsPayload = selectedMenuItems.map {
                                    CreateOrderItem(id = it.id, qty = cartQuantities[it.id] ?: 0)
                                }

                                viewModel.createManualOrder(
                                    customerName = customerName,
                                    orderType = orderType,
                                    level = finalLevel,
                                    kuah = finalKuah,
                                    items = itemsPayload,
                                    notes = notes,
                                    customerWa = customerWa,
                                    onSuccess = {
                                        viewModel.removeKasirDraft(activeDraftId)
                                        onBack()
                                    }
                                )
                            },
                            enabled = !state.isSubmitting,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WarungRed,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(46.dp)
                        ) {
                            if (state.isSubmitting) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text("Simpan Pesanan", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.kasirDrafts.size > 1) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Keranjang (${state.kasirDrafts.size})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = WarungTextSecondary
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.kasirDrafts.forEach { draft ->
                            val isActive = draft.id == activeDraftId
                            val itemCount = if (isActive) {
                                cartQuantities.values.sum()
                            } else {
                                draft.quantities.values.sum()
                            }
                            val displayName = if (isActive) {
                                customerName.ifBlank { "Pesanan Baru" }
                            } else {
                                draft.customerName.ifBlank { "Pesanan Baru" }
                            }
                            FilterChipPill(
                                label = "$displayName ($itemCount)",
                                selected = isActive,
                                onClick = {
                                    if (!isActive) {
                                        syncCurrentToDraft()
                                        activeDraftId = draft.id
                                        customerName = draft.customerName
                                        customerWa = draft.customerWa
                                        orderType = draft.orderType
                                        level = draft.level
                                        kuah = draft.kuah
                                        notes = draft.notes
                                        cartQuantities.clear()
                                        cartQuantities.putAll(draft.quantities)
                                        localError = null
                                    }
                                }
                            )
                        }
                    }
                }
            }

            if (localError != null) {
                ErrorBanner(message = localError!!)
            } else if (state.errorMessage != null) {
                ErrorBanner(message = state.errorMessage!!)
            }

            FlatCard {
                Column(modifier = Modifier.padding(14.dp)) {
                    OutlinedTextField(
                        value = customerName,
                        onValueChange = { customerName = it },
                        label = { Text("Nama Pelanggan") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = customerWa,
                        onValueChange = { customerWa = it.filter { ch -> ch.isDigit() || ch == '+' } },
                        label = { Text("Nomor WhatsApp (Opsional)") },
                        placeholder = { Text("Contoh: 08123456789") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Tipe Pesanan", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ContractConstants.ORDER_TYPES.forEach { type ->
                            FilterChipPill(
                                label = type,
                                selected = orderType == type,
                                onClick = { orderType = type }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Level Pedas", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ContractConstants.SPICY_LEVELS.forEach { lv ->
                            FilterChipPill(
                                label = lv,
                                selected = level == lv,
                                onClick = { level = lv }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Pilihan Kuah", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ContractConstants.KUAH_OPTIONS.forEach { k ->
                            FilterChipPill(
                                label = k,
                                selected = kuah == k,
                                onClick = { kuah = k }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Catatan (Opsional)") },
                        singleLine = false,
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            val seblakItems = state.menuItems.filter {
                it.category == ContractConstants.CATEGORY_SEBLAK
            }
            val minumanItems = state.menuItems.filter {
                it.category == ContractConstants.CATEGORY_MINUMAN
            }

            Text(
                text = "Pilih Menu (${state.menuItems.size} tersedia)",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = WarungTextPrimary
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChipPill(
                    label = "Semua",
                    selected = menuCategoryFilter == "Semua",
                    onClick = { menuCategoryFilter = "Semua" }
                )
                FilterChipPill(
                    label = "Seblak (${seblakItems.size})",
                    selected = menuCategoryFilter == ContractConstants.CATEGORY_SEBLAK,
                    onClick = { menuCategoryFilter = ContractConstants.CATEGORY_SEBLAK }
                )
                FilterChipPill(
                    label = "Minuman (${minumanItems.size})",
                    selected = menuCategoryFilter == ContractConstants.CATEGORY_MINUMAN,
                    onClick = { menuCategoryFilter = ContractConstants.CATEGORY_MINUMAN }
                )
            }

            if (menuCategoryFilter == "Semua" || menuCategoryFilter == ContractConstants.CATEGORY_SEBLAK) {
                ManualMenuSection(
                    title = "Menu Seblak (${seblakItems.size})",
                    items = seblakItems,
                    cartQuantities = cartQuantities
                )
            }

            if (menuCategoryFilter == "Semua" || menuCategoryFilter == ContractConstants.CATEGORY_MINUMAN) {
                ManualMenuSection(
                    title = "Minuman (${minumanItems.size})",
                    items = minumanItems,
                    cartQuantities = cartQuantities
                )
            }
        }
    }
}

@Composable
private fun ManualMenuSection(
    title: String,
    items: List<com.esa.warungseblak.data.model.MenuItem>,
    cartQuantities: MutableMap<String, Int>
) {
    if (items.isEmpty()) return
    Text(
        text = title,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = WarungTextSecondary
    )
    FlatCard {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            items.forEachIndexed { index, item ->
                val qty = cartQuantities[item.id] ?: 0
                val imageModel = resolveMenuImageModel(item.img)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(WarungBg)
                            .border(1.dp, WarungBorder, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (imageModel != null) {
                            AsyncImage(
                                model = imageModel,
                                contentDescription = item.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Fastfood,
                                contentDescription = null,
                                tint = WarungTextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = WarungTextPrimary
                        )
                        Text(
                            text = Formatters.formatRupiah(item.price),
                            fontSize = 12.sp,
                            color = WarungRed
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedIconButton(
                            onClick = {
                                if (qty > 0) cartQuantities[item.id] = qty - 1
                            },
                            enabled = qty > 0,
                            border = BorderStroke(1.dp, WarungBorder),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Remove,
                                contentDescription = "Kurangi",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = qty.toString(),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        OutlinedIconButton(
                            onClick = { cartQuantities[item.id] = qty + 1 },
                            border = BorderStroke(1.dp, WarungRed),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Tambah",
                                tint = WarungRed,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                if (index < items.lastIndex) {
                    HorizontalDivider(color = WarungBorder, thickness = 1.dp)
                }
            }
        }
    }
}
