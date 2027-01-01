package com.umotion.app.ui.routes;

import android.content.Context;

import androidx.annotation.Nullable;

import com.umotion.app.R;

/** Codes saved in Firestore, in words the user can read. */
public final class RouteText {

    private RouteText() { }

    /** Route.label, e.g. MOST_COVERED gives "Most covered". */
    public static String label(Context context, @Nullable String label) {
        if ("FASTEST".equals(label)) {
            return context.getString(R.string.routes_label_fastest);
        }
        if ("MOST_COVERED".equals(label)) {
            return context.getString(R.string.routes_label_covered);
        }
        return label != null && !label.isEmpty() ? label : context.getString(R.string.nav_routes);
    }

    /** HazardReport.type, e.g. FALLEN_TREE gives "Fallen tree". */
    public static String hazard(Context context, @Nullable String type) {
        switch (type == null ? "" : type) {
            case "FLOOD": return context.getString(R.string.report_type_flood);
            case "FALLEN_TREE": return context.getString(R.string.report_type_fallen_tree);
            case "BLOCKED": return context.getString(R.string.report_type_blocked);
            case "SLIPPERY": return context.getString(R.string.report_type_slippery);
            default: return context.getString(R.string.report_type_other);
        }
    }
}
