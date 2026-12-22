package com.mo.saveme.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.mo.saveme.BuildConfig
import com.mo.saveme.data.Prefs
import com.mo.saveme.service.GuardService
import com.mo.saveme.service.Notifications

@Composable
fun SettingsScreen(prefs: Prefs, onBack: () -> Unit) {
    val context = LocalContext.current
    var groqKey by remember { mutableStateOf(if (prefs.hasOwnGroqKey) prefs.groqKey else "") }
    var sosNumber by remember { mutableStateOf(prefs.sosNumber) }
    var contact by remember { mutableStateOf(prefs.trustedContact) }
    var guardOn by remember { mutableStateOf(prefs.guardEnabled) }
    var crashOn by remember { mutableStateOf(prefs.crashDetection) }
    var savedFlash by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("رجوع") }
            Text(
                "الإعدادات",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        SectionTitle("مفتاح المساعد (Groq)")
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = groqKey,
            onValueChange = { groqKey = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Groq API key") },
            placeholder = { Text(if (BuildConfig.GROQ_API_KEY.isNotBlank()) "فيه مفتاح جاهز من البناء" else "gsk_...") },
            visualTransformation = PasswordVisualTransformation(),
            shape = RoundedCornerShape(14.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                prefs.groqKey = groqKey
                savedFlash = true
            }) { Text("حفظ المفتاح") }
            if (prefs.hasOwnGroqKey) {
                TextButton(onClick = {
                    prefs.groqKey = ""
                    groqKey = ""
                }) { Text("امسح المفتاح") }
            }
        }
        Text(
            when {
                savedFlash -> "اتحفظ."
                prefs.hasOwnGroqKey -> "مفتاحك محفوظ على الجهاز."
                BuildConfig.GROQ_API_KEY.isNotBlank() -> "شغال بمفتاح مدمج في نسخة البناء. تقدر تحط مفتاحك هنا لو حبيت."
                else -> "مفيش مفتاح. المساعد مش هيشتغل غير لما تحط مفتاح."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(18.dp))
        SectionTitle("أرقامك")
        Spacer(Modifier.height(6.dp))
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

        Spacer(Modifier.height(18.dp))
        SectionTitle("وضع الاستعداد")
        Spacer(Modifier.height(6.dp))
        ToggleRow(
            title = "إشعار Save Me على شاشة القفل",
            body = "بيفضل ظاهر وفيه زرار استغاثة وزرار خدمات، من غير ما تفتح التطبيق.",
            checked = guardOn,
            onChange = { value ->
                guardOn = value
                prefs.guardEnabled = value
                if (value) GuardService.start(context) else GuardService.stop(context)
            }
        )
        ToggleRow(
            title = "كشف الصدمات",
            body = "لو حسّينا بصدمة قوية، التطبيق ينبّهك على شاشة القفل. تجريبي ومش دقيق زي أجهزة الطوارئ.",
            checked = crashOn,
            onChange = { value ->
                crashOn = value
                prefs.crashDetection = value
                if (guardOn) GuardService.start(context)
            }
        )

        Spacer(Modifier.height(18.dp))
        SectionTitle("الأذونات")
        Spacer(Modifier.height(6.dp))
        PermissionRow(
            title = "الإشعارات",
            state = if (Notifications.canPostNotifications(context)) "مسموح" else "مقفول",
            action = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    )
                }
            }
        )
        PermissionRow(
            title = "التنبيه الكامل على شاشة القفل",
            state = if (Notifications.canUseFullScreenIntent(context)) "مسموح" else "محتاج تفعيل",
            action = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    try {
                        context.startActivity(
                            Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
                                .setData(Uri.parse("package:${context.packageName}"))
                        )
                    } catch (e: Exception) {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                .setData(Uri.parse("package:${context.packageName}"))
                        )
                    }
                }
            }
        )
        PermissionRow(
            title = "الموقع في الخلفية",
            state = "من إعدادات التطبيق",
            action = {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                        .setData(Uri.parse("package:${context.packageName}"))
                )
            }
        )

        Spacer(Modifier.height(18.dp))
        SectionTitle("إيه اللي بيشتغل فين")
        Spacer(Modifier.height(6.dp))
        InfoCard(
            title = "شاشة القفل — بصراحة",
            body = "أندرويد 10+ بيمنع أي تطبيق يفتح نفسه فوق القفل غير المكالمات والمنبهات.\n" +
                "• اللي بيشتغل على أندرويد القياسي: إشعار Save Me الثابت على شاشة القفل، وبزرار واحد تفتح الاستغاثة أو الخدمات؛ والتنبيه الكامل (full-screen) لما إذنه يكون مفتوح.\n" +
                "• اللي بيعتمد على الشركة المصنعة: صف الاختصارات اللي تحت الشاشة (الشورت كت) بتحدده الشركة مش التطبيق؛ وكذلك إظهار مفاتيح الإعدادات السريعة على شاشة القفل. لو مش ظاهر عندك، ضيف اختصار Save Me من إعدادات شاشة القفل عندك.\n" +
                "• اللي بنعمله: بلاطة (Tile) في الإعدادات السريعة بزرار واحد، فبتوصل للخدمات من غير ما تفتح التطبيق كله."
        )
        Spacer(Modifier.height(10.dp))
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

        Spacer(Modifier.height(10.dp))
        InfoCard(
            title = "عن التطبيق",
            body = "Save Me نسخة 1.0 — فكرة Mo. بيدلك على أقرب مكان يقدم الخدمة اللي محتاجها، وبيساعدك تفهم حالتك. مش جهة طوارئ، ومش بيبعت إسعاف، ومش بديل عن مكالمة 123."
        )

        Spacer(Modifier.height(30.dp))
    }
}

@Composable
private fun ToggleRow(
    title: String,
    body: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun PermissionRow(title: String, state: String, action: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(
            state,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(onClick = action) { Text("افتح") }
    }
}
