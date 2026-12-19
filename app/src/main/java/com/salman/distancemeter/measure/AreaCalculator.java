package com.salman.distancemeter.measure;

public final class AreaCalculator {

    private AreaCalculator() {
    }

    /**
     * Local equirectangular projection around the first point followed by the shoelace formula.
     * Returns NaN when fewer than three points are supplied.
     */
    public static double areaSquareMeters(double[] lats, double[] lons, int count) {
        if (lats == null || lons == null || count < 3 || lats.length < count || lons.length < count) {
            return Double.NaN;
        }
        double lat0 = 0.0;
        for (int i = 0; i < count; i++) {
            lat0 += lats[i];
        }
        lat0 /= count;
        double lon0 = lons[0];
        double cosLat0 = Math.cos(Math.toRadians(lat0));
        double[] xs = new double[count];
        double[] ys = new double[count];
        for (int i = 0; i < count; i++) {
            xs[i] = GeoMath.EARTH_RADIUS_M * Math.toRadians(lons[i] - lon0) * cosLat0;
            ys[i] = GeoMath.EARTH_RADIUS_M * Math.toRadians(lats[i] - lats[0]);
        }
        double sum = 0.0;
        for (int i = 0; i < count; i++) {
            int j = (i + 1) % count;
            sum += xs[i] * ys[j] - xs[j] * ys[i];
        }
        return Math.abs(sum) / 2.0;
    }

    public static double toHectares(double squareMeters) {
        return squareMeters / 10000.0;
    }
}
