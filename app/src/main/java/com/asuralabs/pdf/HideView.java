package com.asuralabs.pdf;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;

import com.asuralabs.pdf.core.Sensitive;

import java.util.ArrayList;
import java.util.List;

/** A page with black boxes. Drag to add one, tap one to switch it. */
@SuppressLint("ViewConstructor")
final class HideView extends PageView {
    static final class Box {
        final RectF r;
        final Sensitive.Kind kind;
        boolean on = true;
        Box(RectF r, Sensitive.Kind kind) { this.r = r; this.kind = kind; }
    }

    private List<Box> boxes = new ArrayList<>();
    private float sx, sy;
    private RectF drag;
    private final Runnable changed;

    HideView(Context c, Runnable changed) { super(c); this.changed = changed; }

    void show(android.graphics.Bitmap page, List<Box> boxes) { this.boxes = boxes; setPage(page); }

    private RectF seen(RectF r) { return new RectF(vx(r.left), vy(r.top), vx(r.right), vy(r.bottom)); }

    @Override void over(Canvas c) {
        for (Box b : boxes) {
            RectF r = seen(b.r);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(b.on ? Ui.BLACK : 0x66FFD43B);
            c.drawRect(r, paint);
            if (!b.on) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(1.5f * d);
                paint.setColor(0xFF8A6D00);
                c.drawRect(r, paint);
            }
        }
        if (drag != null) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xAA10201C);
            c.drawRect(seen(drag), paint);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFFFFFFF);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override public boolean onTouchEvent(MotionEvent e) {
        if (page == null) return true;
        float x = Math.max(0, Math.min(1, fx(e.getX()))), y = Math.max(0, Math.min(1, fy(e.getY())));
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: sx = x; sy = y; drag = null; return true;
            case MotionEvent.ACTION_MOVE:
                if (drag == null && Math.hypot((x - sx) * on.width(), (y - sy) * on.height()) < 8 * d) return true;
                drag = new RectF(Math.min(sx, x), Math.min(sy, y), Math.max(sx, x), Math.max(sy, y));
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
                if (drag != null) {
                    if (drag.height() * on.height() < 14 * d) drag.inset(0, -7 * d / on.height());
                    boxes.add(new Box(drag, null));
                } else {
                    float tol = 8 * d;
                    for (int i = boxes.size() - 1; i >= 0; i--) {
                        RectF r = seen(boxes.get(i).r);
                        r.inset(-tol, -tol);
                        if (!r.contains(e.getX(), e.getY())) continue;
                        if (boxes.get(i).kind == null) boxes.remove(i); else boxes.get(i).on = !boxes.get(i).on;
                        break;
                    }
                }
                drag = null;
                invalidate();
                changed.run();
                return true;
            default:
                drag = null;
                invalidate();
                return true;
        }
    }
}
