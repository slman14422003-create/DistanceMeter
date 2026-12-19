package com.salman.distancemeter.ui;

import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.salman.distancemeter.R;
import com.salman.distancemeter.data.HistoryStore;
import com.salman.distancemeter.data.Measurement;
import com.salman.distancemeter.data.RecordFormatter;
import com.salman.distancemeter.data.RecordType;
import com.salman.distancemeter.databinding.FragmentFarBinding;
import com.salman.distancemeter.geo.LocationTracker;
import com.salman.distancemeter.measure.GeoMath;
import com.salman.distancemeter.measure.LengthUnit;
import com.salman.distancemeter.util.Feedback;
import com.salman.distancemeter.util.InsetsUtil;
import com.salman.distancemeter.util.NumberParser;
import com.salman.distancemeter.util.PermissionHelper;
import com.salman.distancemeter.util.Prefs;
import com.salman.distancemeter.util.SimpleTextWatcher;
import com.salman.distancemeter.util.UnitFormatter;

import java.util.Locale;

public class FarFragment extends BaseTabFragment implements LocationTracker.Listener, PermissionGateView.Listener {

    private static final long LOCATE_TIMEOUT_MS = 25000L;
    private static final long LAST_KNOWN_MAX_AGE_MS = 30000L;

    private FragmentFarBinding b;
    private Prefs prefs;
    private Feedback feedback;
    private HistoryStore history;
    private LocationTracker tracker;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private LengthUnit unit = LengthUnit.KM;
    private int locateTarget;
    private int pendingTarget;
    private boolean askedPermission;
    private boolean loading;
    private double lastMeters = Double.NaN;
    private double lastBearing = Double.NaN;

    private final Runnable timeoutRunnable = () -> {
        if (locateTarget != 0) {
            stopLocating();
            if (b != null) {
                b.farStatus.setText(R.string.far_locate_timeout);
            }
        }
    };

    private final ActivityResultLauncher<String[]> permissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (b == null) {
                    return;
                }
                if (PermissionHelper.hasAnyLocation(requireContext())) {
                    b.permissionGate.hideGate();
                    if (pendingTarget != 0) {
                        int target = pendingTarget;
                        pendingTarget = 0;
                        startLocate(target);
                    }
                } else {
                    pendingTarget = 0;
                    b.permissionGate.showGate();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentFarBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        prefs = new Prefs(requireContext());
        feedback = new Feedback(requireContext());
        history = new HistoryStore(requireContext());
        tracker = new LocationTracker(requireContext());
        unit = LengthUnit.fromName(prefs.getString(Prefs.KEY_FAR_UNIT, LengthUnit.KM.name()), LengthUnit.KM);
        if (unit == LengthUnit.CM) {
            unit = LengthUnit.KM;
        }

        loading = true;
        b.latA.setText(prefs.getString(Prefs.KEY_FAR_LAT_A, ""));
        b.lonA.setText(prefs.getString(Prefs.KEY_FAR_LON_A, ""));
        b.latB.setText(prefs.getString(Prefs.KEY_FAR_LAT_B, ""));
        b.lonB.setText(prefs.getString(Prefs.KEY_FAR_LON_B, ""));
        loading = false;

        watch(b.latA, Prefs.KEY_FAR_LAT_A);
        watch(b.lonA, Prefs.KEY_FAR_LON_A);
        watch(b.latB, Prefs.KEY_FAR_LAT_B);
        watch(b.lonB, Prefs.KEY_FAR_LON_B);

        b.unitM.setOnClickListener(v -> setUnit(LengthUnit.M));
        b.unitKm.setOnClickListener(v -> setUnit(LengthUnit.KM));
        b.unitMi.setOnClickListener(v -> setUnit(LengthUnit.MI));
        b.btnMyLocA.setOnClickListener(v -> requestMyLocation(1));
        b.btnMyLocB.setOnClickListener(v -> requestMyLocation(2));
        b.btnClearA.setOnClickListener(v -> clearPoint(1));
        b.btnClearB.setOnClickListener(v -> clearPoint(2));
        b.btnSwap.setOnClickListener(v -> swapPoints());
        b.btnSaveFar.setOnClickListener(v -> saveResult());

        b.permissionGate.setListener(this);
        b.permissionGate.setBlurTarget(b.farScroll);
        b.permissionGate.setContent(R.string.gate_location_title, R.string.gate_far_message, true);

        InsetsUtil.applyPadding(b.farContent, getResources().getDimensionPixelSize(R.dimen.content_top_extra),
                getResources().getDimensionPixelSize(R.dimen.content_bottom_extra), true);
        updateUnitChips();
        compute();
    }

    private void watch(final EditText field, final String key) {
        field.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            protected void onChanged(String text) {
                if (loading) {
                    return;
                }
                prefs.putString(key, text);
                compute();
            }
        });
    }

    private void setUnit(LengthUnit u) {
        unit = u;
        prefs.putString(Prefs.KEY_FAR_UNIT, u.name());
        updateUnitChips();
        compute();
    }

    private void updateUnitChips() {
        b.unitM.setSelected(unit == LengthUnit.M);
        b.unitKm.setSelected(unit == LengthUnit.KM);
        b.unitMi.setSelected(unit == LengthUnit.MI);
    }

    private void clearPoint(int target) {
        if (target == 1) {
            b.latA.setText("");
            b.lonA.setText("");
        } else {
            b.latB.setText("");
            b.lonB.setText("");
        }
    }

    private void swapPoints() {
        String la = b.latA.getText().toString();
        String lo = b.lonA.getText().toString();
        b.latA.setText(b.latB.getText().toString());
        b.lonA.setText(b.lonB.getText().toString());
        b.latB.setText(la);
        b.lonB.setText(lo);
        feedback.click();
    }

    /**
     * Returns 0 when the pair is empty, 1 when valid, -1 when invalid.
     */
    private int validate(EditText lat, EditText lon, double[] out, android.widget.TextView error) {
        String ts = lat.getText().toString().trim();
        String ns = lon.getText().toString().trim();
        if (ts.isEmpty() && ns.isEmpty()) {
            error.setVisibility(View.GONE);
            return 0;
        }
        double la = NumberParser.parse(ts);
        double lo = NumberParser.parse(ns);
        if (!GeoMath.isValidLatitude(la)) {
            error.setText(R.string.far_err_latitude);
            error.setVisibility(View.VISIBLE);
            return -1;
        }
        if (!GeoMath.isValidLongitude(lo)) {
            error.setText(R.string.far_err_longitude);
            error.setVisibility(View.VISIBLE);
            return -1;
        }
        error.setVisibility(View.GONE);
        out[0] = la;
        out[1] = lo;
        return 1;
    }

    private void compute() {
        if (b == null) {
            return;
        }
        double[] a = new double[2];
        double[] c = new double[2];
        int sa = validate(b.latA, b.lonA, a, b.errorA);
        int sb = validate(b.latB, b.lonB, c, b.errorB);
        if (sa == 1 && sb == 1) {
            lastMeters = GeoMath.haversineMeters(a[0], a[1], c[0], c[1]);
            lastBearing = GeoMath.initialBearingDeg(a[0], a[1], c[0], c[1]);
            b.farValue.setText(UnitFormatter.number(lastMeters, unit));
            b.farUnitText.setText(UnitFormatter.symbol(requireContext(), unit));
            String[] names = getResources().getStringArray(R.array.compass_names);
            b.farBearing.setText(String.format(Locale.US, "%.1f\u00B0 \u00B7 %s", lastBearing,
                    names[GeoMath.compassIndex(lastBearing)]));
            if (locateTarget == 0) {
                b.farStatus.setText("");
            }
        } else {
            lastMeters = Double.NaN;
            lastBearing = Double.NaN;
            b.farValue.setText(UnitFormatter.DASH);
            b.farUnitText.setText("");
            b.farBearing.setText("");
            if (locateTarget == 0) {
                b.farStatus.setText(sa < 0 || sb < 0 ? R.string.far_status_invalid : R.string.far_status_enter_points);
            }
        }
    }

    private void saveResult() {
        if (Double.isNaN(lastMeters)) {
            feedback.error();
            Toast.makeText(requireContext(), R.string.msg_nothing_to_pin, Toast.LENGTH_SHORT).show();
            return;
        }
        String[] names = getResources().getStringArray(R.array.compass_names);
        String note = String.format(Locale.US, "A(%s, %s) \u2192 B(%s, %s) \u00B7 %.1f\u00B0 %s",
                b.latA.getText().toString().trim(), b.lonA.getText().toString().trim(),
                b.latB.getText().toString().trim(), b.lonB.getText().toString().trim(),
                lastBearing, names[GeoMath.compassIndex(lastBearing)]);
        Measurement m = Measurement.create(RecordType.FAR, lastMeters, unit.name(),
                RecordFormatter.typeLabel(requireContext(), RecordType.FAR), null, note);
        history.add(m);
        feedback.success();
        Toast.makeText(requireContext(), R.string.msg_saved, Toast.LENGTH_SHORT).show();
    }

    // ---- my location ----

    private void requestMyLocation(int target) {
        if (!PermissionHelper.hasAnyLocation(requireContext())) {
            pendingTarget = target;
            permissionLauncher.launch(PermissionHelper.locationPermissions());
            return;
        }
        startLocate(target);
    }

    private void startLocate(int target) {
        stopLocating();
        feedback.click();
        Location last = tracker.getLastKnown();
        if (last != null && System.currentTimeMillis() - last.getTime() < LAST_KNOWN_MAX_AGE_MS) {
            applyLocation(target, last);
            return;
        }
        locateTarget = target;
        boolean started = tracker.start(this, 0L, 0f, true);
        if (!started) {
            locateTarget = 0;
            b.farStatus.setText(R.string.far_locate_unavailable);
            return;
        }
        b.farStatus.setText(R.string.far_locating);
        handler.postDelayed(timeoutRunnable, LOCATE_TIMEOUT_MS);
    }

    private void stopLocating() {
        handler.removeCallbacks(timeoutRunnable);
        tracker.stop();
        locateTarget = 0;
    }

    private void applyLocation(int target, Location location) {
        String lat = String.format(Locale.US, "%.6f", location.getLatitude());
        String lon = String.format(Locale.US, "%.6f", location.getLongitude());
        if (target == 1) {
            b.latA.setText(lat);
            b.lonA.setText(lon);
        } else {
            b.latB.setText(lat);
            b.lonB.setText(lon);
        }
        feedback.success();
    }

    @Override
    public void onLocation(Location location) {
        int target = locateTarget;
        if (target == 0 || b == null) {
            return;
        }
        stopLocating();
        applyLocation(target, location);
    }

    @Override
    public void onProviderStateChanged(boolean gpsEnabled) {
    }

    // ---- lifecycle / permission ----

    @Override
    protected void onTabActive() {
        if (b == null) {
            return;
        }
        if (PermissionHelper.hasAnyLocation(requireContext())) {
            b.permissionGate.hideGate();
        } else if (!askedPermission) {
            askedPermission = true;
            b.permissionGate.showGate();
            permissionLauncher.launch(PermissionHelper.locationPermissions());
        }
    }

    @Override
    protected void onTabInactive() {
        if (b != null) {
            stopLocating();
        }
    }

    @Override
    public void onGrantClicked() {
        permissionLauncher.launch(PermissionHelper.locationPermissions());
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
        handler.removeCallbacks(timeoutRunnable);
        if (tracker != null) {
            tracker.stop();
        }
        if (feedback != null) {
            feedback.release();
        }
        super.onDestroyView();
        b = null;
    }
}
