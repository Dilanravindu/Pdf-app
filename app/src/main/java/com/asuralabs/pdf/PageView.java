package com.asuralabs.pdf;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** Draws one page as large as it fits. Subclasses put things on it in page fractions (0..1). */
abstract class PageView extends View {
    protected Bitmap page;
    protected final RectF on = new RectF();
    protected final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    protected final float d;

    PageView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
    }

    void setPage(Bitmap b) { page = b; place(); invalidate(); }

    private void place() {
        if (page == null || getWidth() == 0) return;
        float w = getWidth() - 2 * 14 * d, h = getHeight() - 2 * 10 * d, s = Math.min(w / page.getWidth(), h / page.getHeight());
        float pw = page.getWidth() * s, ph = page.getHeight() * s, x = (getWidth() - pw) / 2, y = (getHeight() - ph) / 2;
        on.set(x, y, x + pw, y + ph);
    }

    @Override protected void onSizeChanged(int w, int h, int a, int b) { place(); }

    float fx(float x) { return (x - on.left) / on.width(); }
    float fy(float y) { return (y - on.top) / on.height(); }
    float vx(float f) { return on.left + f * on.width(); }
    float vy(float f) { return on.top + f * on.height(); }

    @Override protected void onDraw(Canvas c) {
        if (page == null || page.isRecycled()) return;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFFFFFFF);
        c.drawBitmap(page, null, on, paint);
        over(c);
    }

    abstract void over(Canvas c);
}
