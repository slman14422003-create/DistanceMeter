package com.salman.distancemeter.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;

import com.salman.distancemeter.R;
import com.salman.distancemeter.databinding.ViewPermissionGateBinding;
import com.salman.distancemeter.util.GlassUtil;

public class PermissionGateView extends FrameLayout {

    public interface Listener {
        void onGrantClicked();

        void onOpenSettingsClicked();

        void onDismissClicked();
    }

    private final ViewPermissionGateBinding binding;
    private Listener listener;
    private View blurTarget;

    public PermissionGateView(@NonNull Context context) {
        this(context, null);
    }

    public PermissionGateView(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public PermissionGateView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        binding = ViewPermissionGateBinding.inflate(LayoutInflater.from(context), this, true);
        setBackgroundColor(ContextCompat.getColor(context, R.color.scrim));
        setClickable(true);
        setFocusable(true);
        binding.btnGateGrant.setOnClickListener(v -> {
            if (listener != null) {
                listener.onGrantClicked();
            }
        });
        binding.btnGateSettings.setOnClickListener(v -> {
            if (listener != null) {
                listener.onOpenSettingsClicked();
            }
        });
        binding.btnGateDismiss.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDismissClicked();
            }
        });
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setBlurTarget(View target) {
        blurTarget = target;
    }

    public void setContent(@StringRes int titleRes, @StringRes int messageRes, boolean dismissible) {
        binding.gateTitle.setText(titleRes);
        binding.gateMessage.setText(messageRes);
        binding.btnGateDismiss.setVisibility(dismissible ? View.VISIBLE : View.GONE);
    }

    public boolean isGateVisible() {
        return getVisibility() == View.VISIBLE;
    }

    public void showGate() {
        if (getVisibility() == View.VISIBLE) {
            return;
        }
        animate().cancel();
        setAlpha(0f);
        setVisibility(View.VISIBLE);
        animate().alpha(1f).setDuration(180).withLayer().start();
        GlassUtil.setBackdropBlur(blurTarget, true);
    }

    public void hideGate() {
        if (getVisibility() != View.VISIBLE) {
            return;
        }
        GlassUtil.setBackdropBlur(blurTarget, false);
        animate().alpha(0f).setDuration(140).withLayer().withEndAction(() -> setVisibility(View.GONE)).start();
    }
}
