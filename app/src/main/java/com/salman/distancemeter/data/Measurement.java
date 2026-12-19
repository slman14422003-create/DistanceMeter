package com.salman.distancemeter.data;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.UUID;

public final class Measurement {

    public final String id;
    public final String type;
    public final double value;
    public final String unit;
    public final String label;
    public final long time;
    public final String thumb;
    public final String note;

    public Measurement(String id, String type, double value, String unit, String label,
                       long time, String thumb, String note) {
        this.id = id;
        this.type = type;
        this.value = value;
        this.unit = unit;
        this.label = label == null ? "" : label;
        this.time = time;
        this.thumb = thumb;
        this.note = note == null ? "" : note;
    }

    public static Measurement create(String type, double value, String unit, String label,
                                     String thumb, String note) {
        return new Measurement(UUID.randomUUID().toString(), type, value, unit, label,
                System.currentTimeMillis(), thumb, note);
    }

    public Measurement withLabel(String newLabel) {
        return new Measurement(id, type, value, unit, newLabel, time, thumb, note);
    }

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id);
        o.put("type", type);
        o.put("value", value);
        o.put("unit", unit);
        o.put("label", label);
        o.put("time", time);
        o.put("note", note);
        if (thumb != null) {
            o.put("thumb", thumb);
        }
        return o;
    }

    public static Measurement fromJson(JSONObject o) throws JSONException {
        return new Measurement(
                o.getString("id"),
                o.getString("type"),
                o.getDouble("value"),
                o.getString("unit"),
                o.optString("label", ""),
                o.getLong("time"),
                o.has("thumb") ? o.getString("thumb") : null,
                o.optString("note", ""));
    }
}
