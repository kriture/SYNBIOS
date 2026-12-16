import com.synbios.companion.Cognition;
import java.util.*;
public class CognitionTest {
 static int n;
 static void c(boolean b){if(!b)throw new AssertionError("case "+(n+1));n++;}
 static Cognition.Evidence e(String owner,String claim,String source,String stance,boolean reviewed){return new Cognition.Evidence(owner,claim,source,stance,reviewed);}
 public static void main(String[] args){
  List<Cognition.Evidence> a=new ArrayList<>();
  c(Cognition.evaluate("a","claim",a).state.equals("NEITHER"));
  a.add(e("b","claim","outside","supports",true));a.add(e("a","claim","draft","supports",false));
  c(Cognition.evaluate("a","claim",a).state.equals("NEITHER"));
  a.add(e("a"," Claim ","Source A","supports",true));a.add(e("a","claim","source a","supports",true));
  Cognition.Belief old=Cognition.evaluate("a","claim",a);c(old.state.equals("SUPPORTED"));c(old.support.size()==1);
  a.add(e("a","claim","SOURCE A","opposes",true));a.add(e("a","claim","source B","opposes",true));
  Cognition.Belief now=Cognition.evaluate("a","claim",a);c(now.state.equals("BOTH"));c(now.overlap.size()==1);c(now.oppose.size()==2);c(old.state.equals("SUPPORTED"));c(old.oppose.isEmpty());
  c(Cognition.evaluate("a","other",a).state.equals("NEITHER"));c(Cognition.sameTopic("  Topic  A","topic a"));c(!Cognition.sameTopic("",""));
  c(Cognition.canRecord("a","a",true,false));c(!Cognition.canRecord("a","b",true,false));c(!Cognition.canRecord("a","a",false,false));c(!Cognition.canRecord("a","a",true,true));
  System.out.println(n+" COGNITION assertions passed");
 }
}
