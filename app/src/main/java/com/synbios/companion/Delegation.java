package com.synbios.companion;
public final class Delegation{
 private Delegation(){}
 public static boolean ready(String state,long due,long now,boolean stopped,boolean granted){return "approved".equals(state)&&due<=now&&!stopped&&granted;}
 public static boolean transition(String from,String to){return ("proposed".equals(from)&&("approved".equals(to)||"cancelled".equals(to)))||("approved".equals(from)&&("running".equals(to)||"cancelled".equals(to)))||("running".equals(from)&&("completed".equals(to)||"failed".equals(to)||"interrupted".equals(to)));}
}
