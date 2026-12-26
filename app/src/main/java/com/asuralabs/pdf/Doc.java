package com.asuralabs.pdf;

import com.asuralabs.pdf.core.Letter;
import com.asuralabs.pdf.core.LetterParser;
import com.asuralabs.pdf.core.Row;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One document: a folder with a JPEG per page, the text of each page and, if it was opened as a PDF, that file. */
final class Doc {
    final String id;
    final File dir;
    String name;
    long created;
    /** The name was made by the app, so it may be replaced by a better one after reading. */
    boolean auto;
    /** Short line for lists, such as "Mahnung, €84.20". Null: not worked out yet. */
    String brief;
    /** A last day the person set by hand; it wins over the one that was read. */
    String ownDate;
    /** Page ids in order. Files are <id>.jpg and <id>.json. */
    final List<String> pages = new ArrayList<>();

    Doc(File dir) { this.dir = dir; this.id = dir.getName(); }

    File image(String page) { return new File(dir, page + ".jpg"); }
    File textFile(String page) { return new File(dir, page + ".json"); }
    File original() { return new File(dir, "original.pdf"); }

    static String newPage() { return "p" + UUID.randomUUID().toString().substring(0, 12); }

    LocalDate day() { return Instant.ofEpochMilli(created).atZone(ZoneId.systemDefault()).toLocalDate(); }

    /** Name and text in small letters, kept in memory for the search. */
    private volatile String haystack;

    boolean contains(String q) {
        String h = haystack;
        if (h == null) haystack = h = text().toLowerCase(java.util.Locale.ROOT);
        return name.toLowerCase(java.util.Locale.ROOT).contains(q) || h.contains(q);
    }

    boolean isRead(String page) { return textFile(page).exists(); }

    boolean allRead() {
        for (String p : copy()) if (!isRead(p)) return false;
        return true;
    }

    /** The first pages are read, so the facts of the letter are known. */
    boolean leadRead() {
        List<String> ps = copy();
        for (String p : ps.subList(0, Math.min(Reader.LEAD, ps.size()))) if (!isRead(p)) return false;
        return true;
    }

    synchronized List<String> copy() { return new ArrayList<>(pages); }

    /** The rows of one page; an empty list when the page has not been read yet. */
    List<Row> rows(String page, int index) {
        List<Row> out = new ArrayList<>();
        if (!isRead(page)) return out;
        try {
            JSONArray a = new JSONArray(Img.readText(textFile(page)));
            for (int i = 0; i < a.length(); i++) {
                JSONArray w = a.getJSONArray(i);
                Row r = new Row();
                r.page = index;
                for (int k = 0; k + 4 < w.length(); k += 5)
                    r.words.add(new Row.Word(w.getString(k), f(w, k + 1), f(w, k + 2), f(w, k + 3), f(w, k + 4)));
                if (!r.words.isEmpty()) out.add(r);
            }
        } catch (IOException | JSONException e) {
            textFile(page).delete();
        }
        return out;
    }

    private static float f(JSONArray a, int i) throws JSONException { return (float) a.getDouble(i) / 10000f; }

    void saveRows(String page, List<Row> rows) throws IOException, JSONException {
        haystack = null;
        JSONArray a = new JSONArray();
        for (Row r : rows) {
            JSONArray w = new JSONArray();
            for (Row.Word x : r.words) {
                w.put(x.text);
                w.put(Math.round(x.l * 10000)); w.put(Math.round(x.t * 10000));
                w.put(Math.round(x.r * 10000)); w.put(Math.round(x.b * 10000));
            }
            a.put(w);
        }
        Img.writeText(textFile(page), a.toString());
    }

    List<Row> allRows() {
        List<Row> out = new ArrayList<>();
        List<String> ps = copy();
        for (int i = 0; i < ps.size(); i++) out.addAll(rows(ps.get(i), i));
        return out;
    }

    String text() {
        StringBuilder sb = new StringBuilder();
        for (String p : LetterParser.paragraphs(allRows())) sb.append(p).append("\n\n");
        return sb.toString().trim();
    }

    /** The facts stand on the first pages; long attachments only add wrong dates. */
    List<Row> letterRows() {
        List<Row> rows = new ArrayList<>();
        List<String> ps = copy();
        for (int i = 0; i < Math.min(Reader.FACTS, ps.size()); i++) rows.addAll(rows(ps.get(i), i));
        return rows;
    }

    Letter letter() {
        Letter l = LetterParser.parse(letterRows(), day());
        if (ownDate != null) {
            l.deadline = LocalDate.parse(ownDate);
            l.deadlineEstimated = false;
            l.deadlineStart = l.deadlineEnd = -1;
        }
        return l;
    }

    /** Works out the short line and, for scans, a name people recognise: who wrote and what it is. */
    void describe() {
        Letter l = letter();
        boolean pay;
        switch (l.type) {
            case COURT_ORDER: case COLLECTION: case REMINDER: case FINE: case TAX: case UTILITY: case BROADCAST: case INVOICE: case UNIVERSITY: pay = true; break;
            default: pay = false;
        }
        String word = l.typeWord == null ? "" : l.typeWord;
        brief = word + (pay && l.amount != null ? ", " + Dates.money(l.amount) : "");
        if (!auto) return;
        auto = false;
        if (l.sender != null) name = word.isEmpty() ? l.sender : l.sender + ", " + word;
        else if (!word.isEmpty()) name = word + ", " + name.replaceAll("^\\D*(?=\\d)", "");
    }

    void changed() { brief = null; haystack = null; }

    JSONObject meta() throws JSONException {
        return new JSONObject().put("name", name).put("created", created).put("pages", new JSONArray(copy())).put("date", ownDate).put("auto", auto).put("brief", brief);
    }

    static Doc read(File dir) {
        try {
            JSONObject o = new JSONObject(Img.readText(new File(dir, "meta.json")));
            Doc d = new Doc(dir);
            d.name = o.getString("name");
            d.created = o.getLong("created");
            d.ownDate = o.has("date") ? o.getString("date") : null;
            d.auto = o.optBoolean("auto");
            d.brief = o.has("brief") ? o.getString("brief") : null;
            JSONArray a = o.getJSONArray("pages");
            for (int i = 0; i < a.length(); i++) if (a.getString(i).matches("[A-Za-z0-9-]{1,40}") && d.image(a.getString(i)).exists()) d.pages.add(a.getString(i));
            return d.pages.isEmpty() ? null : d;
        } catch (IOException | JSONException e) {
            return null;
        }
    }
}
