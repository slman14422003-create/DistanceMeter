package com.salman.distancemeter.util;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import androidx.core.content.ContextCompat;

public final class PermissionHelper {

    private PermissionHelper() {
    }

    public static boolean has(Context context, String permission) {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED;
    }

    public static String[] cameraPermissions() {
        return new String[]{Manifest.permission.CAMERA};
    }

    public static String[] locationPermissions() {
        return new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION};
    }

    public static String[] walkPermissions() {
        if (Build.VERSION.SDK_INT >= 29) {
            return new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACTIVITY_RECOGNITION
            };
        }
        return locationPermissions();
    }

    public static boolean hasCamera(Context context) {
        return has(context, Manifest.permission.CAMERA);
    }

    public static boolean hasFineLocation(Context context) {
        return has(context, Manifest.permission.ACCESS_FINE_LOCATION);
    }

    public static boolean hasAnyLocation(Context context) {
        return hasFineLocation(context) || has(context, Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    public static boolean hasStepPermission(Context context) {
        if (Build.VERSION.SDK_INT >= 29) {
            return has(context, Manifest.permission.ACTIVITY_RECOGNITION);
        }
        return true;
    }

    public static void openAppSettings(Context context) {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.fromParts("package", context.getPackageName(), null));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            context.startActivity(intent);
        } catch (RuntimeException e) {
            // no settings screen available
        }
    }

    public static void openLocationSettings(Context context) {
        Intent intent = new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            context.startActivity(intent);
        } catch (RuntimeException e) {
            // no settings screen available
        }
    }
}
