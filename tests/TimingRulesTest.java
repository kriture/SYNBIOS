import com.synbios.companion.TimingRules;
public class TimingRulesTest{
 public static void main(String[] a){
  String s=TimingRules.describe(0,10,15,40,100);
  if(!s.contains("Hash: 10 ms"))throw new AssertionError();
  if(!s.contains("preparation: 5 ms"))throw new AssertionError();
  if(!s.contains("launch to first stdout: 25 ms"))throw new AssertionError();
  if(!s.contains("first stdout to exit: 60 ms"))throw new AssertionError();
  if(!s.contains("total: 100 ms"))throw new AssertionError();
  try{TimingRules.describe(0,10,15,14,100);throw new AssertionError();}catch(IllegalArgumentException expected){}
  System.out.println("6 timing assertions passed");
 }
}
