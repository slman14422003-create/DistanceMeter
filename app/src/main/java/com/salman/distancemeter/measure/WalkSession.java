package com.salman.distancemeter.measure;

public final class WalkSession {

    public enum State {
        IDLE,
        RUNNING,
        PAUSED,
        FINISHED
    }

    public enum Mode {
        DISTANCE,
        AREA
    }

    private State state = State.IDLE;
    private Mode mode = Mode.DISTANCE;
    private final PathAccumulator path = new PathAccumulator();
    private int steps;

    public State getState() {
        return state;
    }

    public Mode getMode() {
        return mode;
    }

    public void setMode(Mode mode) {
        this.mode = mode;
    }

    public void start() {
        reset();
        state = State.RUNNING;
    }

    public void pause() {
        if (state == State.RUNNING) {
            state = State.PAUSED;
            path.markGap();
        }
    }

    public void resume() {
        if (state == State.PAUSED) {
            state = State.RUNNING;
            path.markGap();
        }
    }

    public void finish() {
        if (state == State.RUNNING || state == State.PAUSED) {
            state = State.FINISHED;
        }
    }

    public void reset() {
        state = State.IDLE;
        path.reset();
        steps = 0;
    }

    public PathAccumulator.Result onLocation(double lat, double lon, double accuracyM, long timeMs) {
        if (state != State.RUNNING) {
            return PathAccumulator.Result.TOO_CLOSE;
        }
        return path.add(lat, lon, accuracyM, timeMs);
    }

    public void onSteps(int delta) {
        if (state == State.RUNNING && delta > 0) {
            steps += delta;
        }
    }

    public int getSteps() {
        return steps;
    }

    public double getGpsDistanceMeters() {
        return path.getDistanceMeters();
    }

    public double getStepDistanceMeters(double stepLengthM) {
        return steps * stepLengthM;
    }

    /**
     * Difference of the step based distance relative to the GPS distance, in percent.
     * NaN when there is not enough data.
     */
    public double getDifferencePercent(double stepLengthM) {
        double gps = path.getDistanceMeters();
        if (gps < 5.0 || steps <= 0) {
            return Double.NaN;
        }
        return (getStepDistanceMeters(stepLengthM) - gps) / gps * 100.0;
    }

    public int getPointCount() {
        return path.getCount();
    }

    public double getAreaSquareMeters() {
        return path.areaSquareMeters();
    }

    public String encodePoints() {
        return path.encode();
    }

    public void restore(State state, Mode mode, int steps, double distance, String encodedPoints) {
        this.state = state;
        this.mode = mode;
        this.steps = steps;
        path.restore(distance, encodedPoints);
    }
}
