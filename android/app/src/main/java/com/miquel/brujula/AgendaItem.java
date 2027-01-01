package com.miquel.brujula;

import org.json.JSONException;
import org.json.JSONObject;

public class AgendaItem {
    public static final String CAT_GARMIN = "garmin";
    public static final String CAT_CALENDAR = "calendar";
    public static final String CAT_ESTUDIO = "estudio";
    public static final String CAT_HOGAR = "hogar";

    public final String category;
    public final String meta;
    public final String title;
    public final String target;
    public final String sortKey;

    public AgendaItem(String category, String meta, String title, String target, String sortKey) {
        this.category = category;
        this.meta = meta;
        this.title = title;
        this.target = target;
        this.sortKey = sortKey;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("category", category);
        o.put("meta", meta);
        o.put("title", title);
        o.put("target", target);
        o.put("sortKey", sortKey);
        return o;
    }

    public static AgendaItem fromJson(JSONObject o) {
        return new AgendaItem(
                o.optString("category", CAT_CALENDAR),
                o.optString("meta", ""),
                o.optString("title", ""),
                o.optString("target", BrujulaConfig.TARGET_RESUMEN),
                o.optString("sortKey", "99:99")
        );
    }
}
