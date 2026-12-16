package com.synbios.companion;
import java.util.UUID;
public final class IdentityRules {
 private IdentityRules(){}
 public static String newId(){return UUID.randomUUID().toString();}
 public static String name(String n){if(n==null||n.trim().isEmpty()||n.trim().length()>80||n.indexOf('\n')>=0)throw new IllegalArgumentException("Name must be 1–80 characters");return n.trim();}
 public static String scope(String kind,String id){UUID.fromString(id);return "engine:"+kind+":"+id.length()+":"+id;}
}
