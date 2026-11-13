package app.relay.chat.core.docs;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;
import org.junit.Test;

public class FileBlocksTest {

    @Test
    public void parsesTextAndClosedFileBlock() {
        String raw = "Here you go.\n<file name=\"Plan.docx\">\n# Plan\n\nBody\n</file>\nDone!";
        List<FileBlocks.Part> parts = FileBlocks.parse(raw);
        assertEquals(3, parts.size());
        assertFalse(parts.get(0).isFile);
        assertEquals("Here you go.\n", parts.get(0).text);
        assertTrue(parts.get(1).isFile);
        assertEquals("Plan.docx", parts.get(1).name);
        assertEquals("docx", parts.get(1).type);
        assertEquals("# Plan\n\nBody", parts.get(1).text);
        assertTrue(parts.get(1).closed);
        assertEquals("\nDone!", parts.get(2).text);
    }

    @Test
    public void unclosedBlockWhileStreaming() {
        List<FileBlocks.Part> parts = FileBlocks.parse("Working on it <file name='deck.pptx'>\n# Title\n---\n## Sli");
        assertEquals(2, parts.size());
        assertTrue(parts.get(1).isFile);
        assertFalse(parts.get(1).closed);
        assertEquals("deck.pptx", parts.get(1).name);
        assertEquals("pptx", parts.get(1).type);
    }

    @Test
    public void partialOpeningTagIsHidden() {
        for (String tail : new String[]{"<", "<f", "<fi", "<fil", "<FILE"}) {
            List<FileBlocks.Part> parts = FileBlocks.parse("Sure! " + tail);
            StringBuilder visible = new StringBuilder();
            for (FileBlocks.Part p : parts) if (!p.isFile) visible.append(p.text);
            assertEquals("tail " + tail, "Sure! ", visible.toString());
        }
    }

    @Test
    public void openingTagStillStreamingShowsNoAttributes() {
        List<FileBlocks.Part> parts = FileBlocks.parse("Okay <file name=\"Rep");
        assertEquals(1, parts.size());
        assertEquals("Okay ", parts.get(0).text);
    }

    @Test
    public void lookalikeTagsAreNotBlocks() {
        assertFalse(FileBlocks.containsBlock("Use <filename> or <files> here"));
        assertTrue(FileBlocks.containsBlock("<file name=\"a.txt\">x</file>"));
    }

    @Test
    public void codeFenceAroundBlockIsRemoved() {
        String raw = "Result:\n```xml\n<file name=\"a.md\">\nhello\n</file>\n```\nEnjoy";
        List<FileBlocks.Part> parts = FileBlocks.parse(raw);
        StringBuilder text = new StringBuilder();
        for (FileBlocks.Part p : parts) if (!p.isFile) text.append(p.text);
        assertEquals("Result:\n\nEnjoy", text.toString());
        assertEquals("hello", parts.get(1).text);
    }

    @Test
    public void closingFenceOfAnEarlierCodeBlockIsKept() {
        String raw = "```java\nint x;\n```\n\n<file name=\"a.txt\">hi</file>\n\nAfter";
        List<FileBlocks.Part> parts = FileBlocks.parse(raw);
        assertEquals("```java\nint x;\n```\n\n", parts.get(0).text);
        assertEquals("hi", parts.get(1).text);
        assertEquals("\n\nAfter", parts.get(2).text);
    }

    @Test
    public void fenceInsideBodyIsUnwrappedOnlyWhenItWrapsEverything() {
        List<FileBlocks.Part> a = FileBlocks.parse("<file name=\"a.md\">\n```markdown\n# Hi\n```\n</file>");
        assertEquals("# Hi", a.get(0).text);
        List<FileBlocks.Part> b = FileBlocks.parse("<file name=\"b.md\">\nIntro\n```python\nx = 1\n```\n</file>");
        assertEquals("Intro\n```python\nx = 1\n```", b.get(0).text);
    }

    @Test
    public void multipleBlocksAndAttributeVariants() {
        String raw = "<file name=\"One.docx\">a</file> and <FILE filename=Two.pdf type=pdf>b</FILE>";
        List<FileBlocks.Part> parts = FileBlocks.parse(raw);
        int files = 0;
        for (FileBlocks.Part p : parts) if (p.isFile) files++;
        assertEquals(2, files);
        assertEquals("One.docx", parts.get(0).name);
        assertEquals("Two.pdf", parts.get(2).name);
    }

    @Test
    public void typeAttributeWithoutNameGetsDefaultName() {
        List<FileBlocks.Part> parts = FileBlocks.parse("<file type=\"powerpoint\">x</file>");
        assertEquals("document.pptx", parts.get(0).name);
    }

    @Test
    public void textOnlyDropsBlocks() {
        assertEquals("Before After", FileBlocks.textOnly("Before <file name=\"x.txt\">secret</file> After").replaceAll("\\s+", " "));
    }

    @Test
    public void nestedCodeFencesInsideDocumentSurvive() {
        String raw = "<file name=\"guide.md\">\n# Guide\n```java\nint a;\n```\nEnd\n</file>";
        assertEquals("# Guide\n```java\nint a;\n```\nEnd", FileBlocks.parse(raw).get(0).text);
    }
}
