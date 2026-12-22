package com.asuralabs.pdf.core;

/** German letters with gaps. They are general forms, not advice about one case. */
public final class Templates {
    public enum Kind { CANCEL, OBJECTION, MORE_TIME, NEW_ADDRESS }

    private Templates() {}

    public static String subject(Kind k, String ref) {
        String r = ref == null || ref.trim().isEmpty() ? "" : ", Nr. " + ref.trim();
        switch (k) {
            case CANCEL: return "Kündigung meines Vertrags" + r;
            case OBJECTION: return "Widerspruch gegen Ihr Schreiben" + r;
            case MORE_TIME: return "Bitte um Zahlungsaufschub" + r;
            default: return "Mitteilung meiner neuen Adresse" + r;
        }
    }

    /** detail: the date of their letter, the wished payment date or the new address, depending on the kind. */
    public static String body(Kind k, String detail) {
        String d = detail == null ? "" : detail.trim();
        String hello = "Sehr geehrte Damen und Herren,\n\n";
        switch (k) {
            case CANCEL:
                return hello + "hiermit kündige ich den oben genannten Vertrag fristgerecht zum "
                    + (d.isEmpty() ? "nächstmöglichen Zeitpunkt" : d + ", hilfsweise zum nächstmöglichen Zeitpunkt") + ".\n\n"
                    + "Bitte bestätigen Sie mir die Kündigung und das Datum, zu dem der Vertrag endet, schriftlich.\n\n"
                    + "Eine erteilte Einzugsermächtigung widerrufe ich zum Ende des Vertrags.";
            case OBJECTION:
                return hello + "gegen Ihr Schreiben" + (d.isEmpty() ? "" : " vom " + d) + " lege ich hiermit Widerspruch ein.\n\n"
                    + "Eine Begründung reiche ich nach.\n\n"
                    + "Bitte bestätigen Sie mir den Eingang dieses Schreibens schriftlich.";
            case MORE_TIME:
                return hello + "leider kann ich den offenen Betrag nicht bis zum genannten Termin bezahlen.\n\n"
                    + (d.isEmpty() ? "Ich bitte Sie um einen späteren Zahlungstermin oder um eine Zahlung in Raten."
                        : "Ich bitte Sie, die Zahlungsfrist bis zum " + d + " zu verlängern.") + "\n\n"
                    + "Bitte teilen Sie mir schriftlich mit, ob Sie damit einverstanden sind.";
            default:
                return hello + "meine Adresse hat sich geändert. Bitte verwenden Sie ab sofort die folgende Anschrift:\n\n"
                    + d + "\n\nBitte bestätigen Sie mir die Änderung schriftlich.";
        }
    }
}
