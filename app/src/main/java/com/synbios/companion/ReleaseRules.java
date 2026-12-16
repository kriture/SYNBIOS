package com.synbios.companion;
import java.io.*;
import java.security.*;
public final class ReleaseRules{
 private ReleaseRules(){}
 public static String hash(InputStream in)throws IOException,NoSuchAlgorithmException{
  MessageDigest d=MessageDigest.getInstance("SHA-256");byte[] b=new byte[65536];int n;
  while((n=in.read(b))!=-1)d.update(b,0,n);
  StringBuilder s=new StringBuilder();for(byte x:d.digest())s.append(String.format(java.util.Locale.ROOT,"%02x",x&255));return s.toString();
 }
 public static boolean hashMatches(String expected,String actual){return expected!=null&&actual!=null&&expected.matches("[a-f0-9]{64}")&&MessageDigest.isEqual(expected.getBytes(java.nio.charset.StandardCharsets.US_ASCII),actual.getBytes(java.nio.charset.StandardCharsets.US_ASCII));}
}
