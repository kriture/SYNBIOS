package com.synbios.companion;
import java.util.*;
public final class ContextRules {
 private ContextRules(){}
 public static List<Integer> relevant(String query,List<String> notes,int limit){
  Set<String> tokens=new HashSet<>(Arrays.asList(query.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")));tokens.remove("");
  List<Integer> result=new ArrayList<>();Map<Integer,Integer> scores=new HashMap<>();
  for(int i=0;i<notes.size();i++){Set<String> words=new HashSet<>(Arrays.asList(notes.get(i).toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")));words.retainAll(tokens);if(!words.isEmpty()){result.add(i);scores.put(i,words.size());}}
  result.sort((a,b)->{int cmp=Integer.compare(scores.get(b),scores.get(a));return cmp==0?Integer.compare(b,a):cmp;});
  return new ArrayList<>(result.subList(0,Math.min(Math.max(0,limit),result.size())));
 }
 public static boolean validState(String s){return Arrays.asList("pending","completed","failed","interrupted","cancelled").contains(s);}
}
