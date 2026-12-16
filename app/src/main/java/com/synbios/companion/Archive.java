package com.synbios.companion;
import java.util.*;
import java.io.*;
import org.json.*;

/** Portable record allowlist. Never restore execution grants, active modules, pending work,
 * endpoints, device diagnostics, cross-owner offers or device-specific keys. */
public final class Archive {
    private Archive(){}
    private static final String[] LEGACY={"profile","avatar","context","experiences","memory-links","memory-archive",
            "research-journal","hypotheses","evidence","tasks","anima"};
    private static final String[] EXTRA={"cognitive-revisions","explorer","habitat","modules"};
    public static List<String> kinds(){
        List<String> out=new ArrayList<>(Arrays.asList(LEGACY));
        out.addAll(Arrays.asList(EXTRA));out.add("civitas");out.add("avatar-assets");return out;
    }
    public static JSONArray deny() throws JSONException {
        return new JSONArray().put(new JSONObject().put("version",0).put("grants",new JSONArray()).put("action","restored default deny"));
    }
    public static JSONObject pack(String name,JSONArray chat,JSONObject records) throws JSONException {
        return new JSONObject().put("schema",2).put("name",IdentityRules.name(name)).put("chat",chat).put("records",records);
    }
    /** Exact authenticated plaintext replay detection; not identity matching. */
    public static String fingerprint(String plain) throws Exception {
        byte[] digest=java.security.MessageDigest.getInstance("SHA-256").digest(plain.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return java.util.Base64.getEncoder().encodeToString(digest);
    }
    /** Stable replay signature for merely reformatted authenticated JSON. Array order
     * and all values are preserved; this is not fuzzy matching or identity merging.
     * The prefix distinguishes the new format from historical exact-byte digests. */
    public static String canonicalFingerprint(String plain) throws Exception {
        StringBuilder canonical=new StringBuilder();
        appendCanonical(new JSONObject(plain),canonical,0);
        return "C1:"+fingerprint(canonical.toString());
    }
    private static void appendCanonical(Object value,StringBuilder out,int depth) throws Exception {
        if(depth>96)throw new IOException("Backup nesting exceeds limit");
        if(value instanceof JSONObject){
            JSONObject obj=(JSONObject)value;
            List<String> keys=new ArrayList<>();
            Iterator<?> names=obj.keys();while(names.hasNext()){
                Object name=names.next();if(!(name instanceof String))throw new IOException("Unexpected JSON key");
                keys.add((String)name);
            }
            Collections.sort(keys);
            out.append('{');
            for(int i=0;i<keys.size();i++){
                if(i>0)out.append(',');
                String key=keys.get(i);out.append(JSONObject.quote(key)).append(':');
                appendCanonical(obj.get(key),out,depth+1);
            }
            out.append('}');
        }else if(value instanceof JSONArray){
            JSONArray array=(JSONArray)value;out.append('[');
            for(int i=0;i<array.length();i++){
                if(i>0)out.append(',');
                appendCanonical(array.get(i),out,depth+1);
            }
            out.append(']');
        }else if(value==null||value==JSONObject.NULL){out.append("null");}
        else if(value instanceof String){out.append(JSONObject.quote((String)value));}
        else if(value instanceof Number){out.append(JSONObject.numberToString((Number)value));}
        else if(value instanceof Boolean){out.append(value.toString());}
        else throw new IOException("Unexpected JSON type");
    }
    public static boolean alreadyImported(JSONArray ledger,String fingerprint) throws JSONException {
        for(int i=0;i<ledger.length();i++) if(fingerprint.equals(ledger.getString(i))) return true;
        return false;
    }
    public static JSONObject restore(String plain) throws Exception {
        JSONObject src=new JSONObject(plain);
        int version=src.has("schema")?src.getInt("schema"):1;
        if(version!=1&&version!=2)throw new IOException("Unsupported backup");
        JSONObject raw=src.getJSONObject("records"),clean=new JSONObject();
        for(String kind:LEGACY)clean.put(kind,raw.getJSONArray(kind));
        for(String kind:EXTRA)clean.put(kind,version==1?new JSONArray():raw.getJSONArray(kind));
        JSONArray receipts=raw.has("civitas")?raw.getJSONArray("civitas"):new JSONArray();
        Civitas.validateLedger(receipts);clean.put("civitas",receipts);
        JSONArray assets=raw.has("avatar-assets")?raw.getJSONArray("avatar-assets"):new JSONArray();
        AvatarAssets.read(assets);clean.put("avatar-assets",assets);
        JSONArray chat=src.getJSONArray("chat");
        for(int i=0;i<chat.length();i++){
            JSONObject row=chat.getJSONObject(i);
            if(!(i%2==0?"user":"assistant").equals(row.getString("role"))||!(row.get("content") instanceof String))
                throw new IOException("Invalid conversation");
            row.remove("route");
        }
        if(chat.length()%2!=0)throw new IOException("Conversation is incomplete");
        JSONArray modules=clean.getJSONArray("modules");
        for(int i=0;i<modules.length();i++){
            JSONObject m=modules.getJSONObject(i);
            ModuleRules.validate(m.getString("name"),m.getString("template"));
            m.getInt("version");m.put("state","draft").put("id",IdentityRules.newId()).remove("history");
        }
        JSONObject habitat=Habitat.read(clean.getJSONArray("habitat"));
        if(habitat.has("settlement"))habitat.getJSONObject("settlement").put("active",false);
        JSONArray revisions=clean.getJSONArray("cognitive-revisions");
        if(revisions.length()>100)throw new IOException("Too many snapshots");
        for(int i=0;i<revisions.length();i++){
            JSONObject snap=revisions.getJSONObject(i);
            snap.getLong("time");
            JSONArray beliefs=snap.getJSONArray("beliefs");
            for(int j=0;j<beliefs.length();j++){
                JSONObject b=beliefs.getJSONObject(j);
                b.getString("hypothesis");b.getString("topic");b.getString("claim");Learning.describe(b);
                if(!Reasoning.state(b.getJSONArray("support").length()>0,b.getJSONArray("oppose").length()>0)
                        .equals(b.getString("state")))throw new IOException("Inconsistent review");
            }
        }
        Learning.review("restore",clean.getJSONArray("hypotheses"),clean.getJSONArray("evidence"));
        return pack(src.getString("name"),chat,clean);
    }
}
