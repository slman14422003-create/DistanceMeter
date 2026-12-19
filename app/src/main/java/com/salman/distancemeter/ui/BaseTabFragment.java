package com.salman.distancemeter.ui;

import androidx.fragment.app.Fragment;

/**
 * Fragments are shown and hidden by MainActivity, so the usual lifecycle does not tell
 * when a tab is really visible. This class reports that through onTabActive / onTabInactive.
 */
public abstract class BaseTabFragment extends Fragment {

    private boolean tabActive;

    protected boolean isTabActive() {
        return tabActive;
    }

    @Override
    public void onResume() {
        super.onResume();
        setTabActive(!isHidden());
    }

    @Override
    public void onPause() {
        setTabActive(false);
        super.onPause();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        setTabActive(!hidden && isResumed());
    }

    private void setTabActive(boolean active) {
        if (active == tabActive) {
            return;
        }
        tabActive = active;
        if (active) {
            onTabActive();
        } else {
            onTabInactive();
        }
    }

    protected abstract void onTabActive();

    protected abstract void onTabInactive();
}
