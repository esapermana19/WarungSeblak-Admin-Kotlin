package com.esa.warungseblak

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.esa.warungseblak.fcm.OrderMessagingService
import com.esa.warungseblak.ui.screens.MainScaffold
import com.esa.warungseblak.ui.screens.SetupPinScreen
import com.esa.warungseblak.ui.screens.SplashScreen
import com.esa.warungseblak.ui.theme.WarungSeblakTheme

class MainActivity : ComponentActivity() {

    private var deepLinkTrxId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        deepLinkTrxId = intent?.getStringExtra(OrderMessagingService.EXTRA_TRX_ID)

        val app = application as WarungApp

        setContent {
            WarungSeblakTheme(dynamicColor = false) {
                var showSplash by remember { mutableStateOf(true) }
                var isLoggedIn by remember { mutableStateOf(app.prefsManager.isLoggedIn()) }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { /* User decision handled by OS */ }

                LaunchedEffect(isLoggedIn) {
                    if (isLoggedIn) {
                        val url = app.prefsManager.getApiUrl()
                        val pin = app.prefsManager.getPin()
                        if (url.isNotBlank() && pin.isNotBlank()) {
                            app.apiClient.getAdminSettings(url, pin).onSuccess { settings ->
                                val isOpen = settings.is_open != "false"
                                app.prefsManager.setStoreOpen(isOpen)
                            }
                        }

                        if (app.prefsManager.isStoreOpen()) {
                            app.subscribeOrdersTopic()
                            app.startStoreMonitorService()
                        } else {
                            app.unsubscribeOrdersTopic()
                            androidx.work.WorkManager.getInstance(this@MainActivity).cancelAllWork()
                            app.stopStoreMonitorService()
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                this@MainActivity,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!granted) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    }
                }

                if (showSplash) {
                    SplashScreen(
                        onFinished = { showSplash = false }
                    )
                } else if (isLoggedIn) {
                    MainScaffold(
                        deepLinkTrxId = deepLinkTrxId,
                        onDeepLinkConsumed = { deepLinkTrxId = null },
                        onLogout = { isLoggedIn = false }
                    )
                } else {
                    SetupPinScreen(
                        onLoginSuccess = { isLoggedIn = true }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val trxId = intent.getStringExtra(OrderMessagingService.EXTRA_TRX_ID)
        if (!trxId.isNullOrBlank()) {
            deepLinkTrxId = trxId
        }
    }
}
