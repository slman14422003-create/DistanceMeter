package com.salman.distancemeter.ui;

import android.graphics.Bitmap;

import androidx.lifecycle.ViewModel;

import com.salman.distancemeter.measure.LengthUnit;
import com.salman.distancemeter.measure.MeasureMode;

import java.util.ArrayList;
import java.util.List;

public class MeasureViewModel extends ViewModel {

    public boolean initialized;
    public MeasureMode mode = MeasureMode.ANGLE;
    public LengthUnit unit = LengthUnit.M;
    public boolean frozen;
    public double frozenElevation = Double.NaN;
    public double topAngle = Double.NaN;
    public double baseAngle = Double.NaN;
    public Bitmap bitmap;
    public final float[] points = new float[8];
    public int refChoice;
    public String phoneHeightText = "";
    public String distanceText = "";
    public String refMmText = "";
    public String objectHeightText = "";
    public final List<String> pinned = new ArrayList<>();
    public final double[] ptAlpha = new double[2];
    public final double[] ptAzimuth = new double[2];
    public int ptCount;
    public int arCount;
    public double arDistance = Double.NaN;
    public boolean arTracking;
    public boolean arFailed;

    public MeasureViewModel() {
        resetPoints();
    }

    public void resetPoints() {
        points[0] = 0.30f;
        points[1] = 0.35f;
        points[2] = 0.70f;
        points[3] = 0.35f;
        points[4] = 0.30f;
        points[5] = 0.65f;
        points[6] = 0.70f;
        points[7] = 0.65f;
        if (mode == MeasureMode.KNOWN) {
            setKnownPoints();
        }
    }

    public void setKnownPoints() {
        points[0] = 0.50f;
        points[1] = 0.30f;
        points[2] = 0.50f;
        points[3] = 0.70f;
    }

    public void resetWorking() {
        frozen = false;
        frozenElevation = Double.NaN;
        topAngle = Double.NaN;
        baseAngle = Double.NaN;
        bitmap = null;
        ptCount = 0;
        arCount = 0;
        arDistance = Double.NaN;
        resetPoints();
    }
}
