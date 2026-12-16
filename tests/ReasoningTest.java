import com.synbios.companion.Reasoning;
public class ReasoningTest{
 public static void main(String[] args){
  if(!Reasoning.state(false,false).equals("NEITHER")||!Reasoning.state(true,false).equals("SUPPORTED")||!Reasoning.state(false,true).equals("OPPOSED")||!Reasoning.state(true,true).equals("BOTH"))throw new AssertionError("Evidence states");
  if(!Reasoning.transition("proposed","approved")||!Reasoning.transition("approved","completed")||Reasoning.transition("proposed","completed")||Reasoning.transition("completed","approved"))throw new AssertionError("Transitions");
  System.out.println("8 reasoning and transition assertions passed");
 }
}
