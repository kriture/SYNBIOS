import com.synbios.companion.MemoryRules;
import java.util.*;
public class MemoryRulesTest{
 public static void main(String[] args){
  List<String> a=Arrays.asList(" Violet cat ","violet   CAT","Star");
  if(!MemoryRules.unique(a).equals(Arrays.asList(0,2)))throw new AssertionError();
  if(!MemoryRules.search("star",a).equals(Arrays.asList(2)))throw new AssertionError();
  if(!MemoryRules.search("",a).equals(Arrays.asList(2,1,0)))throw new AssertionError();
  if(!MemoryRules.search("unrelated",a).isEmpty())throw new AssertionError();
  System.out.println("4 memory assertions passed");
 }
}
