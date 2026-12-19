package com.salman.distancemeter.camera;

public final class FocalInfo {

    public final double focalMm;
    public final double sensorLongMm;
    public final double sensorShortMm;

    public FocalInfo(double focalMm, double sensorLongMm, double sensorShortMm) {
        this.focalMm = focalMm;
        this.sensorLongMm = sensorLongMm;
        this.sensorShortMm = sensorShortMm;
    }

    public boolean isUsable() {
        return focalMm > 0.0 && sensorLongMm > 0.0;
    }
}
