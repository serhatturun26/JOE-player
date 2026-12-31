package com.st.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private lateinit var noteStore: NoteStore
    private lateinit var executor: ActionExecutor

    private val messages = mutableStateListOf(
        ChatMessage(false, "Merhaba! Ben çevrimdışı asistanın. Mikrofona dokun veya alttaki çipleri kullan.")
    )
    private val savedNotes = mutableStateListOf<String>()
    private var isListening by mutableStateOf(false)
    private var liveText by mutableStateOf("")
    private var showNotesSheet by mutableStateOf(false)

    private val quickCommands = listOf(
        "Saat kaç?",
        "Tarih",
        "Notlarımı oku",
        "Wi-Fi aç",
        "5 dakika sayaç kur"
    )

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startListening()
        else addBotMessage("Sesli komut için mikrofon izni vermelisin.")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        noteStore = NoteStore(this)
        executor = ActionExecutor(this, noteStore)
        refreshNotes()

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                    liveText = "Dinliyorum..."
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    isListening = false
                }
                override fun onError(error: Int) {
                    isListening = false
                    liveText = ""
                }
                override fun onResults(results: Bundle?) {
                    isListening = false
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val spoken = matches?.firstOrNull().orEmpty()
                    liveText = ""
                    if (spoken.isNotBlank()) handleCommand(spoken)
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    liveText = partial?.firstOrNull().orEmpty()
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                AssistantScreen(
                    messages = messages,
                    savedNotes = savedNotes,
                    quickCommands = quickCommands,
                    isListening = isListening,
                    liveText = liveText,
                    showNotesSheet = showNotesSheet,
                    onOpenNotes = {
                        refreshNotes()
                        showNotesSheet = true
                    },
                    onDismissNotes = { showNotesSheet = false },
                    onDeleteNote = { index ->
                        noteStore.removeNoteAt(index)
                        refreshNotes()
                    },
                    onClearNotes = {
                        noteStore.clearNotes()
                        refreshNotes()
                    },
                    onQuickCommand = { cmd -> handleCommand(cmd) },
                    onMicClick = { checkPermissionAndListen() }
                )
            }
        }
    }

    private fun refreshNotes() {
        savedNotes.clear()
        savedNotes.addAll(noteStore.getNotes())
    }

    private fun checkPermissionAndListen() {
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) startListening() else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    private fun startListening() {
        tts?.stop()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        speechRecognizer?.startListening(intent)
    }

    private fun handleCommand(spoken: String) {
        messages.add(ChatMessage(true, spoken))
        val parsed = IntentParser.parse(spoken)
        val reply = executor.execute(parsed)
        if (parsed is AssistantIntent.SaveNote) {
            refreshNotes()
        }
        addBotMessage(reply)
    }

    private fun addBotMessage(text: String) {
        messages.add(ChatMessage(false, text))
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "assistant_reply")
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale("tr", "TR")
        }
    }

    override fun onDestroy() {
        tts?.shutdown()
        speechRecognizer?.destroy()
        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistantScreen(
    messages: List<ChatMessage>,
    savedNotes: List<String>,
    quickCommands: List<String>,
    isListening: Boolean,
    liveText: String,
    showNotesSheet: Boolean,
    onOpenNotes: () -> Unit,
    onDismissNotes: () -> Unit,
    onDeleteNote: (Int) -> Unit,
    onClearNotes: () -> Unit,
    onQuickCommand: (String) -> Unit,
    onMicClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1117))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ST Assistant",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            OutlinedButton(onClick = onOpenNotes) {
                Text("Notlar (${savedNotes.size})", color = Color(0xFF93C5FD))
            }
        }

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickCommands) { command ->
                FilterChip(
                    selected = false,
                    onClick = { onQuickCommand(command) },
                    label = { Text(command, maxLines = 1, softWrap = false) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (msg.isUser) Color(0xFF2563EB) else Color(0xFF1F2937))
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(text = msg.text, color = Color.White, fontSize = 15.sp)
                    }
                }
            }
        }

        if (liveText.isNotBlank()) {
            Text(
                text = liveText,
                color = Color(0xFF93C5FD),
                fontSize = 14.sp,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(vertical = 8.dp)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Button(
                onClick = onMicClick,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isListening) Color(0xFFEF4444) else Color(0xFF3B82F6)
                ),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(76.dp)
            ) {
                Text(
                    text = if (isListening) "●" else "MIC",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip
                )
            }
        }
    }

    if (showNotesSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissNotes,
            sheetState = sheetState,
            containerColor = Color(0xFF141923)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Kayıtlı Notlar",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (savedNotes.isNotEmpty()) {
                        TextButton(onClick = onClearNotes) {
                            Text("Tümünü Sil", color = Color(0xFFF87171))
                        }
                    }
                }

                if (savedNotes.isEmpty()) {
                    Text(
                        text = "Henüz kayıtlı not yok. \"Not al: ...\" diyerek ekleyebilirsin.",
                        color = Color(0xFF9CA3AF),
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(savedNotes) { index, note ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF1F2937))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = note,
                                    color = Color.White,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                TextButton(onClick = { onDeleteNote(index) }) {
                                    Text("Sil", color = Color(0xFFF87171))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
