package com.asuralabs.pdf;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;

/** Terms, privacy and where official information stands. */
final class Legal {
    static final String SITE = "https://dilanravindu.github.io/paperklar/";
    /** Wording that Google asks apps with its translations to show. */
    private static final String GOOGLE = "THIS SERVICE MAY CONTAIN TRANSLATIONS POWERED BY GOOGLE. GOOGLE DISCLAIMS ALL WARRANTIES RELATED TO THE TRANSLATIONS, EXPRESS OR IMPLIED, "
        + "INCLUDING ANY WARRANTIES OF ACCURACY, RELIABILITY, AND ANY IMPLIED WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT.";
    private static final String[][] OFFICIAL = {
        {"Finanzamt, Steuer", "https://www.bundesfinanzministerium.de"}, {"Arbeitsagentur, Jobcenter", "https://www.arbeitsagentur.de"},
        {"Aufenthalt (BAMF)", "https://www.bamf.de"}, {"Rundfunkbeitrag", "https://www.rundfunkbeitrag.de"}, {"Gesetze", "https://www.gesetze-im-internet.de"}};

    private Legal() {}

    static void web(Base a, String url) {
        try { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (ActivityNotFoundException e) { a.say(R.string.no_app); }
    }

    static void terms(Base a) {
        new AlertDialog.Builder(a).setTitle(R.string.s_terms).setMessage(R.string.terms_text).setPositiveButton(R.string.ok, null)
            .setNeutralButton(R.string.open_web, (d, w) -> web(a, SITE + "terms.html")).show();
    }

    /** People who had the app before there were terms see them one time. */
    static void askOnce(Base a) {
        if (App.prefs(a).getBoolean("terms", false)) return;
        new AlertDialog.Builder(a).setTitle(R.string.s_terms).setMessage(R.string.terms_text).setCancelable(false)
            .setPositiveButton(R.string.accept, (d, w) -> accept(a)).show();
    }

    static void accept(Base a) { App.prefs(a).edit().putBoolean("terms", true).apply(); }

    static void translation(Base a) {
        new AlertDialog.Builder(a).setTitle(R.string.translate_title).setMessage(a.getString(R.string.translate_note) + "\n\n" + GOOGLE)
            .setPositiveButton(R.string.ok, null).setNeutralButton("Google Translate", (d, w) -> web(a, "https://translate.google.com")).show();
    }

    static void sources(Base a) {
        String[] n = new String[OFFICIAL.length];
        for (int i = 0; i < n.length; i++) n[i] = OFFICIAL[i][0] + "\n" + OFFICIAL[i][1].replace("https://www.", "");
        new AlertDialog.Builder(a).setTitle(R.string.s_sources).setItems(n, (d, i) -> web(a, OFFICIAL[i][1])).setPositiveButton(R.string.ok, null).show();
    }
}
