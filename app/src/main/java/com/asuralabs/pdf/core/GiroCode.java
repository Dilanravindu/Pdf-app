package com.asuralabs.pdf.core;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;

/** Text of the QR code that European banking apps read (EPC069-12, "GiroCode"). */
public final class GiroCode {
    private GiroCode() {}

    public static String build(String name, String iban, BigDecimal amount, String purpose) {
        String id = iban.replaceAll("\\s", "");
        if (!Iban.valid(id)) throw new IllegalArgumentException("iban");
        String n = clean(name, 70);
        if (n.isEmpty()) throw new IllegalArgumentException("name");
        BigDecimal a = amount.setScale(2, RoundingMode.HALF_UP);
        if (a.signum() <= 0 || a.compareTo(new BigDecimal("999999999.99")) > 0) throw new IllegalArgumentException("amount");
        String p = clean(purpose, 140);
        String s = join(n, id, a, p);
        while (s.getBytes(StandardCharsets.UTF_8).length > 331 && !p.isEmpty()) {
            p = p.substring(0, p.length() - 1);
            s = join(n, id, a, p);
        }
        return s;
    }

    private static String join(String n, String id, BigDecimal a, String p) {
        return "BCD\n002\n1\nSCT\n\n" + n + "\n" + id + "\nEUR" + a.toPlainString() + "\n\n\n" + p;
    }

    private static String clean(String s, int max) {
        String c = s == null ? "" : s.replaceAll("\\s+", " ").trim();
        return c.length() > max ? c.substring(0, max).trim() : c;
    }
}
