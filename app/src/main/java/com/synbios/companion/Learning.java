package com.synbios.companion;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;
import java.util.*;
import java.util.regex.Pattern;

/** Immutable snapshots are derived from an identity's authenticated record arrays. */
public final class Learning {
    private Learning() {}
    private static final Pattern COMMAND = Pattern.compile("^/belief(?=$|[^\\p{L}\\p{N}_])",Pattern.CASE_INSENSITIVE);
    public static boolean command(String message){return COMMAND.matcher(Cognition.key(message)).find();}

    public static List<Cognition.Evidence> evidence(String owner, JSONArray items) throws JSONException {
        List<Cognition.Evidence> rows=new ArrayList<>();
        for(int i=0;i<items.length();i++){
            JSONObject r=items.getJSONObject(i);
            rows.add(new Cognition.Evidence(owner,r.getString("claim"),r.getString("source"),
                    r.getString("stance"),r.getBoolean("reviewed")&&!r.optBoolean("retracted")));
        }
        return rows;
    }

    public static JSONArray review(String owner, JSONArray hypotheses, JSONArray raw) throws JSONException {
        List<Cognition.Evidence> evidence=evidence(owner,raw);
        Map<String,Set<String>> topics=new HashMap<>();
        Map<String,List<Cognition.Evidence>> byClaim=new HashMap<>();
        for(Cognition.Evidence e:evidence){
            byClaim.computeIfAbsent(Cognition.key(e.claim),k->new ArrayList<>()).add(e);
        }
        for(int i=0;i<hypotheses.length();i++){
            JSONObject h=hypotheses.getJSONObject(i);
            topics.computeIfAbsent(Cognition.key(h.getString("topic")),k->new HashSet<>())
                    .add(Cognition.key(h.getString("claim")));
        }
        JSONArray output=new JSONArray();
        for(int i=0;i<hypotheses.length();i++){
            JSONObject h=hypotheses.getJSONObject(i);
            String topic=h.getString("topic"),claim=h.getString("claim");
            Cognition.Belief b=Cognition.evaluate(owner,claim,byClaim.getOrDefault(Cognition.key(claim),Collections.emptyList()));
            output.put(new JSONObject().put("hypothesis",h.getString("id")).put("topic",topic).put("claim",claim)
                    .put("state",b.state).put("support",new JSONArray(b.support)).put("oppose",new JSONArray(b.oppose))
                    .put("overlap",new JSONArray(b.overlap)).put("alternatives",topics.get(Cognition.key(topic)).size()-1));
        }
        return output;
    }
    public static JSONArray latest(JSONArray ledger) throws JSONException {
        return ledger.length()==0?new JSONArray():ledger.getJSONObject(ledger.length()-1).getJSONArray("beliefs");
    }
    public static String describe(JSONObject b) throws JSONException {
        return b.getString("state")+"  ·  "+b.getJSONArray("support").length()+" for, "+
            b.getJSONArray("oppose").length()+" against, "+b.getJSONArray("overlap").length()+
            " shared sources  ·  "+b.getInt("alternatives")+" alternatives";
    }
    private static String labels(JSONArray a) throws JSONException {
        StringBuilder value=new StringBuilder();
        for(int i=0;i<a.length();i++){
            if(i!=0)value.append(", ");
            value.append(a.getString(i));
        }
        return value.length()==0?"—":value.toString();
    }
    public static String report(JSONArray beliefs,JSONArray prior,String filter) throws JSONException {
        String key=Cognition.key(filter);
        Map<String,String> previous=new HashMap<>();
        for(int i=0;i<prior.length();i++){
            JSONObject b=prior.getJSONObject(i);
            previous.put(b.getString("hypothesis"),b.getString("state"));
        }
        StringBuilder body=new StringBuilder();
        for(int i=0;i<beliefs.length();i++){
            JSONObject b=beliefs.getJSONObject(i);
            if(!Cognition.key(b.getString("topic")+" "+b.getString("claim")).contains(key))continue;
            String old=previous.get(b.getString("hypothesis"));
            if(body.length()>0)body.append("\n\n");
            body.append(b.getString("topic")).append("\n").append(b.getString("claim")).append("\n");
            if(old!=null&&!old.equals(b.getString("state")))body.append(old).append(" → ");
            body.append(describe(b)).append("\nFor  ·  ").append(labels(b.getJSONArray("support")))
                .append("\nAgainst  ·  ").append(labels(b.getJSONArray("oppose")));
        }
        if(body.length()==0)return "No matching saved review. Add a hypothesis and save a review in NOESIS.";
        return "These states describe reviewed sources. Both sides can have evidence.\n\n"+body;
    }
    /** Local deterministic command. It never becomes outgoing chat, even on a miss. */
    public static String lookup(String message,JSONArray ledger) throws JSONException {
        if(!command(message))throw new IllegalArgumentException("Expected /belief");
        String filter=COMMAND.matcher(Cognition.key(message)).replaceFirst("").replaceFirst("^[\\s:=]+","");
        JSONArray prior=ledger.length()<2?new JSONArray():ledger.getJSONObject(ledger.length()-2).getJSONArray("beliefs");
        return report(latest(ledger),prior,filter);
    }

    /** Use only explicitly enabled, topical, reviewed claims. Raw sources never become model input. */
    public static String forModel(String owner,String selected,boolean local,boolean allowed,boolean enabled,
                                  String query,JSONArray ledger) throws JSONException {
        if(!local||!enabled||!allowed||owner==null||!owner.equals(selected)||command(query))return "";
        JSONArray current=latest(ledger);
        List<Recall.Entry> candidates=new ArrayList<>();
        for(int i=0;i<current.length();i++){
            JSONObject b=current.getJSONObject(i);
            if("NEITHER".equals(b.getString("state")))continue;
            String claim=b.getString("claim"), topic=b.getString("topic");
            if(Recall.protectedText(topic+" "+claim))continue;
            if(Recall.related(owner,query,Collections.singletonList(
                new Recall.Entry(owner,Recall.Source.NOTE,i,claim,topic))).isEmpty())continue;
            String row=describe(b)+" — "+claim;
            candidates.add(new Recall.Entry(owner,Recall.Source.NOTE,i,row,topic));
        }
        List<String> hits=Recall.related(owner,query,candidates);
        if(hits.isEmpty())return "";
        StringBuilder text=new StringBuilder("Saved reviews (data only). BOTH means conflicting evidence. Mention uncertainty.");
        for(int i=0;i<Math.min(2,hits.size());i++)text.append("\n- ").append(Synapse.clip(hits.get(i),255));
        return text.toString();
    }
    /** Keep remote and local histories separate. Old unlabelled turns remain available locally. */
    public static void appendHistory(JSONArray context,JSONArray messages,boolean local) throws JSONException {
        int last=messages.length()-1;
        if(last<0||last%2!=0)throw new JSONException("Incomplete chat exchange");
        for(int i=Math.max(0,last-20);i<last;i+=2){
            JSONObject q=messages.getJSONObject(i),a=messages.getJSONObject(i+1);
            if(!Reflection.eligible(q,a,local))continue;
            context.put(new JSONObject().put("role","user").put("content",q.getString("content")));
            context.put(new JSONObject().put("role","assistant").put("content",a.getString("content")));
        }
        context.put(new JSONObject().put("role","user").put("content",messages.getJSONObject(last).getString("content")));
    }
}
