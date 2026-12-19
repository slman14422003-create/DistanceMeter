package com.salman.distancemeter.ui;

import android.location.Location;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.salman.distancemeter.R;
import com.salman.distancemeter.data.HistoryStore;
import com.salman.distancemeter.data.Measurement;
import com.salman.distancemeter.data.RecordFormatter;
import com.salman.distancemeter.data.RecordType;
import com.salman.distancemeter.data.SessionStore;
import com.salman.distancemeter.databinding.FragmentWalkBinding;
import com.salman.distancemeter.geo.LocationTracker;
import com.salman.distancemeter.measure.WalkSession;
import com.salman.distancemeter.sensors.StepSensor;
import com.salman.distancemeter.util.Feedback;
import com.salman.distancemeter.util.InsetsUtil;
import com.salman.distancemeter.util.PermissionHelper;
import com.salman.distancemeter.util.Prefs;
import com.salman.distancemeter.util.UnitFormatter;

import java.util.Locale;

public class WalkFragment extends BaseTabFragment
        implements LocationTracker.Listener, StepSensor.Listener, PermissionGateView.Listener {

    private FragmentWalkBinding b;
    private WalkViewModel vm;
    private Prefs prefs;
    private Feedback feedback;
    private HistoryStore history;
    private LocationTracker tracker;
    private StepSensor steps;
    private boolean askedPermission;
    private boolean listening;

    private final ActivityResultLauncher<String[]> permissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (b != null) {
                    updatePermissionGate();
                    if (vm.session.getState() == WalkSession.State.RUNNING) {
                        startListening();
                    }
                    updateUi();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentWalkBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        prefs = new Prefs(requireContext());
        feedback = new Feedback(requireContext());
        history = new HistoryStore(requireContext());
        tracker = new LocationTracker(requireContext());
        steps = new StepSensor(requireContext());
        vm = new ViewModelProvider(requireActivity()).get(WalkViewModel.class);
        if (!vm.restored) {
            vm.restored = true;
            SessionStore.restoreWalk(prefs, vm.session);
        }

        b.chipWalkDistance.setOnClickListener(v -> setMode(WalkSession.Mode.DISTANCE));
        b.chipWalkArea.setOnClickListener(v -> setMode(WalkSession.Mode.AREA));
        b.btnStart.setOnClickListener(v -> startWalk());
        b.btnPause.setOnClickListener(v -> togglePause());
        b.btnFinish.setOnClickListener(v -> finishWalk());
        b.btnSave.setOnClickListener(v -> saveWalk());
        b.btnLocationSettings.setOnClickListener(v -> PermissionHelper.openLocationSettings(requireContext()));

        b.permissionGate.setListener(this);
        b.permissionGate.setBlurTarget(b.walkScroll);
        b.permissionGate.setContent(R.string.gate_location_title, R.string.gate_location_message, false);

        InsetsUtil.applyPadding(b.walkContent, getResources().getDimensionPixelSize(R.dimen.content_top_extra),
                getResources().getDimensionPixelSize(R.dimen.content_bottom_extra), false);
        updateUi();
    }

    private void setMode(WalkSession.Mode mode) {
        WalkSession.State s = vm.session.getState();
        if (s == WalkSession.State.RUNNING || s == WalkSession.State.PAUSED) {
            Toast.makeText(requireContext(), R.string.walk_mode_locked, Toast.LENGTH_SHORT).show();
            return;
        }
        vm.session.setMode(mode);
        SessionStore.saveWalk(prefs, vm.session);
        updateUi();
    }

    private void startWalk() {
        if (!PermissionHelper.hasFineLocation(requireContext())) {
            permissionLauncher.launch(PermissionHelper.walkPermissions());
            return;
        }
        vm.session.start();
        vm.autoPaused = false;
        feedback.success();
        startListening();
        SessionStore.saveWalk(prefs, vm.session);
        updateUi();
    }

    private void togglePause() {
        WalkSession.State s = vm.session.getState();
        if (s == WalkSession.State.RUNNING) {
            vm.session.pause();
            stopListening();
        } else if (s == WalkSession.State.PAUSED) {
            if (!PermissionHelper.hasFineLocation(requireContext())) {
                permissionLauncher.launch(PermissionHelper.walkPermissions());
                return;
            }
            vm.session.resume();
            startListening();
        }
        vm.autoPaused = false;
        feedback.click();
        SessionStore.saveWalk(prefs, vm.session);
        updateUi();
    }

    private void finishWalk() {
        WalkSession.State s = vm.session.getState();
        if (s != WalkSession.State.RUNNING && s != WalkSession.State.PAUSED) {
            return;
        }
        vm.session.finish();
        vm.autoPaused = false;
        stopListening();
        feedback.success();
        SessionStore.saveWalk(prefs, vm.session);
        updateUi();
    }

    private void saveWalk() {
        WalkSession session = vm.session;
        WalkSession.State s = session.getState();
        if (s != WalkSession.State.FINISHED && s != WalkSession.State.PAUSED) {
            Toast.makeText(requireContext(), R.string.walk_nothing_to_save, Toast.LENGTH_SHORT).show();
            return;
        }
        double stepLen = prefs.getStepLength();
        Measurement m;
        if (session.getMode() == WalkSession.Mode.AREA) {
            double area = session.getAreaSquareMeters();
            if (Double.isNaN(area)) {
                Toast.makeText(requireContext(), R.string.walk_area_need_points, Toast.LENGTH_SHORT).show();
                return;
            }
            String note = getString(R.string.walk_note_area, session.getPointCount(),
                    UnitFormatter.auto(requireContext(), session.getGpsDistanceMeters()));
            m = Measurement.create(RecordType.AREA, area, RecordType.UNIT_SQM,
                    RecordFormatter.typeLabel(requireContext(), RecordType.AREA), null, note);
        } else {
            double gps = session.getGpsDistanceMeters();
            if (gps <= 0.0 && session.getSteps() == 0) {
                Toast.makeText(requireContext(), R.string.walk_nothing_to_save, Toast.LENGTH_SHORT).show();
                return;
            }
            String note = getString(R.string.walk_note_distance, session.getSteps(),
                    UnitFormatter.auto(requireContext(), session.getStepDistanceMeters(stepLen)));
            m = Measurement.create(RecordType.WALK, gps, RecordType.UNIT_AUTO,
                    RecordFormatter.typeLabel(requireContext(), RecordType.WALK), null, note);
        }
        history.add(m);
        feedback.success();
        Toast.makeText(requireContext(), R.string.msg_saved, Toast.LENGTH_SHORT).show();
    }

    // ---- listening ----

    private void startListening() {
        if (listening || vm.session.getState() != WalkSession.State.RUNNING) {
            return;
        }
        if (!PermissionHelper.hasFineLocation(requireContext())) {
            return;
        }
        boolean ok = tracker.start(this, 1000L, 1f, false);
        vm.gpsEnabled = ok && tracker.isGpsEnabled();
        if (PermissionHelper.hasStepPermission(requireContext()) && steps.isAvailable()) {
            steps.start(this);
        }
        listening = ok;
        if (b != null) {
            b.getRoot().setKeepScreenOn(prefs.isKeepScreenOn());
        }
    }

    private void stopListening() {
        tracker.stop();
        steps.stop();
        listening = false;
        if (b != null) {
            b.getRoot().setKeepScreenOn(false);
        }
    }

    @Override
    public void onLocation(Location location) {
        double accuracy = location.hasAccuracy() ? location.getAccuracy() : 9999.0;
        vm.lastAccuracy = accuracy;
        vm.gpsEnabled = true;
        vm.session.onLocation(location.getLatitude(), location.getLongitude(), accuracy, location.getTime());
        if (b != null) {
            updateUi();
        }
    }

    @Override
    public void onProviderStateChanged(boolean gpsEnabled) {
        vm.gpsEnabled = gpsEnabled;
        if (b != null) {
            updateUi();
        }
    }

    @Override
    public void onSteps(int delta) {
        vm.session.onSteps(delta);
        if (b != null) {
            updateUi();
        }
    }

    // ---- UI ----

    private void updateUi() {
        if (b == null) {
            return;
        }
        WalkSession s = vm.session;
        double stepLen = prefs.getStepLength();
        boolean area = s.getMode() == WalkSession.Mode.AREA;
        b.chipWalkDistance.setSelected(!area);
        b.chipWalkArea.setSelected(area);
        b.areaCard.setVisibility(area ? View.VISIBLE : View.GONE);

        b.gpsValue.setText(UnitFormatter.auto(requireContext(), s.getGpsDistanceMeters()));
        if (steps.isAvailable()) {
            b.stepsValue.setText(UnitFormatter.auto(requireContext(), s.getStepDistanceMeters(stepLen)));
            b.stepCountText.setText(getString(R.string.walk_step_count, s.getSteps()));
        } else {
            b.stepsValue.setText(UnitFormatter.DASH);
            b.stepCountText.setText(R.string.walk_no_step_sensor);
        }
        double diff = s.getDifferencePercent(stepLen);
        b.diffValue.setText(Double.isNaN(diff) ? UnitFormatter.DASH : String.format(Locale.US, "%+.1f%%", diff));

        if (area) {
            double a = s.getAreaSquareMeters();
            b.areaM2.setText(UnitFormatter.area(requireContext(), a));
            b.areaHa.setText(UnitFormatter.hectares(requireContext(), a));
            b.areaPoints.setText(getString(R.string.walk_area_points, s.getPointCount()));
        }

        updateStatus();
        updateButtons();
    }

    private void updateStatus() {
        WalkSession.State st = vm.session.getState();
        boolean noGps = !tracker.hasGpsProvider();
        boolean gpsOff = !noGps && !tracker.isGpsEnabled();
        b.btnLocationSettings.setVisibility(gpsOff ? View.VISIBLE : View.GONE);
        String text;
        if (noGps) {
            text = getString(R.string.walk_status_no_gps);
        } else if (gpsOff) {
            text = getString(R.string.walk_status_gps_off);
        } else if (st == WalkSession.State.IDLE) {
            text = getString(R.string.walk_status_idle);
        } else if (st == WalkSession.State.PAUSED) {
            text = getString(R.string.walk_status_paused);
        } else if (st == WalkSession.State.FINISHED) {
            text = getString(R.string.walk_status_finished);
        } else if (Double.isNaN(vm.lastAccuracy)) {
            text = getString(R.string.walk_status_searching);
        } else if (vm.lastAccuracy > 25.0) {
            text = getString(R.string.walk_status_weak, Math.round(vm.lastAccuracy));
        } else {
            text = getString(R.string.walk_status_ok, Math.round(vm.lastAccuracy));
        }
        b.gpsStatus.setText(text);
    }

    private void updateButtons() {
        WalkSession.State st = vm.session.getState();
        boolean active = st == WalkSession.State.RUNNING || st == WalkSession.State.PAUSED;
        b.btnStart.setEnabled(!active);
        b.btnStart.setAlpha(active ? 0.4f : 1f);
        b.btnPause.setEnabled(active);
        b.btnPause.setAlpha(active ? 1f : 0.4f);
        b.btnPause.setText(st == WalkSession.State.PAUSED ? R.string.walk_resume : R.string.walk_pause);
        b.btnFinish.setEnabled(active);
        b.btnFinish.setAlpha(active ? 1f : 0.4f);
        boolean canSave = st == WalkSession.State.FINISHED || st == WalkSession.State.PAUSED;
        b.btnSave.setEnabled(canSave);
        b.btnSave.setAlpha(canSave ? 1f : 0.4f);
    }

    private void updatePermissionGate() {
        if (b == null) {
            return;
        }
        if (PermissionHelper.hasFineLocation(requireContext())) {
            b.permissionGate.hideGate();
        } else {
            b.permissionGate.showGate();
        }
    }

    // ---- lifecycle ----

    @Override
    protected void onTabActive() {
        if (b == null) {
            return;
        }
        updatePermissionGate();
        if (!PermissionHelper.hasFineLocation(requireContext()) && !askedPermission) {
            askedPermission = true;
            permissionLauncher.launch(PermissionHelper.walkPermissions());
        }
        updateUi();
    }

    @Override
    protected void onTabInactive() {
        // Tracking keeps running while another tab is visible.
    }

    @Override
    public void onStart() {
        super.onStart();
        if (vm != null && vm.autoPaused && vm.session.getState() == WalkSession.State.PAUSED
                && PermissionHelper.hasFineLocation(requireContext())) {
            vm.session.resume();
            vm.autoPaused = false;
            startListening();
            if (b != null) {
                updateUi();
            }
        }
    }

    @Override
    public void onStop() {
        if (vm != null) {
            if (vm.session.getState() == WalkSession.State.RUNNING) {
                vm.session.pause();
                vm.autoPaused = true;
            }
            stopListening();
            SessionStore.saveWalk(prefs, vm.session);
        }
        super.onStop();
    }

    @Override
    public void onGrantClicked() {
        permissionLauncher.launch(PermissionHelper.walkPermissions());
    }

    @Override
    public void onOpenSettingsClicked() {
        PermissionHelper.openAppSettings(requireContext());
    }

    @Override
    public void onDismissClicked() {
        b.permissionGate.hideGate();
    }

    @Override
    public void onDestroyView() {
        if (tracker != null) {
            tracker.stop();
        }
        if (steps != null) {
            steps.stop();
        }
        listening = false;
        if (feedback != null) {
            feedback.release();
        }
        super.onDestroyView();
        b = null;
    }
}
