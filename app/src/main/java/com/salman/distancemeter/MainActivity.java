package com.salman.distancemeter;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.salman.distancemeter.databinding.ActivityMainBinding;
import com.salman.distancemeter.ui.FarFragment;
import com.salman.distancemeter.ui.HistoryFragment;
import com.salman.distancemeter.ui.MeasureFragment;
import com.salman.distancemeter.ui.SettingsSheet;
import com.salman.distancemeter.ui.WalkFragment;
import com.salman.distancemeter.util.InsetsUtil;
import com.salman.distancemeter.util.LocaleHelper;
import com.salman.distancemeter.util.Prefs;

public class MainActivity extends AppCompatActivity {

    private static final String STATE_TAB = "state_tab";
    private static final String[] TAGS = {"tab_measure", "tab_walk", "tab_far", "tab_history"};
    private static final int[] TITLES = {
            R.string.tab_measure, R.string.tab_walk, R.string.tab_far, R.string.tab_history
    };

    private ActivityMainBinding binding;
    private Prefs prefs;
    private int currentTab;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrap(newBase));
    }

    @Override
    public void applyOverrideConfiguration(Configuration overrideConfiguration) {
        if (overrideConfiguration != null) {
            int uiMode = overrideConfiguration.uiMode;
            overrideConfiguration.setTo(getBaseContext().getResources().getConfiguration());
            overrideConfiguration.uiMode = uiMode;
        }
        super.applyOverrideConfiguration(overrideConfiguration);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        prefs = new Prefs(this);

        InsetsUtil.applyPadding(binding.topBar, 0, 0, false);
        InsetsUtil.applyBottomMargin(binding.navBar);

        binding.btnSettings.setOnClickListener(v -> {
            if (getSupportFragmentManager().findFragmentByTag(SettingsSheet.TAG) == null) {
                new SettingsSheet().show(getSupportFragmentManager(), SettingsSheet.TAG);
            }
        });

        binding.navBar.setOnTabSelectedListener((index, fromUser) -> showTab(index));

        // The app always opens on the measure tab.
        currentTab = savedInstanceState != null ? savedInstanceState.getInt(STATE_TAB, 0) : 0;
        binding.navBar.setSelectedIndex(currentTab);
        showTab(currentTab);
    }

    private void showTab(int index) {
        currentTab = index;
        prefs.putInt(Prefs.KEY_TAB, index);
        FragmentManager fm = getSupportFragmentManager();
        FragmentTransaction tx = fm.beginTransaction();
        tx.setReorderingAllowed(true);
        tx.setCustomAnimations(R.anim.fade_in, R.anim.fade_out);
        for (int i = 0; i < TAGS.length; i++) {
            Fragment f = fm.findFragmentByTag(TAGS[i]);
            if (i == index) {
                if (f == null) {
                    tx.add(R.id.fragmentContainer, createFragment(i), TAGS[i]);
                } else {
                    tx.show(f);
                }
            } else if (f != null) {
                tx.hide(f);
            }
        }
        tx.commit();
        binding.titleText.setText(TITLES[index]);
    }

    private Fragment createFragment(int index) {
        switch (index) {
            case 1:
                return new WalkFragment();
            case 2:
                return new FarFragment();
            case 3:
                return new HistoryFragment();
            default:
                return new MeasureFragment();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_TAB, currentTab);
    }
}
