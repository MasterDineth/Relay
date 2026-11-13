package app.relay.chat.core.md;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;
import org.junit.Test;

public class MdTest {

    /** Compact debug rendering of runs: **bold**, *italic*, `code`, ~~strike~~, [text](url). */
    static String dump(List<Md.Run> runs) {
        StringBuilder sb = new StringBuilder();
        for (Md.Run r : runs) {
            if (r.isBreak()) {
                sb.append("<BR>");
                continue;
            }
            String t = r.text;
            if (r.code) t = "`" + t + "`";
            if (r.strike) t = "~~" + t + "~~";
            if (r.italic) t = "*" + t + "*";
            if (r.bold) t = "**" + t + "**";
            if (r.link != null) t = "[" + t + "](" + r.link + ")";
            sb.append(t);
        }
        return sb.toString();
    }

    static String dump(Md.Block b) {
        if (b instanceof Md.Heading) return "H" + ((Md.Heading) b).level + ":" + dump(((Md.Heading) b).runs);
        if (b instanceof Md.Para) return "P:" + dump(((Md.Para) b).runs);
        if (b instanceof Md.Code) return "CODE[" + ((Md.Code) b).lang + "]:" + ((Md.Code) b).text;
        if (b instanceof Md.Rule) return "HR";
        if (b instanceof Md.Quote) {
            StringBuilder sb = new StringBuilder("Q{");
            for (Md.Block c : ((Md.Quote) b).blocks) sb.append(dump(c)).append(';');
            return sb.append('}').toString();
        }
        if (b instanceof Md.ListBlock) {
            Md.ListBlock l = (Md.ListBlock) b;
            StringBuilder sb = new StringBuilder(l.ordered ? "OL" + l.start + "{" : "UL{");
            for (Md.Item it : l.items) {
                sb.append('(');
                if (it.checked != null) sb.append(it.checked ? "[x]" : "[ ]");
                for (Md.Block c : it.blocks) sb.append(dump(c)).append(';');
                sb.append(')');
            }
            return sb.append('}').toString();
        }
        if (b instanceof Md.Table) {
            Md.Table t = (Md.Table) b;
            StringBuilder sb = new StringBuilder("T{");
            for (List<Md.Run> h : t.header) sb.append(dump(h)).append('|');
            sb.append('/');
            for (java.util.List<java.util.List<Md.Run>> r : t.rows) {
                for (List<Md.Run> c : r) sb.append(dump(c)).append('|');
                sb.append('/');
            }
            sb.append("align=");
            for (int a : t.align) sb.append(a);
            return sb.append('}').toString();
        }
        return "?";
    }

    static String dumpAll(String md) {
        StringBuilder sb = new StringBuilder();
        for (Md.Block b : Md.parse(md)) sb.append(dump(b)).append('\n');
        return sb.toString().trim();
    }

    @Test
    public void headingAndInlineStyles() {
        assertEquals("H1:Title\nP:Hello **bold** and *italic* and `code`.",
                dumpAll("# Title\n\nHello **bold** and *italic* and `code`."));
    }

    @Test
    public void underscoreInsideWordsAndSpacedStarsStayLiteral() {
        assertEquals("P:use snake_case_name and 2 * 3 * 4", dumpAll("use snake_case_name and 2 * 3 * 4"));
    }

    @Test
    public void boldItalicAndStrike() {
        assertEquals("P:**" + "*both*" + "** and ~~gone~~", dumpAll("***both*** and ~~gone~~"));
    }

    @Test
    public void nestedEmphasis() {
        // runs: "bold " (bold), "and italic" (bold+italic), " text" (bold) -> dump concatenates their markers
        assertEquals("P:**bold *****and italic***** text**", dumpAll("**bold *and italic* text**"));
    }

    @Test
    public void links() {
        assertEquals("P:see [**docs**](https://x.io/a_b) now",
                dumpAll("see [**docs**](https://x.io/a_b) now"));
        assertEquals("P:[https://a.io](https://a.io)", dumpAll("<https://a.io>"));
    }

    @Test
    public void bracketsWithoutLinkStayLiteral() {
        assertEquals("P:array[0] and [note]", dumpAll("array[0] and [note]"));
    }

    @Test
    public void unorderedNestedList() {
        assertEquals("UL{(P:a;UL{(P:b;)};)(P:c;)}", dumpAll("- a\n  - b\n- c"));
        assertEquals("UL{(P:a;UL{(P:b;)};)(P:c;)}", dumpAll("- a\n    - b\n- c"));
    }

    @Test
    public void orderedListKeepsStartNumber() {
        assertEquals("OL3{(P:x;)(P:y;)}", dumpAll("3. x\n4. y"));
    }

    @Test
    public void listDirectlyAfterParagraph() {
        assertEquals("P:Steps:\nOL1{(P:one;)(P:two;)}", dumpAll("Steps:\n1. one\n2. two"));
    }

    @Test
    public void taskList() {
        assertEquals("UL{([x]P:done;)([ ]P:todo;)}", dumpAll("- [x] done\n- [ ] todo"));
    }

    @Test
    public void looseListItemsWithBlankLines() {
        assertEquals("UL{(P:a;)(P:b;)}", dumpAll("- a\n\n- b"));
    }

    @Test
    public void tableWithAlignmentAndEscapedPipe() {
        String md = "| Name | Qty | Note |\n|:-----|:---:|-----:|\n| a | 1 | x\\|y |\n| b | 2 | **z** |";
        assertEquals("T{Name|Qty|Note|/a|1|x|y|/b|2|**z**|/align=123}", dumpAll(md));
    }

    @Test
    public void tableWithoutOuterPipes() {
        assertEquals("T{A|B|/1|2|/align=00}", dumpAll("A | B\n--- | ---\n1 | 2"));
    }

    @Test
    public void pipeInParagraphIsNotATable() {
        assertEquals("P:this | that\nHR", dumpAll("this | that\n\n---"));
    }

    @Test
    public void fencedCodeKeepsContentAndLang() {
        assertEquals("CODE[java]:int x = 1;\n\nint y = *2;", dumpAll("```java\nint x = 1;\n\nint y = *2;\n```"));
    }

    @Test
    public void unclosedFenceRunsToEnd() {
        assertEquals("CODE[]:a\nb", dumpAll("```\na\nb"));
    }

    @Test
    public void blockQuote() {
        assertEquals("Q{P:wise words;}", dumpAll("> wise words"));
        assertEquals("Q{P:line one line two;}", dumpAll("> line one\n> line two"));
    }

    @Test
    public void hardBreakAndHtmlBreak() {
        assertEquals("P:a<BR>b", dumpAll("a  \nb"));
        assertEquals("P:a<BR>b", dumpAll("a<br>b"));
        assertEquals("P:a<BR>b", dumpAll("a\\\nb"));
    }

    @Test
    public void softBreakBecomesSpace() {
        assertEquals("P:one two", dumpAll("one\ntwo"));
    }

    @Test
    public void escapesAndEntities() {
        assertEquals("P:*not italic* & <tag>", dumpAll("\\*not italic\\* &amp; &lt;tag&gt;"));
    }

    @Test
    public void genericTypesInProseSurvive() {
        assertEquals("P:use List<String> here", dumpAll("use List<String> here"));
    }

    @Test
    public void headingClosingHashesStripped() {
        assertEquals("H2:Section", dumpAll("## Section ##"));
    }

    @Test
    public void hashtagIsNotAHeading() {
        assertEquals("P:#hashtag", dumpAll("#hashtag"));
    }

    @Test
    public void ruleVariants() {
        assertEquals("HR\nHR\nHR", dumpAll("---\n***\n___"));
    }

    @Test
    public void emptyAndNull() {
        assertTrue(Md.parse("").isEmpty());
        assertTrue(Md.parse(null).isEmpty());
        assertFalse(Md.parseInline("x").isEmpty());
    }

    @Test
    public void codeSpanWithBackticksInside() {
        assertEquals("P:`a`b`", dumpAll("``a`b``"));
    }

    @Test
    public void nonLatinTextSurvives() {
        assertEquals("P:ආයුබෝවන් **世界**", dumpAll("ආයුබෝවන් **世界**"));
    }
}
