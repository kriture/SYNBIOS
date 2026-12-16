import com.synbios.companion.*;
import org.json.*;

public class ReflectionTest {
    static int count;
    static void check(boolean ok){if(!ok)throw new AssertionError("Reply review "+(count+1));count++;}
    static JSONObject turn(String role,String text)throws Exception{
        return new JSONObject().put("route","LINK").put("role",role).put("content",text);
    }
    public static void main(String[] args)throws Exception{
        JSONObject q=turn("user","First"),a=turn("assistant","First reply"),persona=new JSONObject();
        JSONArray messages=new JSONArray().put(q).put(a).put(turn("user","Continue"));
        check(Reflection.eligible(q,a,false));
        Reflection.rate(a,persona,1,1);
        check(!Reflection.eligible(q,a,true)&&!Reflection.eligible(q,a,false));
        check(Reflection.summary(a,persona).contains("excluded"));
        JSONArray context=new JSONArray();
        Learning.appendHistory(context,messages,true);
        check(context.length()==1&&context.getJSONObject(0).getString("content").equals("Continue"));
        check(messages.length()==3&&messages.getJSONObject(1).getString("content").equals("First reply"));
        Reflection.rate(a,persona,0,2);check(Reflection.eligible(q,a,true));
        Reflection.rate(a,persona,2,3);check(!a.has("rating"));
        check(!Reflection.eligible(q,turn("assistant","secret = umbrella"),false));
        check(!Reflection.eligible(q,turn("assistant","Not shared").put("route","LOCAL"),false));
        for(int i=0;i<120;i++)Reflection.rate(a,persona,3,i);
        check(persona.getInt("detail")==-5&&persona.getJSONArray("history").length()==100);
        Reflection.rate(a,persona,4,130);check(persona.getInt("detail")==-4);
        a.put("pairs",4).put("semantic",true).put("memory",true).put("matches",true).put("route","LOCAL").put("starter",true);
        String summary=Reflection.summary(a,persona);
        check(summary.contains("memory map")&&summary.contains("SmolLM2")&&summary.contains("4"));
        a.put("memory",false);check(!Reflection.summary(a,persona).contains("memory map"));
        try{Reflection.rate(q,persona,1,99);throw new AssertionError();}catch(JSONException ok){count++;}
        System.out.println(count+" reply feedback assertions passed");
    }
}
