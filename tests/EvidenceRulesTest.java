import com.synbios.companion.EvidenceRules;
import java.util.*;
public class EvidenceRulesTest{
 public static void main(String[] args){
  Set<String> a=new HashSet<>(),b=new HashSet<>();
  if(!EvidenceRules.confidence(a,b).equals("INSUFFICIENT"))throw new AssertionError();
  a.add("x");if(!EvidenceRules.confidence(a,b).equals("ONE_SIDED_REVIEWED"))throw new AssertionError();
  b.add("x");if(!EvidenceRules.confidence(a,b).equals("CONFLICTED"))throw new AssertionError();
  if(!EvidenceRules.overlap(a,b).equals(a))throw new AssertionError();
  System.out.println("4 evidence assertions passed");
 }
}
