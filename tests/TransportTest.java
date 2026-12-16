import com.synbios.companion.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

public class TransportTest {
    private static final String hash=String.join("",Collections.nCopies(64,"a"));
    private static final File fixture=new File("tests/pipe-fixture.py").getAbsoluteFile();
    private static int assertions=0;
    private static void check(boolean result){
        if(!result)throw new AssertionError("Transport #"+(assertions+1));assertions++;
    }
    private static CortexRuntime.Reply request(CortexRuntime runtime,File input,AtomicBoolean cancelled) throws IOException{
        return runtime.run(fixture,input,"owner",hash,"fixture",32,cancelled::get,x->{});
    }
    private static void mode(File input,String mode)throws Exception {Files.write(input.toPath(),mode.getBytes("UTF-8"));}
    public static void main(String[] args)throws Exception {
        File input=File.createTempFile("synbios-synthetic",".txt");
        AtomicBoolean cancelled=new AtomicBoolean();
        try{
            try(CortexRuntime r=new CortexRuntime()){
                mode(input,"fail-first");
                Synapse.Result<CortexRuntime.Reply> reply=Synapse.perform(
                    Synapse.plan(Arrays.asList("user"),Arrays.asList("test")),()->false,w->request(r,input,cancelled));
                check(reply.recovered);
                check(reply.value.text.equals("A🌙猫⟐"));
                check(reply.value.frames==11);
                for(String bad:new String[]{"oversize","partial","old"}){
                    r.reset();mode(input,bad);
                    AtomicInteger requests=new AtomicInteger();
                    try{Synapse.perform(Synapse.plan(Arrays.asList("user"),Arrays.asList("test")),()->false,
                            w->{requests.incrementAndGet();return request(r,input,cancelled);});
                        throw new AssertionError("unexpected success "+bad);
                    }catch(IOException ex){check(!r.loaded()&&requests.get()==1);}
                }
            }
            mode(input,"stall");
            try(CortexRuntime r=new CortexRuntime(500,200)){
                long t=System.nanoTime();
                try{request(r,input,cancelled);throw new AssertionError("deadline");}
                catch(InterruptedIOException e){check(e.getMessage().contains("timed out")&&!r.loaded());}
                check(System.nanoTime()-t<5000000000L);
            }
            try(CortexRuntime r=new CortexRuntime(500,10000)){
                FutureTask<Boolean> pending=new FutureTask<>(()->{
                    try{request(r,input,cancelled);return false;}
                    catch(InterruptedIOException e){return true;}
                });
                Thread t=new Thread(pending);t.setDaemon(true);t.start();
                Thread.sleep(120);
                cancelled.set(true);r.reset();
                check(pending.get(4,TimeUnit.SECONDS)&&!r.loaded());
            }
        }finally{input.delete();}
        System.out.println(assertions+" worker pipe assertions passed (simulated failures and UTF-8, no inference)");
    }
}
