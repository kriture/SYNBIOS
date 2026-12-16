import com.synbios.companion.AvatarState;
public class AvatarStateTest {
 public static void main(String[] args){
  AvatarState a=new AvatarState();
  if(a.get()!=AvatarState.Mood.IDLE)throw new AssertionError();
  a.set(AvatarState.Mood.SPEAKING);
  if(a.get()!=AvatarState.Mood.SPEAKING)throw new AssertionError();
  if(AvatarState.blink(90)>.2f||AvatarState.blink(1000)!=1)throw new AssertionError();
  if(AvatarState.mouth(a.get(),157)<=AvatarState.mouth(AvatarState.Mood.IDLE,157))throw new AssertionError();
  System.out.println("5 avatar state assertions passed");
 }
}
