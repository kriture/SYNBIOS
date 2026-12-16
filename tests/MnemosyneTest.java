import com.synbios.companion.*;
import org.json.*;
import java.io.*;

public class MnemosyneTest {
    static int n;
    static void check(boolean ok){if(!ok)throw new AssertionError("Memory map "+(n+1));n++;}
    interface Attempt{void run()throws Exception;}
    static void reject(Attempt f)throws Exception{
        boolean failed=false;
        try{f.run();}catch(JSONException|IOException expected){failed=true;}
        check(failed);
    }
    public static void main(String[] args)throws Exception{
        Mnemosyne.Dictionary d=new Mnemosyne.Dictionary(new FileInputStream("app/src/main/res/raw/vectors.bin"));
        reject(()->new Mnemosyne.Dictionary(new ByteArrayInputStream(new byte[9])));
        check(Mnemosyne.command("/FIND Ocean").equals("Ocean"));
        check(Mnemosyne.command("  /find   ").isEmpty()&&Mnemosyne.command("/finding")==null);
        check(Mnemosyne.command("／ｆｉｎｄ sea").equals("sea"));
        String car="I painted my automobile red",leaf="Garden flower = Iris";
        JSONArray notes=new JSONArray().put(car).put(leaf).put("Ocean password = abcd").put("PIN 1234").put(car);
        JSONArray exp=new JSONArray().put(new JSONObject().put("id","water").put("text","A quiet sea").put("tags","swimming").put("important",true))
            .put(new JSONObject().put("id","private").put("text","sea").put("tags","unlock"));
        Mnemosyne.Index index=new Mnemosyne.Index("owner",notes,exp,new JSONArray());
        check(index.all().size()==3);
        check(index.search(d,"guest","sea",4).isEmpty());
        check(index.search(d,"owner","secret sea",4).isEmpty());
        check(index.search(d,"owner","ocean",0).isEmpty());
        check(index.search(d,"owner","ocean",3).get(0).record.id.equals("water"));
        check(index.search(d,"owner","car",3).get(0).record.text.equals(car));
        check(index.search(d,"owner","swimming",3).get(0).record.important);
        check(index.search(null,"owner","car",3).isEmpty());
        check(index.search(null,"owner","automobile",3).get(0).reason.contains("Matched"));
        check(index.context(d,"owner","sea",false,true).isEmpty());
        check(index.context(d,"owner","sea",true,false).isEmpty());
        check(index.context(d,"guest","sea",true,true).isEmpty());
        check(index.context(d,"owner","ocean",true,true).toString().contains("A quiet sea"));
        String key=Mnemosyne.noteId(leaf);
        JSONArray links=index.connect(new JSONArray(),key,"water",1);
        reject(()->index.connect(links,key,"water",1));
        reject(()->index.connect(links,key,key,0));
        reject(()->index.connect(links,"guest","water",0));
        reject(()->index.connect(links,"private","water",0));
        reject(()->index.connect(links,key,"water",4));
        Mnemosyne.Index saved=new Mnemosyne.Index("owner",notes,exp,links);
        check(saved.neighbours("water").get(0).reason.equals("← supports"));
        check(saved.neighbours(key).get(0).reason.equals("→ supports"));
        check(saved.search(d,"owner","ocean",3).stream().anyMatch(h->h.record.text.equals(leaf)&&h.reason.startsWith("Linked")));
        check(Mnemosyne.unlink(links,"water",saved.neighbours("water").get(0)).length()==0);
        check(Mnemosyne.without(links,key).length()==0&&links.length()==1);
        check(new Mnemosyne.Index("owner",new JSONArray().put("Replacement"),exp,links).neighbours("water").isEmpty());
        check(saved.all().get(1).id.equals(Mnemosyne.noteId(leaf)));
        System.out.println(n+" MNEMOSYNE assertions passed");
    }
}
