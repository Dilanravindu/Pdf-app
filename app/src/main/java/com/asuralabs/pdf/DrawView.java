package com.asuralabs.pdf;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

/** White area to write a signature with a finger. */
@SuppressLint("ViewConstructor")
final class DrawView extends View {
    private final Path path = new Path();
    private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float lx, ly;
    private boolean any;

    DrawView(Context c) {
        super(c);
        setBackground(Ui.ring(c, Ui.PAPER, 12, 1, 0xFFB4C1BB));
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeCap(Paint.Cap.ROUND);
        pen.setStrokeJoin(Paint.Join.ROUND);
        pen.setStrokeWidth(3.4f * c.getResources().getDisplayMetrics().density);
        pen.setColor(Ui.BLACK);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override public boolean onTouchEvent(MotionEvent e) {
        getParent().requestDisallowInterceptTouchEvent(true);
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            lx = e.getX(); ly = e.getY();
            path.moveTo(lx, ly);
            path.lineTo(lx + 0.1f, ly);
            any = true;
        } else if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
            for (int i = 0; i < e.getHistorySize(); i++) to(e.getHistoricalX(i), e.getHistoricalY(i));
            to(e.getX(), e.getY());
        }
        invalidate();
        return true;
    }

    private void to(float x, float y) {
        path.quadTo(lx, ly, (lx + x) / 2, (ly + y) / 2);
        lx = x; ly = y;
    }

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        c.drawPath(path, pen);
    }

    void clear() { path.reset(); any = false; invalidate(); }

    /** The strokes alone, cut to their edges, black on transparent. Null when nothing was drawn. */
    Bitmap picture() {
        if (!any) return null;
        RectF r = new RectF();
        path.computeBounds(r, true);
        float m = pen.getStrokeWidth();
        r.inset(-m, -m);
        if (r.width() < 12 * m || r.height() < 3 * m) return null;
        Bitmap b = Bitmap.createBitmap(Math.round(r.width()), Math.round(r.height()), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.translate(-r.left, -r.top);
        Paint p = new Paint(pen);
        p.setColor(Color.BLACK);
        c.drawPath(path, p);
        return b;
    }
}
