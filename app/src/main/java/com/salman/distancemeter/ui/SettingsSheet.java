package com.salman.distancemeter.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.salman.distancemeter.R;
import com.salman.distancemeter.databinding.SheetSettingsBinding;
import com.salman.distancemeter.measure.LengthUnit;
import com.salman.distancemeter.util.GlassUtil;
import com.salman.distancemeter.util.InsetsUtil;
import com.salman.distancemeter.util.Prefs;

public class SettingsSheet extends BottomSheetDialogFragment {

    public static final String TAG = "settings_sheet";

    private SheetSettingsBinding binding;
    private Prefs prefs;

    @Override
    public int getTheme() {
        return R.style.Theme_DM_BottomSheetDialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = SheetSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        prefs = new Prefs(requireContext());

        updateLanguageChips(prefs.getLanguage());
        updateUnitChips(prefs.getDefaultUnit());

        binding.langSystem.setOnClickListener(v -> changeLanguage(Prefs.LANG_SYSTEM));
        binding.langEn.setOnClickListener(v -> changeLanguage(Prefs.LANG_EN));
        binding.langAr.setOnClickListener(v -> changeLanguage(Prefs.LANG_AR));

        binding.unitDefM.setOnClickListener(v -> changeUnit(LengthUnit.M));
        binding.unitDefCm.setOnClickListener(v -> changeUnit(LengthUnit.CM));
        binding.unitDefKm.setOnClickListener(v -> changeUnit(LengthUnit.KM));

        binding.switchMute.setChecked(prefs.isMuted());
        binding.switchVibrate.setChecked(prefs.isVibrationEnabled());
        binding.switchKeepScreen.setChecked(prefs.isKeepScreenOn());
        binding.switchMute.setOnCheckedChangeListener((b, checked) -> prefs.setMuted(checked));
        binding.switchVibrate.setOnCheckedChangeListener((b, checked) -> prefs.setVibrationEnabled(checked));
        binding.switchKeepScreen.setOnCheckedChangeListener((b, checked) -> prefs.setKeepScreenOn(checked));

        binding.btnCalibration.setOnClickListener(v -> {
            dismiss();
            new CalibrationSheet().show(getParentFragmentManager(), CalibrationSheet.TAG);
        });

        InsetsUtil.applyPadding(binding.getRoot(), 0, 0, false);
    }

    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() != null) {
            GlassUtil.blurBehindWindow(getDialog().getWindow(), InsetsUtil.dp(requireContext(), 20));
        }
    }

    private void changeLanguage(String lang) {
        if (lang.equals(prefs.getLanguage())) {
            return;
        }
        prefs.setLanguage(lang);
        updateLanguageChips(lang);
        dismiss();
        requireActivity().recreate();
    }

    private void changeUnit(LengthUnit unit) {
        prefs.setDefaultUnit(unit);
        updateUnitChips(unit);
    }

    private void updateLanguageChips(String lang) {
        binding.langSystem.setSelected(Prefs.LANG_SYSTEM.equals(lang));
        binding.langEn.setSelected(Prefs.LANG_EN.equals(lang));
        binding.langAr.setSelected(Prefs.LANG_AR.equals(lang));
    }

    private void updateUnitChips(LengthUnit unit) {
        binding.unitDefM.setSelected(unit == LengthUnit.M);
        binding.unitDefCm.setSelected(unit == LengthUnit.CM);
        binding.unitDefKm.setSelected(unit == LengthUnit.KM);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
