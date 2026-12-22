package com.mo.saveme

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.mo.saveme.data.Prefs
import com.mo.saveme.data.ServiceType
import com.mo.saveme.data.Services
import com.mo.saveme.service.GuardService
import com.mo.saveme.ui.AssistantScreen
import com.mo.saveme.ui.HomeScreen
import com.mo.saveme.ui.NearbyScreen
import com.mo.saveme.ui.OnboardingScreen
import com.mo.saveme.ui.QuickPanelActivity
import com.mo.saveme.ui.SaveMeTheme
import com.mo.saveme.ui.SettingsScreen
import com.mo.saveme.ui.SosActivity

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = Prefs(this)
        val requestedService = intent?.getStringExtra(EXTRA_OPEN_SERVICE)

        setContent {
            SaveMeTheme {
                var onboarded by remember { mutableStateOf(prefs.onboardingDone) }
                if (!onboarded) {
                    OnboardingScreen(prefs = prefs, onDone = { onboarded = true })
                } else {
                    MainScaffold(
                        prefs = prefs,
                        requestedService = requestedService,
                        onSos = { startActivity(Intent(this, SosActivity::class.java)) },
                        onQuickPanel = { startActivity(Intent(this, QuickPanelActivity::class.java)) },
                        onTestAlert = {
                            GuardService.alert(this, "تجربة: كده التنبيه بيظهر على شاشة القفل")
                        }
                    )
                }
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_SERVICE = "open_service"
    }
}

@Composable
private fun MainScaffold(
    prefs: Prefs,
    requestedService: String?,
    onSos: () -> Unit,
    onQuickPanel: () -> Unit,
    onTestAlert: () -> Unit
) {
    var screen by rememberSaveable {
        mutableStateOf(if (requestedService != null) "nearby" else "home")
    }
    var nearbyId by rememberSaveable { mutableStateOf(requestedService) }

    fun openService(service: ServiceType) {
        nearbyId = service.id
        screen = "nearby"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (screen != "nearby") {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    NavigationBarItem(
                        selected = screen == "home",
                        onClick = { screen = "home" },
                        icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                        label = { Text("الرئيسية") }
                    )
                    NavigationBarItem(
                        selected = screen == "assistant",
                        onClick = { screen = "assistant" },
                        icon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null) },
                        label = { Text("المساعد") }
                    )
                    NavigationBarItem(
                        selected = screen == "settings",
                        onClick = { screen = "settings" },
                        icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                        label = { Text("الإعدادات") }
                    )
                }
            }
        }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            AnimatedContent(
                targetState = screen,
                transitionSpec = {
                    (fadeIn(tween(220)) + scaleIn(tween(240), initialScale = 0.94f))
                        .togetherWith(fadeOut(tween(150)) + scaleOut(tween(200), targetScale = 1.02f))
                },
                label = "screens"
            ) { current ->
                when (current) {
                    "nearby" -> {
                        val service = Services.byId(nearbyId) ?: Services.hospital
                        NearbyScreen(
                            service = service,
                            onBack = { screen = "home" },
                            onAssistant = { screen = "assistant" }
                        )
                    }
                    "assistant" -> AssistantScreen(
                        prefs = prefs,
                        onOpenService = { openService(it) },
                        onOpenSettings = { screen = "settings" }
                    )
                    "settings" -> SettingsScreen(
                        prefs = prefs,
                        onBack = { screen = "home" }
                    )
                    else -> HomeScreen(
                        prefs = prefs,
                        onOpenService = { openService(it) },
                        onSos = onSos,
                        onQuickPanel = onQuickPanel,
                        onAssistant = { screen = "assistant" },
                        onSettings = { screen = "settings" },
                        onTestAlert = onTestAlert
                    )
                }
            }
        }
    }
}
