package app.relay.chat.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.relay.chat.ui.ChatViewModel
import app.relay.chat.ui.Haptics
import app.relay.chat.ui.theme.Inter
import app.relay.chat.ui.theme.JetBrainsMono
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.warmShadow

/**
 * Material 3 Expressive Settings screen implementing a responsive Master-Detail shell:
 * - Expanded / Tablet (maxWidth >= 600.dp): Two-column layout constrained to 860.dp (5f Master / 7f Detail).
 * - Compact / Mobile (maxWidth < 600.dp): Single-column drill-down via AnimatedContent with top sub-navigation bar.
 */
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel(),
    chatViewModel: ChatViewModel? = null
) {
    val context = LocalContext.current
    val view = LocalView.current
    val palette = rememberSettingsPalette()

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshFromPrefs()
    }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf<SettingsCategory?>(null) }

    // Modal visibility state
    var showSpecsDialog by remember { mutableStateOf(false) }
    var showOpenRouterKeyDialog by remember { mutableStateOf(false) }
    var editingProvider by remember { mutableStateOf<DirectProvider?>(null) }
    var showMasterPinDialog by remember { mutableStateOf(false) }
    var showDeleteAllDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showPinVerificationDialog by remember { mutableStateOf(false) }
    var pendingProtectedAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val filteredCategories = remember(searchQuery) {
        SettingsCategory.entries.filter { it.matches(searchQuery) }
    }

    val performProtectedAction: (() -> Unit) -> Unit = { action ->
        if (uiState.protectApiKeysWithBiometrics && uiState.hasMasterPin) {
            pendingProtectedAction = action
            showPinVerificationDialog = true
        } else {
            action()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvasTop)
    ) {
        val isExpanded = maxWidth >= 600.dp
        val effectiveTabletCategory = remember(selectedCategory, filteredCategories) {
            if (selectedCategory != null && selectedCategory in filteredCategories) {
                selectedCategory!!
            } else {
                filteredCategories.firstOrNull() ?: SettingsCategory.USAGE_STATS
            }
        }

        val handleBackNavigation: () -> Unit = {
            Haptics.play(view, Haptics.Kind.TAP)
            if (!isExpanded && selectedCategory != null) {
                selectedCategory = null
            } else {
                onNavigateBack()
            }
        }

        BackHandler(onBack = handleBackNavigation)

        Column(modifier = Modifier.fillMaxSize()) {
            SettingsTopHeaderBar(
                onBackClick = handleBackNavigation,
                palette = palette
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                if (isExpanded) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 860.dp)
                            .fillMaxSize()
                            .padding(horizontal = 24.dp, vertical = 16.dp)
                            .navigationBarsPadding(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(5f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            MasterColumnBody(
                                uiState = uiState,
                                searchQuery = searchQuery,
                                onSearchQueryChange = { searchQuery = it },
                                categories = filteredCategories,
                                activeCategory = effectiveTabletCategory,
                                onSelectCategory = { category ->
                                    Haptics.play(view, Haptics.Kind.SELECT)
                                    selectedCategory = category
                                },
                                onEditProfile = {
                                    Haptics.play(view, Haptics.Kind.TAP)
                                    showProfileDialog = true
                                },
                                onOpenSpecs = {
                                    Haptics.play(view, Haptics.Kind.TAP)
                                    showSpecsDialog = true
                                },
                                palette = palette
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(7f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 32.dp)
                        ) {
                            AnimatedContent(
                                targetState = effectiveTabletCategory,
                                transitionSpec = {
                                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                                },
                                label = "tabletDetailCategory"
                            ) { category ->
                                SettingsDetailContent(
                                    category = category,
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    searchQuery = searchQuery,
                                    onCopyOpenRouterKey = {
                                        performProtectedAction { viewModel.copyOpenRouterKey() }
                                    },
                                    onEditOpenRouterKey = {
                                        performProtectedAction { showOpenRouterKeyDialog = true }
                                    },
                                    onEditDirectProvider = { provider ->
                                        performProtectedAction { editingProvider = provider }
                                    },
                                    onRemoveDirectProvider = { provider ->
                                        performProtectedAction { viewModel.removeDirectProviderKey(provider) }
                                    },
                                    onOpenOpenRouterDashboard = { openBrowser(context, "https://openrouter.ai/settings/keys") },
                                    onChangeMasterPin = { showMasterPinDialog = true },
                                    onRequireMasterPinToEnable = { showMasterPinDialog = true },
                                    onRequestDeleteAllChats = { showDeleteAllDialog = true },
                                    palette = palette
                                )
                            }
                        }
                    }
                } else {
                    AnimatedContent(
                        targetState = selectedCategory,
                        transitionSpec = {
                            if (targetState != null && initialState == null) {
                                (slideInHorizontally(tween(240)) { it / 4 } + fadeIn(tween(200))) togetherWith
                                    (slideOutHorizontally(tween(200)) { -it / 5 } + fadeOut(tween(160)))
                            } else {
                                (slideInHorizontally(tween(240)) { -it / 4 } + fadeIn(tween(200))) togetherWith
                                    (slideOutHorizontally(tween(200)) { it / 5 } + fadeOut(tween(160)))
                            }
                        },
                        label = "mobileDrillDown",
                        modifier = Modifier.fillMaxSize()
                    ) { mobileCategory ->
                        if (mobileCategory == null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 16.dp)
                                    .navigationBarsPadding()
                                    .padding(bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                MasterColumnBody(
                                    uiState = uiState,
                                    searchQuery = searchQuery,
                                    onSearchQueryChange = { searchQuery = it },
                                    categories = filteredCategories,
                                    activeCategory = null,
                                    onSelectCategory = { category ->
                                        Haptics.play(view, Haptics.Kind.SELECT)
                                        selectedCategory = category
                                    },
                                    onEditProfile = {
                                        Haptics.play(view, Haptics.Kind.TAP)
                                        showProfileDialog = true
                                    },
                                    onOpenSpecs = {
                                        Haptics.play(view, Haptics.Kind.TAP)
                                        showSpecsDialog = true
                                    },
                                    palette = palette
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 16.dp)
                                    .navigationBarsPadding()
                                    .padding(bottom = 32.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                MobileSubNavBar(
                                    currentCategoryTitle = mobileCategory.title,
                                    onReturnToCategories = {
                                        Haptics.play(view, Haptics.Kind.TAP)
                                        selectedCategory = null
                                    },
                                    palette = palette
                                )

                                SettingsDetailContent(
                                    category = mobileCategory,
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    searchQuery = searchQuery,
                                    onCopyOpenRouterKey = {
                                        performProtectedAction { viewModel.copyOpenRouterKey() }
                                    },
                                    onEditOpenRouterKey = {
                                        performProtectedAction { showOpenRouterKeyDialog = true }
                                    },
                                    onEditDirectProvider = { provider ->
                                        performProtectedAction { editingProvider = provider }
                                    },
                                    onRemoveDirectProvider = { provider ->
                                        performProtectedAction { viewModel.removeDirectProviderKey(provider) }
                                    },
                                    onOpenOpenRouterDashboard = { openBrowser(context, "https://openrouter.ai/settings/keys") },
                                    onChangeMasterPin = { showMasterPinDialog = true },
                                    onRequireMasterPinToEnable = { showMasterPinDialog = true },
                                    onRequestDeleteAllChats = { showDeleteAllDialog = true },
                                    palette = palette
                                )
                            }
                        }
                    }
                }
            }
        }

        // Expressive Toast Pill Overlay
        SettingsToastPill(
            message = toastMessage,
            palette = palette,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp)
        )
    }

    // ------------------------------------------------------------------ Modals & Dialogs

    if (showSpecsDialog) {
        SystemSpecsDialog(
            uiState = uiState,
            onDismiss = { showSpecsDialog = false },
            palette = palette
        )
    }

    if (showProfileDialog) {
        ProfileEditDialog(
            initialName = uiState.userName,
            initialEmail = uiState.userEmail,
            onDismiss = { showProfileDialog = false },
            onSave = { name, email ->
                viewModel.updateProfile(name, email)
                showProfileDialog = false
            },
            palette = palette
        )
    }

    if (showPinVerificationDialog) {
        PinVerificationDialog(
            title = "Verify Master PIN",
            description = "Enter 6-digit Master PIN to access protected API keys.",
            onDismiss = {
                showPinVerificationDialog = false
                pendingProtectedAction = null
            },
            onVerifyPin = { pin -> viewModel.verifyMasterPin(pin) },
            onSuccess = {
                val action = pendingProtectedAction
                pendingProtectedAction = null
                showPinVerificationDialog = false
                action?.invoke()
            },
            palette = palette
        )
    }

    if (showOpenRouterKeyDialog) {
        ApiKeyEditDialog(
            title = "OpenRouter API Key",
            description = "Paste your API key from openrouter.ai/keys. Stored locally using Android Keystore AES-GCM encryption.",
            placeholder = "sk-or-v1-...",
            initialValue = uiState.openRouterKeyRaw,
            onDismiss = { showOpenRouterKeyDialog = false },
            onSave = { newKey ->
                viewModel.updateOpenRouterKey(newKey)
                showOpenRouterKeyDialog = false
            },
            palette = palette
        )
    }

    editingProvider?.let { provider ->
        val initialKey = when (provider) {
            DirectProvider.ANTHROPIC -> uiState.anthropicKeyRaw
            DirectProvider.OPENAI -> uiState.openAiKeyRaw
        }
        ApiKeyEditDialog(
            title = provider.displayName,
            description = "Optional direct endpoint credential. Leave blank to continue routing through OpenRouter.",
            placeholder = provider.keyHint,
            initialValue = initialKey,
            onDismiss = { editingProvider = null },
            onSave = { newKey ->
                viewModel.updateDirectProviderKey(provider, newKey)
                editingProvider = null
            },
            palette = palette
        )
    }

    if (showMasterPinDialog) {
        MasterPinDialog(
            onDismiss = { showMasterPinDialog = false },
            onSavePin = { pin ->
                val ok = viewModel.setMasterPin(pin)
                if (ok) {
                    viewModel.setAppLockEnabled(true)
                }
                ok
            },
            palette = palette
        )
    }

    if (showDeleteAllDialog) {
        DeleteAllChatsDialog(
            onDismiss = { showDeleteAllDialog = false },
            onConfirmDelete = {
                viewModel.deleteAllChats {
                    chatViewModel?.startDraft()
                }
                showDeleteAllDialog = false
            },
            palette = palette
        )
    }
}

@Composable
private fun SettingsTopHeaderBar(
    onBackClick: () -> Unit,
    palette: SettingsPalette
) {
    Surface(
        color = palette.headerBg,
        modifier = Modifier
            .fillMaxWidth()
            .warmShadow(
                elevation = 1.dp,
                shape = RectangleShape,
                ambientColor = palette.shadowAmbient,
                spotColor = palette.shadowSpot
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(64.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 860.dp)
                    .fillMaxWidth()
                .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                Surface(
                    onClick = onBackClick,
                    shape = CircleShape,
                    color = palette.surfaceContainer,
                    modifier = Modifier
                        .size(40.dp)
                        .warmShadow(
                            elevation = 1.dp,
                            shape = CircleShape,
                            ambientColor = palette.shadowAmbient,
                            spotColor = palette.shadowSpot
                        )
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = palette.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Text(
                    text = "Settings",
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    lineHeight = 28.sp,
                    color = palette.onSurface
                )
            }
        }
    }
}

@Composable
private fun MobileSubNavBar(
    currentCategoryTitle: String,
    onReturnToCategories: () -> Unit,
    palette: SettingsPalette
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        shape = shape,
        color = palette.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .warmShadow(
                elevation = 1.dp,
                shape = shape,
                ambientColor = palette.shadowAmbient,
                spotColor = palette.shadowSpot
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onReturnToCategories)
                    .padding(end = 8.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "All Categories",
                    tint = palette.primaryText,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "All Categories",
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = palette.primaryText
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = currentCategoryTitle,
                fontFamily = Inter,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MasterColumnBody(
    uiState: SettingsUiState,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    categories: List<SettingsCategory>,
    activeCategory: SettingsCategory?,
    onSelectCategory: (SettingsCategory) -> Unit,
    onEditProfile: () -> Unit,
    onOpenSpecs: () -> Unit,
    palette: SettingsPalette
) {
    ProfileQuotaCard(
        userName = uiState.userName,
        userInitials = uiState.userInitials,
        userSubtitle = uiState.userSubtitle,
        requestsToday = uiState.requestsToday,
        dailyFreeLimit = uiState.dailyFreeLimit,
        isKeyConfigured = uiState.isKeyConnected,
        badgeText = uiState.keyBadgeText,
        onEditProfile = onEditProfile,
        palette = palette
    )

    SettingsSearchBar(
        query = searchQuery,
        onQueryChange = onSearchQueryChange,
        palette = palette
    )

    CategoryNavList(
        categories = categories,
        activeCategory = activeCategory,
        onSelectCategory = onSelectCategory,
        palette = palette
    )

    ZeroIntermediaryBadgeCard(
        onOpenSpecs = onOpenSpecs,
        palette = palette
    )
}

@Composable
private fun SettingsDetailContent(
    category: SettingsCategory,
    uiState: SettingsUiState,
    viewModel: SettingsViewModel,
    searchQuery: String,
    onCopyOpenRouterKey: () -> Unit,
    onEditOpenRouterKey: () -> Unit,
    onEditDirectProvider: (DirectProvider) -> Unit,
    onRemoveDirectProvider: (DirectProvider) -> Unit,
    onOpenOpenRouterDashboard: () -> Unit,
    onChangeMasterPin: () -> Unit,
    onRequireMasterPinToEnable: () -> Unit,
    onRequestDeleteAllChats: () -> Unit,
    palette: SettingsPalette
) {
    val view = LocalView.current

    when (category) {
        SettingsCategory.USAGE_STATS -> {
            UsageStatsSection(
                usage = uiState.activeUsage,
                timeframe = uiState.usageTimeframe,
                onSelectTimeframe = { tf ->
                    Haptics.play(view, Haptics.Kind.SELECT)
                    viewModel.setUsageTimeframe(tf)
                },
                onExportUsageCsv = {
                    Haptics.play(view, Haptics.Kind.TAP)
                    viewModel.exportUsageLogsCsv()
                },
                palette = palette,
                searchQuery = searchQuery
            )
        }

        SettingsCategory.API_KEYS -> {
            ApiKeysSection(
                openRouterKeyMasked = uiState.openRouterKeyMasked,
                anthropicKeyMasked = uiState.anthropicKeyMasked,
                openAiKeyMasked = uiState.openAiKeyMasked,
                requestsToday = uiState.requestsToday,
                dailyFreeLimit = uiState.dailyFreeLimit,
                onCopyOpenRouterKey = {
                    Haptics.play(view, Haptics.Kind.TAP)
                    onCopyOpenRouterKey()
                },
                onEditOpenRouterKey = {
                    Haptics.play(view, Haptics.Kind.TAP)
                    onEditOpenRouterKey()
                },
                onEditDirectProvider = { provider ->
                    Haptics.play(view, Haptics.Kind.TAP)
                    onEditDirectProvider(provider)
                },
                onRemoveDirectProvider = { provider ->
                    Haptics.play(view, Haptics.Kind.TAP)
                    onRemoveDirectProvider(provider)
                },
                onOpenOpenRouterDashboard = {
                    Haptics.play(view, Haptics.Kind.TAP)
                    onOpenOpenRouterDashboard()
                },
                palette = palette,
                searchQuery = searchQuery
            )
        }

        SettingsCategory.ROUTING_MODELS -> {
            RoutingModelsSection(
                bias = uiState.routingBias,
                stepUpWhenNeeded = uiState.stepUpWhenNeeded,
                allowPaidModels = uiState.allowPaidModels,
                catalogUpdatedText = uiState.modelCatalogUpdatedText,
                isRefreshingModels = uiState.isRefreshingModels,
                hiddenModelCount = uiState.hiddenModelCount,
                onSelectBias = { bias ->
                    Haptics.play(view, Haptics.Kind.SELECT)
                    viewModel.setRoutingBias(bias)
                },
                onToggleStepUp = { enabled ->
                    Haptics.play(view, if (enabled) Haptics.Kind.TOGGLE_ON else Haptics.Kind.TOGGLE_OFF)
                    viewModel.setStepUpWhenNeeded(enabled)
                },
                onToggleAllowPaid = { enabled ->
                    Haptics.play(view, if (enabled) Haptics.Kind.TOGGLE_ON else Haptics.Kind.TOGGLE_OFF)
                    viewModel.setAllowPaidModels(enabled)
                },
                onRefreshModels = {
                    Haptics.play(view, Haptics.Kind.TAP)
                    viewModel.refreshModelCatalog()
                },
                onUnhideAllModels = {
                    Haptics.play(view, Haptics.Kind.TAP)
                    viewModel.unhideAllModels()
                },
                palette = palette,
                searchQuery = searchQuery
            )
        }

        SettingsCategory.CHAT_REASONING -> {
            ChatReasoningSection(
                customInstructions = uiState.customInstructions,
                showReasoning = uiState.showReasoning,
                detectFileRequests = uiState.detectFileRequests,
                onSaveCustomInstructions = { text ->
                    Haptics.play(view, Haptics.Kind.DONE)
                    viewModel.setCustomInstructions(text)
                },
                onToggleShowReasoning = { enabled ->
                    Haptics.play(view, if (enabled) Haptics.Kind.TOGGLE_ON else Haptics.Kind.TOGGLE_OFF)
                    viewModel.setShowReasoning(enabled)
                },
                onToggleDetectFileRequests = { enabled ->
                    Haptics.play(view, if (enabled) Haptics.Kind.TOGGLE_ON else Haptics.Kind.TOGGLE_OFF)
                    viewModel.setDetectFileRequests(enabled)
                },
                palette = palette,
                searchQuery = searchQuery
            )
        }

        SettingsCategory.APPEARANCE_THEME -> {
            AppearanceThemeSection(
                themeMode = uiState.themeMode,
                accentOption = uiState.accentOption,
                onSelectThemeMode = { mode ->
                    Haptics.play(view, Haptics.Kind.SELECT)
                    viewModel.setThemeMode(mode)
                },
                onSelectAccent = { option ->
                    Haptics.play(view, Haptics.Kind.SELECT)
                    viewModel.setAccentOption(option)
                },
                palette = palette,
                searchQuery = searchQuery
            )
        }

        SettingsCategory.SECURITY -> {
            SecuritySection(
                appLockEnabled = uiState.appLockEnabled,
                lockTimeout = uiState.lockTimeout,
                biometricUnlockEnabled = uiState.biometricUnlockEnabled,
                hasMasterPin = uiState.hasMasterPin,
                protectApiKeysWithBiometrics = uiState.protectApiKeysWithBiometrics,
                onToggleAppLock = { enabled ->
                    Haptics.play(view, if (enabled) Haptics.Kind.TOGGLE_ON else Haptics.Kind.TOGGLE_OFF)
                    if (enabled && !uiState.hasMasterPin) {
                        onRequireMasterPinToEnable()
                    } else {
                        viewModel.setAppLockEnabled(enabled)
                    }
                },
                onSelectLockTimeout = { timeout ->
                    Haptics.play(view, Haptics.Kind.SELECT)
                    viewModel.setLockTimeout(timeout)
                },
                onToggleBiometricUnlock = { enabled ->
                    Haptics.play(view, if (enabled) Haptics.Kind.TOGGLE_ON else Haptics.Kind.TOGGLE_OFF)
                    viewModel.setBiometricUnlockEnabled(enabled)
                },
                onChangeMasterPin = {
                    Haptics.play(view, Haptics.Kind.TAP)
                    onChangeMasterPin()
                },
                onToggleProtectApiKeys = { enabled ->
                    Haptics.play(view, if (enabled) Haptics.Kind.TOGGLE_ON else Haptics.Kind.TOGGLE_OFF)
                    viewModel.setProtectApiKeysWithBiometrics(enabled)
                },
                palette = palette,
                hardwareKeystoreActive = uiState.hardwareKeystoreActive,
                hardwareKeystoreDescription = uiState.hardwareKeystoreDescription,
                searchQuery = searchQuery
            )
        }

        SettingsCategory.HAPTICS_FEEDBACK -> {
            HapticsFeedbackSection(
                hapticFeedbackEnabled = uiState.hapticFeedbackEnabled,
                hapticStrength = uiState.hapticStrength,
                typingHapticsEnabled = uiState.typingHapticsEnabled,
                onToggleHapticFeedback = { enabled ->
                    viewModel.setHapticsEnabled(enabled)
                    Haptics.play(view, if (enabled) Haptics.Kind.TOGGLE_ON else Haptics.Kind.TOGGLE_OFF)
                },
                onSelectHapticStrength = { strength ->
                    viewModel.setHapticStrength(strength)
                    Haptics.sample(view, strength)
                },
                onToggleTypingHaptics = { enabled ->
                    viewModel.setTypingHapticsEnabled(enabled)
                    Haptics.play(view, if (enabled) Haptics.Kind.TOGGLE_ON else Haptics.Kind.TOGGLE_OFF)
                },
                palette = palette,
                searchQuery = searchQuery
            )
        }

        SettingsCategory.DATA_PRIVACY -> {
            DataPrivacySection(
                conversationCount = uiState.conversationCount,
                storageSizeLabel = uiState.storageSizeLabel,
                onExportAllChats = {
                    Haptics.play(view, Haptics.Kind.TAP)
                    viewModel.exportAllChatsMarkdown()
                },
                onPruneCache = {
                    Haptics.play(view, Haptics.Kind.TAP)
                    viewModel.pruneCache()
                },
                onRequestDeleteAllChats = {
                    Haptics.play(view, Haptics.Kind.TAP)
                    onRequestDeleteAllChats()
                },
                palette = palette,
                searchQuery = searchQuery
            )
        }

        SettingsCategory.ABOUT_RELAY -> {
            AboutRelaySection(
                versionName = uiState.versionName,
                palette = palette,
                searchQuery = searchQuery
            )
        }
    }
}

private fun openBrowser(context: Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
    }
}
