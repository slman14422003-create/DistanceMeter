package com.salman.distancemeter.sensors;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

public final class StepSensor implements SensorEventListener {

    public interface Listener {
        void onSteps(int delta);
    }

    private final SensorManager sensorManager;
    private final Sensor sensor;
    private final boolean usingCounter;
    private Listener listener;
    private float lastCounterValue = -1f;

    public StepSensor(Context context) {
        sensorManager = (SensorManager) context.getApplicationContext().getSystemService(Context.SENSOR_SERVICE);
        Sensor s = null;
        boolean counter = false;
        if (sensorManager != null) {
            s = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
            if (s != null) {
                counter = true;
            } else {
                s = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR);
            }
        }
        sensor = s;
        usingCounter = counter;
    }

    public boolean isAvailable() {
        return sensor != null;
    }

    public boolean start(Listener l) {
        listener = l;
        lastCounterValue = -1f;
        if (sensor == null || sensorManager == null) {
            return false;
        }
        sensorManager.unregisterListener(this);
        try {
            return sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI);
        } catch (SecurityException e) {
            return false;
        }
    }

    public void stop() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
        listener = null;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        Listener l = listener;
        if (l == null || event.values == null || event.values.length < 1) {
            return;
        }
        if (usingCounter) {
            float value = event.values[0];
            if (lastCounterValue < 0f) {
                lastCounterValue = value;
                return;
            }
            int delta = (int) (value - lastCounterValue);
            lastCounterValue = value;
            if (delta > 0) {
                l.onSteps(delta);
            }
        } else {
            l.onSteps(1);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }
}
