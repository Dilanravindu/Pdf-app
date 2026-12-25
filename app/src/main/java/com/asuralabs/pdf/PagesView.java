package com.asuralabs.pdf;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapRegionDecoder;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.pdf.PdfRenderer;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.OverScroller;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * All pages below each other. Two fingers or a double tap zoom, one finger moves. When the fingers rest, the part on
 * the screen is drawn again from the PDF, so small print stays sharp.
 *
 * Page places are kept for zoom 1; on the screen a place is place * scale - (x, y).
 */
@SuppressLint("ViewConstructor")
final class PagesView extends View {
    private static final int SIDE = 1400;
    private static final float MOST = 6;
    private final float d;
    private Doc doc;
    private List<String> pages = new ArrayList<>();
    private RectF[] at = {};
    private float end;
    float scale = 1;
    private float x, y;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF r = new RectF();
    private final OverScroller roll;
    private final GestureDetector hand;
    /** Two fingers were down in this touch; until the last one leaves, the fingers move the page by themselves. */
    private boolean pinched;
    private float px, py, span;
    /** The sharp picture of one part of the pages, and where it belongs. */
    private Bitmap sharp;
    private RectF sharpAt;
    private volatile int turn;

    PagesView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        roll = new OverScroller(c);
        hand = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { roll.forceFinished(true); return true; }
            @Override public boolean onDoubleTap(MotionEvent e) { glide(scale > 1.4f ? 1 : 2.5f, e.getX(), e.getY()); return true; }
            @Override public boolean onScroll(MotionEvent a, MotionEvent b, float dx, float dy) {
                x += dx;
                y += dy;
                keep();
                return true;
            }
            @Override public boolean onFling(MotionEvent a, MotionEvent b, float vx, float vy) {
                roll.fling(Math.round(x), Math.round(y), Math.round(-vx), Math.round(-vy), 0, Math.round(mostX()), 0, Math.round(mostY()));
                invalidate();
                return true;
            }
        });
        hand.setIsLongpressEnabled(false);
    }

    void show(Doc doc, List<String> pages) {
        this.doc = doc;
        this.pages = pages;
        place();
    }

    private void place() {
        if (doc == null || getWidth() == 0) return;
        float side = 14 * d, w = getWidth() - 2 * side, top = 4 * d;
        RectF[] n = new RectF[pages.size()];
        for (int i = 0; i < n.length; i++) {
            int[] s = Img.size(doc.image(pages.get(i)));
            n[i] = new RectF(side, top, side + w, top + w * s[1] / s[0]);
            top = n[i].bottom + 12 * d;
        }
        at = n;
        end = top + 4 * d;
        sharp = null;
        keep();
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        // Turned phone: the same place stays at the top.
        if (ow > 0 && w != ow) { x = x * w / ow; y = y * w / ow; }
        roll.forceFinished(true);
        place();
    }

    private float mostX() { return Math.max(0, getWidth() * scale - getWidth()); }
    private float mostY() { return Math.max(0, end * scale - getHeight()); }

    /** Keeps the pages on the screen and asks for a sharp picture once nothing moves any more. */
    private void keep() {
        x = Math.max(0, Math.min(mostX(), x));
        y = Math.max(0, Math.min(mostY(), y));
        turn++;
        removeCallbacks(rest);
        postDelayed(rest, 140);
        invalidate();
    }

    /** The place under (ax, ay) comes to (bx, by) with the new zoom. */
    private void zoom(float s, float ax, float ay, float bx, float by) {
        s = Math.max(1, Math.min(MOST, s));
        x = (x + ax) * s / scale - bx;
        y = (y + ay) * s / scale - by;
        scale = s;
        keep();
    }

    private void glide(float to, float fx, float fy) {
        android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(scale, to);
        a.setDuration(180);
        a.addUpdateListener(v -> zoom((float) v.getAnimatedValue(), fx, fy, fx, fy));
        a.start();
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override public boolean onTouchEvent(MotionEvent e) {
        int act = e.getActionMasked();
        if (act == MotionEvent.ACTION_DOWN) pinched = false;
        if (act == MotionEvent.ACTION_POINTER_DOWN && !pinched) {
            pinched = true;
            MotionEvent stop = MotionEvent.obtain(e);
            stop.setAction(MotionEvent.ACTION_CANCEL);
            hand.onTouchEvent(stop);
            stop.recycle();
        }
        if (!pinched) return hand.onTouchEvent(e);
        // Android's own detector ignores fingers closer than 27 mm, which feels broken on a small page.
        int gone = act == MotionEvent.ACTION_POINTER_UP ? e.getActionIndex() : -1, n = 0;
        float fx = 0, fy = 0, wide = 0;
        for (int i = 0; i < e.getPointerCount(); i++) if (i != gone) { fx += e.getX(i); fy += e.getY(i); n++; }
        fx /= n;
        fy /= n;
        for (int i = 0; i < e.getPointerCount(); i++) if (i != gone) wide += (float) Math.hypot(e.getX(i) - fx, e.getY(i) - fy) / n;
        if (act == MotionEvent.ACTION_MOVE) zoom(n > 1 && span > d && wide > d ? scale * wide / span : scale, px, py, fx, fy);
        px = fx;
        py = fy;
        span = wide;
        return true;
    }

    @Override public void computeScroll() {
        if (!roll.computeScrollOffset()) return;
        x = roll.getCurrX();
        y = roll.getCurrY();
        keep();
    }

    /** The page in the middle of the screen. */
    private int page() {
        float mid = (y + getHeight() / 2f) / scale;
        for (int i = 0; i < at.length; i++) if (at[i].bottom >= mid) return i;
        return Math.max(0, at.length - 1);
    }

    @Override protected void onDraw(Canvas c) {
        int last = -1;
        for (int i = 0; i < at.length; i++) {
            r.set(at[i].left * scale - x, at[i].top * scale - y, at[i].right * scale - x, at[i].bottom * scale - y);
            if (r.bottom < 0 || r.top > getHeight()) continue;
            last = i;
            paint.setColor(Ui.PAPER);
            c.drawRect(r, paint);
            Bitmap b = Img.page(doc.image(pages.get(i)), SIDE, this::invalidate);
            if (b != null) c.drawBitmap(b, null, r, paint);
        }
        if (last >= 0 && last + 1 < at.length) Img.page(doc.image(pages.get(last + 1)), SIDE, this::invalidate);
        if (sharp != null) {
            r.set(sharpAt.left * scale - x, sharpAt.top * scale - y, sharpAt.right * scale - x, sharpAt.bottom * scale - y);
            c.drawBitmap(sharp, null, r, paint);
        }
        if (at.length < 2) return;
        String n = (page() + 1) + " / " + at.length;
        paint.setTypeface(Ui.face(getContext(), 600));
        paint.setTextSize(13 * d);
        float w = paint.measureText(n), right = getWidth() - 14 * d, bottom = getHeight() - 12 * d;
        r.set(right - w - 20 * d, bottom - 27 * d, right, bottom);
        paint.setColor(0xCC10201C);
        c.drawRoundRect(r, 9 * d, 9 * d, paint);
        paint.setColor(Ui.ON);
        c.drawText(n, r.left + 10 * d, bottom - 9 * d, paint);
    }

    private final Runnable rest = this::sharpen;

    private void sharpen() {
        int w = getWidth(), h = getHeight(), mine = turn;
        if (doc == null || w == 0 || h == 0 || at.length == 0) return;
        List<Integer> on = new ArrayList<>();
        List<RectF> where = new ArrayList<>();
        boolean need = false;
        for (int i = 0; i < at.length; i++) {
            RectF p = new RectF(at[i].left * scale - x, at[i].top * scale - y, at[i].right * scale - x, at[i].bottom * scale - y);
            if (!p.intersects(0, 0, w, h)) continue;
            on.add(i);
            where.add(p);
            need |= Math.max(p.width(), p.height()) > SIDE * 1.15f;
        }
        if (!need) { sharp = null; invalidate(); return; }
        RectF place = new RectF(x / scale, y / scale, (x + w) / scale, (y + h) / scale);
        Doc from = doc;
        List<String> ps = pages;
        App.POOL.execute(() -> {
            if (turn != mine) return;
            try {
                Bitmap b = draw(from, ps, on, where, w, h);
                App.UI.post(() -> { if (turn == mine) { sharp = b; sharpAt = place; invalidate(); } });
            } catch (IOException | RuntimeException | OutOfMemoryError e) {
                android.util.Log.w("Paperklar", "sharp", e);
            }
        });
    }

    private static Bitmap draw(Doc doc, List<String> pages, List<Integer> on, List<RectF> where, int w, int h) throws IOException {
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint white = new Paint(Paint.FILTER_BITMAP_FLAG);
        white.setColor(Color.WHITE);
        if (doc.original().exists()) {
            try (ParcelFileDescriptor fd = ParcelFileDescriptor.open(doc.original(), ParcelFileDescriptor.MODE_READ_ONLY); PdfRenderer pdf = new PdfRenderer(fd)) {
                if (pdf.getPageCount() == pages.size()) {
                    for (int k = 0; k < on.size(); k++) try (PdfRenderer.Page p = pdf.openPage(on.get(k))) {
                        RectF to = where.get(k);
                        Rect clip = new Rect();
                        to.round(clip);
                        if (!clip.intersect(0, 0, w, h)) continue;
                        c.drawRect(clip, white);
                        Matrix m = new Matrix();
                        m.setScale(to.width() / p.getWidth(), to.height() / p.getHeight());
                        m.postTranslate(to.left, to.top);
                        p.render(b, clip, m, PdfRenderer.Page.RENDER_MODE_FOR_PRINT);
                    }
                    return b;
                }
            }
        }
        for (int k = 0; k < on.size(); k++) {
            RectF to = where.get(k);
            File f = doc.image(pages.get(on.get(k)));
            int[] s = Img.size(f);
            float q = s[0] / to.width();
            Rect cut = new Rect((int) Math.floor((Math.max(0, to.left) - to.left) * q), (int) Math.floor((Math.max(0, to.top) - to.top) * q),
                (int) Math.ceil((Math.min(w, to.right) - to.left) * q), (int) Math.ceil((Math.min(h, to.bottom) - to.top) * q));
            if (!cut.intersect(0, 0, s[0], s[1])) continue;
            BitmapRegionDecoder part = BitmapRegionDecoder.newInstance(f.getPath(), false);
            try {
                Bitmap x = part.decodeRegion(cut, new BitmapFactory.Options());
                c.drawBitmap(x, null, new RectF(to.left + cut.left / q, to.top + cut.top / q, to.left + cut.right / q, to.top + cut.bottom / q), white);
                x.recycle();
            } finally {
                part.recycle();
            }
        }
        return b;
    }

    @Override protected void onDetachedFromWindow() { turn++; removeCallbacks(rest); super.onDetachedFromWindow(); }

    // Screen readers turn page by page.

    @Override public boolean canScrollVertically(int direction) { return direction < 0 ? y > 0 : y < mostY(); }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo i) {
        super.onInitializeAccessibilityNodeInfo(i);
        if (at.length > 0) i.setContentDescription(getContext().getString(R.string.page_of, page() + 1, at.length) + ". " + getContext().getString(R.string.zoom_help));
        i.setScrollable(mostY() > 0);
        if (canScrollVertically(1)) i.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
        if (canScrollVertically(-1)) i.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
    }

    @Override public boolean performAccessibilityAction(int action, Bundle args) {
        int by = action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD ? 1 : action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD ? -1 : 0;
        if (by == 0) return super.performAccessibilityAction(action, args);
        if (!canScrollVertically(by)) return false;
        y += by * 0.8f * getHeight();
        keep();
        return true;
    }
}
