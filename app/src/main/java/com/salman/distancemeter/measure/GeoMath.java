package com.salman.distancemeter.measure;

public final class GeoMath {

    public static final double EARTH_RADIUS_M = 6371008.8;

    private GeoMath() {
    }

    public static boolean isValidLatitude(double lat) {
        return !Double.isNaN(lat) && lat >= -90.0 && lat <= 90.0;
    }

    public static boolean isValidLongitude(double lon) {
        return !Double.isNaN(lon) && lon >= -180.0 && lon <= 180.0;
    }

    public static double haversineMeters(double lat1, double lon1, double lat2, double lon2) {
        double p1 = Math.toRadians(lat1);
        double p2 = Math.toRadians(lat2);
        double dp = p2 - p1;
        double dl = Math.toRadians(lon2 - lon1);
        double sdp = Math.sin(dp / 2.0);
        double sdl = Math.sin(dl / 2.0);
        double a = sdp * sdp + Math.cos(p1) * Math.cos(p2) * sdl * sdl;
        if (a > 1.0) {
            a = 1.0;
        }
        double c = 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(1.0 - a));
        return EARTH_RADIUS_M * c;
    }

    /**
     * Initial bearing from point 1 to point 2 in degrees, 0..360 clockwise from true north.
     */
    public static double initialBearingDeg(double lat1, double lon1, double lat2, double lon2) {
        double p1 = Math.toRadians(lat1);
        double p2 = Math.toRadians(lat2);
        double dl = Math.toRadians(lon2 - lon1);
        double y = Math.sin(dl) * Math.cos(p2);
        double x = Math.cos(p1) * Math.sin(p2) - Math.sin(p1) * Math.cos(p2) * Math.cos(dl);
        double b = Math.toDegrees(Math.atan2(y, x));
        b = (b + 360.0) % 360.0;
        return b;
    }

    /**
     * Index 0..15 of the 16-point compass rose, 0 = N, 4 = E, 8 = S, 12 = W.
     */
    public static int compassIndex(double bearingDeg) {
        double b = ((bearingDeg % 360.0) + 360.0) % 360.0;
        return (int) Math.floor((b + 11.25) / 22.5) % 16;
    }
}
