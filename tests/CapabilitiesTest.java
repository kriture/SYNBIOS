import com.synbios.companion.Capabilities;
import java.util.*;
public class CapabilitiesTest{
 public static void main(String[] args){
  Set<String> empty=new HashSet<>();if(Capabilities.allowed(empty,"chat"))throw new AssertionError();
  Set<String> a=Capabilities.change(empty,"chat",true);
  if(!Capabilities.allowed(a,"chat")||!empty.isEmpty())throw new AssertionError();
  if(Capabilities.allowed(Capabilities.change(a,"chat",false),"chat"))throw new AssertionError();
  if(!Capabilities.inherit(a,a).equals(a))throw new AssertionError();
  try{Capabilities.inherit(a,Collections.singleton("voice"));throw new AssertionError();}catch(IllegalArgumentException expected){}
  try{Capabilities.change(a,"root",true);throw new AssertionError();}catch(IllegalArgumentException expected){}
  System.out.println("7 capability assertions passed");
 }
}
