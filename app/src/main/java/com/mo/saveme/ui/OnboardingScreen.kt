package com.mo.saveme.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mo.saveme.data.Prefs

private data class OnboardStep(
    val icon: ImageVector,
    val tint: Color,
    val title: String,
    val body: String,
    val action: String
)

/**
 * First run: three cards, one permission each, one button each. Nothing is asked
 * for before the person knows why.
 */
@Composable
fun OnboardingScreen(prefs: Prefs, onDone: () -> Unit) {
    val context = LocalContext.current
    var step by remember { mutableStateOf(0) }

    val steps = listOf(
        OnboardStep(
            icon = Icons.Filled.LocationOn,
            tint = Color(0xFF35D07F),
            title = "موقعك عشان نلاقي أقرب مساعدة",
            body = "بنستخدم موقعك عشان نعرض أقرب مستشفى أو مطافئ أو مركز خدمة، وبنحفظ آخر موقع على تليفونك عشان يشتغل من غير نت.",
            action = "اسمح بالموقع"
        ),
        OnboardStep(
            icon = Icons.Filled.Notifications,
            tint = Color(0xFF4DA3FF),
            title = "إشعار عشان يوصلك في وقته",
            body = "إشعار Save Me بيفضل ظاهر على شاشة القفل، فيه زرار استغاثة وزرار خدمات — من غير ما تفتح التطبيق.",
            action = "اسمح بالإشعارات"
        ),
        OnboardStep(
            icon = Icons.Filled.Lock,
            tint = Color(0xFFFF9F45),
            title = "تنبيه على شاشة القفل",
            body = "أندرويد بيسمح بتنبيه كامل فوق القفل بإذنك. لو الإذن ده مقفول، هيظهر إشعار عادي بدل الشاشة الكاملة.",
            action = "افتح الإعداد"
        )
    )

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { step += 1 }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { step += 1 }

    AnimatedContent(
        targetState = step,
        transitionSpec = {
            (slideInHorizontally(animationSpec = tween(280)) { it / 4 } + fadeIn(tween(220)))
                .togetherWith(slideOutHorizontally(tween(220)) { -it / 6 } + fadeOut(tween(180)))
        },
        label = "onboarding"
    ) { current ->
        if (current >= steps.size) {
            prefs.onboardingDone = true
            onDone()
            Box(Modifier.fillMaxSize())
        } else {
            val item = steps[current]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .clip(CircleShape)
                        .background(item.tint.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        item.icon,
                        contentDescription = null,
                        tint = item.tint,
                        modifier = Modifier.size(48.dp)
                    )
                }
                Spacer(Modifier.height(26.dp))
                Text(
                    item.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    item.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(34.dp))
                Button(
                    onClick = {
                        when (current) {
                            0 -> locationLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                            1 -> {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    step += 1
                                }
                            }
                            else -> {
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
                                step += 1
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(item.action, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = { step += 1 }) {
                    Text(if (current == steps.size - 1) "خلصت" else "بعدين")
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    steps.indices.forEach { index ->
                        Box(
                            Modifier
                                .padding(horizontal = 4.dp)
                                .size(width = if (index == current) 22.dp else 8.dp, height = 8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (index == current) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                )
                        )
                    }
                }
            }
        }
    }
}
