import com.synbios.companion.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class CortexRuntimeTest {
    static int checks;
    static void check(boolean ok){ if(!ok)throw new AssertionError("Cortex #"+(checks+1)); checks++; }
    static File exe,model;
    static String sha;
    static CortexRuntime.Reply run(CortexRuntime r,String owner,String text) throws IOException {
        return r.run(exe,model,owner,sha,text,18,()->false,part->{});
    }
    public static void main(String[] args) throws Exception {
        if(System.getenv("CORTEX_HOST")==null || System.getenv("CORTEX_GGUF")==null){
            System.out.println("SKIPPED native integration: set CORTEX_HOST and CORTEX_GGUF");
            return;
        }
        exe=new File(System.getenv("CORTEX_HOST"));model=new File(System.getenv("CORTEX_GGUF"));
        try(InputStream input=new FileInputStream(model)){sha=Stability.hash(input,()->false);}
        System.out.println("Linux host GGUF SHA-256 "+sha);
        try(CortexRuntime r=new CortexRuntime()){
            ArrayList<String> progress=new ArrayList<>();
            CortexRuntime.Reply a=r.run(exe,model,"a",sha,"Once upon a time",24,()->false,progress::add);
            check(a.pid>0 && a.sequence==1 && !a.reused);
            check(!progress.isEmpty() && a.frames>0 && a.text.length()>0);
            check(a.outputTokens<=24 && a.outputTokens>0);
            check(r.loaded());
            CortexRuntime.Reply b=run(r,"a","One morning");
            check(b.reused && b.pid==a.pid && b.sequence==2);
            System.out.println("Real inference on host, same PID: "+a.metrics()+" / "+b.metrics());
            char[] big=new char[18000]; Arrays.fill(big,'x');
            try {run(r,"a",new String(big)); throw new AssertionError();}catch(CortexRuntime.ContextFull expected){check(r.loaded());}
            CortexRuntime.Reply c=run(r,"a","Once upon a time");
            check(c.sequence==3 && c.pid==a.pid);
            CortexRuntime.Reply d=run(r,"b","It was a sunny day");
            check(d.sequence==1 && !d.reused && a.pid!=d.pid);
            AtomicBoolean cancel=new AtomicBoolean();
            try {
                r.run(exe,model,"b",sha,"Once upon a time",100,cancel::get,
                    s->{cancel.set(true);r.reset();});
                throw new AssertionError("cancel failed");
            }catch(IOException expected){check(cancel.get() && !r.loaded());}
            CortexRuntime.Reply after=run(r,"b","Once upon a time");
            check(!after.reused && after.sequence==1);
            r.trimIdle();check(!r.loaded());
            try{r.run(exe,model,"a",sha,"test",257,()->false,x->{});throw new AssertionError();}
            catch(IOException expected){check(!r.loaded());}
        }
        try(CortexRuntime idle=new CortexRuntime(80,30000)){
            run(idle,"b","Once upon a time");
            for(int i=0; i<50 && idle.loaded(); i++)Thread.sleep(20);
            check(!idle.loaded());
        }
        System.out.println(checks+" CORTEX assertions passed (real Linux worker, host fixture only)");
    }
}
