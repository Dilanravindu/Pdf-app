package com.asuralabs.pdf;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;

import java.util.ArrayList;
import java.util.List;

/** A page with signatures, dates and words that can be moved and resized. */
@SuppressLint("ViewConstructor")
final class PlaceView extends PageView {
    static final class Stamp {
        final Bitmap pic;
        /** Centre and width as fractions of the page. */
        float x, y, w;
        Stamp(Bitmap pic, float x, float y, float w) { this.pic = pic; this.x = x; this.y = y; this.w = w; }
    }

    List<Stamp> stamps = new ArrayList<>();
    private Stamp active;
    private int mode;
    private float dx, dy;
    private final Runnable changed;

    PlaceView(Context c, Runnable changed) { super(c); this.changed = changed; }

    void show(Bitmap page, List<Stamp> stamps) {
        this.stamps = stamps;
        active = null;
        setPage(page);
    }

    /** The page these belong to may still be loading, so the list comes with the stamp. */
    void add(Stamp s, List<Stamp> to) {
        to.add(s);
        if (to == stamps) active = s;
        invalidate();
        changed.run();
    }

    private RectF box(Stamp s) {
        float w = s.w * on.width(), h = w * s.pic.getHeight() / s.pic.getWidth();
        return new RectF(vx(s.x) - w / 2, vy(s.y) - h / 2, vx(s.x) + w / 2, vy(s.y) + h / 2);
    }

    @Override void over(Canvas c) {
        for (Stamp s : stamps) {
            RectF r = box(s);
            if (s == active) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0x55FFE27A);
                c.drawRect(r, paint);
                paint.setColor(0xFFFFFFFF);
            }
            c.drawBitmap(s.pic, null, r, paint);
            if (s != active) continue;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2 * d);
            paint.setColor(0xFF0B5A44);
            c.drawRect(r, paint);
            knob(c, r.right, r.bottom, Ui.YELLOW);
            knob(c, r.left, r.top, Ui.PAPER);
            paint.setStrokeWidth(2 * d);
            float k = 4 * d;
            c.drawLine(r.left - k, r.top - k, r.left + k, r.top + k, paint);
            c.drawLine(r.left + k, r.top - k, r.left - k, r.top + k, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFFFFFFFF);
        }
    }

    private void knob(Canvas c, float x, float y, int fill) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(fill);
        c.drawCircle(x, y, 10 * d, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(0xFF0B5A44);
        c.drawCircle(x, y, 10 * d, paint);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override public boolean onTouchEvent(MotionEvent e) {
        if (page == null) return true;
        float x = e.getX(), y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                mode = 0;
                if (active != null) {
                    RectF r = box(active);
                    if (Math.hypot(x - r.right, y - r.bottom) < 26 * d) { mode = 2; return true; }
                    if (Math.hypot(x - r.left, y - r.top) < 24 * d) { stamps.remove(active); active = null; invalidate(); changed.run(); return true; }
                }
                active = null;
                for (int i = stamps.size() - 1; i >= 0 && active == null; i--) {
                    RectF r = box(stamps.get(i));
                    r.inset(-12 * d, -12 * d);
                    if (r.contains(x, y)) active = stamps.get(i);
                }
                if (active != null) { mode = 1; dx = fx(x) - active.x; dy = fy(y) - active.y; }
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (active == null || mode == 0) return true;
                if (mode == 1) {
                    active.x = Math.max(0, Math.min(1, fx(x) - dx));
                    active.y = Math.max(0, Math.min(1, fy(y) - dy));
                } else {
                    // The top left corner stays where it is.
                    RectF r = box(active);
                    float w = Math.max(0.05f, Math.min(1, (x - r.left) / on.width())), k = on.width() * active.pic.getHeight() / active.pic.getWidth() / on.height();
                    active.x += (w - active.w) / 2;
                    active.y += (w - active.w) * k / 2;
                    active.w = w;
                }
                invalidate();
                return true;
            default:
                mode = 0;
                return true;
        }
    }

    static void bake(Bitmap page, List<Stamp> stamps) {
        Canvas c = new Canvas(page);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        for (Stamp s : stamps) {
            float w = s.w * page.getWidth(), h = w * s.pic.getHeight() / s.pic.getWidth(), x = s.x * page.getWidth(), y = s.y * page.getHeight();
            c.drawBitmap(s.pic, null, new RectF(x - w / 2, y - h / 2, x + w / 2, y + h / 2), p);
        }
    }
}
