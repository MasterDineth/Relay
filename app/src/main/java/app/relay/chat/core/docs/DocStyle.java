package app.relay.chat.core.docs;

/** Look-and-feel knobs shared by the DOCX / PPTX / XLSX / PDF writers. */
public final class DocStyle {
    /** Accent colour as 6-digit hex without '#'. */
    public String accent = "2B59FF";
    public String bodyFont = "Calibri";
    public String headingFont = "Calibri";
    public String monoFont = "Consolas";
    /** false = A4, true = US Letter. */
    public boolean letter = false;
    public String title = "";
    public String author = "Relay";

    public DocStyle() {}

    public DocStyle accent(String hex) {
        this.accent = Xml.hex(hex, this.accent);
        return this;
    }

    public DocStyle title(String t) {
        this.title = t == null ? "" : t;
        return this;
    }

    public DocStyle letter(boolean l) {
        this.letter = l;
        return this;
    }
}
