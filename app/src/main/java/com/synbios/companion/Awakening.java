package com.synbios.companion;

import java.io.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Same checks run against an actual GGUF on the host and in the Android app. */
public final class Awakening {
    private static final String PROBE="user: Reply with a short greeting.\nassistant: ";
    private Awakening(){}
    public static String verify(File file,String expected,BooleanSupplier stop) throws Exception {
        if(!file.isFile())throw new FileNotFoundException("Import a GGUF first");
        String digest;
        try(InputStream in=new FileInputStream(file)){digest=Stability.hash(in,stop);}
        if(!ReleaseRules.hashMatches(expected,digest))throw new IOException("Model integrity mismatch");
        return digest;
    }
    private static long elapsed(long start){return (System.nanoTime()-start)/1000000;}
    private static void checkStop(BooleanSupplier stop)throws IOException{
        if(stop.getAsBoolean())throw new InterruptedIOException("Cancelled");
    }
    private static CortexRuntime.Reply measure(CortexRuntime runtime, File worker,File model,
            String owner,String expected,int cap,BooleanSupplier stop,StringBuilder log) throws Exception{
        checkStop(stop);
        long start=System.nanoTime();
        String sha=verify(model,expected,stop);
        long hashMs=elapsed(start);
        CortexRuntime.Reply reply=runtime.run(worker,model,owner,sha,PROBE,cap,stop,p->{});
        checkStop(stop);
        log.append("PASS LOCAL output • ").append(reply.metrics()).append("\n")
           .append("  SHA-256 ").append(hashMs).append(" ms • total including hash ")
           .append(elapsed(start)).append(" ms\n");
        return reply;
    }
    public static boolean reused(int pidA,int serialA,int pidB,int serialB,boolean warm){
        return pidA>0 && pidA==pidB && serialA==1 && serialB==2 && warm;
    }
    /** Standalone, synthetic prompts only. All evidence stays local until the owner copies it. */
    public static void exercise(CortexRuntime runtime,File worker,File model,String id,String expected,
            BooleanSupplier stop,Consumer<String> phase,StringBuilder log) throws Exception{
        runtime.reset();
        String owner="diagnostic/"+id;
        try{
            checkStop(stop);
            if(!model.isFile()){log.append("SKIPPED LOCAL • no imported GGUF\n");return;}
            if(!worker.canExecute())throw new IOException("Native worker unavailable");
            phase.accept("1/4 • cold LOCAL reply");
            CortexRuntime.Reply cold=measure(runtime,worker,model,owner,expected,24,stop,log);
            log.append("PASS imported model SHA-256 ").append(expected)
               .append(" (").append(model.length()).append(" bytes)\n");
            phase.accept("2/4 • repeat LOCAL reply");
            CortexRuntime.Reply warm=measure(runtime,worker,model,owner,expected,24,stop,log);
            boolean reuse=!cold.reused && reused(cold.pid,cold.sequence,warm.pid,warm.sequence,warm.reused);
            log.append(reuse?"PASS same loaded worker • requests 1 and 2\n":"FAIL worker reuse • second request did not reuse the first worker\n");
            checkStop(stop);
            phase.accept("3/4 • interrupt a synthetic reply");
            String sha=verify(model,expected,stop);
            AtomicBoolean injected=new AtomicBoolean();
            boolean interrupted=false;
            try{
                runtime.run(worker,model,owner,sha,PROBE,24,()->stop.getAsBoolean() || injected.get(),part->{
                    if(injected.compareAndSet(false,true))runtime.reset();
                });
            }catch(InterruptedIOException expectedStop){
                checkStop(stop);
                interrupted=injected.get() && !runtime.loaded();
            }
            checkStop(stop);
            log.append(interrupted?"PASS injected cancellation after first decoded output\n":"FAIL injected cancellation\n");
            phase.accept("4/4 • reply after cancellation");
            CortexRuntime.Reply recovered=measure(runtime,worker,model,owner,expected,12,stop,log);
            boolean restart=interrupted && !recovered.reused && recovered.sequence==1;
            log.append(restart?"PASS fresh worker after cancellation\n":"FAIL recovery evidence\n");
        }finally{runtime.reset();}
    }
    public static String continuity(String previous,String current,boolean owner,boolean same,boolean populated){
        if(previous==null || previous.isEmpty())return "PENDING • baseline saved. Relaunch in a new process and check restart.";
        if(previous.equals(current))return "PENDING • still in the baseline process. Fully stop and relaunch the app.";
        if(!owner)return "PARTIAL • this identity was not selected at launch";
        if(!same)return "PARTIAL • snapshot changed. This can include edits. Check saved notes and reset the baseline.";
        return populated?"PASS same selected identity and unchanged saved memory after process restart":
                "PASS same selected identity after process restart\nSKIPPED saved memory • no notes or experiences in baseline";
    }
    public static String result(String report,boolean cancelled){
        if(cancelled)return "Cancelled • incomplete";
        if(report.startsWith("FAIL ")||report.contains("\nFAIL "))return "Checks found a failure";
        return "Review results • manual checks remain";
    }
}
