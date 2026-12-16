import com.synbios.companion.ContextRules;
import java.util.*;
public class ContextRulesTest{
 public static void main(String[] args){
  List<String> n=Arrays.asList("violet cat","unrelated","violet cat star");
  if(!ContextRules.relevant("violet star",n,2).equals(Arrays.asList(2,0)))throw new AssertionError();
  if(!ContextRules.relevant("unknown",n,2).isEmpty())throw new AssertionError();
  if(!ContextRules.relevant("cat",n,0).isEmpty())throw new AssertionError();
  if(!ContextRules.validState("interrupted")||ContextRules.validState("arbitrary"))throw new AssertionError();
  System.out.println("5 context and recovery assertions passed");
 }
}
