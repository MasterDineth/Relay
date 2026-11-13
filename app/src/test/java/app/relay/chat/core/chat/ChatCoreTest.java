package app.relay.chat.core.chat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import app.relay.chat.core.model.Tier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

public class ChatCoreTest {

    @Test
    public void skillDetectionFollowsIntentNotJustKeywords() {
        assertTrue(Skills.detect("Make a PowerPoint about solar energy").contains(Skills.SLIDES));
        assertTrue(Skills.detect("create a 6 slide deck on onboarding").contains(Skills.SLIDES));
        assertTrue(Skills.detect("Turn this into a pdf please").contains(Skills.PDF));
        assertTrue(Skills.detect("export it as a Word document").contains(Skills.WORD));
        assertTrue(Skills.detect("save the notes as report.docx").contains(Skills.WORD));
        assertTrue(Skills.detect("generate an excel spreadsheet of monthly costs").contains(Skills.SHEETS));
        assertTrue(Skills.detect("put this table into a csv").contains(Skills.SHEETS));
        assertTrue(Skills.detect("write a python file that sorts numbers").contains(Skills.FILES));
        // reading or discussing existing files must not switch creation on
        assertTrue(Skills.detect("summarize this pdf").isEmpty());
        assertTrue(Skills.detect("what does slide 3 say?").isEmpty());
        assertTrue(Skills.detect("hello there").isEmpty());
        assertTrue(Skills.detect("one word answer please").isEmpty());
    }

    @Test
    public void systemSectionContainsProtocolOnlyWhenNeeded() {
        assertEquals("", Skills.systemSection(new ArrayList<String>()));
        String s = Skills.systemSection(Arrays.asList(Skills.SLIDES));
        assertTrue(s.contains("<file name="));
        assertTrue(s.contains("Presentations (.pptx)"));
        assertFalse(s.contains("Spreadsheets (.xlsx)"));
    }

    @Test
    public void systemPromptIncludesEscalationRuleBelowDeepOnly() {
        String fast = PromptBuilder.system("", new ArrayList<String>(), true, Tier.FAST, "2026-10-23");
        assertTrue(fast.contains("[[ESCALATE]]"));
        assertTrue(fast.contains("2026-10-23"));
        String deep = PromptBuilder.system("", new ArrayList<String>(), true, Tier.DEEP, "2026-10-23");
        assertFalse(deep.contains("[[ESCALATE]]"));
        String off = PromptBuilder.system("Be brief", new ArrayList<String>(), false, Tier.FAST, null);
        assertFalse(off.contains("[[ESCALATE]]"));
        assertTrue(off.contains("Be brief"));
    }

    @Test
    public void messagesKeepOrderAndTrimOldestFirst() throws Exception {
        List<PromptBuilder.Turn> history = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            history.add(PromptBuilder.Turn.user("question " + i + " " + repeat("x", 400), null));
            history.add(PromptBuilder.Turn.assistant("answer " + i + " " + repeat("y", 400)));
        }
        JSONArray arr = PromptBuilder.messages("sys", history, PromptBuilder.Turn.user("now", null), 1500);
        assertEquals("system", arr.getJSONObject(0).getString("role"));
        JSONObject last = arr.getJSONObject(arr.length() - 1);
        assertEquals("now", last.getString("content"));
        assertTrue(arr.length() < 20);
        assertEquals("user", arr.getJSONObject(1).getString("role"));
        String firstKept = arr.getJSONObject(1).getString("content");
        assertTrue(firstKept, firstKept.startsWith("question "));
        String secondLast = arr.getJSONObject(arr.length() - 2).getString("content");
        assertTrue(secondLast, secondLast.startsWith("answer 19"));
    }

    @Test
    public void imagesGoOnlyIntoTheCurrentTurn() throws Exception {
        List<PromptBuilder.Turn> history = new ArrayList<>();
        history.add(PromptBuilder.Turn.user("look", Arrays.asList("data:image/jpeg;base64,AAA")));
        history.add(PromptBuilder.Turn.assistant("a cat"));
        PromptBuilder.Turn cur = PromptBuilder.Turn.user("and now?", Arrays.asList("data:image/jpeg;base64,BBB"));
        JSONArray arr = PromptBuilder.messages("sys", history, cur, 20000);
        assertTrue(arr.getJSONObject(1).get("content") instanceof String);
        assertTrue(arr.getJSONObject(1).getString("content").contains("photo was attached"));
        JSONArray parts = arr.getJSONObject(3).getJSONArray("content");
        assertEquals("text", parts.getJSONObject(0).getString("type"));
        assertEquals("image_url", parts.getJSONObject(1).getString("type"));
        assertEquals("data:image/jpeg;base64,BBB", parts.getJSONObject(1).getJSONObject("image_url").getString("url"));
    }

    @Test
    public void oldFileContentIsCompactedButRecentStays() throws Exception {
        String doc = "Here.\n<file name=\"Plan.docx\">\n# Plan\nlots of text\n</file>\nDone.";
        List<PromptBuilder.Turn> history = new ArrayList<>();
        history.add(PromptBuilder.Turn.user("make a plan", null));
        history.add(PromptBuilder.Turn.assistant(doc));
        history.add(PromptBuilder.Turn.user("thanks", null));
        history.add(PromptBuilder.Turn.assistant("welcome"));
        history.add(PromptBuilder.Turn.user("ok", null));
        history.add(PromptBuilder.Turn.assistant("sure"));
        JSONArray arr = PromptBuilder.messages("sys", history, PromptBuilder.Turn.user("next", null), 20000);
        String old = arr.getJSONObject(2).getString("content");
        assertTrue(old, old.contains("content omitted"));
        assertFalse(old.contains("lots of text"));
        // when the file turn is one of the two most recent assistant turns it is kept in full
        List<PromptBuilder.Turn> recent = new ArrayList<>();
        recent.add(PromptBuilder.Turn.user("make a plan", null));
        recent.add(PromptBuilder.Turn.assistant(doc));
        JSONArray arr2 = PromptBuilder.messages("sys", recent, PromptBuilder.Turn.user("shorter please", null), 20000);
        assertTrue(arr2.getJSONObject(2).getString("content").contains("lots of text"));
    }

    @Test
    public void historyNeverStartsWithAnAssistantMessage() throws Exception {
        List<PromptBuilder.Turn> history = new ArrayList<>();
        history.add(PromptBuilder.Turn.user(repeat("q", 6000), null));
        history.add(PromptBuilder.Turn.assistant("short answer"));
        JSONArray arr = PromptBuilder.messages("s", history, PromptBuilder.Turn.user("hi", null), 400);
        assertEquals("user", arr.getJSONObject(1).getString("role"));
        assertEquals("hi", arr.getJSONObject(1).getString("content"));
    }

    @Test
    public void titlesAreShortCleanAndLocal() {
        assertEquals("How do I reset my router", TitleMaker.title("How do I reset my router? It keeps dropping.", "New chat"));
        assertEquals("New chat", TitleMaker.title("   ", "New chat"));
        assertEquals("Fix this bug", TitleMaker.title("```java\nint x;\n``` Fix this bug", "New chat"));
        assertEquals("Summarize report", TitleMaker.title("<attachment name=\"a.pdf\">\nlong text\n</attachment>\n\nSummarize report", "New chat"));
        assertTrue(TitleMaker.title("a very long message " + repeat("word ", 30), "New chat").length() <= 45);
    }

    @Test
    public void attachmentBlockIsClearlyDelimited() {
        String b = PromptBuilder.attachmentBlock("my \"file\".txt", "hello", true);
        assertTrue(b.startsWith("<attachment name=\"my 'file'.txt\">"));
        assertTrue(b.contains("truncated"));
        assertTrue(b.trim().endsWith("</attachment>"));
    }

    @Test
    public void speakableTextDropsMarkupAndFiles() {
        String md = "# Plan\n\nHello **world**.\n\n- one\n- two\n\n```java\nint x;\n```\n\n<file name=\"a.docx\">secret</file>\n\n| a | b |\n|---|---|\n| 1 | 2 |";
        String t = PlainText.speakable(md);
        assertTrue(t, t.contains("Plan."));
        assertTrue(t, t.contains("Hello world."));
        assertTrue(t, t.contains("one."));
        assertTrue(t, t.contains("Code block omitted."));
        assertFalse(t, t.contains("secret"));
        assertFalse(t, t.contains("**"));
        assertTrue(t, t.contains("Table: a, b."));
    }

    static String repeat(String s, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append(s);
        return sb.toString();
    }
}
