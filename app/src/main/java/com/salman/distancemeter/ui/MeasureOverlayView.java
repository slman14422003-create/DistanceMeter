package com.salman.distancemeter.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.salman.distancemeter.R;

public class MeasureOverlayView extends View {

    public interface Listener {
        void onPointsChanged();
    }

    public static final int MAX_POINTS = 4;

    private final float[] nx = new float[MAX_POINTS];
    private final float[] ny = new float[MAX_POINTS];
    private final RectF content = new RectF();
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int colorReference;
    private final int colorObject;
    private final float pointRadius;
    private final float hitRadius;

    private int count = 2;
    private int imageWidth;
    private int imageHeight;
    private int dragging = -1;
    private Listener listener;

    public MeasureOverlayView(Context context) {
        this(context, null);
    }

    public MeasureOverlayView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public MeasureOverlayView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        float density = context.getResources().getDisplayMetrics().density;
        pointRadius = context.getResources().getDimension(R.dimen.point_radius);
        hitRadius = context.getResources().getDimension(R.dimen.point_hit_radius);
        colorReference = ContextCompat.getColor(context, R.color.accent);
        colorObject = ContextCompat.getColor(context, R.color.point_object);

        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(2f * density);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        fillPaint.setStyle(Paint.Style.FILL);
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(2f * density);
        ringPaint.setColor(ContextCompat.getColor(context, R.color.text_primary));

        nx[0] = 0.3f;
        ny[0] = 0.35f;
        nx[1] = 0.7f;
        ny[1] = 0.35f;
        nx[2] = 0.3f;
        ny[2] = 0.65f;
        nx[3] = 0.7f;
        ny[3] = 0.65f;
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setPointCount(int pointCount) {
        count = Math.max(2, Math.min(MAX_POINTS, pointCount));
        invalidate();
    }

    public void setImageSize(int width, int height) {
        imageWidth = width;
        imageHeight = height;
        updateContentRect();
        invalidate();
    }

    public void setPoints(float[] normalized) {
        if (normalized == null || normalized.length < MAX_POINTS * 2) {
            return;
        }
        for (int i = 0; i < MAX_POINTS; i++) {
            nx[i] = normalized[i * 2];
            ny[i] = normalized[i * 2 + 1];
        }
        invalidate();
    }

    public void copyPointsTo(float[] out) {
        if (out == null || out.length < MAX_POINTS * 2) {
            return;
        }
        for (int i = 0; i < MAX_POINTS; i++) {
            out[i * 2] = nx[i];
            out[i * 2 + 1] = ny[i];
        }
    }

    /**
     * Distance in image pixels between two points.
     */
    public double pixelDistance(int a, int b) {
        if (imageWidth <= 0 || imageHeight <= 0) {
            return Double.NaN;
        }
        double dx = (nx[a] - nx[b]) * imageWidth;
        double dy = (ny[a] - ny[b]) * imageHeight;
        return Math.sqrt(dx * dx + dy * dy);
    }

    private void updateContentRect() {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0f || h <= 0f) {
            content.set(0f, 0f, 0f, 0f);
            return;
        }
        if (imageWidth <= 0 || imageHeight <= 0) {
            content.set(0f, 0f, w, h);
            return;
        }
        float scale = Math.min(w / imageWidth, h / imageHeight);
        float cw = imageWidth * scale;
        float ch = imageHeight * scale;
        float left = (w - cw) / 2f;
        float top = (h - ch) / 2f;
        content.set(left, top, left + cw, top + ch);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        updateContentRect();
    }

    private float px(int i) {
        return content.left + nx[i] * content.width();
    }

    private float py(int i) {
        return content.top + ny[i] * content.height();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (content.width() <= 0f) {
            return;
        }
        linePaint.setColor(colorReference);
        canvas.drawLine(px(0), py(0), px(1), py(1), linePaint);
        if (count >= 4) {
            linePaint.setColor(colorObject);
            canvas.drawLine(px(2), py(2), px(3), py(3), linePaint);
        }
        for (int i = 0; i < count; i++) {
            fillPaint.setColor(i < 2 ? colorReference : colorObject);
            canvas.drawCircle(px(i), py(i), pointRadius, fillPaint);
            canvas.drawCircle(px(i), py(i), pointRadius, ringPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            dragging = nearestPoint(event.getX(), event.getY());
            if (dragging < 0) {
                return false;
            }
            if (getParent() != null) {
                getParent().requestDisallowInterceptTouchEvent(true);
            }
            movePoint(event.getX(), event.getY());
            return true;
        }
        if (dragging < 0) {
            return false;
        }
        if (action == MotionEvent.ACTION_MOVE) {
            movePoint(event.getX(), event.getY());
            return true;
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            movePoint(event.getX(), event.getY());
            dragging = -1;
            performClick();
            return true;
        }
        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private int nearestPoint(float x, float y) {
        int best = -1;
        float bestDist = hitRadius * hitRadius;
        for (int i = 0; i < count; i++) {
            float dx = px(i) - x;
            float dy = py(i) - y;
            float d = dx * dx + dy * dy;
            if (d <= bestDist) {
                bestDist = d;
                best = i;
            }
        }
        return best;
    }

    private void movePoint(float x, float y) {
        if (dragging < 0 || content.width() <= 0f || content.height() <= 0f) {
            return;
        }
        float fx = (x - content.left) / content.width();
        float fy = (y - content.top) / content.height();
        nx[dragging] = Math.max(0f, Math.min(1f, fx));
        ny[dragging] = Math.max(0f, Math.min(1f, fy));
        invalidate();
        if (listener != null) {
            listener.onPointsChanged();
        }
    }
}
