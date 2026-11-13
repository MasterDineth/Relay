package app.relay.chat.core.chat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Built-in skills. A skill is a small instruction pack that is added to the system prompt only when it is needed
 * (keyword detection or a chip the user switched on), so ordinary chats stay lean and cheap.
 */
public final class Skills {
    private Skills() {}

    public static final String WORD = "word";
    public static final String SLIDES = "slides";
    public static final String PDF = "pdf";
    public static final String SHEETS = "sheets";
    public static final String FILES = "files";

    public static final class Skill {
        public final String id;
        public final String name;
        public final String blurb;
        public final String instructions;

        Skill(String id, String name, String blurb, String instructions) {
            this.id = id;
            this.name = name;
            this.blurb = blurb;
            this.instructions = instructions;
        }
    }

    private static final List<Skill> ALL = Arrays.asList(
            new Skill(WORD, "Word", "Create .docx documents",
                    "Word documents (.docx): the content is Markdown. Start with \"# Title\". Use ## and ### headings, short "
                            + "paragraphs, bullet and numbered lists, **bold**, pipe tables, > quotes, --- rules and fenced code. "
                            + "Page numbers are added automatically; do not add a table of contents."),
            new Skill(SLIDES, "Slides", "Create .pptx presentations",
                    "Presentations (.pptx): the content is Markdown. Separate slides with a line containing only ---. "
                            + "Slide 1: \"# Title\" followed by a subtitle line. Every other slide: \"## Slide title\" followed by 3-6 "
                            + "short bullets (max 12 words each), or one pipe table, or a short quote. A slide that has only "
                            + "\"# Heading\" is a section divider. Add speaker notes as a final paragraph starting with \"Notes:\". "
                            + "Aim for 6-12 slides and end with a closing slide."),
            new Skill(PDF, "PDF", "Create .pdf documents",
                    "PDF documents (.pdf): same Markdown rules as Word documents; the file name must end in .pdf."),
            new Skill(SHEETS, "Sheets", "Create .xlsx / .csv spreadsheets",
                    "Spreadsheets (.xlsx): the content is Markdown. Use \"## Sheet name\" for every sheet, each followed by one "
                            + "pipe table whose first row holds the headers. Write numbers plainly (1234.5, 12%, $9.99) so they stay "
                            + "numeric, dates as YYYY-MM-DD, and real formulas starting with = (for example =SUM(B2:B9)). No merged "
                            + "cells. For .csv files use a pipe table or raw CSV."),
            new Skill(FILES, "Files", "Create text, code and data files",
                    "Other files (.md .txt .json .html .py .js .csv ...): put the exact file content inside the block, "
                            + "with the right extension in the name."));

    private static final String PROTOCOL =
            "FILE CREATION: when the user asks for a file, write the complete file inside one block:\n"
                    + "<file name=\"Descriptive Name.ext\">\n...content...\n</file>\n"
                    + "Rules: only create a file when the user clearly wants one; never put the block inside a code fence; one block "
                    + "per file with the whole content inside; write one short sentence before the block and at most three lines "
                    + "after it; never repeat the file content outside the block; no placeholders like [insert here]; never claim "
                    + "a file exists unless you wrote a block.";

    public static List<Skill> all() {
        return ALL;
    }

    public static Skill byId(String id) {
        for (Skill s : ALL) if (s.id.equals(id)) return s;
        return null;
    }

    public static boolean isFileSkill(String id) {
        return byId(id) != null;
    }

    // ------------------------------------------------------------------ detection

    private static final int CI = Pattern.CASE_INSENSITIVE;
    private static final String MAKE = "(create|make|generate|build|prepare|produce|export|save|convert|turn|compile|download|"
            + "give me|send me|put|write|draft|design)";
    private static final Pattern WORD_P = Pattern.compile("\\.docx?\\b|\\bdocx\\b|\\bword (file|doc|document)\\b|\\bmicrosoft word\\b|"
            + "\\bms word\\b|\\b(as|into|to|in) (a |an )?(ms |microsoft )?word (file|doc|document)\\b", CI);
    private static final Pattern PDF_P = Pattern.compile("\\b" + MAKE + "\\b.{0,50}\\bpdf\\b|\\b(as|into|to) (a |an )?pdf\\b|"
            + "\\bpdf (version|file|copy|of)\\b", CI);
    private static final Pattern SLIDES_P = Pattern.compile("\\b" + MAKE + "\\b.{0,50}\\b(power ?point|pptx?|slides?|slide ?deck|"
            + "presentation|deck)\\b|\\b(as|into|to) (a |an )?(power ?point|pptx?|slide ?deck|presentation|slides)\\b", CI);
    private static final Pattern SHEETS_P = Pattern.compile("\\b" + MAKE + "\\b.{0,50}\\b(excel|xlsx?|spreadsheet|csv|work ?sheet)\\b|"
            + "\\b(as|into|to|in) (a |an )?(excel|xlsx?|spreadsheet|csv)\\b", CI);
    private static final Pattern FILES_P = Pattern.compile("\\b(save|export|download)\\b.{0,40}\\b(as|to|into) (a |an )?(file|markdown|"
            + "md|txt|json|html)\\b|\\b(create|make|generate|write)\\b.{0,40}\\b(a |an )?(\\w+ )?file\\b|"
            + "\\b(create|make|generate|write)\\b.{0,40}\\.(py|js|java|kt|html|css|json|md|txt|sql|sh)\\b", CI);

    /** Skill ids the text asks for, in a stable order. */
    public static Set<String> detect(String text) {
        Set<String> ids = new LinkedHashSet<>();
        if (text == null || text.isEmpty()) return ids;
        if (WORD_P.matcher(text).find()) ids.add(WORD);
        if (SLIDES_P.matcher(text).find()) ids.add(SLIDES);
        if (PDF_P.matcher(text).find()) ids.add(PDF);
        if (SHEETS_P.matcher(text).find()) ids.add(SHEETS);
        if (ids.isEmpty() && FILES_P.matcher(text).find()) ids.add(FILES);
        return ids;
    }

    /** The system-prompt section for the given skills (empty when none). */
    public static String systemSection(Collection<String> ids) {
        List<Skill> active = new ArrayList<>();
        for (String id : ids) {
            Skill s = byId(id);
            if (s != null) active.add(s);
        }
        if (active.isEmpty()) return "";
        StringBuilder sb = new StringBuilder(PROTOCOL);
        for (Skill s : active) sb.append("\n\n").append(s.instructions);
        return sb.toString();
    }
}
