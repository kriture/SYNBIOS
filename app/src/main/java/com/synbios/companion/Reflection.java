package com.synbios.companion;

import org.json.*;

/** User-controlled corrections. Only complete, eligible pairs become model history. */
public final class Reflection {
    private Reflection(){}
    public static final String[] OPTIONS={"Helpful","Exclude this exchange","Clear rating","Shorter replies","More detail"};
    public static boolean eligible(JSONObject question,JSONObject answer,boolean local)throws JSONException{
        if(!"user".equals(question.getString("role"))||!"assistant".equals(answer.getString("role"))
                ||"excluded".equals(answer.optString("rating")))return false;
        return local||("LINK".equals(question.optString("route"))&&"LINK".equals(answer.optString("route"))
                &&!Recall.protectedText(question.getString("content"))&&!Recall.protectedText(answer.getString("content")));
    }
    public static void rate(JSONObject answer,JSONObject persona,int choice,long now)throws JSONException{
        if(!"assistant".equals(answer.getString("role"))||choice<0||choice>=OPTIONS.length)
            throw new JSONException("Invalid feedback");
        if(choice==2){answer.remove("rating");return;}
        if(choice<2){answer.put("rating",choice==0?"helpful":"excluded");return;}
        persona.put("detail",AnimaRules.adjust(persona.optInt("detail"),choice==3?-1:1));
        JSONArray old=persona.optJSONArray("history"),recent=new JSONArray();
        if(old!=null)for(int j=Math.max(0,old.length()-99);j<old.length();j++)recent.put(old.get(j));
        persona.put("history",recent.put(new JSONObject().put("time",now).put("event",OPTIONS[choice])));
    }
    public static String summary(JSONObject a,JSONObject persona){
        String route=a.optString("route","");
        StringBuilder info=new StringBuilder();
        if(route.equals("LOCAL")||route.equals("LINK")){
            info.append(route.equals("LINK")?"Ollama · LINK":a.optBoolean("starter")?"SmolLM2 · LOCAL":"Imported model · LOCAL");
            if(a.has("pairs")){
                info.append("\nEarlier exchanges included · ").append(a.optInt("pairs"));
                if(a.optBoolean("memory")){
                    info.append("\nMemory included · ");
                    if(a.optBoolean("reviews"))info.append("saved reviews");
                    if(a.optBoolean("matches")){
                        if(a.optBoolean("reviews"))info.append(" and ");
                        info.append(a.optBoolean("semantic")?"memory map":"keyword matches");
                    }
                    if(a.optBoolean("clipped"))info.append(" (shortened)");
                }else info.append("\nNo saved memory included");
            }
        }else info.append("Earlier conversation · generation details unavailable");
        String rating=a.optString("rating");
        info.append("\nFeedback · ").append("excluded".equals(rating)?"excluded from new replies":"helpful".equals(rating)?"helpful":"unrated");
        return info.append("\n\n").append(AnimaRules.style(persona.optInt("warmth"),persona.optInt("detail")))
            .append("\n\nExcluding keeps the message visible and omits the entire exchange from future model history. Detail preferences change this identity’s future prompts.").toString();
    }
}
