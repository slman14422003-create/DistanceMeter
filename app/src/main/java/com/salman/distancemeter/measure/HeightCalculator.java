package com.salman.distancemeter.measure;

public final class HeightCalculator {

    private HeightCalculator() {
    }

    /**
     * H = D * (tan a + tan b)
     * a: angle of the top above the horizon.
     * b: angle of the base below the horizon. If the base is above eye level, b is negative.
     */
    public static CalcResult height(double distanceM, double topAngleDeg, double baseBelowDeg) {
        if (Double.isNaN(distanceM) || Double.isInfinite(distanceM) || distanceM <= 0.0
                || Double.isNaN(topAngleDeg) || Double.isNaN(baseBelowDeg)) {
            return CalcResult.failure(CalcError.INVALID_INPUT);
        }
        if (Math.abs(topAngleDeg) >= 89.9 || Math.abs(baseBelowDeg) >= 89.9) {
            return CalcResult.failure(CalcError.INVALID_INPUT);
        }
        double h = distanceM * (Math.tan(Math.toRadians(topAngleDeg)) + Math.tan(Math.toRadians(baseBelowDeg)));
        if (Double.isNaN(h) || Double.isInfinite(h) || h <= 0.0) {
            return CalcResult.failure(CalcError.NON_POSITIVE_RESULT);
        }
        return CalcResult.success(h);
    }

    public static double topFromElevation(double elevationDeg, double correctionDeg) {
        return elevationDeg + correctionDeg;
    }

    public static double baseBelowFromElevation(double elevationDeg, double correctionDeg) {
        return -(elevationDeg + correctionDeg);
    }
}
