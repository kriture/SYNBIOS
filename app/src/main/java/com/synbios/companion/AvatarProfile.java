package com.synbios.companion;

import org.json.JSONArray;
import org.json.JSONException;

/** Backward-compatible settings in each identity's already encrypted avatar record. */
public final class AvatarProfile {
    public static final int DEFAULT_ACCENT=0xffb58aff;
    private AvatarProfile(){}
    public static boolean depthEnabled(JSONArray record){
        return Boolean.TRUE.equals(record.opt(2));
    }
    public static JSONArray update(JSONArray old,String name,boolean depth) throws JSONException {
        String clean=name.trim();
        if(clean.isEmpty()||clean.codePointCount(0,clean.length())>80)
            throw new IllegalArgumentException("Familiar name must contain 1–80 characters");
        JSONArray record=new JSONArray(old.toString());
        record.put(0,clean);
        if(record.isNull(1))record.put(1,DEFAULT_ACCENT);
        record.put(2,depth);
        return record;
    }
}
