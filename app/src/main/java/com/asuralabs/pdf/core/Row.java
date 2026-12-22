package com.asuralabs.pdf.core;

import java.util.ArrayList;
import java.util.List;

/** One printed row on a page. Word boxes are fractions of the page (0..1). */
public final class Row {
    public static final class Word {
        public final String text;
        public final float l, t, r, b;

        public Word(String text, float l, float t, float r, float b) {
            this.text = text; this.l = l; this.t = t; this.r = r; this.b = b;
        }
    }

    public int page;
    public final List<Word> words = new ArrayList<>();

    public Row() {}

    public Row(int page, String text) {
        this.page = page;
        for (String w : text.trim().split("\\s+")) words.add(new Word(w, 0, 0, 0, 0));
    }

    public String text() {
        StringBuilder sb = new StringBuilder();
        for (Word w : words) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(w.text);
        }
        return sb.toString();
    }

    public float top() {
        float v = 1;
        for (Word w : words) v = Math.min(v, w.t);
        return v;
    }

    public float bottom() {
        float v = 0;
        for (Word w : words) v = Math.max(v, w.b);
        return v;
    }

    /** Puts words that stand at the same height into one row, left to right. */
    public static List<Row> group(int page, List<List<Word>> lines) {
        List<Row> out = new ArrayList<>();
        List<Row> src = new ArrayList<>();
        for (List<Word> l : lines) {
            if (l.isEmpty()) continue;
            Row r = new Row();
            r.page = page;
            r.words.addAll(l);
            src.add(r);
        }
        src.sort((a, b) -> Float.compare(a.top() + a.bottom(), b.top() + b.bottom()));
        for (Row r : src) {
            Row last = out.isEmpty() ? null : out.get(out.size() - 1);
            if (last != null) {
                float over = Math.min(last.bottom(), r.bottom()) - Math.max(last.top(), r.top());
                float h = Math.min(last.bottom() - last.top(), r.bottom() - r.top());
                if (h > 0 && over > h * 0.6f && !crosses(last, r)) {
                    last.words.addAll(r.words);
                    last.words.sort((a, b) -> Float.compare(a.l, b.l));
                    continue;
                }
            }
            out.add(r);
        }
        return out;
    }

    private static boolean crosses(Row a, Row b) {
        for (Word x : a.words) for (Word y : b.words) {
            if (Math.min(x.r, y.r) - Math.max(x.l, y.l) > 0.01f) return true;
        }
        return false;
    }
}
