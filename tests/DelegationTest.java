import com.synbios.companion.Delegation;
public class DelegationTest{
 public static void main(String[] args){
  if(!Delegation.ready("approved",10,11,false,true)||Delegation.ready("approved",12,11,false,true)||Delegation.ready("approved",10,11,true,true)||Delegation.ready("approved",10,11,false,false)||Delegation.ready("proposed",10,11,false,true))throw new AssertionError();
  if(!Delegation.transition("proposed","approved")||!Delegation.transition("running","completed")||Delegation.transition("proposed","running"))throw new AssertionError();
  System.out.println("8 delegation assertions passed");
 }
}
