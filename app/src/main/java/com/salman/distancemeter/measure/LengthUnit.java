package com.salman.distancemeter.measure;

public enum LengthUnit {
    M(1.0, 2),
    CM(0.01, 1),
    KM(1000.0, 3),
    MI(1609.344, 3);

    public final double meters;
    public final int decimals;

    LengthUnit(double meters, int decimals) {
        this.meters = meters;
        this.decimals = decimals;
    }

    public double fromMeters(double valueMeters) {
        return valueMeters / meters;
    }

    public double toMeters(double value) {
        return value * meters;
    }

    public LengthUnit nextMeasureUnit() {
        switch (this) {
            case M:
                return CM;
            case CM:
                return KM;
            default:
                return M;
        }
    }

    public static LengthUnit fromName(String name, LengthUnit fallback) {
        if (name == null) {
            return fallback;
        }
        try {
            return valueOf(name);
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
