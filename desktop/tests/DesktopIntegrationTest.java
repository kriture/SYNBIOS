import com.synbios.desktop.*;
import com.synbios.companion.*;
import org.json.*;
import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

public final class DesktopIntegrationTest {
    static int count;
    static void check(boolean ok)throws Exception{if(!ok)throw new AssertionError("Desktop assertion "+(count+1));count++;}
    interface Job{void run()throws Exception;}
    static void rejects(Job j)throws Exception{try{j.run();throw new AssertionError("Expected rejection "+(count+1));}catch(Exception expected){count++;}}
    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("synbios-desktop-test");
        char[] pass="integration test only".toCharArray(),other="other synthetic phrase".toCharArray();
        Path file=dir.resolve("alpha.syd"),beta=dir.resolve("beta.syd"),export=dir.resolve("alpha.sv1");
        Path fixture=Paths.get("device-tests/worlds.sv1");
        byte[] fixtureBytes=Files.readAllBytes(fixture);
        try{
            String id;
            try(DesktopVault a=DesktopVault.create(file,pass,"Alpha")){
                id=a.identityId();
                check(a.snapshot().getString("name").equals("Alpha"));
                check(Files.readString(file).startsWith("SV1:")&&!Files.readString(file).contains("Alpha"));
                rejects(()->{try(DesktopVault duplicate=DesktopVault.open(file,pass)){duplicate.identityId();}});
                a.addNote("Blue Iris is my flower");a.exchange("Hello","Hi KRi 🔹");
                check(a.snapshot().getJSONArray("chat").length()==2);
                check(!Files.readString(file).contains("Blue Iris"));
                JSONObject copy=a.snapshot();copy.getJSONArray("chat").put("invalid");
                check(a.snapshot().getJSONArray("chat").length()==2);
                rejects(()->a.exchange("","bad"));
                check(a.snapshot().getJSONArray("chat").length()==2);
                a.garden(2,4,1000);a.garden(-1,0,1000);a.garden(-1,3,1000);
                JSONObject garden=Habitat.read(a.snapshot().getJSONObject("records").getJSONArray("habitat"));
                check(garden.getInt("scene")==2&&garden.getInt("growth")==1&&garden.getJSONObject("settlement").getInt("round")==1);
                JSONObject publicGarden=a.publicSnapshot("Public Cove");
                check(publicGarden.getInt("scene")==2&&!publicGarden.toString().contains("Alpha")&&!publicGarden.toString().contains("Blue Iris"));
                JSONObject receipt=Civitas.snapshot(new JSONArray(),"Other Cove");
                a.receiveSnapshot(receipt);rejects(()->a.receiveSnapshot(receipt));
                check(a.snapshot().getJSONObject("records").getJSONArray("civitas").length()==1);
                check(!Files.readString(file).contains("Other Cove"));
                try(InputStream in=Files.newInputStream(Paths.get("assets/examples/Prism-Companion.obj"))){a.setAvatarAsset(0,AvatarAssets.parse(in,()->false));}
                check(AvatarAssets.read(a.snapshot().getJSONObject("records").getJSONArray("avatar-assets")).companion.triangles()>20);
                check(!Files.readString(file).contains("vertices"));
                a.addHypothesis("Garden","Iris blooms");
                a.recordEvidence("Iris blooms","Observation one","supports",true);
                a.recordEvidence("Iris blooms","Unreviewed counterpoint","opposes",false);
                DesktopVault.Review approved=a.previewReview();
                check(approved.report.contains("SUPPORTED"));
                a.recordEvidence("Iris blooms","Reviewed counterpoint","opposes",true);
                rejects(()->a.saveReview(approved));
                a.saveReview(a.previewReview());
                check(DesktopModel.lookup(a.snapshot(),id,"/belief Garden").contains("BOTH"));
                a.retractEvidence(2);
                a.saveReview(a.previewReview());
                check(DesktopModel.lookup(a.snapshot(),id,"/belief Garden").contains("BOTH → SUPPORTED"));
                check(DesktopModel.lookup(a.snapshot(),id,"/recall absent").contains("No matching"));
                check(DesktopModel.lookup(a.snapshot(),id,"/recall").contains("uses no model"));
                check(DesktopModel.lookup(a.snapshot(),id,"Hello")==null);
                a.exportMobile(export,other);byte[] saved=Files.readAllBytes(export);
                rejects(()->a.exportMobile(export,other));check(Arrays.equals(saved,Files.readAllBytes(export)));
                JSONObject reopened=Archive.restore(PortableVault.open(Files.readString(export),other));
                check(reopened.getJSONArray("chat").getJSONObject(1).getString("content").contains("🔹"));
                check(reopened.getJSONObject("records").getJSONArray("context").getString(0).contains("Iris"));
                check(!reopened.has("identityId"));
                check(reopened.getJSONObject("records").getJSONArray("cognitive-revisions").length()==2);
                check(AvatarAssets.read(reopened.getJSONObject("records").getJSONArray("avatar-assets")).companion.triangles()>20);
                check(reopened.getJSONObject("records").getJSONArray("civitas").length()==1);
                check(!Habitat.read(reopened.getJSONObject("records").getJSONArray("habitat")).getJSONObject("settlement").getBoolean("active"));
                JSONArray off=DesktopModel.messages(a.snapshot(),"What flower?",false);
                JSONArray on=DesktopModel.messages(a.snapshot(),"What flower?",true);
                check(!off.toString().contains("Blue Iris")&&on.toString().contains("Blue Iris"));
                check(off.getJSONObject(off.length()-1).getString("role").equals("user"));
                check(on.length()==off.length()+1);
                check(!on.toString().contains("endpoint"));
                JSONObject synthetic=a.snapshot();synthetic.getJSONObject("records").getJSONArray("context").put("Secret code = 12345").put("Favourite colour = Violet");
                check(!DesktopModel.messages(synthetic,"Secret code",true).toString().contains("12345"));
                check(!DesktopModel.lookup(synthetic,id,"/recall secret code").contains("12345"));
                check(DesktopModel.lookup(synthetic,id,"/recall Favourite colour").contains("Violet"));
                rejects(()->DesktopModel.messages(synthetic,"/recall Favourite colour",true));
                rejects(()->DesktopModel.messages(synthetic,"/belief Garden",true));
                runHttp(off);
                String result=DesktopModel.nativeStarter(new File(System.getenv("CORTEX_HOST")),
                    new File(System.getenv("WORK"),"starter.gguf"),a.identityId(),
                    DesktopModel.messages(a.snapshot(),"What is the capital of France?",false));
                check(!result.trim().isEmpty()&&!result.contains("<|im_"));
                System.out.println("Real desktop native starter response: "+result);
                a.exchange("What is the capital of France?",result);
                check(a.snapshot().getJSONArray("chat").length()==4);
            }
            rejects(()->{try(DesktopVault wrong=DesktopVault.open(file,other)){wrong.identityId();}});
            rejects(()->{try(DesktopVault exists=DesktopVault.create(file,pass,"New")){exists.identityId();}});
            try(DesktopVault restored=DesktopVault.open(file,pass);DesktopVault b=DesktopVault.create(beta,other,"Beta")){
                check(restored.identityId().equals(id));check(restored.snapshot().getJSONArray("chat").length()==4);
                check(!b.identityId().equals(id));check(b.snapshot().getJSONArray("chat").length()==0);
                check(DesktopModel.lookup(b.snapshot(),b.identityId(),"/belief Garden").contains("No matching"));
                check(!AvatarAssets.read(b.snapshot().getJSONObject("records").getJSONArray("avatar-assets")).custom());
                check(AvatarAssets.read(restored.snapshot().getJSONObject("records").getJSONArray("avatar-assets")).custom());
                restored.setAvatarAsset(0,null);
                check(!AvatarAssets.read(restored.snapshot().getJSONObject("records").getJSONArray("avatar-assets")).custom());
                check(!DesktopModel.messages(b.snapshot(),"flower",true).toString().contains("Blue Iris"));
                // Detect external replacement rather than overwrite it.
                Path bad=dir.resolve("bad.txt");Files.writeString(bad,"external-change");
                Files.copy(bad,file,StandardCopyOption.REPLACE_EXISTING);
                rejects(()->restored.addNote("Do not overwrite"));
                check(Files.readString(file).equals("external-change"));
            }
            Path migrated=dir.resolve("worlds.syd");
            char[] fixturePass="WorldsTestOnly23".toCharArray();
            try(DesktopVault from=DesktopVault.importMobile(fixture,fixturePass,migrated,pass)){
                check(from.snapshot().getJSONObject("records").getJSONArray("context").getString(0).equals("Migration marker = Ocean"));
                check(!from.snapshot().getJSONObject("records").has("evolution"));
                check(!from.identityId().equals(id));
                check(Arrays.equals(fixtureBytes,Files.readAllBytes(fixture)));
                from.addNote("desktop-only");
                check(Arrays.equals(fixtureBytes,Files.readAllBytes(fixture)));
            }
            rejects(()->{try(DesktopVault duplicate=DesktopVault.importMobile(fixture,fixturePass,migrated,pass)){duplicate.identityId();}});
            rejects(()->{try(DesktopVault portable=DesktopVault.open(export,other)){portable.identityId();}});
            rejects(()->DesktopVault.importMobile(export,other,export,pass));
            check(Arrays.equals(fixtureBytes,Files.readAllBytes(fixture)));
            System.out.println(count+" desktop vault, inference and loopback integration assertions passed.");
        }finally{
            try(java.util.stream.Stream<Path> paths=Files.walk(dir)){
                for(Path p:(Iterable<Path>)paths.sorted(Comparator.reverseOrder())::iterator)Files.deleteIfExists(p);
            }
        }
    }
    static void runHttp(JSONArray messages)throws Exception{
        HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        AtomicReference<JSONObject> request=new AtomicReference<>();
        server.createContext("/api/chat",e->{
            try{
                request.set(new JSONObject(new String(e.getRequestBody().readAllBytes(),StandardCharsets.UTF_8)));
                String model=request.get().getString("model");
                if(model.equals("redirect")){e.getResponseHeaders().set("Location","http://192.0.2.1/");e.sendResponseHeaders(302,-1);}
                else if(model.equals("incomplete")){
                    byte[] b="{\"done\":false,\"message\":{\"role\":\"assistant\",\"content\":\"partial\"}}".getBytes(StandardCharsets.UTF_8);
                    e.sendResponseHeaders(200,b.length);e.getResponseBody().write(b);
                }else{
                    byte[] b="{\"done\":true,\"message\":{\"role\":\"assistant\",\"content\":\"Local reply ✓\"}}".getBytes(StandardCharsets.UTF_8);
                    e.sendResponseHeaders(200,b.length);e.getResponseBody().write(b);
                }
            }catch(Exception ex){e.sendResponseHeaders(500,-1);}finally{e.close();}
        });server.start();
        try{
            int port=server.getAddress().getPort();
            check(DesktopModel.ollama("test-local",port,messages).equals("Local reply ✓"));
            check(!request.get().getBoolean("stream"));
            check(request.get().getJSONArray("messages").toString().equals(messages.toString()));
            rejects(()->DesktopModel.ollama("redirect",port,messages));
            rejects(()->DesktopModel.ollama("incomplete",port,messages));
            rejects(()->DesktopModel.ollama("bad model",port,messages));
            rejects(()->DesktopModel.ollama("test",-1,messages));
        }finally{server.stop(0);}
    }
}
