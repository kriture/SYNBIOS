package com.synbios.companion;
public final class Reasoning {
 private Reasoning(){}
 public static String state(boolean support,boolean oppose){
  return support?(oppose?"BOTH":"SUPPORTED"):(oppose?"OPPOSED":"NEITHER");
 }
 public static boolean transition(String before,String after){
  return ("proposed".equals(before)&&("approved".equals(after)||"rejected".equals(after)))||
         ("approved".equals(before)&&("completed".equals(after)||"cancelled".equals(after)));
 }
}
