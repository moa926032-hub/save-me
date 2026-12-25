package com.mo.saveme.ui

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.mo.saveme.data.AuthStore
import com.mo.saveme.data.Prefs

/** True when this phone has an enrolled fingerprint/face the app may use. */
fun biometricAvailable(activity: FragmentActivity): Boolean {
    val manager = BiometricManager.from(activity)
    return manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
        BiometricManager.BIOMETRIC_SUCCESS
}

/** Shows the system fingerprint sheet. Only success is acted on. */
fun promptBiometric(
    activity: FragmentActivity,
    title: String,
    subtitle: String,
    onSuccess: () -> Unit,
    onFail: (String) -> Unit
) {
    val executor = ContextCompat.getMainExecutor(activity)
    val prompt = BiometricPrompt(
        activity,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                onFail(errString.toString())
            }
        }
    )
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setSubtitle(subtitle)
        .setNegativeButtonText("استخدم الرقم السري")
        .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
        .build()
    prompt.authenticate(info)
}

/** First run sign-up: a name, a PIN, and an optional fingerprint. All local. */
@Composable
fun SetupScreen(prefs: Prefs, auth: AuthStore, onDone: () -> Unit) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    var step by remember { mutableStateOf(0) }
    var name by remember { mutableStateOf(prefs.fullName) }
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (step) {
            0 -> {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp)
                    )
                }
                Spacer(Modifier.height(22.dp))
                Text(
                    "أهلاً بيك في Save Me",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "اسمك ورقم سري بسيط، وبعدها تفتح التطبيق ببصمة إيدك. كل ده بيتخزن على تليفونك بس.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(26.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("اسمك") },
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        if (name.trim().length < 2) {
                            error = "اكتب اسمك الأول"
                        } else {
                            prefs.fullName = name
                            error = null
                            step = 1
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(18.dp)
                ) { Text("التالي", fontSize = 17.sp) }
                error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }

            1 -> {
                Text(
                    "اختار رقم سري",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "من 4 لـ6 أرقام. هتحتاجه لو البصمة مش متاحة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(20.dp))
                PinDots(length = pin.length, total = 6)
                Spacer(Modifier.height(18.dp))
                Keypad(
                    onDigit = { digit ->
                        if (pin.length < 6) pin += digit
                        error = null
                    },
                    onBackspace = { if (pin.isNotEmpty()) pin = pin.dropLast(1) },
                    extra = {
                        IconButton(onClick = {
                            if (pin.length < 4) {
                                error = "الرقم السري 4 أرقام على الأقل"
                            } else {
                                step = 2
                            }
                        }) {
                            Text("التالي", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                )
                error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }

            2 -> {
                Text(
                    "أكّد الرقم السري",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(20.dp))
                PinDots(length = confirm.length, total = 6)
                Spacer(Modifier.height(18.dp))
                Keypad(
                    onDigit = { digit ->
                        if (confirm.length < 6) confirm += digit
                        error = null
                    },
                    onBackspace = { if (confirm.isNotEmpty()) confirm = confirm.dropLast(1) },
                    extra = {
                        IconButton(onClick = {
                            if (confirm == pin && pin.length >= 4) {
                                auth.setPin(pin)
                                error = null
                                step = 3
                            } else {
                                error = "الرقمين مش زي بعض"
                                confirm = ""
                            }
                        }) {
                            Text("تأكيد", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                )
                error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }

            else -> {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF35D07F).copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Fingerprint,
                        contentDescription = null,
                        tint = Color(0xFF35D07F),
                        modifier = Modifier.size(46.dp)
                    )
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    "تفتح بالبصمة؟",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (activity != null && biometricAvailable(activity)) {
                        "هتقدر تفتح التطبيق ببصمة إيدك بدل الرقم السري، والرقم السري يفضل احتياطي."
                    } else {
                        "التليفون ده مفيهوش بصمة مسجلة. تقدر تفعّلها من إعدادات التليفون بعدين."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                if (activity != null && biometricAvailable(activity)) {
                    Button(
                        onClick = {
                            promptBiometric(
                                activity = activity,
                                title = "تأكيد البصمة",
                                subtitle = "بصمة إيدك تفضل على تليفونك",
                                onSuccess = {
                                    auth.biometricEnabled = true
                                    auth.unlocked = true
                                    onDone()
                                },
                                onFail = { error = it }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(18.dp)
                    ) { Text("فعّل البصمة", fontSize = 17.sp) }
                    Spacer(Modifier.height(6.dp))
                }
                TextButton(onClick = {
                    auth.unlocked = true
                    onDone()
                }) { Text("كمّل بالرقم السري") }
                error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

/** The gate shown every time the app comes back to the foreground. */
@Composable
fun LockScreen(auth: AuthStore, prefs: Prefs, onUnlocked: () -> Unit) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val canBiometric = auth.biometricEnabled && activity != null && biometricAvailable(activity)

    fun tryBiometric() {
        if (activity == null) return
        promptBiometric(
            activity = activity,
            title = "افتح Save Me",
            subtitle = "بصمة إيدك",
            onSuccess = {
                auth.unlocked = true
                onUnlocked()
            },
            onFail = { error = it }
        )
    }

    LaunchedEffect(Unit) {
        if (canBiometric) tryBiometric()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Save Me",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            prefs.fullName.ifBlank { "أهلاً" },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
        PinDots(length = pin.length, total = auth.pinLength.coerceAtLeast(4))
        Spacer(Modifier.height(18.dp))
        Keypad(
            onDigit = { digit ->
                if (pin.length < 6) {
                    pin += digit
                    error = null
                    if (pin.length >= auth.pinLength && auth.checkPin(pin)) {
                        auth.unlocked = true
                        onUnlocked()
                    }
                }
            },
            onBackspace = { if (pin.isNotEmpty()) pin = pin.dropLast(1) },
            extra = {
                if (canBiometric) {
                    IconButton(onClick = { tryBiometric() }) {
                        Icon(
                            Icons.Filled.Fingerprint,
                            contentDescription = "بصمة",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        )
        error?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "الاستغاثة شغالة من غير ما تفتح التطبيق — من الإشعار أو شاشة القفل.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun PinDots(length: Int, total: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(total) { index ->
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(
                        if (index < length) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    )
            )
        }
    }
}

@Composable
private fun Keypad(
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    extra: @Composable () -> Unit
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9")
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { digit ->
                    KeypadKey(digit) { onDigit(digit) }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(72.dp))
            KeypadKey("0") { onDigit("0") }
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .clickable { onBackspace() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Backspace, contentDescription = "امسح")
            }
        }
        Spacer(Modifier.height(8.dp))
        extra()
    }
}

@Composable
private fun KeypadKey(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 24.sp, fontWeight = FontWeight.Medium)
    }
}
