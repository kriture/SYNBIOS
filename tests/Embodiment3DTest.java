import com.synbios.companion.*;
import org.json.JSONArray;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public class Embodiment3DTest {
    static int n;
    static void check(boolean ok){if(!ok)throw new AssertionError("Embodiment "+(n+1));n++;}
    public static void main(String[] args)throws Exception{
        Embodiment3D scene=new Embodiment3D(240,144);
        check(scene.triangleCount()>1000);
        int[] frame=scene.render(1350,0,0,0,1,.05f,0,0xffb58aff).clone();
        check(frame.length==240*144);
        int filled=0,left=0,right=0;Set<Integer> shades=new HashSet<>();
        for(int i=0;i<frame.length;i++)if(frame[i]!=0){
            checkAlpha(frame[i]);filled++;shades.add(frame[i]);if(i%240<144)left++;else right++;
        }
        check(filled>1500&&filled<12000);
        check(left>1000&&right>250);
        check(shades.size()>20);
        check(Arrays.equals(frame,scene.render(1350,0,0,0,1,.05f,0,0xffb58aff)));
        check(!Arrays.equals(frame,scene.render(1350,.8f,0,1,1,.05f,0,0xffb58aff)));
        check(!Arrays.equals(frame,scene.render(1350,0,0,0,.1f,.05f,0,0xffb58aff)));
        check(!Arrays.equals(frame,scene.render(1350,0,0,0,1,.9f,0,0xffb58aff)));
        check(!Arrays.equals(frame,scene.render(1350,0,0,0,1,.05f,.8f,0xffb58aff)));
        check(!Arrays.equals(frame,scene.render(1350,0,0,0,1,.05f,0,0xff3bd3b8)));
        try{new Embodiment3D(4096,4096);throw new AssertionError();}catch(IllegalArgumentException expected){n++;}
        JSONArray legacy=new JSONArray().put("Nyx").put(0xff4c3b9f);
        check(!AvatarProfile.depthEnabled(legacy));
        JSONArray enabled=AvatarProfile.update(legacy," Nyx ",true);
        check(AvatarProfile.depthEnabled(enabled)&&enabled.getString(0).equals("Nyx")&&enabled.getInt(1)==0xff4c3b9f);
        check(legacy.length()==2);
        enabled.put(3,"future-data");
        check(AvatarProfile.update(enabled,"New name",false).getString(3).equals("future-data"));
        check(!AvatarProfile.depthEnabled(new JSONArray().put("Nyx").put(0).put("true")));
        check(!AvatarProfile.depthEnabled(AvatarProfile.update(enabled,"Nyx",false)));
        check(AvatarProfile.update(new JSONArray(),"Nyx",true).getInt(1)==AvatarProfile.DEFAULT_ACCENT);
        try{AvatarProfile.update(legacy,"  ",true);throw new AssertionError();}catch(IllegalArgumentException expected){n++;}
        try{AvatarProfile.update(legacy,new String(new char[81]).replace('\0','a'),true);throw new AssertionError();}catch(IllegalArgumentException expected){n++;}
        System.out.println(n+" depth rasterizer and identity profile assertions passed");
    }
    private static void checkAlpha(int value){if((value>>>24)!=255)throw new AssertionError("Invalid alpha");}
}
