package app.relay.chat.ui

import app.relay.chat.core.docs.FileBlocks
import app.relay.chat.core.md.Md
import app.relay.chat.core.model.ModelInfo
import app.relay.chat.core.model.RoutePrefs
import app.relay.chat.core.model.Tier
import app.relay.chat.data.Att
import app.relay.chat.data.Chat
import app.relay.chat.data.Msg
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatUiModelTest {

    @Test
    fun messageToUiModelParsesContentAndTelemetry() {
        val msg = Msg().apply {
            id = 42L
            chatId = 100L
            role = Msg.ASSISTANT
            content = "Here is a guide:\n\n```python\nprint('hello')\n```\n\n<file name=\"Report.docx\">\n# Title\n</file>\nDone."
            reasoning = "Let me think about how to structure this guide."
            status = Msg.DONE
            modelId = "anthropic/claude-3.5-sonnet"
            modelLabel = "Claude 3.5 Sonnet"
            tier = "deep"
            route = "{}"
            promptTokens = 120
            completionTokens = 80
            durationMs = 2000L
            cost = 0.005
            created = 1700000000000L
        }

        val ui = msg.toUiModel()

        assertEquals(42L, ui.id)
        assertEquals(100L, ui.chatId)
        assertEquals(Msg.ASSISTANT, ui.role)
        assertEquals("Let me think about how to structure this guide.", ui.reasoning)
        assertEquals(Msg.DONE, ui.status)
        assertEquals(200, ui.tokenCount)
        assertEquals(40.0, ui.tokensPerSec, 0.001)
        assertEquals("Claude 3.5 Sonnet", ui.modelLabel)
        assertEquals("deep", ui.tier)

        // Parsed markdown blocks via Md
        assertFalse(ui.parsedBlocks.isEmpty())

        // Parsed file blocks via FileBlocks
        val fileParts = ui.fileBlocks.filter { it.isFile }
        assertEquals(1, fileParts.size)
        assertEquals("Report.docx", fileParts[0].name)
        assertEquals("docx", fileParts[0].type)

        // Segments
        assertFalse(ui.segments.isEmpty())
        val codeSegment = ui.segments.filterIsInstance<MessageSegment.Code>().firstOrNull()
        assertNotNull(codeSegment)
        assertEquals("python", codeSegment?.lang)
        assertEquals("print('hello')", codeSegment?.code)

        val fileSegment = ui.segments.filterIsInstance<MessageSegment.FileCard>().firstOrNull()
        assertNotNull(fileSegment)
        assertEquals("Report.docx", fileSegment?.fileName)
        assertEquals("docx", fileSegment?.fileType)
    }

    @Test
    fun chatUiStateEmptyHomeAndSessionGroupAccessors() {
        val stateEmpty = ChatUiState(chatId = 0L, messages = emptyList())
        assertTrue(stateEmpty.isEmptyHome)

        val c1 = Chat().apply { id = 1L; title = "Today Chat"; updated = System.currentTimeMillis() }
        val c2 = Chat().apply { id = 2L; title = "Yesterday Chat"; updated = System.currentTimeMillis() - 86_400_000L }
        val c3 = Chat().apply { id = 3L; title = "Older Chat"; updated = System.currentTimeMillis() - 300_000_000L }

        val groups = listOf(
            HistoryGroup("Today", listOf(c1)),
            HistoryGroup("Yesterday", listOf(c2)),
            HistoryGroup("Previous 7 days", listOf(c3))
        )

        val stateWithHistory = ChatUiState(
            chatId = 1L,
            historyGroups = groups,
            messages = listOf(Msg().apply { id = 1L; content = "Hi" }.toUiModel())
        )

        assertFalse(stateWithHistory.isEmptyHome)
        assertEquals(1, stateWithHistory.todaySessions.size)
        assertEquals("Today Chat", stateWithHistory.todaySessions[0].title)
        assertEquals(1, stateWithHistory.yesterdaySessions.size)
        assertEquals("Yesterday Chat", stateWithHistory.yesterdaySessions[0].title)
        assertEquals(1, stateWithHistory.previousSessions.size)
        assertEquals("Older Chat", stateWithHistory.previousSessions[0].title)
    }

    @Test
    fun modelSheetUiStateDefaultsAndFilterEnums() {
        val state = ModelSheetUiState(
            selectedTab = ModelSheetTab.AUTO,
            bias = RoutePrefs.Bias.BALANCED,
            stepUpWhenNeeded = true,
            allowPaidModels = false,
            filter = ModelFilter.ALL
        )

        assertEquals(ModelSheetTab.AUTO, state.selectedTab)
        assertEquals(RoutePrefs.Bias.BALANCED, state.bias)
        assertTrue(state.stepUpWhenNeeded)
        assertFalse(state.allowPaidModels)
        assertEquals(4, ModelFilter.entries.size)
        assertEquals(2, ModelSheetTab.entries.size)
        assertEquals("Auto · Balanced", state.displayRouteName)

        val speedState = state.copy(bias = RoutePrefs.Bias.SPEED)
        assertEquals("Auto · Speed", speedState.displayRouteName)

        val qualityState = state.copy(bias = RoutePrefs.Bias.QUALITY)
        assertEquals("Auto · Quality", qualityState.displayRouteName)

        val json = org.json.JSONObject().apply {
            put("id", "openai/gpt-4o")
            put("name", "GPT-4o")
        }
        val manualState = state.copy(
            selectedTab = ModelSheetTab.MANUAL,
            selectedManualModelId = "openai/gpt-4o",
            allModels = listOf(ModelInfo.fromJson(json))
        )
        assertEquals("GPT-4o", manualState.displayRouteName)
    }

    @Test
    fun chatUiStateDefaultsAndActiveModelLabel() {
        val state = ChatUiState()
        assertEquals("Auto · Balanced", state.activeModelLabel)
        val customLabelState = state.copy(activeModelLabel = "NVIDIA: Nemotron 3 Ultra")
        assertEquals("NVIDIA: Nemotron 3 Ultra", customLabelState.activeModelLabel)
    }

    @Test
    fun defaultStarterCardsAndSkillChipsValidate() {
        assertEquals(3, defaultStarterCards.size)
        assertTrue(defaultStarterCards.any { it.title == "Explain how HTTPS works" })
        assertTrue(defaultStarterCards.any { it.title == "Make a 6-slide deck" })
        assertTrue(defaultStarterCards.any { it.title == "Merge two sorted lists in Python" })

        for (card in defaultStarterCards) {
            assertTrue(card.prompt.isNotEmpty())
            assertTrue(card.description.isNotEmpty())
        }

        assertEquals(3, defaultSkillChips.size)
        assertTrue(defaultSkillChips.any { it.label == "Analyze token metrics" })
        assertTrue(defaultSkillChips.any { it.label == "Optimize code" })
        assertTrue(defaultSkillChips.any { it.label == "Create Word Doc" })

        for (chip in defaultSkillChips) {
            assertTrue(chip.prompt.isNotEmpty())
        }
    }

    @Test
    fun markdownRunAnnotatedStringGeneratesProperStyles() {
        val runs = listOf(
            Md.Run("Bold text", true, false, false, false, null),
            Md.Run(" and ", false, false, false, false, null),
            Md.Run("code", false, false, true, false, null),
            Md.Run("\n", false, false, false, false, null),
            Md.Run("italic link", false, true, false, false, "https://example.com")
        )
        val annotated = app.relay.chat.ui.chat.buildRunAnnotatedString(runs)
        assertEquals("Bold text and code\nitalic link", annotated.text)
        assertFalse(annotated.spanStyles.isEmpty())
    }

    @Test
    fun skillsCatalogAndFileSkillValidation() {
        val allSkills = app.relay.chat.core.chat.Skills.all()
        assertEquals(5, allSkills.size)
        assertTrue(app.relay.chat.core.chat.Skills.isFileSkill("word"))
        assertTrue(app.relay.chat.core.chat.Skills.isFileSkill("slides"))
        assertTrue(app.relay.chat.core.chat.Skills.isFileSkill("pdf"))
        assertTrue(app.relay.chat.core.chat.Skills.isFileSkill("sheets"))
        assertTrue(app.relay.chat.core.chat.Skills.isFileSkill("files"))
        assertFalse(app.relay.chat.core.chat.Skills.isFileSkill("unknown"))
    }

    @Test
    fun formatAgoAndTierOfHelpers() {
        val now = System.currentTimeMillis()
        assertEquals("just now", ChatViewModel.formatAgo(now - 10_000L))
        assertEquals("5 min ago", ChatViewModel.formatAgo(now - 5 * 60_000L))
        assertEquals("2 h ago", ChatViewModel.formatAgo(now - 2 * 3_600_000L))
        assertEquals("3 d ago", ChatViewModel.formatAgo(now - 3 * 86_400_000L))
    }

    @Test
    fun createFileSkillSelectionAllowsUpToTwoSkills() {
        assertEquals(2, ChatViewModel.MAX_ACTIVE_SKILLS)

        var selected = emptySet<String>()
        selected = ChatViewModel.toggleSkillSelection(selected, "word")
        assertEquals(setOf("word"), selected)

        selected = ChatViewModel.toggleSkillSelection(selected, "pdf")
        assertEquals(listOf("word", "pdf"), selected.toList())

        // Selecting a third skill is blocked once 2 are selected
        selected = ChatViewModel.toggleSkillSelection(selected, "slides")
        assertEquals(listOf("word", "pdf"), selected.toList())

        // Deselecting an active skill frees up a slot
        selected = ChatViewModel.toggleSkillSelection(selected, "word")
        assertEquals(listOf("pdf"), selected.toList())

        // Another skill can now be selected up to the cap of 2
        selected = ChatViewModel.setSkillSelection(selected, "sheets", enabled = true)
        assertEquals(listOf("pdf", "sheets"), selected.toList())

        // Enabling a third via setSkillSelection is also blocked
        selected = ChatViewModel.setSkillSelection(selected, "files", enabled = true)
        assertEquals(listOf("pdf", "sheets"), selected.toList())
    }

    @Test
    fun pendingAttachmentCapacityCapsAtFiveTotal() {
        assertEquals(5, ChatViewModel.MAX_PENDING_ATTACHMENTS)
        assertEquals(5, ChatViewModel.remainingAttachmentSlots(0))
        assertEquals(3, ChatViewModel.remainingAttachmentSlots(2))
        assertEquals(1, ChatViewModel.remainingAttachmentSlots(4))
        assertEquals(0, ChatViewModel.remainingAttachmentSlots(5))
        assertEquals(0, ChatViewModel.remainingAttachmentSlots(8))
    }
}

