package app.relay.chat.core.route;

import app.relay.chat.core.model.Domain;
import app.relay.chat.core.model.RoutePrefs;
import app.relay.chat.core.model.TaskProfile;
import app.relay.chat.core.model.Tier;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Turns a user message (plus attachments and history size) into a {@link TaskProfile} with tier and reasons. */
public final class TaskProfiler {
    private TaskProfiler() {}

    public static final class Input {
        public String text = "";
        public int imageCount;
        public int docChars;         // extracted attachment text
        public int historyTokens;    // estimated tokens already in the conversation
        public boolean fileSkill;    // document-creation skill active for this turn
        public double prevComplexity; // complexity of the previous user turn (for terse follow-ups)
    }

    private static final int CI = Pattern.CASE_INSENSITIVE;
    private static final Pattern CODE_KW = Pattern.compile("\\b(function|class|method|compile[rd]?|syntax|exception|stack ?trace|"
            + "traceback|segfault|null ?pointer|bug|debug|refactor|algorithm|regex|sql|query|endpoint|json|yaml|docker|"
            + "kubernetes|git|github|npm|pip|gradle|maven|android|kotlin|java|python|javascript|typescript|react|flutter|"
            + "swift|rust|golang|php|html|css|bash|script|unit test|lambda|async|thread|recursion|big[- ]?o|jakarta|"
            + "spring|hibernate|servlet|jpa|database|schema|api|code|program|implement)\\b|c\\+\\+|c#", CI);
    private static final Pattern CODE_SYNTAX = Pattern.compile("[{};]\\s*$|=>|\\)\\s*\\{|\\bdef \\w+\\(|\\bimport \\w+|#include|"
            + "\\bpublic (static|class|void)|\\bfunction\\s*\\w*\\(|\\bconst \\w+ =|\\bSELECT\\b.*\\bFROM\\b", CI);
    private static final Pattern STACK_TRACE = Pattern.compile("\\bat [\\w.$]+\\([\\w.]+:\\d+\\)|Exception in thread|"
            + "Traceback \\(most recent|Caused by:|error:|fatal error", CI);
    private static final Pattern MATH_KW = Pattern.compile("\\b(integral|derivative|derive|differentiate|theorem|prove|proof|"
            + "lemma|equation|solve for|probability|expected value|matrix|eigen\\w*|determinant|polynomial|logarithm|"
            + "trigonometr\\w*|calculus|algebra|combinatori\\w*|permutation|modulo|prime|series|converge\\w*|limit as|"
            + "simplify|factori[sz]e|theorem|induction)\\b|[\u2211\u222B\u221A\u03C0\u2264\u2265\u2260\u00B1\u221E]|\\\\(frac|sum|int)\\b", CI);
    private static final Pattern MATH_EXPR = Pattern.compile("\\d\\s*[-+*/^=]\\s*\\d");
    private static final Pattern REASON_CUES = Pattern.compile("\\b(step[- ]by[- ]step|think (carefully|hard|deeply)|reason(ing)?|"
            + "analy[sz]e|compare|evaluate|trade-?offs?|pros and cons|design|architecture|optimi[sz]e|strategy|plan|"
            + "why (does|do|is|are|would|did)|explain why|critique|debate|philosoph\\w*|research|in[- ]depth|detailed|"
            + "comprehensive|thorough(ly)?|deeply|root cause|diagnose|justify|implications?)\\b", CI);
    private static final Pattern DEEP_REQUEST = Pattern.compile("\\b(think (really )?(hard|deeply|carefully)|take your time|"
            + "maximum effort|be (very )?thorough|reason (it )?out|deep dive)\\b", CI);
    private static final Pattern FAST_REQUEST = Pattern.compile("\\b(quick(ly)?|briefly|in one (word|sentence)|tl;?dr|"
            + "short answer|just (tell|give) me|one[- ]liner)\\b", CI);
    private static final Pattern CASUAL = Pattern.compile("^\\s*(hi|hello|hey|yo|sup|thanks?( you)?|ok(ay)?|cool|nice|great|lol|"
            + "good (morning|evening|night|afternoon)|how are you|what'?s up|who are you|bye|goodbye|please|yes|no|sure)\\b[\\s\\p{Punct}]*",
            CI);
    private static final Pattern SUMMARIZE = Pattern.compile("\\b(summari[sz]e|summary|tl;?dr|key points|main points|recap|abstract)\\b", CI);
    private static final Pattern TRANSLATE = Pattern.compile("\\b(translate|translation|translated)\\b|\\bin (french|spanish|german|"
            + "sinhala|tamil|hindi|japanese|chinese|arabic|korean|italian|portuguese|russian)\\b", CI);
    private static final Pattern WRITING = Pattern.compile("\\b(write|draft|compose|rewrite|rephrase|paraphrase|proofread|essay|"
            + "email|letter|poem|story|blog|article|caption|slogan|cover letter|speech)\\b", CI);
    private static final Pattern SIMPLE_FACT = Pattern.compile("^\\s*(what|who|when|where|which)\\b.{0,60}\\?\\s*$", CI);

    public static TaskProfile profile(Input in, RoutePrefs prefs) {
        TaskProfile p = new TaskProfile();
        String text = in.text == null ? "" : in.text.trim();
        int words = countWords(text);
        p.estimatedTokens = Math.max(1, in.historyTokens + Tokens.estimate(text) + in.docChars / 4 + in.imageCount * 800);
        p.needsVision = in.imageCount > 0;
        p.hasDocuments = in.docChars > 0;
        p.fileSkill = in.fileSkill;
        p.multilingual = nonAsciiRatio(text) > 0.3;

        boolean fence = text.contains("```");
        int codeKw = distinct(CODE_KW, text, 3);
        boolean syntax = CODE_SYNTAX.matcher(text).find();
        boolean stack = STACK_TRACE.matcher(text).find();
        int codeScore = (fence ? 3 : 0) + (syntax ? 2 : 0) + codeKw + (stack ? 2 : 0);
        boolean code = codeScore >= 2;

        int mathKw = distinct(MATH_KW, text, 3);
        boolean mathExpr = MATH_EXPR.matcher(text).find();
        boolean math = mathKw >= 1 || (mathExpr && words < 40 && !code);

        int reasonCues = distinct(REASON_CUES, text, 4);
        boolean casual = CASUAL.matcher(text).find() && words <= 8;
        boolean simpleFact = SIMPLE_FACT.matcher(text).find() && words <= 12 && !code && !math;

        // ---- complexity
        double c = words < 6 ? 0.04 : words < 20 ? 0.12 : words < 60 ? 0.22 : words < 150 ? 0.34 : 0.45;
        if (code) {
            c += 0.22;
            p.reasons.add("Contains code");
        }
        if (stack || (fence && countLines(text) > 25)) c += 0.12;
        if (math) {
            c += 0.28;
            p.reasons.add("Math or logic");
        }
        if (reasonCues > 0) {
            c += Math.min(0.30, 0.10 * reasonCues);
            if (reasonCues >= 2) p.reasons.add("Needs analysis");
        }
        int parts = Math.max(0, countOccurrences(text, '?') - 1) + numberedLines(text);
        if (parts > 0) c += Math.min(0.15, 0.05 * parts);
        if (in.docChars > 0) {
            c += Math.min(0.12, 0.04 + in.docChars / 60000.0);
            p.reasons.add("Reads an attachment");
        }
        if (in.fileSkill) {
            c += 0.10;
            p.reasons.add("Builds a document");
        }
        if (words > 150) p.reasons.add("Long prompt");
        boolean wantsDeep = DEEP_REQUEST.matcher(text).find();
        boolean wantsFast = FAST_REQUEST.matcher(text).find();
        if (casual || simpleFact) {
            c = Math.min(c, 0.10);
            p.reasons.add(casual ? "Casual message" : "Simple question");
        }
        if (wantsFast) c -= 0.12;
        if (wantsDeep) {
            c = Math.max(c, 0.75);
            p.reasons.add("You asked for deep thinking");
        }
        if (words <= 8 && !casual && in.prevComplexity > 0.4) {
            c = Math.max(c, in.prevComplexity * 0.7);
            p.reasons.add("Follow-up to a hard question");
        }
        c = Math.max(0, Math.min(1, c));
        p.complexity = c;

        // ---- domain
        Domain d;
        if (p.needsVision) d = Domain.VISION;
        else if (code) d = Domain.CODE;
        else if (math) d = Domain.MATH;
        else if (in.fileSkill) d = Domain.DOCUMENT;
        else if (TRANSLATE.matcher(text).find()) d = Domain.TRANSLATE;
        else if (SUMMARIZE.matcher(text).find()) d = Domain.SUMMARIZE;
        else if (WRITING.matcher(text).find()) d = Domain.WRITING;
        else if (reasonCues >= 2) d = Domain.ANALYSIS;
        else if (casual) d = Domain.CHAT;
        else d = Domain.GENERAL;
        p.domain = d;
        if (p.needsVision) p.reasons.add(in.imageCount == 1 ? "Photo attached" : "Photos attached");

        // ---- tier
        RoutePrefs.Bias bias = prefs == null ? RoutePrefs.Bias.BALANCED : prefs.bias;
        double fastBelow = bias == RoutePrefs.Bias.SPEED ? 0.35 : bias == RoutePrefs.Bias.QUALITY ? 0.12 : 0.25;
        double deepFrom = bias == RoutePrefs.Bias.SPEED ? 0.75 : bias == RoutePrefs.Bias.QUALITY ? 0.45 : 0.60;
        Tier tier = c < fastBelow ? Tier.FAST : c >= deepFrom ? Tier.DEEP : Tier.BALANCED;
        if (math) {
            if (mathKw >= 1 && c >= 0.40) tier = Tier.DEEP;
            else if (tier == Tier.FAST) tier = Tier.BALANCED;
        }
        if (code && (stack || fence) && tier == Tier.FAST) tier = Tier.BALANCED;
        if (in.fileSkill && tier == Tier.FAST) tier = Tier.BALANCED;
        p.tier = tier;
        if (p.reasons.isEmpty()) p.reasons.add(tier == Tier.FAST ? "Straightforward request" : "General request");
        return p;
    }

    // ------------------------------------------------------------------ helpers

    static int countWords(String s) {
        int words = 0;
        int cjk = 0;
        boolean in = false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= 0x2E80 && ch <= 0xFFEF) {
                cjk++;
                in = false;
            } else if (Character.isWhitespace(ch)) {
                in = false;
            } else if (!in) {
                in = true;
                words++;
            }
        }
        return words + cjk / 2;
    }

    private static int distinct(Pattern p, String text, int cap) {
        Matcher m = p.matcher(text);
        java.util.Set<String> seen = new java.util.HashSet<>();
        while (m.find() && seen.size() < cap) seen.add(m.group().toLowerCase(Locale.ROOT));
        return seen.size();
    }

    private static int countOccurrences(String s, char c) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) if (s.charAt(i) == c) n++;
        return n;
    }

    private static int countLines(String s) {
        return countOccurrences(s, '\n') + 1;
    }

    private static int numberedLines(String s) {
        int n = 0;
        for (String line : s.split("\n")) if (line.matches("^\\s*(\\d+[.)]|[-*\u2022])\\s+.*")) n++;
        return n > 1 ? n : 0;
    }

    private static double nonAsciiRatio(String s) {
        if (s.isEmpty()) return 0;
        int letters = 0;
        int non = 0;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (Character.isLetter(ch)) {
                letters++;
                if (ch > 0x24F) non++;
            }
        }
        return letters == 0 ? 0 : (double) non / letters;
    }
}
