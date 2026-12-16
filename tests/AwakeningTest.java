import com.synbios.companion.*;
import java.io.*;
import java.util.*;
public class AwakeningTest {
 static int n;
 static void check(boolean ok){if(!ok)throw new AssertionError("Awakening "+(n+1));n++;}
 static String evidence(String prior,String now,boolean owner,boolean same,boolean memory){
  return Awakening.continuity(prior,now,owner,same,memory);
 }
 public static void main(String[] args)throws Exception{
  check(Awakening.reused(4,1,4,2,true));
  check(!Awakening.reused(4,1,3,2,true));
  check(!Awakening.reused(4,1,4,2,false));
  check(!Awakening.reused(4,1,4,1,true));
  check(!Awakening.reused(4,0,4,2,true));
  check(evidence(null,"a",true,true,true).startsWith("PENDING"));
  check(evidence("a","a",true,true,true).startsWith("PENDING"));
  check(evidence("a","b",true,true,true).startsWith("PASS"));
  check(evidence("a","b",false,true,true).startsWith("PARTIAL"));
  check(evidence("a","b",true,false,true).startsWith("PARTIAL"));
  check(evidence("a","b",true,true,false).contains("SKIPPED"));
  check(Awakening.result("PASS mock\nFAIL failure",false).contains("failure"));
  check(Awakening.result("PASS mock",true).startsWith("Cancelled"));
  check(!Awakening.result("PASS mock",false).contains("PASS"));
  if(System.getenv("CORTEX_HOST")!=null){
   File exe=new File(System.getenv("CORTEX_HOST")),model=new File(System.getenv("CORTEX_GGUF"));
   String sha; try(InputStream input=new FileInputStream(model)){sha=Stability.hash(input,()->false);}
   try(CortexRuntime runtime=new CortexRuntime()){
    StringBuilder log=new StringBuilder();List<String> phases=new ArrayList<>();
    Awakening.exercise(runtime,exe,model,"test",sha,()->false,phases::add,log);
    System.out.println("Host integration (Linux test model):\n"+log);
    check(phases.size()==4);
    check(!runtime.loaded()&&!log.toString().contains("FAIL"));
    check(log.toString().contains("PASS same loaded worker"));
    check(log.toString().contains("PASS injected cancellation"));
    check(log.toString().contains("PASS fresh worker"));
    check(!log.toString().contains("Reply with a short greeting"));
    try{Awakening.exercise(runtime,exe,model,"test","wrong",()->false,x->{},new StringBuilder());throw new AssertionError();}
    catch(IOException ex){check(ex.getMessage().contains("integrity")&&!runtime.loaded());}
    try{Awakening.exercise(runtime,exe,model,"test",sha,()->true,x->{},new StringBuilder());throw new AssertionError();}
    catch(InterruptedIOException ex){check(!runtime.loaded());}
    StringBuilder missing=new StringBuilder();
    Awakening.exercise(runtime,exe,new File("no-model-here.gguf"),"test",sha,()->false,x->{},missing);
    check(missing.toString().startsWith("SKIPPED"));
   }
  }
  System.out.println(n+" AWAKENING assertions passed (restart outcomes use synthetic cases)");
 }
}
