package com.salman.distancemeter.measure;

public final class KnownObjectDistanceCalculator {

    public static final double DEFAULT_FOCAL_MM = 4.3;
    public static final double DEFAULT_SENSOR_LONG_MM = 5.6;
    public static final double DEFAULT_SENSOR_SHORT_MM = 4.2;

    public static final int SOURCE_MANUAL = 0;
    public static final int SOURCE_CAMERA = 1;
    public static final int SOURCE_DEFAULT = 2;

    private KnownObjectDistanceCalculator() {
    }

    public static final class Focal {
        public final double focalMm;
        public final double sensorMm;
        public final int source;

        public Focal(double focalMm, double sensorMm, int source) {
            this.focalMm = focalMm;
            this.sensorMm = sensorMm;
            this.source = source;
        }
    }

    /**
     * f_px = f_mm * imageHeightPx / sensorHeightMm
     */
    public static double focalPx(double focalMm, double imageHeightPx, double sensorHeightMm) {
        if (Double.isNaN(focalMm) || focalMm <= 0.0 || Double.isNaN(imageHeightPx) || imageHeightPx <= 0.0
                || Double.isNaN(sensorHeightMm) || sensorHeightMm <= 0.0) {
            return Double.NaN;
        }
        return focalMm * imageHeightPx / sensorHeightMm;
    }

    /**
     * Z = f_px * H_real / H_px
     */
    public static CalcResult distance(double focalPx, double realHeightM, double pixelHeight) {
        if (Double.isNaN(focalPx) || focalPx <= 0.0 || Double.isNaN(realHeightM) || realHeightM <= 0.0) {
            return CalcResult.failure(CalcError.INVALID_INPUT);
        }
        if (Double.isNaN(pixelHeight) || pixelHeight < 1.0) {
            return CalcResult.failure(CalcError.MISSING_POINTS);
        }
        return CalcResult.success(focalPx * realHeightM / pixelHeight);
    }

    public static Focal resolve(double manualFocalMm, double manualSensorLongMm,
                                double cameraFocalMm, double cameraSensorLongMm, double cameraSensorShortMm,
                                boolean portraitImage) {
        double autoLong = cameraSensorLongMm > 0.0 ? cameraSensorLongMm : DEFAULT_SENSOR_LONG_MM;
        double autoShort = cameraSensorShortMm > 0.0 ? cameraSensorShortMm : DEFAULT_SENSOR_SHORT_MM;
        double auto = portraitImage ? autoLong : autoShort;
        if (manualFocalMm > 0.0) {
            double sensor = auto;
            if (manualSensorLongMm > 0.0) {
                sensor = portraitImage ? manualSensorLongMm : manualSensorLongMm * 0.75;
            }
            return new Focal(manualFocalMm, sensor, SOURCE_MANUAL);
        }
        if (cameraFocalMm > 0.0 && cameraSensorLongMm > 0.0) {
            return new Focal(cameraFocalMm, auto, SOURCE_CAMERA);
        }
        double def = portraitImage ? DEFAULT_SENSOR_LONG_MM : DEFAULT_SENSOR_SHORT_MM;
        return new Focal(DEFAULT_FOCAL_MM, def, SOURCE_DEFAULT);
    }
}
