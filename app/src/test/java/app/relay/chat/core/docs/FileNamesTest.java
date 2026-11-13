package app.relay.chat.core.docs;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class FileNamesTest {
    @Test
    public void keepsGoodNames() {
        assertEquals("Q3 Report.docx", FileNames.sanitize("Q3 Report.docx", null));
        assertEquals("data.csv", FileNames.sanitize("data.csv", "csv"));
    }

    @Test
    public void stripsPathsAndBadCharacters() {
        assertEquals("passwd.txt", FileNames.sanitize("../../etc/passwd", null));
        assertEquals("a b c.docx", FileNames.sanitize("a<b>c?.docx", null).replace("  ", " "));
        assertEquals("secret.txt", FileNames.sanitize(".secret", null));
    }

    @Test
    public void unknownExtensionsBecomeTextOrDeclaredType() {
        assertEquals("tool.exe.txt", FileNames.sanitize("tool.exe", null));
        assertEquals("My Title.pptx", FileNames.sanitize("My Title", "powerpoint"));
        assertEquals("v1.2 notes.docx", FileNames.sanitize("v1.2 notes", "word"));
    }

    @Test
    public void emptyNameFallsBack() {
        assertEquals("document.txt", FileNames.sanitize("", null));
        assertEquals("document.xlsx", FileNames.sanitize(null, "excel"));
    }

    @Test
    public void declaredOfficeTypeWins() {
        assertEquals("report.md.docx", FileNames.sanitize("report.md", "docx"));
    }

    @Test
    public void longNamesAreTrimmed() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 200; i++) sb.append('a');
        String out = FileNames.sanitize(sb + ".docx", null);
        assertEquals(80 + 5, out.length());
    }
}
