package com.asuralabs.pdf.core;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Writes a PDF with one JPEG per page. The JPEG goes in as it is, so files stay small.
 * Recognised words are added as invisible text, so the PDF can be searched and copied from.
 */
public final class PdfWriter {
    private static final Charset ANSI = Charset.forName("windows-1252");
    private final OutputStream out;
    private long pos;
    private final List<Long> offsets = new ArrayList<>();
    private final List<Integer> pages = new ArrayList<>();

    public PdfWriter(OutputStream out) throws IOException {
        this.out = out;
        raw("%PDF-1.4\n%\u00e2\u00e3\u00cf\u00d3\n".getBytes(StandardCharsets.ISO_8859_1));
        for (int i = 0; i < 3; i++) offsets.add(0L);
    }

    /** Page size in points that keeps the picture's shape: A4 width or height, whichever fits. */
    public static float[] fit(int w, int h) {
        float a = 595.28f, b = 841.89f;
        if (w > h) { float t = a; a = b; b = t; }
        float s = Math.min(a / w, b / h);
        return new float[]{w * s, h * s};
    }

    public void page(byte[] jpeg, int w, int h, boolean gray, List<Row> rows) throws IOException {
        float[] size = fit(w, h);
        int img = object("<< /Type /XObject /Subtype /Image /Width " + w + " /Height " + h + " /ColorSpace /"
            + (gray ? "DeviceGray" : "DeviceRGB") + " /BitsPerComponent 8 /Filter /DCTDecode /Length " + jpeg.length + " >>", jpeg);
        java.io.ByteArrayOutputStream c = new java.io.ByteArrayOutputStream();
        c.write(ascii("q " + n(size[0]) + " 0 0 " + n(size[1]) + " 0 0 cm /I Do Q\n"));
        if (rows != null) {
            c.write(ascii("BT 3 Tr\n"));
            for (Row r : rows) for (Row.Word word : r.words) {
                float ww = (word.r - word.l) * size[0], fs = (word.b - word.t) * size[1] * 0.8f;
                if (ww <= 0 || fs <= 0) continue;
                byte[] t = (word.text + " ").getBytes(ANSI);
                float natural = 0.5f * fs * Math.max(1, word.text.length());
                c.write(ascii("/F " + n(fs) + " Tf " + n(ww / natural * 100) + " Tz 1 0 0 1 " + n(word.l * size[0]) + " "
                    + n((1 - word.b) * size[1] + fs * 0.2f) + " Tm ("));
                for (byte x : t) {
                    if (x == '(' || x == ')' || x == '\\') c.write('\\');
                    c.write(x);
                }
                c.write(ascii(") Tj\n"));
            }
            c.write(ascii("ET\n"));
        }
        byte[] cs = c.toByteArray();
        int content = object("<< /Length " + cs.length + " >>", cs);
        pages.add(object("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + n(size[0]) + " " + n(size[1]) + "] /Resources << /XObject << /I "
            + img + " 0 R >> /Font << /F 3 0 R >> >> /Contents " + content + " 0 R >>", null));
    }

    public void close() throws IOException {
        fixed(1, "<< /Type /Catalog /Pages 2 0 R >>");
        StringBuilder kids = new StringBuilder();
        for (int p : pages) kids.append(p).append(" 0 R ");
        fixed(2, "<< /Type /Pages /Count " + pages.size() + " /Kids [" + kids.toString().trim() + "] >>");
        fixed(3, "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>");
        long xref = pos;
        StringBuilder x = new StringBuilder("xref\n0 " + (offsets.size() + 1) + "\n0000000000 65535 f \n");
        for (long o : offsets) x.append(String.format(Locale.US, "%010d 00000 n \n", o));
        x.append("trailer\n<< /Size ").append(offsets.size() + 1).append(" /Root 1 0 R >>\nstartxref\n").append(xref).append("\n%%EOF\n");
        raw(ascii(x.toString()));
        out.flush();
        out.close();
    }

    private void fixed(int id, String dict) throws IOException {
        offsets.set(id - 1, pos);
        raw(ascii(id + " 0 obj\n" + dict + "\nendobj\n"));
    }

    private int object(String dict, byte[] stream) throws IOException {
        offsets.add(pos);
        int id = offsets.size();
        raw(ascii(id + " 0 obj\n" + dict + "\n"));
        if (stream != null) { raw(ascii("stream\n")); raw(stream); raw(ascii("\nendstream\n")); }
        raw(ascii("endobj\n"));
        return id;
    }

    private void raw(byte[] b) throws IOException { out.write(b); pos += b.length; }

    private static byte[] ascii(String s) { return s.getBytes(StandardCharsets.US_ASCII); }

    private static String n(float v) { return String.format(Locale.US, "%.2f", v); }
}
