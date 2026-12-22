package com.asuralabs.pdf.core;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Private details a person may want to black out before sharing a page. */
public final class Sensitive {
    public enum Kind { IBAN, PHONE, EMAIL, ADDRESS, BIRTH, NUMBER }

    public static final class Hit {
        public final Kind kind;
        public final int page;
        public final float l, t, r, b;
        public final String text;

        Hit(Kind kind, int page, String text, float l, float t, float r, float b) {
            this.kind = kind; this.page = page; this.text = text; this.l = l; this.t = t; this.r = r; this.b = b;
        }
    }

    private static final int F = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
    private static final Pattern EMAIL = Pattern.compile("[\\w.+-]+\\s?@\\s?[\\w-]+(?:\\.[\\w-]+)+");
    private static final Pattern PHONE = Pattern.compile("(?<![\\d.,])(?:\\+\\s?\\d{2}|0\\d{2,4})[ /()-]{0,3}\\d[\\d /-]{5,14}\\d");
    private static final Pattern STREET = Pattern.compile("\\b\\p{Lu}[\\p{L}.-]*(?:straße|strasse|str\\.|weg|platz|allee|gasse|ring|ufer|damm)\\s?\\d{1,4}\\s?[a-z]?\\b|\\b\\p{Lu}[\\p{L}-]+ (?:Straße|Str\\.|Weg|Platz|Allee|Ring)\\s?\\d{1,4}\\s?[a-z]?\\b");
    private static final Pattern CITY = Pattern.compile("(?<![\\d.])\\d{5} \\p{Lu}[\\p{L}-]+(?: \\p{Lu}\\p{L}+)?");
    private static final Pattern BIRTH = Pattern.compile("(?:geb(?:oren)?(?:urtsdatum)?\\.?|Geburtsdatum)\\s?(?:am)?:?\\s?(\\d{1,2}\\.\\s?\\d{1,2}\\.\\s?\\d{2,4})", F);
    private static final Pattern NUMBER = Pattern.compile("(?:Kundennummer|Kunden-?Nr\\.?|Steuernummer|Steuer-?ID|Identifikationsnummer|IdNr\\.?|Versichertennummer|Sozialversicherungsnummer|Vertragsnummer|Personalnummer)\\s?:?\\s?([A-Z0-9][A-Z0-9/ -]{3,24}\\d)", F);

    private Sensitive() {}

    public static List<Hit> find(List<Row> rows) {
        List<Hit> out = new ArrayList<>();
        for (Row r : rows) {
            String t = r.text();
            boolean[] used = new boolean[t.length() + 1];
            Iban.Hit h = Iban.find(t, 0);
            while (h != null) {
                add(out, used, Kind.IBAN, r, h.start, h.end);
                h = Iban.find(t, h.end);
            }
            all(out, used, Kind.EMAIL, r, t, EMAIL, 0);
            all(out, used, Kind.NUMBER, r, t, NUMBER, 1);
            all(out, used, Kind.BIRTH, r, t, BIRTH, 1);
            all(out, used, Kind.PHONE, r, t, PHONE, 0);
            all(out, used, Kind.ADDRESS, r, t, STREET, 0);
            all(out, used, Kind.ADDRESS, r, t, CITY, 0);
        }
        return out;
    }

    private static void all(List<Hit> out, boolean[] used, Kind k, Row r, String t, Pattern p, int g) {
        Matcher m = p.matcher(t);
        while (m.find()) add(out, used, k, r, m.start(g), m.end(g));
    }

    private static void add(List<Hit> out, boolean[] used, Kind k, Row r, int start, int end) {
        for (int i = start; i < end; i++) if (used[i]) return;
        float l = 1, t = 1, rr = 0, b = 0;
        int pos = 0;
        StringBuilder sb = new StringBuilder();
        for (Row.Word w : r.words) {
            int a = pos, z = pos + w.text.length();
            pos = z + 1;
            if (z <= start || a >= end) continue;
            l = Math.min(l, w.l); t = Math.min(t, w.t); rr = Math.max(rr, w.r); b = Math.max(b, w.b);
            if (sb.length() > 0) sb.append(' ');
            sb.append(w.text);
        }
        for (int i = start; i < end; i++) used[i] = true;
        out.add(new Hit(k, r.page, sb.toString(), l, t, rr, b));
    }
}
