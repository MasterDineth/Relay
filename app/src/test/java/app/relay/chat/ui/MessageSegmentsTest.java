package app.relay.chat.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import app.relay.chat.data.Att;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

/** The pure part of the answer renderer: how raw model output is split into text, code and file cards. */
public class MessageSegmentsTest {

    private static List<MessageContentView.Seg> segs(String raw, Att... atts) {
        List<Att> list = new ArrayList<>();
        for (Att a : atts) list.add(a);
        return MessageContentView.segments(raw, list);
    }

    private static Att generated(String name, String path) {
        Att a = new Att();
        a.kind = Att.FILE;
        a.name = name;
        a.path = path;
        return a;
    }

    @Test
    public void textCodeText() {
        List<MessageContentView.Seg> s = segs("Intro\n\n```python\nprint(1)\n```\nOutro");
        assertEquals(3, s.size());
        assertEquals(MessageContentView.MD, s.get(0).type);
        assertEquals("Intro", s.get(0).text);
        assertEquals(MessageContentView.CODE, s.get(1).type);
        assertEquals("python", s.get(1).lang);
        assertEquals("print(1)", s.get(1).text);
        assertTrue(s.get(1).closed);
        assertEquals("Outro", s.get(2).text);
    }

    @Test
    public void unclosedFenceWhileStreamingIsStillCode() {
        List<MessageContentView.Seg> s = segs("Here:\n```js\nlet a = 1;\nlet b");
        assertEquals(2, s.size());
        assertEquals(MessageContentView.CODE, s.get(1).type);
        assertFalse(s.get(1).closed);
        assertEquals("let a = 1;\nlet b", s.get(1).text);
    }

    @Test
    public void fileBlocksBecomeCardsAndNeverLeakTheirContent() {
        String raw = "Sure.\n<file name=\"Plan.docx\">\n# Secret plan\n```\nnot code\n```\n</file>\nDone.";
        List<MessageContentView.Seg> s = segs(raw);
        assertEquals(3, s.size());
        assertEquals(MessageContentView.FILE, s.get(1).type);
        assertEquals("Plan.docx", s.get(1).fileName);
        assertNull("not generated yet: shown as 'writing'", s.get(1).att);
        for (MessageContentView.Seg seg : s) assertFalse(seg.text.contains("Secret"));
    }

    @Test
    public void generatedFilesMapToBlocksInOrder() {
        String raw = "<file name=\"a.docx\">x</file> and <file name=\"b.pdf\">y</file>";
        Att a = generated("a.docx", "/tmp/a.docx");
        Att b = generated("b (2).pdf", "/tmp/b (2).pdf");
        List<MessageContentView.Seg> s = segs(raw, a, b);
        int files = 0;
        for (MessageContentView.Seg seg : s) {
            if (seg.type == MessageContentView.FILE) {
                files++;
                assertNotNull(seg.att);
            }
        }
        assertEquals(2, files);
        assertEquals("a.docx", s.get(0).att.name);
        assertEquals("b (2).pdf", s.get(2).att.name);
    }

    @Test
    public void exportedFilesAreAppendedAfterTheText() {
        Att exported = generated("Chat.pdf", "/tmp/Chat.pdf");
        List<MessageContentView.Seg> s = segs("Just an answer.", exported);
        assertEquals(2, s.size());
        assertEquals(MessageContentView.MD, s.get(0).type);
        assertEquals(MessageContentView.FILE, s.get(1).type);
        assertEquals("Chat.pdf", s.get(1).fileName);
    }

    @Test
    public void partialOpeningTagIsNotShownWhileStreaming() {
        List<MessageContentView.Seg> s = segs("Working on it <fi");
        assertEquals(1, s.size());
        assertEquals("Working on it", s.get(0).text);
    }

    @Test
    public void emptyAnswerHasNoSegments() {
        assertTrue(segs("").isEmpty());
        assertTrue(segs("   \n\n").isEmpty());
    }
}
