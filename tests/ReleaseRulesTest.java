import com.synbios.companion.ReleaseRules;
import java.io.*;
public class ReleaseRulesTest{
 public static void main(String[] args)throws Exception{
  String h=ReleaseRules.hash(new ByteArrayInputStream("abc".getBytes("UTF-8")));
  if(!h.equals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"))throw new AssertionError();
  if(!ReleaseRules.hashMatches(h,h)||ReleaseRules.hashMatches("",h)||ReleaseRules.hashMatches(h,"bad"))throw new AssertionError();
  System.out.println("4 release integrity assertions passed");
 }
}
