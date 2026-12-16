package com.synbios.companion;
import java.util.*;
import java.text.Normalizer;

/** Owner-reviewed evidence only; never interprets model output as a fact. */
public final class Cognition {
 private Cognition(){}
 public static String key(String s){return Normalizer.normalize(s,Normalizer.Form.NFKC).trim().replaceAll("[\\s\\p{Z}]+"," ").toLowerCase(Locale.ROOT);}
 public static final class Evidence {
  public final String owner,claim,source,stance; public final boolean reviewed;
  public Evidence(String o,String c,String s,String st,boolean r){owner=o;claim=c;source=s;stance=st;reviewed=r;}
 }
 public static final class Belief {
  public final Set<String> support,oppose,overlap; public final String state;
  private Belief(Set<String>s,Set<String>o){support=Collections.unmodifiableSet(s);oppose=Collections.unmodifiableSet(o);overlap=Collections.unmodifiableSet(EvidenceRules.overlap(s,o));state=Reasoning.state(!s.isEmpty(),!o.isEmpty());}
  public String summary(){return state+" • "+support.size()+" supporting / "+oppose.size()+" opposing source labels • "+overlap.size()+" overlapping";}
 }
 public static Belief evaluate(String owner,String claim,List<Evidence> evidence){
  Set<String>s=new TreeSet<>(),o=new TreeSet<>();
  for(Evidence e:evidence){if(!owner.equals(e.owner)||!e.reviewed||!key(claim).equals(key(e.claim))||key(e.source).isEmpty())continue;
   if("supports".equals(e.stance))s.add(key(e.source));else if("opposes".equals(e.stance))o.add(key(e.source));}
  return new Belief(s,o);
 }
 public static boolean sameTopic(String a,String b){return !key(a).isEmpty()&&key(a).equals(key(b));}
 public static boolean canRecord(String owner,String selected,boolean allowed,boolean busy){return owner!=null&&owner.equals(selected)&&allowed&&!busy;}
}
