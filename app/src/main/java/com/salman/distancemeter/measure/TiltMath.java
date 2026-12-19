package com.salman.distancemeter.measure;

public final class TiltMath {

    private TiltMath() {
    }

    /**
     * (ux, uy, uz) is the "up" direction in device coordinates (as reported by the gravity sensor).
     * The back camera axis is -Z, so elevation = asin(-uz / |u|), positive when looking above the horizon.
     */
    public static double elevationDeg(double ux, double uy, double uz) {
        double n = Math.sqrt(ux * ux + uy * uy + uz * uz);
        if (n < 1e-6) {
            return Double.NaN;
        }
        double s = -uz / n;
        if (s > 1.0) {
            s = 1.0;
        } else if (s < -1.0) {
            s = -1.0;
        }
        return Math.toDegrees(Math.asin(s));
    }
}
