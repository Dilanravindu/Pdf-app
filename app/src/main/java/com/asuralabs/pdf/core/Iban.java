package com.asuralabs.pdf.core;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Finds IBANs in scanned text. The two check digits catch almost every misread character. */
public final class Iban {
    /** Country code, then blocks; O, I, l, S and B are allowed because scans confuse them with digits. */
    static final Pattern ANY = Pattern.compile("\\b([A-Z]{2})\\s?([0-9OIlSB]{2}(?:\\s?[0-9A-Zl]{2,4}){3,8})");

    private Iban() {}

    public static final class Hit {
        public final String iban;
        public final int start, end;

        Hit(String iban, int start, int end) { this.iban = iban; this.start = start; this.end = end; }
    }

    public static Hit find(String text, int from) {
        Matcher m = ANY.matcher(text);
        int pos = from;
        while (pos <= text.length() && m.find(pos)) {
            String cc = m.group(1);
            String rest = text.substring(m.start(2), m.end(2));
            int want = length(cc) - 2;
            if (want > 0) {
                StringBuilder sb = new StringBuilder();
                int end = -1;
                for (int i = 0; i < rest.length(); i++) {
                    char c = rest.charAt(i);
                    if (Character.isWhitespace(c)) continue;
                    sb.append(c);
                    if (sb.length() == want) { end = m.start(2) + i + 1; break; }
                }
                if (end > 0) {
                    String raw = cc + sb;
                    if (valid(raw)) return new Hit(raw, m.start(), end);
                    if (cc.equals("DE")) {
                        String fixed = cc + digits(sb.toString());
                        if (valid(fixed)) return new Hit(fixed, m.start(), end);
                    }
                }
            }
            pos = m.start() + 1;
        }
        return null;
    }

    private static String digits(String s) {
        return s.replace('O', '0').replace('I', '1').replace('l', '1').replace('S', '5').replace('B', '8');
    }

    public static boolean valid(String iban) {
        String s = iban.replaceAll("\\s", "");
        if (length(s.length() < 2 ? "" : s.substring(0, 2)) != s.length()) return false;
        if (!s.matches("[A-Z]{2}[0-9]{2}[0-9A-Z]+")) return false;
        String r = s.substring(4) + s.substring(0, 4);
        int mod = 0;
        for (int i = 0; i < r.length(); i++) {
            int v = Character.digit(r.charAt(i), 36);
            mod = v > 9 ? (mod * 100 + v) % 97 : (mod * 10 + v) % 97;
        }
        return mod == 1;
    }

    public static String pretty(String iban) {
        return iban.replaceAll("(.{4})(?!$)", "$1 ");
    }

    static int length(String cc) {
        switch (cc) {
            case "DE": return 22;
            case "AT": return 20;
            case "CH": case "LI": return 21;
            case "NL": return 18;
            case "BE": return 16;
            case "LU": return 20;
            case "FR": case "IT": return 27;
            case "ES": case "SE": return 24;
            case "PL": return 28;
            case "IE": return 22;
            case "LT": return 20;
            case "DK": case "FI": return 18;
            default: return -1;
        }
    }
}
