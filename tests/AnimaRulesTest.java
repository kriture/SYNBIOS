import com.synbios.companion.AnimaRules;
public class AnimaRulesTest{
 public static void main(String[] args){
  if(AnimaRules.adjust(5,1)!=5||AnimaRules.adjust(-5,-1)!=-5)throw new AssertionError();
  if(AnimaRules.adjust(0,1)!=1||AnimaRules.adjust(0,-1)!=-1)throw new AssertionError();
  if(!AnimaRules.style(2,-2).contains("warm")||!AnimaRules.style(2,-2).contains("concise"))throw new AssertionError();
  if(AnimaRules.increment(10000)!=10000)throw new AssertionError();
  System.out.println("7 ANIMA assertions passed");
 }
}
