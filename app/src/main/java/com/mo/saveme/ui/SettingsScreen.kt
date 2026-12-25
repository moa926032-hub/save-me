package com.mo.saveme.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.mo.saveme.BuildConfig
import com.mo.saveme.data.AuthStore
import com.mo.saveme.data.Prefs
import com.mo.saveme.service.GuardService
import com.mo.saveme.service.Notifications

@Composable
fun SettingsScreen(prefs: Prefs, onBack: () -> Unit, onLock: () -> Unit = {}) {
    val context = LocalContext.current
    var groqKey by remember { mutableStateOf(if (prefs.hasOwnGroqKey) prefs.groqKey else "") }
    var sosNumber by remember { mutableStateOf(prefs.sosNumber) }
    var contact by remember { mutableStateOf(prefs.trustedContact) }
    var guardOn by remember { mutableStateOf(prefs.guardEnabled) }
    var crashOn by remember { mutableStateOf(prefs.crashDetection) }
    var savedFlash by remember { mutableStateOf(false) }
    val auth = remember { AuthStore(context) }
    var biometricOn by remember { mutableStateOf(auth.biometricEnabled) }
    var fullName by remember { mutableStateOf(prefs.fullName) }
    var bloodType by remember { mutableStateOf(prefs.bloodType) }
    var allergies by remember { mutableStateOf(prefs.allergies) }
    var conditions by remember { mutableStateOf(prefs.conditions) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) {
                Icon(Icons.Filled.ChevronLeft, contentDescription = null)
                Text("رجوع")
            }
            Text(
                "الإعدادات",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        GroupCard {
            SectionTitle("المساعد")
            Spacer(Modifier.height(8.dp))
            SettingsRow(
                icon = Icons.Filled.Key,
                tint = Color(0xFF9C6BFF),
                title = "مفتاح Groq",
                subtitle = when {
                    prefs.hasOwnGroqKey -> "مفتاحك محفوظ على الجهاز"
                    BuildConfig.GROQ_API_KEY.isNotBlank() -> "شغال بمفتاح مدمج في البناء"
                    else -> "مش متسجل"
                }
            )
            OutlinedTextField(
                value = groqKey,
                onValueChange = { groqKey = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Groq API key") },
                visualTransformation = PasswordVisualTransformation(),
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done)
            )
            Spacer(Modifier.height(8.dp))
            Row {
                Button(onClick = {
                    prefs.groqKey = groqKey
                    savedFlash = true
                }) { Text(if (savedFlash) "اتحفظ ✓" else "حفظ المفتاح") }
                if (prefs.hasOwnGroqKey) {
                    TextButton(onClick = {
                        prefs.groqKey = ""
                        groqKey = ""
                        savedFlash = false
                    }) { Text("امسح") }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        GroupCard {
            SectionTitle("أرقامك")
            Spacer(Modifier.height(6.dp))
            SettingsRow(
                icon = Icons.Filled.Phone,
                tint = Color(0xFF35D07F),
                title = "رقم الاستغاثة",
                subtitle = "الافتراضي $sosNumber"
            )
            OutlinedTextField(
                value = sosNumber,
                onValueChange = { sosNumber = it; prefs.sosNumber = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("رقم الاستغاثة الافتراضي") },
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = contact,
                onValueChange = { contact = it; prefs.trustedContact = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("رقم شخص تثق فيه (اختياري)") },
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )
        }

        Spacer(Modifier.height(12.dp))
        GroupCard {
            SectionTitle("وضع الاستعداد")
            Spacer(Modifier.height(4.dp))
            SettingsRow(
                icon = Icons.Filled.Bolt,
                tint = Color(0xFFFFC53D),
                title = "إشعار Save Me على شاشة القفل",
                subtitle = "زرار استغاثة وزرار خدمات من غير ما تفتح التطبيق",
                trailing = {
                    ToggleSwitch(checked = guardOn) { value ->
                        guardOn = value
                        prefs.guardEnabled = value
                        if (value) GuardService.start(context) else GuardService.stop(context)
                    }
                }
            )
            SettingsRow(
                icon = Icons.Filled.ReportProblem,
                tint = Color(0xFFFF6B6B),
                title = "كشف الصدمات",
                subtitle = "تنبيه تجريبي لو حسّينا بصدمة قوية",
                trailing = {
                    ToggleSwitch(checked = crashOn) { value ->
                        crashOn = value
                        prefs.crashDetection = value
                        if (guardOn) GuardService.start(context)
                    }
                }
            )
        }

        Spacer(Modifier.height(12.dp))
        GroupCard {
            SectionTitle("الأذونات")
            Spacer(Modifier.height(4.dp))
            SettingsRow(
                icon = Icons.Filled.Notifications,
                tint = Color(0xFF4DA3FF),
                title = "الإشعارات",
                subtitle = if (Notifications.canPostNotifications(context)) "مسموح" else "مقفول — لازم تفتحه",
                trailing = { Chevron() },
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        )
                    }
                }
            )
            SettingsRow(
                icon = Icons.Filled.Lock,
                tint = Color(0xFFFF9F45),
                title = "التنبيه الكامل على شاشة القفل",
                subtitle = if (Notifications.canUseFullScreenIntent(context)) "مسموح" else "محتاج تفعيل",
                trailing = { Chevron() },
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        try {
                            context.startActivity(
                                Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
                                    .setData(Uri.parse("package:${context.packageName}"))
                            )
                        } catch (e: Exception) {
                            openAppSettings(context)
                        }
                    } else {
                        openAppSettings(context)
                    }
                }
            )
            SettingsRow(
                icon = Icons.Filled.LocationOn,
                tint = Color(0xFF35D07F),
                title = "الموقع في الخلفية",
                subtitle = "من إعدادات التطبيق",
                trailing = { Chevron() },
                onClick = { openAppSettings(context) }
            )
        }

        Spacer(Modifier.height(12.dp))
        GroupCard {
            SectionTitle("بطاقة الطوارئ")
            Spacer(Modifier.height(4.dp))
            Text(
                "بتظهر على شاشة الاستغاثة عشان اللي يساعدك يعرفها من غير ما يسأل.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it; prefs.fullName = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("الاسم") },
                shape = RoundedCornerShape(14.dp),
                singleLine = true
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = bloodType,
                onValueChange = { bloodType = it; prefs.bloodType = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("فصيلة الدم (مثال O+)") },
                shape = RoundedCornerShape(14.dp),
                singleLine = true
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = allergies,
                onValueChange = { allergies = it; prefs.allergies = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("حساسية من أدوية أو أكل") },
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = conditions,
                onValueChange = { conditions = it; prefs.conditions = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("أمراض مزمنة أو أدوية بتاخدها") },
                shape = RoundedCornerShape(14.dp)
            )
        }

        Spacer(Modifier.height(12.dp))
        GroupCard {
            SectionTitle("الأمان")
            Spacer(Modifier.height(4.dp))
            SettingsRow(
                icon = Icons.Filled.Fingerprint,
                tint = Color(0xFF35D07F),
                title = "فتح بالبصمة",
                subtitle = if (biometricOn) "مفعّل" else "مقفول — بيفتح بالرقم السري",
                trailing = {
                    ToggleSwitch(checked = biometricOn) { value ->
                        val activity = context as? androidx.fragment.app.FragmentActivity
                        if (value && activity != null && biometricAvailable(activity)) {
                            promptBiometric(
                                activity = activity,
                                title = "تفعيل البصمة",
                                subtitle = "بصمة إيدك تفضل على تليفونك",
                                onSuccess = {
                                    auth.biometricEnabled = true
                                    biometricOn = true
                                },
                                onFail = { }
                            )
                        } else {
                            auth.biometricEnabled = false
                            biometricOn = false
                        }
                    }
                }
            )
            SettingsRow(
                icon = Icons.Filled.Security,
                tint = Color(0xFF4DA3FF),
                title = "اقفل التطبيق دلوقتي",
                subtitle = "هيطلب البصمة أو الرقم السري تاني",
                trailing = { Chevron() },
                onClick = onLock
            )
            SettingsRow(
                icon = Icons.Filled.Logout,
                tint = Color(0xFFFF6B6B),
                title = "تسجيل خروج",
                subtitle = "بيمسح الرقم السري ويرجّعك لشاشة التسجيل",
                trailing = { Chevron() },
                onClick = {
                    auth.clear()
                    onLock()
                }
            )
        }

        Spacer(Modifier.height(12.dp))
        GroupCard {
            SectionTitle("إيه اللي بيشتغل فين")
            Spacer(Modifier.height(8.dp))
            InfoCard(
                title = "شاشة القفل — بصراحة",
                body = "أندرويد 10+ بيمنع أي تطبيق يفتح نفسه فوق القفل غير المكالمات والمنبهات.\n" +
                    "• اللي بيشتغل على أندرويد القياسي: إشعار Save Me الثابت على شاشة القفل، وبزرار واحد تفتح الاستغاثة أو الخدمات؛ والتنبيه الكامل لما إذنه يكون مفتوح.\n" +
                    "• اللي بيعتمد على الشركة المصنعة: صف الاختصارات اللي تحت الشاشة بتحدده الشركة مش التطبيق؛ وكذلك إظهار مفاتيح الإعدادات السريعة على شاشة القفل.\n" +
                    "• اللي بنعمله: بلاطة (Tile) في الإعدادات السريعة، فبتوصل للخدمات من غير ما تفتح التطبيق كله."
            )
            Spacer(Modifier.height(8.dp))
            InfoCard(
                title = "حالة المفاتيح",
                body = buildString {
                    append("الخرائط: OpenStreetMap + MapLibre (مجاني، بدون مفتاح)")
                    append("\nGroq: ")
                    append(if (prefs.groqKey.isBlank()) "مش متسجل" else "جاهز")
                    append("\nFirebase: ")
                    append(if (BuildConfig.FIREBASE_CONFIGURED) "متهيّأ" else "مش متهيّأ (السحابة مقفولة، والتطبيق شغال عادي)")
                }
            )
            Spacer(Modifier.height(8.dp))
            InfoCard(
                title = "عن التطبيق",
                body = "Save Me نسخة 1.1 — فكرة Mo. بيدلك على أقرب مكان يقدم الخدمة اللي محتاجها، وبيساعدك تفهم حالتك. مش جهة طوارئ، ومش بيبعت إسعاف، ومش بديل عن مكالمة 123."
            )
        }

        Spacer(Modifier.height(30.dp))
    }
}

@Composable
private fun GroupCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp), content = content)
    }
}

@Composable
private fun Chevron() {
    Icon(
        Icons.Filled.ChevronLeft,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

private fun openAppSettings(context: android.content.Context) {
    context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.parse("package:${context.packageName}"))
    )
}
