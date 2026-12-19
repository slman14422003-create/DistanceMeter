package com.salman.distancemeter.measure;

public final class CalcResult {
    public final boolean ok;
    public final double value;
    public final CalcError error;

    private CalcResult(boolean ok, double value, CalcError error) {
        this.ok = ok;
        this.value = value;
        this.error = error;
    }

    public static CalcResult success(double value) {
        return new CalcResult(true, value, CalcError.NONE);
    }

    public static CalcResult failure(CalcError error) {
        return new CalcResult(false, Double.NaN, error);
    }
}
