package com.synbios.companion;
import java.util.*;
public final class MemoryRules {
 private MemoryRules(){}
 public static String normalize(String s){return s.trim().replaceAll("\\s+"," ").toLowerCase(Locale.ROOT);}
 public static List<Integer> unique(List<String> input){Set<String> seen=new HashSet<>();List<Integer> keep=new ArrayList<>();for(int i=0;i<input.size();i++)if(seen.add(normalize(input.get(i))))keep.add(i);return keep;}
 public static List<Integer> search(String query,List<String> text){if(query.trim().isEmpty()){List<Integer> result=new ArrayList<>();for(int i=text.size()-1;i>=0;i--)result.add(i);return result;}return ContextRules.relevant(query,text,50);}
}
