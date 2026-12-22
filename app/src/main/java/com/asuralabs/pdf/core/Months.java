package com.asuralabs.pdf.core;

import java.util.Locale;

final class Months {
    static final String RE = "(Januar|Jänner|Jan|Februar|Feb|März|Maerz|Mär|Mrz|April|Apr|Mai|Juni|Jun|Juli|Jul|August|Aug|September|Sept|Sep|Oktober|Okt|November|Nov|Dezember|Dez)";
    private static final String[] KEY = {"ja", "f", "m", "ap", "mai", "jun", "jul", "au", "s", "o", "n", "d"};

    private Months() {}

    static int number(String name) {
        String s = name.toLowerCase(Locale.GERMAN);
        if (s.startsWith("mai")) return 5;
        for (int i = 0; i < KEY.length; i++) if (s.startsWith(KEY[i])) return i + 1;
        return 0;
    }

    static boolean startsWithMonth(String t, int at) {
        return at < t.length() && t.substring(at).matches("(?s)" + RE + "\\b.*");
    }
}
