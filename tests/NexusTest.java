import com.synbios.companion.Nexus;
public class NexusTest{
 public static void main(String[] args){
  if(!Nexus.endpoint("http://192.168.1.2:11434/").equals("http://192.168.1.2:11434"))throw new AssertionError();
  if(!Nexus.endpoint("").equals(""))throw new AssertionError();
  if(!Nexus.actionAllowed("Wi-Fi settings")||Nexus.actionAllowed("shell"))throw new AssertionError();
  if(!Nexus.mode("AUTO").equals("AUTO"))throw new AssertionError();
  for(String s:new String[]{"file:///tmp/a","http://user:pass@host","http://host/?x=y"}){try{Nexus.endpoint(s);throw new AssertionError();}catch(IllegalArgumentException expected){}}
  System.out.println("8 NEXUS assertions passed");
 }
}
