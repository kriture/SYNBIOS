package com.synbios.companion;
import java.util.*;
public final class EvidenceRules {
 private EvidenceRules(){}
 public static String confidence(Set<String> supports,Set<String> opposes){
  if(supports.isEmpty()&&opposes.isEmpty())return "INSUFFICIENT";
  if(!supports.isEmpty()&&!opposes.isEmpty())return "CONFLICTED";
  return "ONE_SIDED_REVIEWED";
 }
 public static Set<String> overlap(Set<String>a,Set<String>b){Set<String> r=new TreeSet<>(a);r.retainAll(b);return r;}
}
