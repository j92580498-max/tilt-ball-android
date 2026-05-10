package com.cognition.tiltball;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

/**
 * Reads {@link Sensor#TYPE_ACCELEROMETER} and feeds the (x, y) component into
 * {@link World#setTilt}. Filtering is deliberately kept minimal to remain
 * cheap on the MSM7225A — the renderer already smooths motion via Euler
 * integration.
 */
public class SensorBridge implements SensorEventListener {

    private final SensorManager manager;
    private final Sensor accel;
    private final World world;

    public SensorBridge(Context ctx, World world) {
        this.manager = (SensorManager) ctx.getSystemService(Context.SENSOR_SERVICE);
        this.accel = manager == null ? null : manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        this.world = world;
    }

    public void start() {
        if (manager != null && accel != null) {
            manager.registerListener(this, accel, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    public void stop() {
        if (manager != null) {
            manager.unregisterListener(this);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        // Landscape: device X axis -> world +X (right), device Y axis -> world -Z (forward).
        // Magnitude is in m/s^2; we scale into world space to get a comfortable tilt feel.
        float ax = event.values[0];
        float ay = event.values[1];
        world.setTilt(-ay * 0.05f, ax * 0.05f);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No-op: the renderer is tolerant of jitter.
    }
}
