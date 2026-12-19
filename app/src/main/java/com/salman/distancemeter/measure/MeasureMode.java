package com.salman.distancemeter.measure;

public enum MeasureMode {
    ANGLE,
    HEIGHT,
    REFERENCE,
    KNOWN,
    POINTS;

    public boolean isPhotoMode() {
        return this == REFERENCE || this == KNOWN;
    }

    public static MeasureMode fromIndex(int index) {
        MeasureMode[] all = values();
        if (index < 0 || index >= all.length) {
            return ANGLE;
        }
        return all[index];
    }
}
