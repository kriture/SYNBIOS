package com.synbios.companion;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.*;
import java.util.Base64;
import java.nio.charset.StandardCharsets;
public final class PortableVault{
 private static final SecureRandom RNG=new SecureRandom();
 private static final byte[] AAD="SYNBIOS-backup-v1".getBytes(StandardCharsets.UTF_8);
 private PortableVault(){}
 private static SecretKey key(char[] password,byte[] salt)throws Exception{
  if(password.length<12)throw new IllegalArgumentException("Use at least 12 characters");
  PBEKeySpec spec=new PBEKeySpec(password,salt,600000,256);
  try{return new SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(),"AES");}finally{spec.clearPassword();}
 }
 public static String seal(String plain,char[] password)throws Exception{
  byte[] salt=new byte[16],iv=new byte[12];RNG.nextBytes(salt);RNG.nextBytes(iv);
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key(password,salt),new GCMParameterSpec(128,iv));c.updateAAD(AAD);
  Base64.Encoder e=Base64.getEncoder();return "SV1:"+e.encodeToString(salt)+":"+e.encodeToString(iv)+":"+e.encodeToString(c.doFinal(plain.getBytes(StandardCharsets.UTF_8)));
 }
 public static String open(String blob,char[] password)throws Exception{
  if(blob.length()>16000000)throw new IllegalArgumentException("Backup too large");
  String[] p=blob.split(":",4);if(p.length!=4||!p[0].equals("SV1"))throw new IllegalArgumentException("Invalid backup format");
  Base64.Decoder d=Base64.getDecoder();byte[] salt=d.decode(p[1]),iv=d.decode(p[2]);if(salt.length!=16||iv.length!=12)throw new IllegalArgumentException("Invalid backup parameters");
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(password,salt),new GCMParameterSpec(128,iv));c.updateAAD(AAD);return new String(c.doFinal(d.decode(p[3])),StandardCharsets.UTF_8);
 }
 public static String owner(String scope){
  String candidate=scope.startsWith("engine:")?scope.substring(scope.lastIndexOf(':')+1):scope;
  try{String id=java.util.UUID.fromString(candidate).toString();return id.equals(candidate)?id:null;}catch(IllegalArgumentException e){return null;}
 }
}
