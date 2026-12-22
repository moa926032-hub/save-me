package com.mo.saveme.ui

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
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
                    onCancel = { finish() }
                )
            }
        }
    }
}

@Composable
private fun SosContent(number: String, trustedContact: String, onCancel: () -> Unit) {
    val context = LocalContext.current
    var secondsLeft by remember { mutableStateOf(5) }
    var called by remember { mutableStateOf(false) }

    LaunchedEffect(secondsLeft, called) {
        if (called) return@LaunchedEffect
        if (secondsLeft <= 0) {
            called = true
            CloudSync.logEvent(context, "sos_call", mapOf("number" to number))
            Intents.call(context, number)
        } else {
            delay(1000)
            secondsLeft -= 1
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "🚑", fontSize = 44.sp)
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (called) "جاري الاتصال" else "استغاثة",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            color = Color.White
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (called) "فتحنا الاتصال بـ $number" else "هنتصل بـ $number خلال $secondsLeft ثانية",
            style = MaterialTheme.typography.titleMedium,
            color = Color(0xFFFFDADA),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        LinearProgressIndicator(
            progress = { if (called) 1f else (5 - secondsLeft) / 5f },
            modifier = Modifier.fillMaxWidth(),
            color = Color.White,
            trackColor = Color(0x55FFFFFF)
        )
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = {
                called = true
                CloudSync.logEvent(context, "sos_call_manual", mapOf("number" to number))
                Intents.call(context, number)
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
        Spacer(Modifier.height(12.dp))
        Text(
            text = "لو الحالة خطيرة ومش قادر تتكلم، سيب المكالمة تكمل — الإسعاف بيحدد موقعك من المكالمة نفسها.",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xCCFFDADA),
            textAlign = TextAlign.Center
        )
    }
}
