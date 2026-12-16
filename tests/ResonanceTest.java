import com.synbios.companion.Resonance;

public class ResonanceTest {
    static int n;
    static void check(boolean ok){if(!ok)throw new AssertionError("Resonance "+n);n++;}
    public static void main(String[] args){
        Resonance voice=new Resonance();
        String content="Go! Morning 😀. Hi. This reply needs more than one utterance 🌛!";
        Resonance.Piece p=voice.begin("one",content,6);
        check(voice.active() && voice.accepts("one",p.id));
        check(!voice.accepts("two",p.id));
        check(voice.advance("two",p.id)==null && voice.active());
        String original=p.id;
        StringBuilder full=new StringBuilder();
        boolean valid=true;
        while(p!=null){
            valid &= p.text.length()<=6&&!Character.isLowSurrogate(p.text.charAt(0))&&!Character.isHighSurrogate(p.text.charAt(p.text.length()-1));
            full.append(p.text);p=voice.advance("one",p.id);
        }
        check(valid);check(content.equals(full.toString()));check(!voice.active());
        Resonance.Piece fresh=voice.begin("one","second",4);
        check(!voice.accepts("one",original)&&voice.accepts("one",fresh.id));
        voice.clear();check(!voice.active() && !voice.accepts("one",fresh.id));
        check(Resonance.mouthAt(1080,1000,4)>Resonance.mouthAt(1500,1000,4));
        check(Resonance.mouthAt(500,-1,0)>0);
        for(int mask=0;mask<32;mask++){
            check(Resonance.canAuto((mask&1)!=0,(mask&2)!=0,(mask&4)!=0,(mask&8)!=0,(mask&16)!=0)==(mask==31));
        }
        System.out.println(n+" RESONANCE assertions passed (speech state and range rules only)");
    }
}
