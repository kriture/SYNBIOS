import com.synbios.companion.Recall;
import com.synbios.companion.Recall.*;
import java.util.*;

public class RecallTest {
 private static int count;
 private static void check(boolean value){
    if(!value)throw new AssertionError("Recall case "+(count+1));
    count++;
 }
 private static Entry n(String raw){return new Entry("a",Source.NOTE,0,raw,"");}
 private static Result ask(String q,Entry... entries){return Recall.find("a",q,Arrays.asList(entries));}
 public static void main(String[] args){
    Entry note=n("The orchid’s nickname is Velvet Sparrow.");
    Result r=ask("What is the orchid's nickname?",note);
    check(r.kind==Kind.EXACT&&r.value.equals("Velvet Sparrow"));
    check(r.source.equals("Context note 1"));
    check(ask("What is the orchid’s nickname? Reply with only the nickname.",note).value.equals(r.value));
    check(ask("/recall ORCHID'S  NICKNAME",note).value.equals(r.value));
    check(ask("What's my orchid’s nickname?",note).value.equals(r.value));
    check(ask("Tell me the orchid's nickname",note).value.equals(r.value));
    check(ask("What is my garden flower?",n("My garden flower is Blue Iris.")).value.equals("Blue Iris"));
    check(ask("/recall garden flower",n("garden flower: Blue Iris")).value.equals("Blue Iris"));
    check(ask("/recall garden flower",n("garden flower = Blue   Iris.")).value.equals("Blue   Iris."));
    check(ask("/recall name",n("name = Ji-Yeon 🪷")).value.equals("Ji-Yeon 🪷"));
    check(ask("/recall café",n("Cafe\u0301 = Café Azul")).value.equals("Café Azul"));
    check(ask("/recall 配色",n("配色: あお")).value.equals("あお"));
    check(ask("/recall edition",n("edition = 00a-B2+7")).value.equals("00a-B2+7"));
    check(ask("/recall arrival",n("arrival = 07:05")).value.equals("07:05"));
    check(ask("/recall equations",n("equations = x=y")).value.equals("x=y"));
    check(ask("/recall asterisk",n("asterisk = **display only**")).value.equals("**display only**"));
    check(ask("/recall",note).kind==Kind.HELP);
    check(ask("/recall unknown",note).kind==Kind.MISS);
    check(ask("/recall nickname",note).kind==Kind.MISS);
    check(ask("What is your nickname?",note).kind==Kind.CHAT);
    check(ask("What is a flower?",note).kind==Kind.CHAT);
    check(ask("Write about orchids.",note).kind==Kind.CHAT);
    check(ask("What is an orchid? Then write a story.",n("an orchid = test")).kind==Kind.CHAT);
    check(ask("/recall name",n("name = first\nanother field = second")).kind==Kind.MISS);
    check(ask("/recall name",n("name = ")).kind==Kind.MISS);
    check(!Recall.candidate("hello")&&Recall.candidate("What is my nickname?"));
    check(Recall.candidate("/RECALL name")&&Recall.candidate("/recall"));
    check(ask("/recall: garden flower",n("garden flower = Blue Iris")).value.equals("Blue Iris"));
    check(ask("\u00a0/RECALL\u00a0garden flower",n("garden flower = Blue Iris")).value.equals("Blue Iris"));
    check(ask("/recall?",note).kind==Kind.HELP);
    check(ask("/recall:missing",note).kind==Kind.MISS);
    check(Recall.candidate("/recall,missing")&&ask("/recall,missing",note).handles());
    check(!Recall.candidate("/recalling this"));
    check(ask("/recall "+String.join("",Collections.nCopies(129,"x")),note).kind==Kind.HELP);
    check(ask("/recall\nnickname",n("nickname = White Lily")).value.equals("White Lily"));
    Entry x=new Entry("a",Source.EXPERIENCE,3,"My art title is Moon Field.","gallery");
    r=ask("What is my art title?",x);
    check(r.value.equals("Moon Field")&&r.source.equals("Experience 4"));
    check(ask("/recall gallery",x).kind==Kind.MISS);
    Entry b=new Entry("b",Source.NOTE,1,"art title: Sun Field","");
    check(ask("/recall art title",b).kind==Kind.MISS);
    check(ask("/recall art title",x,b).value.equals("Moon Field"));
    check(ask("/recall art title",x,n("art title = Moon Field")).kind==Kind.EXACT);
    r=ask("/recall art title",x,n("art title = Sun Field"));
    check(r.kind==Kind.CONFLICT && r.alternatives==2 && r.value.isEmpty());
    check(ask("/recall art title",x,n("art title = moon field")).kind==Kind.CONFLICT);
    r=ask("What is my lighthouse code?",n("My lighthouse code is PAPER-0063."));
    check(r.kind==Kind.PROTECTED && r.value.equals("PAPER-0063")&&r.handles());
    check(ask("What is my passcode?",note).kind==Kind.PROTECTED);
    check(ask("/recall entry",n("entry = 000043")).kind==Kind.PROTECTED);
    check(ask("/recall spin",n("spin = blue")).kind==Kind.EXACT);
    check(ask("/recall address",new Entry("a",Source.EXPERIENCE,0,"address = fake","private key")).kind==Kind.PROTECTED);
    check(Recall.protectedText("API_key = placeholder")&&Recall.protectedText("Pin: dummy"));
    List<Entry> data=Arrays.asList(note,x,b,n("My gate code is EXAMPLE."),n("The moon is bright."));
    check(Recall.related("a","What is my name?",data).isEmpty());
    check(Recall.related("a","What do you remember about me?",data).isEmpty());
    check(Recall.related("a","Tell me more about the gate",data).isEmpty());
    check(Recall.related("a","Discuss the art gallery",data).equals(Arrays.asList("My art title is Moon Field. [gallery]")));
    check(Recall.related("a","Tell me about my orchid’s nickname",data).equals(Arrays.asList(note.text)));
    check(Recall.related("a","Sun",data).isEmpty());
    check(Recall.related("a","is my the",data).isEmpty());
    check(Recall.related("b","Sun",data).size()==1);
    check(Recall.related("a","moon",Arrays.asList(n("moon = v1"),n("moon = v2"),n("moon = v3"),n("moon = v4"))).size()==3);
    check(Recall.related("a","moon",Arrays.asList(n("moon = v1"),n("moon = v1"))).size()==1);
    check(Recall.related("a","city",Arrays.asList(n("city\nnext line"))).get(0).equals("city next line"));
    check(Recall.offlineEvidence(true,true,"on","on").startsWith("OWNER-REPORTED"));
    check(Recall.offlineEvidence(false,true,"on","on").startsWith("UNVERIFIED"));
    check(Recall.offlineEvidence(true,true,"off","on").startsWith("PARTIAL"));
    check(Recall.offlineEvidence(true,true,"on","unknown").startsWith("PARTIAL"));
    check(Recall.offlineEvidence(true,false,"on","on").startsWith("UNVERIFIED"));
    System.out.println(count+" RECALL assertions passed (host lookup, ranking and reporting rules)");
 }
}
