package com.salman.distancemeter.measure;

public final class PathAccumulator {

    public static final double MAX_ACCURACY_M = 25.0;
    public static final double MIN_MOVE_M = 2.0;
    public static final double MAX_SPEED_MS = 15.0;
    public static final int MAX_CONSECUTIVE_JUMPS = 5;

    public enum Result {
        ACCEPTED,
        POOR_ACCURACY,
        TOO_CLOSE,
        JUMP
    }

    private double[] lats = new double[64];
    private double[] lons = new double[64];
    private int count;
    private double distance;
    private long lastTimeMs;
    private int jumps;
    private boolean needAnchor;

    public void reset() {
        count = 0;
        distance = 0.0;
        lastTimeMs = 0L;
        jumps = 0;
        needAnchor = false;
    }

    /**
     * Call after a pause so that the gap between the last point before the pause
     * and the first point after it is not added to the distance.
     */
    public void markGap() {
        needAnchor = true;
    }

    public Result add(double lat, double lon, double accuracyM, long timeMs) {
        if (Double.isNaN(accuracyM) || accuracyM > MAX_ACCURACY_M) {
            return Result.POOR_ACCURACY;
        }
        if (count == 0) {
            append(lat, lon);
            lastTimeMs = timeMs;
            needAnchor = false;
            return Result.ACCEPTED;
        }
        double d = GeoMath.haversineMeters(lats[count - 1], lons[count - 1], lat, lon);
        double minMove = Math.max(MIN_MOVE_M, accuracyM * 0.4);
        if (d < minMove) {
            return Result.TOO_CLOSE;
        }
        if (needAnchor) {
            append(lat, lon);
            lastTimeMs = timeMs;
            needAnchor = false;
            jumps = 0;
            return Result.ACCEPTED;
        }
        long dt = timeMs - lastTimeMs;
        if (dt > 0L && d / (dt / 1000.0) > MAX_SPEED_MS) {
            jumps++;
            if (jumps >= MAX_CONSECUTIVE_JUMPS) {
                append(lat, lon);
                lastTimeMs = timeMs;
                jumps = 0;
                return Result.ACCEPTED;
            }
            return Result.JUMP;
        }
        distance += d;
        append(lat, lon);
        lastTimeMs = timeMs;
        jumps = 0;
        return Result.ACCEPTED;
    }

    private void append(double lat, double lon) {
        if (count == lats.length) {
            double[] nl = new double[count * 2];
            double[] no = new double[count * 2];
            System.arraycopy(lats, 0, nl, 0, count);
            System.arraycopy(lons, 0, no, 0, count);
            lats = nl;
            lons = no;
        }
        lats[count] = lat;
        lons[count] = lon;
        count++;
    }

    public double getDistanceMeters() {
        return distance;
    }

    public int getCount() {
        return count;
    }

    public double areaSquareMeters() {
        return AreaCalculator.areaSquareMeters(lats, lons, count);
    }

    public String encode() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                sb.append(';');
            }
            sb.append(Double.toString(lats[i])).append(',').append(Double.toString(lons[i]));
        }
        return sb.toString();
    }

    public void restore(double distanceMeters, String encoded) {
        reset();
        distance = distanceMeters;
        needAnchor = true;
        if (encoded == null || encoded.isEmpty()) {
            return;
        }
        String[] items = encoded.split(";");
        for (String item : items) {
            String[] parts = item.split(",");
            if (parts.length != 2) {
                continue;
            }
            try {
                append(Double.parseDouble(parts[0]), Double.parseDouble(parts[1]));
            } catch (NumberFormatException e) {
                // skip malformed point
            }
        }
    }
}
