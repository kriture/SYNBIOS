package com.synbios.companion;
public final class AnimaRules {
 private AnimaRules(){}
 public static int adjust(int value,int delta){if(delta!=1&&delta!=-1)throw new IllegalArgumentException("Invalid feedback");return Math.max(-5,Math.min(5,value+delta));}
 public static String style(int warmth,int detail){
  return (warmth>0?"Prefer a warm tone.":warmth<0?"Prefer a direct tone.":"Use a balanced tone.")+" "+(detail>0?"Prefer detailed answers.":detail<0?"Prefer concise answers.":"Use appropriate detail.");
 }
 public static int increment(int value){return Math.min(10000,Math.max(0,value)+1);}
}
