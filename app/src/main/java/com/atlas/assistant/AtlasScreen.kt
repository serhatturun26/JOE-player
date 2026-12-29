package com.atlas.assistant

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*

private val Sky = Color(0xFF75D9FF)
private val Ink = Color(0xFF050A16)
private val Panel = Color(0xFF101D33)
private val Line = Color(0xFF203652)
private val Pale = Color(0xFFE3EEFF)
private val Muted = Color(0xFFA1B5D0)

private val AtlasColors = darkColorScheme(
    primary = Sky,
    onPrimary = Color(0xFF052035),
    background = Ink,
    onBackground = Pale,
    surface = Panel,
    onSurface = Pale,
    surfaceVariant = Color(0xFF182940),
    onSurfaceVariant = Muted,
    outline = Line,
    secondary = Color(0xFF9FA9FF)
)

@Composable
fun AtlasTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AtlasColors,
        content = content
    )
}

@Composable
fun AtlasScreen(
    config: Config,
    messages: List<Message>,
    phase: Phase,
    level: Float,
    notice: String,
    onSend: (String) -> Unit,
    onMic: () -> Unit,
    onStop: () -> Unit,
    onSave: (Config) -> Unit,
    onClear: () -> Unit,
    modelReady: Boolean,
    onImportModel: () -> Unit,
    onRemoveModel: () -> Unit
) {
    var input by rememberSaveable { mutableStateOf("") }
    var settings by rememberSaveable { mutableStateOf(false) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }

    val busy = phase == Phase.THINKING
    val state = rememberLazyListState()

    LaunchedEffect(messages.size, messages.lastOrNull()) {
        if (messages.isNotEmpty()) {
            state.scrollToItem(messages.lastIndex)
        }
    }

    val color = when (phase) {
        Phase.READY -> Sky
        Phase.LISTENING -> Color(0xFF66CFFF)
        Phase.THINKING -> Color(0xFFAD9BFF)
        Phase.SPEAKING -> Color(0xFF76F6D6)
    }

    BoxWithConstraints(
        Modifier.fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Ink, Color(0xFF08182A), Ink)
                )
            )
            .safeDrawingPadding()
            .imePadding()
    ) {

        val compact = maxHeight < 610.dp

        Column(
            Modifier.fillMaxSize().padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Row(
                Modifier.fillMaxWidth().height(60.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Box(
                    Modifier.size(40.dp)
                        .border(1.dp, Line, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = Sky,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(Modifier.weight(1f)) {

                    Text(
                        "A T L A S",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.4.sp
                    )

                    Text(
                        if (config.useGemini) {
                            if (GeminiClient.configured(config)) {
                                "Gemini modu • çevrimiçi"
                            } else {
                                "Gemini bağlantısı eksik"
                            }
                        } else if (modelReady) {
                            "Çevrimdışı model hazır"
                        } else {
                            "Yerel model yüklenmedi"
                        },
                        color = Muted,
                        fontSize = 11.sp
                    )
                }

                IconButton(
                    onClick = { confirmClear = true },
                    enabled = !busy
                ) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        "Sohbeti temizle",
                        tint = Muted
                    )
                }

                IconButton(
                    onClick = { settings = true },
                    enabled = !busy
                ) {
                    Icon(
                        Icons.Default.Settings,
                        "Ayarlar",
                        tint = Muted
                    )
                }
            }

            if (!compact) {

                EnergyOrb(
                    phase,
                    level,
                    color,
                    Modifier.size(226.dp)
                        .clip(CircleShape)
                        .clickable(
                            enabled = !busy,
                            onClick = onMic
                        )
                        .semantics {
                            contentDescription =
                                "Atlas enerji küresi, ${phase.label}"
                        }
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {

                Box(
                    Modifier.size(7.dp)
                        .background(color, CircleShape)
                )

                Spacer(Modifier.width(8.dp))

                Text(
                    phase.label,
                    color = color,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(Modifier.height(10.dp))

            if (messages.isEmpty()) {

                Column(
                    Modifier.weight(1f).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    Text(
                        "Merhaba ${config.name.ifBlank { "dostum" }}",
                        color = Muted,
                        fontSize = 15.sp
                    )

                    Spacer(Modifier.height(5.dp))

                    Text(
                        "Bugün sana nasıl\nyardımcı olabilirim?",
                        fontSize = if (compact) 20.sp else 25.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(14.dp))

                    if (!compact) {

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Suggestion("Saat kaç?") {
                                onSend("Saat kaç?")
                            }

                            Suggestion("Pil durumu") {
                                onSend("Pil durumu")
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Suggestion("Feneri aç") {
                                onSend("Feneri aç")
                            }

                            Suggestion("Komutlar") {
                                onSend("Komutlar")
                            }
                        }
                    }
                }

            } else {

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    state = state,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(messages) {
                        MessageBubble(it)
                    }
                }
            }

            if (notice.isNotBlank()) {

                Text(
                    notice,
                    color = Color(0xFFF4C98B),
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth()
                        .padding(vertical = 5.dp)
                )
            }

            if (phase == Phase.SPEAKING) {

                TextButton(onClick = onStop) {
                    Icon(Icons.Default.Stop, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Sesi durdur")
                }
            }

            Row(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Panel)
                    .border(1.dp, Line, RoundedCornerShape(24.dp))
                    .padding(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {

                TextField(
                    value = input,
                    onValueChange = { input = it.take(4000) },
                    modifier = Modifier.weight(1f),
                    enabled = !busy,
                    placeholder = {
                        Text(
                            "Atlas'a bir şey sor...",
                            color = Muted,
                            fontSize = 14.sp
                        )
                    },
                    maxLines = 4,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                        cursorColor = Sky
                    )
                )

                if (input.isNotBlank()) {

                    IconButton(
                        enabled = !busy,
                        onClick = {
                            val text = input
                            input = ""
                            onSend(text)
                        }
                    ) {
                        Icon(
                            Icons.Default.Send,
                            "Mesaj gönder",
                            tint = Sky
                        )
                    }
                }

                FilledIconButton(
                    onClick = onMic,
                    enabled = !busy,
                    modifier = Modifier.size(48.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = color,
                        contentColor = Ink
                    )
                ) {

                    Icon(
                        if (phase == Phase.LISTENING) {
                            Icons.Default.Stop
                        } else {
                            Icons.Default.Mic
                        },
                        if (phase == Phase.LISTENING) {
                            "Dinlemeyi bitir"
                        } else {
                            "Konuş"
                        }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }

    if (settings) {

        SettingsDialog(
            config,
            modelReady,
            onDismiss = { settings = false },
            onSave = {
                onSave(it)
                settings = false
            },
            onImportModel = {
                settings = false
                onImportModel()
            },
            onRemoveModel = {
                settings = false
                onRemoveModel()
            }
        )
    }

    if (confirmClear) {

        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Hafızayı temizle?") },
            text = {
                Text("Bu cihazdaki sohbet geçmişi silinecek.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClear()
                        confirmClear = false
                    }
                ) {
                    Text("Sil")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmClear = false }
                ) {
                    Text("Vazgeç")
                }
            }
        )
    }
}

@Composable
private fun Suggestion(
    text: String,
    click: () -> Unit
) {

    OutlinedButton(
        onClick = click,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            Line
        ),
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(
            horizontal = 13.dp,
            vertical = 5.dp
        )
    ) {
        Text(
            text,
            color = Muted,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun MessageBubble(message: Message) {

    val mine = message.role == "user"

    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = if (mine) {
            Alignment.End
        } else {
            Alignment.Start
        }
    ) {

        Text(
            if (mine) "Sen" else "ATLAS",
            color = if (mine) Muted else Sky,
            fontSize = 11.sp,
            modifier = Modifier.padding(
                horizontal = 9.dp,
                vertical = 3.dp
            )
        )

        Box(
            Modifier.fillMaxWidth(0.89f)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    if (mine) Color(0xFF153656) else Panel
                )
                .border(1.dp, Line, RoundedCornerShape(18.dp))
                .padding(13.dp)
        ) {

            Text(
                message.text,
                color = Pale,
                fontSize = 15.sp,
                lineHeight = 22.sp
            )
        }
    }
}

@Composable
private fun SettingsDialog(
    config: Config,
    modelReady: Boolean,
    onDismiss: () -> Unit,
    onSave: (Config) -> Unit,
    onImportModel: () -> Unit,
    onRemoveModel: () -> Unit
) {

    var name by rememberSaveable {
        mutableStateOf(config.name)
    }

    val uri = LocalUriHandler.current

    var confirmRemove by remember {
        mutableStateOf(false)
    }

    var rememberChat by rememberSaveable {
        mutableStateOf(config.remember)
    }

    var voice by rememberSaveable {
        mutableStateOf(config.voice)
    }

    var pitch by rememberSaveable {
        mutableFloatStateOf(config.pitch)
    }

    var useGemini by rememberSaveable {
        mutableStateOf(config.useGemini)
    }

    var endpoint by rememberSaveable {
        mutableStateOf(config.cloudEndpoint)
    }

    var token by remember {
        mutableStateOf(config.cloudToken)
    }

    var cloudHistory by rememberSaveable {
        mutableStateOf(config.shareCloudHistory)
    }

    val cloudValid =
        GeminiClient.validEndpoint(endpoint.trim()) &&
            GeminiClient.validToken(token.trim())

    AlertDialog(

        onDismissRequest = onDismiss,

        title = { Text("Atlas ayarları") },

        text = {

            Column(
                Modifier.fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                OutlinedTextField(
                    name,
                    { name = it.take(60) },
                    label = { Text("Sana nasıl hitap edeyim?") },
                    singleLine = true
                )

                Text(
                    "Yapay zekâ motoru",
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {

                    FilterChip(
                        selected = !useGemini,
                        onClick = { useGemini = false },
                        label = { Text("Qwen • Offline") }
                    )

                    FilterChip(
                        selected = useGemini,
                        onClick = { useGemini = true },
                        label = { Text("Gemini") }
                    )
                }

                if (useGemini) {

                    Text(
                        "Gemini • çevrimiçi",
                        color = Sky,
                        fontWeight = FontWeight.SemiBold
                    )

                    OutlinedTextField(
                        endpoint,
                        { endpoint = it.take(500) },
                        label = { Text("HTTPS sunucu adresi") },
                        placeholder = { Text("https://…/chat") },
                        singleLine = true,
                        isError = endpoint.isNotBlank() &&
                            !GeminiClient.validEndpoint(endpoint.trim())
                    )

                    OutlinedTextField(
                        token,
                        { token = it.take(256) },
                        label = { Text("ATLAS_TOKEN erişim kodu") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation()
                    )

                    Text(
                        "Google API anahtarını buraya girme. Render sunucusunda sakla. Gemini modunda her yeni soru sunucuya ve Google'a gönderilir.",
                        color = Muted,
                        fontSize = 12.sp
                    )

                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Column(Modifier.weight(1f)) {

                            Text("Geçmişi Gemini ile paylaş")

                            Text(
                                "Açarsan son 16 mesaj gönderilir; önceki çevrimdışı konuşmalar da dahil olabilir.",
                                color = Muted,
                                fontSize = 12.sp
                            )
                        }

                        Switch(
                            checked = cloudHistory && rememberChat,
                            enabled = rememberChat,
                            onCheckedChange = { cloudHistory = it }
                        )
                    }

                    if (!cloudValid) {

                        Text(
                            "Geçerli HTTPS /chat adresi ve ATLAS_TOKEN gerekiyor.",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp
                        )
                    }

                } else {

                    Text(
                        "Yerel yapay zekâ",
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        if (modelReady) {
                            "Qwen3 0.6B hazır • CPU"
                        } else {
                            "Qwen3 0.6B • yaklaşık 614 MB"
                        },
                        color = Sky,
                        fontSize = 13.sp
                    )

                    Text(
                        "Modeli bir kez tarayıcıyla indir. Ardından telefonun depolama alanından seç. API anahtarı ve sunucu gerekmez.",
                        color = Muted,
                        fontSize = 12.sp
                    )

                    OutlinedButton(
                        onClick = {
                            try {
                                uri.openUri(AtlasClient.MODEL_URL)
                            } catch (_: Exception) {}
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Model indirme sayfası")
                    }

                    Button(
                        onClick = onImportModel,
                        modifier = Modifier.fillMaxWidth()
                    ) {

                        Text(
                            if (modelReady) {
                                "Modeli yeniden yükle"
                            } else {
                                "Model dosyasını seç"
                            }
                        )
                    }

                    if (modelReady) {

                        TextButton(
                            onClick = { confirmRemove = true }
                        ) {
                            Text("Modeli sil")
                        }
                    }
                }

                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Column(Modifier.weight(1f)) {

                        Text("Sohbet hafızası")

                        Text(
                            "Yerel şifreli geçmiş",
                            color = Muted,
                            fontSize = 12.sp
                        )
                    }

                    Switch(
                        checked = rememberChat,
                        onCheckedChange = { rememberChat = it }
                    )
                }

                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Text(
                        "Sesli yanıt",
                        Modifier.weight(1f)
                    )

                    Switch(
                        checked = voice,
                        onCheckedChange = { voice = it }
                    )
                }

                if (voice) {

                    Text(
                        "Ses tonu: " + when {
                            pitch < 0.9f -> "Kalın"
                            pitch > 1.1f -> "İnce"
                            else -> "Doğal"
                        }
                    )

                    Slider(
                        value = pitch,
                        onValueChange = { pitch = it },
                        valueRange = 0.7f..1.4f
                    )
                }
            }
        },

        confirmButton = {

            TextButton(
                enabled = !useGemini || cloudValid,
                onClick = {

                    onSave(
                        Config(
                            name.trim().ifBlank { "Serhat" },
                            rememberChat,
                            voice,
                            pitch,
                            useGemini,
                            endpoint.trim(),
                            token.trim(),
                            cloudHistory && rememberChat
                        )
                    )
                }
            ) {
                Text("Kaydet")
            }
        },

        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Vazgeç")
            }
        }
    )

    if (confirmRemove) {

        AlertDialog(
            onDismissRequest = { confirmRemove = false },

            title = { Text("Yerel modeli sil?") },

            text = {
                Text(
                    "Modelin uygulamadaki kopyası silinir. Sohbet hafızası korunur."
                )
            },

            confirmButton = {
                TextButton(
                    onClick = {
                        confirmRemove = false
                        onRemoveModel()
                    }
                ) {
                    Text("Sil")
                }
            },

            dismissButton = {
                TextButton(
                    onClick = { confirmRemove = false }
                ) {
                    Text("Vazgeç")
                }
            }
        )
    }
}

@Composable
private fun EnergyOrb(
    phase: Phase,
    level: Float,
    color: Color,
    modifier: Modifier = Modifier
) {

    val animation = rememberInfiniteTransition(
        label = "orb"
    )

    val cycle by animation.animateFloat(
        0f,
        (2 * PI).toFloat(),
        infiniteRepeatable(
            tween(6500, easing = LinearEasing),
            RepeatMode.Restart
        ),
        label = "flow"
    )

    val strength by animateFloatAsState(
        targetValue = when (phase) {
            Phase.LISTENING -> 0.3f + level * 0.7f
            Phase.THINKING -> 0.75f
            Phase.SPEAKING -> 0.8f
            else -> 0.22f
        },
        label = "energy"
    )

    Canvas(modifier) {

        val c = center
        val radius = size.minDimension * 0.355f

        val pulse =
            1f + sin(cycle * 3f) * 0.022f * strength

        val r = radius * pulse

        drawCircle(
            Brush.radialGradient(
                listOf(
                    color.copy(alpha = 0.19f + strength * 0.1f),
                    Color.Transparent
                ),
                c,
                r * 1.4f
            ),
            r * 1.4f
        )

        drawCircle(
            Brush.radialGradient(
                listOf(
                    Color(0xFF102B51),
                    Color(0xFF08132A),
                    Color(0xFF061023)
                ),
                c,
                r
            ),
            r
        )

        for (i in 0..13) {

            val path = Path()

            for (j in 0..128) {

                val a = (2 * PI * j / 128).toFloat()

                val ripple = (
                    sin(a * 3 + cycle * 2 + i * .72f) +
                        cos(a * 5 - cycle + i * .4f)
                    ) * (0.021f + strength * .035f)

                val rr = r * (0.91f + ripple + i * .004f)

                val x = c.x + cos(a) * rr
                val y = c.y + sin(a) * rr

                if (j == 0) {
                    path.moveTo(x, y)
                } else {
                    path.lineTo(x, y)
                }
            }

            drawPath(
                path,
                color.copy(
                    alpha = 0.025f + (i % 3) * 0.013f
                ),
                style = Stroke(width = 8.dp.toPx())
            )

            drawPath(
                path,
                if (i % 4 == 0) {
                    Color(0xFFC7F1FF).copy(alpha = .6f)
                } else {
                    color.copy(
                        alpha = .20f + (i % 5) * .065f
                    )
                },
                style = Stroke(
                    width = (0.7f + (i % 3) * .4f).dp.toPx()
                )
            )
        }

        for (i in 0..8) {

            rotate(i * 21f + cycle * 7f, c) {

                val p = Path()

                for (j in 0..90) {

                    val t = j / 90f * 2f - 1f

                    val x = t * r * .91f

                    val edge = sqrt(
                        (1f - t * t).coerceAtLeast(0f)
                    )

                    val y =
                        sin(t * 3.6f + cycle + i * .7f) *
                            r * (.17f + strength * .15f) * edge

                    if (j == 0) {
                        p.moveTo(c.x + x, c.y + y)
                    } else {
                        p.lineTo(c.x + x, c.y + y)
                    }
                }

                drawPath(
                    p,
                    color.copy(
                        alpha = .10f + strength * .11f
                    ),
                    style = Stroke(4.dp.toPx())
                )

                drawPath(
                    p,
                    color.copy(
                        alpha = .26f + (i % 3) * .11f
                    ),
                    style = Stroke(1.dp.toPx())
                )
            }
        }

        for (i in 0..25) {

            val a = i * 2.39996f + cycle * .18f

            val distance =
                r * (.78f + (i % 7) * .072f)

            val point = c + Offset(
                cos(a) * distance,
                sin(a) * distance
            )

            drawCircle(
                color.copy(
                    alpha = (.24f + .22f * sin(cycle + i))
                        .coerceIn(.04f, .6f)
                ),
                (1f + i % 3 * .4f).dp.toPx(),
                point
            )
        }

        drawCircle(
            color.copy(alpha = .22f),
            r * 1.19f,
            style = Stroke(.6.dp.toPx())
        )

        drawArc(
            Color(0xFFDAF5FF).copy(alpha = .74f),
            210f + cycle * 14f,
            52f,
            false,
            topLeft = c - Offset(r * .91f, r * .91f),
            size = androidx.compose.ui.geometry.Size(
                r * 1.82f,
                r * 1.82f
            ),
            style = Stroke(1.4.dp.toPx())
        )
    }
}
