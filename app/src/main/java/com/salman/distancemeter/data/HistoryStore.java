package com.salman.distancemeter.data;

import android.content.Context;

import com.salman.distancemeter.util.Prefs;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class HistoryStore {

    private static final int MAX_ITEMS = 500;

    private final Prefs prefs;

    public HistoryStore(Context context) {
        prefs = new Prefs(context);
    }

    private List<Measurement> readAll() {
        List<Measurement> items = new ArrayList<>();
        String raw = prefs.getString(Prefs.KEY_HISTORY, null);
        if (raw == null || raw.isEmpty()) {
            return items;
        }
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                try {
                    items.add(Measurement.fromJson(array.getJSONObject(i)));
                } catch (JSONException e) {
                    // skip corrupted entry
                }
            }
        } catch (JSONException e) {
            // corrupted store, start clean
        }
        return items;
    }

    private void writeAll(List<Measurement> items) {
        JSONArray array = new JSONArray();
        for (Measurement m : items) {
            try {
                array.put(m.toJson());
            } catch (JSONException e) {
                // skip entry that cannot be serialized
            }
        }
        prefs.putString(Prefs.KEY_HISTORY, array.toString());
    }

    /**
     * Newest first.
     */
    public List<Measurement> list() {
        List<Measurement> items = readAll();
        Collections.sort(items, (a, b) -> Long.compare(b.time, a.time));
        return items;
    }

    public void add(Measurement measurement) {
        List<Measurement> items = readAll();
        items.add(measurement);
        while (items.size() > MAX_ITEMS) {
            int oldest = 0;
            for (int i = 1; i < items.size(); i++) {
                if (items.get(i).time < items.get(oldest).time) {
                    oldest = i;
                }
            }
            items.remove(oldest);
        }
        writeAll(items);
    }

    public void remove(String id) {
        List<Measurement> items = readAll();
        for (int i = items.size() - 1; i >= 0; i--) {
            if (items.get(i).id.equals(id)) {
                items.remove(i);
            }
        }
        writeAll(items);
    }

    public void rename(String id, String label) {
        List<Measurement> items = readAll();
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).id.equals(id)) {
                items.set(i, items.get(i).withLabel(label));
            }
        }
        writeAll(items);
    }

    public void clear() {
        writeAll(new ArrayList<Measurement>());
    }
}
