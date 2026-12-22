package com.mo.saveme.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.mo.saveme.ai.ChatMessage
import com.mo.saveme.ai.GroqClient
import com.mo.saveme.ai.Prompts
import com.mo.saveme.data.Prefs
import com.mo.saveme.data.ServiceType
import com.mo.saveme.data.Services
import com.mo.saveme.util.Intents
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class UiMessage(
    val text: String,
    val fromUser: Boolean,
    val serviceId: String? = null,
    val failed: Boolean = false
)

@Composable
fun AssistantScreen(
    prefs: Prefs,
    onOpenService: (ServiceType) -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val messages = remember { mutableStateListOf<UiMessage>() }
    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, sending) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem((messages.size - 1).coerceAtLeast(0))
        }
    }

    fun send(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || sending) return
        messages.add(UiMessage(trimmed, fromUser = true))
        input = ""
        sending = true
        scope.launch {
            val history = messages.filter { !it.failed }.dropLast(1)
                .map { ChatMessage(it.fromUser, it.text) }
            val result = GroqClient.ask(prefs.groqKey, Prompts.system, history, trimmed)
            result.onSuccess { reply ->
                val (clean, serviceId) = Prompts.splitServiceTag(reply)
                messages.add(UiMessage(clean, fromUser = false, serviceId = serviceId))
            }.onFailure { error ->
                messages.add(
                    UiMessage(
                        "مش قادر أوصل للمساعد: ${error.message ?: "خطأ غير معروف"}\nلو المفتاح مش متسجل، سجّله من الإعدادات.",
                        fromUser = false,
                        failed = true
                    )
                )
            }
            sending = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .imePadding()
    ) {
        Spacer(Modifier.height(10.dp))
        Text(
            "المساعد الذكي",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            "مش بديل عن مكالمة الإسعاف. الأرقام فوق على طول.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        EmergencyHeroCards(onCall = { Intents.dial(context, it) })
        Spacer(Modifier.height(10.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(Modifier.height(12.dp))
                        PulsingOrb()
                        Spacer(Modifier.height(12.dp))
                        InfoCard(
                            title = "اسألني في أي حاجة مستعجلة",
                            body = "أعراض، إسعافات أولية، تصرف آمن في حادثة، أو «أعرف أنهي خدمة أحتاج» وأنا أرشحلك الخدمة وأقرب مكان."
                        )
                        Spacer(Modifier.height(8.dp))
                        listOf(
                            "حاسس بألم في صدري وضيق نفس",
                            "حادثة عربية وفي حد مصاب",
                            "حروق في إيدي، أعمل إيه؟",
                            "محتاج أعرف أنهي خدمة أروحلها"
                        ).forEach { suggestion ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                onClick = { send(suggestion) }
                            ) {
                                Text(
                                    suggestion,
                                    modifier = Modifier.padding(12.dp),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }

            items(messages.size) { index ->
                val message = messages[index]
                val isLatestAssistant = !message.fromUser && index == messages.lastIndex
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(index, itemKey = index),
                    horizontalAlignment = if (message.fromUser) Alignment.Start else Alignment.End
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (message.fromUser) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else if (message.failed) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ) {
                        if (isLatestAssistant) {
                            TypewriterText(
                                text = message.text,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        } else {
                            Text(
                                text = message.text,
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    val service = Services.byId(message.serviceId)
                    if (service != null) {
                        Row(
                            modifier = Modifier.padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = { onOpenService(service) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("أقرب ${service.title}")
                            }
                            service.emergencyNumber?.let { number ->
                                TextButton(onClick = { Intents.call(context, number) }) {
                                    Text("اتصل $number")
                                }
                            }
                        }
                    }
                }
            }

            if (sending) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PulsingOrb(size = 34.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("بيفكر...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("اكتب حالتك باختصار...") },
                shape = RoundedCornerShape(14.dp),
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { send(input) })
            )
            IconButton(onClick = { send(input) }) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "ابعت")
            }
        }

        if (prefs.groqKey.isBlank()) {
            Button(
                onClick = onOpenSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Text("مفتاح Groq مش متسجل — سجّله من الإعدادات")
            }
        }
    }
}

/** Two soft rings breathing behind a solid dot: the assistant is thinking. */
@Composable
fun PulsingOrb(size: androidx.compose.ui.unit.Dp = 64.dp) {
    val transition = rememberInfiniteTransition(label = "orb")
    val scale by transition.animateFloat(
        initialValue = 0.82f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbScale"
    )
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbAlpha"
    )
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                }
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
        )
        Box(
            Modifier
                .size(size * 0.42f)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )
    }
}

/** Reveals the answer as if it were being typed, so the screen never looks frozen. */
@Composable
fun TypewriterText(text: String, style: TextStyle, modifier: Modifier = Modifier) {
    var shown by remember(text) { mutableStateOf(0) }
    LaunchedEffect(text) {
        val step = (text.length / 70).coerceAtLeast(1)
        var index = 0
        while (index < text.length) {
            index += step
            shown = index.coerceAtMost(text.length)
            delay(18)
        }
    }
    Text(text = text.take(shown), style = style, modifier = modifier)
}
