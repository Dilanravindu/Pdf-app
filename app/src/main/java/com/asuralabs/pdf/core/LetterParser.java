package com.asuralabs.pdf.core;

import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads German letters with plain rules: nothing is sent anywhere, and the same letter always gives the same answer. */
public final class LetterParser {
    private static final int F = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;

    private static final Object[][] TYPES = {
        {Letter.Type.COURT_ORDER, "Vollstreckungsbescheid|Mahnbescheid|Vollstreckungsankündigung|Pfändungs\\p{L}*", 14},
        {Letter.Type.COLLECTION, "Inkasso\\p{L}*", 11},
        {Letter.Type.REMINDER, "(?:Letzte |Zweite |Dritte |[123]\\. )?Mahnung|Zahlungserinnerung|Zahlungsrückstand", 9},
        {Letter.Type.FINE, "Bußgeld\\p{L}*|Verwarnungsgeld|Ordnungswidrigkeit|Verwarnung mit", 10},
        {Letter.Type.BROADCAST, "Rundfunkbeitr\\p{L}*|Beitragsservice", 10},
        {Letter.Type.TAX, "Einkommensteuer\\p{L}*|Steuerbescheid|Finanzamt|Steuererklärung|Umsatzsteuer-Vor\\p{L}*", 8},
        {Letter.Type.UTILITY, "Nebenkostenabrechnung|Betriebskostenabrechnung|Heizkostenabrechnung|Jahresabrechnung|Stromrechnung|Gasrechnung|Abschlag(?:s\\p{L}*)?", 8},
        {Letter.Type.RENT_INCREASE, "Mieterhöhung\\p{L}*", 11},
        {Letter.Type.TERMINATION, "(?:Kündigungsbestätigung|Kündigung)", 7},
        {Letter.Type.RESIDENCE, "Ausländerbehörde|Aufenthaltserlaubnis|Aufenthaltstitel|Niederlassungserlaubnis|Fiktionsbescheinigung", 9},
        {Letter.Type.JOBCENTER, "Jobcenter|Agentur für Arbeit|Arbeitslosengeld|Bürgergeld", 9},
        {Letter.Type.HEALTH, "Krankenkasse|Krankenversicherung|Gesundheitskarte|Versichertennummer|Krankenversichertennummer", 6},
        {Letter.Type.UNIVERSITY, "Semesterbeitrag|Rückmeldung|Immatrikulation\\p{L}*|Exmatrikulation\\p{L}*|Studierendensekretariat", 8},
        {Letter.Type.PAYSLIP, "Entgeltabrechnung|Gehaltsabrechnung|Lohnabrechnung|Verdienstabrechnung|Lohnsteuerbescheinigung|Entgeltnachweis", 11},
        {Letter.Type.BANK, "Kontoauszug|Rechnungsabschluss|Girokonto|Kreditkartenabrechnung", 7},
        {Letter.Type.INVOICE, "Rechnung|Rechnungsnummer|Rechnungsbetrag", 5},
        {Letter.Type.APPOINTMENT, "Terminbestätigung|Terminvereinbarung|Vorladung|Einladung|Ihr Termin", 7},
        {Letter.Type.CONTRACT, "Mietvertrag|Arbeitsvertrag|Kaufvertrag|Vertragsbestätigung", 6},
    };

    private static final String DATE = "(?:(\\d{1,2})\\s?[.,]\\s?(\\d{1,2})\\s?[.,]\\s?(20\\d{2}|\\d{2})(?!\\d)|(\\d{1,2})\\.?\\s?" + Months.RE + "\\.?\\s?(20\\d{2})?)";
    private static final Pattern DATES = Pattern.compile("(?<![\\d.])" + DATE, F);
    private static final String NUM = "\\d{1,3}(?:[. ]\\d{3})+,\\d{2}|\\d+,\\d{2}|\\d{1,3}(?:\\.\\d{3})+|\\d+(?:\\.\\d{2})?";
    private static final Pattern MONEY = Pattern.compile("(?:(?:€|EUR|Euro)\\s?(" + NUM + ")(?![\\d,])|(?<![\\d.,])(" + NUM + ")(?:,-+)?\\s?(?:€|EUR\\b|Euro\\b))", F);
    private static final Pattern PERIOD = Pattern.compile(
        "(?:innerhalb|binnen|in den nächsten)(?: von)? (\\d{1,3}|ein(?:er|es|em)?|zwei|zweier|drei|vier|sechs|sieben|zehn|vierzehn) (Tag|Woche|Monat|Werktag|Kalendertag)", F);
    private static final Pattern SENDER = Pattern.compile(
        "GmbH|\\bAG\\b|\\bKG\\b|\\bSE\\b|\\be\\. ?V\\.|Finanzamt|Stadtwerke|Landratsamt|Jobcenter|Agentur für Arbeit|Krankenkasse|\\bAOK\\b|Universität|Hochschule|Versicherung|Landeshauptstadt|Stadt |Gemeinde |Behörde|behörde|Amtsgericht|Sparkasse|Bank\\b|Beitragsservice|Studierendenwerk|Studentenwerk|Hausverwaltung|Inkasso");
    private static final Pattern REF = Pattern.compile(
        "(?:Verwendungszweck|Kassenzeichen|Aktenzeichen|Rechnungsnummer|Rechnungs-?Nr\\.?|Beitragsnummer|Vertragsnummer|Kundennummer|Kunden-?Nr\\.?|Steuernummer|Vorgangsnummer)\\s?:?\\s?([A-Z0-9][A-Z0-9/.\\- ]{2,28}[A-Z0-9])");

    private LetterParser() {}

    public static Letter parse(List<Row> rows, LocalDate today) {
        Letter l = new Letter();
        StringBuilder sb = new StringBuilder();
        l.rowStart = new int[rows.size()];
        for (int i = 0; i < rows.size(); i++) {
            if (sb.length() > 0) sb.append(' ');
            l.rowStart[i] = sb.length();
            sb.append(rows.get(i).text());
        }
        l.text = sb.toString();
        type(l);
        sender(l, rows);
        l.written = written(l, today);
        deadline(l, today);
        amount(l);
        Iban.Hit h = Iban.find(l.text, 0);
        if (h != null) l.iban = h.iban;
        Matcher m = REF.matcher(l.text);
        if (m.find()) l.reference = trimRef(m.group(1));
        return l;
    }

    private static String trimRef(String s) {
        StringBuilder out = new StringBuilder();
        for (String p : s.trim().split(" ")) {
            if (!p.matches(".*\\d.*")) break;
            if (out.length() > 0) out.append(' ');
            out.append(p);
        }
        return out.length() == 0 ? null : out.toString();
    }

    private static void type(Letter l) {
        int best = 0;
        for (Object[] t : TYPES) {
            Matcher m = Pattern.compile("(?<!\\p{L})(?:" + t[1] + ")(?!\\p{L})", F).matcher(l.text);
            int score = 0, n = 0;
            String word = null;
            while (m.find() && n < 3) {
                if (t[0] == Letter.Type.INVOICE && before(l.text, m.start(), 9).matches("(?is).*\\b(in|auf|unsere)\\s")) continue;
                int w = (Integer) t[2];
                int at = m.start();
                if (n == 0) { score += w; word = m.group(); } else score += 1;
                // The subject stands between the address and the greeting.
                int greet = l.text.indexOf("Sehr geehrte");
                if (n == 0 && greet > 0 && at < greet && at > greet - 160) score += 6;
                n++;
            }
            if (score > best) { best = score; l.type = (Letter.Type) t[0]; l.typeWord = word; }
        }
    }

    private static void sender(Letter l, List<Row> rows) {
        for (int i = 0; i < Math.min(14, rows.size()); i++) {
            String t = rows.get(i).text();
            if (t.startsWith("Sehr geehrte")) return;
            if (!SENDER.matcher(t).find()) continue;
            for (String part : t.split("\\s*[|•·*]\\s*|\\s[-–]\\s|,\\s")) {
                if (SENDER.matcher(part).find()) {
                    String s = part.trim();
                    l.sender = s.length() > 60 ? s.substring(0, 60).trim() : s;
                    return;
                }
            }
        }
    }

    private static LocalDate written(Letter l, LocalDate today) {
        Matcher m = DATES.matcher(l.text);
        int greet = l.text.indexOf("Sehr geehrte");
        LocalDate first = null;
        while (m.find()) {
            if (greet > 0 && m.start() > greet) break;
            LocalDate d = date(m, today);
            if (d == null || d.isAfter(today.plusDays(3)) || d.isBefore(today.minusYears(3))) continue;
            String pre = before(l.text, m.start(), 22).toLowerCase(Locale.GERMAN);
            if (pre.matches("(?s).*(geb|vom|bis).{0,6}")) continue;
            if (pre.matches("(?s).*(datum|, den|, )[: ]*")) return d;
            if (first == null) first = d;
        }
        return first;
    }

    private static void deadline(Letter l, LocalDate today) {
        LocalDate base = l.written != null ? l.written : today;
        Matcher m = DATES.matcher(l.text);
        int best = 0;
        while (m.find()) {
            LocalDate d = date(m, base);
            if (d == null || d.isBefore(base) || d.isAfter(base.plusYears(2))) continue;
            String pre = before(l.text, m.start(), 70).toLowerCase(Locale.GERMAN);
            String post = l.text.substring(m.end(), Math.min(l.text.length(), m.end() + 45)).toLowerCase(Locale.GERMAN);
            int s = 0;
            if (pre.matches("(?s).*(spätestens|bis)( zum| am| spätestens| spätestens zum| spätestens am| einschließlich)?[: ]*")) s += 6;
            else if (pre.matches("(?s).*(fällig|fälligkeit|zahlungsziel|frist|zahlbar|zahlungsfrist)\\p{L}*( am| zum| bis| bis zum| ist der)?[: ]*")) s += 6;
            else if (pre.matches("(?s).*(termin|vorladung)\\p{L}*[^.]{0,25}(am|:)\\s*(montag|dienstag|mittwoch|donnerstag|freitag|samstag)?,?( den)?\\s*")) s += 4;
            else if (pre.matches("(?s).*\\bzum\\s*") && post.matches("(?s)\\s?(fällig|zu zahlen|ein).*")) s += 5;
            // "01.01.2026 bis 31.12.2026" is a period of time, not a deadline.
            if (pre.matches("(?s).*(\\d{2,4}|" + Months.RE.toLowerCase(Locale.GERMAN) + "\\.?)\\s*(bis|-|–)( zum)?\\s*")) s = 0;
            if (s == 0) continue;
            if (pre.matches("(?s).*(überweis|zahl|begleich|betrag|einreich|antwort|widerspruch|einspruch|melden|vorleg|senden|rückmeld).*")
                || post.matches("(?s).*(überweis|zahl|begleich|einreich|antwort|melden|vorleg|senden|fällig).*")) s += 3;
            if (s > best) {
                best = s;
                l.deadline = d; l.deadlineEstimated = false;
                l.deadlineStart = m.start(); l.deadlineEnd = m.end();
            }
        }
        if (l.deadline != null) return;
        Matcher p = PERIOD.matcher(l.text);
        int objection = -1;
        while (p.find()) {
            String near = (before(l.text, p.start(), 130) + l.text.substring(p.end(), Math.min(l.text.length(), p.end() + 90))).toLowerCase(Locale.GERMAN);
            boolean obj = near.contains("widerspruch") || near.contains("einspruch");
            if (obj && objection >= 0) continue;
            LocalDate d = plus(base, p.group(1), p.group(2));
            if (d == null) continue;
            l.deadline = d; l.deadlineEstimated = true;
            l.deadlineStart = p.start(); l.deadlineEnd = p.end();
            if (!obj) return;
            objection = p.start();
        }
    }

    private static LocalDate plus(LocalDate base, String n, String unit) {
        int k;
        String s = n.toLowerCase(Locale.GERMAN);
        if (s.matches("\\d+")) k = Integer.parseInt(s);
        else if (s.startsWith("ein")) k = 1;
        else if (s.startsWith("zwei")) k = 2;
        else if (s.equals("drei")) k = 3;
        else if (s.equals("vier")) k = 4;
        else if (s.equals("sechs")) k = 6;
        else if (s.equals("sieben")) k = 7;
        else if (s.equals("zehn")) k = 10;
        else k = 14;
        String u = unit.toLowerCase(Locale.GERMAN);
        if (u.equals("woche")) return base.plusWeeks(k);
        if (u.equals("monat")) return base.plusMonths(k);
        return k > 370 ? null : base.plusDays(k);
    }

    private static void amount(Letter l) {
        Matcher m = MONEY.matcher(l.text);
        int best = Integer.MIN_VALUE;
        while (m.find()) {
            BigDecimal v = number(m.group(1) != null ? m.group(1) : m.group(2));
            if (v == null || v.signum() == 0) continue;
            String pre = before(l.text, m.start(), 60).toLowerCase(Locale.GERMAN);
            String near = before(pre, pre.length(), 26);
            int s = 0;
            if (pre.matches("(?s).*(gesamtbetrag|gesamtsumme|rechnungsbetrag|endbetrag|zahlbetrag|zu zahlen|zahlungsbetrag|offene[rn]? betrag|gesamtforderung|nachzahlung|forderung|bruttobetrag|auszahlungsbetrag|semesterbeitrag|noch offen).{0,28}")) s += 6;
            if (pre.matches("(?s).*(überweis|begleich|zahlen sie|betrag von|betrag in höhe von).*")) s += 7;
            else if (near.contains("summe")) s += 4;
            if (near.matches("(?s).*(mahngebühr|gebühr|guthaben|mwst|umsatzsteuer|netto|abschlag|zinsen|porto|versand|rabatt|einzelpreis|grundpreis|pro monat|monatlich).*")) s -= 5;
            if (l.deadlineStart >= 0 && !l.deadlineEstimated && Math.abs(l.deadlineStart - m.start()) < 45) s += 3;
            if (s > best || (s == best && v.compareTo(l.amount) > 0)) {
                best = s;
                l.amount = v; l.amountStart = m.start(); l.amountEnd = m.end();
            }
        }
    }

    static BigDecimal number(String s) {
        String t = s.replace(" ", "");
        if (t.contains(",")) t = t.replace(".", "").replace(',', '.');
        else if (t.matches("\\d{1,3}(\\.\\d{3})+")) t = t.replace(".", "");
        try { return new BigDecimal(t); } catch (NumberFormatException e) { return null; }
    }

    static LocalDate date(Matcher m, LocalDate base) {
        try {
            if (m.group(1) != null) {
                int y = Integer.parseInt(m.group(3));
                return LocalDate.of(y < 100 ? 2000 + y : y, Integer.parseInt(m.group(2)), Integer.parseInt(m.group(1)));
            }
            int day = Integer.parseInt(m.group(4)), mon = Months.number(m.group(5));
            if (m.group(6) != null) return LocalDate.of(Integer.parseInt(m.group(6)), mon, day);
            LocalDate d = LocalDate.of(base.getYear(), mon, day);
            return d.isBefore(base) ? d.plusYears(1) : d;
        } catch (DateTimeException e) {
            return null;
        }
    }

    private static String before(String t, int at, int n) {
        return t.substring(Math.max(0, at - n), at);
    }

    /** Rows joined into paragraphs, for the translator. A new one starts at a gap, a new page or a greeting. */
    public static List<String> paragraphs(List<Row> rows) {
        List<String> out = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        Row last = null;
        for (Row r : rows) {
            String t = r.text().trim();
            if (t.isEmpty()) continue;
            boolean cut = false;
            if (last != null) {
                float h = Math.max(0.004f, last.bottom() - last.top());
                cut = last.page != r.page || r.top() - last.bottom() > h * 0.9f
                    || t.startsWith("Sehr geehrte") || t.startsWith("Mit freundlichen") || sb.length() > 900;
            }
            if (cut) { out.add(sb.toString()); sb.setLength(0); }
            if (sb.length() > 1 && sb.charAt(sb.length() - 1) == '-' && Character.isLetter(sb.charAt(sb.length() - 2)) && Character.isLowerCase(t.charAt(0)))
                sb.setLength(sb.length() - 1);
            else if (sb.length() > 0) sb.append(' ');
            sb.append(t);
            last = r;
        }
        if (sb.length() > 0) out.add(sb.toString());
        return out;
    }
}
