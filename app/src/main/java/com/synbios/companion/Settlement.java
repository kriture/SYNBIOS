package com.synbios.companion;

import org.json.*;

/** Three residents share a finite garden. Catch-up is local and limited to one day. */
public final class Settlement {
    private Settlement(){}
    public static final long STEP=30L*60*1000;
    public static final String[] NAMES={"Iris","Sol","Echo"};
    public static final String[] ROLES={"Gardener","Gatherer","Keeper"};
    private static final int CAP=48;
    private static int bound(int n){return Math.max(0,Math.min(99,n));}
    public static JSONObject create(long now)throws JSONException{
        return new JSONObject().put("active",false).put("at",now).put("round",0)
            .put("water",4).put("fruit",3).put("shelter",1)
            .put("energy",new JSONArray().put(4).put(4).put(4)).put("journal",new JSONArray());
    }
    public static void validate(JSONObject s)throws JSONException{
        s.getBoolean("active");
        if(s.getLong("at")<0||s.getInt("round")<0||s.getInt("round")>1000000||s.getJSONArray("journal").length()>12)
            throw new JSONException("Invalid garden clock");
        for(String key:new String[]{"water","fruit","shelter"})
            if(s.getInt(key)!=bound(s.getInt(key)))throw new JSONException("Invalid supply count");
        JSONArray e=s.getJSONArray("energy");
        if(e.length()!=3)throw new JSONException("Invalid population");
        for(int i=0;i<3;i++)if(e.getInt(i)<0||e.getInt(i)>6)throw new JSONException("Invalid energy");
        JSONArray journal=s.getJSONArray("journal");
        for(int i=0;i<journal.length();i++)if(journal.getString(i).length()>250)throw new JSONException("Invalid record");
    }
    public static int catchUp(JSONObject s,long now)throws JSONException{
        validate(s);
        if(!s.getBoolean("active")||now<s.getLong("at"))return 0;
        long due=(now-s.getLong("at"))/STEP;
        int steps=(int)Math.min(CAP,due);
        for(int i=0;i<steps;i++)tick(s);
        if(steps>0)s.put("at",due>CAP?now:s.getLong("at")+steps*STEP);
        return steps;
    }
    public static void toggle(JSONObject s,long now)throws JSONException{
        if(now<0)throw new IllegalArgumentException();
        catchUp(s,now);s.put("active",!s.getBoolean("active")).put("at",now);
    }
    public static void visit(JSONObject s,int action,long now)throws JSONException{
        catchUp(s,now);
        if(!s.getBoolean("active"))return;
        if(action==0)s.put("water",bound(s.getInt("water")+3));
        else if(action==1){
            JSONArray e=s.getJSONArray("energy");
            for(int i=0;i<3;i++)e.put(i,Math.min(6,e.getInt(i)+1));
        }else if(action==2)s.put("fruit",bound(s.getInt("fruit")+2));
    }
    public static void tick(JSONObject s)throws JSONException{
        int round=s.getInt("round"),water=s.getInt("water"),fruit=s.getInt("fruit"),shelter=s.getInt("shelter");
        JSONArray energy=s.getJSONArray("energy");
        StringBuilder event=new StringBuilder();
        if(round%5==4){water=bound(water+3);event.append("Rain. ");}
        for(int i=0;i<3;i++){
            int actor=(round+i)%3,level=energy.getInt(actor);
            String decision;
            if(level<=1){
                if(fruit>0){fruit--;level+=4;decision="ate fruit";}
                else{level+=shelter>0?2:1;decision="rested";}
            }else if(water<=1||actor==1){
                water=bound(water+3);level--;decision="collected water";
            }else if(fruit<3||actor==0){
                water-=2;fruit=bound(fruit+3);level--;decision="grew fruit";
            }else if(shelter<8&&fruit>3){
                fruit-=2;level--;shelter++;decision="built shelter";
            }else if(level<5){
                level=Math.min(6,level+2);decision="rested";
            }else{
                int partner=energy.getInt(0)<energy.getInt(1)?0:1;
                energy.put(partner,Math.min(6,energy.getInt(partner)+1));
                level--;decision="helped "+NAMES[partner];
            }
            energy.put(actor,level);
            event.append(NAMES[actor]).append(" ").append(decision).append(". ");
        }
        JSONArray list=s.getJSONArray("journal");
        while(list.length()>=12)list.remove(0);
        list.put(event.toString().trim());
        s.put("round",Math.min(1000000,round+1)).put("water",water).put("fruit",fruit).put("shelter",shelter);
    }
    public static String summary(JSONObject s)throws JSONException{
        StringBuilder out=new StringBuilder("Round "+s.getInt("round")+(s.getBoolean("active")?" · Active":" · Paused"));
        out.append("\nWater ").append(s.getInt("water")).append("  ·  Fruit ").append(s.getInt("fruit")).append("  ·  Shelter ").append(s.getInt("shelter")).append("\n");
        for(int i=0;i<3;i++)out.append("\n").append(NAMES[i]).append(" · ").append(ROLES[i]).append(" · energy ").append(s.getJSONArray("energy").getInt(i)).append("/6");
        JSONArray journal=s.getJSONArray("journal");
        if(journal.length()>0)out.append("\n\nLast round\n").append(journal.getString(journal.length()-1));
        return out.append("\n\nThese simulated residents share supplies. When active they take a turn every 30 minutes, calculated on return for up to one day. Tend adds water, play restores energy and exploring finds fruit.").toString();
    }
}
