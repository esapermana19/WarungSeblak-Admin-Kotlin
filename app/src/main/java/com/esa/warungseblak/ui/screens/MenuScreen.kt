package com.esa.warungseblak.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Fastfood
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.esa.warungseblak.data.model.ContractConstants
import com.esa.warungseblak.data.model.MenuItem
import com.esa.warungseblak.ui.components.EmptyStateView
import com.esa.warungseblak.ui.components.ErrorBanner
import com.esa.warungseblak.ui.components.FilterChipPill
import com.esa.warungseblak.ui.components.FlatCard
import com.esa.warungseblak.ui.components.StockBadge
import com.esa.warungseblak.ui.theme.WarungBg
import com.esa.warungseblak.ui.theme.WarungBorder
import com.esa.warungseblak.ui.theme.WarungRed
import com.esa.warungseblak.ui.theme.WarungSurface
import com.esa.warungseblak.ui.theme.WarungTextPrimary
import com.esa.warungseblak.ui.theme.WarungTextSecondary
import com.esa.warungseblak.ui.viewmodel.MenuViewModel
import com.esa.warungseblak.util.Formatters

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun MenuScreen(
    viewModel: MenuViewModel,
    onAddMenu: () -> Unit,
    onEditMenu: (MenuItem) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val categories = listOf(
        "Semua" to "Semua",
        ContractConstants.CATEGORY_SEBLAK to "Seblak",
        ContractConstants.CATEGORY_MINUMAN to "Minuman"
    )

    val filteredItems = state.items.filter { item ->
        val matchesCategory = state.categoryFilter == "Semua" || item.category == state.categoryFilter
        val matchesSearch = state.searchQuery.isBlank() ||
            item.name.contains(state.searchQuery, ignoreCase = true)
        matchesCategory && matchesSearch
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarungBg)
    ) {
        Surface(color = WarungSurface, shadowElevation = 0.dp) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Daftar Menu",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = WarungTextPrimary
                        )
                        Text(
                            text = "${state.items.size} item terdaftar",
                            fontSize = 12.sp,
                            color = WarungTextSecondary
                        )
                    }
                    IconButton(onClick = { viewModel.loadMenu() }) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Muat ulang",
                            tint = WarungTextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Button(
                        onClick = onAddMenu,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WarungRed,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tambah", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    placeholder = { Text("Cari nama menu...", fontSize = 14.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = WarungTextSecondary
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { (value, label) ->
                        FilterChipPill(
                            label = label,
                            selected = state.categoryFilter == value,
                            onClick = { viewModel.setCategoryFilter(value) }
                        )
                    }
                }
                HorizontalDivider(color = WarungBorder, thickness = 1.dp)
            }
        }

        if (state.isLoading) {
            LinearProgressIndicator(
                color = WarungRed,
                trackColor = WarungBorder,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (state.errorMessage != null) {
            ErrorBanner(
                message = state.errorMessage!!,
                onRetry = { viewModel.loadMenu() },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        PullToRefreshBox(
            isRefreshing = state.isLoading,
            onRefresh = { viewModel.loadMenu() },
            modifier = Modifier.fillMaxSize()
        ) {
            if (!state.isLoading && filteredItems.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyStateView(
                        title = "Menu tidak ditemukan",
                        subtitle = "Coba ubah kata kunci pencarian atau tambah menu baru.",
                        icon = Icons.Outlined.Fastfood,
                        actionLabel = "Tambah Menu",
                        onAction = onAddMenu
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredItems, key = { it.id }) { item ->
                        MenuItemCard(
                            item = item,
                            onClick = { onEditMenu(item) },
                            onToggleStock = { viewModel.toggleStock(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuItemCard(
    item: MenuItem,
    onClick: () -> Unit,
    onToggleStock: () -> Unit
) {
    val isAvailable = item.status == ContractConstants.STOCK_TERSEDIA

    FlatCard(onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val imageModel = resolveMenuImageModel(item.img)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(WarungBg)
                    .border(1.dp, WarungBorder, RoundedCornerShape(12.dp)),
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
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WarungTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = Formatters.formatRupiah(item.price),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = WarungRed
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = item.category,
                        fontSize = 12.sp,
                        color = WarungTextSecondary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                StockBadge(status = item.status)
            }

            Switch(
                checked = isAvailable,
                onCheckedChange = { onToggleStock() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = WarungRed,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = WarungBorder
                )
            )
        }
    }
}

fun resolveMenuImageModel(img: String): String? {
    val trimmed = img.trim()
    if (trimmed.isBlank()) return null
    return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
        trimmed
    } else {
        "file:///android_asset/${trimmed.trimStart('/')}"
    }
}
