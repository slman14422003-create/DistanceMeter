package com.salman.distancemeter.ui;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.salman.distancemeter.R;
import com.salman.distancemeter.ar.ArMeasureController;
import com.salman.distancemeter.ar.ArSupport;
import com.salman.distancemeter.camera.CameraController;
import com.salman.distancemeter.camera.FocalInfo;
import com.salman.distancemeter.data.HistoryStore;
import com.salman.distancemeter.data.Measurement;
import com.salman.distancemeter.data.RecordFormatter;
import com.salman.distancemeter.data.RecordType;
import com.salman.distancemeter.databinding.FragmentMeasureBinding;
import com.salman.distancemeter.measure.CalcError;
import com.salman.distancemeter.measure.CalcResult;
import com.salman.distancemeter.measure.GroundDistanceCalculator;
import com.salman.distancemeter.measure.GroundPointsCalculator;
import com.salman.distancemeter.measure.HeightCalculator;
import com.salman.distancemeter.measure.KnownObjectDistanceCalculator;
import com.salman.distancemeter.measure.LengthUnit;
import com.salman.distancemeter.measure.MeasureMode;
import com.salman.distancemeter.measure.ReferenceScaleCalculator;
import com.salman.distancemeter.sensors.HeadingSensor;
import com.salman.distancemeter.sensors.TiltSensor;
import com.salman.distancemeter.util.Feedback;
import com.salman.distancemeter.util.InsetsUtil;
import com.salman.distancemeter.util.NumberParser;
import com.salman.distancemeter.util.PermissionHelper;
import com.salman.distancemeter.util.Prefs;
import com.salman.distancemeter.util.SimpleTextWatcher;
import com.salman.distancemeter.util.ThumbnailUtil;
import com.salman.distancemeter.util.UnitFormatter;

import java.util.Locale;

public class MeasureFragment extends BaseTabFragment
        implements TiltSensor.Listener, MeasureOverlayView.Listener, PermissionGateView.Listener {

    private FragmentMeasureBinding b;
    private MeasureViewModel vm;
    private Prefs prefs;
    private Feedback feedback;
    private HistoryStore history;
    private TiltSensor tilt;
    private CameraController camera;
    private HeadingSensor heading;
    private ArMeasureController ar;
    private boolean arUsable;
    private boolean arActive;
    private FocalInfo focalInfo;
    private double elevation = Double.NaN;
    private double lastMeters = Double.NaN;
    private boolean cameraRunning;
    private boolean askedPermission;
    private boolean binding;

    private final ActivityResultLauncher<String[]> permissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (b != null && isTabActive()) {
                    onTabActive();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentMeasureBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        prefs = new Prefs(requireContext());
        feedback = new Feedback(requireContext());
        history = new HistoryStore(requireContext());
        tilt = new TiltSensor(requireContext());
        camera = new CameraController();
        heading = new HeadingSensor(requireContext());
        ar = new ArMeasureController(requireContext());
        vm = new ViewModelProvider(requireActivity()).get(MeasureViewModel.class);

        arUsable = !vm.arFailed && ArSupport.isSupported(requireContext());
        ar.attach(b.arSurface, b.arOverlay, arListener);

        if (!vm.initialized) {
            vm.initialized = true;
            vm.mode = MeasureMode.fromIndex(prefs.getInt(Prefs.KEY_MEASURE_MODE, MeasureMode.POINTS.ordinal()));
            vm.unit = prefs.getDefaultUnit();
            vm.refChoice = prefs.getInt(Prefs.KEY_REF_CHOICE, 0);
            vm.phoneHeightText = formatInput(prefs.getPhoneHeight());
            vm.distanceText = prefs.getString(Prefs.KEY_DISTANCE_D, "");
            vm.refMmText = prefs.getString(Prefs.KEY_REF_MM, "");
            vm.objectHeightText = prefs.getString(Prefs.KEY_OBJECT_HEIGHT, "");
            vm.resetPoints();
        }

        b.previewView.setImplementationMode(PreviewView.ImplementationMode.COMPATIBLE);
        b.previewView.setScaleType(PreviewView.ScaleType.FILL_CENTER);

        binding = true;
        b.inputPhoneHeight.setText(vm.phoneHeightText);
        b.inputDistance.setText(vm.distanceText);
        b.inputRefMm.setText(vm.refMmText);
        b.inputObjectHeight.setText(vm.objectHeightText);
        binding = false;

        b.inputPhoneHeight.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            protected void onChanged(String text) {
                vm.phoneHeightText = text;
                refresh();
            }
        });
        b.inputDistance.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            protected void onChanged(String text) {
                vm.distanceText = text;
                refresh();
            }
        });
        b.inputRefMm.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            protected void onChanged(String text) {
                vm.refMmText = text;
                refresh();
            }
        });
        b.inputObjectHeight.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            protected void onChanged(String text) {
                vm.objectHeightText = text;
                refresh();
            }
        });

        b.chipPoints.setOnClickListener(v -> setMode(MeasureMode.POINTS));
        b.btnAddPoint.setOnClickListener(v -> addPoint());
        b.chipAngle.setOnClickListener(v -> setMode(MeasureMode.ANGLE));
        b.chipHeight.setOnClickListener(v -> setMode(MeasureMode.HEIGHT));
        b.chipReference.setOnClickListener(v -> setMode(MeasureMode.REFERENCE));
        b.chipKnown.setOnClickListener(v -> setMode(MeasureMode.KNOWN));
        b.refCard.setOnClickListener(v -> setRefChoice(0));
        b.refManual.setOnClickListener(v -> setRefChoice(1));
        b.btnSetTop.setOnClickListener(v -> setTopAngle());
        b.btnSetBase.setOnClickListener(v -> setBaseAngle());
        b.btnPin.setOnClickListener(v -> pin());
        b.btnUndo.setOnClickListener(v -> undo());
        b.btnClear.setOnClickListener(v -> clearAll());
        b.btnFreeze.setOnClickListener(v -> toggleFreeze());
        b.btnUnit.setOnClickListener(v -> {
            vm.unit = vm.unit.nextMeasureUnit();
            feedback.click();
            refresh();
        });
        b.btnMute.setOnClickListener(v -> {
            prefs.setMuted(!prefs.isMuted());
            updateMuteIcon();
        });

        b.pointsOverlay.setListener(this);
        b.permissionGate.setListener(this);
        b.permissionGate.setBlurTarget(b.previewView);
        b.permissionGate.setContent(R.string.gate_camera_title, R.string.gate_camera_message, false);

        InsetsUtil.applyPadding(b.overlayContent, getResources().getDimensionPixelSize(R.dimen.content_top_extra),
                getResources().getDimensionPixelSize(R.dimen.content_bottom_extra), false);

        restoreFrozenView();
        updateMuteIcon();
        applyMode();
    }

    private static String formatInput(double v) {
        return String.format(Locale.US, "%.2f", v);
    }

    private void setMode(MeasureMode mode) {
        if (vm.mode == mode) {
            return;
        }
        vm.mode = mode;
        vm.resetWorking();
        prefs.putInt(Prefs.KEY_MEASURE_MODE, mode.ordinal());
        feedback.click();
        restoreFrozenView();
        applyMode();
        if (isTabActive()) {
            updateBackend();
        }
    }

    private void setRefChoice(int choice) {
        vm.refChoice = choice;
        prefs.putInt(Prefs.KEY_REF_CHOICE, choice);
        applyMode();
    }

    private void applyMode() {
        if (b == null) {
            return;
        }
        MeasureMode m = vm.mode;
        b.chipPoints.setSelected(m == MeasureMode.POINTS);
        b.chipAngle.setSelected(m == MeasureMode.ANGLE);
        b.chipHeight.setSelected(m == MeasureMode.HEIGHT);
        b.chipReference.setSelected(m == MeasureMode.REFERENCE);
        b.chipKnown.setSelected(m == MeasureMode.KNOWN);
        b.groupPoints.setVisibility(m == MeasureMode.POINTS ? View.VISIBLE : View.GONE);
        b.groupAngle.setVisibility(m == MeasureMode.ANGLE || (m == MeasureMode.POINTS && !arUsable)
                ? View.VISIBLE : View.GONE);
        b.groupHeight.setVisibility(m == MeasureMode.HEIGHT ? View.VISIBLE : View.GONE);
        b.groupReference.setVisibility(m == MeasureMode.REFERENCE ? View.VISIBLE : View.GONE);
        b.groupKnown.setVisibility(m == MeasureMode.KNOWN ? View.VISIBLE : View.GONE);
        b.refCard.setSelected(vm.refChoice == 0);
        b.refManual.setSelected(vm.refChoice == 1);
        b.inputRefMm.setVisibility(vm.refChoice == 1 ? View.VISIBLE : View.GONE);
        b.pointsOverlay.setPointCount(m == MeasureMode.REFERENCE ? 4 : 2);
        int noteRes;
        switch (m) {
            case POINTS:
                noteRes = arUsable ? R.string.note_points_ar : R.string.note_points_sensor;
                break;
            case HEIGHT:
                noteRes = R.string.note_height;
                break;
            case REFERENCE:
                noteRes = R.string.note_reference;
                break;
            case KNOWN:
                noteRes = R.string.note_known;
                break;
            default:
                noteRes = R.string.note_angle;
                break;
        }
        b.accuracyNote.setText(noteRes);
        updateFrozenUi();
        refresh();
    }

    private void updateFrozenUi() {
        boolean photo = vm.mode.isPhotoMode();
        boolean showImage = photo && vm.frozen && vm.bitmap != null;
        b.frozenImage.setVisibility(showImage ? View.VISIBLE : View.GONE);
        b.pointsOverlay.setVisibility(showImage ? View.VISIBLE : View.GONE);
        b.reticle.setVisibility(showImage ? View.GONE : View.VISIBLE);
        b.reticle.setLocked(vm.frozen);
        b.btnFreeze.setSelected(vm.frozen);
        b.btnFreeze.setAlpha(vm.frozen ? 1f : 0.8f);
    }

    private void restoreFrozenView() {
        if (b == null) {
            return;
        }
        if (vm.mode.isPhotoMode() && vm.frozen && vm.bitmap != null) {
            b.frozenImage.setImageBitmap(vm.bitmap);
            b.pointsOverlay.setImageSize(vm.bitmap.getWidth(), vm.bitmap.getHeight());
            b.pointsOverlay.setPoints(vm.points);
        } else {
            b.frozenImage.setImageDrawable(null);
        }
        updateFrozenUi();
    }

    private void updateMuteIcon() {
        b.btnMute.setImageResource(prefs.isMuted() ? R.drawable.ic_volume_off : R.drawable.ic_volume_on);
    }

    // ---- sensors ----

    @Override
    public void onElevation(double elevationDeg) {
        elevation = elevationDeg;
        if (b != null && !vm.mode.isPhotoMode()) {
            refresh();
        }
    }

    private double currentElevation() {
        return vm.frozen && !Double.isNaN(vm.frozenElevation) ? vm.frozenElevation : elevation;
    }

    private void setTopAngle() {
        double e = currentElevation();
        if (Double.isNaN(e)) {
            Toast.makeText(requireContext(), R.string.err_no_tilt, Toast.LENGTH_SHORT).show();
            return;
        }
        vm.topAngle = HeightCalculator.topFromElevation(e, prefs.getAngleCorrection());
        feedback.click();
        refresh();
    }

    private void setBaseAngle() {
        double e = currentElevation();
        if (Double.isNaN(e)) {
            Toast.makeText(requireContext(), R.string.err_no_tilt, Toast.LENGTH_SHORT).show();
            return;
        }
        vm.baseAngle = HeightCalculator.baseBelowFromElevation(e, prefs.getAngleCorrection());
        feedback.click();
        refresh();
    }

    // ---- actions ----

    private void toggleFreeze() {
        if (vm.mode == MeasureMode.POINTS) {
            return;
        }
        if (vm.frozen) {
            vm.frozen = false;
            vm.frozenElevation = Double.NaN;
            vm.bitmap = null;
            feedback.click();
            restoreFrozenView();
            refresh();
            return;
        }
        if (vm.mode.isPhotoMode()) {
            Bitmap bmp = b.previewView.getBitmap();
            if (bmp == null) {
                feedback.error();
                Toast.makeText(requireContext(), R.string.err_capture_failed, Toast.LENGTH_SHORT).show();
                return;
            }
            vm.bitmap = bmp;
            vm.frozen = true;
            vm.resetPoints();
            b.frozenImage.setImageBitmap(bmp);
            b.pointsOverlay.setImageSize(bmp.getWidth(), bmp.getHeight());
            b.pointsOverlay.setPoints(vm.points);
        } else {
            vm.frozen = true;
            vm.frozenElevation = elevation;
        }
        feedback.success();
        updateFrozenUi();
        refresh();
    }

    private void clearAll() {
        vm.resetWorking();
        ar.requestClear();
        vm.pinned.clear();
        feedback.click();
        restoreFrozenView();
        refresh();
        Toast.makeText(requireContext(), R.string.msg_cleared, Toast.LENGTH_SHORT).show();
    }

    private void undo() {
        if (vm.mode == MeasureMode.POINTS && (arUsable ? vm.arCount > 0 : vm.ptCount > 0)) {
            if (arUsable) {
                ar.requestUndo();
            } else {
                vm.ptCount--;
            }
            feedback.click();
            refresh();
            return;
        }
        if (vm.mode == MeasureMode.HEIGHT && (!Double.isNaN(vm.baseAngle) || !Double.isNaN(vm.topAngle))) {
            if (!Double.isNaN(vm.baseAngle)) {
                vm.baseAngle = Double.NaN;
            } else {
                vm.topAngle = Double.NaN;
            }
        } else if (vm.mode.isPhotoMode() && vm.frozen) {
            vm.frozen = false;
            vm.bitmap = null;
            restoreFrozenView();
        } else if (!vm.pinned.isEmpty()) {
            String id = vm.pinned.remove(vm.pinned.size() - 1);
            history.remove(id);
            Toast.makeText(requireContext(), R.string.msg_pin_removed, Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(requireContext(), R.string.msg_nothing_to_undo, Toast.LENGTH_SHORT).show();
            return;
        }
        feedback.click();
        refresh();
    }

    private void pin() {
        if (Double.isNaN(lastMeters)) {
            feedback.error();
            Toast.makeText(requireContext(), R.string.msg_nothing_to_pin, Toast.LENGTH_SHORT).show();
            return;
        }
        String type;
        String note;
        String thumb = null;
        switch (vm.mode) {
            case POINTS:
                type = RecordType.POINTS;
                note = getString(arUsable ? R.string.backend_ar : R.string.backend_sensor);
                break;
            case HEIGHT:
                type = RecordType.HEIGHT;
                note = String.format(Locale.US, "D=%s, a=%.1f, b=%.1f", vm.distanceText, vm.topAngle, vm.baseAngle);
                break;
            case REFERENCE:
                type = RecordType.REFERENCE;
                note = refNote();
                thumb = ThumbnailUtil.encode(vm.bitmap);
                break;
            case KNOWN:
                type = RecordType.KNOWN;
                note = String.format(Locale.US, "H=%s", vm.objectHeightText);
                thumb = ThumbnailUtil.encode(vm.bitmap);
                break;
            default:
                type = RecordType.ANGLE;
                note = String.format(Locale.US, "h=%s", vm.phoneHeightText);
                break;
        }
        Measurement m = Measurement.create(type, lastMeters, vm.unit.name(),
                RecordFormatter.typeLabel(requireContext(), type), thumb, note);
        history.add(m);
        vm.pinned.add(m.id);
        feedback.success();
        Toast.makeText(requireContext(), R.string.msg_pinned, Toast.LENGTH_SHORT).show();
    }

    private String refNote() {
        double mm = vm.refChoice == 0 ? ReferenceScaleCalculator.BANK_CARD_MM : NumberParser.parse(vm.refMmText);
        return String.format(Locale.US, "ref=%.2f mm", mm);
    }

    private void addPoint() {
        if (arUsable) {
            ar.requestAdd();
            feedback.click();
            return;
        }
        double e = currentElevation();
        double az = heading.getHeading();
        if (Double.isNaN(e) || Double.isNaN(az)) {
            feedback.error();
            Toast.makeText(requireContext(), R.string.err_no_heading, Toast.LENGTH_SHORT).show();
            return;
        }
        double alpha = GroundDistanceCalculator.alphaFromElevation(e, prefs.getAngleCorrection());
        if (alpha <= GroundDistanceCalculator.MIN_ANGLE_DEG) {
            feedback.error();
            Toast.makeText(requireContext(), R.string.err_angle_small, Toast.LENGTH_SHORT).show();
            return;
        }
        if (vm.ptCount >= 2) {
            vm.ptCount = 0;
        }
        vm.ptAlpha[vm.ptCount] = alpha;
        vm.ptAzimuth[vm.ptCount] = az;
        vm.ptCount++;
        feedback.success();
        refresh();
    }

    private final ArMeasureController.Listener arListener = new ArMeasureController.Listener() {
        @Override
        public void onStatus(boolean tracking, int pointCount, double distanceMeters) {
            View root = b == null ? null : b.getRoot();
            if (root == null) {
                return;
            }
            root.post(() -> {
                if (b == null) {
                    return;
                }
                vm.arTracking = tracking;
                vm.arCount = pointCount;
                vm.arDistance = distanceMeters;
                refresh();
            });
        }

        @Override
        public void onPlaceFailed() {
            View root = b == null ? null : b.getRoot();
            if (root != null) {
                root.post(() -> {
                    if (b != null) {
                        feedback.error();
                        Toast.makeText(requireContext(), R.string.ar_place_failed, Toast.LENGTH_SHORT).show();
                    }
                });
            }
        }

        @Override
        public void onError() {
            View root = b == null ? null : b.getRoot();
            if (root != null) {
                root.post(() -> {
                    if (b != null && arActive) {
                        fallBackFromAr();
                    }
                });
            }
        }
    };

    private void fallBackFromAr() {
        vm.arFailed = true;
        arUsable = false;
        stopAr();
        Toast.makeText(requireContext(), R.string.ar_unavailable_fallback, Toast.LENGTH_LONG).show();
        applyMode();
        updateBackend();
    }

    private void updateBackend() {
        if (b == null || !PermissionHelper.hasCamera(requireContext())) {
            return;
        }
        if (vm.mode == MeasureMode.POINTS && arUsable) {
            stopCamera();
            b.previewView.setVisibility(View.GONE);
            b.arSurface.setVisibility(View.VISIBLE);
            b.arOverlay.setVisibility(View.VISIBLE);
            if (!arActive) {
                boolean ok = ar.resume(requireActivity());
                arActive = ok;
                if (!ok) {
                    if (!ar.isInstallPending()) {
                        fallBackFromAr();
                    }
                }
            }
        } else {
            stopAr();
            b.previewView.setVisibility(View.VISIBLE);
            b.arSurface.setVisibility(View.GONE);
            b.arOverlay.setVisibility(View.GONE);
            startCamera();
        }
    }

    private void stopAr() {
        if (arActive) {
            ar.pause();
            arActive = false;
        }
    }

    // ---- computation ----

    private void refresh() {
        if (b == null || binding) {
            return;
        }
        CalcResult result;
        String hint = "";
        double corr = prefs.getAngleCorrection();
        switch (vm.mode) {
            case POINTS: {
                b.resultLabel.setText(R.string.type_points);
                if (arUsable) {
                    if (vm.arCount >= 2 && !Double.isNaN(vm.arDistance)) {
                        result = CalcResult.success(vm.arDistance);
                    } else {
                        result = CalcResult.failure(CalcError.NO_DATA);
                    }
                    hint = vm.arTracking ? pointsHint(vm.arCount) : getString(R.string.ar_move_phone);
                    b.pointsStatus.setText(hint);
                } else {
                    if (vm.ptCount >= 2) {
                        result = GroundPointsCalculator.distance(NumberParser.parse(vm.phoneHeightText),
                                vm.ptAlpha[0], vm.ptAzimuth[0], vm.ptAlpha[1], vm.ptAzimuth[1]);
                    } else {
                        result = CalcResult.failure(tilt.isAvailable() && heading.isAvailable()
                                ? CalcError.NO_DATA : CalcError.NO_SENSOR);
                    }
                    hint = pointsHint(vm.ptCount);
                    b.pointsStatus.setText(hint);
                }
                if (b.arOverlay != null && result.ok) {
                    b.arOverlay.setLabel(UnitFormatter.withUnit(requireContext(), result.value, vm.unit));
                } else if (b.arOverlay != null) {
                    b.arOverlay.setLabel("");
                }
                break;
            }
            case ANGLE: {
                double e = currentElevation();
                if (Double.isNaN(e)) {
                    result = CalcResult.failure(tilt.isAvailable() ? CalcError.NO_DATA : CalcError.NO_SENSOR);
                } else {
                    double alpha = GroundDistanceCalculator.alphaFromElevation(e, corr);
                    hint = String.format(Locale.US, "\u03B1 = %.1f\u00B0", alpha);
                    result = GroundDistanceCalculator.distance(NumberParser.parse(vm.phoneHeightText), alpha);
                }
                b.resultLabel.setText(R.string.type_angle);
                break;
            }
            case HEIGHT: {
                double e = currentElevation();
                String live = Double.isNaN(e) ? UnitFormatter.DASH
                        : String.format(Locale.US, "%.1f\u00B0", e + corr);
                b.angleReadout.setText(getString(R.string.height_readout,
                        fmtAngle(vm.topAngle), fmtAngle(vm.baseAngle), live));
                if (Double.isNaN(vm.topAngle) || Double.isNaN(vm.baseAngle)) {
                    result = CalcResult.failure(tilt.isAvailable() ? CalcError.NO_DATA : CalcError.NO_SENSOR);
                    hint = getString(R.string.hint_height_steps);
                } else {
                    result = HeightCalculator.height(NumberParser.parse(vm.distanceText), vm.topAngle, vm.baseAngle);
                }
                b.resultLabel.setText(R.string.type_height);
                break;
            }
            case REFERENCE: {
                b.refHint.setText(vm.frozen ? R.string.hint_drag_points_ref : R.string.hint_freeze_first);
                if (!vm.frozen || vm.bitmap == null) {
                    result = CalcResult.failure(CalcError.NO_DATA);
                    hint = getString(R.string.hint_freeze_first);
                } else {
                    double refMm = vm.refChoice == 0 ? ReferenceScaleCalculator.BANK_CARD_MM
                            : NumberParser.parse(vm.refMmText);
                    double refPx = b.pointsOverlay.pixelDistance(0, 1);
                    double objPx = b.pointsOverlay.pixelDistance(2, 3);
                    CalcResult mm = ReferenceScaleCalculator.lengthMm(refMm, refPx, objPx);
                    result = mm.ok ? CalcResult.success(mm.value / 1000.0) : mm;
                }
                b.resultLabel.setText(R.string.type_reference);
                break;
            }
            default: {
                int imgW = vm.bitmap != null ? vm.bitmap.getWidth() : 0;
                int imgH = vm.bitmap != null ? vm.bitmap.getHeight() : 0;
                boolean portrait = imgH >= imgW;
                KnownObjectDistanceCalculator.Focal focal = KnownObjectDistanceCalculator.resolve(
                        prefs.getManualFocalMm(), prefs.getManualSensorMm(),
                        focalInfo == null ? 0.0 : focalInfo.focalMm,
                        focalInfo == null ? 0.0 : focalInfo.sensorLongMm,
                        focalInfo == null ? 0.0 : focalInfo.sensorShortMm,
                        portrait);
                b.focalInfo.setText(getString(R.string.focal_info, focalSourceName(focal.source),
                        String.format(Locale.US, "%.2f", focal.focalMm),
                        String.format(Locale.US, "%.2f", focal.sensorMm)));
                if (!vm.frozen || vm.bitmap == null) {
                    result = CalcResult.failure(CalcError.NO_DATA);
                    hint = getString(R.string.hint_freeze_first);
                } else {
                    double fPx = KnownObjectDistanceCalculator.focalPx(focal.focalMm, imgH, focal.sensorMm);
                    double pxH = b.pointsOverlay.pixelDistance(0, 1);
                    result = KnownObjectDistanceCalculator.distance(fPx,
                            NumberParser.parse(vm.objectHeightText), pxH);
                    hint = getString(R.string.hint_drag_points_known);
                }
                b.resultLabel.setText(R.string.type_known);
                break;
            }
        }

        if (result.ok) {
            lastMeters = result.value;
            b.resultValue.setText(UnitFormatter.number(result.value, vm.unit));
            b.resultUnit.setText(UnitFormatter.symbol(requireContext(), vm.unit));
            b.resultHint.setText(hint);
            b.resultHint.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
        } else {
            lastMeters = Double.NaN;
            b.resultValue.setText(UnitFormatter.DASH);
            b.resultUnit.setText("");
            String err = errorText(result.error);
            b.resultHint.setText(err.isEmpty() ? hint : err);
            int color = result.error == CalcError.NO_DATA ? R.color.text_secondary : R.color.danger;
            b.resultHint.setTextColor(ContextCompat.getColor(requireContext(), color));
        }
    }

    private String pointsHint(int count) {
        if (count <= 0) {
            return getString(R.string.hint_points_a);
        } else if (count == 1) {
            return getString(R.string.hint_points_b);
        }
        return getString(R.string.hint_points_done);
    }

    private String fmtAngle(double v) {
        return Double.isNaN(v) ? UnitFormatter.DASH : String.format(Locale.US, "%.1f\u00B0", v);
    }

    private String focalSourceName(int source) {
        if (source == KnownObjectDistanceCalculator.SOURCE_MANUAL) {
            return getString(R.string.focal_source_manual);
        } else if (source == KnownObjectDistanceCalculator.SOURCE_CAMERA) {
            return getString(R.string.focal_source_camera);
        }
        return getString(R.string.focal_source_default);
    }

    private String errorText(CalcError error) {
        switch (error) {
            case ANGLE_TOO_SMALL:
                return getString(R.string.err_angle_small);
            case INVALID_INPUT:
                return getString(R.string.err_invalid_input);
            case NON_POSITIVE_RESULT:
                return getString(R.string.err_non_positive);
            case NO_SENSOR:
                return getString(R.string.err_no_tilt);
            case MISSING_POINTS:
                return getString(R.string.err_missing_points);
            default:
                return "";
        }
    }

    @Override
    public void onPointsChanged() {
        if (b == null) {
            return;
        }
        b.pointsOverlay.copyPointsTo(vm.points);
        refresh();
    }

    // ---- lifecycle / permission ----

    @Override
    protected void onTabActive() {
        if (b == null) {
            return;
        }
        b.getRoot().setKeepScreenOn(prefs.isKeepScreenOn());
        if (PermissionHelper.hasCamera(requireContext())) {
            b.permissionGate.hideGate();
            updateBackend();
        } else {
            b.permissionGate.showGate();
            if (!askedPermission) {
                askedPermission = true;
                permissionLauncher.launch(PermissionHelper.cameraPermissions());
            }
        }
        if (tilt.isAvailable()) {
            tilt.start(this);
        }
        heading.start();
        refresh();
    }

    @Override
    protected void onTabInactive() {
        if (b == null) {
            return;
        }
        b.getRoot().setKeepScreenOn(false);
        stopCamera();
        stopAr();
        tilt.stop();
        heading.stop();
        prefs.putString(Prefs.KEY_DISTANCE_D, vm.distanceText);
        prefs.putString(Prefs.KEY_REF_MM, vm.refMmText);
        prefs.putString(Prefs.KEY_OBJECT_HEIGHT, vm.objectHeightText);
    }

    private void startCamera() {
        if (cameraRunning) {
            return;
        }
        cameraRunning = true;
        camera.start(requireContext(), getViewLifecycleOwner(), b.previewView, new CameraController.Callback() {
            @Override
            public void onStarted(FocalInfo info) {
                focalInfo = info;
                if (b != null) {
                    refresh();
                }
            }

            @Override
            public void onError() {
                cameraRunning = false;
                if (b != null && isAdded()) {
                    Toast.makeText(requireContext(), R.string.err_no_camera, Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    private void stopCamera() {
        cameraRunning = false;
        camera.stop();
    }

    @Override
    public void onGrantClicked() {
        permissionLauncher.launch(PermissionHelper.cameraPermissions());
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
        if (ar != null) {
            stopAr();
            ar.release();
        }
        if (feedback != null) {
            feedback.release();
        }
        super.onDestroyView();
        b = null;
    }
}
