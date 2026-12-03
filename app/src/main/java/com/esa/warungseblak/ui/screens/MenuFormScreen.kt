package com.esa.warungseblak.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.esa.warungseblak.data.model.ContractConstants
import com.esa.warungseblak.data.model.MenuItem
import com.esa.warungseblak.data.model.SaveMenuItemPayload
import com.esa.warungseblak.ui.components.ErrorBanner
import com.esa.warungseblak.ui.components.FilterChipPill
import com.esa.warungseblak.ui.components.FlatCard
import com.esa.warungseblak.ui.theme.WarungBg
import com.esa.warungseblak.ui.theme.WarungBorder
import com.esa.warungseblak.ui.theme.WarungRed
import com.esa.warungseblak.ui.theme.WarungSurface
import com.esa.warungseblak.ui.theme.WarungTextPrimary
import com.esa.warungseblak.ui.theme.WarungTextSecondary
import com.esa.warungseblak.ui.viewmodel.MenuViewModel
import com.esa.warungseblak.util.ImageCompressor
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuFormScreen(
    viewModel: MenuViewModel,
    editingItem: MenuItem?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsState()

    val isEditMode = editingItem != null
    var name by remember { mutableStateOf(editingItem?.name.orEmpty()) }
    var category by remember {
        mutableStateOf(editingItem?.category ?: ContractConstants.CATEGORY_SEBLAK)
    }
    var priceText by remember {
        mutableStateOf(editingItem?.price?.toString().orEmpty())
    }
    var status by remember {
        mutableStateOf(editingItem?.status ?: ContractConstants.STOCK_TERSEDIA)
    }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var imageBase64 by remember { mutableStateOf<String?>(null) }
    var isCompressing by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedImageUri = uri
            isCompressing = true
            scope.launch {
                val compressed = ImageCompressor.compressToBase64(context, uri)
                imageBase64 = compressed
                isCompressing = false
                if (compressed == null) {
                    localError = "Gagal memproses foto yang dipilih"
                }
            }
        }
    }

    Scaffold(
        containerColor = WarungBg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditMode) "Edit Menu" else "Tambah Menu",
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
                actions = {
                    if (isEditMode) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Hapus Menu",
                                tint = WarungRed
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = WarungSurface,
                    titleContentColor = WarungTextPrimary
                )
            )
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
            if (localError != null) {
                ErrorBanner(message = localError!!)
            } else if (state.errorMessage != null) {
                ErrorBanner(message = state.errorMessage!!)
            }

            FlatCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Foto Menu",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = WarungTextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(84.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(WarungBg)
                                .border(1.dp, WarungBorder, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            val existingModel = editingItem?.img?.let { resolveMenuImageModel(it) }
                            when {
                                selectedImageUri != null -> {
                                    AsyncImage(
                                        model = selectedImageUri,
                                        contentDescription = "Preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                existingModel != null -> {
                                    AsyncImage(
                                        model = existingModel,
                                        contentDescription = editingItem?.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                else -> {
                                    Icon(
                                        imageVector = Icons.Outlined.AddPhotoAlternate,
                                        contentDescription = null,
                                        tint = WarungTextSecondary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(
                                            ActivityResultContracts.PickVisualMedia.ImageOnly
                                        )
                                    )
                                },
                                enabled = !isCompressing,
                                border = BorderStroke(1.dp, WarungBorder),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (isCompressing) "Mengompres..." else "Pilih Foto",
                                    color = WarungTextPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Otomatis dikompres max 600px (JPEG) ke Google Drive.",
                                fontSize = 11.sp,
                                color = WarungTextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nama Menu") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Harga (Rupiah)") },
                        placeholder = { Text("Contoh: 3000") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Kategori", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChipPill(
                            label = "Seblak",
                            selected = category == ContractConstants.CATEGORY_SEBLAK,
                            onClick = { category = ContractConstants.CATEGORY_SEBLAK }
                        )
                        FilterChipPill(
                            label = "Minuman",
                            selected = category == ContractConstants.CATEGORY_MINUMAN,
                            onClick = { category = ContractConstants.CATEGORY_MINUMAN }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Ketersediaan", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChipPill(
                            label = "Tersedia",
                            selected = status == ContractConstants.STOCK_TERSEDIA,
                            onClick = { status = ContractConstants.STOCK_TERSEDIA }
                        )
                        FilterChipPill(
                            label = "Habis",
                            selected = status == ContractConstants.STOCK_HABIS,
                            onClick = { status = ContractConstants.STOCK_HABIS }
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = {
                            val cleanName = name.trim()
                            val priceInt = priceText.toIntOrNull()
                            if (cleanName.isEmpty()) {
                                localError = "Nama menu wajib diisi"
                                return@Button
                            }
                            if (priceInt == null || priceInt < 0) {
                                localError = "Harga harus berupa angka valid"
                                return@Button
                            }
                            localError = null

                            val itemId = editingItem?.id?.takeIf { it.isNotBlank() }
                                ?: "menu_${System.currentTimeMillis()}"
                            val payload = SaveMenuItemPayload(
                                id = itemId,
                                category = category,
                                name = cleanName,
                                price = priceInt,
                                status = status,
                                img = editingItem?.img.orEmpty(),
                                image_base64 = imageBase64
                            )
                            viewModel.saveMenu(payload, onSuccess = onBack)
                        },
                        enabled = !state.isSaving && !isCompressing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WarungRed,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        if (state.isSaving) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text("Simpan Menu", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    if (showDeleteDialog && editingItem != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = WarungSurface,
            title = { Text("Hapus Menu", fontWeight = FontWeight.Bold) },
            text = { Text("Yakin ingin menghapus \"${editingItem.name}\" dari daftar menu?") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteMenu(editingItem.id, onSuccess = onBack)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WarungRed)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Batal", color = WarungTextSecondary)
                }
            }
        )
    }
}
