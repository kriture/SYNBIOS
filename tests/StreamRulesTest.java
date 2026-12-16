import com.synbios.companion.StreamRules;
public class StreamRulesTest{
 public static void main(String[] args){
  if(!StreamRules.preview("").equals(""))throw new AssertionError();
  if(!StreamRules.preview("test").equals("test"))throw new AssertionError();
  if(!StreamRules.preview("a\uD83D").equals("a"))throw new AssertionError();
  if(!StreamRules.preview("a\uD83D\uDE00").equals("a\uD83D\uDE00"))throw new AssertionError();
  StringBuilder b=new StringBuilder();for(int i=0;i<9000;i++)b.append('x');
  if(StreamRules.preview(b).length()!=8193)throw new AssertionError();
  System.out.println("5 streamed preview assertions passed");
 }
}
