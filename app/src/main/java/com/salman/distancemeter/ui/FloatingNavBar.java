package com.salman.distancemeter.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.dynamicanimation.animation.FloatPropertyCompat;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import com.salman.distancemeter.R;

public class FloatingNavBar extends View {

    public interface OnTabSelectedListener {
        void onTabSelected(int index, boolean fromUser);
    }

    public static final int TAB_COUNT = 4;

    private static final int[] ICONS = {
            R.drawable.ic_nav_measure,
            R.drawable.ic_nav_walk,
            R.drawable.ic_nav_far,
            R.drawable.ic_nav_history
    };

    private static final int[] DESCRIPTIONS = {
            R.string.tab_measure,
            R.string.tab_walk,
            R.string.tab_far,
            R.string.tab_history
    };

    private static final FloatPropertyCompat<FloatingNavBar> INDICATOR_X =
            new FloatPropertyCompat<FloatingNavBar>("indicatorX") {
                @Override
                public float getValue(FloatingNavBar object) {
                    return object.indicatorX;
                }

                @Override
                public void setValue(FloatingNavBar object, float value) {
                    object.indicatorX = value;
                    object.invalidate();
                }
            };

    private final Drawable[] icons = new Drawable[TAB_COUNT];
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint indicatorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint indicatorStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF barRect = new RectF();
    private final RectF indicatorRect = new RectF();
    private final int colorOn;
    private final int colorOff;
    private final float strokeWidth;
    private final float indicatorInset;
    private final int iconSize;

    private float indicatorX;
    private int selectedIndex;
    private SpringAnimation spring;
    private OnTabSelectedListener listener;

    public FloatingNavBar(Context context) {
        this(context, null);
    }

    public FloatingNavBar(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public FloatingNavBar(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        float density = context.getResources().getDisplayMetrics().density;
        strokeWidth = 1f * density;
        indicatorInset = 6f * density;
        iconSize = Math.round(24f * density);
        colorOn = ContextCompat.getColor(context, R.color.icon_on);
        colorOff = ContextCompat.getColor(context, R.color.icon_off);

        barPaint.setStyle(Paint.Style.FILL);
        barPaint.setColor(ContextCompat.getColor(context, R.color.nav_fill));
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(strokeWidth);
        strokePaint.setColor(ContextCompat.getColor(context, R.color.glass_stroke));
        indicatorPaint.setStyle(Paint.Style.FILL);
        indicatorPaint.setColor(ContextCompat.getColor(context, R.color.accent_soft));
        indicatorStrokePaint.setStyle(Paint.Style.STROKE);
        indicatorStrokePaint.setStrokeWidth(strokeWidth);
        indicatorStrokePaint.setColor(ContextCompat.getColor(context, R.color.accent));

        for (int i = 0; i < TAB_COUNT; i++) {
            Drawable d = ContextCompat.getDrawable(context, ICONS[i]);
            if (d != null) {
                d = d.mutate();
            }
            icons[i] = d;
        }
        setClickable(true);
        setFocusable(true);
        updateTints();
        updateContentDescription();
    }

    public void setOnTabSelectedListener(OnTabSelectedListener l) {
        listener = l;
    }

    public int getSelectedIndex() {
        return selectedIndex;
    }

    public void setSelectedIndex(int index) {
        if (index < 0 || index >= TAB_COUNT) {
            return;
        }
        selectedIndex = index;
        updateTints();
        updateContentDescription();
        if (spring != null) {
            spring.cancel();
        }
        indicatorX = centerX(index);
        invalidate();
    }

    public void select(int index, boolean fromUser) {
        if (index < 0 || index >= TAB_COUNT || index == selectedIndex) {
            return;
        }
        selectedIndex = index;
        updateTints();
        updateContentDescription();
        animateIndicatorTo(centerX(index));
        if (listener != null) {
            listener.onTabSelected(index, fromUser);
        }
    }

    private boolean isRtl() {
        return getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
    }

    private float segmentWidth() {
        return getWidth() / (float) TAB_COUNT;
    }

    private float centerX(int index) {
        float seg = segmentWidth();
        float x = (index + 0.5f) * seg;
        return isRtl() ? getWidth() - x : x;
    }

    private int indexAt(float x) {
        float seg = segmentWidth();
        if (seg <= 0f) {
            return -1;
        }
        float pos = isRtl() ? getWidth() - x : x;
        int idx = (int) (pos / seg);
        if (idx < 0) {
            idx = 0;
        } else if (idx >= TAB_COUNT) {
            idx = TAB_COUNT - 1;
        }
        return idx;
    }

    private void updateTints() {
        for (int i = 0; i < TAB_COUNT; i++) {
            if (icons[i] != null) {
                icons[i].setTint(i == selectedIndex ? colorOn : colorOff);
            }
        }
        invalidate();
    }

    private void updateContentDescription() {
        setContentDescription(getContext().getString(DESCRIPTIONS[selectedIndex]));
    }

    private void layoutIcons() {
        int h = getHeight();
        for (int i = 0; i < TAB_COUNT; i++) {
            if (icons[i] == null) {
                continue;
            }
            int cx = Math.round(centerX(i));
            int left = cx - iconSize / 2;
            int top = (h - iconSize) / 2;
            icons[i].setBounds(left, top, left + iconSize, top + iconSize);
        }
    }

    private void animateIndicatorTo(float target) {
        if (spring == null) {
            spring = new SpringAnimation(this, INDICATOR_X);
            SpringForce force = new SpringForce(target);
            force.setStiffness(SpringForce.STIFFNESS_MEDIUM);
            force.setDampingRatio(0.72f);
            spring.setSpring(force);
            spring.addEndListener((animation, canceled, value, velocity) ->
                    setLayerType(View.LAYER_TYPE_NONE, null));
        }
        setLayerType(View.LAYER_TYPE_HARDWARE, null);
        spring.animateToFinalPosition(target);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float half = strokeWidth / 2f;
        barRect.set(half, half, w - half, h - half);
        indicatorX = centerX(selectedIndex);
        layoutIcons();
    }

    @Override
    public void onRtlPropertiesChanged(int layoutDirection) {
        super.onRtlPropertiesChanged(layoutDirection);
        if (getWidth() > 0) {
            indicatorX = centerX(selectedIndex);
            layoutIcons();
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float radius = barRect.height() / 2f;
        canvas.drawRoundRect(barRect, radius, radius, barPaint);
        canvas.drawRoundRect(barRect, radius, radius, strokePaint);

        float seg = segmentWidth();
        indicatorRect.set(indicatorX - seg / 2f + indicatorInset, indicatorInset,
                indicatorX + seg / 2f - indicatorInset, getHeight() - indicatorInset);
        float indRadius = indicatorRect.height() / 2f;
        canvas.drawRoundRect(indicatorRect, indRadius, indRadius, indicatorPaint);
        canvas.drawRoundRect(indicatorRect, indRadius, indRadius, indicatorStrokePaint);

        for (int i = 0; i < TAB_COUNT; i++) {
            if (icons[i] != null) {
                icons[i].draw(canvas);
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            return true;
        }
        if (action == MotionEvent.ACTION_UP) {
            int idx = indexAt(event.getX());
            if (idx >= 0) {
                select(idx, true);
            }
            performClick();
            return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (spring != null) {
            spring.cancel();
        }
        super.onDetachedFromWindow();
    }
}
