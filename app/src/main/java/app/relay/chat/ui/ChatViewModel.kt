package app.relay.chat.ui

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import app.relay.chat.RelayApp
import app.relay.chat.core.chat.Skills
import app.relay.chat.core.docs.DocStyle
import app.relay.chat.core.docs.Docs
import app.relay.chat.core.docs.FileBlocks
import app.relay.chat.core.docs.FileNames
import app.relay.chat.core.md.Md
import app.relay.chat.core.model.ModelInfo
import app.relay.chat.core.model.RoutePrefs
import app.relay.chat.core.model.Tier
import app.relay.chat.core.route.ModelScorer
import app.relay.chat.data.Att
import app.relay.chat.data.Chat
import app.relay.chat.data.ChatStore
import app.relay.chat.data.Msg
import app.relay.chat.engine.Async
import app.relay.chat.engine.AttachmentProcessor
import app.relay.chat.engine.ChatEngine
import app.relay.chat.engine.FileOps
import app.relay.chat.engine.ModelStore
import app.relay.chat.engine.PdfExporter
import app.relay.chat.ui.theme.Espresso100
import app.relay.chat.ui.theme.Espresso700
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import java.util.Locale

// ----------------------------------------------------------------------
// UI Models for Compose
// ----------------------------------------------------------------------

@Immutable
data class ModelUiItem(
    val id: String,
    val name: String,
    val primaryBadge: String?,
    val primaryBadgeBg: Color,
    val primaryBadgeTextColor: Color,
    val secondarySubtitle: String?,
    val description: String,
    val isStarred: Boolean,
    val isSelected: Boolean
)

sealed interface MessageSegment {
    data class Markdown(val text: String, val blocks: List<Md.Block>) : MessageSegment
    data class Code(val lang: String, val code: String, val closed: Boolean) : MessageSegment
    data class FileCard(val fileName: String, val fileType: String, val closed: Boolean, val att: Att?) : MessageSegment
}

data class ChatMessageUiModel(
    val id: Long,
    val chatId: Long,
    val role: String,
    val content: String,
    val reasoning: String,
    val status: String,
    val error: String? = null,
    val modelId: String? = null,
    val modelLabel: String? = null,
    val tier: String? = null,
    val route: String? = null,
    val promptTokens: Int = 0,
    val completionTokens: Int = 0,
    val tokenCount: Int = 0,
    val cost: Double = 0.0,
    val durationMs: Long = 0L,
    val tokensPerSec: Double = 0.0,
    val created: Long = 0L,
    val attachments: List<Att> = emptyList(),
    val parsedBlocks: List<Md.Block> = emptyList(),
    val fileBlocks: List<FileBlocks.Part> = emptyList(),
    val segments: List<MessageSegment> = emptyList(),
    val rawMsg: Msg? = null
)

data class HistoryGroup(
    val title: String,
    val chats: List<Chat>
)

data class ChatUiState(
    val chat: Chat? = null,
    val chatId: Long = 0L,
    val title: String = "",
    val mode: String = Chat.AUTO,
    val manualModel: String = "",
    val isPinned: Boolean = false,
    val created: Long = 0L,
    val updated: Long = 0L,
    val historyGroups: List<HistoryGroup> = emptyList(),
    val messages: List<ChatMessageUiModel> = emptyList(),
    val pendingAttachments: List<Att> = emptyList(),
    val activeSkills: Set<String> = emptySet(),
    val activeSkillId: String? = null,
    val isRecordingVoice: Boolean = false,
    val isGenerating: Boolean = false,
    val isEmptyHome: Boolean = chatId == 0L && messages.isEmpty(),
    val usageToday: Int = 0,
    val hasApiKey: Boolean = false,
    val userName: String = "Relay User",
    val userEmail: String = "",
    val searchQuery: String = "",
    val activeModelLabel: String = "Auto · Balanced"
) {
    val isAuto: Boolean get() = chat?.isAuto ?: (mode == Chat.AUTO)

    val todaySessions: List<Chat>
        get() = historyGroups.firstOrNull { it.title == "Today" }?.chats ?: emptyList()

    val yesterdaySessions: List<Chat>
        get() = historyGroups.firstOrNull { it.title == "Yesterday" }?.chats ?: emptyList()

    val previousSessions: List<Chat>
        get() = historyGroups.filter { it.title.startsWith("Previous") || it.title == "Earlier" }.flatMap { it.chats }
}

enum class ModelSheetTab {
    AUTO,
    MANUAL
}

enum class ModelFilter {
    ALL,
    VISION,
    REASONING,
    STARRED
}

data class ModelSheetUiState(
    val selectedTab: ModelSheetTab = ModelSheetTab.AUTO,
    val bias: RoutePrefs.Bias = RoutePrefs.Bias.BALANCED,
    val stepUpWhenNeeded: Boolean = true,
    val allowPaidModels: Boolean = false,
    val routePrefs: RoutePrefs = RoutePrefs(),
    val allModels: List<ModelInfo> = emptyList(),
    val filteredModels: List<ModelInfo> = emptyList(),
    val modelUiItems: List<ModelUiItem> = emptyList(),
    val selectedManualModelId: String = "",
    val searchQuery: String = "",
    val filter: ModelFilter = ModelFilter.ALL,
    val starredModelIds: Set<String> = emptySet(),
    val isRefreshing: Boolean = false,
    val catalogStatus: String = ""
) {
    val displayRouteName: String
        get() = if (selectedTab == ModelSheetTab.AUTO) {
            val b = when (bias) {
                RoutePrefs.Bias.SPEED -> "Speed"
                RoutePrefs.Bias.BALANCED -> "Balanced"
                RoutePrefs.Bias.QUALITY -> "Quality"
            }
            "Auto · $b"
        } else {
            val matched = allModels.firstOrNull { it.id == selectedManualModelId }
            matched?.name ?: matched?.shortName() ?: selectedManualModelId.ifEmpty { "Manual" }
        }
}

// ----------------------------------------------------------------------
// ViewModel
// ----------------------------------------------------------------------

/** State shared by Compose UI, existing Fragments, drawer and sheets. */
class ChatViewModel(application: Application) : AndroidViewModel(application),
    ChatStore.Observer,
    ChatEngine.Listener,
    ModelStore.Listener {

    /** Content handed to the app from another app's Share sheet. */
    class SharePayload {
        @JvmField
        var text: String = ""

        @JvmField
        var uris: MutableList<Uri> = ArrayList()
    }

    interface AddCallback {
        fun onAdded(att: Att)
        fun onRejected(name: String, reason: String)
    }

    // ------------------------------------------------------------------ LiveData (for legacy Fragments)

    @JvmField
    val chat: MutableLiveData<Chat> = MutableLiveData()

    @JvmField
    val messages: MutableLiveData<List<Msg>> = MutableLiveData(ArrayList())

    @JvmField
    val generating: MutableLiveData<Boolean> = MutableLiveData(false)

    @JvmField
    val usage: MutableLiveData<Int> = MutableLiveData(0)

    @JvmField
    val share: MutableLiveData<SharePayload> = MutableLiveData()

    /** Attachments waiting in the composer. */
    @JvmField
    val pending: MutableList<Att> = ArrayList()

    // ------------------------------------------------------------------ StateFlow (for Compose)

    private val _activeSkills = MutableStateFlow<Set<String>>(emptySet())
    val activeSkills: StateFlow<Set<String>> = _activeSkills.asStateFlow()

    private val _isRecordingVoice = MutableStateFlow(false)
    val isRecordingVoice: StateFlow<Boolean> = _isRecordingVoice.asStateFlow()

    private val _chatUiState = MutableStateFlow(ChatUiState())
    val chatUiState: StateFlow<ChatUiState> = _chatUiState.asStateFlow()

    private val _modelSheetUiState = MutableStateFlow(ModelSheetUiState())
    val modelSheetUiState: StateFlow<ModelSheetUiState> = _modelSheetUiState.asStateFlow()

    // ------------------------------------------------------------------ Internal State

    private val app: RelayApp = RelayApp.get(application)
    private var chatId: Long = 0L
    private var draftMode: String = Chat.AUTO
    private var draftModel: String = ""

    private val _themeMode = MutableStateFlow(app.prefs.themeMode())
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _accentId = MutableStateFlow(app.prefs.accent())
    val accentId: StateFlow<String> = _accentId.asStateFlow()

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == null || key == "theme") {
            _themeMode.value = app.prefs.themeMode()
        }
        if (key == null || key == "accent") {
            _accentId.value = app.prefs.accent()
        }
        if (key == null || key == "bias" || key == "self_escalation" || key == "allow_paid" || key == "auto_route" || key == "manual_model" || key == "blocked" || key == "favorites" || key == "user_name" || key == "user_email") {
            updateChatUiState()
            updateModelSheetUiState()
        }
    }

    private val _isAppLocked = MutableStateFlow(false)
    val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()

    fun setAppLocked(locked: Boolean) {
        _isAppLocked.value = locked
    }

    init {
        app.store.addObserver(this)
        app.engine.setListener(this)
        app.models.addListener(this)
        app.prefs.raw().registerOnSharedPreferenceChangeListener(prefsListener)
        usage.value = app.prefs.requestsToday()
        startDraft()
        updateHistoryGroups()
        updateModelSheetUiState()
    }

    fun app(): RelayApp = app

    fun chatId(): Long = chatId

    // ------------------------------------------------------------------ chat selection

    fun openChat(id: Long) {
        val c = app.store.getChat(id)
        if (c == null) {
            startDraft()
            return
        }
        chatId = id
        pending.clear()
        _activeSkills.value = emptySet()
        val msgs = app.store.messages(id) ?: emptyList()
        val isRun = app.engine.isRunning(id)
        chat.value = c
        messages.value = msgs
        generating.value = isRun
        updateChatUiState(newChat = c, newMessages = msgs, isGenerating = isRun)
        updateModelSheetUiState()
    }

    fun startDraft() {
        chatId = 0L
        pending.clear()
        _activeSkills.value = emptySet()
        val isAutoPref = app.prefs.autoRoute()
        val prefManualModel = app.prefs.manualModel()
        if (!isAutoPref && prefManualModel.isNotEmpty()) {
            draftMode = Chat.MANUAL
            draftModel = prefManualModel
        } else {
            draftMode = Chat.AUTO
            draftModel = ""
        }
        val c = draftChat()
        val emptyMsgs = emptyList<Msg>()
        chat.value = c
        messages.value = emptyMsgs
        generating.value = false
        updateChatUiState(newChat = c, newMessages = emptyMsgs, isGenerating = false)
        updateModelSheetUiState()
    }

    private fun draftChat(): Chat {
        val c = Chat()
        c.mode = draftMode
        c.manualModel = draftModel
        return c
    }

    /** Creates the chat on first use (typing in a draft does not create anything until you send or attach). */
    fun ensureChat(): Long {
        if (chatId == 0L) {
            val c = app.store.createChat(draftMode, draftModel)
            chatId = c.id
            chat.value = c
            updateChatUiState(newChat = c)
        }
        return chatId
    }

    fun setMode(mode: String, model: String?) {
        val modelStr = model ?: ""
        val isAuto = (mode == Chat.AUTO || modelStr.isEmpty())
        app.prefs.setAutoRoute(isAuto)
        app.prefs.setManualModel(if (isAuto) "" else modelStr)

        if (chatId == 0L) {
            draftMode = if (isAuto) Chat.AUTO else Chat.MANUAL
            draftModel = if (isAuto) "" else modelStr
            val c = draftChat()
            chat.value = c
            updateChatUiState(newChat = c)
        } else {
            app.store.setMode(chatId, if (isAuto) Chat.AUTO else Chat.MANUAL, if (isAuto) "" else modelStr)
            val c = app.store.getChat(chatId)
            chat.value = c
            updateChatUiState(newChat = c)
        }
        _modelSheetUiState.update { current ->
            val tab = if (isAuto) ModelSheetTab.AUTO else ModelSheetTab.MANUAL
            current.copy(selectedManualModelId = if (isAuto) "" else modelStr, selectedTab = tab)
        }
        updateModelSheetUiState()
    }

    // ------------------------------------------------------------------ actions

    @JvmOverloads
    fun send(text: String, skills: Set<String> = emptySet()) {
        val id = ensureChat()
        val combinedSkills = LinkedHashSet(skills)
        combinedSkills.addAll(_activeSkills.value)
        val atts = ArrayList(pending)
        pending.clear()
        _activeSkills.value = emptySet()
        generating.value = true
        updateChatUiState(isGenerating = true)
        app.engine.send(id, text, atts, combinedSkills)
    }

    fun stop() {
        if (chatId != 0L) {
            app.engine.stop(chatId)
        }
    }

    fun regenerate(msgId: Long, escalate: Boolean) {
        if (chatId == 0L) return
        generating.value = true
        updateChatUiState(isGenerating = true)
        app.engine.regenerate(chatId, msgId, escalate)
    }

    fun deleteFrom(msgId: Long) {
        val id = chatId
        if (id == 0L) return
        Async.io { app.store.deleteFrom(id, msgId) }
    }

    fun export(msgId: Long, type: String, cb: ChatEngine.ExportCallback) {
        if (chatId != 0L) app.engine.exportMessage(chatId, msgId, type, cb)
    }

    fun exportMessage(msgId: Long, type: String, onDone: (Att) -> Unit, onError: (String) -> Unit) {
        export(msgId, type, object : ChatEngine.ExportCallback {
            override fun onDone(file: Att) = onDone(file)
            override fun onError(message: String) = onError(message)
        })
    }

    fun downloadArtifact(fileName: String, att: Att?, msgId: Long, fileType: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val bytes: ByteArray = if (att != null && !att.path.isNullOrEmpty() && File(att.path).exists()) {
                    File(att.path).readBytes()
                } else {
                    generateArtifactBytes(msgId, fileName, fileType)
                }
                saveToPublicDownloads(fileName, bytes)
                withContext(Dispatchers.Main) {
                    Toast.makeText(app, "Saved $fileName to Downloads", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(app, "Couldn't save $fileName: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun previewArtifact(
        fileName: String,
        att: Att?,
        msgId: Long,
        fileType: String,
        onFallbackPreview: (title: String, content: String) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val targetFile: File = if (att != null && !att.path.isNullOrEmpty() && File(att.path).exists()) {
                    File(att.path)
                } else {
                    val bytes = generateArtifactBytes(msgId, fileName, fileType)
                    val cacheFile = File(app.cacheDir, fileName)
                    cacheFile.writeBytes(bytes)
                    cacheFile
                }

                val uri = FileProvider.getUriForFile(app, "${app.packageName}.files", targetFile)
                val ext = FileNames.extension(fileName)
                val mime = Docs.mime(ext)
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, mime)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    clipData = ClipData.newRawUri(fileName, uri)
                }

                withContext(Dispatchers.Main) {
                    try {
                        app.startActivity(intent)
                    } catch (e: ActivityNotFoundException) {
                        val plainText = extractBlockText(msgId, fileName)
                        onFallbackPreview(fileName, plainText)
                    } catch (e: Exception) {
                        val plainText = extractBlockText(msgId, fileName)
                        onFallbackPreview(fileName, plainText)
                    }
                }
            } catch (e: Exception) {
                val plainText = extractBlockText(msgId, fileName)
                withContext(Dispatchers.Main) {
                    onFallbackPreview(fileName, plainText)
                }
            }
        }
    }

    private fun generateArtifactBytes(msgId: Long, fileName: String, fileType: String): ByteArray {
        val src = extractBlockText(msgId, fileName)
        val st = DocStyle().title(fileName)
        val pdf = PdfExporter()
        val out = Docs.create(fileName, fileType, src, st, pdf)
        return out.bytes
    }

    private fun extractBlockText(msgId: Long, fileName: String): String {
        val id = chatId
        if (id != 0L && msgId != 0L) {
            val m = app.store.getMessage(id, msgId)
            if (m != null && !m.content.isNullOrEmpty()) {
                val parts = FileBlocks.parse(m.content)
                val matching = parts.firstOrNull { it.isFile && it.name.equals(fileName, ignoreCase = true) }
                if (matching != null && !matching.text.isNullOrEmpty()) {
                    return matching.text
                }
                return FileBlocks.textOnly(m.content)
            }
        }
        return "Content for $fileName"
    }

    private fun saveToPublicDownloads(fileName: String, bytes: ByteArray) {
        val ext = FileNames.extension(fileName)
        val mime = Docs.mime(ext)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, mime)
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val resolver = app.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not create MediaStore entry")
            resolver.openOutputStream(uri)?.use { it.write(bytes) }
                ?: throw IllegalStateException("Could not open output stream")
        } else {
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            downloadsDir.mkdirs()
            val target = File(downloadsDir, fileName)
            target.writeBytes(bytes)
        }
    }

    /** Imports picked files and photos off the main thread; each result is reported on the main thread. */
    fun addUris(uris: List<Uri>, cb: AddCallback) {
        if (uris.isEmpty()) return
        val available = remainingAttachmentSlots(pending.size)
        if (available <= 0) {
            cb.onRejected("", "You can attach up to $MAX_PENDING_ATTACHMENTS files.")
            return
        }
        val accepted = uris.take(available)
        if (uris.size > available) {
            cb.onRejected("", "You can attach up to $MAX_PENDING_ATTACHMENTS files.")
        }
        val id = ensureChat()
        Async.io {
            for (u in accepted) {
                try {
                    val a = AttachmentProcessor.process(app, u, FileOps.chatDir(app, id))
                    Async.main {
                        if (pending.size < MAX_PENDING_ATTACHMENTS) {
                            pending.add(a)
                            updateChatUiState()
                            cb.onAdded(a)
                        } else {
                            cb.onRejected(a.name, "You can attach up to $MAX_PENDING_ATTACHMENTS files.")
                        }
                    }
                } catch (e: AttachmentProcessor.Rejected) {
                    val why = e.message ?: "File rejected"
                    val name = u.lastPathSegment ?: "file"
                    Async.main { cb.onRejected(name, why) }
                }
            }
        }
    }

    // ------------------------------------------------------------------ Compose Helpers

    fun searchChats(query: String) {
        _chatUiState.update { it.copy(searchQuery = query) }
        updateHistoryGroups(query)
    }

    fun deleteChat(id: Long) {
        Async.io {
            app.store.deleteChat(id)
            FileOps.deleteChatFiles(app, id)
            Async.main {
                if (chatId == id) {
                    startDraft()
                }
                updateHistoryGroups()
            }
        }
    }

    fun deleteAllChats() {
        Async.io {
            app.store.deleteAll()
            FileOps.deleteAllChatFiles(app)
            Async.main {
                startDraft()
                updateHistoryGroups()
            }
        }
    }

    fun renameChat(id: Long, title: String) {
        Async.io {
            app.store.renameChat(id, title)
            Async.main {
                if (chatId == id) {
                    val c = app.store.getChat(id)
                    chat.value = c
                    updateChatUiState(newChat = c)
                }
                updateHistoryGroups()
            }
        }
    }

    fun setPinned(id: Long, pinned: Boolean) {
        Async.io {
            app.store.setPinned(id, pinned)
            Async.main {
                if (chatId == id) {
                    val c = app.store.getChat(id)
                    chat.value = c
                    updateChatUiState(newChat = c)
                }
                updateHistoryGroups()
            }
        }
    }

    fun toggleSkill(skillId: String) {
        val updated = toggleSkillSelection(_activeSkills.value, skillId)
        if (updated != _activeSkills.value) {
            _activeSkills.value = updated
            updateChatUiState()
        }
    }

    fun setSkill(skillId: String, enabled: Boolean) {
        val updated = setSkillSelection(_activeSkills.value, skillId, enabled)
        if (updated != _activeSkills.value) {
            _activeSkills.value = updated
            updateChatUiState()
        }
    }

    fun clearSkills() {
        _activeSkills.value = emptySet()
        updateChatUiState()
    }

    fun addAttachment(att: Att) {
        if (pending.size >= MAX_PENDING_ATTACHMENTS) return
        pending.add(att)
        updateChatUiState()
    }

    fun removeAttachment(att: Att) {
        pending.remove(att)
        updateChatUiState()
    }

    fun clearAttachments() {
        pending.clear()
        updateChatUiState()
    }

    fun setRecordingVoice(recording: Boolean) {
        _isRecordingVoice.value = recording
        _chatUiState.update { it.copy(isRecordingVoice = recording) }
    }

    fun openFile(context: Context, att: Att) {
        FileOps.open(context, att)
    }

    fun shareFile(context: Context, att: Att) {
        FileOps.share(context, att)
    }

    // ------------------------------------------------------------------ Model Sheet Actions

    fun selectModelTab(tab: ModelSheetTab) {
        _modelSheetUiState.update { it.copy(selectedTab = tab) }
        if (tab == ModelSheetTab.AUTO) {
            applyAutoRouting()
        } else {
            val currentManual = _modelSheetUiState.value.selectedManualModelId
            val modelId = if (currentManual.isNotEmpty()) currentManual
            else _modelSheetUiState.value.filteredModels.firstOrNull()?.id ?: ""
            selectManualModel(modelId)
        }
    }

    fun setRouteBias(bias: RoutePrefs.Bias) {
        app.prefs.setBias(bias)
        updateModelSheetUiState()
        updateChatUiState()
    }

    fun setStepUpWhenNeeded(enabled: Boolean) {
        app.prefs.setSelfEscalation(enabled)
        updateModelSheetUiState()
    }

    fun setAllowPaidModels(enabled: Boolean) {
        app.prefs.setAllowPaid(enabled)
        updateModelSheetUiState()
    }

    fun setModelSearchQuery(query: String) {
        _modelSheetUiState.update { it.copy(searchQuery = query) }
        updateModelSheetUiState()
    }

    fun setModelFilter(filter: ModelFilter) {
        _modelSheetUiState.update { it.copy(filter = filter) }
        updateModelSheetUiState()
    }

    fun toggleStarredModel(modelId: String): Boolean {
        val starred = app.prefs.toggleFavorite(modelId)
        updateModelSheetUiState()
        return starred
    }

    fun applyAutoRouting() {
        setMode(Chat.AUTO, "")
    }

    fun selectManualModel(modelId: String) {
        setMode(Chat.MANUAL, modelId)
    }

    fun selectManualModel(model: ModelInfo) {
        selectManualModel(model.id)
    }

    fun refreshModels() {
        app.models.refreshAsync()
        updateModelSheetUiState()
    }

    // ------------------------------------------------------------------ store and engine callbacks

    override fun onChatsChanged() {
        val history = computeHistoryGroups(_chatUiState.value.searchQuery)
        if (chatId != 0L) {
            val c = app.store.getChat(chatId)
            if (c != null) {
                chat.postValue(c)
                updateChatUiState(newChat = c, newHistory = history)
                return
            } else {
                startDraft()
                return
            }
        }
        updateChatUiState(newHistory = history)
    }

    override fun onMessagesChanged(id: Long) {
        if (id == chatId && id != 0L) {
            val msgs = app.store.messages(id) ?: emptyList()
            messages.postValue(msgs)
            updateChatUiState(newMessages = msgs)
        }
    }

    override fun onRunning(id: Long, running: Boolean) {
        if (id == chatId) {
            generating.postValue(running)
            updateChatUiState(isGenerating = running)
        }
    }

    override fun onQuota(requestsToday: Int) {
        usage.postValue(requestsToday)
        updateChatUiState(usageToday = requestsToday)
    }

    override fun onModelsChanged() {
        updateModelSheetUiState()
    }

    override fun onCleared() {
        app.store.removeObserver(this)
        app.models.removeListener(this)
        app.prefs.raw().unregisterOnSharedPreferenceChangeListener(prefsListener)
        super.onCleared()
    }

    // ------------------------------------------------------------------ State Updates

    private fun updateHistoryGroups(query: String = _chatUiState.value.searchQuery) {
        val history = computeHistoryGroups(query)
        _chatUiState.update { it.copy(historyGroups = history) }
    }

    private fun computeHistoryGroups(query: String): List<HistoryGroup> {
        val chats = app.store.listChats(query) ?: emptyList()
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val today = cal.timeInMillis
        val yesterday = today - 86_400_000L
        val week = today - 6 * 86_400_000L

        val pinned = mutableListOf<Chat>()
        val todayList = mutableListOf<Chat>()
        val yesterdayList = mutableListOf<Chat>()
        val previousWeekList = mutableListOf<Chat>()
        val earlierList = mutableListOf<Chat>()

        for (c in chats) {
            when {
                c.pinned -> pinned.add(c)
                c.updated >= today -> todayList.add(c)
                c.updated >= yesterday -> yesterdayList.add(c)
                c.updated >= week -> previousWeekList.add(c)
                else -> earlierList.add(c)
            }
        }

        val groups = mutableListOf<HistoryGroup>()
        if (pinned.isNotEmpty()) groups.add(HistoryGroup("Pinned", pinned))
        if (todayList.isNotEmpty()) groups.add(HistoryGroup("Today", todayList))
        if (yesterdayList.isNotEmpty()) groups.add(HistoryGroup("Yesterday", yesterdayList))
        if (previousWeekList.isNotEmpty()) groups.add(HistoryGroup("Previous 7 days", previousWeekList))
        if (earlierList.isNotEmpty()) groups.add(HistoryGroup("Earlier", earlierList))
        return groups
    }

    private fun updateChatUiState(
        newChat: Chat? = chat.value,
        newMessages: List<Msg>? = messages.value,
        isGenerating: Boolean = generating.value ?: false,
        usageToday: Int = usage.value ?: app.prefs.requestsToday(),
        newHistory: List<HistoryGroup>? = null
    ) {
        val activeChat = newChat ?: draftChat()
        val rawMsgs = newMessages ?: emptyList()
        val uiMsgs = rawMsgs.map { it.toUiModel() }
        val history = newHistory ?: computeHistoryGroups(_chatUiState.value.searchQuery)
        val skills = _activeSkills.value
        val pendingAtts = ArrayList(pending)

        val isAutoMode = if (!activeChat.isAuto) {
            false
        } else if (chatId == 0L && draftMode == Chat.MANUAL && draftModel.isNotEmpty()) {
            false
        } else if (!app.prefs.autoRoute() && app.prefs.manualModel().isNotEmpty()) {
            false
        } else {
            true
        }

        val activeModelLabel = if (isAutoMode) {
            val b = when (app.prefs.bias()) {
                RoutePrefs.Bias.SPEED -> "Speed"
                RoutePrefs.Bias.BALANCED -> "Balanced"
                RoutePrefs.Bias.QUALITY -> "Quality"
            }
            "Auto · $b"
        } else {
            val manualId = when {
                !activeChat.isAuto && activeChat.manualModel.isNotEmpty() -> activeChat.manualModel
                draftModel.isNotEmpty() -> draftModel
                else -> app.prefs.manualModel()
            }
            val mi = app.models.find(manualId)
            mi?.name ?: mi?.shortName() ?: if (manualId.isNotEmpty()) manualId else "Manual"
        }

        _chatUiState.update { current ->
            current.copy(
                chat = activeChat,
                chatId = chatId,
                title = activeChat.title ?: "",
                mode = activeChat.mode ?: Chat.AUTO,
                manualModel = activeChat.manualModel ?: "",
                isPinned = activeChat.pinned,
                created = activeChat.created,
                updated = activeChat.updated,
                historyGroups = history,
                messages = uiMsgs,
                pendingAttachments = pendingAtts,
                activeSkills = skills,
                activeSkillId = skills.firstOrNull(),
                isRecordingVoice = _isRecordingVoice.value,
                isGenerating = isGenerating,
                isEmptyHome = chatId == 0L && uiMsgs.isEmpty(),
                usageToday = usageToday,
                hasApiKey = app.secure.hasKey(),
                userName = app.prefs.userName(),
                userEmail = app.prefs.userEmail(),
                activeModelLabel = activeModelLabel
            )
        }
    }

    private fun updateModelSheetUiState() {
        val prefs = app.prefs
        val models = app.models
        val routePrefs = prefs.routePrefs()
        val allowPaid = prefs.allowPaid()
        val allUsable = models.usable(allowPaid) ?: emptyList()
        val starred = prefs.favorites() ?: emptySet()
        val blocked = prefs.blocked() ?: emptySet()
        val nowSec = System.currentTimeMillis() / 1000

        _modelSheetUiState.update { current ->
            val query = current.searchQuery.trim().lowercase(Locale.ROOT)
            val filtered = allUsable.filter { m ->
                if (blocked.contains(m.id)) return@filter false
                when (current.filter) {
                    ModelFilter.ALL -> true
                    ModelFilter.VISION -> m.supportsImages()
                    ModelFilter.REASONING -> m.supportsReasoning()
                    ModelFilter.STARRED -> starred.contains(m.id)
                }
            }.filter { m ->
                if (query.isEmpty()) true
                else (m.name + " " + m.id).lowercase(Locale.ROOT).contains(query)
            }.sortedWith { a, b ->
                val fa = starred.contains(a.id)
                val fb = starred.contains(b.id)
                if (fa != fb) {
                    if (fa) -1 else 1
                } else {
                    val c = ModelScorer.strength(b, nowSec).compareTo(ModelScorer.strength(a, nowSec))
                    if (c != 0) c else a.shortName().compareTo(b.shortName(), ignoreCase = true)
                }
            }

            val activeChat = chat.value
            val isAutoMode = if (activeChat != null && !activeChat.isAuto) {
                false
            } else if (chatId == 0L && draftMode == Chat.MANUAL && draftModel.isNotEmpty()) {
                false
            } else if (!prefs.autoRoute() && prefs.manualModel().isNotEmpty()) {
                false
            } else {
                true
            }

            val manualModelId = if (!isAutoMode) {
                when {
                    activeChat != null && !activeChat.isAuto && activeChat.manualModel.isNotEmpty() -> activeChat.manualModel
                    draftModel.isNotEmpty() -> draftModel
                    else -> prefs.manualModel()
                }
            } else {
                ""
            }

            val catalogStatus = when {
                models.isRefreshing -> "Updating the model list\u2026"
                models.all().isEmpty() -> if (models.lastError().isEmpty()) "No models yet" else models.lastError()
                else -> {
                    val freeCount = models.usable(false).size
                    val base = "$freeCount free models \u00B7 updated ${formatAgo(models.updatedAt())}"
                    if (models.lastError().isNotEmpty()) models.lastError() else base
                }
            }

            val modelUiItems = filtered.map { m ->
                val tier = tierOf(m, nowSec)
                val (badge, badgeBg, badgeTextColor) = if (m.free) {
                    Triple("Free", Color(0xFFD1FAE5), Color(0xFF065F46))
                } else {
                    Triple(tier.label(), Espresso100, Espresso700)
                }
                val caps = mutableListOf<String>()
                if (m.supportsReasoning()) caps.add("Reasoning")
                if (m.supportsImages()) caps.add("Vision")
                val sub = if (caps.isNotEmpty()) caps.joinToString(" \u00B7 ") else null

                ModelUiItem(
                    id = m.id,
                    name = m.shortName(),
                    primaryBadge = badge,
                    primaryBadgeBg = badgeBg,
                    primaryBadgeTextColor = badgeTextColor,
                    secondarySubtitle = sub,
                    description = m.description ?: "",
                    isStarred = starred.contains(m.id),
                    isSelected = (!isAutoMode && m.id == manualModelId)
                )
            }

            current.copy(
                selectedTab = if (isAutoMode) ModelSheetTab.AUTO else ModelSheetTab.MANUAL,
                bias = prefs.bias(),
                stepUpWhenNeeded = prefs.selfEscalation(),
                allowPaidModels = allowPaid,
                routePrefs = routePrefs,
                allModels = models.all() ?: emptyList(),
                filteredModels = filtered,
                modelUiItems = modelUiItems,
                selectedManualModelId = manualModelId,
                starredModelIds = starred,
                isRefreshing = models.isRefreshing,
                catalogStatus = catalogStatus
            )
        }
    }

    companion object {
        const val MAX_ACTIVE_SKILLS = 2
        const val MAX_PENDING_ATTACHMENTS = 5

        fun toggleSkillSelection(
            current: Set<String>,
            skillId: String,
            maxSkills: Int = MAX_ACTIVE_SKILLS
        ): Set<String> {
            val next = LinkedHashSet(current)
            if (next.contains(skillId)) {
                next.remove(skillId)
            } else if (next.size < maxSkills) {
                next.add(skillId)
            }
            return next
        }

        fun setSkillSelection(
            current: Set<String>,
            skillId: String,
            enabled: Boolean,
            maxSkills: Int = MAX_ACTIVE_SKILLS
        ): Set<String> {
            val next = LinkedHashSet(current)
            if (enabled) {
                if (next.contains(skillId) || next.size < maxSkills) {
                    next.add(skillId)
                }
            } else {
                next.remove(skillId)
            }
            return next
        }

        fun remainingAttachmentSlots(
            currentCount: Int,
            maxAttachments: Int = MAX_PENDING_ATTACHMENTS
        ): Int {
            return (maxAttachments - currentCount).coerceAtLeast(0)
        }

        fun formatAgo(timestamp: Long): String {
            val d = maxOf(0L, System.currentTimeMillis() - timestamp)
            return when {
                d < 90_000L -> "just now"
                d < 3_600_000L -> "${d / 60_000L} min ago"
                d < 86_400_000L -> "${d / 3_600_000L} h ago"
                else -> "${d / 86_400_000L} d ago"
            }
        }

        fun tierOf(m: ModelInfo, nowSec: Long = System.currentTimeMillis() / 1000): Tier {
            val s = ModelScorer.strength(m, nowSec)
            return when {
                (m.supportsReasoning() && s >= 60.0) || s >= 80.0 -> Tier.DEEP
                s >= 58.0 -> Tier.BALANCED
                else -> Tier.FAST
            }
        }
    }
}

// ----------------------------------------------------------------------
// Extensions
// ----------------------------------------------------------------------

fun Msg.toUiModel(): ChatMessageUiModel {
    val attachments = atts() ?: emptyList()
    val rawContent = content ?: ""
    val segments = MessageContentView.segments(rawContent, attachments).map { seg ->
        when (seg.type) {
            MessageContentView.CODE -> MessageSegment.Code(
                lang = seg.lang ?: "",
                code = seg.text ?: "",
                closed = seg.closed
            )
            MessageContentView.FILE -> MessageSegment.FileCard(
                fileName = seg.fileName ?: "",
                fileType = FileNames.extension(seg.fileName ?: ""),
                closed = seg.closed,
                att = seg.att
            )
            else -> MessageSegment.Markdown(
                text = seg.text ?: "",
                blocks = Md.parse(seg.text ?: "") ?: emptyList()
            )
        }
    }
    val tokensPerSec = if (durationMs > 0 && completionTokens > 0) {
        completionTokens * 1000.0 / durationMs
    } else 0.0

    return ChatMessageUiModel(
        id = id,
        chatId = chatId,
        role = role ?: Msg.USER,
        content = rawContent,
        reasoning = reasoning ?: "",
        status = status ?: Msg.DONE,
        error = if (error.isNullOrEmpty()) null else error,
        modelId = if (modelId.isNullOrEmpty()) null else modelId,
        modelLabel = if (modelLabel.isNullOrEmpty()) null else modelLabel,
        tier = if (tier.isNullOrEmpty()) null else tier,
        route = if (route.isNullOrEmpty()) null else route,
        promptTokens = promptTokens,
        completionTokens = completionTokens,
        tokenCount = promptTokens + completionTokens,
        cost = cost,
        durationMs = durationMs,
        tokensPerSec = tokensPerSec,
        created = created,
        attachments = attachments,
        parsedBlocks = Md.parse(rawContent) ?: emptyList(),
        fileBlocks = FileBlocks.parse(rawContent) ?: emptyList(),
        segments = segments,
        rawMsg = this
    )
}
