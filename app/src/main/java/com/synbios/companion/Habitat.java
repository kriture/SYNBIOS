package com.synbios.companion;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;

/** A local, event-driven garden. Growth is deterministic and has no background jobs. */
public final class Habitat {
    private Habitat() {}
    public static final String[] SCENES={"Moon garden","Tidal reef","Amber grove"};
    public static final String[] STAGES={"Seed","Sprout","Bud","Bloom","Canopy"};
    public static final String[] ACTIONS={"Tend the garden","Play with familiar","Explore together"};
    public static int stage(int points){return points>=30?4:points>=14?3:points>=6?2:points>=2?1:0;}
    public static int colour(int scene){return scene==1?0xff52eed3:scene==2?0xffffb368:0xffb599ff;}
    public static JSONObject read(JSONArray stored) throws JSONException {
        if(stored.length()==0)return new JSONObject().put("scene",0).put("growth",0).put("events",new JSONArray());
        JSONObject row=stored.getJSONObject(0);
        if(stored.length()!=1||row.getInt("scene")<0||row.getInt("scene")>=SCENES.length
           ||row.getInt("growth")<0||row.getInt("growth")>1000000||row.getJSONArray("events").length()>50)
            throw new JSONException("Invalid habitat");
        if(row.has("settlement"))Settlement.validate(row.getJSONObject("settlement"));
        return row;
    }
    public static JSONObject act(JSONObject old,int action,long now) throws JSONException {
        if(action<0||action>=ACTIONS.length||now<0)throw new IllegalArgumentException("Invalid interaction");
        JSONArray before=old.getJSONArray("events"), events=new JSONArray();
        for(int i=Math.max(0,before.length()-49);i<before.length();i++)events.put(before.get(i));
        events.put(new JSONObject().put("time",now).put("activity",ACTIONS[action]));
        JSONObject next=new JSONObject().put("scene",old.getInt("scene"))
                .put("growth",Math.min(1000000,old.getInt("growth")+1)).put("events",events);
        if(old.has("settlement")){
            JSONObject residents=new JSONObject(old.getJSONObject("settlement").toString());
            Settlement.visit(residents,action,now);next.put("settlement",residents);
        }
        return next;
    }
    public static String summary(JSONObject state) throws JSONException {
        int growth=state.getInt("growth");
        return SCENES[state.getInt("scene")]+"  ·  "+STAGES[stage(growth)]+"  ·  "+growth+" interactions";
    }
}
