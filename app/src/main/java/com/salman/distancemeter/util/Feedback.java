package com.salman.distancemeter.util;

import android.content.Context;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;

public final class Feedback {

    private final Prefs prefs;
    private final Vibrator vibrator;
    private ToneGenerator tone;

    @SuppressWarnings("deprecation")
    public Feedback(Context context) {
        Context app = context.getApplicationContext();
        prefs = new Prefs(app);
        vibrator = (Vibrator) app.getSystemService(Context.VIBRATOR_SERVICE);
    }

    public void click() {
        vibrate(14);
        beep(ToneGenerator.TONE_PROP_BEEP, 60);
    }

    public void success() {
        vibrate(30);
        beep(ToneGenerator.TONE_PROP_ACK, 120);
    }

    public void error() {
        vibrate(60);
        beep(ToneGenerator.TONE_PROP_NACK, 120);
    }

    public void release() {
        if (tone != null) {
            tone.release();
            tone = null;
        }
    }

    @SuppressWarnings("deprecation")
    private void vibrate(int ms) {
        if (!prefs.isVibrationEnabled() || vibrator == null || !vibrator.hasVibrator()) {
            return;
        }
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(ms);
            }
        } catch (RuntimeException e) {
            // vibration not available
        }
    }

    private void beep(int toneType, int durationMs) {
        if (prefs.isMuted()) {
            return;
        }
        try {
            if (tone == null) {
                tone = new ToneGenerator(AudioManager.STREAM_MUSIC, 60);
            }
            tone.startTone(toneType, durationMs);
        } catch (RuntimeException e) {
            tone = null;
        }
    }
}
