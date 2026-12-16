package com.synbios.companion;
public final class ResearchRules{
 private ResearchRules(){}
 public static boolean transition(String from,String to){return ("queued".equals(from)&&("investigating".equals(to)||"cancelled".equals(to)))||("investigating".equals(from)&&("evaluated".equals(to)||"cancelled".equals(to)));}
 public static String bounded(String value,int max){if(value==null||value.trim().isEmpty()||value.trim().length()>max)throw new IllegalArgumentException("Invalid research text");return value.trim();}
 public static String evaluation(boolean support,boolean oppose){return Reasoning.state(support,oppose);}
}
