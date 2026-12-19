package com.salman.distancemeter.measure;

public final class ReferenceScaleCalculator {

    public static final double BANK_CARD_MM = 85.60;

    private ReferenceScaleCalculator() {
    }

    /**
     * length = objectPixels * (referenceRealMm / referencePixels), result in millimetres.
     */
    public static CalcResult lengthMm(double referenceRealMm, double referencePixels, double objectPixels) {
        if (Double.isNaN(referenceRealMm) || referenceRealMm <= 0.0
                || Double.isNaN(referencePixels) || referencePixels <= 0.5
                || Double.isNaN(objectPixels) || objectPixels < 0.0) {
            return CalcResult.failure(CalcError.INVALID_INPUT);
        }
        return CalcResult.success(objectPixels * (referenceRealMm / referencePixels));
    }
}
