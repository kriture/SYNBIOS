package com.synbios.companion;
public final class ModuleRules {
 private ModuleRules(){}
 public static void validate(String name,String template){
  if(name==null||name.trim().isEmpty()||name.length()>80)throw new IllegalArgumentException("Module name required");
  if(template==null||template.trim().isEmpty()||template.length()>2000||!template.contains("{{input}}"))throw new IllegalArgumentException("Template needs {{input}} and at most 2000 characters");
 }
 public static String render(String template,String input){
  validate("test",template);
  if(input==null||input.length()>4000)throw new IllegalArgumentException("Input too long");
  String result=template.replace("{{input}}",input);if(result.length()>16000)throw new IllegalArgumentException("Rendered output too large");return result;
 }
 public static boolean transition(String from,String to){
  return ("draft".equals(from)&&("tested".equals(to)||"rejected".equals(to)))||
    ("tested".equals(from)&&("active".equals(to)||"rejected".equals(to)))||
    ("active".equals(from)&&"rolled_back".equals(to));
 }
}
