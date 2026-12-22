package com.asuralabs.pdf;

import android.content.Context;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

final class Dates {
    private Dates() {}

    static String show(Context c, LocalDate d) {
        String l = App.lang(c);
        boolean year = d.getYear() != LocalDate.now().getYear() && Math.abs(ChronoUnit.DAYS.between(LocalDate.now(), d)) > 200;
        return d.format(DateTimeFormatter.ofPattern(l.equals("si") ? (year ? "yyyy MMMM d" : "MMMM d") : (year ? "d MMMM yyyy" : "d MMMM"), new Locale(l)));
    }

    static String left(Context c, LocalDate d) {
        int n = (int) ChronoUnit.DAYS.between(LocalDate.now(), d);
        if (n == 0) return c.getString(R.string.day_today);
        if (n == 1) return c.getString(R.string.day_left_1);
        return n > 0 ? c.getString(R.string.days_left, n) : c.getString(R.string.day_over, -n);
    }

    static String money(BigDecimal v) { return v == null ? "" : "€" + String.format(Locale.US, "%,.2f", v); }

    static String stamp() { return LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")); }
}
