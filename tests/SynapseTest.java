import com.synbios.companion.*;
import java.util.*;
import java.io.*;

public class SynapseTest {
 static int n;
 static void check(boolean ok){if(!ok)throw new AssertionError("Synapse #"+(n+1));n++;}
 static String repeat(String v,int count){return String.join("",Collections.nCopies(count,v));}
 public static void main(String[] args)throws Exception{
  List<Synapse.Window> windows=Synapse.plan(
   Arrays.asList("system","system","assistant","user","assistant","user","assistant","user"),
   Arrays.asList("core","memory","orphan","old","older","recent","new","request \uD83C\uDF19"));
  check(windows.size()==4);
  check(windows.get(0).pairs==2&&!windows.get(0).prompt.contains("orphan"));
  check(windows.get(1).prompt.contains("recent")&&!windows.get(1).prompt.contains("old"));
  check(windows.get(2).pairs==0&&windows.get(2).notes);
  check(!windows.get(3).notes&&windows.get(3).prompt.equals("system: core\nuser: request \uD83C\uDF19\nassistant: "));
  int[] calls={0};
  Synapse.Result<String> reduced=Synapse.perform(windows,()->false,w->{
     if(calls[0]++==0)throw new CortexRuntime.BeforeOutput();
     if(w.pairs>0)throw new CortexRuntime.ContextFull();
     return w.prompt;
  });
  check(reduced.recovered && reduced.reduced==2 && reduced.used.notes && calls[0]==4);
  calls[0]=0;
  try{Synapse.perform(windows,()->false,w->{calls[0]++;throw new CortexRuntime.BeforeOutput();});throw new AssertionError();}
  catch(CortexRuntime.BeforeOutput expected){check(calls[0]==2);}
  calls[0]=0;
  try{Synapse.perform(windows,()->false,w->{calls[0]++;throw new IOException("Partial output");});throw new AssertionError();}
  catch(IOException expected){check(calls[0]==1);}
  try{Synapse.perform(windows,()->true,w->{throw new AssertionError();});throw new AssertionError();}
  catch(InterruptedIOException e){check(true);}
  try{Synapse.perform(windows,()->false,w->{throw new CortexRuntime.ContextFull();});throw new AssertionError();}
  catch(IOException e){check(e.getMessage().contains("Shorten"));}
  check(Synapse.owns("pending","ticket","ticket"));
  check(!Synapse.owns("completed","ticket","ticket")&&!Synapse.owns("pending","a","b"));
  check(Synapse.restorable("cancelled","line")&&!Synapse.restorable("completed","line"));
  check(Synapse.restorable("interrupted","line")&&!Synapse.restorable("failed","  "));
  List<Synapse.Window> clipped=Synapse.plan(Arrays.asList("system","user"),Arrays.asList(repeat("x",1534)+"😀abc","question"));
  check(!clipped.get(0).prompt.contains("\uD83D"));
  if(System.getenv("CORTEX_HOST")!=null) {
    File exe=new File(System.getenv("CORTEX_HOST")),model=new File(System.getenv("CORTEX_GGUF"));
    String sha;try(InputStream file=new FileInputStream(model)){sha=Stability.hash(file,()->false);}
    // Large complete turns exceed the real tiny model tokenizer's capacity.
    List<Synapse.Window> over=Synapse.plan(Arrays.asList("user","assistant","user"),
          Arrays.asList(repeat("zx ",1300),"response","Once upon a time"));
    try(CortexRuntime r=new CortexRuntime()){
      Synapse.Result<CortexRuntime.Reply> actual=Synapse.perform(over,()->false,w->
        r.run(exe,model,"owner",sha,w.prompt,24,()->false,p->{}));
      check(actual.reduced==1 && actual.value.sequence==1 && actual.used.pairs==0);
      System.out.println("Real GGUF oversized history reduced and retried with latest message");
    }
  }
  System.out.println(n+" SYNAPSE assertions passed (includes fault-injected retry rules)");
 }
}
