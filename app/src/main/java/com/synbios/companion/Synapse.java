package com.synbios.companion;

import java.io.*;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Builds smaller alternatives without modifying encrypted chat history. */
public final class Synapse {
    private Synapse(){}
    static String clip(String s,int chars){
        if (s.length()<=chars) return s;
        int n=chars-1;
        if(Character.isHighSurrogate(s.charAt(n-1)))n--;
        return s.substring(0,n)+"…";
    }
    // Only our pinned instruction model uses ChatML. Delimiters in user data stay literal.
    private static String turn(String role,String content){
        return "<|"+role+"|>\n"+content.replace("<|","< |")+"<|end|>\n";
    }
    public static final class Window {
        public final String prompt;
        public final int pairs;
        public final boolean notes;
        Window(String profile,String memory,List<String> recent,int count,String latest,boolean chatml) {
            StringBuilder b=new StringBuilder();
            if(chatml){
                String system=profile.isEmpty()?"You are a helpful assistant.":profile;
                b.append(turn("system",system+(memory.isEmpty()?"":"\n"+memory)));
                for(int i=count-1;i>=0;i--) b.append(recent.get(i));
                prompt=b.append(turn("user",latest)).append("<|assistant|>\n").toString();
                pairs=count;
                notes=!memory.isEmpty();
                return;
            }
            if(!profile.isEmpty()) b.append("system: ").append(profile).append('\n');
            if(!memory.isEmpty()) b.append("system: ").append(memory).append('\n');
            for(int i=count-1;i>=0;i--) b.append(recent.get(i));
            prompt=b.append("user: ").append(latest).append("\nassistant: ").toString();
            pairs=count;
            notes=!memory.isEmpty();
        }
    }
    public static List<Window> plan(List<String> roles, List<String> values) throws IOException {
        return plan(roles,values,false);
    }
    public static List<Window> plan(List<String> roles,List<String> values,boolean chatml)throws IOException{
        int last=roles.size()-1;
        if (last<0 || values.size()!=roles.size() || !"user".equals(roles.get(last)))
            throw new IOException("Missing current message");
        String user=values.get(last);
        if(user.length()>262144)throw new IOException("Please shorten this message");
        String profile="", notes="";
        int h=0;
        if(last>0 && "system".equals(roles.get(h)))profile=clip(values.get(h++),1536);
        if(h<last && "system".equals(roles.get(h)))notes=clip(values.get(h++),1200);
        List<String> recent=new ArrayList<>();
        int budget=6600-user.length()-profile.length()-notes.length();
        for(int i=last-1;i>h && recent.size()<10;i-=2) {
            if(!"assistant".equals(roles.get(i))||!"user".equals(roles.get(i-1)))break;
            String question=values.get(i-1), answer=values.get(i);
            if ((long)question.length()+answer.length()+19L>budget)break;
            String pair=chatml?turn("user",question)+turn("assistant",answer):"user: "+question+"\nassistant: "+answer+"\n";
            recent.add(pair); budget-=pair.length();
        }
        List<Window> plans=new ArrayList<>();
        for(int n=recent.size();;n/=2) {
            plans.add(new Window(profile,notes,recent,n,user,chatml));
            if(n==0)break;
        }
        if(!notes.isEmpty())plans.add(new Window(profile,"",recent,0,user,chatml));
        if(profile.length()>240)plans.add(new Window(clip(profile,240),"",recent,0,user,chatml));
        return plans;
    }
    public interface Exchange<T> { T run(Window w) throws IOException; }
    public static final class Result<T> {
        public final T value;
        public final int reduced;
        public final boolean recovered;
        public final Window used;
        Result(T value,int reduced,boolean recovered,Window used){
            this.value=value;this.reduced=reduced;this.recovered=recovered;this.used=used;
        }
    }
    // Only an early transport loss is retried. The native layer confirms zero reply bytes.
    public static <T> Result<T> perform(List<Window> plans,BooleanSupplier stop,Exchange<T> tx) throws IOException {
        boolean recovered=false;
        int i=0;
        while(i<plans.size()){
            if(stop.getAsBoolean())throw new InterruptedIOException("Cancelled");
            Window window=plans.get(i);
            try {
                T value=tx.run(window);
                if(stop.getAsBoolean())throw new InterruptedIOException("Cancelled");
                return new Result<>(value,i,recovered,window);
            } catch (CortexRuntime.ContextFull overflow) {
                ++i;
            } catch (CortexRuntime.BeforeOutput dropped) {
                if(recovered || stop.getAsBoolean()) throw dropped;
                recovered=true;
            }
        }
        throw new IOException("Message exceeds the LOCAL context window. Shorten the draft and retry.");
    }
    public static boolean owns(String state,String saved,String current) {
        return "pending".equals(state) && current!=null && !current.isEmpty() && current.equals(saved);
    }
    public static boolean restorable(String state,String prompt){
        return ("failed".equals(state)||"cancelled".equals(state)||"interrupted".equals(state))
                && prompt!=null && !prompt.trim().isEmpty();
    }
}
