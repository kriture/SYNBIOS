package com.synbios.companion;
import java.io.*;
import java.security.*;
import java.util.function.BooleanSupplier;
public final class Stability{
 private Stability(){}
 public static String copyModel(InputStream in,OutputStream out,long limit,BooleanSupplier cancelled)throws Exception{
  if(limit<4)throw new IOException("Invalid size limit");
  MessageDigest md=MessageDigest.getInstance("SHA-256");
  DataInputStream data=new DataInputStream(in);byte[] magic=new byte[4];data.readFully(magic);
  if(!java.util.Arrays.equals(magic,new byte[]{71,71,85,70}))throw new IOException("Not a GGUF file");
  if(cancelled.getAsBoolean())throw new InterruptedIOException("Cancelled");
  out.write(magic);md.update(magic);long total=4;byte[] b=new byte[1048576];int n;
  while((n=data.read(b))!=-1){if(cancelled.getAsBoolean())throw new InterruptedIOException("Cancelled");if(n>limit-total)throw new IOException("Model exceeds size limit");total+=n;md.update(b,0,n);out.write(b,0,n);}
  if(cancelled.getAsBoolean())throw new InterruptedIOException("Cancelled");
  return hex(md.digest());
 }
 public static String hash(InputStream in,BooleanSupplier cancelled)throws Exception{
  MessageDigest md=MessageDigest.getInstance("SHA-256");byte[] b=new byte[1048576];int n;
  while((n=in.read(b))!=-1){if(cancelled.getAsBoolean())throw new InterruptedIOException("Cancelled");md.update(b,0,n);}
  if(cancelled.getAsBoolean())throw new InterruptedIOException("Cancelled");return hex(md.digest());
 }
 private static String hex(byte[] bytes){StringBuilder text=new StringBuilder();for(byte b:bytes)text.append(String.format(java.util.Locale.ROOT,"%02x",b&255));return text.toString();}
}
