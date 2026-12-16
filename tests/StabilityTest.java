import com.synbios.companion.Stability;
import java.io.*;
public class StabilityTest{
 public static void main(String[] args)throws Exception{
  byte[] valid={71,71,85,70,1,2,3};ByteArrayOutputStream out=new ByteArrayOutputStream();
  String digest=Stability.copyModel(new ByteArrayInputStream(valid),out,7,()->false);
  if(!java.util.Arrays.equals(valid,out.toByteArray()))throw new AssertionError();
  if(!digest.equals(Stability.hash(new ByteArrayInputStream(valid),()->false)))throw new AssertionError();
  try{Stability.copyModel(new ByteArrayInputStream(valid),new ByteArrayOutputStream(),6,()->false);throw new AssertionError();}catch(IOException expected){}
  try{Stability.copyModel(new ByteArrayInputStream(new byte[]{1,2,3,4}),new ByteArrayOutputStream(),10,()->false);throw new AssertionError();}catch(IOException expected){}
  try{Stability.copyModel(new ByteArrayInputStream(valid),new ByteArrayOutputStream(),10,()->true);throw new AssertionError();}catch(InterruptedIOException expected){}
  try{Stability.hash(new ByteArrayInputStream(valid),()->true);throw new AssertionError();}catch(InterruptedIOException expected){}
  System.out.println("6 stability assertions passed");
 }
}
