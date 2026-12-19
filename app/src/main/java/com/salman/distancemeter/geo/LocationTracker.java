package com.salman.distancemeter.geo;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;

public final class LocationTracker implements LocationListener {

    public interface Listener {
        void onLocation(Location location);

        void onProviderStateChanged(boolean gpsEnabled);
    }

    private final LocationManager manager;
    private Listener listener;
    private boolean active;

    public LocationTracker(Context context) {
        manager = (LocationManager) context.getApplicationContext().getSystemService(Context.LOCATION_SERVICE);
    }

    public boolean hasGpsProvider() {
        return manager != null && manager.getAllProviders().contains(LocationManager.GPS_PROVIDER);
    }

    public boolean hasNetworkProvider() {
        return manager != null && manager.getAllProviders().contains(LocationManager.NETWORK_PROVIDER);
    }

    public boolean isGpsEnabled() {
        try {
            return manager != null && manager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        } catch (RuntimeException e) {
            return false;
        }
    }

    public boolean isNetworkEnabled() {
        try {
            return manager != null && manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        } catch (RuntimeException e) {
            return false;
        }
    }

    public boolean isActive() {
        return active;
    }

    /**
     * Starts GPS updates (and network updates when requested). Returns false when nothing could be registered.
     */
    @SuppressLint("MissingPermission")
    public boolean start(Listener l, long minTimeMs, float minDistanceM, boolean includeNetwork) {
        stop();
        listener = l;
        if (manager == null) {
            return false;
        }
        boolean registered = false;
        try {
            if (hasGpsProvider()) {
                manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, minTimeMs, minDistanceM, this,
                        Looper.getMainLooper());
                registered = true;
            }
        } catch (SecurityException | IllegalArgumentException e) {
            registered = false;
        }
        if (includeNetwork) {
            try {
                if (hasNetworkProvider()) {
                    manager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, minTimeMs, minDistanceM, this,
                            Looper.getMainLooper());
                    registered = true;
                }
            } catch (SecurityException | IllegalArgumentException e) {
                // network provider unavailable, keep GPS only
            }
        }
        active = registered;
        return registered;
    }

    public void stop() {
        if (manager != null) {
            try {
                manager.removeUpdates(this);
            } catch (RuntimeException e) {
                // nothing registered
            }
        }
        active = false;
        listener = null;
    }

    @SuppressLint("MissingPermission")
    public Location getLastKnown() {
        if (manager == null) {
            return null;
        }
        Location best = null;
        String[] providers = {LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER};
        for (String p : providers) {
            try {
                Location loc = manager.getLastKnownLocation(p);
                if (loc != null && (best == null || loc.getTime() > best.getTime())) {
                    best = loc;
                }
            } catch (SecurityException | IllegalArgumentException e) {
                // provider not usable
            }
        }
        return best;
    }

    @Override
    public void onLocationChanged(Location location) {
        Listener l = listener;
        if (l != null && location != null) {
            l.onLocation(location);
        }
    }

    @Override
    public void onStatusChanged(String provider, int status, Bundle extras) {
    }

    @Override
    public void onProviderEnabled(String provider) {
        Listener l = listener;
        if (l != null && LocationManager.GPS_PROVIDER.equals(provider)) {
            l.onProviderStateChanged(true);
        }
    }

    @Override
    public void onProviderDisabled(String provider) {
        Listener l = listener;
        if (l != null && LocationManager.GPS_PROVIDER.equals(provider)) {
            l.onProviderStateChanged(false);
        }
    }
}
