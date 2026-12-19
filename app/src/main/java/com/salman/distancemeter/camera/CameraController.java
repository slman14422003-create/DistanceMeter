package com.salman.distancemeter.camera;

import android.content.Context;
import android.hardware.camera2.CameraCharacteristics;
import android.util.SizeF;

import androidx.annotation.NonNull;
import androidx.annotation.OptIn;
import androidx.camera.camera2.interop.Camera2CameraInfo;
import androidx.camera.camera2.interop.ExperimentalCamera2Interop;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LifecycleOwner;

import com.google.common.util.concurrent.ListenableFuture;

import java.util.concurrent.ExecutionException;

public final class CameraController {

    public interface Callback {
        void onStarted(FocalInfo info);

        void onError();
    }

    private ProcessCameraProvider provider;
    private boolean starting;

    public void start(final Context context, final LifecycleOwner owner, final PreviewView previewView,
                      final Callback callback) {
        if (starting) {
            return;
        }
        starting = true;
        final ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(context);
        future.addListener(() -> {
            starting = false;
            try {
                provider = future.get();
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());
                provider.unbindAll();
                Camera camera = provider.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview);
                callback.onStarted(readFocal(camera));
            } catch (ExecutionException | InterruptedException | RuntimeException e) {
                callback.onError();
            }
        }, ContextCompat.getMainExecutor(context));
    }

    public void stop() {
        starting = false;
        if (provider != null) {
            try {
                provider.unbindAll();
            } catch (RuntimeException e) {
                // already released
            }
        }
    }

    @OptIn(markerClass = ExperimentalCamera2Interop.class)
    private static FocalInfo readFocal(@NonNull Camera camera) {
        double focal = 0.0;
        double sensorLong = 0.0;
        double sensorShort = 0.0;
        try {
            Camera2CameraInfo info = Camera2CameraInfo.from(camera.getCameraInfo());
            float[] focals = info.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS);
            SizeF size = info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE);
            if (focals != null && focals.length > 0) {
                focal = focals[0];
            }
            if (size != null) {
                sensorLong = Math.max(size.getWidth(), size.getHeight());
                sensorShort = Math.min(size.getWidth(), size.getHeight());
            }
        } catch (RuntimeException e) {
            focal = 0.0;
            sensorLong = 0.0;
            sensorShort = 0.0;
        }
        return new FocalInfo(focal, sensorLong, sensorShort);
    }
}
