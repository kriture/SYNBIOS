package com.synbios.companion;

import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.function.BooleanSupplier;

/** The prior model remains recoverable until the new digest has been committed.
 * A file left in the rollback slot is trusted only if its hash matches the saved digest.
 */
public final class ModelInstall {
    private ModelInstall(){}
    public interface Index {boolean write(String digest);}
    private static File prior(File model){return new File(model.getParentFile(),model.getName()+".previous");}
    public static void header(File candidate)throws IOException {
        byte[] bytes=new byte[24];
        try(DataInputStream stream=new DataInputStream(new FileInputStream(candidate))){stream.readFully(bytes);}
        ByteBuffer b=ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        if(b.getInt()!=0x46554747)throw new IOException("Not a GGUF file");
        int version=b.getInt();long tensors=b.getLong(),metadata=b.getLong();
        if(version<2||version>3||tensors<=0||metadata<=0||tensors>candidate.length()/24||metadata>candidate.length()/12)
            throw new IOException("Invalid or unsupported GGUF header");
    }
    private static void move(File from,File to)throws IOException{
        Files.move(from.toPath(),to.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
    }
    private static boolean matches(File file,String digest,BooleanSupplier cancelled)throws Exception {
        if(!file.isFile())return false;
        try(InputStream in=new FileInputStream(file)){return ReleaseRules.hashMatches(digest,Stability.hash(in,cancelled));}
    }
    public static boolean interrupted(File model){return prior(model).isFile();}
    public static synchronized void recover(File model,String digest,BooleanSupplier cancelled)throws Exception {
        File old=prior(model);
        if(!old.isFile())return;
        if(matches(model,digest,cancelled)){Files.deleteIfExists(old.toPath());return;}
        if(matches(old,digest,cancelled)){move(old,model);return;}
        throw new IOException("Could not authenticate either model after an interrupted import");
    }
    public static synchronized void replace(File model,File incoming,String previous,String digest,Index index,BooleanSupplier cancelled)throws Exception{
        if(!ReleaseRules.hashMatches(digest,digest))throw new IOException("Model digest missing");
        header(incoming);
        recover(model,previous,cancelled);
        if(cancelled.getAsBoolean())throw new InterruptedIOException("Cancelled");
        File old=prior(model);boolean replacing=model.isFile();
        if(replacing)move(model,old);
        boolean installed=false;
        try{
            move(incoming,model);installed=true;
            if(cancelled.getAsBoolean())throw new InterruptedIOException("Cancelled");
            if(!index.write(digest))throw new IOException("Could not commit model integrity record");
        }catch(Exception failure){
            if(replacing)move(old,model);else if(installed)Files.deleteIfExists(model.toPath());
            index.write(previous);throw failure;
        }
        if(replacing)old.delete(); // A failed cleanup is retried by recover().
    }
}
