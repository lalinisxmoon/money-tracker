package com.catatuang.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** Diagram donat dengan ujung membulat. */
class DonutView extends View {
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG), seg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private float[] values = new float[0];
    private int[] colors = new int[0];

    DonutView(Context c) {
        super(c);
        float w = Ui.dp(c, 16);
        track.setStyle(Paint.Style.STROKE);
        track.setStrokeWidth(w);
        track.setColor(Ui.MIST);
        seg.setStyle(Paint.Style.STROKE);
        seg.setStrokeWidth(w);
        seg.setStrokeCap(Paint.Cap.ROUND);
    }

    void set(float[] v, int[] c) { values = v; colors = c; invalidate(); }

    @Override protected void onDraw(Canvas cv) {
        float s = Math.min(getWidth(), getHeight());
        float pad = track.getStrokeWidth() / 2 + 2;
        box.set((getWidth() - s) / 2 + pad, (getHeight() - s) / 2 + pad, (getWidth() + s) / 2 - pad, (getHeight() + s) / 2 - pad);
        cv.drawArc(box, 0, 360, false, track);
        float total = 0;
        for (float v : values) total += v;
        if (total <= 0) return;
        float start = -90;
        float gapDeg = values.length > 1 ? 14 : 0;
        for (int i = 0; i < values.length; i++) {
            float sweep = 360f * values[i] / total;
            float draw = Math.max(0.5f, sweep - gapDeg);
            seg.setColor(colors[i % colors.length]);
            cv.drawArc(box, start + gapDeg / 2, draw, false, seg);
            start += sweep;
        }
    }
}
