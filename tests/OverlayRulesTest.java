import com.synbios.companion.OverlayRules;
public final class OverlayRulesTest {
    static int n;static void check(boolean b){if(!b)throw new AssertionError("Overlay "+(n+1));n++;}
    public static void main(String[] args){
        check(OverlayRules.canStart("a","a",true,true,true,true,false,true,false));
        check(!OverlayRules.canStart("a","b",true,true,true,true,false,true,false));
        check(!OverlayRules.canStart("a","a",true,true,true,true,false,false,false));
        check(!OverlayRules.canStart("a","a",true,true,true,true,false,true,true));
        check(!OverlayRules.canShow("a","a",false,true,true,true,false));
        check(!OverlayRules.canShow("a","a",true,false,true,true,false));
        check(!OverlayRules.canShow("a","a",true,true,false,true,false));
        check(!OverlayRules.canShow("a","a",true,true,true,false,false));
        check(!OverlayRules.canShow("a","a",true,true,true,true,true));
        check(!OverlayRules.canShow(null,"a",true,true,true,true,false));
        check(!OverlayRules.canShow("","",true,true,true,true,false));
        check(OverlayRules.clamp(-1,100,15)==0);
        check(OverlayRules.clamp(95,100,15)==85);
        check(OverlayRules.clamp(12,100,15)==12);
        check(OverlayRules.clamp(32,20,30)==0);
        System.out.println(n+" owner-gated overlay policy assertions passed");
    }
}
