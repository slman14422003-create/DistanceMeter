package com.salman.distancemeter.sensors;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

import com.salman.distancemeter.measure.LowPassFilter;
import com.salman.distancemeter.measure.TiltMath;

/**
 * Compass heading of the back camera axis, in degrees clockwise from north.
 */
public final class HeadingSensor implements SensorEventListener {

    private final SensorManager sensorManager;
    private final Sensor sensor;
    private final LowPassFilter filter = new LowPassFilter(0.15);
    private final float[] rotation = new float[9];
    private double heading = Double.NaN;

    public HeadingSensor(Context context) {
        sensorManager = (SensorManager) context.getApplicationContext().getSystemService(Context.SENSOR_SERVICE);
        sensor = sensorManager == null ? null : sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
    }

    public boolean isAvailable() {
        return sensor != null;
    }

    public double getHeading() {
        return heading;
    }

    public void start() {
        if (sensor == null || sensorManager == null) {
            return;
        }
        filter.reset();
        sensorManager.unregisterListener(this);
        sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI);
    }

    public void stop() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        SensorManager.getRotationMatrixFromVector(rotation, event.values);
        // Back camera axis is -Z of the device; in world coordinates (x east, y north, z up)
        double vx = -rotation[2];
        double vy = -rotation[5];
        double vz = -rotation[8];
        double[] f = filter.apply(vx, vy, vz);
        heading = TiltMath.azimuthDeg(f[0], f[1]);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }
}
