package com.salman.distancemeter.measure;

public final class GroundDistanceCalculator {

    public static final double MIN_ANGLE_DEG = 1.0;

    private GroundDistanceCalculator() {
    }

    /**
     * alphaDeg is the angle of the camera axis below the horizon.
     * d = h / tan(alpha)
     */
    public static CalcResult distance(double phoneHeightM, double alphaDeg) {
        if (Double.isNaN(phoneHeightM) || Double.isInfinite(phoneHeightM) || phoneHeightM <= 0.0
                || Double.isNaN(alphaDeg) || Double.isInfinite(alphaDeg)) {
            return CalcResult.failure(CalcError.INVALID_INPUT);
        }
        if (alphaDeg <= MIN_ANGLE_DEG) {
            return CalcResult.failure(CalcError.ANGLE_TOO_SMALL);
        }
        double d = phoneHeightM / Math.tan(Math.toRadians(alphaDeg));
        if (Double.isNaN(d) || Double.isInfinite(d) || d < 0.0) {
            return CalcResult.failure(CalcError.INVALID_INPUT);
        }
        return CalcResult.success(d);
    }

    /**
     * Converts the signed elevation of the camera axis (positive up) plus the
     * calibration correction into the angle below the horizon.
     */
    public static double alphaFromElevation(double elevationDeg, double correctionDeg) {
        return -(elevationDeg + correctionDeg);
    }
}
