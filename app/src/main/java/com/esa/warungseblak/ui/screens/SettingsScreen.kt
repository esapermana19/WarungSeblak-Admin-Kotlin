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
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Refresh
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
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.esa.warungseblak.WarungApp
import com.esa.warungseblak.ui.components.ErrorBanner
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
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as WarungApp
    val state by viewModel.uiState.collectAsState()
    val fcmStatus by app.fcmStatus.collectAsState()

    var storeName by remember { mutableStateOf("") }
    var waNumber by remember { mutableStateOf("") }
    var deliveryNote by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var apiUrl by remember { mutableStateOf(state.apiUrl) }

    LaunchedEffect(state.settings) {
        storeName = state.settings.store_name
        waNumber = state.settings.wa_number
        deliveryNote = state.settings.delivery_note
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
                            apiUrl = it
                            viewModel.clearMessages()
                        },
                        label = { Text("URL Web App Apps Script") },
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
                            viewModel.saveSettings(
                                storeName = storeName,
                                waNumber = waNumber,
                                deliveryNote = deliveryNote,
                                newPin = newPin,
                                newApiUrl = apiUrl
                            )
                            newPin = ""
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
}
