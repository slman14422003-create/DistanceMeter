package com.salman.distancemeter.util;

import android.content.Context;

import com.salman.distancemeter.R;
import com.salman.distancemeter.measure.LengthUnit;

import java.util.Locale;

public final class UnitFormatter {

    public static final String DASH = "\u2014";

    private UnitFormatter() {
    }

    public static String number(double meters, LengthUnit unit) {
        if (Double.isNaN(meters) || Double.isInfinite(meters)) {
            return DASH;
        }
        return String.format(Locale.US, "%." + unit.decimals + "f", unit.fromMeters(meters));
    }

    public static String symbol(Context context, LengthUnit unit) {
        switch (unit) {
            case CM:
                return context.getString(R.string.unit_cm);
            case KM:
                return context.getString(R.string.unit_km);
            case MI:
                return context.getString(R.string.unit_mi);
            default:
                return context.getString(R.string.unit_m);
        }
    }

    public static String withUnit(Context context, double meters, LengthUnit unit) {
        if (Double.isNaN(meters) || Double.isInfinite(meters)) {
            return DASH;
        }
        return number(meters, unit) + " " + symbol(context, unit);
    }

    public static String auto(Context context, double meters) {
        if (Double.isNaN(meters) || Double.isInfinite(meters)) {
            return DASH;
        }
        if (Math.abs(meters) >= 1000.0) {
            return withUnit(context, meters, LengthUnit.KM);
        }
        return withUnit(context, meters, LengthUnit.M);
    }

    public static String area(Context context, double squareMeters) {
        if (Double.isNaN(squareMeters) || Double.isInfinite(squareMeters)) {
            return DASH;
        }
        return String.format(Locale.US, "%.1f", squareMeters) + " " + context.getString(R.string.unit_sqm);
    }

    public static String hectares(Context context, double squareMeters) {
        if (Double.isNaN(squareMeters) || Double.isInfinite(squareMeters)) {
            return DASH;
        }
        return String.format(Locale.US, "%.4f", squareMeters / 10000.0) + " " + context.getString(R.string.unit_ha);
    }
}
