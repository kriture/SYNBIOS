import com.synbios.companion.*;
import org.json.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;

public class SettlementTest {
    static int n;
    static void check(boolean ok){if(!ok)throw new AssertionError("Garden "+(n+1));n++;}
    public static void main(String[] args)throws Exception{
        JSONObject state=Settlement.create(0);
        check(Settlement.catchUp(state,Settlement.STEP*3)==0);
        Settlement.toggle(state,100);
        check(Settlement.catchUp(state,10)==0);
        check(Settlement.catchUp(state,100+Settlement.STEP-1)==0);
        check(Settlement.catchUp(state,100+Settlement.STEP*2+3)==2);
        check(state.getInt("round")==2&&state.getJSONArray("journal").length()==2);
        check(Settlement.catchUp(state,1000*Settlement.STEP)==48);
        check(Settlement.catchUp(state,1000*Settlement.STEP)==0&&state.getJSONArray("journal").length()==12);
        for(int i=0;i<1000;i++){Settlement.tick(state);Settlement.validate(state);}
        check(state.getInt("round")==1050);
        check(Settlement.summary(state).contains("Iris")&&Settlement.summary(state).contains("Sol")&&Settlement.summary(state).contains("Echo"));
        JSONObject h=Habitat.read(new JSONArray()).put("settlement",Settlement.create(0).put("active",true));
        JSONObject h2=Habitat.act(h,0,1);
        check(h.getJSONObject("settlement").getInt("water")==4&&h2.getJSONObject("settlement").getInt("water")==7);
        h2=Habitat.act(h2,1,2);h2=Habitat.act(h2,2,3);
        check(h2.getJSONObject("settlement").getJSONArray("energy").getInt(0)==5&&h2.getJSONObject("settlement").getInt("fruit")==5);
        JSONObject records=new JSONObject();for(String key:Archive.kinds())records.put(key,new JSONArray());
        records.getJSONArray("habitat").put(h2);
        JSONObject document=Archive.pack("River",new JSONArray(),records);
        JSONObject restored=Habitat.read(Archive.restore(document.toString()).getJSONObject("records").getJSONArray("habitat"));
        check(!restored.getJSONObject("settlement").getBoolean("active"));
        h2.getJSONObject("settlement").put("water",-2);
        try{Archive.restore(document.toString());throw new AssertionError();}catch(JSONException ok){n++;}
        check(AvatarState.attention(100,150)==0&&AvatarState.attention(100,100)==1);
        check(AvatarState.attention(1250,100)==.5f&&AvatarState.attention(1900,100)==0);
        String fixture=new String(Files.readAllBytes(Paths.get("device-tests/worlds.sv1")),StandardCharsets.UTF_8);
        JSONObject worlds=Archive.restore(PortableVault.open(fixture,"WorldsTestOnly23".toCharArray()));
        check(worlds.getJSONObject("records").getJSONArray("context").getString(0).equals("Migration marker = Ocean"));
        System.out.println(n+" settlement, avatar and Worlds migration assertions passed");
    }
}
