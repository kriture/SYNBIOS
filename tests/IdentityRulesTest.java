import com.synbios.companion.IdentityRules;
public class IdentityRulesTest{
 public static void main(String[] args){
  String a=IdentityRules.newId(),b=IdentityRules.newId();
  if(a.equals(b))throw new AssertionError();
  if(IdentityRules.scope("profile",a).equals(IdentityRules.scope("profile",b)))throw new AssertionError();
  if(!IdentityRules.name(" A ").equals("A"))throw new AssertionError();
  try{IdentityRules.name("");throw new AssertionError();}catch(IllegalArgumentException expected){}
  System.out.println("4 identity assertions passed");
 }
}
