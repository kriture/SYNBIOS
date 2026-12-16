package com.synbios.companion;
public final class StreamRules {
 private StreamRules(){}
 public static String preview(CharSequence text){
  int end=text.length();
  if(end>0&&Character.isHighSurrogate(text.charAt(end-1)))end--;
  int start=Math.max(0,end-8192);
  if(start<end&&Character.isLowSurrogate(text.charAt(start)))start++;
  return (start>0?"…":"")+text.subSequence(start,end);
 }
}
