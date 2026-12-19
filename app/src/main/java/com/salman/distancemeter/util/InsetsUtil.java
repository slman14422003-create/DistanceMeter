package com.salman.distancemeter.util;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public final class InsetsUtil {

    private InsetsUtil() {
    }

    public static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    /**
     * Adds the system bar insets (and optionally the keyboard) to the original padding of the view,
     * plus the given extra amounts.
     */
    public static void applyPadding(final View view, final int extraTopPx, final int extraBottomPx,
                                    final boolean includeIme) {
        final int left = view.getPaddingLeft();
        final int top = view.getPaddingTop();
        final int right = view.getPaddingRight();
        final int bottom = view.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            int bottomInset = bars.bottom;
            if (includeIme) {
                Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
                bottomInset = Math.max(bottomInset, ime.bottom);
            }
            v.setPadding(left + bars.left, top + extraTopPx + bars.top,
                    right + bars.right, bottom + extraBottomPx + bottomInset);
            return insets;
        });
        ViewCompat.requestApplyInsets(view);
    }

    /**
     * Adds the bottom system bar inset to the bottom margin of the view.
     */
    public static void applyBottomMargin(final View view) {
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        if (!(lp instanceof ViewGroup.MarginLayoutParams)) {
            return;
        }
        final int baseBottom = ((ViewGroup.MarginLayoutParams) lp).bottomMargin;
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
            int target = baseBottom + bars.bottom;
            if (params.bottomMargin != target) {
                params.bottomMargin = target;
                v.setLayoutParams(params);
            }
            return insets;
        });
        ViewCompat.requestApplyInsets(view);
    }
}
