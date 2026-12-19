package com.salman.distancemeter.util;

import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

public final class GlassUtil {

    private static final float BLUR_RADIUS_PX = 28f;

    private GlassUtil() {
    }

    /**
     * Real blur of the given view on API 31+ (RenderEffect); a dimmed, semi transparent fallback below.
     */
    public static void setBackdropBlur(View target, boolean enabled) {
        if (target == null) {
            return;
        }
        if (Build.VERSION.SDK_INT >= 31) {
            if (enabled) {
                target.setRenderEffect(RenderEffect.createBlurEffect(BLUR_RADIUS_PX, BLUR_RADIUS_PX,
                        Shader.TileMode.CLAMP));
            } else {
                target.setRenderEffect(null);
            }
        } else {
            target.animate().alpha(enabled ? 0.35f : 1f).setDuration(180).withLayer().start();
        }
    }

    /**
     * Blurs the content behind a dialog window on API 31+. Does nothing on older versions.
     */
    public static void blurBehindWindow(Window window, int radiusPx) {
        if (window == null || Build.VERSION.SDK_INT < 31) {
            return;
        }
        try {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
            WindowManager.LayoutParams lp = window.getAttributes();
            lp.setBlurBehindRadius(radiusPx);
            window.setAttributes(lp);
        } catch (RuntimeException e) {
            // blur not supported on this device
        }
    }
}
