package com.salman.distancemeter.data;

import com.salman.distancemeter.measure.WalkSession;
import com.salman.distancemeter.util.Prefs;

public final class SessionStore {

    private SessionStore() {
    }

    public static void saveWalk(Prefs prefs, WalkSession session) {
        prefs.putString(Prefs.KEY_WALK_STATE, session.getState().name());
        prefs.putString(Prefs.KEY_WALK_MODE, session.getMode().name());
        prefs.putInt(Prefs.KEY_WALK_STEPS, session.getSteps());
        prefs.putDouble(Prefs.KEY_WALK_DISTANCE, session.getGpsDistanceMeters());
        prefs.putString(Prefs.KEY_WALK_POINTS, session.encodePoints());
    }

    public static void restoreWalk(Prefs prefs, WalkSession session) {
        WalkSession.State state = WalkSession.State.IDLE;
        WalkSession.Mode mode = WalkSession.Mode.DISTANCE;
        try {
            state = WalkSession.State.valueOf(prefs.getString(Prefs.KEY_WALK_STATE, WalkSession.State.IDLE.name()));
        } catch (IllegalArgumentException e) {
            state = WalkSession.State.IDLE;
        }
        try {
            mode = WalkSession.Mode.valueOf(prefs.getString(Prefs.KEY_WALK_MODE, WalkSession.Mode.DISTANCE.name()));
        } catch (IllegalArgumentException e) {
            mode = WalkSession.Mode.DISTANCE;
        }
        if (state == WalkSession.State.RUNNING) {
            state = WalkSession.State.PAUSED;
        }
        session.restore(state, mode,
                prefs.getInt(Prefs.KEY_WALK_STEPS, 0),
                prefs.getDouble(Prefs.KEY_WALK_DISTANCE, 0.0),
                prefs.getString(Prefs.KEY_WALK_POINTS, ""));
    }
}
