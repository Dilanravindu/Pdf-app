package com.asuralabs.pdf.core;

import java.math.BigDecimal;
import java.time.LocalDate;

/** What the app found in a letter. Every value keeps the characters it came from, so the screen can show them. */
public final class Letter {
    public enum Type {
        COURT_ORDER, COLLECTION, REMINDER, FINE, TAX, UTILITY, BROADCAST, RENT_INCREASE, TERMINATION,
        RESIDENCE, JOBCENTER, HEALTH, UNIVERSITY, PAYSLIP, BANK, INVOICE, APPOINTMENT, CONTRACT, UNKNOWN
    }

    public Type type = Type.UNKNOWN;
    public String typeWord;
    public String sender;
    public BigDecimal amount;
    public int amountStart = -1, amountEnd = -1;
    public LocalDate deadline;
    /** True when the letter gives a period ("innerhalb von 14 Tagen") and the date was worked out. */
    public boolean deadlineEstimated;
    public int deadlineStart = -1, deadlineEnd = -1;
    public LocalDate written;
    public String iban;
    public String reference;
    /** All rows joined with single spaces; the offsets above point into it. */
    public String text = "";
    /** Start of each row in text. */
    public int[] rowStart = new int[0];

    public int rowAt(int offset) {
        int r = -1;
        for (int i = 0; i < rowStart.length && rowStart[i] <= offset; i++) r = i;
        return r;
    }

    /** The sentence around a position, as {start, end}. */
    public int[] sentence(int start, int end) {
        int a = start;
        while (a > 0 && !stop(a - 1) && start - a < 220) a--;
        int b = end;
        while (b < text.length() && b - end < 160) { if (stop(b)) { b++; break; } b++; }
        while (a < start && text.charAt(a) == ' ') a++;
        return new int[]{a, Math.min(b, text.length())};
    }

    private boolean stop(int i) {
        char c = text.charAt(i);
        if (c == '!' || c == '?') return true;
        if (c != '.') return false;
        if (i + 1 < text.length() && text.charAt(i + 1) != ' ') return false;
        if (i > 0 && Character.isDigit(text.charAt(i - 1)))
            return i + 2 < text.length() && !Months.startsWithMonth(text, i + 2) && i > 3 && Character.isDigit(text.charAt(i - 3));
        int w = i;
        while (w > 0 && Character.isLetter(text.charAt(w - 1))) w--;
        return i - w > 3;
    }
}
