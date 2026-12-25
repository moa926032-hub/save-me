package com.mo.saveme

import android.content.Intent
import android.os.Bundle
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.mo.saveme.data.AuthStore
import com.mo.saveme.data.Prefs
import com.mo.saveme.data.ServiceType
import com.mo.saveme.data.Services
import com.mo.saveme.service.GuardService
import com.mo.saveme.ui.AssistantScreen
import com.mo.saveme.ui.HomeScreen
import com.mo.saveme.ui.LockScreen
import com.mo.saveme.ui.NearbyScreen
import com.mo.saveme.ui.OnboardingScreen
import com.mo.saveme.ui.QuickPanelActivity
import com.mo.saveme.ui.SaveMeTheme
import com.mo.saveme.ui.SettingsScreen
import com.mo.saveme.ui.SetupScreen
import com.mo.saveme.ui.SosActivity

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = Prefs(this)
        val auth = AuthStore(this)
        val requestedService = intent?.getStringExtra(EXTRA_OPEN_SERVICE)

        setContent {
            SaveMeTheme {
                var onboarded by remember { mutableStateOf(prefs.onboardingDone) }
                var locked by remember { mutableStateOf(!auth.unlocked) }
                var setupDone by remember { mutableStateOf(auth.hasPin) }
                var backgroundedAt by remember { mutableStateOf(0L) }

                val owner = LocalLifecycleOwner.current
                DisposableEffect(owner) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_STOP -> backgroundedAt = System.currentTimeMillis()
                            Lifecycle.Event.ON_START -> {
                                if (backgroundedAt > 0 &&
                                    System.currentTimeMillis() - backgroundedAt > 60_000L &&
                                    auth.hasPin
                                ) {
                                    auth.unlocked = false
                                    locked = true
                                }
                            }
                            else -> Unit
                        }
                    }
                    owner.lifecycle.addObserver(observer)
                    onDispose { owner.lifecycle.removeObserver(observer) }
                }

                when {
                    !onboarded -> OnboardingScreen(prefs = prefs, onDone = { onboarded = true })
                    !setupDone -> SetupScreen(prefs = prefs, auth = auth, onDone = { setupDone = true })
                    locked -> LockScreen(auth = auth, prefs = prefs, onUnlocked = { locked = false })
                    else -> MainScaffold(
                        prefs = prefs,
                        requestedService = requestedService,
                        onSos = { startActivity(Intent(this, SosActivity::class.java)) },
                        onQuickPanel = { startActivity(Intent(this, QuickPanelActivity::class.java)) },
                        onTestAlert = {
                            GuardService.alert(this, "تجربة: كده التنبيه بيظهر على شاشة القفل")
                        },
                        onLock = {
                            auth.unlocked = false
                            setupDone = auth.hasPin
                            locked = true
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
    onTestAlert: () -> Unit,
    onLock: () -> Unit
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
                        onBack = { screen = "home" },
                        onLock = onLock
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
