package com.asuralabs.pdf;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.asuralabs.pdf.core.GiroCode;
import com.asuralabs.pdf.core.Iban;
import com.asuralabs.pdf.core.Letter;
import com.asuralabs.pdf.core.LetterParser;
import com.asuralabs.pdf.core.PdfWriter;
import com.asuralabs.pdf.core.Row;
import com.asuralabs.pdf.core.Sensitive;

import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CoreTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 22);

    private static Letter read(String... lines) {
        List<Row> rows = new ArrayList<>();
        for (String l : lines) rows.add(new Row(0, l));
        return LetterParser.parse(rows, TODAY);
    }

    private static void check(Letter l, Letter.Type type, String amount, String deadline) {
        assertEquals(type, l.type);
        assertEquals(amount, l.amount == null ? null : l.amount.toPlainString());
        assertEquals(deadline, l.deadline == null ? null : l.deadline.toString());
    }

    @Test public void reminder() {
        Letter l = read("Muster Energie GmbH • Musterstraße 1 • 80331 München", "Herrn Alex Muster", "Musterweg 12", "80000 München",
            "München, 20.12.2026", "Kundennummer: 4711 0815", "Mahnung", "Sehr geehrter Herr Muster,",
            "leider konnten wir noch keinen Zahlungseingang zu unserer Rechnung vom 12.11.2026 feststellen.",
            "Offener Betrag 79,20 €", "Mahngebühr 5,00 €", "Bitte überweisen Sie den Betrag von 84,20 EUR bis",
            "zum 05.01.2027 auf unser Konto DE89 3704 0044 0532 0130 00.", "Mit freundlichen Grüßen");
        check(l, Letter.Type.REMINDER, "84.20", "2027-01-05");
        assertFalse(l.deadlineEstimated);
        assertEquals("Muster Energie GmbH", l.sender);
        assertEquals("DE89370400440532013000", l.iban);
        assertEquals("4711 0815", l.reference);
        assertEquals(LocalDate.of(2026, 12, 20), l.written);
        int[] s = l.sentence(l.amountStart, l.amountEnd);
        assertTrue(l.text.substring(s[0], s[1]).contains("bis zum 05.01.2027"));
        assertEquals(12, l.rowAt(l.deadlineStart));
    }

    @Test public void invoiceTable() {
        Letter l = read("Telefon Beispiel AG", "Rechnung", "Datum: 01.12.2026", "Rechnungsnummer: RE-2026-1187", "Sehr geehrte Frau Beispiel,",
            "Abrechnungszeitraum 01.11.2026 bis 30.11.2026", "Grundpreis 29,99 €", "Netto 33,61 €", "MwSt. 19 % 6,38 €",
            "Rechnungsbetrag 39,99 €", "Fällig am 15.12.2026");
        check(l, Letter.Type.INVOICE, "39.99", "2026-12-15");
        assertEquals("RE-2026-1187", l.reference);
    }

    @Test public void periodIsNotDeadline() {
        Letter l = read("Hausverwaltung Beispiel", "Nebenkostenabrechnung", "Augsburg, den 3. Dezember 2026", "Sehr geehrte Mieter,",
            "für den Zeitraum 01.01.2025 bis 31.12.2025 ergibt sich eine Nachzahlung von 1.284,57 €.",
            "Bitte begleichen Sie den Betrag innerhalb von 30 Tagen.");
        check(l, Letter.Type.UTILITY, "1284.57", "2027-01-02");
        assertTrue(l.deadlineEstimated);
    }

    @Test public void taxWithObjection() {
        Letter l = read("Finanzamt München", "Datum 10.12.2026", "Steuernummer 143/123/45678", "Bescheid für 2025 über Einkommensteuer",
            "Festgesetzt werden 612,00 €", "Bitte zahlen Sie spätestens am 14.01.2027 612,00 €",
            "Sie können innerhalb eines Monats Einspruch einlegen.");
        check(l, Letter.Type.TAX, "612.00", "2027-01-14");
        assertEquals("143/123/45678", l.reference);
    }

    @Test public void fine() {
        Letter l = read("Landeshauptstadt München, Kreisverwaltungsreferat", "15.12.2026", "Verwarnung mit Verwarnungsgeld", "Sehr geehrter Herr Muster,",
            "Ihnen wird eine Ordnungswidrigkeit zur Last gelegt. Verwarnungsgeld 55 Euro.", "Zahlen Sie binnen einer Woche.");
        check(l, Letter.Type.FINE, "55", "2026-12-22");
        assertTrue(l.deadlineEstimated);
    }

    @Test public void monthName() {
        Letter l = read("Hochschule Beispiel", "Rückmeldung zum Sommersemester 2027", "Landshut, 01. Dezember 2026", "Sehr geehrte Studierende,",
            "bitte überweisen Sie den Semesterbeitrag in Höhe von 146,50 Euro bis spätestens 31. Januar 2027.");
        check(l, Letter.Type.UNIVERSITY, "146.50", "2027-01-31");
    }

    @Test public void appointment() {
        Letter l = read("Stadt Landshut", "Ausländerbehörde", "02.12.2026", "Ihre Aufenthaltserlaubnis", "Sehr geehrter Herr Muster,",
            "Ihr Termin ist am Dienstag, den 19.01.2027 um 10:30 Uhr.");
        check(l, Letter.Type.RESIDENCE, null, "2027-01-19");
    }

    @Test public void contractPeriodAndUnknown() {
        Letter l = read("Hallo Alex,", "wir sehen uns am 24.12.2026 bei Oma.", "Der Kuchen kostet nichts.");
        check(l, Letter.Type.UNKNOWN, null, null);
        assertNull(l.iban);
        assertNull(read().amount);
    }

    @Test public void collection() {
        Letter l = read("Beispiel Inkasso GmbH", "Datum: 18.12.2026", "Forderung der Shop GmbH", "Sehr geehrter Herr Muster,",
            "Hauptforderung 120,00 €", "Zinsen 1,12 €", "Inkassogebühr 32,40 €", "Gesamtforderung 153,52 €",
            "Zahlungseingang bis spätestens 02.01.27.");
        check(l, Letter.Type.COLLECTION, "153.52", "2027-01-02");
    }

    @Test public void ibanRepair() {
        assertTrue(Iban.valid("DE89370400440532013000"));
        assertFalse(Iban.valid("DE89370400440532013001"));
        assertEquals("DE89370400440532013000", Iban.find("IBAN: DE89 37O4 0044 0532 0130 00 BIC COBADEFF", 0).iban);
        assertNull(Iban.find("DE89 3704 0044 0532 0130 07", 0));
        assertEquals("DE89 3704 0044 0532 0130 00", Iban.pretty("DE89370400440532013000"));
    }

    @Test public void giro() {
        String s = GiroCode.build("Muster Energie GmbH", "DE89 3704 0044 0532 0130 00", new BigDecimal("84.2"), "4711 0815");
        String[] p = s.split("\n", -1);
        assertEquals(11, p.length);
        assertEquals("BCD", p[0]);
        assertEquals("Muster Energie GmbH", p[5]);
        assertEquals("DE89370400440532013000", p[6]);
        assertEquals("EUR84.20", p[7]);
        assertEquals("4711 0815", p[10]);
    }

    @Test public void sensitive() {
        List<Row> rows = new ArrayList<>();
        rows.add(new Row(0, "IBAN DE89 3704 0044 0532 0130 00"));
        rows.add(new Row(0, "Musterstraße 12a, 80331 München"));
        rows.add(new Row(0, "Tel. 0170 1234567 alex@example.org"));
        rows.add(new Row(0, "Summe 1.284,57 € am 05.01.2027"));
        rows.add(new Row(0, "Geburtsdatum: 01.02.1990 Steuer-ID 12 345 678 901"));
        int[] n = new int[Sensitive.Kind.values().length];
        for (Sensitive.Hit h : Sensitive.find(rows)) n[h.kind.ordinal()]++;
        assertEquals(1, n[Sensitive.Kind.IBAN.ordinal()]);
        assertEquals(2, n[Sensitive.Kind.ADDRESS.ordinal()]);
        assertEquals(1, n[Sensitive.Kind.PHONE.ordinal()]);
        assertEquals(1, n[Sensitive.Kind.EMAIL.ordinal()]);
        assertEquals(1, n[Sensitive.Kind.BIRTH.ordinal()]);
        assertEquals(1, n[Sensitive.Kind.NUMBER.ordinal()]);
    }

    @Test public void rowsAndParagraphs() {
        List<List<Row.Word>> lines = new ArrayList<>();
        lines.add(Collections.singletonList(new Row.Word("84,20", 0.8f, 0.300f, 0.9f, 0.315f)));
        lines.add(Collections.singletonList(new Row.Word("Gesamtbetrag", 0.1f, 0.301f, 0.3f, 0.316f)));
        lines.add(Collections.singletonList(new Row.Word("Danke", 0.1f, 0.5f, 0.2f, 0.515f)));
        List<Row> rows = Row.group(0, lines);
        assertEquals(2, rows.size());
        assertEquals("Gesamtbetrag 84,20", rows.get(0).text());
        assertEquals(2, LetterParser.paragraphs(rows).size());
    }

    @Test public void pdfHasPagesAndOffsets() throws Exception {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        PdfWriter w = new PdfWriter(o);
        w.page(new byte[]{1, 2, 3}, 1000, 1414, false, Collections.singletonList(new Row(0, "Grüße (1)")));
        w.page(new byte[]{1, 2, 3}, 1414, 1000, true, null);
        w.close();
        String s = new String(o.toByteArray(), StandardCharsets.ISO_8859_1);
        assertTrue(s.contains("/Count 2"));
        int xref = Integer.parseInt(s.substring(s.lastIndexOf("startxref\n") + 10, s.lastIndexOf("\n%%EOF")).trim());
        assertTrue(s.startsWith("xref", xref));
        int first = Integer.parseInt(s.substring(s.indexOf("65535 f \n") + 9).substring(0, 10));
        assertTrue(s.startsWith("1 0 obj", first));
    }
}
