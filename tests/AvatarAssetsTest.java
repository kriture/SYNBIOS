import com.synbios.companion.*;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.nio.file.*;

public final class AvatarAssetsTest {
    static int n;
    interface Task{void run()throws Exception;}
    static void check(boolean ok){if(!ok)throw new AssertionError("Avatar asset assertion "+(n+1));n++;}
    static void reject(Task t)throws Exception{try{t.run();throw new AssertionError("Expected rejection "+(n+1));}catch(Exception expected){n++;}}
    static AvatarAssets.Model parse(String text)throws Exception{return AvatarAssets.parse(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)),()->false);}
    public static final String SAMPLE="v -1 -1 0\nv 1 -1 0\nv 0 1 0\ng eyes\nf 1 2 3\n";
    public static void main(String[] args)throws Exception{
        AvatarAssets.Model eye=parse(SAMPLE);check(eye.vertices()==3&&eye.triangles()==1&&eye.animatedTriangles()==1);
        check(parse("v 100 100 0\nv 102 100 0\nv 101 102 0\nf -3 -2 -1").triangles()==1);
        reject(()->parse("v NaN 0 0\nv 1 0 0\nv 0 1 0\nf 1 2 3"));
        reject(()->parse("v 1e20 0 0\nv 1 0 0\nv 0 1 0\nf 1 2 3"));
        reject(()->parse(SAMPLE+"mtllib ../../secret.mtl"));
        reject(()->parse(SAMPLE+"usemtl red"));
        reject(()->parse(SAMPLE+"f 1/1 2/2 3/3"));
        reject(()->parse(SAMPLE+"f 1 2 3 1"));
        reject(()->parse(SAMPLE+"f 1 3 4"));
        reject(()->parse(SAMPLE+"f 1 1 2"));
        reject(()->parse(SAMPLE+"v 3 1 0"));
        reject(()->parse(SAMPLE+"g arbitrary"));
        reject(()->parse("v 0 0 0\nv 1 1 1\nv 2 2 2\nf 1 2 3"));
        reject(()->AvatarAssets.parse(new ByteArrayInputStream(new byte[AvatarAssets.MAX_BYTES+1]),()->false));
        reject(()->AvatarAssets.parse(new ByteArrayInputStream(SAMPLE.getBytes(StandardCharsets.UTF_8)),()->true));
        reject(()->AvatarAssets.parse(new ByteArrayInputStream(new byte[]{(byte)0xc3,0x28}),()->false));
        StringBuilder tooMany=new StringBuilder(SAMPLE);
        for(int i=0;i<AvatarAssets.MAX_TRIANGLES;i++)tooMany.append("f 1 2 3\n");
        reject(()->parse(tooMany.toString()));
        JSONArray empty=new JSONArray(),a=AvatarAssets.replace(empty,0,eye),both=AvatarAssets.replace(a,1,eye);
        check(empty.length()==0&&AvatarAssets.read(a).companion.triangles()==1&&AvatarAssets.read(a).familiar==null);
        check(AvatarAssets.read(both).familiar.triangles()==1&&AvatarAssets.read(both).companion.triangles()==1);
        check(AvatarAssets.read(AvatarAssets.replace(both,0,null)).companion==null);
        check(AvatarAssets.replace(AvatarAssets.replace(both,0,null),1,null).length()==0);
        check(AvatarAssets.read(new JSONArray(both.toString())).summary().contains("animated-group triangles"));
        JSONObject changed=new JSONObject(both.getJSONObject(0).toString());
        changed.getJSONObject("companion").getJSONArray("faces").put(0,999);
        final JSONObject badIndex=changed;reject(()->AvatarAssets.read(new JSONArray().put(badIndex)));
        changed=new JSONObject(both.getJSONObject(0).toString());
        changed.getJSONObject("companion").getJSONArray("vertices").put(0,"0");
        final JSONObject badNumber=changed;reject(()->AvatarAssets.read(new JSONArray().put(badNumber)));
        // Optional archive field, retained on current exports and defaulted on older ones.
        JSONObject records=new JSONObject();for(String k:Archive.kinds())records.put(k,new JSONArray());
        records.remove("avatar-assets");
        check(!AvatarAssets.read(Archive.restore(Archive.pack("Legacy",new JSONArray(),records).toString()).getJSONObject("records").getJSONArray("avatar-assets")).custom());
        records.put("avatar-assets",both);
        check(AvatarAssets.read(Archive.restore(Archive.pack("Custom",new JSONArray(),records).toString()).getJSONObject("records").getJSONArray("avatar-assets")).custom());
        AvatarAssets.Model companion,familiar;
        try(InputStream in=Files.newInputStream(Paths.get("assets/examples/Prism-Companion.obj"))){companion=AvatarAssets.parse(in,()->false);}
        try(InputStream in=Files.newInputStream(Paths.get("assets/examples/Prism-Familiar.obj"))){familiar=AvatarAssets.parse(in,()->false);}
        check(companion.triangles()>20&&familiar.triangles()>20);
        Embodiment3D renderer=new Embodiment3D(240,144);
        int[] before=renderer.render(0,0,0,0,1,.05f,0,0xffb58aff).clone();
        renderer.assets(AvatarAssets.read(AvatarAssets.replace(empty,0,companion)));
        int[] head=renderer.render(0,0,0,0,1,.05f,0,0xffb58aff).clone();
        check(!Arrays.equals(before,head));
        int right=0;for(int i=0;i<head.length;i++)if(i%240>155&&head[i]==before[i]&&head[i]!=0)right++;
        check(right>200); // existing familiar persists
        renderer.assets(AvatarAssets.read(AvatarAssets.replace(AvatarAssets.replace(empty,0,companion),1,familiar)));
        int[] pair=renderer.render(0,0,0,0,1,.05f,0,0xffb58aff).clone();
        check(!Arrays.equals(pair,head));check(renderer.triangleCount()==companion.triangles()+familiar.triangles());
        check(!Arrays.equals(pair,renderer.render(0,.8f,0,1,1,.05f,0,0xffb58aff)));
        check(!Arrays.equals(pair,renderer.render(0,0,0,0,.2f,.05f,0,0xffb58aff)));
        check(!Arrays.equals(pair,renderer.render(0,0,0,0,1,.9f,0,0xffb58aff)));
        check(!Arrays.equals(pair,renderer.render(350,0,0,0,1,.05f,0,0xffb58aff)));
        renderer.assets(null);check(Arrays.equals(before,renderer.render(0,0,0,0,1,.05f,0,0xffb58aff)));
        System.out.println(n+" custom mesh parser, validation, isolation, rendered pixels and archive assertions passed.");
    }
}
