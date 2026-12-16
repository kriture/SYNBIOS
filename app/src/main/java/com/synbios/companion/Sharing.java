package com.synbios.companion;
public final class Sharing {
 private Sharing(){}
 public static boolean visible(String recipient,String viewer,boolean accepted,boolean revoked){return recipient.equals(viewer)&&accepted&&!revoked;}
 public static boolean canAccept(String recipient,String viewer,boolean revoked){return recipient.equals(viewer)&&!revoked;}
 public static boolean canRevoke(String sender,String viewer){return sender.equals(viewer);}
 public static void validate(String sender,String recipient,String content){
  if(sender.equals(recipient)||content==null||content.trim().isEmpty()||content.length()>16000)throw new IllegalArgumentException("Select another identity and enter 1–16000 characters");
 }
}
