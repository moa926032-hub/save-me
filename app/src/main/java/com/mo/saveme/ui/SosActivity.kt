package com.mo.saveme.ui

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mo.saveme.data.CloudSync
import com.mo.saveme.data.Prefs
import com.mo.saveme.util.Intents
import kotlinx.coroutines.delay

/**
 * One tap from the lock-screen notification lands here. Five seconds of countdown
 * so a pocket tap can be undone, then the call is placed.
 */
class SosActivity : ComponentActivity() {

    companion object {
        const val EXTRA_NUMBER = "number"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val prefs = Prefs(this)
        val extra = intent?.getStringExtra(EXTRA_NUMBER).orEmpty()
        val number = extra.ifBlank { prefs.sosNumber.ifBlank { "123" } }
        CloudSync.logEvent(this, "sos_opened", mapOf("number" to number))

        setContent {
            SaveMeTheme {
                SosContent(
                    number = number,
                    trustedContact = prefs.trustedContact,
                    prefs = prefs,
                    onCancel = { finish() }
                )
            }
        }
    }
}

@Composable
private fun SosContent(
    number: String,
    trustedContact: String,
    prefs: Prefs,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    var secondsLeft by remember { mutableStateOf(5) }
    var called by remember { mutableStateOf(false) }

    LaunchedEffect(secondsLeft, called) {
        if (called) return@LaunchedEffect
        if (secondsLeft <= 0) {
            called = true
            CloudSync.logEvent(context, "sos_call", mapOf("number" to number))
            Intents.call(context, number)
            haptic(context)
        } else {
            delay(1000)
            secondsLeft -= 1
        }
    }

    val progress by animateFloatAsState(
        targetValue = if (called) 1f else (5 - secondsLeft) / 5f,
        animationSpec = tween(900),
        label = "countdown"
    )
    val successScale by animateFloatAsState(
        targetValue = if (called) 1f else 0.4f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "successScale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(190.dp)) {
                val stroke = 14.dp.toPx()
                drawArc(
                    color = Color(0x44FFFFFF),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = Color.White,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            if (called) {
                Text(
                    text = "✓",
                    fontSize = 62.sp,
                    color = Color.White,
                    modifier = Modifier.graphicsLayer {
                        scaleX = successScale
                        scaleY = successScale
                        alpha = successScale.coerceIn(0f, 1f)
                    }
                )
            } else {
                Text(
                    text = "$secondsLeft",
                    fontSize = 62.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        EmergencyCard(prefs)
        Spacer(Modifier.height(14.dp))
        Text(
            text = if (called) "جاري الاتصال بـ $number" else "هنتصل بـ $number",
            style = MaterialTheme.typography.titleMedium,
            color = Color(0xFFFFDADA),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (called) "سيب المكالمة تكمل — الإسعاف بيحدد موقعك منها" else "اضغط إلغاء لو مش محتاج",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xCCFFDADA),
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(26.dp))
        Button(
            onClick = {
                called = true
                CloudSync.logEvent(context, "sos_call_manual", mapOf("number" to number))
                Intents.call(context, number)
                haptic(context)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = Color(0xFF7F0000)
            )
        ) {
            Text("اتصل دلوقتي", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = {
                val prefs = Prefs(context)
                val lat = if (prefs.hasLastFix) prefs.lastLat else null
                val lon = if (prefs.hasLastFix) prefs.lastLon else null
                Intents.shareLocation(context, lat, lon, "محتاج مساعدة — ده موقعي")
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF3A0B0B),
                contentColor = Color.White
            )
        ) {
            Text("ابعت موقعي لحد")
        }
        if (trustedContact.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = {
                    val prefs = Prefs(context)
                    val lat = if (prefs.hasLastFix) prefs.lastLat else null
                    val lon = if (prefs.hasLastFix) prefs.lastLon else null
                    Intents.smsLocation(context, trustedContact, lat, lon)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Text("SMS لـ $trustedContact", color = Color.White)
            }
        }
        Spacer(Modifier.height(18.dp))
        OutlinedButton(
            onClick = onCancel,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Text("إلغاء", color = Color.White)
        }
    }
}

private fun haptic(context: Context) {
    try {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator != null && vibrator.hasVibrator()) {
            vibrator.vibrate(VibrationEffect.createOneShot(120, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    } catch (e: Exception) {
        // haptics are a nicety
    }
}

/** Name, blood type, allergies and conditions: what a helper needs at a glance. */
@Composable
private fun EmergencyCard(prefs: Prefs) {
    val lines = buildList {
        if (prefs.fullName.isNotBlank()) add("الاسم: ${prefs.fullName}")
        if (prefs.bloodType.isNotBlank()) add("فصيلة الدم: ${prefs.bloodType}")
        if (prefs.allergies.isNotBlank()) add("حساسية: ${prefs.allergies}")
        if (prefs.conditions.isNotBlank()) add("حالة مزمنة: ${prefs.conditions}")
        if (prefs.trustedContact.isNotBlank()) add("شخص للتواصل: ${prefs.trustedContact}")
    }
    if (lines.isEmpty()) return
    androidx.compose.material3.Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = Color(0x33FFFFFF)
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(
                "بطاقة الطوارئ",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFFFFDADA)
            )
            Spacer(Modifier.height(4.dp))
            lines.forEach { line ->
                Text(
                    line,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White
                )
            }
        }
    }
}
