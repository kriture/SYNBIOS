package com.synbios.companion;

import org.json.*;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Only explicitly public, synthetic habitat statistics cross the CIVITAS link. */
public final class Civitas {
    private Civitas(){}
    public static final int LIMIT=128;
    private static final String[] SUPPLIES={"water","fruit","shelter"};
    static int integer(JSONObject object,String key,int max)throws JSONException{
        return integer(object.get(key),max);
    }
    private static int integer(Object value,int max)throws JSONException{
        if(!(value instanceof Integer||value instanceof Long))throw new JSONException("Expected integer");
        long n=((Number)value).longValue();
        if(n<0||n>max)throw new JSONException("Value outside range");
        return (int)n;
    }
    public static String alias(String value)throws JSONException{
        if(value==null||!value.matches("[A-Za-z0-9][A-Za-z0-9 _-]{0,31}")||!value.equals(value.trim()))
            throw new JSONException("Use a public alias of 1–32 letters, digits, spaces, underscores or hyphens.");
        return value;
    }
    public static JSONObject snapshot(JSONArray habitat,String alias)throws JSONException{
        JSONObject h=Habitat.read(habitat);
        JSONObject s=h.has("settlement")?h.getJSONObject("settlement"):Settlement.create(0);
        JSONObject out=new JSONObject().put("schema",1).put("id",UUID.randomUUID().toString())
            .put("alias",alias(alias)).put("scene",h.getInt("scene")).put("round",s.getInt("round"))
            .put("energy",new JSONArray(s.getJSONArray("energy").toString()));
        for(String key:SUPPLIES)out.put(key,s.getInt(key));
        validate(out);return out;
    }
    public static void validate(JSONObject s)throws JSONException{
        if(s.length()!=9||integer(s,"schema",1)!=1)throw new JSONException("Unknown snapshot format");
        Object id=s.get("id"),name=s.get("alias");
        if(!(id instanceof String)||!(name instanceof String))throw new JSONException("Invalid snapshot identity");
        try{if(!UUID.fromString((String)id).toString().equals(id))throw new IllegalArgumentException();}
        catch(IllegalArgumentException e){throw new JSONException("Invalid snapshot ID");}
        alias((String)name);
        integer(s,"scene",Habitat.SCENES.length-1);integer(s,"round",1000000);
        for(String k:SUPPLIES)integer(s,k,99);
        JSONArray energy=s.getJSONArray("energy");
        if(energy.length()!=3)throw new JSONException("Invalid residents");
        for(int i=0;i<3;i++)integer(energy.get(i),6);
    }
    public static void validateLedger(JSONArray stored)throws JSONException{
        if(stored.length()>LIMIT)throw new JSONException("Receipt ledger full");
        Set<String> ids=new HashSet<>();
        for(int i=0;i<stored.length();i++){JSONObject s=stored.getJSONObject(i);validate(s);
            if(!ids.add(s.getString("id")))throw new JSONException("Duplicate receipt");}
    }
    public static JSONArray receive(JSONArray old,JSONObject s)throws JSONException{
        validateLedger(old);validate(s);
        if(old.length()>=LIMIT)throw new JSONException("Receipt ledger full");
        JSONArray copy=new JSONArray(old.toString());
        copy.put(new JSONObject(s.toString()));validateLedger(copy);return copy;
    }
    public static String summary(JSONObject s)throws JSONException{
        validate(s);
        return s.getString("alias")+" · "+Habitat.SCENES[s.getInt("scene")]+"\nRound "+s.getInt("round")
            +" · Water "+s.getInt("water")+" · Fruit "+s.getInt("fruit")+" · Shelter "+s.getInt("shelter")
            +"\nResident energy "+s.getJSONArray("energy").toString()+" / 6";
    }
    public static String history(JSONArray ledger)throws JSONException{
        validateLedger(ledger);StringBuilder b=new StringBuilder();
        for(int i=ledger.length()-1;i>=0;i--)b.append(summary(ledger.getJSONObject(i))).append("\n\n");
        return b.length()==0?"No received snapshots.":b.toString().trim();
    }
}
