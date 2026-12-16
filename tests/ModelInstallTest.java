import com.synbios.companion.*;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.concurrent.atomic.AtomicReference;

public class ModelInstallTest{
 static int checks;
 static void check(boolean b){if(!b)throw new AssertionError("Install #"+(checks+1));checks++;}
 static byte[] sample(int version,int mark){
  return ByteBuffer.allocate(192).order(ByteOrder.LITTLE_ENDIAN).putInt(0x46554747).putInt(version).putLong(2).putLong(1).putInt(mark).array();
 }
 static String digest(byte[] bytes)throws Exception{return ReleaseRules.hash(new ByteArrayInputStream(bytes));}
 public static void main(String[] args)throws Exception{
  Path dir=Files.createTempDirectory("synbios-swap");
  File dst=dir.resolve("local.gguf").toFile(),backup=dir.resolve("local.gguf.previous").toFile(),tmp=dir.resolve("input").toFile();
  byte[] a=sample(2,18),b=sample(3,21);AtomicReference<String> index=new AtomicReference<>(digest(a));
  try{
   Files.write(dst.toPath(),a);Files.write(tmp.toPath(),sample(9,0));
   try{ModelInstall.replace(dst,tmp,index.get(),digest(b),x->true,()->false);throw new AssertionError();}
   catch(IOException ok){check(java.util.Arrays.equals(a,Files.readAllBytes(dst.toPath())));}
   Files.write(tmp.toPath(),b);
   try{ModelInstall.replace(dst,tmp,index.get(),digest(b),x->true,()->true);throw new AssertionError();}
   catch(InterruptedIOException ok){check(dst.isFile()&&tmp.isFile());}
   try{ModelInstall.replace(dst,tmp,index.get(),digest(b),x->{index.set(x);return false;},()->false);throw new AssertionError();}
   catch(IOException ok){check(java.util.Arrays.equals(a,Files.readAllBytes(dst.toPath())));check(index.get().equals(digest(a)));}
   Files.move(dst.toPath(),backup.toPath());check(ModelInstall.interrupted(dst));
   ModelInstall.recover(dst,index.get(),()->false);check(dst.isFile()&&!backup.exists());
   Files.move(dst.toPath(),backup.toPath());Files.write(dst.toPath(),b);
   ModelInstall.recover(dst,index.get(),()->false);check(java.util.Arrays.equals(a,Files.readAllBytes(dst.toPath())));
   Files.write(tmp.toPath(),b);
   ModelInstall.replace(dst,tmp,index.get(),digest(b),x->{index.set(x);return true;},()->false);
   check(index.get().equals(digest(b)));check(java.util.Arrays.equals(b,Files.readAllBytes(dst.toPath())));
   Files.write(backup.toPath(),a);ModelInstall.recover(dst,index.get(),()->false);check(!backup.exists());
   Files.write(backup.toPath(),a);
   try{ModelInstall.recover(dst,digest(sample(3,33)),()->false);throw new AssertionError();}
   catch(IOException ok){check(dst.exists()&&backup.exists());}
   System.out.println(checks+" model installation assertions passed");
  }finally{Files.deleteIfExists(tmp.toPath());Files.deleteIfExists(dst.toPath());Files.deleteIfExists(backup.toPath());Files.delete(dir);}
 }
}
