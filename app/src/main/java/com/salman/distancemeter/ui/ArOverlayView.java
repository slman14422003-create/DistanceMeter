package com.salman.distancemeter.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.salman.distancemeter.R;

public class ArOverlayView extends View {

    private final float[] xy = new float[4];
    private final boolean[] valid = new boolean[2];
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float pointRadius;
    private final float padding;
    private volatile int count;
    private volatile String label = "";

    public ArOverlayView(Context context) {
        this(context, null);
    }

    public ArOverlayView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public ArOverlayView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        float density = context.getResources().getDisplayMetrics().density;
        pointRadius = context.getResources().getDimension(R.dimen.point_radius);
        padding = 8f * density;
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(2.5f * density);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setColor(ContextCompat.getColor(context, R.color.text_primary));
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(ContextCompat.getColor(context, R.color.accent));
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(2f * density);
        ringPaint.setColor(ContextCompat.getColor(context, R.color.text_primary));
        textPaint.setColor(ContextCompat.getColor(context, R.color.text_primary));
        textPaint.setTextSize(16f * density);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textBgPaint.setStyle(Paint.Style.FILL);
        textBgPaint.setColor(ContextCompat.getColor(context, R.color.scrim));
        setClickable(false);
        setFocusable(false);
    }

    /**
     * Called from the GL thread.
     */
    public void updateProjection(float[] points, boolean[] validFlags, int pointCount) {
        synchronized (xy) {
            System.arraycopy(points, 0, xy, 0, 4);
            valid[0] = validFlags[0];
            valid[1] = validFlags[1];
            count = pointCount;
        }
        postInvalidateOnAnimation();
    }

    public void setLabel(String text) {
        label = text == null ? "" : text;
        postInvalidateOnAnimation();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float x0;
        float y0;
        float x1;
        float y1;
        boolean v0;
        boolean v1;
        int c;
        synchronized (xy) {
            x0 = xy[0];
            y0 = xy[1];
            x1 = xy[2];
            y1 = xy[3];
            v0 = valid[0];
            v1 = valid[1];
            c = count;
        }
        if (c >= 2 && v0 && v1) {
            canvas.drawLine(x0, y0, x1, y1, linePaint);
            String text = label;
            if (!text.isEmpty()) {
                float mx = (x0 + x1) / 2f;
                float my = (y0 + y1) / 2f;
                float w = textPaint.measureText(text);
                float h = textPaint.getTextSize();
                canvas.drawRoundRect(mx - w / 2f - padding, my - h - padding, mx + w / 2f + padding,
                        my + padding, padding, padding, textBgPaint);
                canvas.drawText(text, mx, my - padding / 2f, textPaint);
            }
        }
        if (c >= 1 && v0) {
            canvas.drawCircle(x0, y0, pointRadius, fillPaint);
            canvas.drawCircle(x0, y0, pointRadius, ringPaint);
        }
        if (c >= 2 && v1) {
            canvas.drawCircle(x1, y1, pointRadius, fillPaint);
            canvas.drawCircle(x1, y1, pointRadius, ringPaint);
        }
    }
}
