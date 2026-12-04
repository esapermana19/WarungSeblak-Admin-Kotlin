package com.esa.warungseblak.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.esa.warungseblak.WarungApp
import com.esa.warungseblak.ui.components.ErrorBanner
import com.esa.warungseblak.ui.components.FilterChipPill
import com.esa.warungseblak.ui.components.FlatCard
import com.esa.warungseblak.ui.theme.StatusDoneBg
import com.esa.warungseblak.ui.theme.StatusDoneText
import com.esa.warungseblak.ui.theme.WarungBg
import com.esa.warungseblak.ui.theme.WarungBorder
import com.esa.warungseblak.ui.theme.WarungRed
import com.esa.warungseblak.ui.theme.WarungSurface
import com.esa.warungseblak.ui.theme.WarungTextPrimary
import com.esa.warungseblak.ui.theme.WarungTextSecondary
import com.esa.warungseblak.ui.viewmodel.SettingsViewModel

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onUnsavedChangesChanged: (Boolean) -> Unit = {},
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val app = context.applicationContext as WarungApp
    val state by viewModel.uiState.collectAsState()
    val fcmStatus by app.fcmStatus.collectAsState()

    var storeName by remember { mutableStateOf("") }
    var waNumber by remember { mutableStateOf("") }
    var deliveryNote by remember { mutableStateOf("") }
    var isStoreOpen by remember { mutableStateOf(app.prefsManager.isStoreOpen()) }
    var reminderInterval by remember { mutableStateOf(app.prefsManager.getReminderIntervalMinutes()) }
    var openHours by remember { mutableStateOf("10:00 - 21:00") }
    var newPin by remember { mutableStateOf("") }
    var apiUrl by remember { mutableStateOf(state.apiUrl) }
    var isEditingUrl by remember { mutableStateOf(false) }
    var showConfirmUnlockUrlDialog by remember { mutableStateOf(false) }
    var showConfirmSaveUrlDialog by remember { mutableStateOf(false) }

    val hasUnsavedChanges = storeName != state.settings.store_name ||
        waNumber != state.settings.wa_number ||
        deliveryNote != state.settings.delivery_note ||
        openHours != state.settings.open_hours.ifBlank { "10:00 - 21:00" } ||
        newPin.isNotEmpty() ||
        apiUrl != state.apiUrl

    LaunchedEffect(hasUnsavedChanges) {
        onUnsavedChangesChanged(hasUnsavedChanges)
    }

    LaunchedEffect(state.settings) {
        storeName = state.settings.store_name
        waNumber = state.settings.wa_number
        deliveryNote = state.settings.delivery_note
        isStoreOpen = state.settings.is_open != "false"
        openHours = state.settings.open_hours.ifBlank { "10:00 - 21:00" }
    }

    LaunchedEffect(state.apiUrl) {
        if (apiUrl.isBlank()) apiUrl = state.apiUrl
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
                    Text(
                        text = "Pengaturan",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = WarungTextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { viewModel.loadSettings() }) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Muat ulang",
                            tint = WarungTextPrimary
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.errorMessage != null) {
                ErrorBanner(message = state.errorMessage!!)
            }

            if (state.successMessage != null) {
                Surface(
                    color = StatusDoneBg,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, StatusDoneText.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircleOutline,
                            contentDescription = null,
                            tint = StatusDoneText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = state.successMessage!!,
                            color = StatusDoneText,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            FlatCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Operasional Toko",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = WarungTextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Status Toko (${if (isStoreOpen) "Buka" else "Tutup"})",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = WarungTextPrimary
                            )
                            Text(
                                text = if (isStoreOpen) {
                                    "Notifikasi pesanan aktif"
                                } else {
                                    "Notifikasi & pengingat latar belakang nonaktif"
                                },
                                fontSize = 12.sp,
                                color = WarungTextSecondary
                            )
                        }
                        Switch(
                            checked = isStoreOpen,
                            onCheckedChange = { checked ->
                                isStoreOpen = checked
                                viewModel.toggleStoreOpen(checked)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = WarungRed,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = WarungBorder
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = openHours,
                        onValueChange = {
                            openHours = it
                            viewModel.clearMessages()
                        },
                        label = { Text("Jam Buka (Contoh: 10:00 - 21:00)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Interval Pengingat Pesanan",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = WarungTextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 5, 10).forEach { minutes ->
                            FilterChipPill(
                                label = "$minutes Menit",
                                selected = reminderInterval == minutes,
                                onClick = {
                                    reminderInterval = minutes
                                    app.prefsManager.setReminderIntervalMinutes(minutes)
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = WarungBorder, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Informasi Warung",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = WarungTextPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = storeName,
                        onValueChange = {
                            storeName = it
                            viewModel.clearMessages()
                        },
                        label = { Text("Nama Warung") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = waNumber,
                        onValueChange = {
                            waNumber = it.filter { ch -> ch.isDigit() }
                            viewModel.clearMessages()
                        },
                        label = { Text("Nomor WhatsApp (628...)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = deliveryNote,
                        onValueChange = {
                            deliveryNote = it
                            viewModel.clearMessages()
                        },
                        label = { Text("Catatan Ongkir / Pengiriman") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = WarungBorder, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Keamanan & Koneksi",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = WarungTextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = newPin,
                        onValueChange = {
                            newPin = it.filter { ch -> ch.isDigit() }.take(12)
                            viewModel.clearMessages()
                        },
                        label = { Text("PIN Baru (Kosongkan jika tidak diubah)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = apiUrl,
                        onValueChange = {
                            if (isEditingUrl) {
                                apiUrl = it
                                viewModel.clearMessages()
                            }
                        },
                        readOnly = !isEditingUrl,
                        label = { Text("URL Web App Apps Script") },
                        trailingIcon = {
                            if (isEditingUrl) {
                                IconButton(onClick = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    showConfirmSaveUrlDialog = true
                                }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = "Selesai edit URL",
                                        tint = WarungRed
                                    )
                                }
                            } else {
                                IconButton(onClick = { showConfirmUnlockUrlDialog = true }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Edit URL",
                                        tint = WarungTextSecondary
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Status FCM: $fcmStatus",
                        fontSize = 12.sp,
                        color = WarungTextSecondary
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            if (isEditingUrl && apiUrl.trim() != state.apiUrl) {
                                showConfirmSaveUrlDialog = true
                            } else {
                                isEditingUrl = false
                                viewModel.saveSettings(
                                    storeName = storeName,
                                    waNumber = waNumber,
                                    deliveryNote = deliveryNote,
                                    isOpen = isStoreOpen,
                                    openHours = openHours,
                                    newPin = newPin,
                                    newApiUrl = apiUrl
                                )
                                newPin = ""
                            }
                        },
                        enabled = !state.isSaving,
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
                            Text("Simpan Pengaturan", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    app.stopStoreMonitorService()
                    app.unsubscribeOrdersTopic()
                    app.prefsManager.clearSession()
                    onLogout()
                },
                border = BorderStroke(1.dp, WarungRed),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = WarungRed),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text("Keluar (Logout Admin)", fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showConfirmUnlockUrlDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmUnlockUrlDialog = false },
            containerColor = WarungSurface,
            title = { Text("Edit URL Web App?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Mengubah URL Apps Script dapat memutus koneksi ke server jika tidak sesuai. Yakin ingin mengedit?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmUnlockUrlDialog = false
                        isEditingUrl = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WarungRed,
                        contentColor = Color.White
                    )
                ) {
                    Text("Edit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmUnlockUrlDialog = false }) {
                    Text("Batal", color = WarungTextSecondary)
                }
            }
        )
    }

    if (showConfirmSaveUrlDialog) {
        val cleanUrl = apiUrl.trim()
        val isUrlValid = cleanUrl.startsWith("https://")
        AlertDialog(
            onDismissRequest = { showConfirmSaveUrlDialog = false },
            containerColor = WarungSurface,
            title = {
                Text(
                    text = if (isUrlValid) "Konfirmasi URL Baru" else "URL Tidak Valid",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isUrlValid) {
                        "Simpan perubahan URL Web App ke:\n$cleanUrl"
                    } else {
                        "URL Web App harus diawali dengan https://. Periksa kembali URL yang Anda masukkan."
                    }
                )
            },
            confirmButton = {
                if (isUrlValid) {
                    Button(
                        onClick = {
                            showConfirmSaveUrlDialog = false
                            isEditingUrl = false
                            viewModel.saveSettings(
                                storeName = storeName,
                                waNumber = waNumber,
                                deliveryNote = deliveryNote,
                                isOpen = isStoreOpen,
                                openHours = openHours,
                                newPin = newPin,
                                newApiUrl = cleanUrl
                            )
                            newPin = ""
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WarungRed,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Simpan")
                    }
                } else {
                    Button(
                        onClick = { showConfirmSaveUrlDialog = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WarungRed,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Perbaiki")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showConfirmSaveUrlDialog = false
                    apiUrl = state.apiUrl
                    isEditingUrl = false
                }) {
                    Text("Batalkan Perubahan", color = WarungTextSecondary)
                }
            }
        )
    }
}
