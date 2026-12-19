package com.salman.distancemeter.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.salman.distancemeter.measure.LengthUnit;

public final class Prefs {

    public static final String LANG_SYSTEM = "system";
    public static final String LANG_EN = "en";
    public static final String LANG_AR = "ar";

    public static final String KEY_LANGUAGE = "language";
    public static final String KEY_DEFAULT_UNIT = "default_unit";
    public static final String KEY_MUTE = "mute";
    public static final String KEY_VIBRATE = "vibrate";
    public static final String KEY_KEEP_SCREEN = "keep_screen";
    public static final String KEY_PHONE_HEIGHT = "phone_height";
    public static final String KEY_STEP_LENGTH = "step_length";
    public static final String KEY_ANGLE_CORRECTION = "angle_correction";
    public static final String KEY_FOCAL_MM = "focal_mm";
    public static final String KEY_SENSOR_MM = "sensor_mm";
    public static final String KEY_TAB = "tab";
    public static final String KEY_MEASURE_MODE = "measure_mode";
    public static final String KEY_REF_CHOICE = "ref_choice";
    public static final String KEY_REF_MM = "ref_mm";
    public static final String KEY_DISTANCE_D = "distance_d";
    public static final String KEY_OBJECT_HEIGHT = "object_height";
    public static final String KEY_FAR_LAT_A = "far_lat_a";
    public static final String KEY_FAR_LON_A = "far_lon_a";
    public static final String KEY_FAR_LAT_B = "far_lat_b";
    public static final String KEY_FAR_LON_B = "far_lon_b";
    public static final String KEY_FAR_UNIT = "far_unit";
    public static final String KEY_WALK_STATE = "walk_state";
    public static final String KEY_WALK_MODE = "walk_mode";
    public static final String KEY_WALK_STEPS = "walk_steps";
    public static final String KEY_WALK_DISTANCE = "walk_distance";
    public static final String KEY_WALK_POINTS = "walk_points";
    public static final String KEY_HISTORY = "history_json";

    public static final double DEFAULT_PHONE_HEIGHT_M = 1.5;
    public static final double DEFAULT_STEP_LENGTH_M = 0.75;

    private static final String FILE_NAME = "distance_meter_prefs";

    private final SharedPreferences sp;

    public Prefs(Context context) {
        sp = context.getApplicationContext().getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE);
    }

    public String getString(String key, String def) {
        return sp.getString(key, def);
    }

    public void putString(String key, String value) {
        sp.edit().putString(key, value).apply();
    }

    public int getInt(String key, int def) {
        return sp.getInt(key, def);
    }

    public void putInt(String key, int value) {
        sp.edit().putInt(key, value).apply();
    }

    public boolean getBoolean(String key, boolean def) {
        return sp.getBoolean(key, def);
    }

    public void putBoolean(String key, boolean value) {
        sp.edit().putBoolean(key, value).apply();
    }

    public double getDouble(String key, double def) {
        return Double.longBitsToDouble(sp.getLong(key, Double.doubleToRawLongBits(def)));
    }

    public void putDouble(String key, double value) {
        sp.edit().putLong(key, Double.doubleToRawLongBits(value)).apply();
    }

    public String getLanguage() {
        return getString(KEY_LANGUAGE, LANG_SYSTEM);
    }

    public void setLanguage(String lang) {
        putString(KEY_LANGUAGE, lang);
    }

    public LengthUnit getDefaultUnit() {
        return LengthUnit.fromName(getString(KEY_DEFAULT_UNIT, LengthUnit.M.name()), LengthUnit.M);
    }

    public void setDefaultUnit(LengthUnit unit) {
        putString(KEY_DEFAULT_UNIT, unit.name());
    }

    public boolean isMuted() {
        return getBoolean(KEY_MUTE, false);
    }

    public void setMuted(boolean muted) {
        putBoolean(KEY_MUTE, muted);
    }

    public boolean isVibrationEnabled() {
        return getBoolean(KEY_VIBRATE, true);
    }

    public void setVibrationEnabled(boolean enabled) {
        putBoolean(KEY_VIBRATE, enabled);
    }

    public boolean isKeepScreenOn() {
        return getBoolean(KEY_KEEP_SCREEN, true);
    }

    public void setKeepScreenOn(boolean keep) {
        putBoolean(KEY_KEEP_SCREEN, keep);
    }

    public double getPhoneHeight() {
        return getDouble(KEY_PHONE_HEIGHT, DEFAULT_PHONE_HEIGHT_M);
    }

    public double getStepLength() {
        return getDouble(KEY_STEP_LENGTH, DEFAULT_STEP_LENGTH_M);
    }

    public double getAngleCorrection() {
        return getDouble(KEY_ANGLE_CORRECTION, 0.0);
    }

    public double getManualFocalMm() {
        return getDouble(KEY_FOCAL_MM, 0.0);
    }

    public double getManualSensorMm() {
        return getDouble(KEY_SENSOR_MM, 0.0);
    }

    public void saveCalibration(double phoneHeightM, double stepLengthM, double angleCorrectionDeg,
                                double focalMm, double sensorMm) {
        sp.edit()
                .putLong(KEY_PHONE_HEIGHT, Double.doubleToRawLongBits(phoneHeightM))
                .putLong(KEY_STEP_LENGTH, Double.doubleToRawLongBits(stepLengthM))
                .putLong(KEY_ANGLE_CORRECTION, Double.doubleToRawLongBits(angleCorrectionDeg))
                .putLong(KEY_FOCAL_MM, Double.doubleToRawLongBits(focalMm))
                .putLong(KEY_SENSOR_MM, Double.doubleToRawLongBits(sensorMm))
                .apply();
    }

    public void resetCalibration() {
        saveCalibration(DEFAULT_PHONE_HEIGHT_M, DEFAULT_STEP_LENGTH_M, 0.0, 0.0, 0.0);
    }
}
