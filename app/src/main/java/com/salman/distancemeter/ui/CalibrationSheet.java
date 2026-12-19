package com.salman.distancemeter.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.salman.distancemeter.R;
import com.salman.distancemeter.databinding.SheetCalibrationBinding;
import com.salman.distancemeter.sensors.TiltSensor;
import com.salman.distancemeter.util.GlassUtil;
import com.salman.distancemeter.util.InsetsUtil;
import com.salman.distancemeter.util.NumberParser;
import com.salman.distancemeter.util.Prefs;

import java.util.Locale;

public class CalibrationSheet extends BottomSheetDialogFragment implements TiltSensor.Listener {

    public static final String TAG = "calibration_sheet";

    private SheetCalibrationBinding binding;
    private Prefs prefs;
    private TiltSensor tilt;
    private double elevation = Double.NaN;

    @Override
    public int getTheme() {
        return R.style.Theme_DM_BottomSheetDialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = SheetCalibrationBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        prefs = new Prefs(requireContext());
        tilt = new TiltSensor(requireContext());
        fillFields();

        binding.btnZeroAngle.setOnClickListener(v -> {
            if (Double.isNaN(elevation)) {
                Toast.makeText(requireContext(), R.string.err_no_tilt, Toast.LENGTH_SHORT).show();
                return;
            }
            binding.calAngleCorrection.setText(format(-elevation, 2));
        });
        binding.btnCalSave.setOnClickListener(v -> save());
        binding.btnCalReset.setOnClickListener(v -> {
            prefs.resetCalibration();
            fillFields();
            Toast.makeText(requireContext(), R.string.cal_reset_done, Toast.LENGTH_SHORT).show();
        });
        InsetsUtil.applyPadding(binding.getRoot(), 0, 0, true);
    }

    private void fillFields() {
        binding.calPhoneHeight.setText(format(prefs.getPhoneHeight(), 2));
        binding.calStepLength.setText(format(prefs.getStepLength(), 2));
        binding.calAngleCorrection.setText(format(prefs.getAngleCorrection(), 2));
        double focal = prefs.getManualFocalMm();
        double sensor = prefs.getManualSensorMm();
        binding.calFocalMm.setText(focal > 0.0 ? format(focal, 2) : "");
        binding.calSensorMm.setText(sensor > 0.0 ? format(sensor, 2) : "");
    }

    private static String format(double value, int decimals) {
        return String.format(Locale.US, "%." + decimals + "f", value);
    }

    private void save() {
        double height = NumberParser.parse(binding.calPhoneHeight.getText());
        double step = NumberParser.parse(binding.calStepLength.getText());
        double correction = NumberParser.parse(binding.calAngleCorrection.getText());
        double focal = NumberParser.parse(binding.calFocalMm.getText());
        double sensor = NumberParser.parse(binding.calSensorMm.getText());
        if (Double.isNaN(focal)) {
            focal = 0.0;
        }
        if (Double.isNaN(sensor)) {
            sensor = 0.0;
        }
        boolean valid = !Double.isNaN(height) && height >= 0.3 && height <= 3.0
                && !Double.isNaN(step) && step >= 0.2 && step <= 1.5
                && !Double.isNaN(correction) && correction >= -15.0 && correction <= 15.0
                && (focal == 0.0 || (focal >= 0.5 && focal <= 30.0))
                && (sensor == 0.0 || (sensor >= 1.0 && sensor <= 20.0));
        if (!valid) {
            Toast.makeText(requireContext(), R.string.cal_invalid, Toast.LENGTH_LONG).show();
            return;
        }
        prefs.saveCalibration(height, step, correction, focal, sensor);
        Toast.makeText(requireContext(), R.string.cal_saved, Toast.LENGTH_SHORT).show();
        dismiss();
    }

    @Override
    public void onElevation(double elevationDeg) {
        elevation = elevationDeg;
        if (binding != null) {
            binding.liveAngle.setText(getString(R.string.cal_live_angle, format(elevationDeg, 1)));
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        if (tilt != null && tilt.isAvailable()) {
            tilt.start(this);
        } else if (binding != null) {
            binding.liveAngle.setText(R.string.err_no_tilt);
        }
        if (getDialog() != null) {
            GlassUtil.blurBehindWindow(getDialog().getWindow(), InsetsUtil.dp(requireContext(), 20));
        }
    }

    @Override
    public void onStop() {
        if (tilt != null) {
            tilt.stop();
        }
        super.onStop();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
