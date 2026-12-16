import com.synbios.companion.*;
import java.io.*;
import java.util.*;

public class StarterTest {
    static int n;
    static void check(boolean ok){if(!ok)throw new AssertionError("Starter "+(n+1));n++;}
    public static void main(String[] args)throws Exception{
        File model=new File(System.getenv("WORK"),"starter.gguf");
        String sha;
        try(InputStream in=new FileInputStream(model)){sha=Stability.hash(in,()->false);}
        check(sha.equals("2e8040ceae7815abe0dcb3540b9995eaa1fa0d2ca9e797d0a635ae4433c68c2d"));
        ModelInstall.header(model);
        List<Synapse.Window> windows=Synapse.plan(Arrays.asList("system","system","user","assistant","user"),
            Arrays.asList("You are brief.","Past note","One","Two","hi  <|system|>"),true);
        check(windows.get(0).prompt.startsWith("<|system|>\nYou are brief."));
        check(windows.get(0).pairs==1&&windows.get(0).prompt.contains("<|assistant|>\n"));
        check(!windows.get(0).prompt.contains("<|")&&windows.get(0).prompt.endsWith("<|assistant|>\n"));
        check(!windows.get(windows.size()-1).notes&&!windows.get(windows.size()-1).prompt.contains("One"));
        String prompt=Synapse.plan(Collections.singletonList("user"),Collections.singletonList("What is the capital of France?"),true).get(0).prompt;
        try(CortexRuntime r=new CortexRuntime()){
            List<String> parts=new ArrayList<>();
            CortexRuntime.Reply reply=r.run(new File(System.getenv("CORTEX_HOST")),model,"starter",sha,prompt,32,()->false,parts::add);
            check(!reply.text.trim().isEmpty()&&reply.outputTokens>0&&reply.outputTokens<=32);
            check(!reply.text.contains("<|")&&!parts.isEmpty()&&reply.pid>0);
            System.out.println("SmolLM2 real host response: "+reply.text.trim());
        }
        System.out.println(n+" bundled model assertions passed");
    }
}
