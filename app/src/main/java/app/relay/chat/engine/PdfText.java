package app.relay.chat.engine;

import android.content.Context;
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.text.PDFTextStripper;
import java.io.File;
import java.io.IOException;

/** On-device PDF text extraction (PDFBox), so reading a PDF never costs an API call or a paid OCR plugin. */
final class PdfText {
    private PdfText() {}

    static final class Result {
        final String text;
        final int pages;

        Result(String text, int pages) {
            this.text = text;
            this.pages = pages;
        }
    }

    private static boolean inited;

    static synchronized void init(Context c) {
        if (inited) return;
        PDFBoxResourceLoader.init(c.getApplicationContext());
        inited = true;
    }

    static Result extract(Context c, File file, int maxPages) throws IOException {
        init(c);
        PDDocument doc = PDDocument.load(file);
        try {
            if (doc.isEncrypted()) {
                try {
                    doc.setAllSecurityToBeRemoved(true);
                } catch (RuntimeException e) {
                    throw new IOException("This PDF is password protected.");
                }
            }
            int pages = doc.getNumberOfPages();
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            stripper.setStartPage(1);
            stripper.setEndPage(Math.max(1, Math.min(pages, maxPages)));
            return new Result(stripper.getText(doc), pages);
        } finally {
            doc.close();
        }
    }
}
