package com.asuralabs.pdf;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.WindowInsetsController;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** One page as large as the screen. Two fingers or a double tap zoom, a swipe turns the page. */
public class ZoomActivity extends Base {
    private static final int BACK = 0xFF17211E;
    private Doc doc;
    private List<String> pages;
    private int at;
    private Zoom view;
    private TextView count;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        doc = doc();
        if (doc == null) return;
        pages = doc.copy();
        dark();
        view = new Zoom(this);
        root.addView(view, Ui.full());
        LinearLayout top = Ui.row(this);
        top.setPadding(dp(8), dp(8), dp(16), 0);
        ImageView back = Ui.iconButton(this, R.drawable.ic_back, getString(R.string.back), 0xCC2B3834, v -> finish());
        back.setImageTintList(android.content.res.ColorStateList.valueOf(Ui.WHITE));
        top.addView(back);
        top.addView(new View(this), Ui.share(1));
        count = Ui.text(this, "", 14, 600, Ui.WHITE);
        count.setPadding(dp(13), dp(8), dp(13), dp(8));
        count.setBackground(Ui.box(this, 0xCC2B3834, 11));
        top.addView(count);
        root.addView(top, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));
        go(b != null ? b.getInt("at") : getIntent().getIntExtra("page", 0));
    }

    @SuppressWarnings("deprecation")
    private void dark() {
        ground(BACK);
        getWindow().setNavigationBarColor(BACK);
        getWindow().getDecorView().setSystemUiVisibility(0);
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = getWindow().getInsetsController();
            int m = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            if (c != null) c.setSystemBarsAppearance(0, m);
        }
    }

    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); b.putInt("at", at); }

    private void go(int i) {
        if (i < 0 || i >= pages.size()) return;
        at = i;
        count.setText((i + 1) + " / " + pages.size());
        view.setContentDescription(getString(R.string.page_of, i + 1, pages.size()) + ". " + getString(R.string.zoom_help));
        work(() -> Img.load(doc.image(pages.get(i)), Store.MAX_SIDE), p -> { if (at == i) view.show(p); });
    }

    @SuppressLint("ViewConstructor")
    final class Zoom extends View {
        private Bitmap page;
        private float fit = 1, scale = 1, x, y;
        private final Matrix m = new Matrix();
        private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final ScaleGestureDetector pinch;
        private final GestureDetector hand;

        Zoom(Context c) {
            super(c);
            pinch = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                @Override public boolean onScale(ScaleGestureDetector d) { to(scale * d.getScaleFactor(), d.getFocusX(), d.getFocusY()); return true; }
            });
            hand = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
                @Override public boolean onDown(MotionEvent e) { return true; }
                @Override public boolean onDoubleTap(MotionEvent e) { to(scale > 1.4f ? 1 : 2.6f, e.getX(), e.getY()); return true; }
                @Override public boolean onScroll(MotionEvent a, MotionEvent b, float dx, float dy) { x -= dx; y -= dy; keep(); return true; }
                @Override public boolean onFling(MotionEvent a, MotionEvent b, float vx, float vy) {
                    if (scale > 1.05f || Math.abs(vx) < 900 || Math.abs(vx) < 1.5f * Math.abs(vy)) return false;
                    go(vx < 0 ? at + 1 : at - 1);
                    return true;
                }
            });
        }

        void show(Bitmap b) { page = b; scale = 1; reset(); }

        private void reset() {
            if (page == null || getWidth() == 0) return;
            fit = Math.min(getWidth() / (float) page.getWidth(), getHeight() / (float) page.getHeight());
            x = y = 0;
            keep();
        }

        @Override protected void onSizeChanged(int w, int h, int a, int b) { scale = 1; reset(); }

        private void to(float s, float px, float py) {
            s = Math.max(1, Math.min(6, s));
            x = px - (px - x) * s / scale;
            y = py - (py - y) * s / scale;
            scale = s;
            keep();
        }

        /** Keeps the page on the screen: centred when it is smaller, no gaps at the edge when it is larger. */
        private void keep() {
            if (page == null) return;
            float w = page.getWidth() * fit * scale, h = page.getHeight() * fit * scale;
            x = w <= getWidth() ? (getWidth() - w) / 2 : Math.max(getWidth() - w, Math.min(0, x));
            y = h <= getHeight() ? (getHeight() - h) / 2 : Math.max(getHeight() - h, Math.min(0, y));
            invalidate();
        }

        @SuppressLint("ClickableViewAccessibility")
        @Override public boolean onTouchEvent(MotionEvent e) {
            pinch.onTouchEvent(e);
            if (!pinch.isInProgress()) hand.onTouchEvent(e);
            return true;
        }

        @Override protected void onDraw(Canvas c) {
            if (page == null) return;
            m.setScale(fit * scale, fit * scale);
            m.postTranslate(x, y);
            c.drawBitmap(page, m, paint);
        }
    }
}
