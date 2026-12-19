package com.salman.distancemeter.measure;

public final class GroundPointsCalculator {

    private GroundPointsCalculator() {
    }

    /**
     * Fallback without ARCore: each point is on the ground at distance h / tan(alpha) in the
     * compass direction azimuth. Returns the straight distance between the two ground points.
     */
    public static CalcResult distance(double phoneHeightM, double alpha1Deg, double azimuth1Deg,
                                      double alpha2Deg, double azimuth2Deg) {
        CalcResult d1 = GroundDistanceCalculator.distance(phoneHeightM, alpha1Deg);
        if (!d1.ok) {
            return d1;
        }
        CalcResult d2 = GroundDistanceCalculator.distance(phoneHeightM, alpha2Deg);
        if (!d2.ok) {
            return d2;
        }
        double a1 = Math.toRadians(azimuth1Deg);
        double a2 = Math.toRadians(azimuth2Deg);
        double x1 = d1.value * Math.sin(a1);
        double y1 = d1.value * Math.cos(a1);
        double x2 = d2.value * Math.sin(a2);
        double y2 = d2.value * Math.cos(a2);
        return CalcResult.success(Math.hypot(x1 - x2, y1 - y2));
    }
}
