package com.salman.distancemeter.ar;

import android.content.Context;

import com.google.ar.core.ArCoreApk;

public final class ArSupport {

    private ArSupport() {
    }

    public static boolean isSupported(Context context) {
        try {
            ArCoreApk.Availability a = ArCoreApk.getInstance().checkAvailability(context);
            return a == ArCoreApk.Availability.SUPPORTED_INSTALLED
                    || a == ArCoreApk.Availability.SUPPORTED_APK_TOO_OLD
                    || a == ArCoreApk.Availability.SUPPORTED_NOT_INSTALLED;
        } catch (Throwable t) {
            return false;
        }
    }
}
