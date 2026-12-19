package com.salman.distancemeter.ui;

import androidx.lifecycle.ViewModel;

import com.salman.distancemeter.measure.WalkSession;

public class WalkViewModel extends ViewModel {

    public final WalkSession session = new WalkSession();
    public boolean restored;
    public boolean autoPaused;
    public double lastAccuracy = Double.NaN;
    public boolean gpsEnabled = true;
}
