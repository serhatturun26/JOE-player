package com.st.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private lateinit var noteStore: NoteStore
    private lateinit var reminderStore: ReminderHistoryStore
    private lateinit var apiKeyStore: ApiKeyStore
    private lateinit var accessStore: AccessStore
    private lateinit var executor: ActionExecutor
    private val geminiProvider = GeminiChatProvider()

    private val welcomeMessage =
        ChatMessage(false, "Merhaba! Komut verebilir, cihaz erişimlerini yönetebilir veya sohbet edebilirsin.")

    private val messages = mutableStateListOf(welcomeMessage)
    private val savedNotes = mutableStateListOf<String>()
    private val reminderHistory = mutableStateListOf<ReminderHistoryItem>()

    private var isListening by mutableStateOf(false)
    private var isThinking by mutableStateOf(false)
    private var liveText by mutableStateOf("")
    private var manualInput by mutableStateOf("")
    private var showNotesSheet by mutableStateOf(false)
    private var showRemindersSheet by mutableStateOf(false)
    private var showSettingsSheet by mutableStateOf(false)
    private var settingsApiKey by mutableStateOf("")
    private var settingsModel by mutableStateOf("gemini-3.5-flash-lite")
    private var settingsLanUrl by mutableStateOf("http://192.168.1.50:8787")
    private var accessPermissions by mutableStateOf(AccessPermissions())
    private var pendingAutoListenAfterNotificationPermission = false
    private var pendingContactQuery by mutableStateOf<String?>(null)

    private val quickCommands = listOf(
        "Saat kaç?",
        "Tarih",
        "Notlarımı oku",
        "Wi-Fi aç",
        "5 dakika sayaç kur"
    )

    private val audioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startListening()
        else addBotMessage("Sesli komut için mikrofon izni vermelisin.")
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            AssistantNotificationHelper.showShortcutNotification(this)
            addBotMessage("Bildirim kısayolu eklendi.")
            if (pendingAutoListenAfterNotificationPermission) {
                pendingAutoListenAfterNotificationPermission = false
                checkAudioPermissionAndListen()
            }
        } else {
            pendingAutoListenAfterNotificationPermission = false
            addBotMessage("Bildirim kısayolu için bildirim izni vermelisin.")
        }
    }

    private val contactsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val query = pendingContactQuery
        pendingContactQuery = null
        if (granted) {
            val updated = accessPermissions.copy(allowContacts = true)
            accessPermissions = updated
            accessStore.save(updated)
            if (!query.isNullOrBlank()) {
                addBotMessage(executor.execute(AssistantIntent.FindContact(query)))
            } else {
                addBotMessage("Kişiler erişimi açıldı.")
            }
        } else {
            addBotMessage("Kişiler erişimi için rehber izni verilmedi.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        noteStore = NoteStore(this)
        reminderStore = ReminderHistoryStore(this)
        apiKeyStore = ApiKeyStore(this)
        accessStore = AccessStore(this)
        accessPermissions = accessStore.load()
        settingsApiKey = apiKeyStore.getApiKey()
        settingsModel = apiKeyStore.getModel()
        settingsLanUrl = accessStore.getLanBaseUrl()

        executor = ActionExecutor(
            context = this,
            noteStore = noteStore,
            permissionsProvider = { accessPermissions },
            lanBaseUrlProvider = { accessStore.getLanBaseUrl() }
        )

        refreshNotes()
        refreshReminders()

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
                    if (!isThinking) liveText = ""
                }
                override fun onResults(results: Bundle?) {
                    isListening = false
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val spoken = matches?.firstOrNull().orEmpty()
                    if (!isThinking) liveText = ""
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
                    reminderHistory = reminderHistory,
                    quickCommands = quickCommands,
                    manualInput = manualInput,
                    isListening = isListening,
                    isThinking = isThinking,
                    liveText = liveText,
                    showNotesSheet = showNotesSheet,
                    showRemindersSheet = showRemindersSheet,
                    showSettingsSheet = showSettingsSheet,
                    settingsApiKey = settingsApiKey,
                    settingsModel = settingsModel,
                    settingsLanUrl = settingsLanUrl,
                    accessPermissions = accessPermissions,
                    hasSavedApiKey = apiKeyStore.getApiKey().isNotBlank(),
                    onManualInputChange = { manualInput = it },
                    onSendManual = {
                        val cmd = manualInput.trim()
                        if (cmd.isNotEmpty()) {
                            manualInput = ""
                            handleCommand(cmd)
                        }
                    },
                    onClearChat = { clearChatHistory() },
                    onPinNotification = { ensureNotificationShortcut(autoListen = false) },
                    onOpenSettings = {
                        settingsApiKey = apiKeyStore.getApiKey()
                        settingsModel = apiKeyStore.getModel()
                        settingsLanUrl = accessStore.getLanBaseUrl()
                        accessPermissions = accessStore.load()
                        showSettingsSheet = true
                    },
                    onDismissSettings = { showSettingsSheet = false },
                    onSettingsApiKeyChange = { settingsApiKey = it },
                    onSettingsModelChange = { settingsModel = it },
                    onSettingsLanUrlChange = { settingsLanUrl = it },
                    onAccessPermissionsChange = { updated ->
                        val wasContactsOff = !accessPermissions.allowContacts && updated.allowContacts
                        accessPermissions = updated
                        accessStore.save(updated)
                        if (wasContactsOff) {
                            val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) ==
                                PackageManager.PERMISSION_GRANTED
                            if (!granted) {
                                pendingContactQuery = null
                                contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                            }
                        }
                    },
                    onSaveSettings = {
                        apiKeyStore.saveApiKey(settingsApiKey)
                        apiKeyStore.saveModel(settingsModel)
                        accessStore.saveLanBaseUrl(settingsLanUrl)
                        accessStore.save(accessPermissions)
                        settingsModel = apiKeyStore.getModel()
                        settingsLanUrl = accessStore.getLanBaseUrl()
                        showSettingsSheet = false
                        addBotMessage("Ayarlar kaydedildi (Model: ${apiKeyStore.getModel()}).")
                    },
                    onClearApiKey = {
                        apiKeyStore.clearApiKey()
                        settingsApiKey = ""
                        showSettingsSheet = false
                        addBotMessage("Kayıtlı API anahtarı silindi.")
                    },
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
                    onOpenReminders = {
                        refreshReminders()
                        showRemindersSheet = true
                    },
                    onDismissReminders = { showRemindersSheet = false },
                    onDeleteReminder = { index ->
                        reminderStore.removeAt(index)
                        refreshReminders()
                    },
                    onClearReminders = {
                        reminderStore.clear()
                        refreshReminders()
                    },
                    onRerunReminder = { item ->
                        val replayCmd = when {
                            item.hour != null && item.minute != null ->
                                "saat ${item.hour}:${String.format(Locale("tr", "TR"), "%02d", item.minute)} alarm kur"
                            item.seconds != null ->
                                "${item.seconds} saniye sayaç kur"
                            else -> null
                        }
                        if (replayCmd != null) {
                            showRemindersSheet = false
                            handleCommand(replayCmd)
                        }
                    },
                    onQuickCommand = { cmd -> handleCommand(cmd) },
                    onMicClick = { checkAudioPermissionAndListen() }
                )
            }
        }

        handleIntentAction(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntentAction(intent)
    }

    private fun handleIntentAction(intent: Intent?) {
        if (intent?.getBooleanExtra(AssistantNotificationHelper.EXTRA_AUTO_LISTEN, false) == true) {
            intent.removeExtra(AssistantNotificationHelper.EXTRA_AUTO_LISTEN)
            checkAudioPermissionAndListen()
        }
    }

    private fun ensureNotificationShortcut(autoListen: Boolean) {
        pendingAutoListenAfterNotificationPermission = autoListen
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (granted) {
                AssistantNotificationHelper.showShortcutNotification(this)
                addBotMessage("Bildirim kısayolu aktif.")
            } else {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            AssistantNotificationHelper.showShortcutNotification(this)
            addBotMessage("Bildirim kısayolu aktif.")
        }
    }

    private fun clearChatHistory() {
        tts?.stop()
        isThinking = false
        liveText = ""
        messages.clear()
        messages.add(welcomeMessage)
    }

    private fun refreshNotes() {
        savedNotes.clear()
        savedNotes.addAll(noteStore.getNotes())
    }

    private fun refreshReminders() {
        reminderHistory.clear()
        reminderHistory.addAll(reminderStore.getAll())
    }

    private fun checkAudioPermissionAndListen() {
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) startListening() else audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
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
        val snapshot = messages.toList()
        messages.add(ChatMessage(true, spoken))
        val parsed = IntentParser.parse(spoken)
        when (parsed) {
            is AssistantIntent.SaveNote -> {
                val reply = executor.execute(parsed)
                refreshNotes()
                addBotMessage(reply)
            }
            is AssistantIntent.SetAlarm -> {
                reminderStore.addAlarm(parsed.hour, parsed.minute)
                refreshReminders()
                addBotMessage(executor.execute(parsed))
            }
            is AssistantIntent.SetTimer -> {
                reminderStore.addTimer(parsed.seconds)
                refreshReminders()
                addBotMessage(executor.execute(parsed))
            }
            is AssistantIntent.FindContact -> {
                val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) ==
                    PackageManager.PERMISSION_GRANTED
                if (accessPermissions.allowContacts && !granted) {
                    pendingContactQuery = parsed.name
                    contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                } else {
                    addBotMessage(executor.execute(parsed))
                }
            }
            is AssistantIntent.SendLanCommand -> {
                isThinking = true
                liveText = "Yerel ağa gönderiliyor..."
                lifecycleScope.launch {
                    val reply = executor.executeLanCommand(parsed.pathOrUrl)
                    isThinking = false
                    liveText = ""
                    addBotMessage(reply)
                }
            }
            is AssistantIntent.Unknown -> {
                val storedKey = apiKeyStore.getApiKey()
                val storedModel = apiKeyStore.getModel()
                isThinking = true
                liveText = "Gemini yönlendiriyor..."
                lifecycleScope.launch {
                    val result = geminiProvider.routeOrReply(
                        userMessage = spoken,
                        recentHistory = snapshot,
                        overrideApiKey = storedKey,
                        overrideModel = storedModel
                    )
                    isThinking = false
                    liveText = ""

                    val routed = result.intent
                    if (routed == null) {
                        addBotMessage(result.spokenReply)
                    } else {
                        when (routed) {
                            is AssistantIntent.SaveNote -> {
                                val execReply = executor.execute(routed)
                                refreshNotes()
                                addBotMessage("${result.spokenReply} $execReply".trim())
                            }
                            is AssistantIntent.SetAlarm -> {
                                reminderStore.addAlarm(routed.hour, routed.minute)
                                refreshReminders()
                                val execReply = executor.execute(routed)
                                addBotMessage("${result.spokenReply} $execReply".trim())
                            }
                            is AssistantIntent.SetTimer -> {
                                reminderStore.addTimer(routed.seconds)
                                refreshReminders()
                                val execReply = executor.execute(routed)
                                addBotMessage("${result.spokenReply} $execReply".trim())
                            }
                            is AssistantIntent.SendLanCommand -> {
                                val lanReply = executor.executeLanCommand(routed.pathOrUrl)
                                addBotMessage("${result.spokenReply} $lanReply".trim())
                            }
                            is AssistantIntent.FindContact -> {
                                val granted = ContextCompat.checkSelfPermission(
                                    this@MainActivity,
                                    Manifest.permission.READ_CONTACTS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (accessPermissions.allowContacts && !granted) {
                                    pendingContactQuery = routed.name
                                    contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                                } else {
                                    val execReply = executor.execute(routed)
                                    addBotMessage("${result.spokenReply} $execReply".trim())
                                }
                            }
                            else -> {
                                val execReply = executor.execute(routed)
                                addBotMessage("${result.spokenReply} $execReply".trim())
                            }
                        }
                    }
                }
            }
            else -> addBotMessage(executor.execute(parsed))
        }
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
    reminderHistory: List<ReminderHistoryItem>,
    quickCommands: List<String>,
    manualInput: String,
    isListening: Boolean,
    isThinking: Boolean,
    liveText: String,
    showNotesSheet: Boolean,
    showRemindersSheet: Boolean,
    showSettingsSheet: Boolean,
    settingsApiKey: String,
    settingsModel: String,
    settingsLanUrl: String,
    accessPermissions: AccessPermissions,
    hasSavedApiKey: Boolean,
    onManualInputChange: (String) -> Unit,
    onSendManual: () -> Unit,
    onClearChat: () -> Unit,
    onPinNotification: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissSettings: () -> Unit,
    onSettingsApiKeyChange: (String) -> Unit,
    onSettingsModelChange: (String) -> Unit,
    onSettingsLanUrlChange: (String) -> Unit,
    onAccessPermissionsChange: (AccessPermissions) -> Unit,
    onSaveSettings: () -> Unit,
    onClearApiKey: () -> Unit,
    onOpenNotes: () -> Unit,
    onDismissNotes: () -> Unit,
    onDeleteNote: (Int) -> Unit,
    onClearNotes: () -> Unit,
    onOpenReminders: () -> Unit,
    onDismissReminders: () -> Unit,
    onDeleteReminder: (Int) -> Unit,
    onClearReminders: () -> Unit,
    onRerunReminder: (ReminderHistoryItem) -> Unit,
    onQuickCommand: (String) -> Unit,
    onMicClick: () -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1117))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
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
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(start = 8.dp)
            ) {
                item {
                    OutlinedButton(
                        onClick = onOpenSettings,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (hasSavedApiKey) "Ayarlar •" else "Ayarlar",
                            color = Color(0xFF93C5FD),
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                item {
                    OutlinedButton(
                        onClick = onPinNotification,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Sabitle", color = Color(0xFF93C5FD), fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                }
                item {
                    OutlinedButton(
                        onClick = onOpenReminders,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Geçmiş (${reminderHistory.size})", color = Color(0xFF93C5FD), fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                }
                item {
                    OutlinedButton(
                        onClick = onOpenNotes,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Notlar (${savedNotes.size})", color = Color(0xFF93C5FD), fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = false,
                    onClick = onClearChat,
                    label = { Text("Sohbeti Temizle", maxLines = 1, softWrap = false, color = Color(0xFFFCA5A5)) }
                )
            }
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
                color = if (isThinking) Color(0xFFFDE68A) else Color(0xFF93C5FD),
                fontSize = 14.sp,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(vertical = 6.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = manualInput,
                onValueChange = onManualInputChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text("Komut yaz veya sohbet et...") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        onSendManual()
                        keyboardController?.hide()
                    }
                )
            )
            Button(
                onClick = {
                    onSendManual()
                    keyboardController?.hide()
                },
                enabled = !isThinking,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
            ) {
                Text("Gönder", maxLines = 1, softWrap = false)
            }
            Button(
                onClick = onMicClick,
                enabled = !isThinking,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isListening) Color(0xFFEF4444) else Color(0xFF3B82F6)
                ),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(56.dp)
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

    if (showSettingsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissSettings,
            sheetState = sheetState,
            containerColor = Color(0xFF141923)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        text = "Gemini & Erişim Ayarları",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                item {
                    OutlinedTextField(
                        value = settingsApiKey,
                        onValueChange = onSettingsApiKeyChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        label = { Text("Gemini API Anahtarı") },
                        placeholder = { Text("AIza...") }
                    )
                }
                item {
                    OutlinedTextField(
                        value = settingsModel,
                        onValueChange = onSettingsModelChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Model") },
                        placeholder = { Text("gemini-3.5-flash-lite") }
                    )
                }
                item {
                    OutlinedTextField(
                        value = settingsLanUrl,
                        onValueChange = onSettingsLanUrlChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Yerel Ağ Cihaz Adresi (LAN)") },
                        placeholder = { Text("http://192.168.1.50:8787") }
                    )
                }
                item {
                    HorizontalDivider(color = Color(0xFF263042))
                    Text(
                        text = "Erişim İzinleri",
                        color = Color(0xFF93C5FD),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                item {
                    AccessSwitchRow(
                        title = "Uygulama Açma",
                        checked = accessPermissions.allowApps,
                        onCheckedChange = { onAccessPermissionsChange(accessPermissions.copy(allowApps = it)) }
                    )
                }
                item {
                    AccessSwitchRow(
                        title = "Sistem Ayarları",
                        checked = accessPermissions.allowSettings,
                        onCheckedChange = { onAccessPermissionsChange(accessPermissions.copy(allowSettings = it)) }
                    )
                }
                item {
                    AccessSwitchRow(
                        title = "Web ve Arama",
                        checked = accessPermissions.allowWeb,
                        onCheckedChange = { onAccessPermissionsChange(accessPermissions.copy(allowWeb = it)) }
                    )
                }
                item {
                    AccessSwitchRow(
                        title = "Kişiler (Rehber)",
                        checked = accessPermissions.allowContacts,
                        onCheckedChange = { onAccessPermissionsChange(accessPermissions.copy(allowContacts = it)) }
                    )
                }
                item {
                    AccessSwitchRow(
                        title = "Yerel Ağ (LAN)",
                        checked = accessPermissions.allowLan,
                        onCheckedChange = { onAccessPermissionsChange(accessPermissions.copy(allowLan = it)) }
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onClearApiKey) {
                            Text("Anahtarı Sil", color = Color(0xFFF87171))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onDismissSettings) {
                                Text("İptal")
                            }
                            Button(onClick = onSaveSettings) {
                                Text("Kaydet")
                            }
                        }
                    }
                }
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

    if (showRemindersSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissReminders,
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
                        text = "Alarm & Zamanlayıcı Geçmişi",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (reminderHistory.isNotEmpty()) {
                        TextButton(onClick = onClearReminders) {
                            Text("Tümünü Sil", color = Color(0xFFF87171))
                        }
                    }
                }

                if (reminderHistory.isEmpty()) {
                    Text(
                        text = "Henüz alarm veya zamanlayıcı geçmişi yok.",
                        color = Color(0xFF9CA3AF),
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(reminderHistory) { index, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF1F2937))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                ) {
                                    Text(
                                        text = "${item.typeLabel}: ${item.summary}",
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = item.createdAt,
                                        color = Color(0xFF9CA3AF),
                                        fontSize = 12.sp
                                    )
                                }
                                TextButton(onClick = { onRerunReminder(item) }) {
                                    Text("Tekrar Kur", color = Color(0xFF93C5FD))
                                }
                                TextButton(onClick = { onDeleteReminder(index) }) {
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

@Composable
private fun AccessSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1F2937))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, color = Color.White, fontSize = 15.sp)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
