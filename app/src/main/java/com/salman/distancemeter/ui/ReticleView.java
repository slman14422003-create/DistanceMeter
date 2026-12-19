package com.salman.distancemeter.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.salman.distancemeter.R;

public class ReticleView extends android.view.View {

    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float radius;
    private final float tickLength;
    private final float tickGap;
    private final float dotRadius;
    private final int colorNormal;
    private final int colorLocked;

    public ReticleView(Context context) {
        this(context, null);
    }

    public ReticleView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public ReticleView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        float density = context.getResources().getDisplayMetrics().density;
        radius = context.getResources().getDimension(R.dimen.reticle_radius);
        tickLength = 10f * density;
        tickGap = 6f * density;
        dotRadius = 3f * density;
        colorNormal = ContextCompat.getColor(context, R.color.text_primary);
        colorLocked = ContextCompat.getColor(context, R.color.accent);

        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(2f * density);
        ringPaint.setColor(colorNormal);
        tickPaint.setStyle(Paint.Style.STROKE);
        tickPaint.setStrokeWidth(2f * density);
        tickPaint.setStrokeCap(Paint.Cap.ROUND);
        tickPaint.setColor(colorNormal);
        dotPaint.setStyle(Paint.Style.FILL);
        dotPaint.setColor(colorLocked);
        setClickable(false);
        setFocusable(false);
    }

    public void setLocked(boolean locked) {
        int c = locked ? colorLocked : colorNormal;
        if (ringPaint.getColor() != c) {
            ringPaint.setColor(c);
            tickPaint.setColor(c);
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        canvas.drawCircle(cx, cy, radius, ringPaint);
        canvas.drawCircle(cx, cy, dotRadius, dotPaint);
        float inner = radius + tickGap;
        float outer = inner + tickLength;
        canvas.drawLine(cx - outer, cy, cx - inner, cy, tickPaint);
        canvas.drawLine(cx + inner, cy, cx + outer, cy, tickPaint);
        canvas.drawLine(cx, cy - outer, cx, cy - inner, tickPaint);
        canvas.drawLine(cx, cy + inner, cx, cy + outer, tickPaint);
    }
}
