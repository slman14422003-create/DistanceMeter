package com.salman.distancemeter.sensors;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

import com.salman.distancemeter.measure.LowPassFilter;
import com.salman.distancemeter.measure.TiltMath;

public final class TiltSensor implements SensorEventListener {

    public interface Listener {
        void onElevation(double elevationDeg);
    }

    private static final long MIN_INTERVAL_NS = 30_000_000L;

    private final SensorManager sensorManager;
    private final Sensor sensor;
    private final LowPassFilter filter = new LowPassFilter(0.15);
    private Listener listener;
    private long lastEventNs;
    private double elevation = Double.NaN;

    public TiltSensor(Context context) {
        sensorManager = (SensorManager) context.getApplicationContext().getSystemService(Context.SENSOR_SERVICE);
        Sensor s = null;
        if (sensorManager != null) {
            s = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY);
            if (s == null) {
                s = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            }
        }
        sensor = s;
    }

    public boolean isAvailable() {
        return sensor != null;
    }

    public double getElevation() {
        return elevation;
    }

    public void start(Listener l) {
        listener = l;
        if (sensor == null || sensorManager == null) {
            return;
        }
        filter.reset();
        lastEventNs = 0L;
        sensorManager.unregisterListener(this);
        sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME);
    }

    public void stop() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
        listener = null;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.values == null || event.values.length < 3) {
            return;
        }
        double[] f = filter.apply(event.values[0], event.values[1], event.values[2]);
        elevation = TiltMath.elevationDeg(f[0], f[1], f[2]);
        if (event.timestamp - lastEventNs < MIN_INTERVAL_NS) {
            return;
        }
        lastEventNs = event.timestamp;
        Listener l = listener;
        if (l != null && !Double.isNaN(elevation)) {
            l.onElevation(elevation);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }
}
