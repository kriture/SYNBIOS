package com.synbios.companion;
import java.net.URI;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
public final class Nexus {
 public static final List<String> ACTIONS=Collections.unmodifiableList(Arrays.asList("Device settings","Wi-Fi settings","App settings","Battery settings"));
 private Nexus(){}
 public static String endpoint(String value){
  String s=value.trim();if(s.isEmpty())return "";
  URI u=URI.create(s);
  if(!("https".equalsIgnoreCase(u.getScheme())||"http".equalsIgnoreCase(u.getScheme()))||u.getHost()==null||u.getUserInfo()!=null||u.getQuery()!=null||u.getFragment()!=null)throw new IllegalArgumentException("Enter an HTTP(S) server URL without credentials, query or fragment");
  return s.replaceAll("/+$","");
 }
 public static boolean actionAllowed(String action){return ACTIONS.contains(action);}
 public static String mode(String value){if(!Arrays.asList("AUTO","LOCAL","LINK").contains(value))throw new IllegalArgumentException("Unknown backend");return value;}
}
