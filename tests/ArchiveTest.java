import com.synbios.companion.*;
import org.json.*;
public class ArchiveTest {
    static int n;
    static void check(boolean b){if(!b)throw new AssertionError("Archive #"+(n+1));n++;}
    static void reject(JSONObject o)throws Exception{
        try{Archive.restore(o.toString());throw new AssertionError("Unsafe restore");}
        catch(java.io.IOException|JSONException|IllegalArgumentException expected){n++;}
    }
    public static void main(String[] args)throws Exception{
        JSONObject records=new JSONObject();for(String k:Archive.kinds())records.put(k,new JSONArray());
        JSONArray chat=new JSONArray().put(new JSONObject().put("role","user").put("content","Hi").put("route","LINK"))
            .put(new JSONObject().put("role","assistant").put("content","Hello").put("route","LINK"));
        JSONObject doc=Archive.pack("Star",chat,records);
        JSONObject legacy=new JSONObject(doc.toString());legacy.remove("schema");
        for(String key:new String[]{"cognitive-revisions","habitat","modules","explorer"})legacy.getJSONObject("records").remove(key);
        check(Archive.restore(legacy.toString()).getJSONObject("records").getJSONArray("habitat").length()==0);
        records.put("backend",new JSONArray().put("endpoint")).put("evolution",new JSONArray().put("grant")).put("delegation",new JSONArray().put("approved"));
        records.getJSONArray("modules").put(new JSONObject().put("name","Focus").put("template","Focus on {{input}}")
            .put("state","active").put("version",2).put("id","old"));
        JSONObject home=Habitat.read(new JSONArray());
        for(int i=0;i<52;i++)home=Habitat.act(home,i%3,i);
        records.getJSONArray("habitat").put(home);
        records.getJSONArray("cognitive-revisions").put(new JSONObject().put("time",92L).put("beliefs",new JSONArray()));
        records.getJSONArray("context").put("garden flower = Blue Iris");
        records.put("avatar",AvatarProfile.update(new JSONArray().put("Nyx").put(0xff412bc0),"Nyx",true));
        char[] pass="synthetic fixture password".toCharArray();
        String encrypted=PortableVault.seal(doc.toString(),pass);
        String fingerprint=Archive.fingerprint(doc.toString());
        JSONArray ledger=new JSONArray();
        check(!Archive.alreadyImported(ledger,fingerprint));
        ledger.put(fingerprint);
        check(Archive.alreadyImported(ledger,Archive.fingerprint(PortableVault.open(encrypted,pass))));
        check(Archive.alreadyImported(ledger,Archive.fingerprint(PortableVault.open(PortableVault.seal(doc.toString(),pass),pass))));
        check(!Archive.alreadyImported(ledger,Archive.fingerprint(doc.toString()+" ")));
        String normalized=Archive.canonicalFingerprint(doc.toString());
        check(normalized.startsWith("C1:"));
        check(normalized.equals(Archive.canonicalFingerprint(doc.toString(2))));
        check(Archive.canonicalFingerprint("{\"a\":1,\"b\":[true,null,\"x\"]}")
            .equals(Archive.canonicalFingerprint("{ \"b\":[true,null,\"x\"], \"a\":1 }")));
        check(!Archive.canonicalFingerprint("{\"a\":[1,2]}").equals(Archive.canonicalFingerprint("{\"a\":[2,1]}")));
        check(!Archive.canonicalFingerprint("{\"a\":1}").equals(Archive.canonicalFingerprint("{\"a\":\"1\"}")));
        check(!Archive.canonicalFingerprint("{\"a\":null}").equals(Archive.canonicalFingerprint("{}")));
        check(!Archive.canonicalFingerprint("{\"a\":1}").equals(Archive.canonicalFingerprint("{\"a\":2}")));
        check(!Archive.alreadyImported(ledger,normalized));ledger.put(normalized);
        check(Archive.alreadyImported(ledger,Archive.canonicalFingerprint(doc.toString(2))));
        check(!encrypted.contains("Blue Iris"));
        JSONObject clean=Archive.restore(PortableVault.open(encrypted,pass));JSONObject data=clean.getJSONObject("records");
        check(AvatarProfile.depthEnabled(data.getJSONArray("avatar"))&&data.getJSONArray("avatar").getInt(1)==0xff412bc0);
        check(data.getJSONArray("context").getString(0).contains("Blue Iris"));check(data.getJSONArray("cognitive-revisions").length()==1);
        check(!data.has("backend")&&!data.has("delegation")&&!data.has("evolution"));
        check(Archive.deny().getJSONObject(0).getJSONArray("grants").length()==0);
        check(!clean.getJSONArray("chat").toString().contains("LINK"));
        JSONObject staged=data.getJSONArray("modules").getJSONObject(0);
        check("draft".equals(staged.getString("state"))&&!"old".equals(staged.getString("id")));
        JSONObject garden=Habitat.read(data.getJSONArray("habitat"));
        check(garden.getInt("growth")==52&&garden.getJSONArray("events").length()==50);
        check(Habitat.stage(garden.getInt("growth"))==4);check(Habitat.stage(0)==0&&Habitat.stage(6)==2);
        check(Habitat.stage(2)==1&&Habitat.stage(14)==3);check(Habitat.colour(0)!=Habitat.colour(1));
        try{Habitat.act(home,12,123L);throw new AssertionError();}catch(IllegalArgumentException ok){n++;}
        reject(new JSONObject(doc.toString()).put("schema",92));
        reject(new JSONObject(doc.toString()).put("chat",new JSONArray().put(chat.getJSONObject(0))));
        chat.getJSONObject(0).put("role","system");reject(doc);chat.getJSONObject(0).put("role","user");
        home.put("scene",99);reject(doc);home.put("scene",0);
        records.remove("cognitive-revisions");reject(doc);
        System.out.println(n+" ARCHIVE and EDEN assertions passed");
    }
}
