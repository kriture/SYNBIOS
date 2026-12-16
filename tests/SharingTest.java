import com.synbios.companion.Sharing;
public class SharingTest{
 public static void main(String[] a){
  if(Sharing.visible("B","B",false,false))throw new AssertionError();
  if(!Sharing.visible("B","B",true,false))throw new AssertionError();
  if(Sharing.visible("B","C",true,false))throw new AssertionError();
  if(Sharing.visible("B","B",true,true))throw new AssertionError();
  if(Sharing.canAccept("B","C",false))throw new AssertionError();
  if(Sharing.canRevoke("A","B"))throw new AssertionError();
  try{Sharing.validate("A","A","x");throw new AssertionError();}catch(IllegalArgumentException expected){}
  System.out.println("7 sharing assertions passed");
 }
}
