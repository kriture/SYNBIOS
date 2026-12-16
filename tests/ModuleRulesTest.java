import com.synbios.companion.ModuleRules;
public class ModuleRulesTest{
 public static void main(String[] args){
  if(!ModuleRules.render("Review {{input}}","facts").equals("Review facts"))throw new AssertionError();
  if(!ModuleRules.transition("draft","tested")||!ModuleRules.transition("tested","active")||!ModuleRules.transition("active","rolled_back")||ModuleRules.transition("draft","active"))throw new AssertionError();
  try{ModuleRules.validate("x","no placeholder");throw new AssertionError();}catch(IllegalArgumentException expected){}
  System.out.println("6 module assertions passed");
 }
}
