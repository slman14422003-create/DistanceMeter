package com.salman.distancemeter.measure;

public final class LowPassFilter {

    private final double alpha;
    private final double[] state = new double[3];
    private boolean initialized;

    public LowPassFilter(double alpha) {
        this.alpha = alpha;
    }

    public void reset() {
        initialized = false;
    }

    /**
     * Returns an internal array that is reused between calls.
     */
    public double[] apply(double x, double y, double z) {
        if (!initialized) {
            state[0] = x;
            state[1] = y;
            state[2] = z;
            initialized = true;
        } else {
            state[0] += alpha * (x - state[0]);
            state[1] += alpha * (y - state[1]);
            state[2] += alpha * (z - state[2]);
        }
        return state;
    }
}
