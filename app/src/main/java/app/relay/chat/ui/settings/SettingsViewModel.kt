package app.relay.chat.ui.settings

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.text.format.DateUtils
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.relay.chat.RelayApp
import app.relay.chat.core.model.RoutePrefs
import app.relay.chat.core.net.ApiError
import app.relay.chat.core.net.OpenRouterApi
import app.relay.chat.data.ChatStore
import app.relay.chat.data.Msg
import app.relay.chat.data.Prefs
import app.relay.chat.data.SecureStore
import app.relay.chat.engine.ChatEngine
import app.relay.chat.engine.ChatFiles
import app.relay.chat.engine.FileOps
import app.relay.chat.engine.ModelStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToLong

class SettingsViewModel(application: Application) : AndroidViewModel(application),
    ModelStore.Listener,
    ChatStore.Observer,
    ChatEngine.Listener {

    private val app: RelayApp = RelayApp.get(application)

    private val _uiState = MutableStateFlow(buildInitialState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private var toastJob: Job? = null

    init {
        app.models.addListener(this)
        app.store.addObserver(this)
        app.engine.addListener(this)
        refreshTelemetryAndStorage()
        refreshKeyInfoSilently()
    }

    override fun onCleared() {
        app.models.removeListener(this)
        app.store.removeObserver(this)
        app.engine.removeListener(this)
        super.onCleared()
    }

    override fun onModelsChanged() {
        syncModelCatalogState()
    }

    override fun onChatsChanged() {
        refreshTelemetryAndStorage()
    }

    override fun onMessagesChanged(chatId: Long) {
        refreshTelemetryAndStorage()
    }

    override fun onRunning(chatId: Long, running: Boolean) {}

    override fun onQuota(requestsToday: Int) {
        _uiState.update { it.copy(requestsToday = requestsToday) }
        refreshTelemetryAndStorage()
    }

    private fun refreshKeyInfoSilently() {
        val key = app.secure.key ?: ""
        if (key.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val info = OpenRouterApi(key).keyInfo()
                val masked = formatMaskedKey(key)
                _uiState.update {
                    it.copy(
                        isKeyConnected = true,
                        keyBadgeText = if (info.freeTier) "FREE" else "PRO",
                        userSubtitle = if (!info.label.isNullOrBlank()) "${info.label} \u2022 $masked" else masked
                    )
                }
            } catch (_: Exception) {}
        }
    }

    private fun buildInitialState(): SettingsUiState {
        val prefs = app.prefs
        val raw = prefs.raw()
        val orKey = app.secure.key ?: ""
        val maskedKey = formatMaskedKey(orKey)
        val anthropicKey = raw.getString(DirectProvider.ANTHROPIC.keyPref, "") ?: ""
        val openAiKey = raw.getString(DirectProvider.OPENAI.keyPref, "") ?: ""

        return SettingsUiState(
            userName = "Relay Workspace",
            userInitials = "RW",
            userSubtitle = if (orKey.isNotEmpty()) maskedKey else "openrouter.ai \u2022 Direct client",
            requestsToday = prefs.requestsToday(),
            openRouterKeyRaw = orKey,
            openRouterKeyMasked = maskedKey,
            isKeyConnected = orKey.isNotEmpty(),
            keyBadgeText = if (orKey.isNotEmpty()) "PRO" else "FREE",
            anthropicKeyMasked = anthropicKey.takeIf { it.isNotEmpty() }?.let(::formatMaskedKey),
            openAiKeyMasked = openAiKey.takeIf { it.isNotEmpty() }?.let(::formatMaskedKey),
            routingBias = prefs.bias(),
            stepUpWhenNeeded = prefs.selfEscalation(),
            allowPaidModels = prefs.allowPaid(),
            modelCatalogCount = app.models.all().size,
            modelCatalogUpdatedText = formatUpdatedText(app.models.updatedAt(), app.models.all().size),
            isRefreshingModels = app.models.isRefreshing,
            hiddenModelCount = prefs.blocked().size,
            customInstructions = prefs.instructions(),
            showReasoning = prefs.showReasoning(),
            detectFileRequests = prefs.autoSkills(),
            themeMode = prefs.themeMode(),
            accentOption = AccentOption.fromId(prefs.accent()),
            appLockEnabled = raw.getBoolean(PREF_APP_LOCK, false),
            lockTimeout = LockTimeout.fromPref(raw.getString(PREF_LOCK_TIMEOUT, LockTimeout.IMMEDIATELY.prefKey)),
            biometricUnlockEnabled = raw.getBoolean(PREF_BIOMETRIC_UNLOCK, true),
            hasMasterPin = !raw.getString(PREF_PIN_HASH, "").isNullOrEmpty(),
            protectApiKeysWithBiometrics = raw.getBoolean(PREF_PROTECT_API_KEYS, true),
            hapticFeedbackEnabled = prefs.haptics(),
            hapticStrength = prefs.hapticStrength(),
            typingHapticsEnabled = prefs.typingHaptics()
        )
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        _toastMessage.value = message
        toastJob = viewModelScope.launch {
            delay(2400L)
            _toastMessage.value = null
        }
    }

    // ------------------------------------------------------------------ Usage & Telemetry

    fun setUsageTimeframe(timeframe: UsageTimeframe) {
        _uiState.update { it.copy(usageTimeframe = timeframe) }
        showToast("Usage filter: ${timeframe.label}")
    }

    fun refreshTelemetryAndStorage() {
        viewModelScope.launch(Dispatchers.IO) {
            val chats = app.store.listChats("") ?: emptyList()
            val allMessages = mutableListOf<Msg>()
            for (chat in chats) {
                val msgs = app.store.messages(chat.id) ?: emptyList()
                allMessages.addAll(msgs)
            }

            val now = System.currentTimeMillis()
            val thirtyDaysAgo = now - 30L * 86_400_000L
            val requestsToday = app.prefs.requestsToday()

            val assistantAll = allMessages.filter { Msg.ASSISTANT == it.role }
            val assistant30d = assistantAll.filter { it.created >= thirtyDaysAgo }

            val metricsAll = computeUsageMetrics(assistantAll, requestsToday)
            val metrics30d = computeUsageMetrics(assistant30d, requestsToday)

            val dbFile = app.getDatabasePath("relay.db")
            val chatsDir = File(app.filesDir, "chats")
            val totalBytes = (if (dbFile.exists()) dbFile.length() else 0L) + folderSizeBytes(chatsDir)

            _uiState.update { current ->
                current.copy(
                    requestsToday = requestsToday,
                    usage30Days = metrics30d,
                    usageAllTime = metricsAll,
                    conversationCount = chats.size,
                    storageSizeLabel = formatStorageSize(totalBytes)
                )
            }
        }
    }

    private fun computeUsageMetrics(messages: List<Msg>, freeToday: Int): UsageMetrics {
        var totalInput = 0L
        var totalOutput = 0L
        var totalReasoning = 0L
        var totalCost = 0.0
        var estimatedSavings = 0.0

        data class ModelBucket(
            val modelId: String,
            val displayName: String,
            var requests: Int = 0,
            var tokens: Long = 0L,
            var reasoningTokens: Long = 0L,
            var cost: Double = 0.0,
            var isFree: Boolean = true,
            var isReasoning: Boolean = false
        )

        val buckets = LinkedHashMap<String, ModelBucket>()
        for (m in messages) {
            val inTok = max(0, m.promptTokens).toLong()
            val outTok = max(0, m.completionTokens).toLong()
            val reasonEst = if (!m.reasoning.isNullOrBlank()) {
                max(1L, (m.reasoning.length / 4.0).roundToLong())
            } else {
                0L
            }
            val adjOut = if (outTok > reasonEst) outTok - reasonEst else outTok
            totalInput += inTok
            totalOutput += adjOut
            totalReasoning += reasonEst
            totalCost += max(0.0, m.cost)

            val modelId = m.modelId?.takeIf { it.isNotBlank() } ?: "auto"
            val label = m.modelLabel?.takeIf { it.isNotBlank() } ?: modelId.substringAfterLast('/')
            val isFreeModel = m.cost <= 0.000001
            if (isFreeModel) {
                // Conservative savings estimate compared to standard frontier pricing ($2/1M blended)
                estimatedSavings += ((inTok + outTok) / 1_000_000.0) * 2.0
            }

            val bucket = buckets.getOrPut(modelId) {
                ModelBucket(modelId = modelId, displayName = label)
            }
            bucket.requests += 1
            bucket.tokens += (inTok + outTok)
            bucket.reasoningTokens += reasonEst
            bucket.cost += max(0.0, m.cost)
            if (!isFreeModel) bucket.isFree = false
            if (reasonEst > 0L) bucket.isReasoning = true
        }

        val topModels = buckets.values
            .sortedByDescending { it.requests }
            .take(5)
            .map { b ->
                val badge = when {
                    b.isFree -> "Free"
                    b.isReasoning -> "Tiered"
                    else -> "Direct API"
                }
                ModelUsageRow(
                    modelId = b.modelId,
                    displayName = b.displayName,
                    badgeLabel = badge,
                    requests = b.requests,
                    totalTokens = b.tokens,
                    reasoningTokens = b.reasoningTokens,
                    estimatedCost = b.cost,
                    isFree = b.isFree,
                    isReasoning = b.isReasoning
                )
            }

        val totalReqs = max(messages.size, freeToday)
        val historical = max(0, totalReqs - freeToday)
        val totalTok = totalInput + totalOutput + totalReasoning

        return UsageMetrics(
            totalRequests = totalReqs,
            freeToday = freeToday,
            historicalRequests = historical,
            totalTokens = totalTok,
            inputTokens = totalInput,
            outputTokens = totalOutput,
            reasoningTokens = totalReasoning,
            estimatedCost = totalCost,
            freeTierSavings = estimatedSavings,
            topModels = topModels
        )
    }

    fun exportUsageLogsCsv() {
        viewModelScope.launch(Dispatchers.IO) {
            val metrics = _uiState.value.activeUsage
            val timeframe = _uiState.value.usageTimeframe.label
            val sb = StringBuilder()
            sb.appendLine("Relay Usage Export ($timeframe)")
            sb.appendLine("model_id,model_name,tier,requests,total_tokens,reasoning_tokens,estimated_cost_usd")
            if (metrics.topModels.isEmpty()) {
                sb.appendLine("none,No recorded usage,Free,0,0,0,0.0000")
            } else {
                for (row in metrics.topModels) {
                    val safeName = row.displayName.replace("\"", "\"\"")
                    sb.appendLine(
                        "\"${row.modelId}\",\"$safeName\",\"${row.badgeLabel}\",${row.requests},${row.totalTokens},${row.reasoningTokens},${String.format(Locale.US, "%.4f", row.estimatedCost)}"
                    )
                }
            }
            sb.appendLine()
            sb.appendLine("summary_total_requests,${metrics.totalRequests}")
            sb.appendLine("summary_input_tokens,${metrics.inputTokens}")
            sb.appendLine("summary_output_tokens,${metrics.outputTokens}")
            sb.appendLine("summary_reasoning_tokens,${metrics.reasoningTokens}")
            sb.appendLine("summary_estimated_cost_usd,${String.format(Locale.US, "%.4f", metrics.estimatedCost)}")

            withContext(Dispatchers.Main) {
                FileOps.shareText(app, sb.toString(), "relay-usage-stats.csv")
                showToast("Usage logs exported (CSV)")
            }
        }
    }

    // ------------------------------------------------------------------ API Keys

    fun updateOpenRouterKey(newKey: String) {
        val trimmed = newKey.trim()
        if (trimmed.isEmpty()) {
            app.secure.key = ""
            val masked = "Not configured"
            _uiState.update {
                it.copy(
                    openRouterKeyRaw = "",
                    openRouterKeyMasked = masked,
                    isKeyConnected = false,
                    keyBadgeText = "FREE",
                    userSubtitle = "Not configured"
                )
            }
            app.models.refreshAsync()
            showToast("OpenRouter API key cleared")
            return
        }

        viewModelScope.launch {
            showToast("Validating API key...")
            try {
                val info = withContext(Dispatchers.IO) {
                    OpenRouterApi(trimmed).keyInfo()
                }
                app.secure.key = trimmed
                val masked = formatMaskedKey(trimmed)
                val badge = if (info.freeTier) "FREE" else "PRO"
                _uiState.update {
                    it.copy(
                        openRouterKeyRaw = trimmed,
                        openRouterKeyMasked = masked,
                        isKeyConnected = true,
                        keyBadgeText = badge,
                        userSubtitle = if (!info.label.isNullOrBlank()) "${info.label} \u2022 $masked" else masked
                    )
                }
                app.models.refreshAsync()
                showToast("OpenRouter key verified and saved ($badge)")
            } catch (e: ApiError) {
                val err = if (e.kind == ApiError.Kind.AUTH) {
                    "OpenRouter says this key isn't valid. Copy it again from openrouter.ai/keys."
                } else {
                    e.userMessage()
                }
                showToast(err)
            } catch (e: Exception) {
                // If offline / network error, save key locally so user can still proceed
                app.secure.key = trimmed
                val masked = formatMaskedKey(trimmed)
                _uiState.update {
                    it.copy(
                        openRouterKeyRaw = trimmed,
                        openRouterKeyMasked = masked,
                        isKeyConnected = true,
                        keyBadgeText = "PRO",
                        userSubtitle = masked
                    )
                }
                app.models.refreshAsync()
                showToast("API key saved locally")
            }
        }
    }

    fun copyOpenRouterKey() {
        val state = _uiState.value
        val key = state.openRouterKeyRaw
        if (key.isBlank()) {
            showToast("No API key configured yet")
            return
        }
        val clipboard = app.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("OpenRouter API Key", key))
        showToast("API key copied to clipboard")
    }

    fun updateDirectProviderKey(provider: DirectProvider, newKey: String) {
        val trimmed = newKey.trim()
        app.prefs.raw().edit().putString(provider.keyPref, trimmed).apply()
        val masked = trimmed.takeIf { it.isNotEmpty() }?.let(::formatMaskedKey)
        _uiState.update { current ->
            when (provider) {
                DirectProvider.ANTHROPIC -> current.copy(anthropicKeyMasked = masked)
                DirectProvider.OPENAI -> current.copy(openAiKeyMasked = masked)
            }
        }
        showToast(
            if (trimmed.isNotEmpty()) "${provider.displayName} saved locally"
            else "${provider.displayName} removed"
        )
    }

    // ------------------------------------------------------------------ Routing & Models

    fun setRoutingBias(bias: RoutePrefs.Bias) {
        app.prefs.setBias(bias)
        _uiState.update { it.copy(routingBias = bias) }
        val label = when (bias) {
            RoutePrefs.Bias.SPEED -> "Speed"
            RoutePrefs.Bias.BALANCED -> "Balanced"
            RoutePrefs.Bias.QUALITY -> "Quality"
        }
        showToast("Routing set to $label")
    }

    fun setStepUpWhenNeeded(enabled: Boolean) {
        app.prefs.setSelfEscalation(enabled)
        _uiState.update { it.copy(stepUpWhenNeeded = enabled) }
        showToast(if (enabled) "Step-up routing enabled" else "Step-up routing disabled")
    }

    fun setAllowPaidModels(enabled: Boolean) {
        app.prefs.setAllowPaid(enabled)
        _uiState.update { it.copy(allowPaidModels = enabled) }
        showToast(if (enabled) "Paid models enabled" else "Auto limited to free models")
    }

    fun refreshModelCatalog() {
        app.models.refreshAsync()
        syncModelCatalogState()
        showToast("Refreshing model catalog...")
    }

    fun unhideAllModels() {
        val count = app.prefs.blocked().size
        if (count == 0) {
            showToast("No models currently hidden")
            return
        }
        app.prefs.setBlocked(emptySet())
        app.models.notifyChanged()
        _uiState.update { it.copy(hiddenModelCount = 0) }
        showToast("Restored $count hidden model${if (count == 1) "" else "s"}")
    }

    private fun syncModelCatalogState() {
        val models = app.models.all()
        val isRefreshing = app.models.isRefreshing
        val err = app.models.lastError()
        _uiState.update { current ->
            val wasRefreshing = current.isRefreshingModels
            if (wasRefreshing && !isRefreshing) {
                if (!err.isNullOrBlank()) {
                    showToast(err)
                } else {
                    showToast("Model catalog synced (${models.size} models)")
                }
            }
            current.copy(
                modelCatalogCount = models.size,
                modelCatalogUpdatedText = formatUpdatedText(app.models.updatedAt(), models.size),
                isRefreshingModels = isRefreshing,
                hiddenModelCount = app.prefs.blocked().size
            )
        }
    }

    // ------------------------------------------------------------------ Chat & Reasoning

    fun setCustomInstructions(text: String) {
        val trimmed = text.trim()
        app.prefs.setInstructions(trimmed)
        _uiState.update { it.copy(customInstructions = trimmed) }
        showToast(if (trimmed.isEmpty()) "Custom instructions cleared" else "Custom instructions saved")
    }

    fun setShowReasoning(enabled: Boolean) {
        app.prefs.setShowReasoning(enabled)
        _uiState.update { it.copy(showReasoning = enabled) }
        showToast(if (enabled) "Reasoning traces shown" else "Reasoning traces hidden")
    }

    fun setDetectFileRequests(enabled: Boolean) {
        app.prefs.setAutoSkills(enabled)
        _uiState.update { it.copy(detectFileRequests = enabled) }
        showToast(if (enabled) "File request detection enabled" else "File request detection disabled")
    }

    // ------------------------------------------------------------------ Appearance & Theme

    fun setThemeMode(mode: String) {
        app.prefs.setThemeMode(mode)
        RelayApp.applyNightMode(mode)
        _uiState.update { it.copy(themeMode = mode) }
        val label = when (mode) {
            Prefs.THEME_LIGHT -> "Light"
            Prefs.THEME_DARK -> "Dark"
            else -> "System"
        }
        showToast("Theme set to $label")
    }

    fun setAccentOption(option: AccentOption) {
        app.prefs.setAccent(option.id)
        _uiState.update { it.copy(accentOption = option) }
        showToast("${option.label} accent applied")
    }

    // ------------------------------------------------------------------ Security

    fun setAppLockEnabled(enabled: Boolean) {
        app.prefs.raw().edit().putBoolean(PREF_APP_LOCK, enabled).apply()
        _uiState.update { it.copy(appLockEnabled = enabled) }
        showToast(if (enabled) "App Lock enabled" else "App Lock disabled")
    }

    fun setLockTimeout(timeout: LockTimeout) {
        app.prefs.raw().edit().putString(PREF_LOCK_TIMEOUT, timeout.prefKey).apply()
        _uiState.update { it.copy(lockTimeout = timeout) }
        showToast("Lock timeout set to ${timeout.label}")
    }

    fun setBiometricUnlockEnabled(enabled: Boolean) {
        app.prefs.raw().edit().putBoolean(PREF_BIOMETRIC_UNLOCK, enabled).apply()
        _uiState.update { it.copy(biometricUnlockEnabled = enabled) }
        showToast(if (enabled) "Biometric unlock enabled" else "Biometric unlock disabled")
    }

    fun setProtectApiKeysWithBiometrics(enabled: Boolean) {
        app.prefs.raw().edit().putBoolean(PREF_PROTECT_API_KEYS, enabled).apply()
        _uiState.update { it.copy(protectApiKeysWithBiometrics = enabled) }
        showToast(if (enabled) "API keys protected with biometrics" else "API key biometric lock disabled")
    }

    fun setMasterPin(pin: String): Boolean {
        if (pin.length != 6 || !pin.all { it.isDigit() }) {
            showToast("PIN must be exactly 6 digits")
            return false
        }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(pin.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        app.prefs.raw().edit().putString(PREF_PIN_HASH, digest).apply()
        _uiState.update { it.copy(hasMasterPin = true) }
        showToast("Master PIN updated successfully")
        return true
    }

    // ------------------------------------------------------------------ Haptics & Feedback

    fun setHapticsEnabled(enabled: Boolean) {
        app.prefs.setHaptics(enabled)
        _uiState.update { it.copy(hapticFeedbackEnabled = enabled) }
        showToast(if (enabled) "Haptic feedback enabled" else "Haptic feedback disabled")
    }

    fun setHapticStrength(strength: Int) {
        val clamped = strength.coerceIn(0, 2)
        app.prefs.setHapticStrength(clamped)
        _uiState.update { it.copy(hapticStrength = clamped) }
        val label = when (clamped) {
            0 -> "Light"
            2 -> "Firm"
            else -> "Normal"
        }
        showToast("Haptic strength: $label")
    }

    fun setTypingHapticsEnabled(enabled: Boolean) {
        app.prefs.setTypingHaptics(enabled)
        _uiState.update { it.copy(typingHapticsEnabled = enabled) }
        showToast(if (enabled) "Typing haptics enabled" else "Typing haptics disabled")
    }

    // ------------------------------------------------------------------ Data & Privacy

    fun exportAllChatsMarkdown() {
        viewModelScope.launch(Dispatchers.IO) {
            val chats = app.store.listChats("") ?: emptyList()
            if (chats.isEmpty()) {
                withContext(Dispatchers.Main) {
                    showToast("No conversations to export")
                }
                return@launch
            }
            val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            val sb = StringBuilder()
            sb.appendLine("# Relay Conversations Export")
            sb.appendLine("Exported: ${dateFmt.format(Date())}")
            sb.appendLine()
            for (chat in chats) {
                val title = chat.title?.takeIf { it.isNotBlank() } ?: "Untitled Conversation"
                sb.appendLine("---")
                sb.appendLine("## $title")
                sb.appendLine()
                val msgs = app.store.messages(chat.id) ?: emptyList()
                for (m in msgs) {
                    val speaker = if (Msg.USER == m.role) "User" else (m.modelLabel?.takeIf { it.isNotBlank() } ?: "Assistant")
                    sb.appendLine("### $speaker")
                    if (!m.content.isNullOrBlank()) {
                        sb.appendLine(m.content)
                    }
                    sb.appendLine()
                }
            }
            val exportText = sb.toString()
            val exportFile = File(app.cacheDir, "relay-chats.md")
            try {
                exportFile.writeText(exportText, Charsets.UTF_8)
            } catch (_: Exception) {}

            withContext(Dispatchers.Main) {
                try {
                    val uri = FileOps.uri(app, exportFile)
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/markdown"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "Relay Conversations Export")
                        putExtra(Intent.EXTRA_TEXT, exportText)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                        clipData = ClipData.newRawUri("relay-chats.md", uri)
                    }
                    app.startActivity(Intent.createChooser(send, "Export All Chats").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    })
                    showToast("Export ready: relay-chats.md")
                } catch (e: Exception) {
                    FileOps.shareText(app, exportText, "relay-chats.md")
                    showToast("Export ready: relay-chats.md")
                }
            }
        }
    }

    fun pruneCache() {
        viewModelScope.launch(Dispatchers.IO) {
            val cacheDir = app.cacheDir
            val beforeBytes = folderSizeBytes(cacheDir)
            cacheDir.listFiles()?.forEach { child ->
                deleteFileQuietly(child)
            }
            val afterBytes = folderSizeBytes(cacheDir)
            val freed = max(0L, beforeBytes - afterBytes)
            refreshTelemetryAndStorage()
            withContext(Dispatchers.Main) {
                val label = if (freed > 0L) "Cache pruned (Saved ${formatBytesShort(freed)})" else "Cache is already clean"
                showToast(label)
            }
        }
    }

    fun deleteAllChats(onDone: (() -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            app.store.deleteAll()
            ChatFiles.deleteAll(app)
            refreshTelemetryAndStorage()
            withContext(Dispatchers.Main) {
                onDone?.invoke()
                showToast("All conversations and attachments deleted")
            }
        }
    }

    // ------------------------------------------------------------------ Helpers

    private fun formatMaskedKey(key: String): String = SecureStore.mask(key)

    private fun formatUpdatedText(updatedAt: Long, count: Int): String {
        if (updatedAt <= 0L) {
            return if (count > 0) "$count models cached" else "Tap refresh to sync models"
        }
        val rel = DateUtils.getRelativeTimeSpanString(
            updatedAt,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS
        )
        return "Updated $rel \u2022 $count models"
    }

    private fun folderSizeBytes(file: File?): Long {
        if (file == null || !file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { folderSizeBytes(it) } ?: 0L
    }

    private fun deleteFileQuietly(file: File) {
        if (file.isDirectory) {
            file.listFiles()?.forEach { deleteFileQuietly(it) }
        }
        file.delete()
    }

    private fun formatStorageSize(bytes: Long): String {
        return "${formatBytesShort(bytes)} SQLite"
    }

    private fun formatBytesShort(bytes: Long): String {
        return when {
            bytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
            bytes >= 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
            else -> "$bytes B"
        }
    }

    companion object {
        private const val PREF_APP_LOCK = "security_app_lock"
        private const val PREF_LOCK_TIMEOUT = "security_lock_timeout"
        private const val PREF_BIOMETRIC_UNLOCK = "security_biometric_unlock"
        private const val PREF_PIN_HASH = "security_pin_hash"
        private const val PREF_PROTECT_API_KEYS = "security_protect_api_keys"
    }
}
