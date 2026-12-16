package com.synbios.companion;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Timer;
import java.util.TimerTask;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Only weights persist. Each successful exchange closes a native context. */
public final class CortexRuntime implements Closeable {
    private static final int MAGIC = 0x53594231, MAX_REPLY = 1048576;
    private final Timer timer = new Timer("cortex-guard", true);
    private final long idleMs, timeoutMs;
    private Session current;
    private TimerTask guard;
    private boolean closed;
    private int lease;

    public CortexRuntime() { this(120000,300000); }
    public CortexRuntime(long idle, long timeout) {
        if (idle<1 || timeout<1) throw new IllegalArgumentException("Timeout");
        idleMs=idle; timeoutMs=timeout;
    }
    public static final class ContextFull extends IOException {
        private static final long serialVersionUID=1L;
        public ContextFull(){super("Prompt too long for this model window");}
    }
    public static final class BeforeOutput extends IOException {
        private static final long serialVersionUID=1L;
        public BeforeOutput(){super("Worker closed before producing output");}
    }
    private static final class Session {
        final Process child;
        final String owner, sha, path;
        final DataInputStream from;
        final DataOutputStream to;
        int pid, served;
        boolean active;
        volatile boolean expired;
        Session(File exe, File model, String owner, String sha) throws IOException {
            this.owner=owner; this.sha=sha; path=model.getAbsolutePath();
            child=new ProcessBuilder(exe.getAbsolutePath(),path).redirectError(new File("/dev/null")).start();
            from=new DataInputStream(new BufferedInputStream(child.getInputStream()));
            to=new DataOutputStream(new BufferedOutputStream(child.getOutputStream()));
        }
    }
    private void clearGuard() {
        ++lease;
        if (guard!=null) {guard.cancel(); guard=null; timer.purge();}
    }
    private void arm(Session s, long delay) {
        clearGuard();
        final int serial=lease;
        guard=new TimerTask(){
            public void run(){
                synchronized(CortexRuntime.this) {
                    if(current==s && serial==lease) {
                        s.expired=s.active;
                        reset();
                    }
                }
            }
        };
        timer.schedule(guard,delay);
    }
    public synchronized boolean loaded(){
        return current!=null && current.pid>0 && current.child.isAlive();
    }
    public synchronized void trimIdle(){if(current!=null && !current.active)reset();}
    public synchronized void reset(){
        clearGuard();
        Session s=current; current=null;
        if(s!=null) s.child.destroyForcibly();
    }
    @Override public synchronized void close(){closed=true; reset(); timer.cancel();}
    private synchronized Session acquire(File exe,File model,String owner,String sha,BooleanSupplier cancel) throws IOException {
        if (closed || cancel.getAsBoolean()) throw new InterruptedIOException("Cancelled");
        if (current!=null && current.active) throw new IOException("Local worker busy");
        if (current!=null && (!loaded() || !current.sha.equals(sha) || !current.owner.equals(owner)
                || !current.path.equals(model.getAbsolutePath()))) reset();
        if (current==null) current=new Session(exe,model,owner,sha);
        current.active=true;
        arm(current,timeoutMs);
        return current;
    }
    private synchronized void finish(Session s, boolean clean) {
        if(s!=current) return;
        if (!clean) { reset(); return; }
        s.active=false;
        arm(s,idleMs);
    }
    public static final class Reply {
        public final String text;
        public final int pid, sequence, inputTokens, outputTokens, frames;
        public final boolean reused;
        public final long launchMs, firstMs, totalMs;
        Reply(String value,Session s,Frames f,boolean reused,long begin,long ready,long end) {
            text=value; pid=s.pid; sequence=s.served; this.reused=reused;
            inputTokens=f.prompt; outputTokens=f.generated; frames=f.count;
            launchMs=(ready-begin)/1000000;
            firstMs=(f.first-ready)/1000000;
            totalMs=(end-begin)/1000000;
        }
        public String metrics(){
            return (reused?"WARM":"COLD")+" • request "+sequence+" • "+inputTokens+" in / "+
                outputTokens+" out • "+frames+" pieces • acquire/load "+launchMs+
                " ms • ready to first piece "+firstMs+" ms • worker total "+totalMs+" ms";
        }
    }
    /** Present contiguous bytes to a single UTF-8 decoder even for split tokens. */
    private static final class Frames extends InputStream {
        final DataInputStream wire;
        int remaining, bytes, count, prompt, generated, seq;
        boolean done;
        long first;
        Frames(DataInputStream wire){this.wire=wire;}
        @Override public int read() throws IOException {
            byte[] b=new byte[1];
            return read(b,0,1)<0?-1:b[0]&255;
        }
        @Override public int read(byte[] b,int off,int len) throws IOException {
            if(len==0) return 0;
            if(done) return -1;
            if(remaining==0) {
                int n=wire.readInt();
                if(n==-1 && count==0) throw new ContextFull();
                if(n==0) {
                    prompt=wire.readInt(); generated=wire.readInt(); seq=wire.readInt(); done=true;
                    return -1;
                }
                if(n==-2) throw new IOException("Native decoding failed");
                if(n<1 || n>65536 || bytes+n>MAX_REPLY || count>=256)
                    throw new IOException("Invalid worker frame");
                if(count++==0)first=System.nanoTime();
                remaining=n; bytes+=n;
            }
            int n=Math.min(len,remaining);
            wire.readFully(b,off,n); remaining-=n; return n;
        }
    }
    public Reply run(File exe,File model,String owner,String sha,String prompt,int limit,
                     BooleanSupplier cancel,Consumer<String> preview) throws IOException {
        byte[] input=prompt.getBytes(StandardCharsets.UTF_8);
        if(input.length>262144)throw new ContextFull();
        if(input.length==0 || limit<1 || limit>256 || owner==null || owner.isEmpty() ||
           !ReleaseRules.hashMatches(sha,sha)) throw new IOException("Invalid local request");
        long begin=System.nanoTime();
        Session s=acquire(exe,model,owner,sha,cancel);
        boolean clean=false;
        Frames f=new Frames(s.from);
        try {
            boolean warm=s.pid!=0;
            if (!warm) {
                if(s.from.readInt()!=MAGIC || (s.pid=s.from.readInt())<=0)
                    throw new IOException("Worker could not load this GGUF");
            }
            long ready=System.nanoTime();
            if(cancel.getAsBoolean()) throw new InterruptedIOException("Cancelled");
            s.to.writeInt(limit); s.to.writeInt(input.length); s.to.write(input); s.to.flush();

            char[] buf=new char[1024];
            StringBuilder value=new StringBuilder();
            int n;
            long last=0;
            try(InputStreamReader reader=new InputStreamReader(f,StandardCharsets.UTF_8)) {
            while ((n=reader.read(buf))!=-1) {
                if (cancel.getAsBoolean()) throw new InterruptedIOException("Cancelled");
                value.append(buf,0,n);
                long now=System.nanoTime();
                if (last==0 || now-last>=80000000L) {
                    preview.accept(StreamRules.preview(value)); last=now;
                }
            }
            if (cancel.getAsBoolean()) throw new InterruptedIOException("Cancelled");
            }
            if (!f.done || f.prompt<=0 || f.prompt>2048-limit || f.generated<f.count ||
                    f.generated>limit || f.seq!=s.served+1) throw new IOException("Invalid completion");
            String result=value.toString().trim();
            if(result.isEmpty())throw new IOException("Empty local response");
            s.served=f.seq;
            clean=true;
            return new Reply(result,s,f,warm,begin,ready,System.nanoTime());
        } catch(ContextFull tooLong) {
            clean=true; throw tooLong;
        } catch(IOException e) {
            if (s.expired) throw new InterruptedIOException("Local request timed out");
            if (cancel.getAsBoolean()) throw new InterruptedIOException("Cancelled");
            if (f.count==0 && (e instanceof EOFException || !s.child.isAlive())) throw new BeforeOutput();
            if (e instanceof EOFException) throw new IOException("Local worker stopped during generation");
            throw e;
        } finally { finish(s,clean); }
    }
}
