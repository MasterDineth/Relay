package app.relay.chat.core.docs;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import org.junit.Test;

/** Writes real documents with the writers and reads them back with OfficeText. */
public class DocsRoundTripTest {

    @Test
    public void docxRoundTrip() throws Exception {
        String md = "# Title\n\nHello **world** with `code`.\n\n- one\n- two\n\n| A | B |\n|---|---|\n| 1 | 2 |\n";
        Docs.Out out = Docs.create("My Doc", "docx", md, new DocStyle(), null);
        assertEquals("My Doc.docx", out.fileName);
        String text = OfficeText.extract(out.bytes, "docx");
        assertTrue(text, text.contains("Title"));
        assertTrue(text, text.contains("Hello world with code."));
        assertTrue(text, text.contains("one"));
        assertTrue(text, text.contains("1 | 2"));
    }

    @Test
    public void pptxRoundTripIncludesNotes() throws Exception {
        String md = "# Deck\nSubtitle\n\n---\n\n## Point\n- a\n- b\n\nNotes: say hello\n";
        Docs.Out out = Docs.create("deck", "pptx", md, new DocStyle(), null);
        assertEquals("2 slides", out.summary);
        String text = OfficeText.extract(out.bytes, "pptx");
        assertTrue(text, text.contains("--- Slide 1 ---"));
        assertTrue(text, text.contains("Deck"));
        assertTrue(text, text.contains("Point"));
        assertTrue(text, text.contains("Notes: say hello"));
    }

    @Test
    public void xlsxRoundTrip() throws Exception {
        String md = "## Sales\n| Item | Qty |\n|---|---:|\n| Pen | 3 |\n| Ink | 1,200 |\n";
        Docs.Out out = Docs.create("sales.xlsx", null, md, new DocStyle(), null);
        assertEquals("1 sheet", out.summary);
        String text = OfficeText.extract(out.bytes, "xlsx");
        assertTrue(text, text.contains("## Sales"));
        assertTrue(text, text.contains("Item | Qty"));
        assertTrue(text, text.contains("Pen | 3"));
        assertTrue(text, text.contains("Ink | 1200"));
    }

    @Test
    public void csvFromMarkdownTable() throws Exception {
        String md = "| a | b |\n|---|---|\n| x,y | \"q\" |\n";
        Docs.Out out = Docs.create("t.csv", null, md, new DocStyle(), null);
        assertEquals("a,b\n\"x,y\",\"\"\"q\"\"\"\n", new String(out.bytes, StandardCharsets.UTF_8));
    }

    @Test
    public void plainTextFilesAreWrittenVerbatim() throws Exception {
        Docs.Out out = Docs.create("notes.py", null, "print('hi')\n", new DocStyle(), null);
        assertEquals("print('hi')\n", new String(out.bytes, StandardCharsets.UTF_8));
        assertEquals("text/plain", out.mime);
    }

    @Test
    public void emptyContentStillProducesValidFiles() throws Exception {
        for (String ext : new String[]{"docx", "pptx", "xlsx"}) {
            Docs.Out out = Docs.create("empty." + ext, null, "", new DocStyle(), null);
            assertTrue(ext, out.bytes.length > 500);
        }
    }

    @Test
    public void nonLatinAndSpecialCharactersAreEscaped() throws Exception {
        String md = "# T & <C>\n\nආයුබෝවන් 你好 \u0001 \"quoted\" & <tag>";
        Docs.Out out = Docs.create("u.docx", null, md, new DocStyle(), null);
        String text = OfficeText.extract(out.bytes, "docx");
        assertTrue(text, text.contains("T & <C>"));
        assertTrue(text, text.contains("ආයුබෝවන් 你好"));
        assertTrue(text, text.contains("\"quoted\" & <tag>"));
    }

    @Test(expected = UnsupportedOperationException.class)
    public void pdfNeedsARenderer() throws Exception {
        Docs.create("x.pdf", null, "hi", new DocStyle(), null);
    }
}
