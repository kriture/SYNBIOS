import com.synbios.companion.*;
import java.util.*;
import org.json.*;

public class LearningTest {
    private static int n;
    private static void check(boolean b){if(!b)throw new AssertionError("Learning #"+(n+1));n++;}
    private static JSONObject hypothesis(String id,String claim)throws Exception{
        return new JSONObject().put("id",id).put("topic","Moon garden").put("claim",claim).put("revisions",new JSONArray());
    }
    private static JSONObject source(String claim,String source,String side,boolean ok)throws Exception{
        return new JSONObject().put("claim",claim).put("source",source).put("stance",side).put("reviewed",ok);
    }
    private static JSONArray snapshot(JSONArray beliefs)throws Exception{
        return new JSONArray().put(new JSONObject().put("beliefs",beliefs).put("time",1L));
    }
    public static void main(String[] args)throws Exception{
        JSONArray h=new JSONArray().put(hypothesis("a","Iris blooms")).put(hypothesis("b","Iris is dormant"))
            .put(hypothesis("c","iris IS dormant")).put(hypothesis("d","Private code 1725"));
        JSONArray raw=new JSONArray().put(source("IRIS blooms","  Diary A ","supports",true))
            .put(source("Iris blooms","diary A","supports",true)).put(source("Iris blooms","Diary A","opposes",true))
            .put(source("Iris blooms","not reviewed","opposes",false)).put(source("Private code 1725","Diary","supports",true));
        JSONArray first=Learning.review("self",h,raw);JSONObject row=first.getJSONObject(0);
        check(row.getInt("alternatives")==2);check(row.getJSONArray("support").length()==1);
        check(row.getJSONArray("oppose").length()==1);check(row.getJSONArray("overlap").length()==1);
        check(row.getString("state").equals("BOTH"));check(first.getJSONObject(1).getString("state").equals("NEITHER"));
        JSONArray ledger=snapshot(first);
        check(Learning.command("/BELIEF"));check(!Learning.command("/beliefs"));check(Learning.command("/belief:Garden"));
        String lookup=Learning.lookup("/belief iris",ledger);
        check(lookup.contains("diary a")&&lookup.contains("BOTH")&&!lookup.contains("Private code"));
        check(Learning.lookup("/belief Jupiter",ledger).contains("No matching"));
        check(!Learning.forModel("self","second",true,true,true,"garden",ledger).contains("Iris"));
        check(Learning.forModel("self","self",false,true,true,"garden",ledger).isEmpty());
        check(Learning.forModel("self","self",true,false,true,"garden",ledger).isEmpty());
        check(Learning.forModel("self","self",true,true,false,"garden",ledger).isEmpty());
        check(Learning.forModel("self","self",true,true,true,"boats",ledger).isEmpty());
        String review=Learning.forModel("self","self",true,true,true,"iris garden",ledger);
        check(review.contains("BOTH")&&review.contains("Iris blooms"));
        check(!review.contains("diary")&&!review.contains("1725")&&!review.contains("dormant"));
        raw.getJSONObject(2).put("retracted",true);
        JSONArray second=Learning.review("self",h,raw);
        ledger.put(snapshot(second).get(0));
        check(Learning.lookup("/belief iris",ledger).contains("BOTH → SUPPORTED"));
        check("BOTH".equals(first.getJSONObject(0).getString("state")));
        String context=Learning.forModel("self","self",true,true,true,"iris",ledger);
        check(context.contains("SUPPORTED")&&!context.contains("diary"));
        List<Synapse.Window> plans=Synapse.plan(Arrays.asList("system","system","user"),Arrays.asList("profile",context,"garden"));
        check(plans.get(0).prompt.contains("Iris blooms")&&plans.get(0).prompt.endsWith("garden\nassistant: "));
        JSONArray turns=new JSONArray();
        for(String[] r:new String[][]{{"user","legacy",""},{"assistant","legacy reply",""},{"user","local","LOCAL"},
            {"assistant","iris reply","LOCAL"},{"user","remote","LINK"},{"assistant","remote reply","LINK"},{"user","ask","LINK"}})
            turns.put(new JSONObject().put("role",r[0]).put("content",r[1]).put("route",r[2]));
        JSONArray remote=new JSONArray(),local=new JSONArray();Learning.appendHistory(remote,turns,false);Learning.appendHistory(local,turns,true);
        check(remote.length()==3&&local.length()==7);check(!remote.toString().contains("local")&&!remote.toString().contains("legacy"));
        check(!remote.toString().contains("route")&&remote.toString().contains("ask"));
        System.out.println(n+" LEARNING assertions passed");
    }
}
