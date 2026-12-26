package com.asuralabs.pdf;

import android.content.Context;

import com.asuralabs.pdf.core.LetterParser;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;

import java.io.File;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/** Translates German letters on the phone. The language is downloaded once. */
final class Translate {
    /** Languages many people in Germany speak and the phone can translate into. Sinhala is not offered by Google's offline tool. */
    static final String[] TARGETS = {"en", "tr", "uk", "ar", "ru", "hi", "ta", "ur", "bn", "fa", "pl", "ro", "hr", "sq", "bg", "es", "fr", "it", "pt", "vi"};

    private Translate() {}

    static String target(Context c) {
        String t = App.prefs(c).getString("target", "en");
        for (String x : TARGETS) if (x.equals(t)) return t;
        return "en";
    }

    static String name(Context c, String code) {
        Locale l = new Locale(code);
        String own = l.getDisplayLanguage(l), n = l.getDisplayLanguage(Locale.ENGLISH);
        return own.equalsIgnoreCase(n) ? n : own + " (" + n + ")";
    }

    /** Words from letters that the small offline translator gets wrong, replaced by plain ones it knows. */
    private static final String[][] PLAIN = {
        {"Mahngebühr(en)?", "zusätzliche Gebühr"}, {"([Ll]etzte |[Zz]weite |[Dd]ritte )?Mahnung", "$1Zahlungserinnerung"}, {"bis zum (?=\\d)", "spätestens bis zum "},
        {"Bußgeldbescheid", "Bescheid über eine Geldstrafe"}, {"Nebenkostenabrechnung", "Abrechnung der Nebenkosten"}, {"Säumniszuschlag", "Gebühr für verspätete Zahlung"},
        {"Einzugsermächtigung|Lastschriftmandat", "Erlaubnis zum Abbuchen"}, {"Widerspruch einlegen", "schriftlich widersprechen"}, {"Sehr geehrte Damen und Herren", "Guten Tag"}};

    static String plain(String s) {
        for (String[] p : PLAIN) s = s.replaceAll("(?<!\\p{L})(?:" + p[0] + ")", p[1].contains("$1") ? p[1] : java.util.regex.Matcher.quoteReplacement(p[1]));
        return s.replace("spätestens spätestens", "spätestens");
    }

    /** Call in the background. */
    static String letter(Doc d, String target) throws Exception {
        File cache = new File(d.dir, "tr-" + target + ".txt");
        if (cache.exists()) return Img.readText(cache);
        Translator t = Translation.getClient(new TranslatorOptions.Builder().setSourceLanguage(TranslateLanguage.GERMAN).setTargetLanguage(target).build());
        try {
            Tasks.await(t.downloadModelIfNeeded(new DownloadConditions.Builder().build()), 5, TimeUnit.MINUTES);
            StringBuilder sb = new StringBuilder();
            for (String p : LetterParser.paragraphs(d.allRows())) {
                if (sb.length() > 0) sb.append("\n\n");
                sb.append(Tasks.await(t.translate(plain(p)), 60, TimeUnit.SECONDS));
            }
            // Kept only when no page is missing.
            if (d.allRead()) Img.writeText(cache, sb.toString());
            return sb.toString();
        } finally {
            t.close();
        }
    }
}
