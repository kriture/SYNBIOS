import com.synbios.companion.ResearchRules;
public class ResearchRulesTest{
 public static void main(String[] a){
  if(!ResearchRules.transition("queued","investigating")||!ResearchRules.transition("investigating","evaluated")||ResearchRules.transition("queued","evaluated"))throw new AssertionError();
  if(!ResearchRules.evaluation(true,true).equals("BOTH")||!ResearchRules.evaluation(false,false).equals("NEITHER"))throw new AssertionError();
  if(!ResearchRules.bounded("  source ",10).equals("source"))throw new AssertionError();
  try{ResearchRules.bounded("abc",2);throw new AssertionError();}catch(IllegalArgumentException expected){}
  System.out.println("7 research assertions passed");
 }
}
