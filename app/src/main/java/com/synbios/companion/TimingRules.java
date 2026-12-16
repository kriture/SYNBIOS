package com.synbios.companion;
public final class TimingRules {
 private TimingRules(){}
 public static String describe(long start,long verified,long launch,long first,long end){
  if(start>verified||verified>launch||launch>first||first>end)throw new IllegalArgumentException("Invalid timing order");
  return "Hash: "+(verified-start)+" ms; preparation: "+(launch-verified)+" ms; launch to first stdout: "+(first-launch)+" ms; first stdout to exit: "+(end-first)+" ms; total: "+(end-start)+" ms";
 }
}
