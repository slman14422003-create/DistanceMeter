package com.salman.distancemeter.data;

import android.content.Context;

import com.salman.distancemeter.R;
import com.salman.distancemeter.measure.LengthUnit;
import com.salman.distancemeter.util.UnitFormatter;

import java.text.DateFormat;
import java.util.Date;

public final class RecordFormatter {

    private RecordFormatter() {
    }

    public static String typeLabel(Context context, String type) {
        if (RecordType.ANGLE.equals(type)) {
            return context.getString(R.string.type_angle);
        } else if (RecordType.HEIGHT.equals(type)) {
            return context.getString(R.string.type_height);
        } else if (RecordType.REFERENCE.equals(type)) {
            return context.getString(R.string.type_reference);
        } else if (RecordType.KNOWN.equals(type)) {
            return context.getString(R.string.type_known);
        } else if (RecordType.WALK.equals(type)) {
            return context.getString(R.string.type_walk);
        } else if (RecordType.AREA.equals(type)) {
            return context.getString(R.string.type_area);
        } else if (RecordType.POINTS.equals(type)) {
            return context.getString(R.string.type_points);
        } else if (RecordType.FAR.equals(type)) {
            return context.getString(R.string.type_far);
        }
        return type;
    }

    public static String valueText(Context context, Measurement m) {
        if (RecordType.UNIT_SQM.equals(m.unit)) {
            return UnitFormatter.area(context, m.value) + " (" + UnitFormatter.hectares(context, m.value) + ")";
        }
        if (RecordType.UNIT_AUTO.equals(m.unit)) {
            return UnitFormatter.auto(context, m.value);
        }
        LengthUnit unit = LengthUnit.fromName(m.unit, LengthUnit.M);
        return UnitFormatter.withUnit(context, m.value, unit);
    }

    public static String dateText(Measurement m) {
        return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(m.time));
    }

    public static String shareText(Context context, Measurement m) {
        StringBuilder sb = new StringBuilder();
        if (!m.label.isEmpty()) {
            sb.append(m.label).append('\n');
        }
        sb.append(typeLabel(context, m.type)).append(": ").append(valueText(context, m)).append('\n');
        if (!m.note.isEmpty()) {
            sb.append(m.note).append('\n');
        }
        sb.append(dateText(m));
        return sb.toString();
    }
}
