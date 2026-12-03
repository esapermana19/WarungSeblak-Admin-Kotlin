package com.esa.warungseblak.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.esa.warungseblak.ui.theme.WarungBg
import com.esa.warungseblak.ui.theme.WarungRed
import com.esa.warungseblak.ui.theme.WarungTextPrimary
import com.esa.warungseblak.ui.theme.WarungTextSecondary
import kotlinx.coroutines.launch

@Composable
fun SetupPinScreen(
    onLoginSuccess: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as WarungApp
    val scope = rememberCoroutineScope()

    var apiUrl by remember { mutableStateOf(app.prefsManager.getApiUrl()) }
    var pin by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarungBg)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Outlined.Lock,
            contentDescription = null,
            tint = WarungRed,
            modifier = Modifier.size(40.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Admin Warung Seblak",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = WarungTextPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Masukkan URL Web App Apps Script dan PIN Admin",
            fontSize = 13.sp,
            color = WarungTextSecondary
        )

        Spacer(modifier = Modifier.height(24.dp))

        FlatCard {
            Column(modifier = Modifier.padding(16.dp)) {
                OutlinedTextField(
                    value = apiUrl,
                    onValueChange = {
                        apiUrl = it
                        errorMessage = null
                    },
                    label = { Text("URL Web App Apps Script") },
                    placeholder = { Text("https://script.google.com/macros/s/.../exec") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it.filter { ch -> ch.isDigit() }.take(12)
                        errorMessage = null
                    },
                    label = { Text("PIN Admin") },
                    placeholder = { Text("Contoh: 123456") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    ErrorBanner(message = errorMessage!!)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        val cleanUrl = apiUrl.trim()
                        val cleanPin = pin.trim()
                        if (!cleanUrl.startsWith("https://")) {
                            errorMessage = "URL Web App harus diawali dengan https://"
                            return@Button
                        }
                        if (cleanPin.isEmpty()) {
                            errorMessage = "PIN Admin wajib diisi"
                            return@Button
                        }

                        isLoading = true
                        errorMessage = null
                        scope.launch {
                            val result = app.apiClient.verifyPin(cleanUrl, cleanPin)
                            isLoading = false
                            result.fold(
                                onSuccess = { valid ->
                                    if (valid) {
                                        app.prefsManager.saveSession(cleanUrl, cleanPin)
                                        app.subscribeOrdersTopic()
                                        onLoginSuccess()
                                    } else {
                                        errorMessage = "PIN Admin salah"
                                    }
                                },
                                onFailure = { err ->
                                    errorMessage = err.message ?: "Gagal memverifikasi PIN"
                                }
                            )
                        }
                    },
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WarungRed,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text("Masuk Admin", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
